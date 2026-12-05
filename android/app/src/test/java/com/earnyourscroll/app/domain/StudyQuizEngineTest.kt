package com.earnyourscroll.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyQuizEngineTest {

    private fun buildQuestions(count: Int): List<StudyQuestion> = (1..count).map { idx ->
        StudyQuestion(
            id = "q$idx",
            question = "Question $idx",
            options = listOf("A", "B", "C", "D"),
            correctIndex = 0
        )
    }

    @Test
    fun `requires at least 70 percent accuracy to pass`() {
        val tenQuestions = buildQuestions(10)

        // 6 / 10 = 60% -> fail
        val sixCorrect = tenQuestions.take(6).associate { it.id to 0 } +
            tenQuestions.drop(6).associate { it.id to 1 }
        val failResult = StudyQuizEngine.evaluateAnswers(tenQuestions, sixCorrect)
        assertEquals(60, failResult.scorePercent)
        assertFalse(failResult.passed)

        // 7 / 10 = 70% -> pass
        val sevenCorrect = tenQuestions.take(7).associate { it.id to 0 } +
            tenQuestions.drop(7).associate { it.id to 1 }
        val passResult = StudyQuizEngine.evaluateAnswers(tenQuestions, sevenCorrect)
        assertEquals(70, passResult.scorePercent)
        assertTrue(passResult.passed)
    }

    @Test
    fun `five question quiz passes at 4 of 5 and fails at 3 of 5`() {
        val fiveQuestions = buildQuestions(5)

        val threeCorrect = fiveQuestions.take(3).associate { it.id to 0 }
        assertFalse(StudyQuizEngine.evaluateAnswers(fiveQuestions, threeCorrect).passed)

        val fourCorrect = fiveQuestions.take(4).associate { it.id to 0 }
        assertTrue(StudyQuizEngine.evaluateAnswers(fiveQuestions, fourCorrect).passed)
    }
}
