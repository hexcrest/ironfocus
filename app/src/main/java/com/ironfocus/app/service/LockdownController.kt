package com.ironfocus.app.service

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import com.ironfocus.app.data.preferences.LockPreferencesRepository
import com.ironfocus.app.domain.model.InstalledAppInfo
import com.ironfocus.app.domain.model.PermissionChecklistState
import com.ironfocus.app.receiver.IronFocusDeviceAdminReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LockdownController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val lockPreferencesRepository: LockPreferencesRepository
) {
    fun startLock(
        durationMinutes: Int,
        taskId: Long? = null,
        taskTitle: String = "Deep Focus Session",
        todayProgressPercent: Int = 0
    ) {
        startLockSeconds(
            durationSeconds = durationMinutes.coerceIn(1, 720) * 60L,
            taskId = taskId,
            taskTitle = taskTitle,
            todayProgressPercent = todayProgressPercent
        )
    }

    fun startLockSeconds(
        durationSeconds: Long,
        taskId: Long? = null,
        taskTitle: String = "Deep Focus Session",
        todayProgressPercent: Int = 0
    ) {
        val durationMillis = durationSeconds.coerceIn(1L, 86_400L) * 1_000L
        lockPreferencesRepository.startLockSession(
            durationMillis = durationMillis,
            taskId = taskId,
            taskTitle = taskTitle,
            todayProgressPercent = todayProgressPercent
        )
        val intent = Intent(context, LockdownService::class.java).apply {
            action = LockdownService.ACTION_START_LOCK
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun requestEmergencyUnlock() {
        val intent = Intent(context, LockdownService::class.java).apply {
            action = LockdownService.ACTION_EMERGENCY_UNLOCK
        }
        runCatching { ContextCompat.startForegroundService(context, intent) }
    }

    fun assertOverlay() {
        if (!lockPreferencesRepository.isCurrentlyLockedSync()) return
        if (LockdownService.isRunning) {
            lockPreferencesRepository.emitAssertOverlaySignal()
            return
        }
        val intent = Intent(context, LockdownService::class.java).apply {
            action = LockdownService.ACTION_ASSERT_OVERLAY
        }
        runCatching { ContextCompat.startForegroundService(context, intent) }
    }

    fun setWhitelistedAppActive(isActive: Boolean) {
        if (!lockPreferencesRepository.isCurrentlyLockedSync()) return
        val intent = Intent(context, LockdownService::class.java).apply {
            action = LockdownService.ACTION_SET_WHITELIST_APP_FOREGROUND
            putExtra(LockdownService.EXTRA_WHITELIST_ACTIVE, isActive)
        }
        runCatching { ContextCompat.startForegroundService(context, intent) }
    }

    fun getPermissionChecklist(): PermissionChecklistState {
        val overlay = Settings.canDrawOverlays(context)
        val accessibility = isAccessibilityServiceEnabled()
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val battery = pm.isIgnoringBatteryOptimizations(context.packageName)
        val phoneState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(context, IronFocusDeviceAdminReceiver::class.java)
        val deviceAdmin = dpm.isAdminActive(adminComponent)

        return PermissionChecklistState(
            overlayGranted = overlay,
            accessibilityGranted = accessibility,
            batteryOptimizationIgnored = battery,
            phoneStateGranted = phoneState,
            notificationsGranted = notifications,
            deviceAdminActive = deviceAdmin
        )
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val expectedComponent = ComponentName(context, IronFocusAccessibilityService::class.java)
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return enabledServices.any {
            val info = it.resolveInfo?.serviceInfo ?: return@any false
            ComponentName(info.packageName, info.name) == expectedComponent
        }
    }

    fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openBatteryOptimizationSettings() {
        val intent = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallback)
        }
    }

    fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openAppDetailsSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun createDeviceAdminIntent(): Intent {
        val adminComponent = ComponentName(context, IronFocusDeviceAdminReceiver::class.java)
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Prevents uninstalling IronFocus during an active focus lockdown session."
            )
        }
    }

    fun deactivateDeviceAdmin(): Boolean {
        if (lockPreferencesRepository.isCurrentlyLockedSync()) return false
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(context, IronFocusDeviceAdminReceiver::class.java)
        if (dpm.isAdminActive(adminComponent)) {
            dpm.removeActiveAdmin(adminComponent)
        }
        return !dpm.isAdminActive(adminComponent)
    }

    fun launchUninstall() {
        if (lockPreferencesRepository.isCurrentlyLockedSync()) return
        deactivateDeviceAdmin()
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun getInstalledLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                InstalledAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}
