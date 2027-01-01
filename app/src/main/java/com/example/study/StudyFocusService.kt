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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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
  val launchers = StudyUsageGuard.getLauncherPackages(context)
  return resolves
    .mapNotNull { info ->
      val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
      if (pkg == myPkg || pkg in launchers) return@mapNotNull null
      val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
      LaunchableAppInfo(packageName = pkg, label = label)
    }
    .distinctBy { it.packageName }
    .sortedBy { it.label.lowercase() }
}

data class StudyRuntimeSnapshot(
  val isActive: Boolean = false,
  val sectionId: Long = -1L,
  val sectionName: String = "Study",
  val startedAtMillis: Long = 0L,
  val elapsedSeconds: Int = 0,
  val breakRemainingSeconds: Int = 0,
  val breaksTaken: Int = 0,
  val isBlockedAppActive: Boolean = false,
  val blockedAppPackage: String? = null,
  val blockedAppLabel: String? = null,
  val blockedPauseCount: Int = 0,
  val dndApplied: Boolean = false,
  val allowedPackages: Set<String> = emptySet(),
  val currentQuoteIndex: Int = 0
) {
  val isOnBreak: Boolean get() = breakRemainingSeconds > 0
  val isCounting: Boolean get() = isActive && !isOnBreak && !isBlockedAppActive
}

object StudySessionController {
  private val _state = MutableStateFlow(StudyRuntimeSnapshot())
  val state: StateFlow<StudyRuntimeSnapshot> = _state.asStateFlow()

  internal var previousDndFilter: Int? = null
  internal var lastForegroundPackage: String? = null

  internal fun begin(sectionId: Long, sectionName: String, allowed: Set<String>) {
    lastForegroundPackage = null
    _state.value = StudyRuntimeSnapshot(
      isActive = true,
      sectionId = sectionId,
      sectionName = sectionName,
      startedAtMillis = System.currentTimeMillis(),
      elapsedSeconds = 0,
      breakRemainingSeconds = 0,
      breaksTaken = 0,
      isBlockedAppActive = false,
      blockedAppPackage = null,
      blockedAppLabel = null,
      blockedPauseCount = 0,
      dndApplied = false,
      allowedPackages = allowed,
      currentQuoteIndex = 0
    )
  }

  internal fun updateAllowed(allowed: Set<String>) {
    _state.update { it.copy(allowedPackages = allowed) }
  }

  internal fun startBreak(minutes: Int) {
    _state.update {
      it.copy(
        breakRemainingSeconds = minutes * 60,
        breaksTaken = it.breaksTaken + 1,
        isBlockedAppActive = false,
        blockedAppPackage = null,
        blockedAppLabel = null
      )
    }
  }

  internal fun resumeFromBreak() {
    _state.update { it.copy(breakRemainingSeconds = 0) }
  }

  internal fun mutate(block: (StudyRuntimeSnapshot) -> StudyRuntimeSnapshot) {
    _state.update(block)
  }

  internal fun reset() {
    lastForegroundPackage = null
    _state.value = StudyRuntimeSnapshot()
  }
}

/**
 * Foreground Study Mode service that drives the live focus timer in the background,
 * monitors foreground apps via UsageStatsManager (when granted) to warn and temporarily
 * pause the timer when a non-allowed app is opened, automatically resumes once exited,
 * allows phone calls and user-picked allowed apps uninterrupted, and optionally shields
 * notifications with priority DND.
 */
class StudyFocusService : Service() {

