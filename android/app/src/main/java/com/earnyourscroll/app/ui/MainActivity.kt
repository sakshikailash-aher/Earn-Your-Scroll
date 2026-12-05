package com.earnyourscroll.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.earnyourscroll.app.data.ScrollStateStore
import com.earnyourscroll.app.data.StudyQuestionStore
import com.earnyourscroll.app.domain.GameChoice
import com.earnyourscroll.app.monitor.UsageMonitorService
import com.earnyourscroll.app.permissions.PermissionChecker
import kotlinx.coroutines.delay

sealed interface AppRoute {
    data object Home : AppRoute
    data object NormalGame : AppRoute
    data object StudyGame : AppRoute
    data object QuestionBank : AppRoute
}

class MainActivity : ComponentActivity() {

    private var currentRoute by mutableStateOf<AppRoute>(AppRoute.Home)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyLaunchRoute(intent)

        val stateStore = ScrollStateStore.getInstance(this)
        val questionStore = StudyQuestionStore.getInstance(this)

        setContent {
            MaterialTheme {
                var permissions by remember {
                    mutableStateOf(PermissionChecker.checkAll(this@MainActivity))
                }
                val isServiceRunning by UsageMonitorService.isRunning.collectAsState()
                val snapshot by stateStore.snapshot.collectAsState()
                val questions by questionStore.questions.collectAsState()
                var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

                LaunchedEffect(snapshot.studyLockUntilEpochMillis) {
                    while (true) {
                        nowMillis = System.currentTimeMillis()
                        if (!snapshot.isStudyLocked(nowMillis)) break
                        delay(1000L)
                    }
                }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            permissions = PermissionChecker.checkAll(this@MainActivity)
                            nowMillis = System.currentTimeMillis()
                            stateStore.currentSnapshot()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                val notificationLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    permissions = PermissionChecker.checkAll(this@MainActivity)
                }

                BackHandler(enabled = currentRoute != AppRoute.Home) {
                    currentRoute = AppRoute.Home
                }

                when (currentRoute) {
                    AppRoute.Home -> HomeScreen(
                        permissions = permissions,
                        snapshot = snapshot,
                        nowMillis = nowMillis,
                        questionCount = questions.size,
                        isServiceRunning = isServiceRunning,
                        onGrantUsageAccess = {
                            startActivity(PermissionChecker.usageAccessSettingsIntent())
                        },
                        onGrantOverlay = {
                            startActivity(PermissionChecker.overlaySettingsIntent(this@MainActivity))
                        },
                        onGrantNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onGrantBatteryExemption = {
                            runCatching {
                                startActivity(PermissionChecker.batteryOptimizationIntent(this@MainActivity))
                            }
                        },
                        onToggleService = {
                            if (isServiceRunning) {
                                UsageMonitorService.stop(this@MainActivity)
                            } else if (permissions.allCoreGranted) {
                                UsageMonitorService.start(this@MainActivity)
                            }
                        },
                        onPreviewOverlay = {
                            if (permissions.overlayGranted) {
                                UsageMonitorService.previewOverlay(this@MainActivity)
                            }
                        },
                        onPlayNormalGame = { currentRoute = AppRoute.NormalGame },
                        onPlayStudyGame = { currentRoute = AppRoute.StudyGame },
                        onOpenQuestionBank = { currentRoute = AppRoute.QuestionBank }
                    )

                    AppRoute.NormalGame -> NormalGameScreen(
                        onPuzzleWon = {
                            stateStore.recordGameCompleted(GameChoice.NORMAL)
                        },
                        onExit = { currentRoute = AppRoute.Home }
                    )

                    AppRoute.StudyGame -> StudyGameScreen(
                        questionBank = questions,
                        onQuizPassed = {
                            stateStore.recordGameCompleted(GameChoice.STUDY)
                        },
                        onOpenQuestionBank = { currentRoute = AppRoute.QuestionBank },
                        onLoadStarterQuestions = { questionStore.loadStarterQuestions() },
                        onExit = { currentRoute = AppRoute.Home }
                    )

                    AppRoute.QuestionBank -> QuestionBankScreen(
                        questions = questions,
                        onAddQuestion = { q, opts, correctIdx, subject ->
                            questionStore.addQuestion(q, opts, correctIdx, subject)
                        },
                        onDeleteQuestion = { id -> questionStore.deleteQuestion(id) },
                        onLoadStarterQuestions = { questionStore.loadStarterQuestions() },
                        onBack = { currentRoute = AppRoute.Home }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyLaunchRoute(intent)
    }

    private fun applyLaunchRoute(intent: Intent?) {
        val dest = intent?.getStringExtra(EXTRA_LAUNCH_ROUTE) ?: return
        currentRoute = when (dest) {
            ROUTE_NORMAL_GAME -> AppRoute.NormalGame
            ROUTE_STUDY_GAME -> AppRoute.StudyGame
            else -> AppRoute.Home
        }
    }

    companion object {
        private const val EXTRA_LAUNCH_ROUTE = "launch_route"
        private const val ROUTE_NORMAL_GAME = "normal_game"
        private const val ROUTE_STUDY_GAME = "study_game"

        fun createLaunchGameIntent(context: Context, choice: GameChoice): Intent {
            val route = when (choice) {
                GameChoice.NORMAL -> ROUTE_NORMAL_GAME
                GameChoice.STUDY -> ROUTE_STUDY_GAME
            }
            return Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_LAUNCH_ROUTE, route)
            }
        }
    }
}
