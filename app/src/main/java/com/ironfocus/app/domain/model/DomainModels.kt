package com.ironfocus.app.domain.model

enum class TaskPriority(val label: String, val sortOrder: Int) {
    HIGH("High", 0),
    MEDIUM("Medium", 1),
    LOW("Low", 2)
}

enum class WhitelistMode {
    CALLS_ONLY,
    CALLS_AND_UTILITY
}

data class DashboardRingProgress(
    val todayProgress: Float = 0f,
    val weekProgress: Float = 0f,
    val monthProgress: Float = 0f,
    val yearProgress: Float = 0f,
    val todayCompletedCount: Int = 0,
    val todayTotalCount: Int = 0
)

data class LockState(
    val isLocked: Boolean = false,
    val remainingMillis: Long = 0L,
    val totalDurationMillis: Long = 0L,
    val endElapsedRealtime: Long = 0L,
    val activeTaskId: Long? = null,
    val activeTaskTitle: String = "Deep Focus Session",
    val blockedAttempts: Int = 0,
    val isCallActive: Boolean = false,
    val todayProgressPercent: Int = 0
)

data class HeatmapDay(
    val epochDay: Long,
    val intensity: Int // 0..4
)

data class DailyFocusBar(
    val dayLabel: String,
    val minutes: Int
)

data class AnalyticsSummary(
    val totalFocusedMinutes: Int = 0,
    val totalSessionsCompleted: Int = 0,
    val totalBlockedAttempts: Int = 0,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val weeklyBars: List<DailyFocusBar> = emptyList(),
    val heatmapDays: List<HeatmapDay> = emptyList()
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

data class PermissionChecklistState(
    val overlayGranted: Boolean = false,
    val accessibilityGranted: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false,
    val phoneStateGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val deviceAdminActive: Boolean = false
) {
    val allCriticalGranted: Boolean
        get() = overlayGranted && accessibilityGranted && phoneStateGranted

    val grantedCount: Int
        get() = listOf(
            overlayGranted,
            accessibilityGranted,
            batteryOptimizationIgnored,
            phoneStateGranted,
            notificationsGranted,
            deviceAdminActive
        ).count { it }
}
