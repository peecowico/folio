package com.example.data

data class MarkerDraft(
  val id: Long = 0L,
  val label: String,
  val colorArgb: Long,
  val faceStyle: MarkerFaceStyle,
  val streakEffect: StreakEffect,
  val builtInRole: BuiltInRole = BuiltInRole.CUSTOM,
  val minNumericValue: Double? = null
)

data class SectionTemplate(
  val key: String,
  val name: String,
  val iconKey: String,
  val category: String,
  val habitType: HabitType,
  val unitLabel: String,
  val dailyTarget: Double,
  val aboveGoalTarget: Double?,
  val littleThreshold: Double,
  val scheduleType: ScheduleType,
  val weekdaysMask: Int,
  val timesPerWeekTarget: Int,
  val subtitle: String,
  val weeklyGoalType: WeeklyGoalType = WeeklyGoalType.DAYS,
  val weeklyGoalTarget: Double = 5.0,
  val aboveGoalExtraHours: Double = 1.0
)

object FolioTemplates {

  fun defaultMarkers(
    sectionId: Long = 0L,
    habitType: HabitType = HabitType.YES_NO,
    dailyTarget: Double = 1.0,
    aboveGoalTarget: Double? = 2.0,
    littleThreshold: Double = 0.5
  ): List<HabitMarkerEntity> {
    val isCount = habitType == HabitType.COUNT_DURATION
    return listOf(
      HabitMarkerEntity(
        sectionId = sectionId,
        label = "Above Goal",
        colorArgb = FolioColorDefaults.ABOVE_GOAL_GREEN,
        faceStyle = MarkerFaceStyle.BIG_SMILE.name,
        streakEffect = StreakEffect.COUNT_DONE.name,
        builtInRole = BuiltInRole.ABOVE_GOAL.name,
        sortOrder = 0,
        minNumericValue = if (isCount) aboveGoalTarget else null
      ),
      HabitMarkerEntity(
        sectionId = sectionId,
        label = "Done",
        colorArgb = FolioColorDefaults.DONE_GREEN,
        faceStyle = MarkerFaceStyle.SUBTLE_SMILE.name,
        streakEffect = StreakEffect.COUNT_DONE.name,
        builtInRole = BuiltInRole.DONE.name,
        sortOrder = 1,
        minNumericValue = if (isCount) dailyTarget else null
      ),
      HabitMarkerEntity(
        sectionId = sectionId,
        label = "A little",
        colorArgb = FolioColorDefaults.LITTLE_AMBER,
        faceStyle = MarkerFaceStyle.NEUTRAL.name,
        streakEffect = StreakEffect.BREAK_STREAK.name,
        builtInRole = BuiltInRole.LITTLE.name,
        sortOrder = 2,
        minNumericValue = if (isCount) littleThreshold else null
      ),
      HabitMarkerEntity(
        sectionId = sectionId,
        label = "Missed",
        colorArgb = FolioColorDefaults.MISSED_CORAL,
        faceStyle = MarkerFaceStyle.SMALL_FROWN.name,
        streakEffect = StreakEffect.BREAK_STREAK.name,
        builtInRole = BuiltInRole.MISSED.name,
        sortOrder = 3,
        minNumericValue = null
      ),
      HabitMarkerEntity(
        sectionId = sectionId,
        label = "Rest Day",
        colorArgb = FolioColorDefaults.REST_SLATE,
        faceStyle = MarkerFaceStyle.REST_DASH.name,
        streakEffect = StreakEffect.PRESERVE_REST.name,
        builtInRole = BuiltInRole.REST.name,
        sortOrder = 4,
        minNumericValue = null
      )
    )
  }

  fun defaultMarkerDrafts(
    habitType: HabitType = HabitType.YES_NO,
    dailyTarget: Double = 1.0,
    aboveGoalTarget: Double? = 2.0,
    littleThreshold: Double = 0.5
  ): List<MarkerDraft> = defaultMarkers(
    sectionId = 0L,
    habitType = habitType,
    dailyTarget = dailyTarget,
    aboveGoalTarget = aboveGoalTarget,
    littleThreshold = littleThreshold
  ).map {
    MarkerDraft(
      id = 0L,
      label = it.label,
      colorArgb = it.colorArgb,
      faceStyle = it.faceStyleEnum,
      streakEffect = it.streakEffectEnum,
      builtInRole = it.roleEnum,
      minNumericValue = it.minNumericValue
    )
  }

