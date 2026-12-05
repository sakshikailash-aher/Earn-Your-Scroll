# TODO

## Phase 0 — Docs & Harness
- [x] `AGENTS.md`, `docs/prompt.md`, `docs/decisions.md`, `docs/todo.md`

## Phase 1 — Overlay + Detection (`android/`)
- [x] Jetpack Compose project scaffold, `TargetAppPolicy` + unit tests
- [x] Permissions onboarding screen (`PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS`, Battery Optimization)
- [x] `UsageMonitorService` + `OverlayController` (`WindowManager` + Compose UI)
- [x] `docs/run-on-phone.md`

## Phase 2 — Games, Quota & 25-Min Study Timer (`android/`)
- [x] `DailyQuotaEngine`, `SlidingPuzzleEngine`, `StudyQuizEngine` + JVM unit tests
- [x] Persistent `ScrollStateStore` & `StudyQuestionStore`
- [x] Compose screens (`NormalGameScreen`, `StudyGameScreen`, `QuestionBankScreen`, `HomeScreen`) + service wiring
- [ ] Local Android build/test & real-phone verification (requires Android Studio / Android SDK on PC)

## Phase 3 — Web Companion on Cloudflare Workers (`web/`)
- [x] `create-vinext-app` scaffold (`cloudflare.config.ts` with observability logs + traces, `vite.config.ts`)
- [x] `lib/earnYourScroll.ts` + `lib/earnYourScroll.test.ts` (4/4 unit tests passing)
- [x] Interactive web dashboard (`EarnYourScrollDashboard.tsx`) + `/api/health` & `/api/rules`
- [x] `cf workers types`, `tsc --noEmit`, and `npm run build` passing
- [ ] Deploy to Cloudflare Workers (`npx cf auth login` or `npx cf deploy --temporary-account`)
