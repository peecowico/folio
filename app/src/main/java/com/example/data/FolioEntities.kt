package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "habit_sections")
data class HabitSectionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val iconKey: String = "menu_book",
  val category: String = "Life",
  val sortOrder: Int = 0,
  val habitType: String = HabitType.YES_NO.name,
  val unitLabel: String = "",
  val dailyTarget: Double = 1.0,
  val aboveGoalTarget: Double? = null,
  val littleThreshold: Double = 0.5,
  val scheduleType: String = ScheduleType.EVERY_DAY.name,
  /** Bitmask where bit 0 = Monday ... bit 6 = Sunday. Default 127 = every day. */
  val weekdaysMask: Int = 0b1111111,
  val timesPerWeekTarget: Int = 5,
  val countdownDateEpochDay: Long? = null,
  val countdownLabel: String? = null,
  val createdDateEpochDay: Long = FolioDate.today(),
  val weeklyGoalType: String = WeeklyGoalType.DAYS.name,
  val weeklyGoalTarget: Double = 5.0,
  val aboveGoalExtraHours: Double = 1.0,
  /** -1L means automatic pastel palette color based on position. */
  val folderColorArgb: Long = -1L
) {
  val habitTypeEnum: HabitType
    get() = runCatching { HabitType.valueOf(habitType) }.getOrDefault(HabitType.YES_NO)

  val scheduleTypeEnum: ScheduleType
    get() = runCatching { ScheduleType.valueOf(scheduleType) }.getOrDefault(ScheduleType.EVERY_DAY)

  val weeklyGoalTypeEnum: WeeklyGoalType
    get() = runCatching { WeeklyGoalType.valueOf(weeklyGoalType) }.getOrDefault(WeeklyGoalType.DAYS)

  val isStudySection: Boolean
    get() = category.equals("Study", ignoreCase = true) ||
      name.equals("Study", ignoreCase = true) ||
      name.equals("Studies", ignoreCase = true)
}

@Entity(
  tableName = "habit_markers",
  foreignKeys = [
    ForeignKey(
      entity = HabitSectionEntity::class,
      parentColumns = ["id"],
      childColumns = ["sectionId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("sectionId")]
)
data class HabitMarkerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val sectionId: Long,
  val label: String,
  val colorArgb: Long,
  val faceStyle: String = MarkerFaceStyle.SUBTLE_SMILE.name,
  val streakEffect: String = StreakEffect.COUNT_DONE.name,
  val builtInRole: String = BuiltInRole.CUSTOM.name,
  val sortOrder: Int = 0,
  val minNumericValue: Double? = null
) {
  val faceStyleEnum: MarkerFaceStyle
    get() = runCatching { MarkerFaceStyle.valueOf(faceStyle) }.getOrDefault(MarkerFaceStyle.SUBTLE_SMILE)

  val streakEffectEnum: StreakEffect
    get() = runCatching { StreakEffect.valueOf(streakEffect) }.getOrDefault(StreakEffect.COUNT_DONE)

  val roleEnum: BuiltInRole
    get() = runCatching { BuiltInRole.valueOf(builtInRole) }.getOrDefault(BuiltInRole.CUSTOM)
}

@Entity(
  tableName = "habit_logs",
  primaryKeys = ["sectionId", "epochDay"],
  foreignKeys = [
    ForeignKey(
      entity = HabitSectionEntity::class,
      parentColumns = ["id"],
      childColumns = ["sectionId"],
      onDelete = ForeignKey.CASCADE
    ),
    ForeignKey(
      entity = HabitMarkerEntity::class,
      parentColumns = ["id"],
      childColumns = ["markerId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("sectionId"), Index("markerId"), Index("epochDay")]
)
data class HabitLogEntity(
  val sectionId: Long,
  val epochDay: Long,
  val markerId: Long,
  val numericValue: Double? = null,
  val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "break_periods")
data class BreakPeriodEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val startEpochDay: Long,
  val endEpochDay: Long,
  val appliesToAll: Boolean = true
)

@Entity(
  tableName = "break_section_cross_ref",
  primaryKeys = ["breakId", "sectionId"],
  foreignKeys = [
    ForeignKey(
      entity = BreakPeriodEntity::class,
      parentColumns = ["id"],
      childColumns = ["breakId"],
      onDelete = ForeignKey.CASCADE
    ),
    ForeignKey(
      entity = HabitSectionEntity::class,
      parentColumns = ["id"],
      childColumns = ["sectionId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("breakId"), Index("sectionId")]
)
data class BreakSectionCrossRef(
  val breakId: Long,
  val sectionId: Long
)

@Entity(
  tableName = "milestone_badges",
  primaryKeys = ["sectionId", "milestoneDays"],
  foreignKeys = [
    ForeignKey(
      entity = HabitSectionEntity::class,
      parentColumns = ["id"],
      childColumns = ["sectionId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("sectionId")]
)
data class MilestoneBadgeEntity(
  val sectionId: Long,
  val milestoneDays: Int,
  val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "study_sessions",
  foreignKeys = [
    ForeignKey(
      entity = HabitSectionEntity::class,
      parentColumns = ["id"],
      childColumns = ["sectionId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("sectionId"), Index("epochDay")]
)
data class StudySessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val sectionId: Long,
  val epochDay: Long,
  val durationMinutes: Int,
  val startedAtMillis: Long,
  val endedAtMillis: Long,
  val breaksTaken: Int = 0
)

@Entity(tableName = "period_logs")
data class PeriodLogEntity(
  @PrimaryKey val epochDay: Long,
  val flow: String = PeriodFlow.NONE.name,
  val cramps: String = PeriodCramps.NONE.name,
  val mood: String = PeriodMood.CALM.name,
  val note: String = "",
  val updatedAt: Long = System.currentTimeMillis()
) {
  val flowEnum: PeriodFlow
    get() = runCatching { PeriodFlow.valueOf(flow) }.getOrDefault(PeriodFlow.NONE)

  val crampsEnum: PeriodCramps
    get() = runCatching { PeriodCramps.valueOf(cramps) }.getOrDefault(PeriodCramps.NONE)

  val moodEnum: PeriodMood
    get() = runCatching { PeriodMood.valueOf(mood) }.getOrDefault(PeriodMood.CALM)
}

@Entity(tableName = "daily_reflections")
data class DailyReflectionEntity(
  @PrimaryKey val epochDay: Long,
  val text: String = "",
  val updatedAt: Long = System.currentTimeMillis()
)

