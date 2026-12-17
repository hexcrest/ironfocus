package com.ironfocus.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ironfocus.app.data.local.entity.FocusSessionEntity
import com.ironfocus.app.data.local.entity.LockScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusAnalyticsDao {

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    @Query("SELECT * FROM lock_schedules ORDER BY startHour ASC, startMinute ASC")
    fun observeSchedules(): Flow<List<LockScheduleEntity>>

    @Query("SELECT * FROM lock_schedules WHERE isEnabled = 1")
    suspend fun getEnabledSchedules(): List<LockScheduleEntity>

    @Query("SELECT * FROM lock_schedules WHERE id = :id")
    suspend fun getScheduleById(id: Long): LockScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: LockScheduleEntity): Long

    @Update
    suspend fun updateSchedule(schedule: LockScheduleEntity)

    @Delete
    suspend fun deleteSchedule(schedule: LockScheduleEntity)
}
