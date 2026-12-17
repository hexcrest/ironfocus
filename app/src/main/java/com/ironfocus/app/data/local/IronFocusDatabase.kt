package com.ironfocus.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.ironfocus.app.data.local.dao.FocusAnalyticsDao
import com.ironfocus.app.data.local.dao.GoalDao
import com.ironfocus.app.data.local.entity.DailyTaskEntity
import com.ironfocus.app.data.local.entity.FocusSessionEntity
import com.ironfocus.app.data.local.entity.LockScheduleEntity
import com.ironfocus.app.data.local.entity.MonthlyMilestoneEntity
import com.ironfocus.app.data.local.entity.WeeklySprintEntity
import com.ironfocus.app.data.local.entity.YearlyGoalEntity
import com.ironfocus.app.domain.model.TaskPriority

class IronFocusConverters {
    @TypeConverter
    fun fromPriority(priority: TaskPriority): Int = priority.sortOrder

    @TypeConverter
    fun toPriority(value: Int): TaskPriority =
        TaskPriority.entries.firstOrNull { it.sortOrder == value } ?: TaskPriority.MEDIUM
}

@Database(
    entities = [
        YearlyGoalEntity::class,
        MonthlyMilestoneEntity::class,
        WeeklySprintEntity::class,
        DailyTaskEntity::class,
        FocusSessionEntity::class,
        LockScheduleEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(IronFocusConverters::class)
abstract class IronFocusDatabase : RoomDatabase() {
    abstract fun goalDao(): GoalDao
    abstract fun focusAnalyticsDao(): FocusAnalyticsDao
}
