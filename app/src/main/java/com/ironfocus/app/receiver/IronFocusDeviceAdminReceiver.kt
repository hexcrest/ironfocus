package com.ironfocus.app.receiver

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.ironfocus.app.data.preferences.LockPreferencesRepository
import com.ironfocus.app.service.LockdownService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class IronFocusDeviceAdminReceiver : DeviceAdminReceiver() {

    @Inject lateinit var lockPreferencesRepository: LockPreferencesRepository

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        if (lockPreferencesRepository.isCurrentlyLockedSync()) {
            val assertIntent = Intent(context, LockdownService::class.java).apply {
                action = LockdownService.ACTION_ASSERT_OVERLAY
            }
            runCatching { ContextCompat.startForegroundService(context, assertIntent) }
            return "IronFocus lockdown is active! Complete your focus session or use Emergency Exit before deactivating Device Admin."
        }
        return "Deactivating Device Admin removes anti-uninstall protection during IronFocus lockdowns."
    }
}
