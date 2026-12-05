package com.earnyourscroll.app.data

import android.content.Context
import com.earnyourscroll.app.domain.StudyQuestion
import com.earnyourscroll.app.domain.StudyQuizEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * JSON-backed store for student-authored Study Game MCQs in app-private filesDir.
 */
class StudyQuestionStore private constructor(context: Context) {

    private val storageFile = File(context.applicationContext.filesDir, FILE_NAME)
    private val _questions = MutableStateFlow(loadQuestionsFromDisk())
    val questions: StateFlow<List<StudyQuestion>> = _questions.asStateFlow()

    @Synchronized
    fun addQuestion(
        question: String,
        options: List<String>,
        correctIndex: Int,
        subject: String = "General"
    ): StudyQuestion {
        val created = StudyQuestion(
            id = UUID.randomUUID().toString(),
            question = question.trim(),
            options = options.map { it.trim() },
            correctIndex = correctIndex,
            subject = subject.trim().ifEmpty { "General" }
        )
        val updated = _questions.value + created
        saveQuestionsToDisk(updated)
        _questions.value = updated
        return created
    }

    @Synchronized
    fun deleteQuestion(id: String) {
        val updated = _questions.value.filterNot { it.id == id }
        saveQuestionsToDisk(updated)
        _questions.value = updated
    }

    @Synchronized
    fun loadStarterQuestions() {
        val existingIds = _questions.value.map { it.id }.toSet()
        val missingSamples = StudyQuizEngine.sampleStarterQuestions().filterNot { it.id in existingIds }
        if (missingSamples.isEmpty()) return
        val updated = _questions.value + missingSamples
        saveQuestionsToDisk(updated)
        _questions.value = updated
    }

    private fun loadQuestionsFromDisk(): List<StudyQuestion> {
        if (!storageFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(storageFile.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val optionsJson = obj.getJSONArray("options")
                    val options = List(optionsJson.length()) { idx -> optionsJson.getString(idx) }
                    add(
                        StudyQuestion(
                            id = obj.getString("id"),
                            question = obj.getString("question"),
                            options = options,
                            correctIndex = obj.getInt("correctIndex"),
                            subject = obj.optString("subject", "General")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveQuestionsToDisk(items: List<StudyQuestion>) {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("question", item.question)
                put("options", JSONArray(item.options))
                put("correctIndex", item.correctIndex)
                put("subject", item.subject)
            }
            array.put(obj)
        }
        storageFile.writeText(array.toString())
    }

    companion object {
        private const val FILE_NAME = "study_questions.json"

        @Volatile
        private var instance: StudyQuestionStore? = null

        fun getInstance(context: Context): StudyQuestionStore {
            return instance ?: synchronized(this) {
                instance ?: StudyQuestionStore(context.applicationContext).also { instance = it }
            }
        }
    }
}
