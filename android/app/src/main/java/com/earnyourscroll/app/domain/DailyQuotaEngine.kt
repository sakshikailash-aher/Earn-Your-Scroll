package com.earnyourscroll.app.domain

enum class GameChoice(val label: String, val description: String) {
    NORMAL("Normal Game", "2-min Zip or Sliding puzzle • +5 min reels"),
    STUDY("Study Game", "Your MCQ quiz • 70% correct = +5 min reels")
}

data class DailyQuotaSnapshot(
    val dateKey: String,
    val normalGamesPlayed: Int = 0,
    val studyGamesPlayed: Int = 0,
    val reelsSecondsRemaining: Int = 0,
    val studyLockUntilEpochMillis: Long = 0L
) {
    val totalGamesPlayed: Int
        get() = normalGamesPlayed + studyGamesPlayed

    val remainingGamesToday: Int
        get() = (DailyQuotaEngine.MAX_GAMES_PER_DAY - totalGamesPlayed).coerceAtLeast(0)

    val remainingNormalGamesToday: Int
        get() = (DailyQuotaEngine.MAX_NORMAL_GAMES_PER_DAY - normalGamesPlayed).coerceAtLeast(0)

    val studyGamesRemainingToMeetMin: Int
        get() = (DailyQuotaEngine.MIN_STUDY_GAMES_PER_DAY - studyGamesPlayed).coerceAtLeast(0)

    fun studyLockSecondsRemaining(nowMillis: Long): Int {
        val diffMillis = (studyLockUntilEpochMillis - nowMillis).coerceAtLeast(0L)
        return ((diffMillis + 999L) / 1000L).toInt()
    }

    fun isStudyLocked(nowMillis: Long): Boolean = studyLockSecondsRemaining(nowMillis) > 0

    fun canPlayNormalGame(nowMillis: Long): Boolean =
        !isStudyLocked(nowMillis) &&
            totalGamesPlayed < DailyQuotaEngine.MAX_GAMES_PER_DAY &&
            normalGamesPlayed < DailyQuotaEngine.MAX_NORMAL_GAMES_PER_DAY

    fun canPlayStudyGame(nowMillis: Long): Boolean =
        !isStudyLocked(nowMillis) &&
            totalGamesPlayed < DailyQuotaEngine.MAX_GAMES_PER_DAY

    fun canWatchReels(nowMillis: Long): Boolean =
        !isStudyLocked(nowMillis) && reelsSecondsRemaining > 0
}

/**
 * Pure Kotlin enforcement of Earn Your Scroll daily limits and cooldown rules:
 * - Daily reels start at 0 min.
 * - Each completed game adds 5 min reels time and starts a 25-min study lock.
 * - Max 6 games/day (30 min), with at least 3 Study games (normal games capped at 3).
 */
object DailyQuotaEngine {
    const val MAX_GAMES_PER_DAY = 6
    const val MIN_STUDY_GAMES_PER_DAY = 3
    const val MAX_NORMAL_GAMES_PER_DAY = MAX_GAMES_PER_DAY - MIN_STUDY_GAMES_PER_DAY
    const val EARNED_REELS_MINUTES_PER_GAME = 5
    const val EARNED_REELS_SECONDS_PER_GAME = EARNED_REELS_MINUTES_PER_GAME * 60
    const val STUDY_LOCK_MINUTES = 25
    const val STUDY_LOCK_DURATION_MILLIS = STUDY_LOCK_MINUTES * 60 * 1000L
    const val NORMAL_PUZZLE_TIME_LIMIT_SECONDS = 2 * 60
    const val STUDY_PASS_PERCENT = 70

    fun normalizeForDate(
        snapshot: DailyQuotaSnapshot,
        todayKey: String
    ): DailyQuotaSnapshot {
        return if (snapshot.dateKey == todayKey) {
            snapshot
        } else {
            DailyQuotaSnapshot(dateKey = todayKey)
        }
    }

    fun recordGameCompleted(
        snapshot: DailyQuotaSnapshot,
        choice: GameChoice,
        nowMillis: Long,
        todayKey: String
    ): DailyQuotaSnapshot {
        val current = normalizeForDate(snapshot, todayKey)
        val allowed = when (choice) {
            GameChoice.NORMAL -> current.canPlayNormalGame(nowMillis)
            GameChoice.STUDY -> current.canPlayStudyGame(nowMillis)
        }
        if (!allowed) return current

        return current.copy(
            normalGamesPlayed = if (choice == GameChoice.NORMAL) {
                current.normalGamesPlayed + 1
            } else {
                current.normalGamesPlayed
            },
            studyGamesPlayed = if (choice == GameChoice.STUDY) {
                current.studyGamesPlayed + 1
            } else {
                current.studyGamesPlayed
            },
            reelsSecondsRemaining = current.reelsSecondsRemaining + EARNED_REELS_SECONDS_PER_GAME,
            studyLockUntilEpochMillis = nowMillis + STUDY_LOCK_DURATION_MILLIS
        )
    }

    fun consumeReelsSeconds(
        snapshot: DailyQuotaSnapshot,
        elapsedSeconds: Int,
        nowMillis: Long,
        todayKey: String
    ): DailyQuotaSnapshot {
        val current = normalizeForDate(snapshot, todayKey)
        if (elapsedSeconds <= 0 || !current.canWatchReels(nowMillis)) return current
        return current.copy(
            reelsSecondsRemaining = (current.reelsSecondsRemaining - elapsedSeconds).coerceAtLeast(0)
        )
    }

    fun formatDurationMmSs(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return "%02d:%02d".format(mins, secs)
    }
}
