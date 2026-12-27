package com.so2helper.app.services

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.app.ServiceCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.so2helper.app.MainActivity
import com.so2helper.app.R
import com.so2helper.app.So2HelperApp
import com.so2helper.app.models.AppSettings
import com.so2helper.app.models.Team
import com.so2helper.app.ui.overlay.BubbleContent
import com.so2helper.app.ui.overlay.OverlayActions
import com.so2helper.app.ui.overlay.PanelContent
import com.so2helper.app.ui.theme.So2Theme
import com.so2helper.app.utils.Utils
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class OverlayService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

  companion object {
    const val ACTION_START = "com.so2helper.app.action.START"
    const val ACTION_STOP = "com.so2helper.app.action.STOP"
    const val NOTIF_ID = 1001
    private const val TAG = "SO2Overlay"
    val isRunning = MutableStateFlow(false)
    val overlayFps = MutableStateFlow(0)
    val lastError = MutableStateFlow<String?>(null)
  }

  private val lifecycleRegistry = LifecycleRegistry(this)
  private val store = ViewModelStore()
  private val savedStateController = SavedStateRegistryController.create(this)
  override val lifecycle: Lifecycle get() = lifecycleRegistry
  override val viewModelStore: ViewModelStore get() = store
  override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

  private lateinit var windowManager: WindowManager
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val gameRepo get() = (application as So2HelperApp).gameRepository
  private val settingsRepo get() = (application as So2HelperApp).settingsRepository

  private var bubbleView: ComposeView? = null
  private var bubbleParams: WindowManager.LayoutParams? = null
  private var panelRoot: View? = null
  private var panelView: ComposeView? = null
  private var currentSettings = AppSettings.DEFAULT
  private val panelMaxHeightPx = MutableStateFlow(400)
  private var lastOutsideClose = 0L
  private var frameCallback: Choreographer.FrameCallback? = null
  private var frames = 0
  private var fpsWindowStart = 0L
  private var refreshHz = 0

  override fun onCreate() {
    super.onCreate()
    savedStateController.performAttach()
    savedStateController.performRestore(null)
    lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    windowManager = getSystemService(WindowManager::class.java)
    refreshHz = Utils.displayRefreshHz(this)
    panelMaxHeightPx.value = (resources.displayMetrics.heightPixels * 0.68f).toInt()
    scope.launch { settingsRepo.settings.collect { currentSettings = it } }
    scope.launch { gameRepo.events.collect { if (currentSettings.vibration) Utils.vibrate(this@OverlayService, it.kind) } }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
    if (!Utils.canDrawOverlays(this)) {
      lastError.value = "Нет разрешения на плавающее окно — выдайте его в настройках"
      stopSelf(); return START_NOT_STICKY
    }
    if (bubbleView == null) {
      try {
        startInForeground(); showBubble(); startFpsMeter(); isRunning.value = true
      } catch (e: Exception) {
        Log.e(TAG, "Не удалось запустить оверлей", e)
        lastError.value = "Не удалось запустить панель: ${e.message}"
        stopSelf()
      }
    }
    return START_STICKY
  }

  private fun startInForeground() {
    val openIntent = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val stopIntent = PendingIntent.getService(this, 1, Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val notification = Notification.Builder(this, So2HelperApp.CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(getString(R.string.notif_title))
      .setContentText(getString(R.string.notif_text))
      .setOngoing(true).setShowWhen(false).setContentIntent(openIntent)
      .addAction(Notification.Action.Builder(R.drawable.ic_notification, getString(R.string.notif_stop), stopIntent).build())
      .build()
    ServiceCompat.startForeground(this, NOTIF_ID, notification,
      if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
  }

  private fun overlayFlags(extra: Int = 0): Int =
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
      WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
      WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
      WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or extra

  private fun newComposeView(content: @androidx.compose.runtime.Composable () -> Unit): ComposeView =
    ComposeView(this).apply {
      setViewTreeLifecycleOwner(this@OverlayService)
      setViewTreeViewModelStoreOwner(this@OverlayService)
      setViewTreeSavedStateRegistryOwner(this@OverlayService)
      setContent(content)
    }

  private fun showBubble() {
    val metrics = resources.displayMetrics
    val density = metrics.density
    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, overlayFlags(), PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.TOP or Gravity.START
      x = if (currentSettings.bubbleX >= 0) currentSettings.bubbleX else (metrics.widthPixels - 66 * density).toInt()
      y = if (currentSettings.bubbleY >= 0) currentSettings.bubbleY else (metrics.heightPixels / 3f).toInt()
    }
    val view = newComposeView {
      val s by settingsRepo.settings.collectAsStateWithLifecycle(initialValue = AppSettings.DEFAULT)
      So2Theme(s) {
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density * s.panelScale, d.fontScale)) { BubbleContent(s.overlayAlpha) }
      }
    }
    val slop = ViewConfiguration.get(this).scaledTouchSlop
    view.setOnTouchListener(object : View.OnTouchListener {
      private var downX = 0f; private var downY = 0f
      private var startX = 0; private var startY = 0
      private var dragging = false; private var downTime = 0L
      override fun onTouch(v: View, e: MotionEvent): Boolean {
        when (e.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            downX = e.rawX; downY = e.rawY; startX = params.x; startY = params.y
            dragging = false; downTime = SystemClock.uptimeMillis()
          }
          MotionEvent.ACTION_MOVE -> {
            val dx = e.rawX - downX; val dy = e.rawY - downY
            if (!dragging && hypot(dx, dy) > slop) dragging = true
            if (dragging) {
              val m = resources.displayMetrics
              val w = if (v.width > 0) v.width else (54 * m.density).toInt()
              val h = if (v.height > 0) v.height else (54 * m.density).toInt()
              params.x = (startX + dx.toInt()).coerceIn(0, (m.widthPixels - w).coerceAtLeast(0))
              params.y = (startY + dy.toInt()).coerceIn(0, (m.heightPixels - h).coerceAtLeast(0))
              runCatching { windowManager.updateViewLayout(v, params) }
            }
          }
          MotionEvent.ACTION_UP -> {
            if (!dragging && SystemClock.uptimeMillis() - downTime < 600) togglePanel()
            else if (dragging) scope.launch { settingsRepo.update { it.copy(bubbleX = params.x, bubbleY = params.y) } }
          }
        }
        return true
      }
    })
    params.x = params.x.coerceIn(0, (metrics.widthPixels - (66 * density).toInt()).coerceAtLeast(0))
    params.y = params.y.coerceIn(0, (metrics.heightPixels - (66 * density).toInt()).coerceAtLeast(0))
    windowManager.addView(view, params)
    bubbleView = view
    bubbleParams = params
  }

  private fun togglePanel() {
    if (panelRoot != null) hidePanel()
    else {
      if (SystemClock.uptimeMillis() - lastOutsideClose < 350) return
      showPanel()
    }
  }

  private val actions = object : OverlayActions {
    override fun toggleRound() = gameRepo.toggleRound()
    override fun resetRound() = gameRepo.resetRound()
    override fun plantBomb() = gameRepo.plantBomb()
    override fun defuseBomb() = gameRepo.startDefuse()
    override fun resetBomb() = gameRepo.resetBomb()
    override fun addScore(team: Team, delta: Int) = gameRepo.addScore(team, delta)
    override fun setScale(value: Float) { scope.launch { settingsRepo.update { it.copy(panelScale = value.coerceIn(0.7f, 1.5f)) } } }
    override fun setAlpha(value: Float) { scope.launch { settingsRepo.update { it.copy(overlayAlpha = value.coerceIn(0.3f, 1f)) } } }
    override fun collapse() = hidePanel()
    override fun stop() = stopSelf()
  }

  private fun showPanel() {
    if (panelRoot != null) return
    val metrics = resources.displayMetrics
    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      overlayFlags(WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH), PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.TOP or Gravity.END
      x = (8 * metrics.density).toInt()
      y = (metrics.heightPixels * 0.08f).toInt()
    }
    val compose = newComposeView {
      val s by settingsRepo.settings.collectAsStateWithLifecycle(initialValue = AppSettings.DEFAULT)
      val m by gameRepo.state.collectAsStateWithLifecycle()
      val fps by overlayFps.collectAsStateWithLifecycle()
      val maxPx by panelMaxHeightPx.collectAsStateWithLifecycle()
      So2Theme(s) {
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density * s.panelScale, d.fontScale)) {
          val maxDp = with(LocalDensity.current) { maxPx.toDp() }
          PanelContent(s, m, fps, refreshHz, maxDp, gameRepo.events, actions)
        }
      }
    }
    val root = object : FrameLayout(this) {
      override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
          lastOutsideClose = SystemClock.uptimeMillis(); hidePanel(); return true
        }
        return super.dispatchTouchEvent(ev)
      }
    }.apply { addView(compose) }
    try {
      windowManager.addView(root, params); panelRoot = root; panelView = compose
    } catch (e: Exception) {
      Log.e(TAG, "Не удалось открыть панель", e)
      lastError.value = "Панель не открылась: ${e.message}"
    }
  }

  private fun hidePanel() {
    panelRoot?.let { runCatching { windowManager.removeViewImmediate(it) } }
    panelRoot = null; panelView = null
  }

  private fun startFpsMeter() {
    frames = 0
    fpsWindowStart = SystemClock.uptimeMillis()
    val callback = object : Choreographer.FrameCallback {
      override fun doFrame(frameTimeNanos: Long) {
        frames++
        val now = SystemClock.uptimeMillis()
        val dt = now - fpsWindowStart
        if (dt >= 1000) {
          overlayFps.value = (frames * 1000f / dt).roundToInt()
          frames = 0; fpsWindowStart = now
        }
        Choreographer.getInstance().postFrameCallback(this)
      }
    }
    frameCallback = callback
    Choreographer.getInstance().postFrameCallback(callback)
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    panelMaxHeightPx.value = (resources.displayMetrics.heightPixels * 0.68f).toInt()
    val v = bubbleView ?: return
    val p = bubbleParams ?: return
    val m = resources.displayMetrics
    val w = if (v.width > 0) v.width else (54 * m.density).toInt()
    val h = if (v.height > 0) v.height else (54 * m.density).toInt()
    p.x = p.x.coerceIn(0, (m.widthPixels - w).coerceAtLeast(0))
    p.y = p.y.coerceIn(0, (m.heightPixels - h).coerceAtLeast(0))
    runCatching { windowManager.updateViewLayout(v, p) }
  }

  override fun onDestroy() {
    frameCallback?.let { Choreographer.getInstance().removeFrameCallback(it) }
    frameCallback = null
    hidePanel()
    bubbleView?.let { runCatching { windowManager.removeViewImmediate(it) } }
    bubbleView = null; bubbleParams = null
    scope.cancel()
    lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
    store.clear()
    isRunning.value = false
    overlayFps.value = 0
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null
}
