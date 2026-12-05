package com.earnyourscroll.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyQuotaEngineTest {

    @Test
    fun `daily reset starts reels at 0 and clears game counts`() {
        val yesterday = DailyQuotaSnapshot(
            dateKey = "2026-12-03",
            normalGamesPlayed = 3,
            studyGamesPlayed = 3,
            reelsSecondsRemaining = 120,
            studyLockUntilEpochMillis = 999_999L
        )
        val normalized = DailyQuotaEngine.normalizeForDate(yesterday, todayKey = "2026-12-04")

        assertEquals("2026-12-04", normalized.dateKey)
        assertEquals(0, normalized.totalGamesPlayed)
        assertEquals(0, normalized.reelsSecondsRemaining)
        assertEquals(0L, normalized.studyLockUntilEpochMillis)
    }

    @Test
    fun `completing a game adds 5 min reels and starts 25 min study lock`() {
        val start = DailyQuotaSnapshot(dateKey = "2026-12-04")
        val now = 1_000_000L
        val afterGame = DailyQuotaEngine.recordGameCompleted(
            snapshot = start,
            choice = GameChoice.STUDY,
            nowMillis = now,
            todayKey = "2026-12-04"
        )

        assertEquals(1, afterGame.studyGamesPlayed)
        assertEquals(300, afterGame.reelsSecondsRemaining)
        assertEquals(now + 25 * 60 * 1000L, afterGame.studyLockUntilEpochMillis)
        assertTrue(afterGame.isStudyLocked(now + 1000L))
        assertFalse(afterGame.canWatchReels(now + 1000L))
        assertFalse(afterGame.canPlayNormalGame(now + 1000L))
        assertFalse(afterGame.canPlayStudyGame(now + 1000L))
        assertTrue(afterGame.canWatchReels(now + 25 * 60 * 1000L))
    }

    @Test
    fun `normal games cap at 3 so at least 3 of 6 games must be study games`() {
        var state = DailyQuotaSnapshot(dateKey = "2026-12-04")
        var clock = 10_000L
        val lockStep = DailyQuotaEngine.STUDY_LOCK_DURATION_MILLIS + 1000L

        repeat(3) {
            state = DailyQuotaEngine.recordGameCompleted(state, GameChoice.NORMAL, clock, "2026-12-04")
            clock += lockStep
        }

        assertEquals(3, state.normalGamesPlayed)
        assertFalse(state.canPlayNormalGame(clock))
        assertTrue(state.canPlayStudyGame(clock))

        // Attempting a 4th normal game is ignored.
        val blockedNormal = DailyQuotaEngine.recordGameCompleted(state, GameChoice.NORMAL, clock, "2026-12-04")
        assertEquals(3, blockedNormal.normalGamesPlayed)

        // Playing 3 study games reaches max 6 games = 30 min reels total.
        repeat(3) {
            state = DailyQuotaEngine.recordGameCompleted(state, GameChoice.STUDY, clock, "2026-12-04")
            clock += lockStep
        }

        assertEquals(6, state.totalGamesPlayed)
        assertEquals(1800, state.reelsSecondsRemaining)
        assertFalse(state.canPlayStudyGame(clock))
    }

    @Test
    fun `reels countdown only consumes when study lock has expired`() {
        val locked = DailyQuotaSnapshot(
            dateKey = "2026-12-04",
            studyGamesPlayed = 1,
            reelsSecondsRemaining = 300,
            studyLockUntilEpochMillis = 50_000L
        )
        val stillLocked = DailyQuotaEngine.consumeReelsSeconds(locked, 10, 20_000L, "2026-12-04")
        assertEquals(300, stillLocked.reelsSecondsRemaining)

        val unlocked = DailyQuotaEngine.consumeReelsSeconds(locked, 10, 50_001L, "2026-12-04")
        assertEquals(290, unlocked.reelsSecondsRemaining)
    }
}
