package com.example.study

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity

data class LaunchableAppInfo(
  val packageName: String,
  val label: String
)

fun loadLaunchableApps(context: Context): List<LaunchableAppInfo> {
  val pm = context.packageManager
  val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
  val resolves = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
  } else {
    @Suppress("DEPRECATION")
    pm.queryIntentActivities(intent, 0)
  }
  val myPkg = context.packageName
  return resolves
    .mapNotNull { info ->
      val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
      if (pkg == myPkg) return@mapNotNull null
      val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
      LaunchableAppInfo(packageName = pkg, label = label)
    }
    .distinctBy { it.packageName }
    .sortedBy { it.label.lowercase() }
}

/**
 * Lightweight foreground focus service for Study Mode.
 * Shows a live notification and (when Draw over other apps is granted) a small
 * dismissible floating focus pill reminding the user calls are always allowed.
 * Uses NO usage access and NO GPS/location permissions.
 */
class StudyFocusService : Service() {

  companion object {
    private const val CHANNEL_ID = "folio_study_focus"
    private const val NOTIFICATION_ID = 4102

    const val ACTION_START = "com.example.study.ACTION_START"
    const val ACTION_UPDATE = "com.example.study.ACTION_UPDATE"
    const val ACTION_STOP = "com.example.study.ACTION_STOP"

    const val EXTRA_SECTION_NAME = "section_name"
    const val EXTRA_ELAPSED_TEXT = "elapsed_text"
    const val EXTRA_IS_BREAK = "is_break"

    fun startOrUpdate(
      context: Context,
      sectionName: String,
      elapsedText: String,
      isBreak: Boolean,
      isStart: Boolean
    ) {
      val intent = Intent(context, StudyFocusService::class.java).apply {
        action = if (isStart) ACTION_START else ACTION_UPDATE
        putExtra(EXTRA_SECTION_NAME, sectionName)
        putExtra(EXTRA_ELAPSED_TEXT, elapsedText)
        putExtra(EXTRA_IS_BREAK, isBreak)
      }
      if (isStart) {
        ContextCompat.startForegroundService(context, intent)
      } else {
        runCatching { context.startService(intent) }
      }
    }

    fun stop(context: Context) {
      runCatching { context.stopService(Intent(context, StudyFocusService::class.java)) }
    }
  }

  private var windowManager: WindowManager? = null
  private var overlayView: LinearLayout? = null
  private var overlayTitleView: TextView? = null
  private var overlayTimeView: TextView? = null

  override fun onCreate() {
    super.onCreate()
    ensureChannel()
    windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      removeOverlay()
      stopForeground(STOP_FOREGROUND_REMOVE)
      stopSelf()
      return START_NOT_STICKY
    }

    val sectionName = intent?.getStringExtra(EXTRA_SECTION_NAME) ?: "Study"
    val elapsedText = intent?.getStringExtra(EXTRA_ELAPSED_TEXT) ?: "00:00"
    val isBreak = intent?.getBooleanExtra(EXTRA_IS_BREAK, false) ?: false

    val notification = buildNotification(sectionName, elapsedText, isBreak)
    if (intent?.action == ACTION_START) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        startForeground(
          NOTIFICATION_ID,
          notification,
          android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
      } else {
        startForeground(NOTIFICATION_ID, notification)
      }
    } else {
      val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
      nm.notify(NOTIFICATION_ID, notification)
    }

    updateOverlay(sectionName, elapsedText, isBreak)
    return START_NOT_STICKY
  }

  override fun onDestroy() {
    removeOverlay()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun ensureChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        "Study focus timer",
        NotificationManager.IMPORTANCE_LOW
      ).apply {
        description = "Shows your active study focus timer and break status."
      }
      val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
      nm.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(
    sectionName: String,
    elapsedText: String,
    isBreak: Boolean
  ): Notification {
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pi = PendingIntent.getActivity(
      this,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val title = if (isBreak) "$sectionName • Break" else "$sectionName focus"
    val body = if (isBreak) {
      "Break $elapsedText remaining • Calls always allowed"
    } else {
      "Studying $elapsedText • Calls always allowed"
    }
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
      .setContentTitle(title)
      .setContentText(body)
      .setOngoing(true)
      .setContentIntent(pi)
      .build()
  }

  private fun updateOverlay(sectionName: String, elapsedText: String, isBreak: Boolean) {
    val canDraw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      Settings.canDrawOverlays(this)
    } else {
      true
    }
    if (!canDraw) {
      removeOverlay()
      return
    }
    val wm = windowManager ?: return
    if (overlayView == null) {
      val bg = GradientDrawable().apply {
        setColor(if (isBreak) Color.parseColor("#E6F4E7") else Color.parseColor("#1D1F24"))
        cornerRadius = 999f
        setStroke(2, Color.parseColor("#B8CFB6"))
      }
      val container = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        background = bg
        gravity = Gravity.CENTER_VERTICAL
        setPadding(34, 18, 34, 18)
        setOnClickListener {
          val open = Intent(this@StudyFocusService, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
          }
          startActivity(open)
        }
      }
      val titleView = TextView(this).apply {
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (isBreak) Color.parseColor("#171717") else Color.parseColor("#FAF9F6"))
        setPadding(0, 0, 18, 0)
      }
      val timeView = TextView(this).apply {
        textSize = 12f
        typeface = Typeface.MONOSPACE
        setTextColor(Color.parseColor("#B8CFB6"))
      }
      container.addView(titleView)
      container.addView(timeView)

      val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_PHONE
      }
      val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        type,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
      ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        y = 140
      }
      runCatching {
        wm.addView(container, params)
        overlayView = container
        overlayTitleView = titleView
        overlayTimeView = timeView
      }
    }
    overlayTitleView?.text = if (isBreak) "Break • Calls OK" else "$sectionName • Focus"
    overlayTitleView?.setTextColor(if (isBreak) Color.parseColor("#171717") else Color.parseColor("#FAF9F6"))
    overlayTimeView?.text = elapsedText
    (overlayView?.background as? GradientDrawable)?.setColor(
      if (isBreak) Color.parseColor("#E6F4E7") else Color.parseColor("#1D1F24")
    )
  }

  private fun removeOverlay() {
    val v = overlayView ?: return
    runCatching { windowManager?.removeView(v) }
    overlayView = null
    overlayTitleView = null
    overlayTimeView = null
  }
}
