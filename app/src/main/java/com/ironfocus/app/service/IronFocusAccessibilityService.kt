package com.ironfocus.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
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

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set
    }

    @Inject lateinit var lockPreferencesRepository: LockPreferencesRepository
    @Inject lateinit var lockdownController: LockdownController

    private var lastBlockedPackage: String = ""
    private var lastBlockedElapsed: Long = 0L
    private var lastAssertElapsed: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isConnected = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        isConnected = false
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        try {
            handleAccessibilityEvent(event)
        } catch (_: Throwable) {
            // Never allow an unhandled exception to put the AccessibilityService into a malfunctioning state
        }
    }

    private fun handleAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val state = lockPreferencesRepository.readPersistedLockState()
        if (!state.isLocked) return

        // If the lock timer already expired while service was idle, let LockdownService finalize cleanly
        if (state.remainingMillis <= 0L) {
            throttledAssertOverlay()
            return
        }

        if (state.isCallActive) return

        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        val cls = event.className?.toString().orEmpty()

        // Always allow IronFocus itself
        if (pkg == applicationContext.packageName) return

        // Always allow active IME / Keyboard so user can type emergency 40-char passkey
        if (isKeyboardPackage(pkg)) return

        // Check user-configured Emergency Utility App Whitelist (up to 2 apps)
        if (lockPreferencesRepository.getWhitelistModeSync() == WhitelistMode.CALLS_AND_UTILITY) {
            val whitelisted = lockPreferencesRepository.getWhitelistedPackagesSync()
            if (whitelisted.contains(pkg)) {
                return
            }
        }

        // Handle SystemUI notification shade / quick settings / recents / power menu
        if (pkg == "com.android.systemui") {
            val isShadeOrRecents = cls.contains("StatusBar", ignoreCase = true) ||
                cls.contains("NotificationShade", ignoreCase = true) ||
                cls.contains("QuickSettings", ignoreCase = true) ||
                cls.contains("Recents", ignoreCase = true) ||
                cls.contains("Overview", ignoreCase = true) ||
                cls.contains("GlobalActions", ignoreCase = true)
            if (isShadeOrRecents) {
                dismissShadeOrRecents()
                throttledAssertOverlay()
            }
            return
        }

        // If already on the home launcher, just ensure our overlay is asserted without spamming HOME
        if (isLauncherPackage(pkg)) {
            throttledAssertOverlay()
            return
        }

        // Block Settings and all other non-whitelisted apps
        val now = SystemClock.elapsedRealtime()
        if (pkg != lastBlockedPackage || now - lastBlockedElapsed > 1200L) {
            lastBlockedPackage = pkg
            lastBlockedElapsed = now
            lockPreferencesRepository.incrementBlockedAttempt()
        }

        performGlobalAction(GLOBAL_ACTION_HOME)
        throttledAssertOverlay()
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun dismissShadeOrRecents() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)) {
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        } else {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    private fun throttledAssertOverlay() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastAssertElapsed >= 750L) {
            lastAssertElapsed = now
            lockdownController.assertOverlay()
        }
    }

    private fun isLauncherPackage(pkg: String): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val defaultLauncher = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.resolveActivity(homeIntent, 0)
            }?.activityInfo?.packageName
        }.getOrNull()
        if (defaultLauncher != null && pkg == defaultLauncher) return true
        return pkg.contains("launcher", ignoreCase = true) || pkg == "com.miui.home"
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
}
