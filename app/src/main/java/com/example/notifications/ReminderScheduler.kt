package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object ReminderScheduler {

  const val CHANNEL_REMINDERS = "folio_bubble_reminders"
  const val CHANNEL_RECAP = "folio_sunday_recap"

  const val ACTION_REMINDER_9PM = "com.example.notifications.REMINDER_9PM"
  const val ACTION_REMINDER_11PM = "com.example.notifications.REMINDER_11PM"
  const val ACTION_SUNDAY_RECAP = "com.example.notifications.SUNDAY_RECAP"
  const val ACTION_PREVIEW_9PM = "com.example.notifications.PREVIEW_9PM"
  const val ACTION_PREVIEW_SUNDAY = "com.example.notifications.PREVIEW_SUNDAY"

  private const val REQ_9PM = 9001
  private const val REQ_11PM = 9002
  private const val REQ_SUNDAY = 9003

  fun triggerPreview9pm(context: Context) {
    ensureChannels(context)
    val intent = Intent(context, ReminderReceiver::class.java).apply {
      action = ACTION_PREVIEW_9PM
    }
    context.sendBroadcast(intent)
  }

  fun triggerPreviewSundayRecap(context: Context) {
    ensureChannels(context)
    val intent = Intent(context, ReminderReceiver::class.java).apply {
      action = ACTION_PREVIEW_SUNDAY
    }
    context.sendBroadcast(intent)
  }

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.createNotificationChannel(
        NotificationChannel(
          CHANNEL_REMINDERS,
          "Bubble reminders",
          NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
          description = "Short 9 p.m. and 11 p.m. nudges when habits for today are still unfilled."
        }
      )
      nm.createNotificationChannel(
        NotificationChannel(
          CHANNEL_RECAP,
          "Sunday weekly recap",
          NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
          description = "Friendly Sunday wrap-up from Folio's bubble mascot."
        }
      )
    }
  }

  fun syncSchedule(context: Context, enabled: Boolean) {
    if (enabled) {
      ensureChannels(context)
      scheduleNextDaily(context, hour = 21, minute = 0, action = ACTION_REMINDER_9PM, requestCode = REQ_9PM)
      scheduleNextDaily(context, hour = 23, minute = 0, action = ACTION_REMINDER_11PM, requestCode = REQ_11PM)
      scheduleNextSunday(context, hour = 19, minute = 0)
    } else {
      cancel(context, ACTION_REMINDER_9PM, REQ_9PM)
      cancel(context, ACTION_REMINDER_11PM, REQ_11PM)
      cancel(context, ACTION_SUNDAY_RECAP, REQ_SUNDAY)
    }
  }

  fun scheduleNextDaily(
    context: Context,
    hour: Int,
    minute: Int,
    action: String,
    requestCode: Int
  ) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val cal = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    val pi = pendingIntentFor(context, action, requestCode)
    setFriendlyAlarm(am, cal.timeInMillis, pi)
  }

  fun scheduleNextSunday(context: Context, hour: Int, minute: Int) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val cal = Calendar.getInstance().apply {
      set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
        add(Calendar.WEEK_OF_YEAR, 1)
      }
    }
    val pi = pendingIntentFor(context, ACTION_SUNDAY_RECAP, REQ_SUNDAY)
    setFriendlyAlarm(am, cal.timeInMillis, pi)
  }

  private fun setFriendlyAlarm(am: AlarmManager, triggerAtMillis: Long, pi: PendingIntent) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    } else {
      am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }
  }

  private fun cancel(context: Context, action: String, requestCode: Int) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pi = pendingIntentFor(context, action, requestCode)
    am.cancel(pi)
  }

  private fun pendingIntentFor(context: Context, action: String, requestCode: Int): PendingIntent {
    val intent = Intent(context, ReminderReceiver::class.java).apply {
      this.action = action
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }
}
