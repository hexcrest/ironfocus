package com.ironfocus.app.data.repository

import com.ironfocus.app.data.local.dao.GoalDao
import com.ironfocus.app.data.local.entity.DailyTaskEntity
import com.ironfocus.app.data.local.entity.MonthlyMilestoneEntity
import com.ironfocus.app.data.local.entity.WeeklySprintEntity
import com.ironfocus.app.data.local.entity.YearlyGoalEntity
import com.ironfocus.app.domain.model.DashboardRingProgress
import com.ironfocus.app.domain.model.TaskPriority
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoalRepository @Inject constructor(
    private val goalDao: GoalDao
) {
    fun observeYearlyGoals(): Flow<List<YearlyGoalEntity>> = goalDao.observeYearlyGoals()
    fun observeMonthlyMilestones(): Flow<List<MonthlyMilestoneEntity>> = goalDao.observeAllMonthlyMilestones()
    fun observeWeeklySprints(): Flow<List<WeeklySprintEntity>> = goalDao.observeAllWeeklySprints()
    fun observeAllDailyTasks(): Flow<List<DailyTaskEntity>> = goalDao.observeAllDailyTasks()

    fun observeTodayTasks(): Flow<List<DailyTaskEntity>> =
        goalDao.observeTasksForDay(LocalDate.now().toEpochDay())

    fun observeDashboardRings(): Flow<DashboardRingProgress> {
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val currentYear = today.year
        val currentMonth = today.monthValue
        val currentWeek = today.get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear())

        return combine(
            goalDao.observeYearlyGoals(),
            goalDao.observeAllMonthlyMilestones(),
            goalDao.observeAllWeeklySprints(),
            goalDao.observeAllDailyTasks()
        ) { yearlyGoals, milestones, sprints, tasks ->
            val todayTasks = tasks.filter { it.dueDateEpochDay == todayEpoch }
            val todayCompleted = todayTasks.count { it.isCompleted }
            val todayProgress = if (todayTasks.isEmpty()) 0f else todayCompleted.toFloat() / todayTasks.size

            val thisWeekSprints = sprints.filter { it.year == currentYear && it.weekOfYear == currentWeek }
            val weekProgress = if (thisWeekSprints.isNotEmpty()) {
                thisWeekSprints.map { it.progress }.average().toFloat()
            } else {
                val weekStartEpoch = today.minusDays(today.dayOfWeek.value.toLong() - 1).toEpochDay()
                val weekEndEpoch = weekStartEpoch + 6
                val weekTasks = tasks.filter { it.dueDateEpochDay in weekStartEpoch..weekEndEpoch }
                if (weekTasks.isEmpty()) 0f else weekTasks.count { it.isCompleted }.toFloat() / weekTasks.size
            }

            val thisMonthMilestones = milestones.filter { it.year == currentYear && it.month == currentMonth }
            val monthProgress = if (thisMonthMilestones.isNotEmpty()) {
                thisMonthMilestones.map { it.progress }.average().toFloat()
            } else if (milestones.isNotEmpty()) {
                milestones.map { it.progress }.average().toFloat()
            } else {
                0f
            }

            val thisYearGoals = yearlyGoals.filter { it.year == currentYear }
            val yearProgress = if (thisYearGoals.isNotEmpty()) {
                thisYearGoals.map { it.progress }.average().toFloat()
            } else if (yearlyGoals.isNotEmpty()) {
                yearlyGoals.map { it.progress }.average().toFloat()
            } else {
                0f
            }

            DashboardRingProgress(
                todayProgress = todayProgress.coerceIn(0f, 1f),
                weekProgress = weekProgress.coerceIn(0f, 1f),
                monthProgress = monthProgress.coerceIn(0f, 1f),
                yearProgress = yearProgress.coerceIn(0f, 1f),
                todayCompletedCount = todayCompleted,
                todayTotalCount = todayTasks.size
            )
        }
    }

    suspend fun addYearlyGoal(title: String, description: String, year: Int): Long {
        return goalDao.insertYearlyGoal(
            YearlyGoalEntity(title = title.trim(), description = description.trim(), year = year)
        )
    }

    suspend fun updateYearlyGoal(goal: YearlyGoalEntity) {
        goalDao.updateYearlyGoal(goal)
    }

    suspend fun deleteYearlyGoal(goal: YearlyGoalEntity) {
        goalDao.deleteYearlyGoal(goal)
    }

    suspend fun addMonthlyMilestone(yearlyGoalId: Long, title: String, month: Int, year: Int): Long {
        val id = goalDao.insertMonthlyMilestone(
            MonthlyMilestoneEntity(
                yearlyGoalId = yearlyGoalId,
                title = title.trim(),
                month = month,
                year = year
            )
        )
        recalculateFromYearlyGoal(yearlyGoalId)
        return id
    }

    suspend fun deleteMonthlyMilestone(milestone: MonthlyMilestoneEntity) {
        goalDao.deleteMonthlyMilestone(milestone)
        recalculateFromYearlyGoal(milestone.yearlyGoalId)
    }

    suspend fun addWeeklySprint(monthlyMilestoneId: Long, title: String, weekOfYear: Int, year: Int): Long {
        val id = goalDao.insertWeeklySprint(
            WeeklySprintEntity(
                monthlyMilestoneId = monthlyMilestoneId,
                title = title.trim(),
                weekOfYear = weekOfYear,
                year = year
            )
        )
        recalculateFromMilestone(monthlyMilestoneId)
        return id
    }

    suspend fun deleteWeeklySprint(sprint: WeeklySprintEntity) {
        goalDao.deleteWeeklySprint(sprint)
        recalculateFromMilestone(sprint.monthlyMilestoneId)
    }

    suspend fun addDailyTask(
        title: String,
        notes: String = "",
        priority: TaskPriority = TaskPriority.MEDIUM,
        weeklySprintId: Long? = null,
        dueDateEpochDay: Long = LocalDate.now().toEpochDay()
    ): Long {
        val id = goalDao.insertDailyTask(
            DailyTaskEntity(
                weeklySprintId = weeklySprintId,
                title = title.trim(),
                notes = notes.trim(),
                priority = priority,
                dueDateEpochDay = dueDateEpochDay
            )
        )
        if (weeklySprintId != null) {
            recalculateFromSprint(weeklySprintId)
        }
        return id
    }

    suspend fun updateDailyTask(task: DailyTaskEntity) {
        goalDao.updateDailyTask(task)
        task.weeklySprintId?.let { recalculateFromSprint(it) }
    }

    suspend fun toggleTaskCompleted(task: DailyTaskEntity, completed: Boolean) {
        val updated = task.copy(
            isCompleted = completed,
            completedAt = if (completed) System.currentTimeMillis() else null
        )
        goalDao.updateDailyTask(updated)
        task.weeklySprintId?.let { recalculateFromSprint(it) }
    }

    suspend fun markTaskCompletedById(taskId: Long, addMinutes: Int) {
        val task = goalDao.getDailyTaskById(taskId) ?: return
        val updated = task.copy(
            isCompleted = true,
            focusedMinutes = task.focusedMinutes + addMinutes.coerceAtLeast(0),
            completedAt = System.currentTimeMillis()
        )
        goalDao.updateDailyTask(updated)
        task.weeklySprintId?.let { recalculateFromSprint(it) }
    }

    suspend fun addFocusedMinutesToTask(taskId: Long, minutes: Int) {
        if (minutes > 0) {
            goalDao.addFocusedMinutes(taskId, minutes)
        }
    }

    suspend fun deleteDailyTask(task: DailyTaskEntity) {
        goalDao.deleteDailyTask(task)
        task.weeklySprintId?.let { recalculateFromSprint(it) }
    }

    private suspend fun recalculateFromSprint(sprintId: Long) {
        val sprint = goalDao.getWeeklySprintById(sprintId) ?: return
        val tasks = goalDao.getTasksForSprint(sprintId)
        val sprintProgress = if (tasks.isEmpty()) 0f else {
            tasks.count { it.isCompleted }.toFloat() / tasks.size
        }
        goalDao.updateWeeklySprint(sprint.copy(progress = sprintProgress.coerceIn(0f, 1f)))
        recalculateFromMilestone(sprint.monthlyMilestoneId)
    }

    private suspend fun recalculateFromMilestone(milestoneId: Long) {
        val milestone = goalDao.getMonthlyMilestoneById(milestoneId) ?: return
        val sprints = goalDao.getSprintsForMilestone(milestoneId)
        val milestoneProgress = if (sprints.isEmpty()) 0f else {
            sprints.map { it.progress }.average().toFloat()
        }
        goalDao.updateMonthlyMilestone(milestone.copy(progress = milestoneProgress.coerceIn(0f, 1f)))
        recalculateFromYearlyGoal(milestone.yearlyGoalId)
    }

    private suspend fun recalculateFromYearlyGoal(yearlyGoalId: Long) {
        val yearlyGoal = goalDao.getYearlyGoalById(yearlyGoalId) ?: return
        val milestones = goalDao.getMilestonesForYearGoal(yearlyGoalId)
        val yearProgress = if (milestones.isEmpty()) 0f else {
            milestones.map { it.progress }.average().toFloat()
        }
        goalDao.updateYearlyGoal(yearlyGoal.copy(progress = yearProgress.coerceIn(0f, 1f)))
    }

    suspend fun seedStarterGoalsIfEmpty() {
        if (goalDao.countYearlyGoals() > 0) return
        val today = LocalDate.now()
        val year = today.year
        val month = today.monthValue
        val week = today.get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear())
        val todayEpoch = today.toEpochDay()

        val yearId = addYearlyGoal(
            title = "Build Unbreakable Deep Work Discipline",
            description = "Master distraction-free execution across career, health, and learning.",
            year = year
        )
        val monthId = addMonthlyMilestone(
            yearlyGoalId = yearId,
            title = "Complete Core Deep-Focus Sprint",
            month = month,
            year = year
        )
        val sprintId = addWeeklySprint(
            monthlyMilestoneId = monthId,
            title = "Week $week High-Output Block",
            weekOfYear = week,
            year = year
        )
        addDailyTask(
            title = "90-minute Deep Work Block (Zero Phone)",
            notes = "Lock phone and complete top priority deliverable.",
            priority = TaskPriority.HIGH,
            weeklySprintId = sprintId,
            dueDateEpochDay = todayEpoch
        )
        addDailyTask(
            title = "Review Weekly Milestone Progress",
            notes = "Audit completed tasks and plan tomorrow's focus block.",
            priority = TaskPriority.MEDIUM,
            weeklySprintId = sprintId,
            dueDateEpochDay = todayEpoch
        )
    }
}
