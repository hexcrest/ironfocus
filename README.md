# IronFocus

**Strict Focus Lockdown & 4-Level Cascading Goal Tracker for Android**

[![Download Release APK](https://img.shields.io/badge/Releases-Download%20IronFocus.apk-F59E0B?style=for-the-badge&logo=android)](https://github.com/subranova/ironfocus/releases/latest)
[![Android 9+](https://img.shields.io/badge/Android-9.0%2B%20(API%2028--35)-10B981?style=for-the-badge)](https://github.com/subranova/ironfocus)
[![Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin)](https://github.com/subranova/ironfocus)

IronFocus is an OLED-dark native Android productivity application (`com.ironfocus.app`) built with **Kotlin** and **Jetpack Compose** that pairs a **4-level cascading goal hierarchy** with an **un-dismissible strict phone lockdown**—while ensuring **incoming phone calls always remain reachable**.

---

## Download Prebuilt APK

Download the signed universal **`IronFocus.apk`** directly from the **[GitHub Releases](https://github.com/subranova/ironfocus/releases/latest)** page.

- **Version:** `1.0.1` (Build `2`)
- **Compatibility:** Android 9.0 Pie (API 28) – Android 15 (API 35)
- **ABIs:** Universal (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`)
- **APK Size:** `44,456,534` bytes (~42.4 MB)
- **SHA-256 (`IronFocus.apk`):**
  ```text
  712EC351A861ABDF4E7338C81CC4752B388F28E0A3412D5C281F44A836BD429C
  ```

---

## Features

### 1. 4-Level Cascading Goal & Progress Tracker
- **Goal Hierarchy:** **Yearly Goals** → **Monthly Milestones** → **Weekly Sprints** → **Daily Tasks**
- **Automatic Rollup:** Completing, adding, or removing Daily Tasks recalculates progress percentages upward across Week, Month, and Year in real time.
- **Dashboard Rings:** Four animated circular progress rings showing live completion for **Today**, **This Week**, **This Month**, and **This Year**.
- **Interactive Task List:** Swipe right to complete, swipe left to delete, set priority tags (`High`, `Medium`, `Low`), and launch a task-linked **Lock & Focus** session in one tap.

### 2. Strict Phone Lockdown (Incoming Calls Allowed)
- **One-Tap Lock Launcher:** Quick preset chips (`15m`, `30m`, `1h`, `2h`, `4h`) plus a custom hours/minutes picker.
- **Total Lockdown Overlay:** Full-screen OLED-black `WindowManager` (`TYPE_APPLICATION_OVERLAY`) `ComposeView` with immersive sticky mode, paired with an `AccessibilityService` guard blocking Back, Home, Recents, Notification Shade pull-down, Settings, and other apps.
- **Incoming Calls Exception:** Monitors `TelephonyCallback.CallStateListener` (API 31+) and `PhoneStateListener` (API 28–30). When `CALL_STATE_RINGING` or `CALL_STATE_OFFHOOK` occurs, the overlay hides automatically (`View.GONE`) so native call screens work normally, and immediately re-engages (`View.VISIBLE`) on `CALL_STATE_IDLE`.
- **Anti-Cheat Monotonic Timer:** Uses `SystemClock.elapsedRealtime()` so changing system date/time cannot bypass the lock.
- **Reboot Survival:** Direct-Boot aware (`LOCKED_BOOT_COMPLETED` / `BOOT_COMPLETED`) state stored in Device-Protected Storage re-locks immediately if the phone is restarted mid-session.
- **High-Friction Emergency Exit:** Hidden emergency unlock requiring either a continuous **60-second press-and-hold** without lifting your finger or typing a randomized **40-character passkey** (paste blocked).

### 3. Smart Productivity Tools
- **Task-Linked Focus Sessions:** Logs focused minutes to the linked task and optionally auto-completes it upon timer completion.
- **Recurring Auto-Lock Schedules:** Daily/weekly focus or sleep windows scheduled via `AlarmManager.setExactAndAllowWhileIdle()`.
- **Emergency App Whitelist:** Defaults to **Calls Only** (locked against edits during active sessions), with an option to whitelist up to **2 utility apps** (e.g., Calculator).
- **Focus Analytics:** Tracks total hours locked, completed sessions, blocked distraction attempts, active/best streaks, 7-day focus bar chart, and a scrollable 364-day yearly contribution heatmap.
- **Guided Permission Wizard:** First-launch onboarding with one-tap links to Overlay, Accessibility, Phone State, Battery Optimization, Notifications, and Device Admin settings.

---

## Tech Stack & Architecture
- **Language & UI:** Kotlin 2.0, Jetpack Compose (Material 3 OLED Dark Theme)
- **Architecture:** MVVM + Clean Architecture (`data`, `domain`, `di`, `service`, `receiver`, `ui`)
- **DI & Persistence:** Hilt, Room Database, Jetpack DataStore, Device-Protected Storage, Coroutines & `StateFlow`

---

## Permissions Explained

| Permission / Capability | Purpose |
| :--- | :--- |
| `SYSTEM_ALERT_WINDOW` | Renders the un-dismissible full-screen focus overlay. |
| `BIND_ACCESSIBILITY_SERVICE` | Blocks switching to distracting apps, Settings, Recents, and Notification Shade while locked. |
| `READ_PHONE_STATE` | Detects incoming and active phone calls so the overlay hides during calls. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prevents OEM battery savers from killing active lockdown timers. |
| `POST_NOTIFICATIONS` | Shows the persistent foreground lockdown timer notification. |
| `BIND_DEVICE_ADMIN` | Optional anti-uninstall safeguard while a focus session is active. |
| `RECEIVE_BOOT_COMPLETED` | Re-engages active locks and recurring schedules after reboot. |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | Fires scheduled recurring auto-lock windows on time. |

---

## How to Uninstall

Because **Device Admin** protects against accidental removal during focus sessions, Android blocks uninstalling while IronFocus remains an active Device Administrator:

- **In-App (v1.0.1+):** Open **IronFocus → Settings → Uninstall & Device Admin** (enabled when no lock session is active) and tap **Uninstall IronFocus**.
- **Via Android Settings:** Go to **Settings → Security & privacy → More security settings → Device admin apps** (or search **Device admin apps**), deactivate **IronFocus**, then uninstall normally.

---

## Build from Source

### Prerequisites
- JDK 17
- Android SDK (`compileSdk 35`, `build-tools 35.0.0`)

### Build Commands
1. Clone the repository:
   ```bash
   git clone https://github.com/subranova/ironfocus.git
   cd ironfocus
   ```
2. Build a debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/IronFocus-debug.apk`
3. To build a signed release APK, generate a keystore at `app/ironfocus.jks` using `keytool` (matching `signingConfigs.release` in `app/build.gradle.kts`) and run:
   ```bash
   ./gradlew assembleRelease
   ```
   Output: `app/build/outputs/apk/release/IronFocus.apk`
