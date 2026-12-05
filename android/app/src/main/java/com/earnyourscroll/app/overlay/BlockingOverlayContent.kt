package com.earnyourscroll.app.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.earnyourscroll.app.domain.DailyQuotaEngine
import com.earnyourscroll.app.domain.DailyQuotaSnapshot
import com.earnyourscroll.app.domain.GameChoice
import com.earnyourscroll.app.domain.TargetApp

sealed interface OverlayMode {
    data class GamePrompt(
        val snapshot: DailyQuotaSnapshot,
        val nowMillis: Long
    ) : OverlayMode

    data class StudyCooldown(
        val studySecondsRemaining: Int,
        val reelsSecondsWaiting: Int
    ) : OverlayMode

    data class DailyLimitReached(
        val snapshot: DailyQuotaSnapshot
    ) : OverlayMode

    data class Preview(
        val snapshot: DailyQuotaSnapshot,
        val nowMillis: Long
    ) : OverlayMode
}

data class OverlayUiState(
    val targetApp: TargetApp = TargetApp.INSTAGRAM,
    val mode: OverlayMode = OverlayMode.Preview(
        snapshot = DailyQuotaSnapshot(dateKey = ""),
        nowMillis = 0L
    )
) {
    val isPreview: Boolean
        get() = mode is OverlayMode.Preview
}

@Composable
fun BlockingOverlayContent(
    state: OverlayUiState,
    onLaunchGame: (GameChoice) -> Unit,
    onClosePreview: () -> Unit,
    onGoHome: () -> Unit
) {
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF0F172A))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatusBadge(
                label = if (state.isPreview) {
                    "Overlay Preview (${state.targetApp.displayName})"
                } else {
                    "${state.targetApp.displayName} Paused"
                }
            )

            when (val mode = state.mode) {
                is OverlayMode.GamePrompt -> GamePromptSection(
                    snapshot = mode.snapshot,
                    nowMillis = mode.nowMillis,
                    onLaunchGame = onLaunchGame
                )

                is OverlayMode.Preview -> GamePromptSection(
                    snapshot = mode.snapshot,
                    nowMillis = mode.nowMillis,
                    onLaunchGame = onLaunchGame
                )

                is OverlayMode.StudyCooldown -> StudyCooldownSection(
                    studySecondsRemaining = mode.studySecondsRemaining,
                    reelsSecondsWaiting = mode.reelsSecondsWaiting
                )

                is OverlayMode.DailyLimitReached -> DailyLimitSection(
                    snapshot = mode.snapshot
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (state.isPreview) {
                Button(
                    onClick = onClosePreview,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))
                ) {
                    Text("Close Preview", fontWeight = FontWeight.SemiBold)
                }
            } else {
                OutlinedButton(
                    onClick = onGoHome,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE2E8F0))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Wapas Home Jao", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(label: String) {
    Surface(
        color = Color(0x336C63FF),
        shape = RoundedCornerShape(50.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color(0xFFA5B4FC),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = Color(0xFFE0E7FF),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun GamePromptSection(
    snapshot: DailyQuotaSnapshot,
    nowMillis: Long,
    onLaunchGame: (GameChoice) -> Unit
) {
    val canNormal = snapshot.canPlayNormalGame(nowMillis)
    val canStudy = snapshot.canPlayStudyGame(nowMillis)

    Text(
        text = "Pehle ek game khelo",
        color = Color.White,
        fontSize = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center
    )

    Text(
        text = "Aaj ke games: ${snapshot.totalGamesPlayed}/${DailyQuotaEngine.MAX_GAMES_PER_DAY} • Study games: ${snapshot.studyGamesPlayed}/${DailyQuotaEngine.MIN_STUDY_GAMES_PER_DAY} min",
        color = Color(0xFFCBD5E1),
        fontSize = 14.sp,
        textAlign = TextAlign.Center
    )

    ChoiceCard(
        title = GameChoice.NORMAL.label,
        subtitle = if (canNormal) {
            "${GameChoice.NORMAL.description} (${snapshot.remainingNormalGamesToday} left)"
        } else {
            "3/3 Normal games poore! Ab Study game khelna zaroori hai."
        },
        icon = Icons.Rounded.Extension,
        accent = Color(0xFF38BDF8),
        enabled = canNormal,
        onClick = { onLaunchGame(GameChoice.NORMAL) }
    )

    ChoiceCard(
        title = GameChoice.STUDY.label,
        subtitle = if (canStudy) {
            GameChoice.STUDY.description
        } else {
            "Aaj ka maximum 6 games limit poora ho gaya."
        },
        icon = Icons.Rounded.MenuBook,
        accent = Color(0xFF34D399),
        enabled = canStudy,
        onClick = { onLaunchGame(GameChoice.STUDY) }
    )
}

@Composable
private fun StudyCooldownSection(
    studySecondsRemaining: Int,
    reelsSecondsWaiting: Int
) {
    Icon(
        imageVector = Icons.Rounded.Timer,
        contentDescription = null,
        tint = Color(0xFFFBBF24),
        modifier = Modifier.size(56.dp)
    )
    Text(
        text = "Ab 25 minute padhai karo",
        color = Color.White,
        fontSize = 28.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center
    )
    Text(
        text = DailyQuotaEngine.formatDurationMmSs(studySecondsRemaining),
        color = Color(0xFFFDE68A),
        fontSize = 52.sp,
        fontWeight = FontWeight.Black
    )
    Text(
        text = "Timer khatam hone ke baad ${DailyQuotaEngine.formatDurationMmSs(reelsSecondsWaiting)} reels time aur agla game unlock hoga.",
        color = Color(0xFFCBD5E1),
        fontSize = 15.sp,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun DailyLimitSection(snapshot: DailyQuotaSnapshot) {
    Text(
        text = "Aaj ka 30 min limit poora!",
        color = Color.White,
        fontSize = 28.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center
    )
    Text(
        text = "Aapne aaj ${snapshot.totalGamesPlayed}/${DailyQuotaEngine.MAX_GAMES_PER_DAY} games (Study: ${snapshot.studyGamesPlayed}) complete kar liye. Kal 0 minute se naya start hoga.",
        color = Color(0xFFCBD5E1),
        fontSize = 15.sp,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun ChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF1E293B))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color(0xFF94A3B8),
                fontSize = 13.sp
            )
        }
    }
}
