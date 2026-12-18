package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.AssistantRepository
import com.example.core.AssistantStatus
import com.example.core.AssistantUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Ultra-lightweight native View floating panel displayed ONLY while AFree is in the
 * foreground and SYSTEM_ALERT_WINDOW is granted. Avoids Compose overhead inside WindowManager
 * to minimize RAM and CPU usage on low-end devices.
 */
class FloatingOverlayService : Service() {

  private var windowManager: WindowManager? = null
  private var overlayView: View? = null
  private var layoutParams: WindowManager.LayoutParams? = null
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private lateinit var statusTextView: TextView
  private lateinit var counterTextView: TextView
  private lateinit var startButton: Button
  private lateinit var stopButton: Button
  private lateinit var confirmLikeButton: Button
  private lateinit var scrollNextButton: Button

  override fun onCreate() {
    super.onCreate()
    AssistantRepository.init(this)

    if (!Settings.canDrawOverlays(this)) {
      stopSelf()
      return
    }

    startForegroundCompat()
    createOverlayPanel()
    observeState()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (!Settings.canDrawOverlays(this) || !AssistantRepository.state.value.isAFreeInForeground) {
      stopSelf()
      return START_NOT_STICKY
    }
    return START_NOT_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onDestroy() {
    serviceScope.cancel()
    removeOverlayView()
    super.onDestroy()
  }

  private fun observeState() {
    serviceScope.launch {
      AssistantRepository.state.collectLatest { state ->
        if (!state.isAFreeInForeground || !Settings.canDrawOverlays(this@FloatingOverlayService)) {
          stopSelf()
          return@collectLatest
        }
        renderState(state)
      }
    }
  }

  private fun renderState(state: AssistantUiState) {
    if (overlayView == null) return
    counterTextView.text = getString(R.string.panel_completed_likes_fmt, state.completedLikes)
    statusTextView.text = getString(R.string.panel_status_fmt, state.status.displayLabel)

    val statusColor =
      when (state.status) {
        AssistantStatus.AWAITING_CONFIRMATION -> Color.parseColor("#FFAB40")
        AssistantStatus.SCANNING,
        AssistantStatus.READY -> Color.parseColor("#22C55E")
        AssistantStatus.PAUSED_SECURITY_CHECK,
        AssistantStatus.STOPPED -> Color.parseColor("#EF4444")
        AssistantStatus.ALREADY_LIKED,
        AssistantStatus.WAITING_FOR_AFREE -> Color.parseColor("#A0A3B1")
      }
    statusTextView.setTextColor(statusColor)

    startButton.isEnabled = !state.isMonitoringEnabled
    startButton.alpha = if (state.isMonitoringEnabled) 0.45f else 1.0f

    stopButton.isEnabled = state.isMonitoringEnabled
    stopButton.alpha = if (state.isMonitoringEnabled) 1.0f else 0.55f

    confirmLikeButton.visibility =
      if (state.isMonitoringEnabled && state.hasPendingLikeCandidate) View.VISIBLE else View.GONE
    confirmLikeButton.text =
      state.pendingLikeLabel?.let { "CONFIRM: ${it.uppercase()}" }
        ?: getString(R.string.panel_confirm_like)
  }

  private fun createOverlayPanel() {
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

    val windowType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_PHONE
      }

    val params =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        windowType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = dp(16)
        y = dp(120)
      }
    layoutParams = params

