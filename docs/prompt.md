# Prompt & Product Rules (Source Reference)

- **App:** Earn Your Scroll (Android, Kotlin + Jetpack Compose)
- **Core Idea:** When a student opens Instagram or YouTube Shorts, intercept with a full-screen overlay (`"Pehle ek game khelo"`) and let them earn scroll time by playing a game.

## Locked Rules
1. Daily reels time starts at `0` minutes.
2. Opening Instagram or YouTube triggers full-screen overlay: `"Pehle ek game khelo"`.
3. Two options: **Normal game** or **Study game**.
4. Each completed game = `5` minutes reels time.
5. Max `6` games/day (`30` minutes max reels time).
6. Minimum `3` of `6` games must be **Study games**.
7. After each game, enforce `"Ab 25 minute padhai karo"` timer before next game or reels.

## Games (Phase 2)
- **Normal game:** 2-minute simple puzzle.
- **Study game:** Custom MCQ quiz (user adds own questions); points awarded if `>= 70%` answers are correct.

## Technical Constraints
- App detection via `UsageStatsManager`.
- Overlay via `SYSTEM_ALERT_WINDOW`.
- Phased delivery: **Phase 1 = Overlay + Detection + Run/Permission Guide first**; Phase 2 = Games + Quota + 25-min Timer; Phase 3 = Optional MERN + Cloudflare.
