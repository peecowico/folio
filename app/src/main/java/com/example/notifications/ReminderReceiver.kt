package com.example.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.FolioDatabase
import com.example.data.FolioDate
import com.example.data.FolioPreferences
import com.example.domain.BreakWithTargets
import com.example.domain.SectionAggregate
import com.example.domain.StreakCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val isPreview = action == ReminderScheduler.ACTION_PREVIEW_9PM ||
          action == ReminderScheduler.ACTION_PREVIEW_SUNDAY
        val prefs = FolioPreferences(context).getSnapshot()
        if (!isPreview && !prefs.remindersEnabled) {
          return@launch
        }

        when (action) {
          Intent.ACTION_BOOT_COMPLETED -> {
            ReminderScheduler.syncSchedule(context, enabled = true)
          }

          ReminderScheduler.ACTION_REMINDER_9PM -> {
            ReminderScheduler.scheduleNextDaily(context, 21, 0, ReminderScheduler.ACTION_REMINDER_9PM, 9001)
            maybePostDailyReminder(context, isLateNight = false, forcePreview = false)
          }

          ReminderScheduler.ACTION_REMINDER_11PM -> {
            ReminderScheduler.scheduleNextDaily(context, 23, 0, ReminderScheduler.ACTION_REMINDER_11PM, 9002)
            maybePostDailyReminder(context, isLateNight = true, forcePreview = false)
          }

          ReminderScheduler.ACTION_SUNDAY_RECAP -> {
            ReminderScheduler.scheduleNextSunday(context, 19, 0)
            maybePostSundayRecap(context, forcePreview = false)
          }

          ReminderScheduler.ACTION_PREVIEW_9PM -> {
            maybePostDailyReminder(context, isLateNight = false, forcePreview = true)
          }

          ReminderScheduler.ACTION_PREVIEW_SUNDAY -> {
            maybePostSundayRecap(context, forcePreview = true)
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  private suspend fun loadAggregates(context: Context): List<SectionAggregate> {
    val dao = FolioDatabase.getInstance(context).folioDao()
    val sections = dao.getSectionsSnapshot()
    val markers = dao.getMarkersSnapshot().groupBy { it.sectionId }
    val logs = dao.getLogsSnapshot().groupBy { it.sectionId }
    val breaks = dao.getBreaksSnapshot()
    val refs = dao.getBreakCrossRefsSnapshot().groupBy({ it.breakId }, { it.sectionId }).mapValues { it.value.toSet() }
    val breaksWithTargets = breaks.map { BreakWithTargets(it, refs[it.id] ?: emptySet()) }
    return sections.map { sec ->
      SectionAggregate(
        section = sec,
        markers = (markers[sec.id] ?: emptyList()).sortedBy { it.sortOrder },
        logsByDay = (logs[sec.id] ?: emptyList()).associateBy { it.epochDay },
        breaks = breaksWithTargets.filter { it.appliesTo(sec.id) },
        unlockedMilestones = emptySet()
      )
    }
  }

  private suspend fun maybePostDailyReminder(
    context: Context,
    isLateNight: Boolean,
    forcePreview: Boolean
  ) {
    if (!canPostNotifications(context)) return
    val aggregates = loadAggregates(context)
    if (aggregates.isEmpty() && !forcePreview) return

    val today = FolioDate.today()
    val unmarked = aggregates.filter { agg ->
      !agg.logsByDay.containsKey(today) &&
        !agg.isBreakDay(today) &&
        StreakCalculator.isScheduledOnDay(agg.section, today)
    }
    // Only notify if something for today is still unfilled (unless user tapped Preview)!
    if (unmarked.isEmpty() && !forcePreview) return

    val count = unmarked.size
    val names = if (unmarked.isNotEmpty()) {
      unmarked.take(2).joinToString(" & ") { it.section.name }
    } else {
      "everything's logged (preview!)"
    }
    val (title, body) = if (forcePreview && unmarked.isEmpty()) {
      "psst, it's bubble (preview)" to "everything is filled today — normally I stay quiet at 9 p.m.!"
    } else if (isLateNight) {
      val lines = listOf(
        "sleepy bubble check-in" to if (count == 1) "last tiny poke before bed: $names is still open" else "just $count left ($names) before lights out",
        "night owl reminder" to if (count == 1) "one quick tap for $names, then sweet dreams" else "a 5-second check-in for $count habits before sleep"
      )
      lines[(today % lines.size).toInt().coerceAtLeast(0)]
    } else {
      val lines = listOf(
        "psst, it's bubble" to if (count == 1) "$names is waiting whenever you're ready" else "$count habits left today — quick-flow takes 5 seconds",
        "hey! tiny 9 p.m. poke" to if (count == 1) "don't forget $names today" else "still got $names to check off today"
      )
      lines[(today % lines.size).toInt().coerceAtLeast(0)]
    }

    postNotification(
      context = context,
      channelId = ReminderScheduler.CHANNEL_REMINDERS,
      notificationId = if (isLateNight) 9111 else 9090,
      title = title,
      body = body
    )
  }

  private suspend fun maybePostSundayRecap(context: Context, forcePreview: Boolean) {
    if (!canPostNotifications(context)) return
    val aggregates = loadAggregates(context)
    if (aggregates.isEmpty() && !forcePreview) return

    val today = FolioDate.today()
    val recap = StreakCalculator.computeSundayRecap(aggregates, today)
    if (recap.totalLogged == 0 && !forcePreview) return

    val bestPart = recap.bestSectionName?.let { " • star: $it" } ?: ""
    val title = if (forcePreview && recap.totalLogged == 0) "your week in bubbles (preview)" else "your week in bubbles"
    val body = if (recap.totalLogged == 0) {
      "log a few days to see your green, yellow & red counts here every Sunday!"
    } else {
      "${recap.greenDays} green, ${recap.yellowDays} yellow, ${recap.redDays} red$bestPart"
    }

    postNotification(
      context = context,
      channelId = ReminderScheduler.CHANNEL_RECAP,
      notificationId = 9700,
      title = title,
      body = body
    )
  }

  private fun canPostNotifications(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
  }

  private fun postNotification(
    context: Context,
    channelId: String,
    notificationId: Int,
    title: String,
    body: String
  ) {
    ReminderScheduler.ensureChannels(context)
    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pi = PendingIntent.getActivity(
      context,
      notificationId,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val largeIcon = runCatching {
      BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_fg_bubble)
    }.getOrNull()

    val notif = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(android.R.drawable.ic_popup_reminder)
      .setLargeIcon(largeIcon)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setAutoCancel(true)
      .setContentIntent(pi)
      .build()

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(notificationId, notif)
  }
}
