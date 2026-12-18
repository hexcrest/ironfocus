<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="112" height="112" alt="IronFocus Icon" />

# IronFocus

**Strict Focus Lockdown & 4-Level Cascading Goal Tracker for Android**

[![Release](https://img.shields.io/github/v/release/hexcrest/ironfocus?style=flat-square&logo=github&label=Release&color=F59E0B)](https://github.com/hexcrest/ironfocus/releases/latest)
[![Download APK](https://img.shields.io/badge/Download-IronFocus.apk-F59E0B?style=flat-square&logo=android&logoColor=white)](https://github.com/hexcrest/ironfocus/releases/latest)
[![Android](https://img.shields.io/badge/Android-9.0%2B%20(API%2028--35)-10B981?style=flat-square&logo=android&logoColor=white)](https://github.com/hexcrest/ironfocus)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0%20%7C%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://github.com/hexcrest/ironfocus)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Hilt%20%2B%20Room-38BDF8?style=flat-square)](https://github.com/hexcrest/ironfocus)

<p>
  <a href="#-download-prebuilt-apk">Download APK</a> •
  <a href="#-core-features">Features</a> •
  <a href="#-tech-stack--architecture">Architecture</a> •
  <a href="#-permissions-explained">Permissions</a> •
  <a href="#-build-from-source">Build from Source</a>
</p>

</div>

---

**IronFocus** (`com.ironfocus.app`) is an OLED-dark native Android productivity app built with **Kotlin** and **Jetpack Compose**. It combines a **4-level cascading goal system** with an **un-dismissible strict phone lockdown**—blocking distracting apps, Settings, and notification shade while keeping **incoming phone calls reachable at all times**.

---

## 📦 Download Prebuilt APK

> [!TIP]
> Grab the signed universal **`IronFocus.apk`** from **[GitHub Releases](https://github.com/hexcrest/ironfocus/releases/latest)** — one APK runs on any Android 9+ device (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`).

| Property | Value |
| :--- | :--- |
| **Artifact** | `IronFocus.apk` (`v1.0.6`, Build `7`) |
| **Android Compatibility** | Android 9.0 Pie (API 28) → Android 16 (API 36) |
| **Supported ABIs** | Universal (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) |
| **File Size** | `44,522,622` bytes (~42.5 MB) |
| **SHA-256** | `35AF38745DD8A9A7283F3587C13151AAEF78B445CFFFC1E974CA19CEFDEF5561` |

---

## ✨ Core Features

<table>
<tr>
<td width="50%" valign="top">

### 🎯 4-Level Cascading Goals
- **Hierarchy:** `Yearly Goals` → `Monthly Milestones` → `Weekly Sprints` → `Daily Tasks`
- **Live Rollup:** Completing or editing a Daily Task automatically recalculates progress percentages upward across **Week**, **Month**, and **Year**.
- **Dashboard Rings:** Four animated circular progress rings for **Today**, **This Week**, **This Month**, and **This Year**.
- **Interactive Tasks:** Swipe right to complete, swipe left to delete, tag priority (`High`, `Medium`, `Low`), and tap **Lock & Focus** directly on any task.

</td>
<td width="50%" valign="top">

### 🔒 Strict Lockdown (Calls Allowed)
- **One-Tap & Custom Launch:** Presets (`15m`, `30m`, `1h`, `2h`, `4h`) + custom **Hours : Minutes : Seconds** picker down to 1 second.
- **Full-Screen Overlay:** OLED-black `WindowManager` (`TYPE_APPLICATION_OVERLAY`) `ComposeView` + isolated `:accessibility` process guard blocking Back, Home, Recents, Notification Shade, Settings, and other apps.
- **Incoming Calls Exception:** Automatically hides the overlay during `CALL_STATE_RINGING` and `CALL_STATE_OFFHOOK`, then re-locks instantly on `CALL_STATE_IDLE`.
- **Anti-Cheat & Reboot Survival:** Uses monotonic `SystemClock.elapsedRealtime()` + Direct-Boot recovery (`LOCKED_BOOT_COMPLETED`).
- **Unbreakable Timer Mode:** No early cancel button during active lockdowns—device unlocks automatically when the countdown finishes.

</td>
</tr>
</table>

### ⚡ Additional Smart Capabilities
- **Task-Linked Sessions:** Logs focused minutes directly to the active Daily Task and optionally auto-completes it when the timer finishes.
- **Recurring Auto-Lock Schedules:** Daily/weekly deep-work or sleep lock windows powered by `AlarmManager.setExactAndAllowWhileIdle()`.
- **Emergency App Whitelist:** Locked against edits during active sessions; defaults to **Calls Only** with an option to allow up to **2 utility apps** (e.g., Calculator).
- **Focus Analytics:** Total hours locked, sessions completed, blocked distraction attempts, active/best streaks, 7-day bar chart, and a scrollable 364-day yearly contribution heatmap.
- **Guided Permission Wizard:** First-launch onboarding with one-tap links to every required Android system setting.
- **In-App GitHub Updates:** One-tap **Check for Updates** in Settings queries `hexcrest/ironfocus` Releases, downloads the latest `IronFocus.apk` with live progress, and launches the Android installer.

---

## 🧱 Tech Stack & Architecture

| Layer | Technology |
| :--- | :--- |
| **UI & Design** | Jetpack Compose, Material 3 (Pure OLED `#000000` / `#0D1117` Dark Theme), Custom Vector Adaptive Icon |
| **Architecture** | MVVM + Clean Architecture (`data`, `domain`, `di`, `service`, `receiver`, `ui`) |
| **Concurrency & DI** | Kotlin Coroutines, `StateFlow`, Dagger Hilt |
| **Persistence** | Room Database, Jetpack DataStore, Direct-Boot Device-Protected Storage |
| **System Enforcement** | `FOREGROUND_SERVICE_SPECIAL_USE`, `WindowManager` Overlay, `AccessibilityService`, `TelephonyCallback` / `PhoneStateListener`, `DeviceAdminReceiver`, `AlarmManager` |

---

## 🛡️ Permissions Explained

<details>
<summary>Click to view all Android system permissions used by IronFocus</summary>

| Permission / Capability | Purpose |
| :--- | :--- |
| `SYSTEM_ALERT_WINDOW` | Renders the full-screen un-dismissible focus overlay. |
| `BIND_ACCESSIBILITY_SERVICE` | Detects and blocks switching to distracting apps, Settings, Recents, and Notification Shade while locked. |
| `READ_PHONE_STATE` | Detects incoming and active phone calls so the overlay hides automatically for calls. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prevents OEM battery savers from killing active lockdown timers. |
| `POST_NOTIFICATIONS` | Shows the persistent foreground lockdown timer notification. |
| `BIND_DEVICE_ADMIN` | Optional anti-uninstall safeguard while a focus session is active. |
| `RECEIVE_BOOT_COMPLETED` | Re-engages active locks and recurring schedules after reboot. |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | Fires scheduled recurring auto-lock windows on time. |
| `INTERNET` & `REQUEST_INSTALL_PACKAGES` | Checks GitHub Releases for app updates and installs downloaded `IronFocus.apk` packages on user tap. |

</details>

---

## 📲 Installation & Uninstall

### Installing
1. Download **`IronFocus.apk`** from **[Releases](https://github.com/hexcrest/ironfocus/releases/latest)**.
2. Open the `.apk` file on your Android device and allow **Install unknown apps** if prompted.
3. Complete the **Guided Permission Wizard** on first launch.

### Uninstalling
> [!IMPORTANT]
> Android blocks uninstalling any app while **Device Admin** is active—even when no lock session is running.

- **In-App (`v1.0.1+`):** Open **IronFocus → Settings → Uninstall & Device Admin** (enabled whenever unlocked) and tap **Uninstall IronFocus**.
- **Via Android Settings:** Go to **Settings → Security & privacy → More security settings → Device admin apps** (or search **Device admin apps**), deactivate **IronFocus**, then uninstall normally.

---

## 🛠️ Build from Source

<details>
<summary>Click to view local build instructions</summary>

### Prerequisites
- **JDK 17**
- **Android SDK** (`compileSdk 35`, `build-tools 35.0.0`)

### Commands
1. Clone the repository:
   ```bash
   git clone https://github.com/hexcrest/ironfocus.git
   cd ironfocus
   ```
2. Build a debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/IronFocus-debug.apk`
3. Build a signed release APK (after creating your keystore at `app/ironfocus.jks` via `keytool`):
   ```bash
   ./gradlew assembleRelease
   ```
   Output: `app/build/outputs/apk/release/IronFocus.apk`

</details>
