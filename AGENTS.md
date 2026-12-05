# Earn Your Scroll — Harness & Repo Guide

> Code is the primary source of truth. Keep `docs/` brief and synced only when decisions or scope change.

## Repo Map
- `docs/prompt.md` — Original user prompt & immutable product rules.
- `docs/decisions.md` — Architectural decisions (ADRs).
- `docs/todo.md` — Phased delivery checklist.
- `docs/run-on-phone.md` — Real Android phone setup & permissions walkthrough.
- `android/` — Kotlin + Jetpack Compose Android app (overlay, detection, games, 25-min timer).
- `web/` — Next.js (`vinext`) + Cloudflare Workers companion dashboard & API (`cf`).

## Verification Harness (Run Before Claiming Done)
- **Android (`android/`):** `./gradlew testDebugUnitTest`, `./gradlew lintDebug`, `./gradlew assembleDebug`, plus device smoke test via `adb`.
- **Web (`web/`):** `node --test lib/earnYourScroll.test.ts`, `npx cf workers types`, `npx tsc --noEmit`, `npm run build`, and local `vite preview` route smoke check.
