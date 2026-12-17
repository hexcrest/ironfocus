package com.ironfocus.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ironfocus.app.data.preferences.LockPreferencesRepository
import com.ironfocus.app.data.repository.FocusRepository
import com.ironfocus.app.service.LockdownController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ScheduleAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TRIGGER_SCHEDULED_LOCK = "com.ironfocus.app.action.TRIGGER_SCHEDULED_LOCK"
        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    }

    @Inject lateinit var focusRepository: FocusRepository
    @Inject lateinit var lockPreferencesRepository: LockPreferencesRepository
    @Inject lateinit var lockdownController: LockdownController

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_TRIGGER_SCHEDULED_LOCK) return
        val scheduleId = intent.getLongExtra(EXTRA_SCHEDULE_ID, -1L)
        if (scheduleId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val schedule = focusRepository.getScheduleById(scheduleId) ?: return@launch
                if (schedule.isEnabled) {
                    if (!lockPreferencesRepository.isCurrentlyLockedSync()) {
                        lockdownController.startLock(
                            durationMinutes = schedule.durationMinutes,
                            taskId = null,
                            taskTitle = schedule.label
                        )
                    }
                    // Queue next recurring occurrence
                    focusRepository.scheduleNextAlarm(schedule)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
