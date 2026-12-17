package com.ironfocus.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.ironfocus.app.data.preferences.LockPreferencesRepository
import com.ironfocus.app.data.repository.FocusRepository
import com.ironfocus.app.service.LockdownService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var lockPreferencesRepository: LockPreferencesRepository
    @Inject lateinit var focusRepository: FocusRepository

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val isBootAction = action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED

        if (!isBootAction) return

        // Re-lock immediately if a lock session was active prior to reboot
        if (lockPreferencesRepository.restoreAfterReboot()) {
            val serviceIntent = Intent(context, LockdownService::class.java).apply {
                this.action = LockdownService.ACTION_START_LOCK
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        }

        // Reschedule recurring alarms once credential-encrypted storage is unlocked
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    focusRepository.rescheduleAllEnabledAlarms()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