  val all: List<SectionTemplate> = listOf(
    SectionTemplate(
      key = "studies",
      name = "Studies",
      iconKey = "menu_book",
      category = "Study",
      habitType = HabitType.COUNT_DURATION,
      unitLabel = "hrs",
      dailyTarget = 2.0,
      aboveGoalTarget = 3.0,
      littleThreshold = 1.0,
      scheduleType = ScheduleType.EVERY_DAY,
      weekdaysMask = 0b1111111,
      timesPerWeekTarget = 7,
      subtitle = "2 hrs/day • Study timer",
      weeklyGoalType = WeeklyGoalType.AMOUNT_TIME,
      weeklyGoalTarget = 12.0,
      aboveGoalExtraHours = 1.0
    ),
    SectionTemplate(
      key = "workout",
      name = "Workout",
      iconKey = "fitness_center",
      category = "Health",
      habitType = HabitType.YES_NO,
      unitLabel = "",
      dailyTarget = 1.0,
      aboveGoalTarget = null,
      littleThreshold = 0.5,
      scheduleType = ScheduleType.TIMES_PER_WEEK,
      weekdaysMask = 0b1111111,
      timesPerWeekTarget = 4,
      subtitle = "4x / week • Yes/No",
      weeklyGoalType = WeeklyGoalType.DAYS,
      weeklyGoalTarget = 4.0
    ),
    SectionTemplate(
      key = "water",
      name = "Water",
      iconKey = "water_drop",
      category = "Health",
      habitType = HabitType.COUNT_DURATION,
      unitLabel = "glasses",
      dailyTarget = 8.0,
      aboveGoalTarget = 10.0,
      littleThreshold = 4.0,
      scheduleType = ScheduleType.EVERY_DAY,
      weekdaysMask = 0b1111111,
      timesPerWeekTarget = 7,
      subtitle = "8 glasses • Count",
      weeklyGoalType = WeeklyGoalType.AMOUNT_TIME,
      weeklyGoalTarget = 56.0
    ),
    SectionTemplate(
      key = "sleep",
      name = "Sleep",
      iconKey = "bedtime",
      category = "Health",
      habitType = HabitType.COUNT_DURATION,
      unitLabel = "hrs",
      dailyTarget = 7.5,
      aboveGoalTarget = 8.5,
      littleThreshold = 6.0,
      scheduleType = ScheduleType.EVERY_DAY,
      weekdaysMask = 0b1111111,
      timesPerWeekTarget = 7,
      subtitle = "7.5 hrs • Health Connect",
      weeklyGoalType = WeeklyGoalType.AMOUNT_TIME,
      weeklyGoalTarget = 52.0
    ),
    SectionTemplate(
      key = "steps",
      name = "Steps",
      iconKey = "directions_walk",
      category = "Health",
      habitType = HabitType.COUNT_DURATION,
      unitLabel = "steps",
      dailyTarget = 8000.0,
      aboveGoalTarget = 10000.0,
      littleThreshold = 4000.0,
      scheduleType = ScheduleType.EVERY_DAY,
      weekdaysMask = 0b1111111,
      timesPerWeekTarget = 7,
      subtitle = "8,000 steps • Health Connect",
      weeklyGoalType = WeeklyGoalType.AMOUNT_TIME,
      weeklyGoalTarget = 56000.0
    ),
    SectionTemplate(
      key = "reading",
      name = "Reading",
      iconKey = "auto_stories",
      category = "Mind",
      habitType = HabitType.COUNT_DURATION,
      unitLabel = "min",
      dailyTarget = 30.0,
      aboveGoalTarget = 60.0,
      littleThreshold = 15.0,
      scheduleType = ScheduleType.EVERY_DAY,
      weekdaysMask = 0b1111111,
      timesPerWeekTarget = 7,
      subtitle = "30 min/day • Count",
      weeklyGoalType = WeeklyGoalType.AMOUNT_TIME,
      weeklyGoalTarget = 180.0
    )
  )
}
