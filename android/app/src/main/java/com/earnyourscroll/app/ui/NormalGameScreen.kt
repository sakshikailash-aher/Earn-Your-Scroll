package com.earnyourscroll.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.earnyourscroll.app.domain.DailyQuotaEngine
import com.earnyourscroll.app.domain.SlidingPuzzleEngine
import com.earnyourscroll.app.domain.ZipPuzzleEngine
import kotlinx.coroutines.delay

private enum class NormalPuzzleMode {
    ZIP,
    SLIDING
}

@Composable
fun NormalGameScreen(
    onPuzzleWon: () -> Unit,
    onExit: () -> Unit
) {
    var mode by remember { mutableStateOf(NormalPuzzleMode.ZIP) }
    var attempt by remember { mutableIntStateOf(0) }

    var slidingBoard by remember(attempt, mode) {
        mutableStateOf(SlidingPuzzleEngine.createShuffledBoard())
    }
    var moves by remember(attempt, mode) { mutableIntStateOf(0) }

    var zipPuzzle by remember(attempt, mode) {
        mutableStateOf(ZipPuzzleEngine.createPuzzle())
    }
    var zipPath by remember(attempt, mode) {
        mutableStateOf(ZipPuzzleEngine.initialPath(zipPuzzle))
    }

    var secondsLeft by remember(attempt, mode) {
        mutableIntStateOf(DailyQuotaEngine.NORMAL_PUZZLE_TIME_LIMIT_SECONDS)
    }
    var solved by remember(attempt, mode) { mutableStateOf(false) }

    LaunchedEffect(attempt, mode, solved) {
        while (!solved && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    val timedOut = !solved && secondsLeft <= 0

    Scaffold(containerColor = Color(0xFF0F172A)) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (mode == NormalPuzzleMode.ZIP) {
                        "Normal Game: Zip Solve"
                    } else {
                        "Normal Game: Sliding"
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = DailyQuotaEngine.formatDurationMmSs(secondsLeft),
                    color = if (secondsLeft <= 20) Color(0xFFF87171) else Color(0xFF38BDF8),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1E293B))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModeSwitchTab(
                    label = "Zip Solve (4x4)",
                    selected = mode == NormalPuzzleMode.ZIP,
                    enabled = !solved,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        mode = NormalPuzzleMode.ZIP
                        attempt += 1
                    }
                )
                ModeSwitchTab(
                    label = "Sliding (3x3)",
                    selected = mode == NormalPuzzleMode.SLIDING,
                    enabled = !solved,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        mode = NormalPuzzleMode.SLIDING
                        attempt += 1
                    }
                )
            }

            if (mode == NormalPuzzleMode.ZIP) {
                val nextCp = ZipPuzzleEngine.nextExpectedCheckpoint(zipPuzzle, zipPath)
                Text(
                    text = "1 se ${zipPuzzle.maxCheckpoint} tak sabhi 16 cells jodo (${zipPath.size}/16 • Next: ${if (nextCp <= zipPuzzle.maxCheckpoint) nextCp else "Done"}).",
                    color = Color(0xFFCBD5E1),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF1E293B))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (row in 0 until zipPuzzle.gridSize) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until zipPuzzle.gridSize) {
                                val cellIndex = row * zipPuzzle.gridSize + col
                                val pathPos = zipPath.indexOf(cellIndex)
                                val inPath = pathPos != -1
                                val isHead = pathPos == zipPath.lastIndex
                                val checkpoint = zipPuzzle.checkpoints[cellIndex]

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                solved && inPath -> Color(0xFF16A34A)
                                                isHead -> Color(0xFFFBBF24)
                                                inPath -> Color(0xFF6366F1)
                                                else -> Color(0xFF0F172A)
                                            }
                                        )
                                        .then(
                                            if (checkpoint != null && !inPath) {
                                                Modifier.border(
                                                    1.5.dp,
                                                    Color(0xFF818CF8),
                                                    RoundedCornerShape(12.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable(enabled = !solved && !timedOut) {
                                            val updated = ZipPuzzleEngine.stepPath(zipPuzzle, zipPath, cellIndex)
                                            if (updated != zipPath) {
                                                zipPath = updated
                                                if (ZipPuzzleEngine.isSolved(zipPuzzle, updated)) {
                                                    solved = true
                                                    onPuzzleWon()
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (checkpoint != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isHead) Color(0xFF0F172A) else Color(0xFF1E1B4B)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = checkpoint.toString(),
                                                color = Color.White,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 16.sp
                                            )
                                        }
                                    } else if (inPath) {
                                        Text(
                                            text = (pathPos + 1).toString(),
                                            color = if (isHead) Color(0xFF0F172A) else Color(0xFFE0E7FF),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!solved && !timedOut && zipPath.size > 1) {
                    OutlinedButton(
                        onClick = { zipPath = zipPath.dropLast(1) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFCBD5E1))
                    ) {
                        Text("Undo Last Step (ya path cell par tap karein)")
                    }
                }
            } else {
                Text(
                    text = "1 se 8 tak numbers ko sahi order mein set karein (Moves: $moves).",
                    color = Color(0xFFCBD5E1),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF1E293B))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (row in 0 until 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (col in 0 until 3) {
                                val index = row * 3 + col
                                val value = slidingBoard[index]
                                val isEmpty = value == 0
                                val canMove = !solved && !timedOut &&
                                    SlidingPuzzleEngine.canMoveTile(slidingBoard, index)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            when {
                                                isEmpty -> Color(0xFF0F172A)
                                                solved -> Color(0xFF16A34A)
                                                canMove -> Color(0xFF38BDF8)
                                                else -> Color(0xFF334155)
                                            }
                                        )
                                        .clickable(enabled = canMove) {
                                            val nextBoard = SlidingPuzzleEngine.moveTile(slidingBoard, index)
                                            if (nextBoard != slidingBoard) {
                                                slidingBoard = nextBoard
                                                moves += 1
                                                if (SlidingPuzzleEngine.isSolved(nextBoard)) {
                                                    solved = true
                                                    onPuzzleWon()
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!isEmpty) {
                                        Text(
                                            text = value.toString(),
                                            color = if (canMove && !solved) Color(0xFF0F172A) else Color.White,
                                            fontSize = 32.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (solved) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF14532D)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Puzzle Solved! +5 min reels earned!",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Ab 25 minute padhai karo! Timer start ho gaya hai.",
                            color = Color(0xFFBBF7D0)
                        )
                        Button(onClick = onExit, modifier = Modifier.fillMaxWidth()) {
                            Text("Back to Dashboard")
                        }
                    }
                }
            } else if (timedOut) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "2 Minute Khatam! Time's Up",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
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
                                Text("Retry")
                            }
                        }
                    }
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
                        Text("Cancel")
                    }
                    Button(
                        onClick = { attempt += 1 },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF475569))
                    ) {
                        Text("New Puzzle")
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSwitchTab(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color(0xFF6366F1) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFF94A3B8),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
