package com.example.health

import android.content.Context
import android.os.Build
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

data class HealthSnapshot(
  val steps: Long?,
  val sleepHours: Double?,
  val errorMessage: String? = null
)

enum class HealthAvailability {
  AVAILABLE,
  NOT_INSTALLED,
  NOT_SUPPORTED
}

object HealthConnectManager {

  val permissions: Set<String> = setOf(
    HealthPermission.getReadPermission(StepsRecord::class),
    HealthPermission.getReadPermission(SleepSessionRecord::class)
  )

  fun availability(context: Context): HealthAvailability {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      return HealthAvailability.NOT_SUPPORTED
    }
    return when (HealthConnectClient.getSdkStatus(context)) {
      HealthConnectClient.SDK_AVAILABLE -> HealthAvailability.AVAILABLE
      HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthAvailability.NOT_INSTALLED
      else -> HealthAvailability.NOT_SUPPORTED
    }
  }

  fun permissionContract(): ActivityResultContract<Set<String>, Set<String>> =
    PermissionController.createRequestPermissionResultContract()

  suspend fun hasPermissions(context: Context): Boolean {
    if (availability(context) != HealthAvailability.AVAILABLE) return false
    return runCatching {
      val client = HealthConnectClient.getOrCreate(context)
      val granted = client.permissionController.getGrantedPermissions()
      granted.containsAll(permissions)
    }.getOrDefault(false)
  }

  suspend fun readTodayStepsAndSleep(context: Context): HealthSnapshot {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      return HealthSnapshot(null, null, "Health Connect needs Android 8.0 or newer.")
    }
    if (availability(context) != HealthAvailability.AVAILABLE) {
      return HealthSnapshot(null, null, "Health Connect isn't available on this phone.")
    }
    return try {
      val client = HealthConnectClient.getOrCreate(context)
      val granted = client.permissionController.getGrantedPermissions()
      val zone = ZoneId.systemDefault()
      val today = LocalDate.now(zone)
      val startOfToday = today.atStartOfDay(zone).toInstant()
      val now = java.time.Instant.now()

      var stepsTotal: Long? = null
      if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
        val stepsResponse = client.readRecords(
          ReadRecordsRequest(
            recordType = StepsRecord::class,
            timeRangeFilter = TimeRangeFilter.between(startOfToday, now)
          )
        )
        if (stepsResponse.records.isNotEmpty()) {
          stepsTotal = stepsResponse.records.sumOf { it.count }
        }
      }

      var sleepHrs: Double? = null
      if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
        // Look back 24h ending now so overnight sleep sessions ending today are captured
        val sleepStart = today.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
        val sleepResponse = client.readRecords(
          ReadRecordsRequest(
            recordType = SleepSessionRecord::class,
            timeRangeFilter = TimeRangeFilter.between(sleepStart, now)
          )
        )
        if (sleepResponse.records.isNotEmpty()) {
          val totalMinutes = sleepResponse.records.sumOf { rec ->
            Duration.between(rec.startTime, rec.endTime).toMinutes().coerceAtLeast(0L)
          }
          if (totalMinutes > 0L) {
            sleepHrs = (totalMinutes / 60.0)
          }
        }
      }

      HealthSnapshot(steps = stepsTotal, sleepHours = sleepHrs)
    } catch (e: Exception) {
      HealthSnapshot(null, null, e.message ?: "Could not read Health Connect data.")
    }
  }
}
