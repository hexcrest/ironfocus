package com.ironfocus.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ironfocus.app.domain.model.TaskPriority

@Entity(tableName = "yearly_goals")
data class YearlyGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val year: Int,
    val progress: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "monthly_milestones",
    foreignKeys = [
        ForeignKey(
            entity = YearlyGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["yearlyGoalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("yearlyGoalId")]
)
data class MonthlyMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val yearlyGoalId: Long,
    val title: String,
    val month: Int,
    val year: Int,
    val progress: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "weekly_sprints",
    foreignKeys = [
        ForeignKey(
            entity = MonthlyMilestoneEntity::class,
            parentColumns = ["id"],
            childColumns = ["monthlyMilestoneId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("monthlyMilestoneId")]
)
data class WeeklySprintEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val monthlyMilestoneId: Long,
    val title: String,
    val weekOfYear: Int,
    val year: Int,
    val progress: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "daily_tasks",
    foreignKeys = [
        ForeignKey(
            entity = WeeklySprintEntity::class,
            parentColumns = ["id"],
            childColumns = ["weeklySprintId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("weeklySprintId"), Index("dueDateEpochDay")]
)
data class DailyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val weeklySprintId: Long? = null,
    val title: String,
    val notes: String = "",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val isCompleted: Boolean = false,
    val dueDateEpochDay: Long,
    val focusedMinutes: Int = 0,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long? = null,
    val taskTitle: String,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val blockedAttempts: Int,
    val startedAt: Long,
    val endedAt: Long,
    val completedNormally: Boolean,
    val epochDay: Long
)

@Entity(tableName = "lock_schedules")
data class LockScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val startHour: Int,
    val startMinute: Int,
    val durationMinutes: Int,
    val daysOfWeekMask: Int, // bit 0 = Mon .. bit 6 = Sun
    val isEnabled: Boolean = true
)
