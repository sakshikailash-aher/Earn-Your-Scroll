package com.earnyourscroll.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.earnyourscroll.app.domain.DailyQuotaEngine
import com.earnyourscroll.app.domain.QuizResult
import com.earnyourscroll.app.domain.StudyQuestion
import com.earnyourscroll.app.domain.StudyQuizEngine

@Composable
fun StudyGameScreen(
    questionBank: List<StudyQuestion>,
    onQuizPassed: () -> Unit,
    onOpenQuestionBank: () -> Unit,
    onLoadStarterQuestions: () -> Unit,
    onExit: () -> Unit
) {
    var attempt by remember { mutableIntStateOf(0) }
    val quizQuestions = remember(attempt, questionBank.size) {
        StudyQuizEngine.selectQuizQuestions(questionBank)
    }
    var currentIndex by remember(attempt) { mutableIntStateOf(0) }
    val selectedAnswers = remember(attempt) { mutableStateMapOf<String, Int>() }
    var quizResult by remember(attempt) { mutableStateOf<QuizResult?>(null) }

    Scaffold(containerColor = Color(0xFF0F172A)) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Study Game: MCQ Quiz (${DailyQuotaEngine.STUDY_PASS_PERCENT}% to Win)",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (quizQuestions.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Abhi aapke question bank mein koi sawal nahi hai.",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Apne subject ke MCQs add karein (ya testing ke liye starter questions load karein).",
                            color = Color(0xFFCBD5E1)
                        )
                        Button(onClick = onOpenQuestionBank, modifier = Modifier.fillMaxWidth()) {
                            Text("Apne Sawal Add Karein")
                        }
                        OutlinedButton(
                            onClick = onLoadStarterQuestions,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Text("Load 5 Sample MCQs")
                        }
                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFCBD5E1))
                        ) {
                            Text("Back")
                        }
                    }
                }
                return@Column
            }

            val result = quizResult
            if (result != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (result.passed) Color(0xFF14532D) else Color(0xFF7F1D1D)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (result.passed) {
                                "Shabash! ${result.scorePercent}% Sahi (+5 min earned)"
                            } else {
                                "Score: ${result.scorePercent}% (${DailyQuotaEngine.STUDY_PASS_PERCENT}% chahiye)"
                            },
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${result.correctCount} / ${result.totalCount} sawal sahi hain.",
                            color = Color(0xFFE2E8F0)
                        )
                        Text(
                            text = if (result.passed) {
                                "Ab 25 minute padhai karo! Timer start ho gaya hai."
                            } else {
                                "Points nahi mile — notes revise karke dobara try karein."
                            },
                            color = Color(0xFFCBD5E1)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (result.passed) {
                            Button(onClick = onExit, modifier = Modifier.fillMaxWidth()) {
                                Text("Back to Dashboard")
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onExit,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Text("Back")
                                }
                                Button(
                                    onClick = { attempt += 1 },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Retry Quiz")
                                }
                            }
                        }
                    }
                }
                return@Column
            }

            val current = quizQuestions[currentIndex]
            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / quizQuestions.size.toFloat() },
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF34D399),
                trackColor = Color(0xFF334155)
            )
            Text(
                text = "Question ${currentIndex + 1} of ${quizQuestions.size} • ${current.subject}",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp
            )

            Text(
                text = current.question,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            val selectedIdx = selectedAnswers[current.id]
            val labels = listOf("A", "B", "C", "D")
            current.options.forEachIndexed { idx, optionText ->
                val isSelected = selectedIdx == idx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) Color(0xFF1D4ED8) else Color(0xFF1E293B))
                        .border(
                            width = 1.dp,
                            color = if (isSelected) Color(0xFF60A5FA) else Color(0xFF334155),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { selectedAnswers[current.id] = idx }
                        .padding(16.dp)
                ) {
                    Text(
                        text = "${labels[idx]}. $optionText",
                        color = Color.White,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (currentIndex > 0) currentIndex -= 1 else onExit()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text(if (currentIndex > 0) "Previous" else "Cancel")
                }

                val isLast = currentIndex == quizQuestions.lastIndex
                Button(
                    onClick = {
                        if (!isLast) {
                            currentIndex += 1
                        } else {
                            val evaluated = StudyQuizEngine.evaluateAnswers(quizQuestions, selectedAnswers)
                            quizResult = evaluated
                            if (evaluated.passed) {
                                onQuizPassed()
                            }
                        }
                    },
                    enabled = selectedIdx != null,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Text(if (isLast) "Submit Quiz" else "Next")
                }
            }
        }
    }
}
