# FocusLock — Android App Blocker with 1-Week Commitment Lock

**FocusLock** is a free, open-source native Android application (Kotlin + Jetpack Compose + Material 3) that blocks selected apps on flexible schedules, tracks daily usage, blocks apps **instantly even while they are open**, and locks all edit/unblock buttons for a full **7 days (1 week)** once committed.

---

## Download & Install (Free APK)

1. Go to the [**Releases**](../../releases/latest) page of this repository.
2. Download **`FocusLock-v1.0.0.apk`** (or `FocusLock.apk`) to your Android phone (Android 8.0 / API 26 or newer).
3. Tap the downloaded APK file. If prompted, allow your browser or file manager to **Install unknown apps**.
4. Open **FocusLock**, go to the **Settings** tab, and enable the 3 required permissions:
   - **Usage Access** (tracks daily screen time & detects active apps)
   - **Display Over Other Apps** (shows the full-screen blocking shield immediately)
   - **Accessibility Service** (`FocusLock App Blocker` — instant launch blocking)
5. *(Optional, recommended)* Enable **Unrestricted Battery** and **Prevent Uninstall (Device Admin)** for stronger commitment protection.

---

## Key Features

1. **Flexible Scheduled Blocking** (`BlockingEngine.kt`)
   - **Daily** time window (supports overnight ranges such as `22:00 – 06:00`)
   - **Specific Days of Week** (e.g., Mon–Fri work hours)
   - **Specific Calendar Date** (`YYYY-MM-DD` with start/end window)
   - **Daily Usage Limit** (blocks for the rest of the day once today's tracked foreground usage reaches your limit)
2. **Instant Block (Even While In Use)** (`AppMonitorService.kt` + `FocusAccessibilityService.kt`)
   - `FocusAccessibilityService` intercepts app launches immediately on `TYPE_WINDOW_STATE_CHANGED`.
   - `AppMonitorService` polls the active foreground app every **1 second**, so an app that is **already open on screen** is blocked immediately when you tap **Instant Block**, when a schedule begins, or when a daily limit hits.
   - Pressing Back on the full-screen blocking shield always sends you to the Home launcher.
3. **Real-Time App Usage Tracking** (`UsageTracker.kt` + `UsageTab.kt`)
   - Tracks daily screen time per app from midnight via Android's `UsageStatsManager`.
   - Displays progress bars toward each app's daily limit and lets you add a daily limit directly from any app row.
4. **7-Day (1-Week) Commitment Lock** (`FocusRepository.kt`)
   - When you finish configuring your rules, tap **Lock & Commit for 1 Week**.
   - During the next **7 full days (168 hours)**, all **toggle, edit, delete, add-rule, and unblock buttons are disabled** with a live countdown.
   - **Tamper resistance:** Elapsed lock time is tracked using both wall-clock time (`System.currentTimeMillis()`) and monotonic device uptime (`SystemClock.elapsedRealtime()`), anchored across reboots by `BootReceiver`.
   - **After 1 full week finishes:** Blocking **continues automatically** — nothing unblocks itself — and the reschedule/edit buttons become **enabled again** so you can adjust your rules and start the next 1-week lock.
5. **Hardening**
   - Optional **Device Admin** (`FocusDeviceAdminReceiver`) to prevent casual uninstallation during a locked week.
   - **Unrestricted Battery** prompt so Android does not pause background enforcement.

---

## Build from Source

1. Open this folder in **Android Studio** (JDK 17+, Android SDK 35).
2. Let Gradle sync dependencies.
3. Build via **Build → Build Bundle(s) / APK(s) → Build APK(s)**, or run:
   ```bash
   ./gradlew assembleDebug
   ```
4. The installable APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Automated GitHub Releases

This repo includes [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml). Whenever you push a version tag such as `v1.0.0`, GitHub Actions automatically builds `FocusLock.apk` and publishes it on the **Releases** page for anyone to download.

```bash
git tag v1.0.0
git push origin v1.0.0
```

## License

Released under the [MIT License](LICENSE). Free for personal and open-source use.
