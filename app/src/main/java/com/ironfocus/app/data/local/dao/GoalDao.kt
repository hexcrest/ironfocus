package com.ironfocus.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ironfocus.app.data.local.entity.DailyTaskEntity
import com.ironfocus.app.data.local.entity.MonthlyMilestoneEntity
import com.ironfocus.app.data.local.entity.WeeklySprintEntity
import com.ironfocus.app.data.local.entity.YearlyGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {

    // Yearly Goals
    @Query("SELECT * FROM yearly_goals ORDER BY year DESC, createdAt DESC")
    fun observeYearlyGoals(): Flow<List<YearlyGoalEntity>>

    @Query("SELECT * FROM yearly_goals WHERE year = :year")
    suspend fun getYearlyGoalsByYear(year: Int): List<YearlyGoalEntity>

    @Query("SELECT * FROM yearly_goals WHERE id = :id")
    suspend fun getYearlyGoalById(id: Long): YearlyGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertYearlyGoal(goal: YearlyGoalEntity): Long

    @Update
    suspend fun updateYearlyGoal(goal: YearlyGoalEntity)

    @Delete
    suspend fun deleteYearlyGoal(goal: YearlyGoalEntity)

    // Monthly Milestones
    @Query("SELECT * FROM monthly_milestones ORDER BY year DESC, month ASC, createdAt DESC")
    fun observeAllMonthlyMilestones(): Flow<List<MonthlyMilestoneEntity>>

    @Query("SELECT * FROM monthly_milestones WHERE yearlyGoalId = :yearlyGoalId ORDER BY month ASC")
    suspend fun getMilestonesForYearGoal(yearlyGoalId: Long): List<MonthlyMilestoneEntity>

    @Query("SELECT * FROM monthly_milestones WHERE id = :id")
    suspend fun getMonthlyMilestoneById(id: Long): MonthlyMilestoneEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMonthlyMilestone(milestone: MonthlyMilestoneEntity): Long

    @Update
    suspend fun updateMonthlyMilestone(milestone: MonthlyMilestoneEntity)

    @Delete
    suspend fun deleteMonthlyMilestone(milestone: MonthlyMilestoneEntity)

    // Weekly Sprints
    @Query("SELECT * FROM weekly_sprints ORDER BY year DESC, weekOfYear ASC, createdAt DESC")
    fun observeAllWeeklySprints(): Flow<List<WeeklySprintEntity>>

    @Query("SELECT * FROM weekly_sprints WHERE monthlyMilestoneId = :milestoneId ORDER BY weekOfYear ASC")
    suspend fun getSprintsForMilestone(milestoneId: Long): List<WeeklySprintEntity>

    @Query("SELECT * FROM weekly_sprints WHERE id = :id")
    suspend fun getWeeklySprintById(id: Long): WeeklySprintEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeeklySprint(sprint: WeeklySprintEntity): Long

    @Update
    suspend fun updateWeeklySprint(sprint: WeeklySprintEntity)

    @Delete
    suspend fun deleteWeeklySprint(sprint: WeeklySprintEntity)

    // Daily Tasks
    @Query("SELECT * FROM daily_tasks ORDER BY isCompleted ASC, priority ASC, createdAt DESC")
    fun observeAllDailyTasks(): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks WHERE dueDateEpochDay = :epochDay ORDER BY isCompleted ASC, priority ASC, createdAt DESC")
    fun observeTasksForDay(epochDay: Long): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks WHERE weeklySprintId = :sprintId")
    suspend fun getTasksForSprint(sprintId: Long): List<DailyTaskEntity>

    @Query("SELECT * FROM daily_tasks WHERE id = :id")
    suspend fun getDailyTaskById(id: Long): DailyTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyTask(task: DailyTaskEntity): Long

    @Update
    suspend fun updateDailyTask(task: DailyTaskEntity)

    @Delete
    suspend fun deleteDailyTask(task: DailyTaskEntity)

    @Query("UPDATE daily_tasks SET focusedMinutes = focusedMinutes + :minutes WHERE id = :taskId")
    suspend fun addFocusedMinutes(taskId: Long, minutes: Int)

    @Query("SELECT COUNT(*) FROM yearly_goals")
    suspend fun countYearlyGoals(): Int

    @Query("SELECT DISTINCT dueDateEpochDay FROM daily_tasks WHERE isCompleted = 1")
    fun observeCompletedTaskDays(): Flow<List<Long>>
}
