package com.earnyourscroll.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetAppPolicyTest {

    private val policy = TargetAppPolicy()

    @Test
    fun `shows game prompt when reels is 0 and not study locked`() {
        val snapshot = DailyQuotaSnapshot(dateKey = "2026-12-04")
        val decision = policy.evaluate("com.instagram.android", snapshot, nowMillis = 1_000L)

        assertTrue(decision is GateDecision.ShowGamePrompt)
        assertEquals(TargetApp.INSTAGRAM, (decision as GateDecision.ShowGamePrompt).app)
    }

    @Test
    fun `shows study cooldown when 25-min study lock is active`() {
        val snapshot = DailyQuotaSnapshot(
            dateKey = "2026-12-04",
            studyGamesPlayed = 1,
            reelsSecondsRemaining = 300,
            studyLockUntilEpochMillis = 61_000L
        )
        val decision = policy.evaluate("com.google.android.youtube", snapshot, nowMillis = 1_000L)

        assertEquals(
            GateDecision.ShowStudyCooldown(
                app = TargetApp.YOUTUBE,
                studySecondsRemaining = 60,
                reelsSecondsWaiting = 300
            ),
            decision
        )
    }

    @Test
    fun `allows reels after study lock expires and reels time remains`() {
        val snapshot = DailyQuotaSnapshot(
            dateKey = "2026-12-04",
            studyGamesPlayed = 1,
            reelsSecondsRemaining = 240,
            studyLockUntilEpochMillis = 60_000L
        )
        val decision = policy.evaluate("com.instagram.android", snapshot, nowMillis = 60_001L)

        assertEquals(
            GateDecision.AllowReels(TargetApp.INSTAGRAM, reelsSecondsRemaining = 240),
            decision
        )
    }

    @Test
    fun `shows daily limit reached after 6 games when reels hits 0`() {
        val snapshot = DailyQuotaSnapshot(
            dateKey = "2026-12-04",
            normalGamesPlayed = 3,
            studyGamesPlayed = 3,
            reelsSecondsRemaining = 0,
            studyLockUntilEpochMillis = 0L
        )
        val decision = policy.evaluate("com.instagram.android", snapshot, nowMillis = 100_000L)

        assertTrue(decision is GateDecision.ShowDailyLimitReached)
    }

    @Test
    fun `hides overlay for self package and unrelated apps`() {
        val snapshot = DailyQuotaSnapshot(dateKey = "2026-12-04")
        assertEquals(
            GateDecision.HideOverlay,
            policy.evaluate("com.earnyourscroll.app", snapshot, 1_000L)
        )
        assertEquals(
            GateDecision.HideOverlay,
            policy.evaluate("com.android.launcher3", snapshot, 1_000L)
        )
        assertEquals(GateDecision.HideOverlay, policy.evaluate(null, snapshot, 1_000L))
    }
}
