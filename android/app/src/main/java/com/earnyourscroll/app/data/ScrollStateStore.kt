package com.earnyourscroll.app.data

import android.content.Context
import android.content.SharedPreferences
import com.earnyourscroll.app.domain.DailyQuotaEngine
import com.earnyourscroll.app.domain.DailyQuotaSnapshot
import com.earnyourscroll.app.domain.GameChoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/**
 * Process-wide persistent store for daily quota, earned reels seconds, and 25-min study lock.
 * Backed by SharedPreferences and observed by both [UsageMonitorService] and UI screens.
 */
class ScrollStateStore private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _snapshot = MutableStateFlow(loadNormalizedSnapshot())
    val snapshot: StateFlow<DailyQuotaSnapshot> = _snapshot.asStateFlow()

    @Synchronized
    fun currentSnapshot(): DailyQuotaSnapshot {
        val normalized = DailyQuotaEngine.normalizeForDate(_snapshot.value, todayKey())
        if (normalized != _snapshot.value) {
            persist(normalized)
            _snapshot.value = normalized
        }
        return normalized
    }

    @Synchronized
    fun recordGameCompleted(
        choice: GameChoice,
        nowMillis: Long = System.currentTimeMillis()
    ): DailyQuotaSnapshot {
        val updated = DailyQuotaEngine.recordGameCompleted(
            snapshot = currentSnapshot(),
            choice = choice,
            nowMillis = nowMillis,
            todayKey = todayKey()
        )
        persist(updated)
        _snapshot.value = updated
        return updated
    }

    @Synchronized
    fun consumeReelsSeconds(
        elapsedSeconds: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): DailyQuotaSnapshot {
        val current = currentSnapshot()
        val updated = DailyQuotaEngine.consumeReelsSeconds(
            snapshot = current,
            elapsedSeconds = elapsedSeconds,
            nowMillis = nowMillis,
            todayKey = todayKey()
        )
        if (updated != current) {
            persist(updated)
            _snapshot.value = updated
        }
        return updated
    }

    private fun loadNormalizedSnapshot(): DailyQuotaSnapshot {
        val today = todayKey()
        val stored = DailyQuotaSnapshot(
            dateKey = prefs.getString(KEY_DATE, today) ?: today,
            normalGamesPlayed = prefs.getInt(KEY_NORMAL_GAMES, 0),
            studyGamesPlayed = prefs.getInt(KEY_STUDY_GAMES, 0),
            reelsSecondsRemaining = prefs.getInt(KEY_REELS_SECONDS, 0),
            studyLockUntilEpochMillis = prefs.getLong(KEY_STUDY_LOCK_UNTIL, 0L)
        )
        val normalized = DailyQuotaEngine.normalizeForDate(stored, today)
        if (normalized != stored) {
            persist(normalized)
        }
        return normalized
    }

    private fun persist(state: DailyQuotaSnapshot) {
        prefs.edit()
            .putString(KEY_DATE, state.dateKey)
            .putInt(KEY_NORMAL_GAMES, state.normalGamesPlayed)
            .putInt(KEY_STUDY_GAMES, state.studyGamesPlayed)
            .putInt(KEY_REELS_SECONDS, state.reelsSecondsRemaining)
            .putLong(KEY_STUDY_LOCK_UNTIL, state.studyLockUntilEpochMillis)
            .apply()
    }

    private fun todayKey(): String = LocalDate.now().toString()

    companion object {
        private const val PREFS_NAME = "earn_your_scroll_state"
        private const val KEY_DATE = "date_key"
        private const val KEY_NORMAL_GAMES = "normal_games"
        private const val KEY_STUDY_GAMES = "study_games"
        private const val KEY_REELS_SECONDS = "reels_seconds"
        private const val KEY_STUDY_LOCK_UNTIL = "study_lock_until"

        @Volatile
        private var instance: ScrollStateStore? = null

        fun getInstance(context: Context): ScrollStateStore {
            return instance ?: synchronized(this) {
                instance ?: ScrollStateStore(context.applicationContext).also { instance = it }
            }
        }
    }
}
