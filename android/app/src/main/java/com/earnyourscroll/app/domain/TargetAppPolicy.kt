package com.earnyourscroll.app.domain

/** Apps intercepted before the user earns scroll time. */
enum class TargetApp(val packageName: String, val displayName: String) {
    INSTAGRAM("com.instagram.android", "Instagram"),
    YOUTUBE("com.google.android.youtube", "YouTube");

    companion object {
        fun fromPackageName(packageName: String?): TargetApp? =
            entries.firstOrNull { it.packageName == packageName }
    }
}

sealed interface GateDecision {
    data object HideOverlay : GateDecision
    data class AllowReels(
        val app: TargetApp,
        val reelsSecondsRemaining: Int
    ) : GateDecision
    data class ShowGamePrompt(
        val app: TargetApp,
        val snapshot: DailyQuotaSnapshot
    ) : GateDecision
    data class ShowStudyCooldown(
        val app: TargetApp,
        val studySecondsRemaining: Int,
        val reelsSecondsWaiting: Int
    ) : GateDecision
    data class ShowDailyLimitReached(
        val app: TargetApp,
        val snapshot: DailyQuotaSnapshot
    ) : GateDecision
}

/**
 * Pure Kotlin gate policy deciding whether the foreground app should be blocked,
 * locked in 25-min study cooldown, or allowed to consume earned reels seconds.
 */
class TargetAppPolicy(
    private val selfPackageName: String = "com.earnyourscroll.app"
) {
    fun evaluate(
        foregroundPackage: String?,
        snapshot: DailyQuotaSnapshot,
        nowMillis: Long
    ): GateDecision {
        if (foregroundPackage.isNullOrBlank() || foregroundPackage == selfPackageName) {
            return GateDecision.HideOverlay
        }

        val target = TargetApp.fromPackageName(foregroundPackage) ?: return GateDecision.HideOverlay

        if (snapshot.isStudyLocked(nowMillis)) {
            return GateDecision.ShowStudyCooldown(
                app = target,
                studySecondsRemaining = snapshot.studyLockSecondsRemaining(nowMillis),
                reelsSecondsWaiting = snapshot.reelsSecondsRemaining
            )
        }

        if (snapshot.canWatchReels(nowMillis)) {
            return GateDecision.AllowReels(
                app = target,
                reelsSecondsRemaining = snapshot.reelsSecondsRemaining
            )
        }

        if (snapshot.remainingGamesToday <= 0) {
            return GateDecision.ShowDailyLimitReached(
                app = target,
                snapshot = snapshot
            )
        }

        return GateDecision.ShowGamePrompt(
            app = target,
            snapshot = snapshot
        )
    }
}
