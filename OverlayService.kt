package com.example.gamehub.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.gamehub.MainActivity
import com.example.gamehub.data.GameHubPrefs
import com.example.gamehub.data.Telemetry
import com.example.gamehub.data.TelemetryRepository
import com.example.gamehub.domain.BoostMode
import com.example.gamehub.domain.BoostState
import com.example.gamehub.domain.GameModeController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class OverlayService : Service() {

    companion object {
        const val ACTION_STOP = "com.example.gamehub.STOP_OVERLAY"
        private const val CHANNEL_ID = "gamehub_overlay"
        private const val NOTIF_ID = 1001
    }

    private lateinit var wm: WindowManager
    private lateinit var telemetryRepo: TelemetryRepository
    private val prefs by lazy { GameHubPrefs(this) }
    private val owner = OverlayLifecycleOwner()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val telemetry = MutableStateFlow(Telemetry())
    private val expanded = mutableStateOf(false)
    private val sessionStart = SystemClock.elapsedRealtime()

    private var handleView: ComposeView? = null
    private var tintView: View? = null
    private var params: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        telemetryRepo = TelemetryRepository(this)
        owner.start()
        createChannel()

        // Low-priority notification keeps the service alive during play.
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }

        scope.launch { BoostState.mode.collect { updateTint(it) } }
        scope.launch {
            while (isActive) {
                val snap = telemetryRepo.snapshot()
                telemetry.value = snap.copy(latencyMs = telemetryRepo.latencyMs())
                delay(2000)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (handleView == null) addHandle()
        return START_STICKY
    }

    private fun addHandle() {
        val metrics = resources.displayMetrics
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = metrics.widthPixels - dp(34)
            y = metrics.heightPixels / 3
        }
        params = lp

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                OverlayRoot(
                    expandedState = expanded,
                    telemetry = telemetry,
                    sessionStartMs = sessionStart,
                    onDrag = { dx, dy -> moveBy(dx, dy) },
                    onMode = { changeMode(it) },
                    onClose = { stopSelf() }
                )
            }
        }
        handleView = view
        wm.addView(view, lp)
    }

    private fun moveBy(dx: Float, dy: Float) {
        val lp = params ?: return
        val view = handleView ?: return
        val metrics = resources.displayMetrics
        lp.x = (lp.x + dx.roundToInt()).coerceIn(0, metrics.widthPixels - dp(40))
        lp.y = (lp.y + dy.roundToInt()).coerceIn(0, metrics.heightPixels - dp(120))
        wm.updateViewLayout(view, lp)
    }

    private fun changeMode(mode: BoostMode) {
        scope.launch {
            prefs.setMode(mode)
            BoostState.mode.value = mode
            GameModeController.apply(this@OverlayService, prefs, mode)
        }
    }

    /** Soft accent tint over the screen. Non-touchable, so it never blocks input. */
    private fun updateTint(mode: BoostMode) {
        tintView?.let { runCatching { wm.removeView(it) } }
        tintView = null
        if (mode == BoostMode.BALANCED) return

        val view = View(this).apply {
            setBackgroundColor(if (mode == BoostMode.POWER_SAVING) 0x1400E676 else 0x14FF6D00)
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        tintView = view
        wm.addView(view, lp)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Floating dashboard", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("GameHub dashboard is active")
            .setContentText("Floating performance panel is running")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setOngoing(true)
            .setContentIntent(open)
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        handleView?.let { runCatching { wm.removeView(it) } }
        tintView?.let { runCatching { wm.removeView(it) } }
        owner.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
