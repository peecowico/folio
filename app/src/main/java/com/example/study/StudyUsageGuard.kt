package com.example.study

import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.telecom.TelecomManager

/**
 * Local-only helpers for strict Study Mode foreground-app guarding,
 * phone call exemption, and optional Do Not Disturb focus shielding.
 */
object StudyUsageGuard {

  fun hasUsageAccess(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      appOps.unsafeCheckOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
      )
    } else {
      @Suppress("DEPRECATION")
      appOps.checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
      )
    }
    return mode == AppOpsManager.MODE_ALLOWED
  }

  fun openUsageAccessSettings(context: Context) {
    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  fun hasDndAccess(context: Context): Boolean {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
    return nm.isNotificationPolicyAccessGranted
  }

  fun openDndSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  fun getLauncherPackages(context: Context): Set<String> {
    val pm = context.packageManager
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val packages = mutableSetOf<String>()

    val allHomes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.queryIntentActivities(
        homeIntent,
        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
      )
    } else {
      @Suppress("DEPRECATION")
      pm.queryIntentActivities(homeIntent, PackageManager.MATCH_ALL)
    }
    allHomes.forEach { info ->
      info.activityInfo?.packageName?.let { packages.add(it) }
    }

    // Also include the currently resolved default home launcher explicitly
    val defaultHome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.resolveActivity(
        homeIntent,
        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
      )
    } else {
      @Suppress("DEPRECATION")
      pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
    }
    defaultHome?.activityInfo?.packageName?.let { packages.add(it) }

    return packages
  }

  fun getAlwaysAllowedPackages(context: Context): Set<String> {
    val allowed = mutableSetOf(
      context.packageName,
      "android",
      "com.android.systemui",
      "com.android.server.telecom",
      "com.android.dialer",
      "com.google.android.dialer",
      "com.samsung.android.dialer",
      "com.android.incallui",
      "com.samsung.android.incallui",
      "com.google.android.incallui",
      "com.android.permissioncontroller",
      "com.google.android.permissioncontroller",
      "com.google.android.packageinstaller",
      "com.android.packageinstaller"
    )
    val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
    telecom?.defaultDialerPackage?.let { allowed.add(it) }

    // Automatically allow all installed home launchers so switching home or between apps never false-pauses
    allowed.addAll(getLauncherPackages(context))
    return allowed
  }

  /**
   * Returns the most recent foreground app package using UsageEvents.
   * Falls back to [lastKnown] if no new transition event occurred in the window.
   */
  fun getForegroundPackage(context: Context, lastKnown: String?): String? {
    if (!hasUsageAccess(context)) return null
    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return lastKnown
    val end = System.currentTimeMillis()
    val start = end - 12_000L
    val events = runCatching { usm.queryEvents(start, end) }.getOrNull() ?: return lastKnown
    val event = UsageEvents.Event()
    var latestPkg: String? = null
    var latestTime = 0L
    val resumedType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      UsageEvents.Event.ACTIVITY_RESUMED
    } else {
      @Suppress("DEPRECATION")
      UsageEvents.Event.MOVE_TO_FOREGROUND
    }
    while (events.hasNextEvent()) {
      events.getNextEvent(event)
      if (event.eventType == resumedType && event.timeStamp >= latestTime) {
        val pkg = event.packageName
        if (!pkg.isNullOrBlank()) {
          latestTime = event.timeStamp
          latestPkg = pkg
        }
      }
    }
    return latestPkg ?: lastKnown
  }

  fun getAppLabel(context: Context, packageName: String): String {
    return runCatching {
      val pm = context.packageManager
      val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
      } else {
        @Suppress("DEPRECATION")
        pm.getApplicationInfo(packageName, 0)
      }
      pm.getApplicationLabel(appInfo).toString().trim().ifEmpty { packageName }
    }.getOrDefault(packageName)
  }
}
