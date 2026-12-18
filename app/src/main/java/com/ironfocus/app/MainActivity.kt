package com.ironfocus.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ironfocus.app.domain.model.TaskPriority
import com.ironfocus.app.ui.screens.AnalyticsAndSchedulesScreen
import com.ironfocus.app.ui.screens.DashboardScreen
import com.ironfocus.app.ui.screens.GoalsScreen
import com.ironfocus.app.ui.screens.OnboardingWizardScreen
import com.ironfocus.app.ui.screens.SettingsScreen
import com.ironfocus.app.ui.theme.IronColors
import com.ironfocus.app.ui.theme.IronFocusTheme
import com.ironfocus.app.ui.viewmodel.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IronFocusTheme {
                IronFocusRootScreen()
            }
        }
    }
}

private enum class NavTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Default.Dashboard),
    GOALS("Goals", Icons.Default.AccountTree),
    ANALYTICS("Analytics", Icons.Default.BarChart),
    SETTINGS("Settings", Icons.Default.Settings)
}

@Composable
private fun IronFocusRootScreen(
    viewModel: MainViewModel = hiltViewModel()
) {
    val rings by viewModel.dashboardRings.collectAsState()
    val todayTasks by viewModel.todayTasks.collectAsState()
    val allDailyTasks by viewModel.allDailyTasks.collectAsState()
    val yearlyGoals by viewModel.yearlyGoals.collectAsState()
    val monthlyMilestones by viewModel.monthlyMilestones.collectAsState()
    val weeklySprints by viewModel.weeklySprints.collectAsState()
    val analytics by viewModel.analyticsSummary.collectAsState()
    val sessions by viewModel.focusSessions.collectAsState()
    val schedules by viewModel.schedules.collectAsState()
    val lockState by viewModel.lockState.collectAsState()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()
    val whitelistMode by viewModel.whitelistMode.collectAsState()
    val whitelistedPackages by viewModel.whitelistedPackages.collectAsState()
    val defaultLockMinutes by viewModel.defaultLockMinutes.collectAsState()
    val autoCompleteTask by viewModel.autoCompleteTaskOnFinish.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var forceWizardOpen by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val phonePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissions()
    }

    if (!onboardingCompleted || forceWizardOpen) {
        OnboardingWizardScreen(
            permissions = permissions,
            onRequestOverlay = { viewModel.openOverlaySettings() },
            onRequestAccessibility = { viewModel.openAccessibilitySettings() },
            onRequestBattery = { viewModel.openBatteryOptimizationSettings() },
            onRequestPhoneState = {
                phonePermLauncher.launch(Manifest.permission.READ_PHONE_STATE)
            },
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.openNotificationSettings()
                }
            },
            onRequestDeviceAdmin = {
                deviceAdminLauncher.launch(viewModel.createDeviceAdminIntent())
            },
            onOpenAppInfo = { viewModel.openAppDetailsSettings() },
            onFinish = {
                viewModel.completeOnboarding()
                forceWizardOpen = false
            }
        )
        return
    }

    Scaffold(
        containerColor = IronColors.OledBlack,
        bottomBar = {
            NavigationBar(
                containerColor = IronColors.Obsidian,
                contentColor = IronColors.SilverText
            ) {
                NavTab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = IronColors.AmberPrimary,
                            selectedTextColor = IronColors.AmberPrimary,
                            indicatorColor = IronColors.SlateSurface,
                            unselectedIconColor = IronColors.MutedText,
                            unselectedTextColor = IronColors.MutedText
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (NavTab.entries[selectedTab]) {
                NavTab.DASHBOARD -> DashboardScreen(
                    rings = rings,
                    todayTasks = todayTasks,
                    weeklySprints = weeklySprints,
                    analytics = analytics,
                    permissions = permissions,
                    defaultLockMinutes = defaultLockMinutes,
                    onStartPhoneLock = { secs -> viewModel.startPhoneLock(secs) },
                    onStartTaskLock = { task, secs -> viewModel.startTaskFocusLock(task, secs) },
                    onAddTask = { title, notes, priority, sprintId ->
                        viewModel.addDailyTask(title, notes, priority, sprintId)
                    },
                    onUpdateTask = { task -> viewModel.updateDailyTask(task) },
                    onToggleTask = { task, done -> viewModel.toggleTaskCompleted(task, done) },
                    onDeleteTask = { task -> viewModel.deleteDailyTask(task) },
                    onOpenPermissionsWizard = { forceWizardOpen = true }
                )

                NavTab.GOALS -> GoalsScreen(
                    yearlyGoals = yearlyGoals,
                    monthlyMilestones = monthlyMilestones,
                    weeklySprints = weeklySprints,
                    allDailyTasks = allDailyTasks,
                    onAddYearlyGoal = { title, desc -> viewModel.addYearlyGoal(title, desc) },
                    onDeleteYearlyGoal = { viewModel.deleteYearlyGoal(it) },
                    onAddMonthlyMilestone = { yearId, title, month ->
                        viewModel.addMonthlyMilestone(yearId, title, month)
                    },
                    onDeleteMonthlyMilestone = { viewModel.deleteMonthlyMilestone(it) },
                    onAddWeeklySprint = { milestoneId, title, week ->
                        viewModel.addWeeklySprint(milestoneId, title, week)
                    },
                    onDeleteWeeklySprint = { viewModel.deleteWeeklySprint(it) },
                    onAddDailyTask = { sprintId, title ->
                        viewModel.addDailyTask(title = title, priority = TaskPriority.MEDIUM, weeklySprintId = sprintId)
                    },
                    onToggleTask = { task, done -> viewModel.toggleTaskCompleted(task, done) },
                    onDeleteTask = { viewModel.deleteDailyTask(it) }
                )

                NavTab.ANALYTICS -> AnalyticsAndSchedulesScreen(
                    analytics = analytics,
                    sessions = sessions,
                    schedules = schedules,
                    onUpsertSchedule = { viewModel.upsertSchedule(it) },
                    onToggleSchedule = { s, enabled -> viewModel.toggleSchedule(s, enabled) },
                    onDeleteSchedule = { viewModel.deleteSchedule(it) }
                )

                NavTab.SETTINGS -> SettingsScreen(
                    permissions = permissions,
                    isLocked = lockState.isLocked,
                    whitelistMode = whitelistMode,
                    whitelistedPackages = whitelistedPackages,
                    installedApps = installedApps,
                    autoCompleteTask = autoCompleteTask,
                    onWhitelistModeChange = { viewModel.setWhitelistMode(it) },
                    onWhitelistedPackagesChange = { viewModel.setWhitelistedPackages(it) },
                    onAutoCompleteTaskChange = { viewModel.setAutoCompleteTaskOnFinish(it) },
                    onOpenWizard = { forceWizardOpen = true },
                    onRequestOverlay = { viewModel.openOverlaySettings() },
                    onRequestAccessibility = { viewModel.openAccessibilitySettings() },
                    onRequestBattery = { viewModel.openBatteryOptimizationSettings() },
                    onRequestPhoneState = { phonePermLauncher.launch(Manifest.permission.READ_PHONE_STATE) },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.openNotificationSettings()
                        }
                    },
                    onRequestDeviceAdmin = { deviceAdminLauncher.launch(viewModel.createDeviceAdminIntent()) },
                    onDeactivateDeviceAdmin = { viewModel.deactivateDeviceAdmin() },
                    onUninstallApp = { viewModel.uninstallApp() },
                    updateState = updateState,
                    onCheckForUpdates = { viewModel.checkForUpdates() },
                    onDownloadAndInstallUpdate = { viewModel.downloadAndInstallUpdate() },
                    onInstallDownloadedUpdate = { viewModel.installDownloadedUpdate() }
                )
            }
        }
    }
}
