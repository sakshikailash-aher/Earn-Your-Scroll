package com.earnyourscroll.app.ui

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.earnyourscroll.app.domain.DailyQuotaEngine
import com.earnyourscroll.app.domain.DailyQuotaSnapshot
import com.earnyourscroll.app.permissions.PermissionStatus

@Composable
fun HomeScreen(
    permissions: PermissionStatus,
    snapshot: DailyQuotaSnapshot,
    nowMillis: Long,
    questionCount: Int,
    isServiceRunning: Boolean,
    onGrantUsageAccess: () -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantNotifications: () -> Unit,
    onGrantBatteryExemption: () -> Unit,
    onToggleService: () -> Unit,
    onPreviewOverlay: () -> Unit,
    onPlayNormalGame: () -> Unit,
    onPlayStudyGame: () -> Unit,
    onOpenQuestionBank: () -> Unit
) {
    Scaffold(
        containerColor = Color(0xFFF8FAFC)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Earn Your Scroll",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = "Game khelo, 5 min reels time kamao, aur har game ke baad 25 min padhai karo.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF475569)
            )

            DailyQuotaCard(
                snapshot = snapshot,
                nowMillis = nowMillis,
                questionCount = questionCount,
                onPlayNormalGame = onPlayNormalGame,
                onPlayStudyGame = onPlayStudyGame,
                onOpenQuestionBank = onOpenQuestionBank
            )

            GuardControlCard(
                allCoreGranted = permissions.allCoreGranted,
                overlayGranted = permissions.overlayGranted,
                isServiceRunning = isServiceRunning,
                onToggleService = onToggleService,
                onPreviewOverlay = onPreviewOverlay
            )

            Text(
                text = "Permissions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )

            PermissionRowCard(
                title = "1. Usage Access (App Detection)",
                description = "Detect karta hai ki Instagram ya YouTube foreground mein khula hai ya nahi.",
                granted = permissions.usageStatsGranted,
                actionLabel = "Open Settings",
                onAction = onGrantUsageAccess
            )

            PermissionRowCard(
                title = "2. Display Over Other Apps (Overlay)",
                description = "\"Pehle ek game khelo\" aur 25-min study timer overlay ke liye zaroori hai.",
                granted = permissions.overlayGranted,
                actionLabel = "Allow Overlay",
                onAction = onGrantOverlay
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionRowCard(
                    title = "3. Notifications (Android 13+)",
                    description = "Background guard service aur live reels countdown dikhane ke liye.",
                    granted = permissions.notificationsGranted,
                    actionLabel = "Allow",
                    onAction = onGrantNotifications
                )
            }

            PermissionRowCard(
                title = "Battery Optimization (Recommended)",
                description = "Phone background mein guard service ko kill na kare isliye Unrestricted rakhein.",
                granted = permissions.batteryOptimizationIgnored,
                actionLabel = "Disable Limit",
                onAction = onGrantBatteryExemption
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DailyQuotaCard(
    snapshot: DailyQuotaSnapshot,
    nowMillis: Long,
    questionCount: Int,
    onPlayNormalGame: () -> Unit,
    onPlayStudyGame: () -> Unit,
    onOpenQuestionBank: () -> Unit
) {
    val studyLockSecs = snapshot.studyLockSecondsRemaining(nowMillis)
    val isLocked = studyLockSecs > 0

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Aaj Ka Reels Balance",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = DailyQuotaEngine.formatDurationMmSs(snapshot.reelsSecondsRemaining),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F172A)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Games: ${snapshot.totalGamesPlayed}/${DailyQuotaEngine.MAX_GAMES_PER_DAY}",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Study: ${snapshot.studyGamesPlayed}/${DailyQuotaEngine.MIN_STUDY_GAMES_PER_DAY} min • Normal: ${snapshot.normalGamesPlayed}/${DailyQuotaEngine.MAX_NORMAL_GAMES_PER_DAY}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B)
                    )
                }
            }

            if (isLocked) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = Color(0xFFD97706)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ab 25 minute padhai karo • ${DailyQuotaEngine.formatDurationMmSs(studyLockSecs)} bache hain",
                            color = Color(0xFF92400E),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlayNormalGame,
                    enabled = snapshot.canPlayNormalGame(nowMillis),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Normal Puzzle")
                }
                Button(
                    onClick = onPlayStudyGame,
                    enabled = snapshot.canPlayStudyGame(nowMillis),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                ) {
                    Text("Study MCQ")
                }
            }

            OutlinedButton(
                onClick = onOpenQuestionBank,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Manage My Study MCQs ($questionCount saved)")
            }
        }
    }
}

@Composable
private fun GuardControlCard(
    allCoreGranted: Boolean,
    overlayGranted: Boolean,
    isServiceRunning: Boolean,
    onToggleService: () -> Unit,
    onPreviewOverlay: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isServiceRunning) Color(0xFF1E1B4B) else Color(0xFF0F172A)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isServiceRunning) "Scroll Guard: ACTIVE" else "Scroll Guard: STOPPED",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isServiceRunning) Color(0xFF34D399) else Color(0xFFF8FAFC)
            )
            Text(
                text = if (allCoreGranted) {
                    "Instagram / YouTube kholne par app lock, games aur 25-min study timer automatically enforce honge."
                } else {
                    "Guard start karne se pehle niche wali saari required permissions Allow karein."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBD5E1)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onToggleService,
                    enabled = allCoreGranted || isServiceRunning,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isServiceRunning) Color(0xFFEF4444) else Color(0xFF6366F1)
                    )
                ) {
                    Text(if (isServiceRunning) "Stop Guard" else "Start Guard")
                }

                OutlinedButton(
                    onClick = onPreviewOverlay,
                    enabled = overlayGranted,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text("Test Overlay")
                }
            }
        }
    }
}

@Composable
private fun PermissionRowCard(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (granted) Color(0xFF16A34A) else Color(0xFFD97706)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (granted) {
                Text(
                    text = "Granted",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF16A34A),
                    fontWeight = FontWeight.Bold
                )
            } else {
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}