    val container =
      LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background =
          GradientDrawable().apply {
            setColor(Color.parseColor("#EA0B0B0D"))
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), Color.parseColor("#FFFF6D00"))
          }
      }

    val titleBar =
      TextView(this).apply {
        text = getString(R.string.panel_title)
        setTextColor(Color.parseColor("#FFFF6D00"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        setPadding(0, 0, 0, dp(4))
      }

    counterTextView =
      TextView(this).apply {
        text = getString(R.string.panel_completed_likes_fmt, 0)
        setTextColor(Color.parseColor("#FFF5F5F7"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      }

    statusTextView =
      TextView(this).apply {
        text = getString(R.string.panel_status_fmt, AssistantStatus.READY.displayLabel)
        setTextColor(Color.parseColor("#22C55E"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        setPadding(0, dp(2), 0, dp(8))
      }

    val controlsRow =
      LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
      }

    startButton =
      createCompactButton(
        label = getString(R.string.panel_start),
        bgColor = "#FF6D00",
        textColor = "#0B0B0D",
        strokeColor = "#FF9100",
      ).apply {
        setOnClickListener { AssistantRepository.startMonitoring() }
      }

    stopButton =
      createCompactButton(
        label = getString(R.string.panel_stop),
        bgColor = "#241214",
        textColor = "#EF4444",
        strokeColor = "#EF4444",
      ).apply {
        setOnClickListener { AssistantRepository.stopMonitoring() }
      }

    val btnParams =
      LinearLayout.LayoutParams(0, dp(48), 1f).apply {
        marginEnd = dp(6)
      }
    val stopBtnParams = LinearLayout.LayoutParams(0, dp(48), 1f)
    controlsRow.addView(startButton, btnParams)
    controlsRow.addView(stopButton, stopBtnParams)

    confirmLikeButton =
      createCompactButton(
        label = getString(R.string.panel_confirm_like),
        bgColor = "#FFAB40",
        textColor = "#0B0B0D",
        strokeColor = "#FF6D00",
      ).apply {
        visibility = View.GONE
        setOnClickListener { AssistantRepository.confirmPendingLike() }
      }

    scrollNextButton =
      createCompactButton(
        label = getString(R.string.panel_scroll_next),
        bgColor = "#1C1C22",
        textColor = "#F5F5F7",
        strokeColor = "#2B2B35",
      ).apply {
        setOnClickListener { AssistantRepository.requestManualScrollNext() }
      }

    val fullWidthParams =
      LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply {
        topMargin = dp(6)
      }

    container.addView(titleBar)
    container.addView(counterTextView)
    container.addView(statusTextView)
    container.addView(controlsRow)
    container.addView(confirmLikeButton, fullWidthParams)
    container.addView(scrollNextButton, fullWidthParams)

    attachDragHandler(container, params)

    overlayView = container
    windowManager?.addView(container, params)
    renderState(AssistantRepository.state.value)
  }

  private fun createCompactButton(
    label: String,
    bgColor: String,
    textColor: String,
    strokeColor: String,
  ): Button {
    return Button(this).apply {
      text = label
      isAllCaps = true
      setTextColor(Color.parseColor(textColor))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      setPadding(dp(10), dp(4), dp(10), dp(4))
      minHeight = dp(40)
      minimumHeight = dp(40)
      background =
        GradientDrawable().apply {
          setColor(Color.parseColor(bgColor))
          cornerRadius = dp(8).toFloat()
          setStroke(dp(1), Color.parseColor(strokeColor))
        }
    }
  }

  private fun attachDragHandler(view: View, params: WindowManager.LayoutParams) {
    var initialX = 0
    var initialY = 0
    var initialTouchX = 0f
    var initialTouchY = 0f

    view.setOnTouchListener { _, event ->
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          initialX = params.x
          initialY = params.y
          initialTouchX = event.rawX
          initialTouchY = event.rawY
          true
        }
        MotionEvent.ACTION_MOVE -> {
          params.x = initialX + (event.rawX - initialTouchX).toInt()
          params.y = initialY + (event.rawY - initialTouchY).toInt()
          overlayView?.let { activeView ->
            windowManager?.updateViewLayout(activeView, params)
          }
          true
        }
        else -> false
      }
    }
  }

  private fun removeOverlayView() {
    val view = overlayView ?: return
    try {
      windowManager?.removeViewImmediate(view)
    } catch (_: IllegalArgumentException) {
      // View was already detached
    } finally {
      overlayView = null
      windowManager = null
    }
  }

  private fun startForegroundCompat() {
    val channelId = getString(R.string.overlay_notification_channel_id)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java)
      val channel =
        NotificationChannel(
          channelId,
          getString(R.string.overlay_notification_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = getString(R.string.overlay_notification_text)
          setShowBadge(false)
        }
      manager?.createNotificationChannel(channel)
    }

    val openAppIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_IMMUTABLE,
      )

    val notification: Notification =
      NotificationCompat.Builder(this, channelId)
        .setContentTitle(getString(R.string.overlay_notification_title))
        .setContentText(getString(R.string.overlay_notification_text))
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentIntent(openAppIntent)
        .setOngoing(true)
        .setSilent(true)
        .build()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun dp(value: Int): Int {
    return TypedValue.applyDimension(
      TypedValue.COMPLEX_UNIT_DIP,
      value.toFloat(),
      resources.displayMetrics,
    ).toInt()
  }

  companion object {
    private const val NOTIFICATION_ID = 1042

    fun startIfAllowed(context: Context) {
      if (!Settings.canDrawOverlays(context)) return
      if (!AssistantRepository.state.value.isAFreeInForeground) return
      val intent = Intent(context, FloatingOverlayService::class.java)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      context.stopService(Intent(context, FloatingOverlayService::class.java))
    }
  }
}