  companion object {
    private const val CHANNEL_ID = "folio_study_focus"
    private const val ALERT_CHANNEL_ID = "folio_study_guard_alert"
    private const val NOTIFICATION_ID = 4102
    private const val WARNING_NOTIFICATION_ID = 4103

    const val ACTION_START = "com.example.study.ACTION_START"
    const val ACTION_BREAK = "com.example.study.ACTION_BREAK"
    const val ACTION_RESUME = "com.example.study.ACTION_RESUME"
    const val ACTION_UPDATE_ALLOWED = "com.example.study.ACTION_UPDATE_ALLOWED"
    const val ACTION_STOP = "com.example.study.ACTION_STOP"

    const val EXTRA_SECTION_ID = "section_id"
    const val EXTRA_SECTION_NAME = "section_name"
    const val EXTRA_BREAK_MINUTES = "break_minutes"
    const val EXTRA_ALLOWED_PACKAGES = "allowed_packages"

    fun startSession(
      context: Context,
      sectionId: Long,
      sectionName: String,
      allowedPackages: Set<String>
    ) {
      val intent = Intent(context, StudyFocusService::class.java).apply {
        action = ACTION_START
        putExtra(EXTRA_SECTION_ID, sectionId)
        putExtra(EXTRA_SECTION_NAME, sectionName)
        putStringArrayListExtra(EXTRA_ALLOWED_PACKAGES, ArrayList(allowedPackages))
      }
      ContextCompat.startForegroundService(context, intent)
    }

    fun startBreak(context: Context, minutes: Int) {
      val intent = Intent(context, StudyFocusService::class.java).apply {
        action = ACTION_BREAK
        putExtra(EXTRA_BREAK_MINUTES, minutes)
      }
      runCatching { context.startService(intent) }
    }

    fun resumeFromBreak(context: Context) {
      val intent = Intent(context, StudyFocusService::class.java).apply {
        action = ACTION_RESUME
      }
      runCatching { context.startService(intent) }
    }

    fun updateAllowedPackages(context: Context, allowedPackages: Set<String>) {
      StudySessionController.updateAllowed(allowedPackages)
      if (StudySessionController.state.value.isActive) {
        val intent = Intent(context, StudyFocusService::class.java).apply {
          action = ACTION_UPDATE_ALLOWED
          putStringArrayListExtra(EXTRA_ALLOWED_PACKAGES, ArrayList(allowedPackages))
        }
        runCatching { context.startService(intent) }
      }
    }

    fun stop(context: Context) {
      restoreDndIfNeeded(context)
      StudySessionController.reset()
      runCatching { context.stopService(Intent(context, StudyFocusService::class.java)) }
    }

    private fun restoreDndIfNeeded(context: Context) {
      val prev = StudySessionController.previousDndFilter ?: return
      StudySessionController.previousDndFilter = null
      if (StudyUsageGuard.hasDndAccess(context)) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        runCatching { nm?.setInterruptionFilter(prev) }
      }
    }
  }

  private val handler = Handler(Looper.getMainLooper())
  private var tickerRunning = false
  private var alwaysAllowedPackages: Set<String> = emptySet()

  private var windowManager: WindowManager? = null
  private var overlayView: LinearLayout? = null
  private var overlayTitleView: TextView? = null
  private var overlaySubtitleView: TextView? = null
  private var overlayTimeView: TextView? = null
  private var lastOverlayWarningState: Boolean? = null

  private val tickRunnable = object : Runnable {
    override fun run() {
      if (!StudySessionController.state.value.isActive) {
        stopSelf()
        return
      }
      stepTimer()
      handler.postDelayed(this, 1000L)
    }
  }

  override fun onCreate() {
    super.onCreate()
    ensureChannels()
    windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
    alwaysAllowedPackages = StudyUsageGuard.getAlwaysAllowedPackages(this)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        cleanupAndStop()
        return START_NOT_STICKY
      }

      ACTION_START -> {
        val sectionId = intent.getLongExtra(EXTRA_SECTION_ID, -1L)
        val sectionName = intent.getStringExtra(EXTRA_SECTION_NAME) ?: "Study"
        val allowed = intent.getStringArrayListExtra(EXTRA_ALLOWED_PACKAGES)?.toSet() ?: emptySet()
        alwaysAllowedPackages = StudyUsageGuard.getAlwaysAllowedPackages(this)
        StudySessionController.begin(sectionId, sectionName, allowed)
        applyDndPriorityMode()

        val notif = buildNotification(StudySessionController.state.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          startForeground(
            NOTIFICATION_ID,
            notif,
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
          )
        } else {
          startForeground(NOTIFICATION_ID, notif)
        }
        startTicker()
        updateOverlay(StudySessionController.state.value)
      }

      ACTION_BREAK -> {
        val mins = intent.getIntExtra(EXTRA_BREAK_MINUTES, 10)
        StudySessionController.startBreak(mins)
        dismissWarningNotification()
        refreshUi()
      }

      ACTION_RESUME -> {
        StudySessionController.resumeFromBreak()
        refreshUi()
      }

      ACTION_UPDATE_ALLOWED -> {
        val allowed = intent.getStringArrayListExtra(EXTRA_ALLOWED_PACKAGES)?.toSet() ?: emptySet()
        StudySessionController.updateAllowed(allowed)
      }
    }
    return START_NOT_STICKY
  }

  override fun onDestroy() {
    stopTicker()
    removeOverlay()
    dismissWarningNotification()
    restoreDndIfNeeded(this)
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun startTicker() {
    if (tickerRunning) return
    tickerRunning = true
    handler.postDelayed(tickRunnable, 1000L)
  }

  private fun stopTicker() {
    tickerRunning = false
    handler.removeCallbacks(tickRunnable)
  }

  private fun stepTimer() {
    val current = StudySessionController.state.value
    if (!current.isActive) return

    if (current.isOnBreak) {
      val nextBreak = (current.breakRemainingSeconds - 1).coerceAtLeast(0)
      StudySessionController.mutate {
        it.copy(
          breakRemainingSeconds = nextBreak,
          isBlockedAppActive = false,
          blockedAppPackage = null,
          blockedAppLabel = null
        )
      }
      refreshUi()
      return
    }

    var nextBlocked = false
    var nextPkg: String? = null
    var nextLabel: String? = null

    if (StudyUsageGuard.hasUsageAccess(this)) {
      val fg = StudyUsageGuard.getForegroundPackage(this, StudySessionController.lastForegroundPackage)
      if (fg != null) {
        StudySessionController.lastForegroundPackage = fg
        var isAllowed = fg in alwaysAllowedPackages || fg in current.allowedPackages
        if (!isAllowed) {
          // Re-check installed launchers dynamically in case the user switched or installed a new launcher
          alwaysAllowedPackages = StudyUsageGuard.getAlwaysAllowedPackages(this)
          isAllowed = fg in alwaysAllowedPackages
        }
        if (!isAllowed) {
          nextBlocked = true
          nextPkg = fg
          nextLabel = if (fg == current.blockedAppPackage && current.blockedAppLabel != null) {
            current.blockedAppLabel
          } else {
            StudyUsageGuard.getAppLabel(this, fg)
          }
        }
      }
    }

    val enteredNewBlockedApp = nextBlocked &&
      (!current.isBlockedAppActive || current.blockedAppPackage != nextPkg)
    val exitedBlockedApp = !nextBlocked && current.isBlockedAppActive

    val nextElapsed = if (nextBlocked) current.elapsedSeconds else current.elapsedSeconds + 1
    val nextQuoteIndex = if (!nextBlocked && nextElapsed > 0 && nextElapsed % 20 == 0) {
      current.currentQuoteIndex + 1
    } else {
      current.currentQuoteIndex
    }

    StudySessionController.mutate {
      it.copy(
        elapsedSeconds = nextElapsed,
        isBlockedAppActive = nextBlocked,
        blockedAppPackage = nextPkg,
        blockedAppLabel = nextLabel,
        blockedPauseCount = if (enteredNewBlockedApp) it.blockedPauseCount + 1 else it.blockedPauseCount,
        currentQuoteIndex = nextQuoteIndex
      )
    }

    val updated = StudySessionController.state.value
    if (enteredNewBlockedApp && nextLabel != null) {
      postBlockedWarningNotification(nextLabel)
    } else if (exitedBlockedApp) {
      dismissWarningNotification()
    }

    updateOverlay(updated)
    if (enteredNewBlockedApp || exitedBlockedApp || nextElapsed % 5 == 0) {
      val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
      nm.notify(NOTIFICATION_ID, buildNotification(updated))
    }
  }

  private fun refreshUi() {
    val updated = StudySessionController.state.value
    updateOverlay(updated)
    val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(NOTIFICATION_ID, buildNotification(updated))
  }

  private fun cleanupAndStop() {
    stopTicker()
    removeOverlay()
    dismissWarningNotification()
    restoreDndIfNeeded(this)
    StudySessionController.reset()
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun applyDndPriorityMode() {
    if (!StudyUsageGuard.hasDndAccess(this)) return
    val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
    if (StudySessionController.previousDndFilter == null) {
      StudySessionController.previousDndFilter = nm.currentInterruptionFilter
    }
    runCatching {
      nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
      StudySessionController.mutate { it.copy(dndApplied = true) }
    }
  }

  private fun ensureChannels() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
      nm.createNotificationChannel(
        NotificationChannel(
          CHANNEL_ID,
          "Study focus timer",
          NotificationManager.IMPORTANCE_LOW
        ).apply {
          description = "Shows your active study focus timer and break status."
        }
      )
      nm.createNotificationChannel(
        NotificationChannel(
          ALERT_CHANNEL_ID,
          "Study strict app warning",
          NotificationManager.IMPORTANCE_HIGH
        ).apply {
          description = "Warns when an app that isn't allowed is opened during Study Mode."
        }
      )
    }
  }

  private fun buildNotification(snap: StudyRuntimeSnapshot): Notification {
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pi = PendingIntent.getActivity(
      this,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val timeText = formatTimerMmSs(if (snap.isOnBreak) snap.breakRemainingSeconds else snap.elapsedSeconds)
    val title = when {
      snap.isBlockedAppActive -> "Paused • ${snap.blockedAppLabel ?: "Not allowed"}"
      snap.isOnBreak -> "${snap.sectionName} • Break"
      else -> "${snap.sectionName} • Low-power focus"
    }
    val body = when {
      snap.isBlockedAppActive -> "Timer stopped at $timeText until you exit ${snap.blockedAppLabel ?: "that app"}."
      snap.isOnBreak -> "Break $timeText remaining • Calls always allowed"
      else -> "Studying $timeText • Calls & allowed apps OK"
    }
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
      .setContentTitle(title)
      .setContentText(body)
      .setOngoing(true)
      .setContentIntent(pi)
      .build()
  }

  private fun postBlockedWarningNotification(appLabel: String) {
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pi = PendingIntent.getActivity(
      this,
      1,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notif = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_dialog_alert)
      .setContentTitle("Back to studying!")
      .setContentText("$appLabel isn't allowed — timer paused until you leave it.")
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pi)
      .build()
    val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(WARNING_NOTIFICATION_ID, notif)
  }

  private fun dismissWarningNotification() {
    val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
    nm.cancel(WARNING_NOTIFICATION_ID)
  }

  private fun updateOverlay(snap: StudyRuntimeSnapshot) {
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
    val isWarning = snap.isBlockedAppActive
    val timeText = formatTimerMmSs(if (snap.isOnBreak) snap.breakRemainingSeconds else snap.elapsedSeconds)

    if (overlayView == null || lastOverlayWarningState != isWarning) {
      removeOverlay()
      val bg = GradientDrawable().apply {
        if (isWarning) {
          setColor(Color.parseColor("#2A251D"))
          cornerRadius = 40f
          setStroke(2, Color.parseColor("#CFA66B"))
        } else {
          setColor(if (snap.isOnBreak) Color.parseColor("#202527") else Color.parseColor("#181C1E"))
          cornerRadius = 999f
          setStroke(2, Color.parseColor("#355444"))
        }
      }
      val container = LinearLayout(this).apply {
        orientation = if (isWarning) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        background = bg
        gravity = Gravity.CENTER
        setPadding(
          if (isWarning) 44 else 30,
          if (isWarning) 26 else 14,
          if (isWarning) 44 else 30,
          if (isWarning) 26 else 14
        )
        setOnClickListener {
          val open = Intent(this@StudyFocusService, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
          }
          startActivity(open)
        }
      }
      val titleView = TextView(this).apply {
        textSize = if (isWarning) 13.5f else 11.5f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(if (isWarning) Color.parseColor("#E6CFA8") else Color.parseColor("#CBD3CE"))
        if (!isWarning) setPadding(0, 0, 14, 0)
      }
      val subtitleView = TextView(this).apply {
        textSize = 11.5f
        gravity = Gravity.CENTER
        setTextColor(Color.parseColor("#B8AA93"))
        setPadding(0, 6, 0, 10)
        visibility = if (isWarning) android.view.View.VISIBLE else android.view.View.GONE
      }
      val timeView = TextView(this).apply {
        textSize = if (isWarning) 12f else 11.5f
        typeface = Typeface.MONOSPACE
        gravity = Gravity.CENTER
        setTextColor(if (isWarning) Color.parseColor("#CFA66B") else Color.parseColor("#82B398"))
      }
      container.addView(titleView)
      container.addView(subtitleView)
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
        y = if (isWarning) 190 else 110
      }
      runCatching {
        wm.addView(container, params)
        overlayView = container
        overlayTitleView = titleView
        overlaySubtitleView = subtitleView
        overlayTimeView = timeView
        lastOverlayWarningState = isWarning
      }
    }

    if (isWarning) {
      val appName = snap.blockedAppLabel ?: "This app"
      overlayTitleView?.text = "Not allowed in Study Mode: $appName"
      overlaySubtitleView?.text = "Timer paused until you exit $appName • Tap to return"
      overlayTimeView?.text = "PAUSED at $timeText"
    } else {
      overlayTitleView?.text = if (snap.isOnBreak) "Break • Calls OK" else "${snap.sectionName} • Focus"
      overlayTimeView?.text = timeText
    }
  }

  private fun removeOverlay() {
    val v = overlayView ?: return
    runCatching { windowManager?.removeView(v) }
    overlayView = null
    overlayTitleView = null
    overlaySubtitleView = null
    overlayTimeView = null
    lastOverlayWarningState = null
  }
}

internal fun formatTimerMmSs(totalSeconds: Int): String {
  val h = totalSeconds / 3600
  val m = (totalSeconds % 3600) / 60
  val s = totalSeconds % 60
  return if (h > 0) {
    "%d:%02d:%02d".format(h, m, s)
  } else {
    "%02d:%02d".format(m, s)
  }
}
