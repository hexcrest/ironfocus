package com.ironfocus.app.data.repository

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ironfocus.app.data.local.dao.FocusAnalyticsDao
import com.ironfocus.app.data.local.dao.GoalDao
import com.ironfocus.app.data.local.entity.FocusSessionEntity
import com.ironfocus.app.data.local.entity.LockScheduleEntity
import com.ironfocus.app.domain.model.AnalyticsSummary
import com.ironfocus.app.domain.model.DailyFocusBar
import com.ironfocus.app.domain.model.HeatmapDay
import com.ironfocus.app.receiver.ScheduleAlarmReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FocusRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val analyticsDao: FocusAnalyticsDao,
    private val goalDao: GoalDao
) {
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>> = analyticsDao.observeFocusSessions()
    fun observeSchedules(): Flow<List<LockScheduleEntity>> = analyticsDao.observeSchedules()

    fun observeAnalyticsSummary(): Flow<AnalyticsSummary> {
        return combine(
            analyticsDao.observeFocusSessions(),
            goalDao.observeCompletedTaskDays()
        ) { sessions, completedTaskDays ->
            val totalMinutes = sessions.sumOf { it.actualMinutes }
            val completedCount = sessions.count { it.completedNormally }
            val totalBlocked = sessions.sumOf { it.blockedAttempts }

            val today = LocalDate.now()
            val todayEpoch = today.toEpochDay()

            val minutesByDay = sessions.groupBy { it.epochDay }
                .mapValues { (_, list) -> list.sumOf { it.actualMinutes } }

            // Active days = days with >=10 focused mins or completed task
            val activeEpochs = (minutesByDay.filterValues { it > 0 }.keys + completedTaskDays).toSortedSet()

            // Calculate current streak (today or yesterday counts as unbroken)
            var currentStreak = 0
            var cursor = if (activeEpochs.contains(todayEpoch)) todayEpoch else todayEpoch - 1
            while (activeEpochs.contains(cursor)) {
                currentStreak++
                cursor--
            }

            // Calculate longest streak
            var longestStreak = 0
            var run = 0
            var prev: Long? = null
            for (day in activeEpochs) {
                run = if (prev != null && day == prev + 1) run + 1 else 1
                if (run > longestStreak) longestStreak = run
                prev = day
            }

            // Last 7 days bar chart
            val weeklyBars = (6 downTo 0).map { offset ->
                val date = today.minusDays(offset.toLong())
                val label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                DailyFocusBar(
                    dayLabel = label,
                    minutes = minutesByDay[date.toEpochDay()] ?: 0
                )
            }

            // 52-week (364-day) yearly contribution heatmap ending today
            val taskCompletedSet = completedTaskDays.toSet()
            val heatmapDays = (363 downTo 0).map { offset ->
                val epoch = todayEpoch - offset
                val mins = minutesByDay[epoch] ?: 0
                val hasTask = taskCompletedSet.contains(epoch)
                val intensity = when {
                    mins >= 120 -> 4
                    mins >= 60 -> 3
                    mins >= 25 -> 2
                    mins > 0 || hasTask -> 1
                    else -> 0
                }
                HeatmapDay(epochDay = epoch, intensity = intensity)
            }

            AnalyticsSummary(
                totalFocusedMinutes = totalMinutes,
                totalSessionsCompleted = completedCount,
                totalBlockedAttempts = totalBlocked,
                currentStreakDays = currentStreak,
                longestStreakDays = longestStreak,
                weeklyBars = weeklyBars,
                heatmapDays = heatmapDays
            )
        }
    }

    suspend fun recordFocusSession(session: FocusSessionEntity) {
        analyticsDao.insertFocusSession(session)
    }

    suspend fun upsertSchedule(schedule: LockScheduleEntity): Long {
        val id = analyticsDao.insertSchedule(schedule)
        val saved = schedule.copy(id = id)
        if (saved.isEnabled) {
            scheduleNextAlarm(saved)
        } else {
            cancelScheduleAlarm(saved.id)
        }
        return id
    }

    suspend fun toggleSchedule(schedule: LockScheduleEntity, enabled: Boolean) {
        val updated = schedule.copy(isEnabled = enabled)
        analyticsDao.updateSchedule(updated)
        if (enabled) {
            scheduleNextAlarm(updated)
        } else {
            cancelScheduleAlarm(updated.id)
        }
    }

    suspend fun deleteSchedule(schedule: LockScheduleEntity) {
        cancelScheduleAlarm(schedule.id)
        analyticsDao.deleteSchedule(schedule)
    }

    suspend fun rescheduleAllEnabledAlarms() {
        analyticsDao.getEnabledSchedules().forEach { scheduleNextAlarm(it) }
    }

    suspend fun getScheduleById(id: Long): LockScheduleEntity? = analyticsDao.getScheduleById(id)

    fun scheduleNextAlarm(schedule: LockScheduleEntity) {
        if (!schedule.isEnabled || schedule.daysOfWeekMask == 0) return
        val triggerAtMillis = computeNextTriggerEpochMillis(schedule) ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
            action = ScheduleAlarmReceiver.ACTION_TRIGGER_SCHEDULED_LOCK
            putExtra(ScheduleAlarmReceiver.EXTRA_SCHEDULE_ID, schedule.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            schedule.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canScheduleExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelScheduleAlarm(scheduleId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
            action = ScheduleAlarmReceiver.ACTION_TRIGGER_SCHEDULED_LOCK
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            scheduleId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun computeNextTriggerEpochMillis(schedule: LockScheduleEntity): Long? {
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        for (dayOffset in 0..7) {
            val candidateDate = now.toLocalDate().plusDays(dayOffset.toLong())
            val bitIndex = dayOfWeekToBitIndex(candidateDate.dayOfWeek)
            if ((schedule.daysOfWeekMask and (1 shl bitIndex)) != 0) {
                val candidate = candidateDate
                    .atTime(schedule.startHour, schedule.startMinute)
                    .atZone(ZoneId.systemDefault())
                if (candidate.isAfter(now.plusSeconds(5))) {
                    return candidate.toInstant().toEpochMilli()
                }
            }
        }
        return null
    }

    private fun dayOfWeekToBitIndex(dayOfWeek: DayOfWeek): Int = dayOfWeek.value - 1 // Mon=0 .. Sun=6
}
