package com.example.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class FolioBackupPayload(
  val schemaVersion: Int = 2,
  val exportedAtMillis: Long,
  val username: String = "",
  val themeMode: String = ThemeMode.LIGHT.name,
  val darkSurfaceTone: String = DarkSurfaceTone.SOFT_NAVY.name,
  val breakColorArgb: Long = FolioColorDefaults.DEFAULT_BREAK_LAVENDER,
  val periodTrackerEnabled: Boolean = false,
  val sections: List<BackupSection> = emptyList(),
  val markers: List<BackupMarker> = emptyList(),
  val logs: List<BackupLog> = emptyList(),
  val breaks: List<BackupBreak> = emptyList(),
  val breakRefs: List<BackupBreakRef> = emptyList(),
  val badges: List<BackupBadge> = emptyList(),
  val studySessions: List<BackupStudySession> = emptyList(),
  val periodLogs: List<BackupPeriodLog> = emptyList(),
  val dailyReflections: List<BackupDailyReflection> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupSection(
  val id: Long,
  val name: String,
  val iconKey: String,
  val category: String,
  val sortOrder: Int,
  val habitType: String,
  val unitLabel: String,
  val dailyTarget: Double,
  val aboveGoalTarget: Double?,
  val littleThreshold: Double,
  val scheduleType: String,
  val weekdaysMask: Int,
  val timesPerWeekTarget: Int,
  val countdownDateEpochDay: Long?,
  val countdownLabel: String?,
  val createdDateEpochDay: Long,
  val weeklyGoalType: String = WeeklyGoalType.DAYS.name,
  val weeklyGoalTarget: Double = 5.0,
  val aboveGoalExtraHours: Double = 1.0,
  val folderColorArgb: Long = -1L
)

@JsonClass(generateAdapter = true)
data class BackupMarker(
  val id: Long,
  val sectionId: Long,
  val label: String,
  val colorArgb: Long,
  val faceStyle: String,
  val streakEffect: String,
  val builtInRole: String,
  val sortOrder: Int,
  val minNumericValue: Double?
)

@JsonClass(generateAdapter = true)
data class BackupLog(
  val sectionId: Long,
  val epochDay: Long,
  val markerId: Long,
  val numericValue: Double?,
  val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupBreak(
  val id: Long,
  val name: String,
  val startEpochDay: Long,
  val endEpochDay: Long,
  val appliesToAll: Boolean
)

@JsonClass(generateAdapter = true)
data class BackupBreakRef(
  val breakId: Long,
  val sectionId: Long
)

@JsonClass(generateAdapter = true)
data class BackupBadge(
  val sectionId: Long,
  val milestoneDays: Int,
  val unlockedAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupStudySession(
  val id: Long = 0L,
  val sectionId: Long,
  val epochDay: Long,
  val durationMinutes: Int,
  val startedAtMillis: Long,
  val endedAtMillis: Long,
  val breaksTaken: Int = 0
)

@JsonClass(generateAdapter = true)
data class BackupPeriodLog(
  val epochDay: Long,
  val flow: String = PeriodFlow.NONE.name,
  val cramps: String = PeriodCramps.NONE.name,
  val mood: String = PeriodMood.CALM.name,
  val note: String = "",
  val updatedAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class BackupDailyReflection(
  val epochDay: Long,
  val text: String = "",
  val updatedAt: Long = 0L
)

object BackupManager {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(FolioBackupPayload::class.java).indent("  ")

  fun encode(payload: FolioBackupPayload): String = adapter.toJson(payload)

  fun decode(json: String): Result<FolioBackupPayload> = runCatching {
    val parsed = adapter.fromJson(json)
      ?: throw IllegalArgumentException("This backup file appears to be empty or unreadable.")
    if (parsed.schemaVersion < 1) {
      throw IllegalArgumentException("Unsupported backup format version.")
    }
    parsed
  }
}
