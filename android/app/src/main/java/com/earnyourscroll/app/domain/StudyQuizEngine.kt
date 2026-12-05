package com.earnyourscroll.app.domain

import kotlin.random.Random

data class StudyQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val subject: String = "General"
) {
    init {
        require(question.isNotBlank()) { "Question cannot be blank" }
        require(options.size == 4 && options.all { it.isNotBlank() }) {
            "Exactly 4 non-blank options are required"
        }
        require(correctIndex in 0..3) { "correctIndex must be in 0..3" }
    }
}

data class QuizResult(
    val correctCount: Int,
    val totalCount: Int,
    val scorePercent: Int,
    val passed: Boolean
)

/**
 * Pure Kotlin MCQ quiz engine for the Study Game (>= 70% required to earn scroll time).
 */
object StudyQuizEngine {
    const val DEFAULT_QUIZ_SIZE = 5

    fun selectQuizQuestions(
        bank: List<StudyQuestion>,
        maxQuestions: Int = DEFAULT_QUIZ_SIZE,
        random: Random = Random.Default
    ): List<StudyQuestion> {
        if (bank.isEmpty() || maxQuestions <= 0) return emptyList()
        return bank.shuffled(random).take(maxQuestions.coerceAtMost(bank.size))
    }

    fun evaluateAnswers(
        questions: List<StudyQuestion>,
        selectedIndices: Map<String, Int>
    ): QuizResult {
        if (questions.isEmpty()) {
            return QuizResult(correctCount = 0, totalCount = 0, scorePercent = 0, passed = false)
        }
        val correctCount = questions.count { q -> selectedIndices[q.id] == q.correctIndex }
        val total = questions.size
        val scorePercent = (correctCount * 100) / total
        val passed = (correctCount * 100) >= (total * DailyQuotaEngine.STUDY_PASS_PERCENT)
        return QuizResult(
            correctCount = correctCount,
            totalCount = total,
            scorePercent = scorePercent,
            passed = passed
        )
    }

    fun sampleStarterQuestions(): List<StudyQuestion> = listOf(
        StudyQuestion(
            id = "sample-1",
            question = "How long is one standard Pomodoro focus block?",
            options = listOf("10 min", "25 min", "45 min", "90 min"),
            correctIndex = 1,
            subject = "Study Skills"
        ),
        StudyQuestion(
            id = "sample-2",
            question = "Which keyword declares a read-only (immutable) variable in Kotlin?",
            options = listOf("var", "let", "val", "const"),
            correctIndex = 2,
            subject = "Programming"
        ),
        StudyQuestion(
            id = "sample-3",
            question = "What decimal value is equal to the binary number 1010?",
            options = listOf("8", "10", "12", "14"),
            correctIndex = 1,
            subject = "CS Basics"
        ),
        StudyQuestion(
            id = "sample-4",
            question = "Which is the largest organ of the human body?",
            options = listOf("Heart", "Liver", "Skin", "Lungs"),
            correctIndex = 2,
            subject = "Science"
        ),
        StudyQuestion(
            id = "sample-5",
            question = "What does HTTP status code 404 indicate?",
            options = listOf("OK", "Unauthorized", "Not Found", "Server Error"),
            correctIndex = 2,
            subject = "Web"
        )
    )
}
