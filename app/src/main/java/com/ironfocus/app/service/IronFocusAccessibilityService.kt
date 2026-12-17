package com.ironfocus.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.ironfocus.app.data.preferences.LockPreferencesRepository
import com.ironfocus.app.domain.model.WhitelistMode
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class IronFocusAccessibilityService : AccessibilityService() {

    @Inject lateinit var lockPreferencesRepository: LockPreferencesRepository
    @Inject lateinit var lockdownController: LockdownController

    private var lastBlockedPackage: String = ""
    private var lastBlockedElapsed: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            return
        }

        if (!lockPreferencesRepository.isCurrentlyLockedSync()) return
        val lockState = lockPreferencesRepository.lockState.value
        if (lockState.isCallActive) return

        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString().orEmpty()

        // Always allow IronFocus itself
        if (pkg == applicationContext.packageName) return

        // Always allow active IME / Keyboard so user can type emergency 40-char passkey
        if (isKeyboardPackage(pkg)) return

        // Allow native Telecom / InCallUI packages if a call screen is appearing
        if (isDialerOrCallUiPackage(pkg) && lockPreferencesRepository.lockState.value.isCallActive) return

        // Check user-configured Emergency Utility App Whitelist (up to 2 apps)
        if (lockPreferencesRepository.getWhitelistModeSync() == WhitelistMode.CALLS_AND_UTILITY) {
            val whitelisted = lockPreferencesRepository.getWhitelistedPackagesSync()
            if (whitelisted.contains(pkg)) {
                return
            }
        }

        // Handle SystemUI notification shade / quick settings / recents
        if (pkg == "com.android.systemui") {
            val isShadeOrRecents = cls.contains("StatusBar", ignoreCase = true) ||
                cls.contains("Notification", ignoreCase = true) ||
                cls.contains("QuickSettings", ignoreCase = true) ||
                cls.contains("Recents", ignoreCase = true) ||
                cls.contains("Overview", ignoreCase = true) ||
                cls.contains("Expanded", ignoreCase = true) ||
                cls.contains("GlobalActions", ignoreCase = true)
            if (isShadeOrRecents) {
                recordAttemptAndBlock(pkg, dismissShade = true)
            }
            return
        }

        // Block Settings, Launchers, and every other app
        recordAttemptAndBlock(pkg, dismissShade = false)
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun recordAttemptAndBlock(pkg: String, dismissShade: Boolean) {
        val now = SystemClock.elapsedRealtime()
        val isMeaningfulApp = pkg != "com.android.systemui" && !pkg.contains("launcher", ignoreCase = true)
        if (isMeaningfulApp && (pkg != lastBlockedPackage || now - lastBlockedElapsed > 1200L)) {
            lastBlockedPackage = pkg
            lastBlockedElapsed = now
            lockPreferencesRepository.incrementBlockedAttempt()
        }

        if (dismissShade) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
            } else {
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        } else {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }

        lockdownController.setWhitelistedAppActive(false)
        lockdownController.assertOverlay()
    }

    private fun isKeyboardPackage(pkg: String): Boolean {
        val defaultIme = runCatching {
            Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
                ?.substringBefore('/')
        }.getOrNull()
        if (defaultIme != null && pkg == defaultIme) return true
        return pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("gboard", ignoreCase = true) ||
            pkg.contains("swiftkey", ignoreCase = true) ||
            pkg.contains("keyboard", ignoreCase = true)
    }

    private fun isDialerOrCallUiPackage(pkg: String): Boolean {
        return pkg.contains("incallui", ignoreCase = true) ||
            pkg.contains("dialer", ignoreCase = true) ||
            pkg == "com.android.server.telecom" ||
            pkg == "com.android.phone"
    }
}
