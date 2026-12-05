package com.earnyourscroll.app.monitor

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build

/**
 * Resolves the latest foreground application package via [UsageStatsManager.queryEvents].
 * Caches the last known foreground package so short polling intervals with zero new
 * transition events do not clear the active app state.
 */
class ForegroundAppDetector(context: Context) {

    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    private var lastKnownPackage: String? = null
    private var lastEventTimestamp: Long = 0L

    fun detectForegroundPackage(nowMillis: Long = System.currentTimeMillis()): String? {
        val startMillis = if (lastEventTimestamp > 0L) {
            (lastEventTimestamp - OVERLAP_WINDOW_MS).coerceAtLeast(nowMillis - INITIAL_LOOKBACK_MS)
        } else {
            nowMillis - INITIAL_LOOKBACK_MS
        }

        val events = usageStatsManager.queryEvents(startMillis, nowMillis) ?: return lastKnownPackage
        val event = UsageEvents.Event()
        var newestTimestamp = lastEventTimestamp
        var newestPackage = lastKnownPackage

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (isForegroundTransition(event.eventType) && event.timeStamp >= newestTimestamp) {
                newestTimestamp = event.timeStamp
                newestPackage = event.packageName
            }
        }

        lastEventTimestamp = newestTimestamp
        lastKnownPackage = newestPackage
        return lastKnownPackage
    }

    fun reset() {
        lastKnownPackage = null
        lastEventTimestamp = 0L
    }

    private fun isForegroundTransition(eventType: Int): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            eventType == UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
        }
    }

    private companion object {
        const val INITIAL_LOOKBACK_MS = 15_000L
        const val OVERLAP_WINDOW_MS = 1_000L
    }
}
