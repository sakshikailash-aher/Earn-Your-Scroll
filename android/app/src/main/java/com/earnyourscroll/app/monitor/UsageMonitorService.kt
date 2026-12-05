package com.earnyourscroll.app.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.earnyourscroll.app.R
import com.earnyourscroll.app.data.ScrollStateStore
import com.earnyourscroll.app.domain.DailyQuotaEngine
import com.earnyourscroll.app.domain.GameChoice
import com.earnyourscroll.app.domain.GateDecision
import com.earnyourscroll.app.domain.TargetApp
import com.earnyourscroll.app.domain.TargetAppPolicy
import com.earnyourscroll.app.overlay.OverlayController
import com.earnyourscroll.app.overlay.OverlayMode
import com.earnyourscroll.app.permissions.PermissionChecker
import com.earnyourscroll.app.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Foreground service that monitors Instagram/YouTube usage, enforces the 25-min study lock,
 * ticks down earned reels seconds while watching, and shows the blocking overlay when locked.
 */
class UsageMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    private lateinit var detector: ForegroundAppDetector
    private lateinit var policy: TargetAppPolicy
    private lateinit var stateStore: ScrollStateStore
    private lateinit var overlayController: OverlayController

    private var screenInteractive = true
    private var lastReelsTickElapsedMs = 0L
    private var lastNotificationStatus = ""

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractive = false
                    lastReelsTickElapsedMs = 0L
                    overlayController.hide()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenInteractive = true
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        detector = ForegroundAppDetector(this)
        policy = TargetAppPolicy(selfPackageName = packageName)
        stateStore = ScrollStateStore.getInstance(this)
        overlayController = OverlayController(
            context = this,
            onLaunchGame = { choice ->
                startActivity(MainActivity.createLaunchGameIntent(this, choice))
            },
            onGoHome = {
                startActivity(PermissionChecker.homeLauncherIntent())
            }
        )
        registerScreenReceiver()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopMonitoring()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PREVIEW_OVERLAY -> {
                promoteToForeground()
                startMonitoringIfNeeded()
                val now = System.currentTimeMillis()
                overlayController.show(
                    app = TargetApp.INSTAGRAM,
                    mode = OverlayMode.Preview(stateStore.currentSnapshot(), now)
                )
            }
            else -> {
                promoteToForeground()
                startMonitoringIfNeeded()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopMonitoring()
        runCatching { unregisterReceiver(screenReceiver) }
        serviceScope.cancel()
        _isRunning.value = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun promoteToForeground() {
        val notification = buildNotification(getString(R.string.monitor_notification_text))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        _isRunning.value = true
    }

    private fun startMonitoringIfNeeded() {
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            while (isActive) {
                if (screenInteractive &&
                    PermissionChecker.hasUsageStatsPermission(this@UsageMonitorService) &&
                    PermissionChecker.hasOverlayPermission(this@UsageMonitorService)
                ) {
                    val nowMillis = System.currentTimeMillis()
                    val fgPackage = detector.detectForegroundPackage(nowMillis)
                    val snapshot = stateStore.currentSnapshot()
                    val decision = policy.evaluate(fgPackage, snapshot, nowMillis)

                    if (decision is GateDecision.AllowReels) {
                        val elapsedNow = SystemClock.elapsedRealtime()
                        if (lastReelsTickElapsedMs == 0L) {
                            lastReelsTickElapsedMs = elapsedNow
                        } else {
                            val wholeSeconds = ((elapsedNow - lastReelsTickElapsedMs) / 1000L).toInt()
                            if (wholeSeconds >= 1) {
                                lastReelsTickElapsedMs += wholeSeconds * 1000L
                                val updated = stateStore.consumeReelsSeconds(wholeSeconds, nowMillis)
                                updateNotificationIfChanged(
                                    "Reels left: ${DailyQuotaEngine.formatDurationMmSs(updated.reelsSecondsRemaining)}"
                                )
                            }
                        }
                    } else {
                        lastReelsTickElapsedMs = 0L
                        val statusText = if (snapshot.isStudyLocked(nowMillis)) {
                            "Study timer: ${DailyQuotaEngine.formatDurationMmSs(snapshot.studyLockSecondsRemaining(nowMillis))}"
                        } else {
                            getString(R.string.monitor_notification_text)
                        }
                        updateNotificationIfChanged(statusText)
                    }

                    withContext(Dispatchers.Main) {
                        applyDecisionOnMain(decision, nowMillis)
                    }
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun applyDecisionOnMain(decision: GateDecision, nowMillis: Long) {
        when (decision) {
            is GateDecision.ShowGamePrompt -> overlayController.show(
                app = decision.app,
                mode = OverlayMode.GamePrompt(decision.snapshot, nowMillis)
            )
            is GateDecision.ShowStudyCooldown -> overlayController.show(
                app = decision.app,
                mode = OverlayMode.StudyCooldown(
                    studySecondsRemaining = decision.studySecondsRemaining,
                    reelsSecondsWaiting = decision.reelsSecondsWaiting
                )
            )
            is GateDecision.ShowDailyLimitReached -> overlayController.show(
                app = decision.app,
                mode = OverlayMode.DailyLimitReached(decision.snapshot)
            )
            is GateDecision.AllowReels, GateDecision.HideOverlay -> {
                if (overlayController.isShowing && !overlayController.isPreviewShowing) {
                    overlayController.hide()
                }
            }
        }
    }

    private fun updateNotificationIfChanged(statusText: String) {
        if (statusText == lastNotificationStatus) return
        lastNotificationStatus = statusText
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(statusText))
    }

    private fun stopMonitoring() {
        monitorJob?.cancel()
        monitorJob = null
        lastReelsTickElapsedMs = 0L
        overlayController.hide()
        detector.reset()
        _isRunning.value = false
    }

    private fun registerScreenReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.monitor_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.monitor_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(statusText: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, UsageMonitorService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_lock)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(statusText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, "Stop Guard", stopIntent)
            .build()
    }

    companion object {
        const val ACTION_START = "com.earnyourscroll.app.action.START"
        const val ACTION_STOP = "com.earnyourscroll.app.action.STOP"
        const val ACTION_PREVIEW_OVERLAY = "com.earnyourscroll.app.action.PREVIEW_OVERLAY"

        private const val CHANNEL_ID = "scroll_guard_channel"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 1000L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }

        fun previewOverlay(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java)
                .setAction(ACTION_PREVIEW_OVERLAY)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
