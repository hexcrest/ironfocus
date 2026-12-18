package com.ironfocus.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ironfocus.app.domain.model.LockState
import com.ironfocus.app.domain.model.WhitelistMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.ironFocusDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ironfocus_preferences"
)

@Singleton
class LockPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val DP_PREFS_NAME = "ironfocus_direct_boot_lock"
        private const val KEY_IS_LOCKED = "is_locked"
        private const val KEY_END_ELAPSED = "end_elapsed_realtime"
        private const val KEY_REMAINING_SNAPSHOT = "remaining_snapshot_ms"
        private const val KEY_TOTAL_DURATION = "total_duration_ms"
        private const val KEY_ACTIVE_TASK_ID = "active_task_id"
        private const val KEY_ACTIVE_TASK_TITLE = "active_task_title"
        private const val KEY_BLOCKED_ATTEMPTS = "blocked_attempts"
        private const val KEY_STARTED_WALL_AT = "started_wall_at"
        private const val KEY_TODAY_PROGRESS_PCT = "today_progress_pct"
        private const val KEY_WHITELIST_MODE_SYNC = "whitelist_mode_sync"
        private const val KEY_WHITELIST_PKGS_SYNC = "whitelist_pkgs_sync"

        private val DS_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val DS_WHITELIST_MODE = stringPreferencesKey("whitelist_mode")
        private val DS_WHITELIST_PACKAGES = stringSetPreferencesKey("whitelist_packages")
        private val DS_DEFAULT_LOCK_MINUTES = intPreferencesKey("default_lock_minutes")
        private val DS_AUTO_COMPLETE_TASK = booleanPreferencesKey("auto_complete_task")
    }

    private val deviceProtectedPrefs: SharedPreferences by lazy {
        val dpContext = context.createDeviceProtectedStorageContext()
        dpContext.getSharedPreferences(DP_PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _lockState = MutableStateFlow(readPersistedLockState())
    val lockState: StateFlow<LockState> = _lockState.asStateFlow()

    private val _assertOverlaySignal = MutableStateFlow(0L)
    val assertOverlaySignal: StateFlow<Long> = _assertOverlaySignal.asStateFlow()

    fun emitAssertOverlaySignal() {
        _assertOverlaySignal.value = SystemClock.elapsedRealtime()
    }

    val onboardingCompleted: Flow<Boolean> = context.ironFocusDataStore.data.map { prefs ->
        prefs[DS_ONBOARDING_DONE] ?: false
    }

    val whitelistMode: Flow<WhitelistMode> = context.ironFocusDataStore.data.map { prefs ->
        val raw = prefs[DS_WHITELIST_MODE] ?: WhitelistMode.CALLS_ONLY.name
        runCatching { WhitelistMode.valueOf(raw) }.getOrDefault(WhitelistMode.CALLS_ONLY)
    }

    val whitelistedPackages: Flow<Set<String>> = context.ironFocusDataStore.data.map { prefs ->
        prefs[DS_WHITELIST_PACKAGES] ?: emptySet()
    }

    val defaultLockMinutes: Flow<Int> = context.ironFocusDataStore.data.map { prefs ->
        prefs[DS_DEFAULT_LOCK_MINUTES] ?: 30
    }

    val autoCompleteTaskOnFinish: Flow<Boolean> = context.ironFocusDataStore.data.map { prefs ->
        prefs[DS_AUTO_COMPLETE_TASK] ?: true
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.ironFocusDataStore.edit { it[DS_ONBOARDING_DONE] = completed }
    }

    suspend fun setWhitelistMode(mode: WhitelistMode) {
        if (isCurrentlyLockedSync()) return
        context.ironFocusDataStore.edit { it[DS_WHITELIST_MODE] = mode.name }
        deviceProtectedPrefs.edit().putString(KEY_WHITELIST_MODE_SYNC, mode.name).apply()
        syncCrossProcessState()
    }

    suspend fun setWhitelistedPackages(packages: Set<String>) {
        if (isCurrentlyLockedSync()) return
        val capped = packages.take(2).toSet()
        context.ironFocusDataStore.edit { it[DS_WHITELIST_PACKAGES] = capped }
        deviceProtectedPrefs.edit().putStringSet(KEY_WHITELIST_PKGS_SYNC, capped).apply()
        syncCrossProcessState()
    }

    suspend fun setDefaultLockMinutes(minutes: Int) {
        context.ironFocusDataStore.edit { it[DS_DEFAULT_LOCK_MINUTES] = minutes.coerceIn(1, 720) }
    }

    suspend fun setAutoCompleteTaskOnFinish(enabled: Boolean) {
        context.ironFocusDataStore.edit { it[DS_AUTO_COMPLETE_TASK] = enabled }
    }

    fun getWhitelistModeSync(): WhitelistMode {
        val raw = deviceProtectedPrefs.getString(KEY_WHITELIST_MODE_SYNC, WhitelistMode.CALLS_ONLY.name)
        return runCatching { WhitelistMode.valueOf(raw ?: WhitelistMode.CALLS_ONLY.name) }
            .getOrDefault(WhitelistMode.CALLS_ONLY)
    }

    fun getWhitelistedPackagesSync(): Set<String> {
        return deviceProtectedPrefs.getStringSet(KEY_WHITELIST_PKGS_SYNC, emptySet()) ?: emptySet()
    }

    fun isCurrentlyLockedSync(): Boolean = deviceProtectedPrefs.getBoolean(KEY_IS_LOCKED, false)

    fun startLockSession(
        durationMillis: Long,
        taskId: Long?,
        taskTitle: String,
        todayProgressPercent: Int
    ) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val endElapsed = nowElapsed + durationMillis
        val nowWall = System.currentTimeMillis()
        deviceProtectedPrefs.edit()
            .putBoolean(KEY_IS_LOCKED, true)
            .putLong(KEY_END_ELAPSED, endElapsed)
            .putLong(KEY_REMAINING_SNAPSHOT, durationMillis)
            .putLong(KEY_TOTAL_DURATION, durationMillis)
            .putLong(KEY_ACTIVE_TASK_ID, taskId ?: -1L)
            .putString(KEY_ACTIVE_TASK_TITLE, taskTitle)
            .putInt(KEY_BLOCKED_ATTEMPTS, 0)
            .putLong(KEY_STARTED_WALL_AT, nowWall)
            .putInt(KEY_TODAY_PROGRESS_PCT, todayProgressPercent)
            .commit()

        _lockState.value = LockState(
            isLocked = true,
            remainingMillis = durationMillis,
            totalDurationMillis = durationMillis,
            endElapsedRealtime = endElapsed,
            activeTaskId = taskId,
            activeTaskTitle = taskTitle,
            blockedAttempts = 0,
            isCallActive = _lockState.value.isCallActive,
            todayProgressPercent = todayProgressPercent
        )
        syncCrossProcessState()
    }

    fun updateRemainingSnapshot(remainingMillis: Long, persistToDisk: Boolean = true) {
        if (!isCurrentlyLockedSync()) return
        val safeRemaining = remainingMillis.coerceAtLeast(0L)
        if (persistToDisk) {
            deviceProtectedPrefs.edit()
                .putLong(KEY_REMAINING_SNAPSHOT, safeRemaining)
                .apply()
        }
        _lockState.value = _lockState.value.copy(
            remainingMillis = safeRemaining
        )
    }

    fun restoreAfterReboot(): Boolean {
        if (!deviceProtectedPrefs.getBoolean(KEY_IS_LOCKED, false)) return false
        val remaining = deviceProtectedPrefs.getLong(KEY_REMAINING_SNAPSHOT, 0L)
        if (remaining <= 0L) {
            clearLockSession()
            return false
        }
        val newEnd = SystemClock.elapsedRealtime() + remaining
        deviceProtectedPrefs.edit()
            .putLong(KEY_END_ELAPSED, newEnd)
            .commit()
        _lockState.value = readPersistedLockState()
        syncCrossProcessState()
        return true
    }

    fun incrementBlockedAttempt(): Int {
        val updated = deviceProtectedPrefs.getInt(KEY_BLOCKED_ATTEMPTS, 0) + 1
        deviceProtectedPrefs.edit().putInt(KEY_BLOCKED_ATTEMPTS, updated).apply()
        _lockState.value = _lockState.value.copy(blockedAttempts = updated)
        return updated
    }

    fun setCallActive(active: Boolean) {
        _lockState.value = _lockState.value.copy(isCallActive = active)
        syncCrossProcessState()
    }

    fun updateTodayProgressPercent(percent: Int) {
        deviceProtectedPrefs.edit().putInt(KEY_TODAY_PROGRESS_PCT, percent).apply()
        _lockState.value = _lockState.value.copy(todayProgressPercent = percent)
    }

    fun getStartedWallAt(): Long = deviceProtectedPrefs.getLong(KEY_STARTED_WALL_AT, System.currentTimeMillis())

    fun clearLockSession() {
        deviceProtectedPrefs.edit()
            .putBoolean(KEY_IS_LOCKED, false)
            .putLong(KEY_END_ELAPSED, 0L)
            .putLong(KEY_REMAINING_SNAPSHOT, 0L)
            .putLong(KEY_TOTAL_DURATION, 0L)
            .putLong(KEY_ACTIVE_TASK_ID, -1L)
            .putInt(KEY_BLOCKED_ATTEMPTS, 0)
            .commit()
        _lockState.value = LockState(isLocked = false)
        syncCrossProcessState()
    }

    private fun syncCrossProcessState() {
        val state = readPersistedLockState()
        CrossProcessLockState.write(
            context = context,
            snapshot = LockIpcSnapshot(
                isLocked = state.isLocked,
                endElapsedRealtime = state.endElapsedRealtime,
                isCallActive = _lockState.value.isCallActive,
                whitelistMode = getWhitelistModeSync(),
                whitelistPackages = getWhitelistedPackagesSync()
            )
        )
    }

    fun readPersistedLockState(): LockState {
        val locked = deviceProtectedPrefs.getBoolean(KEY_IS_LOCKED, false)
        if (!locked) return LockState(isLocked = false)
        val endElapsed = deviceProtectedPrefs.getLong(KEY_END_ELAPSED, 0L)
        val nowElapsed = SystemClock.elapsedRealtime()
        val remaining = (endElapsed - nowElapsed).coerceAtLeast(0L)
        val taskIdRaw = deviceProtectedPrefs.getLong(KEY_ACTIVE_TASK_ID, -1L)
        return LockState(
            isLocked = true,
            remainingMillis = remaining,
            totalDurationMillis = deviceProtectedPrefs.getLong(KEY_TOTAL_DURATION, 0L),
            endElapsedRealtime = endElapsed,
            activeTaskId = if (taskIdRaw > 0L) taskIdRaw else null,
            activeTaskTitle = deviceProtectedPrefs.getString(KEY_ACTIVE_TASK_TITLE, "Deep Focus Session")
                ?: "Deep Focus Session",
            blockedAttempts = deviceProtectedPrefs.getInt(KEY_BLOCKED_ATTEMPTS, 0),
            isCallActive = false,
            todayProgressPercent = deviceProtectedPrefs.getInt(KEY_TODAY_PROGRESS_PCT, 0)
        )
    }
}
