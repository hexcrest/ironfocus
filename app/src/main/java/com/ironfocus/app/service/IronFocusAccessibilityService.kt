package com.ironfocus.app.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.ironfocus.app.data.preferences.CrossProcessLockState
import com.ironfocus.app.domain.model.WhitelistMode

class IronFocusAccessibilityService : AccessibilityService() {

    private var lastBlockedPackage: String = ""
    private var lastBlockedElapsed: Long = 0L
    private var lastAssertElapsed: Long = 0L
    private var cachedLauncherPackage: String? = null
    private var cachedImePackage: String? = null
    private var lastPackageCacheRefresh: Long = 0L
    private var isReceiverRegistered: Boolean = false

    private val lockIpcReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == CrossProcessLockState.ACTION_LOCK_IPC_UPDATED) {
                CrossProcessLockState.read(this@IronFocusAccessibilityService, forceReload = true)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        runCatching {
            refreshPackageCaches()
            CrossProcessLockState.read(this, forceReload = true)
            if (!isReceiverRegistered) {
                val filter = IntentFilter(CrossProcessLockState.ACTION_LOCK_IPC_UPDATED)
                ContextCompat.registerReceiver(
                    this,
                    lockIpcReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                isReceiverRegistered = true
            }
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        unregisterIpcReceiverSafely()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        unregisterIpcReceiverSafely()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        try {
            handleAccessibilityEvent(event)
        } catch (_: Throwable) {
            // Never let any exception crash or malfunction the AccessibilityService
        }
    }

    private fun handleAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val state = CrossProcessLockState.read(this)
        if (!state.isLocked || state.isCallActive) return

        val now = SystemClock.elapsedRealtime()
        if (state.endElapsedRealtime <= now) {
            // Lock timer has already reached 0; do not block or trigger overlay
            return
        }

        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        val cls = event.className?.toString().orEmpty()

        // Always allow IronFocus itself
        if (pkg == applicationContext.packageName) return

        if (now - lastPackageCacheRefresh > 30_000L) {
            refreshPackageCaches()
        }

        // Always allow active IME / Keyboard
        if (isKeyboardPackage(pkg)) return

        // Check user-configured Emergency Utility App Whitelist (up to 2 apps)
        if (state.whitelistMode == WhitelistMode.CALLS_AND_UTILITY) {
            if (state.whitelistPackages.contains(pkg)) {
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

        // If already on the home launcher, just ask LockdownService to show overlay without spamming HOME
        if (isLauncherPackage(pkg)) {
            throttledAssertOverlay()
            return
        }

        // Block Settings and all other non-whitelisted apps
        if (pkg != lastBlockedPackage || now - lastBlockedElapsed > 1200L) {
            lastBlockedPackage = pkg
            lastBlockedElapsed = now
            runCatching {
                sendBroadcast(
                    Intent(CrossProcessLockState.ACTION_INCREMENT_BLOCKED_IPC)
                        .setPackage(packageName)
                )
            }
        }

        performGlobalAction(GLOBAL_ACTION_HOME)
        throttledAssertOverlay()
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun unregisterIpcReceiverSafely() {
        if (isReceiverRegistered) {
            runCatching { unregisterReceiver(lockIpcReceiver) }
            isReceiverRegistered = false
        }
    }

    private fun refreshPackageCaches() {
        lastPackageCacheRefresh = SystemClock.elapsedRealtime()
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        cachedLauncherPackage = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.resolveActivity(homeIntent, 0)
            }?.activityInfo?.packageName
        }.getOrNull()

        cachedImePackage = runCatching {
            Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
                ?.substringBefore('/')
        }.getOrNull()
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
            runCatching {
                sendBroadcast(
                    Intent(CrossProcessLockState.ACTION_ASSERT_OVERLAY_IPC)
                        .setPackage(packageName)
                )
            }
        }
    }

    private fun isLauncherPackage(pkg: String): Boolean {
        if (cachedLauncherPackage != null && pkg == cachedLauncherPackage) return true
        return pkg.contains("launcher", ignoreCase = true) || pkg == "com.miui.home"
    }

    private fun isKeyboardPackage(pkg: String): Boolean {
        if (cachedImePackage != null && pkg == cachedImePackage) return true
        return pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("gboard", ignoreCase = true) ||
            pkg.contains("swiftkey", ignoreCase = true) ||
            pkg.contains("keyboard", ignoreCase = true)
    }
}
