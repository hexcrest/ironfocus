package com.ironfocus.app.ui.viewmodel

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironfocus.app.data.local.entity.DailyTaskEntity
import com.ironfocus.app.data.local.entity.FocusSessionEntity
import com.ironfocus.app.data.local.entity.LockScheduleEntity
import com.ironfocus.app.data.local.entity.MonthlyMilestoneEntity
import com.ironfocus.app.data.local.entity.WeeklySprintEntity
import com.ironfocus.app.data.local.entity.YearlyGoalEntity
import com.ironfocus.app.data.preferences.LockPreferencesRepository
import com.ironfocus.app.data.repository.AppUpdateRepository
import com.ironfocus.app.data.repository.FocusRepository
import com.ironfocus.app.data.repository.GoalRepository
import com.ironfocus.app.data.repository.UpdateUiState
import com.ironfocus.app.domain.model.AnalyticsSummary
import com.ironfocus.app.domain.model.DashboardRingProgress
import com.ironfocus.app.domain.model.InstalledAppInfo
import com.ironfocus.app.domain.model.LockState
import com.ironfocus.app.domain.model.PermissionChecklistState
import com.ironfocus.app.domain.model.TaskPriority
import com.ironfocus.app.domain.model.WhitelistMode
import com.ironfocus.app.service.LockdownController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class MainViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
    private val focusRepository: FocusRepository,
    private val lockPreferencesRepository: LockPreferencesRepository,
    private val lockdownController: LockdownController,
    private val appUpdateRepository: AppUpdateRepository
) : ViewModel() {

    val dashboardRings: StateFlow<DashboardRingProgress> = goalRepository.observeDashboardRings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardRingProgress())

    val todayTasks: StateFlow<List<DailyTaskEntity>> = goalRepository.observeTodayTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDailyTasks: StateFlow<List<DailyTaskEntity>> = goalRepository.observeAllDailyTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val yearlyGoals: StateFlow<List<YearlyGoalEntity>> = goalRepository.observeYearlyGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlyMilestones: StateFlow<List<MonthlyMilestoneEntity>> = goalRepository.observeMonthlyMilestones()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weeklySprints: StateFlow<List<WeeklySprintEntity>> = goalRepository.observeWeeklySprints()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val analyticsSummary: StateFlow<AnalyticsSummary> = focusRepository.observeAnalyticsSummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary())

    val focusSessions: StateFlow<List<FocusSessionEntity>> = focusRepository.observeFocusSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val schedules: StateFlow<List<LockScheduleEntity>> = focusRepository.observeSchedules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lockState: StateFlow<LockState> = lockPreferencesRepository.lockState

    val onboardingCompleted: StateFlow<Boolean> = lockPreferencesRepository.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val whitelistMode: StateFlow<WhitelistMode> = lockPreferencesRepository.whitelistMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WhitelistMode.CALLS_ONLY)

    val whitelistedPackages: StateFlow<Set<String>> = lockPreferencesRepository.whitelistedPackages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val defaultLockMinutes: StateFlow<Int> = lockPreferencesRepository.defaultLockMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 30)

    val autoCompleteTaskOnFinish: StateFlow<Boolean> = lockPreferencesRepository.autoCompleteTaskOnFinish
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _permissions = MutableStateFlow(lockdownController.getPermissionChecklist())
    val permissions: StateFlow<PermissionChecklistState> = _permissions.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            goalRepository.seedStarterGoalsIfEmpty()
            _installedApps.value = lockdownController.getInstalledLaunchableApps()
        }
        viewModelScope.launch {
            dashboardRings.collect { rings ->
                if (lockPreferencesRepository.isCurrentlyLockedSync()) {
                    lockPreferencesRepository.updateTodayProgressPercent((rings.todayProgress * 100f).roundToInt())
                }
            }
        }
    }

    fun refreshPermissions() {
        _permissions.value = lockdownController.getPermissionChecklist()
    }

    fun startPhoneLock(durationSeconds: Long) {
        val todayPct = (dashboardRings.value.todayProgress * 100f).roundToInt()
        lockdownController.startLockSeconds(
            durationSeconds = durationSeconds,
            taskId = null,
            taskTitle = "Deep Focus Lockdown",
            todayProgressPercent = todayPct
        )
    }

    fun startTaskFocusLock(task: DailyTaskEntity, durationSeconds: Long) {
        val todayPct = (dashboardRings.value.todayProgress * 100f).roundToInt()
        lockdownController.startLockSeconds(
            durationSeconds = durationSeconds,
            taskId = task.id,
            taskTitle = task.title,
            todayProgressPercent = todayPct
        )
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            lockPreferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun setWhitelistMode(mode: WhitelistMode) {
        viewModelScope.launch {
            lockPreferencesRepository.setWhitelistMode(mode)
        }
    }

    fun setWhitelistedPackages(packages: Set<String>) {
        viewModelScope.launch {
            lockPreferencesRepository.setWhitelistedPackages(packages)
        }
    }

    fun setDefaultLockMinutes(minutes: Int) {
        viewModelScope.launch {
            lockPreferencesRepository.setDefaultLockMinutes(minutes)
        }
    }

    fun setAutoCompleteTaskOnFinish(enabled: Boolean) {
        viewModelScope.launch {
            lockPreferencesRepository.setAutoCompleteTaskOnFinish(enabled)
        }
    }

    // Goal Hierarchy Actions
    fun addYearlyGoal(title: String, description: String, year: Int = LocalDate.now().year) {
        if (title.isBlank()) return
        viewModelScope.launch {
            goalRepository.addYearlyGoal(title, description, year)
        }
    }

    fun deleteYearlyGoal(goal: YearlyGoalEntity) {
        viewModelScope.launch { goalRepository.deleteYearlyGoal(goal) }
    }

    fun addMonthlyMilestone(yearlyGoalId: Long, title: String, month: Int, year: Int = LocalDate.now().year) {
        if (title.isBlank()) return
        viewModelScope.launch {
            goalRepository.addMonthlyMilestone(yearlyGoalId, title, month, year)
        }
    }

    fun deleteMonthlyMilestone(milestone: MonthlyMilestoneEntity) {
        viewModelScope.launch { goalRepository.deleteMonthlyMilestone(milestone) }
    }

    fun addWeeklySprint(monthlyMilestoneId: Long, title: String, weekOfYear: Int, year: Int = LocalDate.now().year) {
        if (title.isBlank()) return
        viewModelScope.launch {
            goalRepository.addWeeklySprint(monthlyMilestoneId, title, weekOfYear, year)
        }
    }

    fun deleteWeeklySprint(sprint: WeeklySprintEntity) {
        viewModelScope.launch { goalRepository.deleteWeeklySprint(sprint) }
    }

    fun addDailyTask(
        title: String,
        notes: String = "",
        priority: TaskPriority = TaskPriority.MEDIUM,
        weeklySprintId: Long? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            goalRepository.addDailyTask(
                title = title,
                notes = notes,
                priority = priority,
                weeklySprintId = weeklySprintId
            )
        }
    }

    fun updateDailyTask(task: DailyTaskEntity) {
        viewModelScope.launch { goalRepository.updateDailyTask(task) }
    }

    fun toggleTaskCompleted(task: DailyTaskEntity, completed: Boolean) {
        viewModelScope.launch { goalRepository.toggleTaskCompleted(task, completed) }
    }

    fun deleteDailyTask(task: DailyTaskEntity) {
        viewModelScope.launch { goalRepository.deleteDailyTask(task) }
    }

    // Schedules
    fun upsertSchedule(schedule: LockScheduleEntity) {
        viewModelScope.launch { focusRepository.upsertSchedule(schedule) }
    }

    fun toggleSchedule(schedule: LockScheduleEntity, enabled: Boolean) {
        viewModelScope.launch { focusRepository.toggleSchedule(schedule, enabled) }
    }

    fun deleteSchedule(schedule: LockScheduleEntity) {
        viewModelScope.launch { focusRepository.deleteSchedule(schedule) }
    }

    // Permission openers
    fun openOverlaySettings() = lockdownController.openOverlaySettings()
    fun openAccessibilitySettings() = lockdownController.openAccessibilitySettings()
    fun openBatteryOptimizationSettings() = lockdownController.openBatteryOptimizationSettings()
    fun openNotificationSettings() = lockdownController.openNotificationSettings()
    fun openAppDetailsSettings() = lockdownController.openAppDetailsSettings()
    fun createDeviceAdminIntent(): Intent = lockdownController.createDeviceAdminIntent()

    fun deactivateDeviceAdmin() {
        lockdownController.deactivateDeviceAdmin()
        refreshPermissions()
    }

    fun uninstallApp() {
        lockdownController.launchUninstall()
        refreshPermissions()
    }

    fun checkForUpdates() {
        if (_updateState.value is UpdateUiState.Checking ||
            _updateState.value is UpdateUiState.Downloading
        ) return
        viewModelScope.launch {
            _updateState.value = UpdateUiState.Checking
            _updateState.value = appUpdateRepository.checkForUpdates()
        }
    }

    fun downloadAndInstallUpdate() {
        val current = _updateState.value
        val available = current as? UpdateUiState.UpdateAvailable ?: return
        viewModelScope.launch {
            _updateState.value = UpdateUiState.Downloading(
                latestVersion = available.latestVersion,
                progress = 0f,
                downloadedBytes = 0L,
                totalBytes = available.fileSizeBytes
            )
            val result = appUpdateRepository.downloadApk(
                downloadUrl = available.downloadUrl,
                expectedSizeBytes = available.fileSizeBytes
            ) { downloaded, total, progress ->
                _updateState.value = UpdateUiState.Downloading(
                    latestVersion = available.latestVersion,
                    progress = progress,
                    downloadedBytes = downloaded,
                    totalBytes = total
                )
            }
            result.onSuccess { apkFile ->
                val needsPermission = !appUpdateRepository.canRequestPackageInstalls()
                _updateState.value = UpdateUiState.ReadyToInstall(
                    latestVersion = available.latestVersion,
                    apkPath = apkFile.absolutePath,
                    needsInstallPermission = needsPermission
                )
                appUpdateRepository.launchApkInstaller(apkFile)
            }.onFailure { err ->
                _updateState.value = UpdateUiState.Error(
                    err.localizedMessage ?: "Failed to download update APK."
                )
            }
        }
    }

    fun installDownloadedUpdate() {
        val ready = _updateState.value as? UpdateUiState.ReadyToInstall ?: return
        val file = File(ready.apkPath)
        if (!appUpdateRepository.canRequestPackageInstalls()) {
            _updateState.value = ready.copy(needsInstallPermission = true)
            appUpdateRepository.openInstallUnknownAppsSettings()
            return
        }
        _updateState.value = ready.copy(needsInstallPermission = false)
        appUpdateRepository.launchApkInstaller(file)
    }
}
