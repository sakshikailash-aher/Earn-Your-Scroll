# Run on Real Android Phone — Earn Your Scroll

## 1. Prerequisites (PC Setup)
1. Install **Android Studio** (includes Android SDK 35, Gradle, and `adb`).
2. Open `android/` folder in Android Studio and let Gradle sync finish.
3. On your Android phone:
   - **Settings -> About phone -> Tap "Build number" 7 times** to enable **Developer options**.
   - **Settings -> Developer options -> Enable USB debugging**.
   - Connect phone via USB cable and tap **Allow USB debugging**.

## 2. Build, Test & Install
From Android Studio: click **Run** (green play button) with your phone selected.

Or from terminal (`android/` directory):
```powershell
.\gradlew testDebugUnitTest lintDebug assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## 3. Required Permissions (Kaise On Karein)
Open **Earn Your Scroll** on your phone and grant permissions from the home cards:

1. **Usage Access (`PACKAGE_USAGE_STATS`)**
   - Tap **Open Settings** -> find **Earn Your Scroll** -> turn ON **Permit usage access**.
   - *Android 13+ sideload note:* Agar toggle greyed-out dikhe, to **Settings -> Apps -> Earn Your Scroll -> top-right 3 dots (`⋮`) -> Allow restricted settings** on karein, phir wapas Usage Access on karein.
2. **Display Over Other Apps (`SYSTEM_ALERT_WINDOW`)**
   - Tap **Allow Overlay** -> turn ON **Allow display over other apps**.
3. **Notifications (`POST_NOTIFICATIONS`, Android 13+)**
   - Tap **Allow** -> allow notification permission for live timer & foreground service.
4. **Battery Optimization (Recommended, Xiaomi/Realme/Vivo/Samsung)**
   - Tap **Disable Limit** -> set to **Unrestricted** so background monitoring stays alive.

## 4. End-to-End Smoke Test
1. Tap **Manage My Study MCQs** -> add your own questions (or tap **+5 Sample**).
2. Tap **Start Guard** -> persistent notification `"Earn Your Scroll Active"` appears.
3. Open **Instagram** or **YouTube** -> `"Pehle ek game khelo"` overlay appears (`00:00` reels balance).
4. Choose **Normal Game** (solve 3x3 puzzle within 2 min) or **Study Game** (score `>= 70%`).
5. On win -> `+5 min` reels balance is credited and **25-minute `"Ab 25 minute padhai karo"`** lock starts immediately.
6. During the 25-min timer, opening Instagram/YouTube shows the live study countdown; after 25 min, your 5 min reels time unlocks and counts down while watching.
