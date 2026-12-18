package com.ironfocus.app.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.ironfocus.app.MainActivity
import com.ironfocus.app.R
import com.ironfocus.app.data.local.entity.FocusSessionEntity
import com.ironfocus.app.data.preferences.CrossProcessLockState
import com.ironfocus.app.data.preferences.LockPreferencesRepository
import com.ironfocus.app.data.repository.FocusRepository
import com.ironfocus.app.data.repository.GoalRepository
import com.ironfocus.app.domain.model.InstalledAppInfo
import com.ironfocus.app.domain.model.WhitelistMode
import com.ironfocus.app.ui.lockscreen.LockScreenOverlay
import com.ironfocus.app.ui.lockscreen.WhitelistedFloatingPill
import com.ironfocus.app.ui.theme.IronFocusTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class LockdownService : Service() {

    companion object {
        const val ACTION_START_LOCK = "com.ironfocus.app.action.START_LOCK"
        const val ACTION_ASSERT_OVERLAY = "com.ironfocus.app.action.ASSERT_OVERLAY"
        const val ACTION_EMERGENCY_UNLOCK = "com.ironfocus.app.action.EMERGENCY_UNLOCK"
        const val ACTION_SET_WHITELIST_APP_FOREGROUND = "com.ironfocus.app.action.SET_WHITELIST_APP_FOREGROUND"
        const val EXTRA_WHITELIST_ACTIVE = "extra_whitelist_active"

        private const val CHANNEL_ID = "ironfocus_lockdown_channel"
        private const val NOTIFICATION_ID = 7001

        @Volatile
        var isRunning: Boolean = false
            private set
    }

    @Inject lateinit var lockPreferencesRepository: LockPreferencesRepository
    @Inject lateinit var goalRepository: GoalRepository
    @Inject lateinit var focusRepository: FocusRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var timerRunnable: Runnable? = null
    private var overlayRemainingState by mutableLongStateOf(0L)

    private lateinit var windowManager: WindowManager
    private lateinit var telephonyManager: TelephonyManager

    private var overlayContainer: FrameLayout? = null
    private var overlayComposeView: ComposeView? = null
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var overlayLayoutParams: WindowManager.LayoutParams? = null

    private var pillContainer: FrameLayout? = null
    private var pillLifecycleOwner: OverlayLifecycleOwner? = null

    private var isCallActive = false
    private var isWhitelistAppForeground = false
    private var lastAppliedOverlayHidden: Boolean? = null
    private var isIpcReceiverRegistered = false

    private val accessibilityIpcReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                CrossProcessLockState.ACTION_ASSERT_OVERLAY_IPC -> {
                    if (lockPreferencesRepository.isCurrentlyLockedSync()) {
                        isWhitelistAppForeground = false
                        ensureOverlayAttached()
                        updateOverlayVisibility()
                    }
                }
                CrossProcessLockState.ACTION_INCREMENT_BLOCKED_IPC -> {
                    if (lockPreferencesRepository.isCurrentlyLockedSync()) {
                        lockPreferencesRepository.incrementBlockedAttempt()
                    }
                }
            }
        }
    }

    private var telephonyCallback: Any? = null
    @Suppress("DEPRECATION")
    private var legacyPhoneStateListener: PhoneStateListener? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        createNotificationChannel()

        runCatching {
            val filter = IntentFilter().apply {
                addAction(CrossProcessLockState.ACTION_ASSERT_OVERLAY_IPC)
                addAction(CrossProcessLockState.ACTION_INCREMENT_BLOCKED_IPC)
            }
            ContextCompat.registerReceiver(
                this,
                accessibilityIpcReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isIpcReceiverRegistered = true
        }

        serviceScope.launch {
            var lastSignal = 0L
            lockPreferencesRepository.assertOverlaySignal.collect { signal ->
                if (signal > lastSignal && signal != 0L) {
                    lastSignal = signal
                    if (lockPreferencesRepository.isCurrentlyLockedSync()) {
                        isWhitelistAppForeground = false
                        ensureOverlayAttached()
                        updateOverlayVisibility()
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_EMERGENCY_UNLOCK -> {
                completeAndStopLock(completedNormally = false)
                return START_NOT_STICKY
            }
            ACTION_SET_WHITELIST_APP_FOREGROUND -> {
                val active = intent.getBooleanExtra(EXTRA_WHITELIST_ACTIVE, false)
                isWhitelistAppForeground = active
                updateOverlayVisibility()
                return START_STICKY
            }
            ACTION_ASSERT_OVERLAY -> {
                if (lockPreferencesRepository.isCurrentlyLockedSync()) {
                    isWhitelistAppForeground = false
                    ensureForegroundStarted()
                    ensureOverlayAttached()
                    updateOverlayVisibility()
                }
                return START_STICKY
            }
            else -> {
                if (!lockPreferencesRepository.isCurrentlyLockedSync()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                ensureForegroundStarted()
                registerCallStateMonitor()
                ensureOverlayAttached()
                updateOverlayVisibility()
                startMonotonicTimerLoop()
                return START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isRunning = false
        stopMonotonicTimerLoop()
        if (isIpcReceiverRegistered) {
            runCatching { unregisterReceiver(accessibilityIpcReceiver) }
            isIpcReceiverRegistered = false
        }
        val state = lockPreferencesRepository.readPersistedLockState()
        if (state.isLocked) {
            lockPreferencesRepository.updateRemainingSnapshot(state.remainingMillis, persistToDisk = true)
        }
        unregisterCallStateMonitor()
        detachOverlay()
        detachWhitelistPill()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureForegroundStarted() {
        val state = lockPreferencesRepository.readPersistedLockState()
        val notification = buildNotification(state.activeTaskTitle, state.remainingMillis)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopMonotonicTimerLoop() {
        timerRunnable?.let { mainHandler.removeCallbacks(it) }
        timerRunnable = null
    }

    private fun startMonotonicTimerLoop() {
        stopMonotonicTimerLoop()
        var tickCount = 0
        val runnable = object : Runnable {
            override fun run() {
                val state = lockPreferencesRepository.readPersistedLockState()
                if (!state.isLocked) {
                    stopSelf()
                    return
                }
                val remaining = (state.endElapsedRealtime - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                overlayRemainingState = remaining
                val shouldPersist = (tickCount % 40 == 0) // Every ~10 seconds
                lockPreferencesRepository.updateRemainingSnapshot(remaining, persistToDisk = shouldPersist)

                if (tickCount % 20 == 0) { // Every ~5 seconds
                    runCatching {
                        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        nm.notify(NOTIFICATION_ID, buildNotification(state.activeTaskTitle, remaining))
                    }
                }
                tickCount++

                if (remaining <= 0L) {
                    completeAndStopLock(completedNormally = true)
                    return
                }
                mainHandler.postDelayed(this, 250L)
            }
        }
        timerRunnable = runnable
        mainHandler.post(runnable)
    }

    private fun completeAndStopLock(completedNormally: Boolean) {
        stopMonotonicTimerLoop()
        val snapshot = lockPreferencesRepository.readPersistedLockState()
        val startedAt = lockPreferencesRepository.getStartedWallAt()
        val endedAt = System.currentTimeMillis()
        val elapsedMillis = (snapshot.totalDurationMillis - snapshot.remainingMillis).coerceAtLeast(0L)
        val actualMinutes = if (completedNormally) {
            (snapshot.totalDurationMillis / 60_000L).toInt().coerceAtLeast(1)
        } else {
            (elapsedMillis / 60_000L).toInt()
        }
        val plannedMinutes = (snapshot.totalDurationMillis / 60_000L).toInt().coerceAtLeast(1)

        detachOverlay()
        detachWhitelistPill()
        lockPreferencesRepository.clearLockSession()
        isWhitelistAppForeground = false

        serviceScope.launch(Dispatchers.IO) {
            try {
                focusRepository.recordFocusSession(
                    FocusSessionEntity(
                        taskId = snapshot.activeTaskId,
                        taskTitle = snapshot.activeTaskTitle,
                        plannedMinutes = plannedMinutes,
                        actualMinutes = actualMinutes,
                        blockedAttempts = snapshot.blockedAttempts,
                        startedAt = startedAt,
                        endedAt = endedAt,
                        completedNormally = completedNormally,
                        epochDay = LocalDate.now().toEpochDay()
                    )
                )
                snapshot.activeTaskId?.let { taskId ->
                    val autoComplete = lockPreferencesRepository.autoCompleteTaskOnFinish.first()
                    if (completedNormally && autoComplete) {
                        goalRepository.markTaskCompletedById(taskId, actualMinutes)
                    } else {
                        goalRepository.addFocusedMinutesToTask(taskId, actualMinutes)
                    }
                }
            } catch (_: Throwable) {
                // Ensure service shutdown always completes cleanly
            } finally {
                mainHandler.post {
                    runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
                    runCatching { stopSelf() }
                }
            }
        }
    }

    private fun ensureOverlayAttached() {
        if (!Settings.canDrawOverlays(this)) return
        if (overlayContainer != null) return

        val lifecycleOwner = OverlayLifecycleOwner().apply {
            onCreate()
        }
        overlayLifecycleOwner = lifecycleOwner

        val container = object : FrameLayout(this) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK ||
                    event.keyCode == KeyEvent.KEYCODE_HOME ||
                    event.keyCode == KeyEvent.KEYCODE_APP_SWITCH
                ) {
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            isFocusableInTouchMode = true
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        }

        val whitelistedApps = loadWhitelistedApps()

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                IronFocusTheme {
                    val lockState by lockPreferencesRepository.lockState.collectAsState()
                    val effectiveState = lockState.copy(
                        remainingMillis = if (overlayRemainingState > 0L) overlayRemainingState else lockState.remainingMillis
                    )
                    LockScreenOverlay(
                        lockState = effectiveState,
                        whitelistedApps = whitelistedApps,
                        onLaunchWhitelistedApp = { pkg -> launchWhitelistedApp(pkg) }
                    )
                }
            }
        }

        container.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        overlayLayoutParams = params
        overlayContainer = container
        overlayComposeView = composeView

        runCatching {
            windowManager.addView(container, params)
            container.post {
                if (overlayLifecycleOwner === lifecycleOwner) {
                    lifecycleOwner.onStart()
                    lifecycleOwner.onResume()
                    container.requestFocus()
                    applyImmersiveMode(container)
                }
            }
        }
    }

    private fun loadWhitelistedApps(): List<InstalledAppInfo> {
        if (lockPreferencesRepository.getWhitelistModeSync() != WhitelistMode.CALLS_AND_UTILITY) {
            return emptyList()
        }
        val pkgs = lockPreferencesRepository.getWhitelistedPackagesSync()
        val pm = packageManager
        return pkgs.mapNotNull { pkg ->
            runCatching {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                val label = pm.getApplicationLabel(appInfo).toString()
                InstalledAppInfo(packageName = pkg, label = label)
            }.getOrNull()
        }
    }

    private fun launchWhitelistedApp(packageName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        } ?: return
        isWhitelistAppForeground = true
        updateOverlayVisibility()
        runCatching { startActivity(launchIntent) }
    }

    private fun updateOverlayVisibility() {
        val container = overlayContainer ?: return
        val params = overlayLayoutParams ?: return

        val shouldHideFullOverlay = isCallActive || isWhitelistAppForeground
        if (lastAppliedOverlayHidden != shouldHideFullOverlay) {
            lastAppliedOverlayHidden = shouldHideFullOverlay
            if (shouldHideFullOverlay) {
                container.visibility = View.GONE
                params.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            } else {
                container.visibility = View.VISIBLE
                params.flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                container.post { applyImmersiveMode(container) }
            }
            runCatching { windowManager.updateViewLayout(container, params) }
        }

        if (isWhitelistAppForeground && !isCallActive) {
            ensureWhitelistPillAttached()
        } else {
            detachWhitelistPill()
        }
    }

    private fun ensureWhitelistPillAttached() {
        if (!Settings.canDrawOverlays(this)) return
        if (pillContainer != null) return

        val owner = OverlayLifecycleOwner().apply {
            onCreate()
        }
        pillLifecycleOwner = owner

        val frame = FrameLayout(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
        }
        val compose = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                IronFocusTheme {
                    val state by lockPreferencesRepository.lockState.collectAsState()
                    val remaining = if (overlayRemainingState > 0L) overlayRemainingState else state.remainingMillis
                    WhitelistedFloatingPill(
                        remainingMillis = remaining,
                        onReturnToLock = {
                            isWhitelistAppForeground = false
                            updateOverlayVisibility()
                        }
                    )
                }
            }
        }
        frame.addView(compose)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 24
            y = 120
        }

        pillContainer = frame
        runCatching {
            windowManager.addView(frame, params)
            frame.post {
                owner.onStart()
                owner.onResume()
            }
        }
    }

    private fun detachWhitelistPill() {
        val frame = pillContainer ?: return
        runCatching { pillLifecycleOwner?.onDestroy() }
        runCatching { windowManager.removeView(frame) }
        pillLifecycleOwner = null
        pillContainer = null
    }

    private fun detachOverlay() {
        val container = overlayContainer ?: return
        runCatching { overlayLifecycleOwner?.onPause() }
        runCatching { overlayLifecycleOwner?.onStop() }
        runCatching { overlayLifecycleOwner?.onDestroy() }
        runCatching { windowManager.removeView(container) }
        overlayLifecycleOwner = null
        overlayComposeView = null
        overlayContainer = null
        overlayLayoutParams = null
        lastAppliedOverlayHidden = null
    }

    private fun applyImmersiveMode(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.windowInsetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            view.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                )
        }
    }

    private fun registerCallStateMonitor() {
        val hasPhonePerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPhonePerm) return

        // Evaluate initial call state safely
        @Suppress("DEPRECATION")
        handleCallStateChanged(telephonyManager.callState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (telephonyCallback != null) return
            val callback = CallStateCallbackImpl { state -> handleCallStateChanged(state) }
            telephonyCallback = callback
            runCatching {
                telephonyManager.registerTelephonyCallback(mainExecutor, callback)
            }
        } else {
            if (legacyPhoneStateListener != null) return
            @Suppress("DEPRECATION")
            val listener = object : PhoneStateListener() {
                @Deprecated("Deprecated in Java")
                override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                    handleCallStateChanged(state)
                }
            }
            legacyPhoneStateListener = listener
            @Suppress("DEPRECATION")
            runCatching {
                telephonyManager.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
            }
        }
    }

    private fun unregisterCallStateMonitor() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cb = telephonyCallback as? TelephonyCallback ?: return
            runCatching { telephonyManager.unregisterTelephonyCallback(cb) }
            telephonyCallback = null
        } else {
            @Suppress("DEPRECATION")
            val listener = legacyPhoneStateListener ?: return
            @Suppress("DEPRECATION")
            runCatching { telephonyManager.listen(listener, PhoneStateListener.LISTEN_NONE) }
            legacyPhoneStateListener = null
        }
    }

    private fun handleCallStateChanged(state: Int) {
        val active = state == TelephonyManager.CALL_STATE_RINGING ||
            state == TelephonyManager.CALL_STATE_OFFHOOK
        if (active != isCallActive) {
            isCallActive = active
            lockPreferencesRepository.setCallActive(active)
            updateOverlayVisibility()
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private class CallStateCallbackImpl(
        private val onState: (Int) -> Unit
    ) : TelephonyCallback(), TelephonyCallback.CallStateListener {
        override fun onCallStateChanged(state: Int) {
            onState(state)
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "IronFocus Lockdown",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Active strict focus lockdown status"
            setShowBadge(false)
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(taskTitle: String, remainingMillis: Long): Notification {
        val totalSec = (remainingMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600
        val mins = (totalSec % 3600) / 60
        val secs = totalSec % 60
        val formatted = if (hours > 0) {
            String.format("%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("IronFocus Locked • $formatted")
            .setContentText("Focusing on: $taskTitle (Incoming calls allowed)")
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }
}
