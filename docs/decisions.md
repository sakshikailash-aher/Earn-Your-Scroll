# Architectural Decisions

- **ADR-01 (Mobile Stack):** Core blocker/overlay/timer uses **Kotlin + Jetpack Compose** (`minSdk 26`). A MERN web app cannot query `UsageStatsManager` or draw `SYSTEM_ALERT_WINDOW` overlays on Android.
- **ADR-02 (Phased Scope):** Phase 1 (Overlay + Detection) implemented; now implementing **Phase 2 (Quota Engine, Games, 25-min Timer, Custom MCQ Bank)**; **Phase 3 (Optional MERN sync + Cloudflare DNS/Workers)** follows if desired.
- **ADR-03 (Detection Scope):** Uses `UsageStatsManager.queryEvents()` inside a Foreground Service watching `com.instagram.android` and `com.google.android.youtube`.
- **ADR-04 (Harness Separation):** Pure business logic (`TargetAppPolicy`, `DailyQuotaEngine`, `SlidingPuzzleEngine`, `StudyQuizEngine`) lives in pure Kotlin classes without `android.*` dependencies so JVM unit tests run fast without a device.
- **ADR-05 (Safety Escape Hatch):** Overlay includes a `"Wapas Home Jao"` action so the user is never soft-locked.
- **ADR-06 (Quota & Min-Study Enforcement):** Max `6` games/day (`30` min reels). Min `3` study games is enforced by capping normal games at `3` (`MAX_GAMES - MIN_STUDY_GAMES`). Every completed game grants `5` min reels time and immediately starts a `25`-min `"Ab 25 minute padhai karo"` lock before either reels or the next game can run.
- **ADR-07 (Zero-Dependency Persistence):** Custom MCQs and daily quota state persist via Android `org.json` (`filesDir/study_questions.json`) and `SharedPreferences`, avoiding Room/KSP build complexity while keeping `StudyQuestion` storage cleanly swappable.
- **ADR-08 (Overlay-to-Activity Game Launch):** Interactive games and MCQ editing run inside `MainActivity` (launched from the overlay) so soft keyboards, Compose navigation, and back handling work reliably while the overlay stays hidden on `selfPackageName`.
