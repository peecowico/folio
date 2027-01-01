package com.example.domain

import com.example.data.BreakPeriodEntity
import com.example.data.BuiltInRole
import com.example.data.FolioDate
import com.example.data.HabitLogEntity
import com.example.data.HabitMarkerEntity
import com.example.data.HabitSectionEntity
import com.example.data.ScheduleType
import com.example.data.StreakEffect
import com.example.data.WeeklyGoalType

data class BreakWithTargets(
  val period: BreakPeriodEntity,
  val targetSectionIds: Set<Long>
) {
  fun appliesTo(sectionId: Long): Boolean =
    period.appliesToAll || sectionId in targetSectionIds

  fun coversDay(epochDay: Long): Boolean =
    epochDay in period.startEpochDay..period.endEpochDay
}

data class SectionAggregate(
  val section: HabitSectionEntity,
  val markers: List<HabitMarkerEntity>,
  val logsByDay: Map<Long, HabitLogEntity>,
  val breaks: List<BreakWithTargets>,
  val unlockedMilestones: Set<Int>,
  val studyMinutesByDay: Map<Long, Int> = emptyMap()
) {
  val markersById: Map<Long, HabitMarkerEntity> = markers.associateBy { it.id }

  fun markerForDay(epochDay: Long): HabitMarkerEntity? =
    logsByDay[epochDay]?.let { markersById[it.markerId] }

  fun breaksOnDay(epochDay: Long): List<BreakPeriodEntity> =
    breaks.filter { it.appliesTo(section.id) && it.coversDay(epochDay) }.map { it.period }

  fun isBreakDay(epochDay: Long): Boolean =
    breaks.any { it.appliesTo(section.id) && it.coversDay(epochDay) }

  fun studyMinutesOnDay(epochDay: Long): Int = studyMinutesByDay[epochDay] ?: 0
}

data class WeeklyGoalProgress(
  val sectionId: Long,
  val sectionName: String,
  val iconKey: String,
  val goalType: WeeklyGoalType,
  val currentValue: Double,
  val targetValue: Double,
  val unitLabel: String,
  val fraction: Float,
  val isMet: Boolean
)

data class ColorSplitSummary(
  val deepGreenDays: Int,
  val greenDays: Int,
  val yellowDays: Int,
  val redDays: Int,
  val restDays: Int,
  val breakDays: Int,
  val totalLoggedOrBreak: Int
) {
  val greenTotal: Int get() = deepGreenDays + greenDays
  fun pct(count: Int): Int =
    if (totalLoggedOrBreak == 0) 0 else ((count * 100f) / totalLoggedOrBreak).toInt()
}

data class SundayRecapSummary(
  val greenDays: Int,
  val yellowDays: Int,
  val redDays: Int,
  val bestSectionName: String?,
  val bestSectionGreenCount: Int,
  val totalLogged: Int
)

/**
 * Widget-ready summary snapshot for a habit section.
 */
data class SectionSnapshot(
  val sectionId: Long,
  val name: String,
  val currentStreak: Int,
  val bestStreak: Int,
  val countdownDaysLeft: Long?,
  val activeBreakName: String?,
  val weekDayCells: List<WeekDayCell>,
  val unlockedMilestones: Set<Int>
)

data class WeekDayCell(
  val epochDay: Long,
  val weekdayLetter: String,
  val dayNumber: Int,
  val isToday: Boolean,
  val isFuture: Boolean,
  val isBreakDay: Boolean,
  val isScheduled: Boolean,
  val marker: HabitMarkerEntity?,
  val numericValue: Double?
)

data class PeriodSummary(
  val markerCounts: Map<Long, Int>,
  val breakDaysCount: Int,
  val completedDaysCount: Int,
  val eligibleScheduledDaysCount: Int,
  val completionPercent: Int,
  val currentStreak: Int,
  val bestStreak: Int
)

data class ChartBarPoint(
  val label: String,
  val subLabel: String,
  val completedRatio: Float,
  val completedCount: Int,
  val totalScheduledCount: Int,
  val isBreak: Boolean,
  val colorArgb: Long?
)

object StreakCalculator {

  val MILESTONES = listOf(7, 30, 100)

  fun isScheduledOnDay(section: HabitSectionEntity, epochDay: Long): Boolean {
    return when (section.scheduleTypeEnum) {
      ScheduleType.EVERY_DAY -> true
      ScheduleType.WEEKDAYS -> {
        val dow = FolioDate.dayOfWeek(epochDay) // 1..7
        val bit = 1 shl (dow - 1)
        (section.weekdaysMask and bit) != 0
      }
      ScheduleType.TIMES_PER_WEEK -> true
    }
  }

  /**
   * Computes current streak and all-time best streak, respecting:
   * - Break days (never break streak; do not increment unless user explicitly logged a COUNT_DONE marker)
   * - Rest days (PRESERVE_REST preserves without incrementing)
   * - Specific weekday off-days (automatically preserve streak)
   * - X times per week (once weekly target is met, remaining days preserve streak;
   *   mid-week unmarked days stay neutral as long as target is still reachable)
   * - Today unmarked does not break yesterday's active streak
   */
  fun computeStreaks(aggregate: SectionAggregate, todayEpochDay: Long): Pair<Int, Int> {
    val section = aggregate.section
    val logs = aggregate.logsByDay
    val markersById = aggregate.markersById

    val minLoggedDay = logs.keys.minOrNull()
    val startDay = minOf(
      section.createdDateEpochDay,
      minLoggedDay ?: todayEpochDay,
      todayEpochDay
    )

    if (startDay > todayEpochDay) return 0 to 0

    // Precompute weekly COUNT_DONE totals for TIMES_PER_WEEK schedules
    val weeklyDoneCounts = mutableMapOf<Long, Int>()
    if (section.scheduleTypeEnum == ScheduleType.TIMES_PER_WEEK) {
      logs.forEach { (day, log) ->
        if (day <= todayEpochDay && markersById[log.markerId]?.streakEffectEnum == StreakEffect.COUNT_DONE) {
          val wk = FolioDate.weekStartMonday(day)
          weeklyDoneCounts[wk] = (weeklyDoneCounts[wk] ?: 0) + 1
        }
      }
    }

    var running = 0
    var best = 0
    val currentWeekStart = FolioDate.weekStartMonday(todayEpochDay)

    var day = startDay
    while (day <= todayEpochDay) {
      val log = logs[day]
      val marker = log?.let { markersById[it.markerId] }
      val isBreak = aggregate.isBreakDay(day)
      val isScheduled = isScheduledOnDay(section, day)

      if (marker != null) {
        when (marker.streakEffectEnum) {
          StreakEffect.COUNT_DONE -> {
            running += 1
            if (running > best) best = running
          }
          StreakEffect.PRESERVE_REST -> {
            // Holds streak steady
          }
          StreakEffect.BREAK_STREAK -> {
            if (!isBreak) {
              // For TIMES_PER_WEEK, a single missed/little day only breaks if target missed for completed week
              if (section.scheduleTypeEnum == ScheduleType.TIMES_PER_WEEK) {
                val wk = FolioDate.weekStartMonday(day)
                val doneInWk = weeklyDoneCounts[wk] ?: 0
                val wkEnd = wk + 6
                val remainingDays = if (day == wkEnd) 0 else (wkEnd - maxOf(day, todayEpochDay - 1)).toInt().coerceAtLeast(0)
                if (wk < currentWeekStart && doneInWk < section.timesPerWeekTarget) {
                  running = 0
                } else if (wk == currentWeekStart && doneInWk + remainingDays < section.timesPerWeekTarget) {
                  // Still check gently on explicit negative marks for non-current week
                  running = 0
                }
              } else {
                running = 0
              }
            }
          }
        }
      } else {
        // Unmarked day
        if (day == todayEpochDay) {
          // Today unmarked never breaks yesterday's active streak
        } else if (isBreak || !isScheduled) {
          // Break days and unscheduled weekday off-days automatically preserve streak
        } else if (section.scheduleTypeEnum == ScheduleType.TIMES_PER_WEEK) {
          val wk = FolioDate.weekStartMonday(day)
          val doneInWk = weeklyDoneCounts[wk] ?: 0
          if (wk < currentWeekStart && doneInWk < section.timesPerWeekTarget) {
            // Break only when the past week ended short of target
            if (day == wk + 6) running = 0
          }
          // Current week or target-met week preserves streak automatically
        } else if (minLoggedDay != null && day > minLoggedDay) {
          // Only break on unmarked past gaps after the user has actually started logging
          running = 0
        }
      }
      day += 1
    }

    // For TIMES_PER_WEEK, if a past week missed target and its last day had a COUNT_DONE?
    // Handled above when checking past weeks at week boundary. Also check current running.
    if (section.scheduleTypeEnum == ScheduleType.TIMES_PER_WEEK) {
      val currentRunning = computeTimesPerWeekCurrent(aggregate, todayEpochDay)
      val bestAdjusted = maxOf(best, currentRunning)
      return currentRunning to bestAdjusted
    }

    return running to best
  }

  private fun computeTimesPerWeekCurrent(aggregate: SectionAggregate, todayEpochDay: Long): Int {
    val section = aggregate.section
    val logs = aggregate.logsByDay
    val markersById = aggregate.markersById
    val minLoggedDay = logs.keys.minOrNull() ?: return 0
    val currentWeekStart = FolioDate.weekStartMonday(todayEpochDay)

    val weeklyDone = mutableMapOf<Long, Int>()
    val weeklyHasBreak = mutableMapOf<Long, Boolean>()

    var d = minLoggedDay
    while (d <= todayEpochDay) {
      val wk = FolioDate.weekStartMonday(d)
      val m = logs[d]?.let { markersById[it.markerId] }
      if (m?.streakEffectEnum == StreakEffect.COUNT_DONE) {
        weeklyDone[wk] = (weeklyDone[wk] ?: 0) + 1
      }
      if (aggregate.isBreakDay(d) || m?.streakEffectEnum == StreakEffect.PRESERVE_REST) {
        weeklyHasBreak[wk] = true
      }
      d += 1
    }

    // Walk backward week by week from current week summing COUNT_DONE days
    var streak = 0
    var wk = currentWeekStart
    val firstWk = FolioDate.weekStartMonday(minLoggedDay)
    while (wk >= firstWk) {
      val done = weeklyDone[wk] ?: 0
      val hasPause = weeklyHasBreak[wk] == true
      if (wk == currentWeekStart) {
        streak += done
      } else if (done >= section.timesPerWeekTarget) {
        streak += done
      } else if (hasPause) {
        // Break or rest day inside that week preserves streak
        streak += done
      } else {
        break
      }
      wk -= 7
    }
    return streak
  }

  fun buildSnapshot(aggregate: SectionAggregate, todayEpochDay: Long): SectionSnapshot {
    val (current, best) = computeStreaks(aggregate, todayEpochDay)
    val countdown = aggregate.section.countdownDateEpochDay?.let { target ->
      target - todayEpochDay
    }
    val activeBreak = aggregate.breaksOnDay(todayEpochDay).firstOrNull()?.name
    val weekStart = FolioDate.weekStartMonday(todayEpochDay)
    val cells = (0..6).map { offset ->
      val day = weekStart + offset
      val ymd = FolioDate.fromEpochDay(day)
      val log = aggregate.logsByDay[day]
      WeekDayCell(
        epochDay = day,
        weekdayLetter = FolioDate.weekdayLetter(offset + 1),
        dayNumber = ymd.day,
        isToday = day == todayEpochDay,
        isFuture = day > todayEpochDay,
        isBreakDay = aggregate.isBreakDay(day),
        isScheduled = isScheduledOnDay(aggregate.section, day),
        marker = log?.let { aggregate.markersById[it.markerId] },
        numericValue = log?.numericValue
      )
    }
    return SectionSnapshot(
      sectionId = aggregate.section.id,
      name = aggregate.section.name,
      currentStreak = current,
      bestStreak = best,
      countdownDaysLeft = countdown,
      activeBreakName = activeBreak,
      weekDayCells = cells,
      unlockedMilestones = aggregate.unlockedMilestones
    )
  }

  fun computeRangeSummary(
    aggregate: SectionAggregate,
    startEpochDay: Long,
    endEpochDay: Long,
    todayEpochDay: Long
  ): PeriodSummary {
    val counts = mutableMapOf<Long, Int>()
    aggregate.markers.forEach { counts[it.id] = 0 }
    var breakDays = 0
    var completed = 0
    var eligible = 0

    val effectiveEnd = minOf(endEpochDay, todayEpochDay)
    var day = startEpochDay
    while (day <= endEpochDay) {
      val log = aggregate.logsByDay[day]
      val marker = log?.let { aggregate.markersById[it.markerId] }
      val isBreak = aggregate.isBreakDay(day)

      if (marker != null) {
        counts[marker.id] = (counts[marker.id] ?: 0) + 1
        if (marker.streakEffectEnum == StreakEffect.COUNT_DONE) {
          completed += 1
          if (day <= effectiveEnd) eligible += 1
        } else if (marker.streakEffectEnum == StreakEffect.BREAK_STREAK) {
          if (!isBreak && day <= effectiveEnd && isScheduledOnDay(aggregate.section, day)) {
            eligible += 1
          }
        }
        // PRESERVE_REST excluded from denominator
      } else if (isBreak) {
        breakDays += 1
      } else if (day <= effectiveEnd && day >= aggregate.section.createdDateEpochDay) {
        if (isScheduledOnDay(aggregate.section, day)) {
          eligible += 1
        }
      }
      day += 1
    }

    val percent = if (eligible == 0) {
      if (completed > 0) 100 else 0
    } else {
      ((completed.toFloat() / eligible.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }

    val (current, best) = computeStreaks(aggregate, todayEpochDay)
    return PeriodSummary(
      markerCounts = counts,
      breakDaysCount = breakDays,
      completedDaysCount = completed,
      eligibleScheduledDaysCount = eligible,
      completionPercent = percent,
      currentStreak = current,
      bestStreak = best
    )
  }

  /**
   * Auto-matches a numeric value against count/duration marker thresholds.
   * Highest matching threshold wins (e.g., >= aboveGoal -> Above Goal, >= target -> Done).
   */
  fun matchMarkerForValue(
    markers: List<HabitMarkerEntity>,
    value: Double
  ): HabitMarkerEntity? {
    val withThresholds = markers
      .filter { it.minNumericValue != null }
      .sortedByDescending { it.minNumericValue ?: 0.0 }
    val hit = withThresholds.firstOrNull { value >= (it.minNumericValue ?: Double.MAX_VALUE) }
    if (hit != null) return hit
    // Fallback to MISSED marker if below lowest threshold
    return markers.firstOrNull { it.roleEnum == BuiltInRole.MISSED }
      ?: markers.firstOrNull { it.streakEffectEnum == StreakEffect.BREAK_STREAK }
      ?: markers.lastOrNull()
  }

  fun shouldPromptYesterdayMissed(
    aggregate: SectionAggregate,
    todayEpochDay: Long
  ): Boolean {
    val yesterday = todayEpochDay - 1
    if (yesterday < aggregate.section.createdDateEpochDay) return false
    if (aggregate.logsByDay.containsKey(yesterday)) return false
    if (aggregate.isBreakDay(yesterday)) return false
    if (!isScheduledOnDay(aggregate.section, yesterday)) return false
    if (aggregate.section.scheduleTypeEnum == ScheduleType.TIMES_PER_WEEK) {
      val wkStart = FolioDate.weekStartMonday(yesterday)
      var doneCount = 0
      for (d in wkStart..todayEpochDay) {
        val m = aggregate.markerForDay(d)
        if (m?.streakEffectEnum == StreakEffect.COUNT_DONE) doneCount += 1
      }
      if (doneCount >= aggregate.section.timesPerWeekTarget) return false
    }
    return true
  }

  fun findNewMilestones(currentStreak: Int, alreadyUnlocked: Set<Int>): List<Int> {
    return MILESTONES.filter { it <= currentStreak && it !in alreadyUnlocked }
  }

  fun computeWeekChartSeries(
    aggregate: SectionAggregate,
    todayEpochDay: Long,
    weeksCount: Int = 8
  ): List<ChartBarPoint> {
    val currentWk = FolioDate.weekStartMonday(todayEpochDay)
    val result = mutableListOf<ChartBarPoint>()
    for (i in (weeksCount - 1) downTo 0) {
      val start = currentWk - (i * 7L)
      val end = start + 6L
      val ymd = FolioDate.fromEpochDay(start)
      val summary = computeRangeSummary(aggregate, start, end, todayEpochDay)
      val target = if (aggregate.section.scheduleTypeEnum == ScheduleType.TIMES_PER_WEEK) {
        aggregate.section.timesPerWeekTarget.coerceAtLeast(1)
      } else {
        summary.eligibleScheduledDaysCount.coerceAtLeast(1)
      }
      val ratio = (summary.completedDaysCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)
      val allBreak = (start..minOf(end, todayEpochDay)).all { aggregate.isBreakDay(it) }
      result.add(
        ChartBarPoint(
          label = "${ymd.day}",
          subLabel = FolioDate.monthShort(ymd.month),
          completedRatio = ratio,
          completedCount = summary.completedDaysCount,
          totalScheduledCount = target,
          isBreak = allBreak,
          colorArgb = null
        )
      )
    }
    return result
  }

  fun computeMonthChartSeries(
    aggregate: SectionAggregate,
    todayEpochDay: Long,
    monthsCount: Int = 6
  ): List<ChartBarPoint> {
    val todayYmd = FolioDate.fromEpochDay(todayEpochDay)
    val result = mutableListOf<ChartBarPoint>()
    for (i in (monthsCount - 1) downTo 0) {
      val (y, m) = FolioDate.addMonths(todayYmd.year, todayYmd.month, -i)
      val start = FolioDate.firstDayOfMonth(y, m)
      val end = FolioDate.lastDayOfMonth(y, m)
      val summary = computeRangeSummary(aggregate, start, end, todayEpochDay)
      val total = summary.eligibleScheduledDaysCount
      val ratio = if (total == 0) 0f else (summary.completedDaysCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
      val isAllBreak = summary.breakDaysCount > 0 && total == 0 && summary.completedDaysCount == 0
      result.add(
        ChartBarPoint(
          label = FolioDate.monthShort(m),
          subLabel = (y % 100).toString().padStart(2, '0'),
          completedRatio = ratio,
          completedCount = summary.completedDaysCount,
          totalScheduledCount = total,
          isBreak = isAllBreak,
          colorArgb = null
        )
      )
    }
    return result
  }

  fun isTodayMarked(aggregate: SectionAggregate, todayEpochDay: Long): Boolean =
    aggregate.logsByDay.containsKey(todayEpochDay)

  fun computeWeeklyGoalProgress(
    aggregate: SectionAggregate,
    todayEpochDay: Long
  ): WeeklyGoalProgress {
    val section = aggregate.section
    val weekStart = FolioDate.weekStartMonday(todayEpochDay)
    val weekEnd = weekStart + 6L
    val goalType = section.weeklyGoalTypeEnum
    val target = section.weeklyGoalTarget.coerceAtLeast(0.5)

    var current = 0.0
    var unitLabel = ""

    if (goalType == WeeklyGoalType.DAYS) {
      unitLabel = if (target == 1.0) "day" else "days"
      for (d in weekStart..weekEnd) {
        val m = aggregate.markerForDay(d)
        if (m?.streakEffectEnum == StreakEffect.COUNT_DONE) {
          current += 1.0
        }
      }
    } else {
      unitLabel = section.unitLabel.ifBlank { if (section.isStudySection) "hrs" else "units" }
      for (d in weekStart..weekEnd) {
        val log = aggregate.logsByDay[d]
        val studyMins = aggregate.studyMinutesOnDay(d)
        if (section.isStudySection && studyMins > 0) {
          current += if (unitLabel.equals("min", ignoreCase = true)) {
            studyMins.toDouble()
          } else {
            studyMins / 60.0
          }
        } else if (log?.numericValue != null) {
          current += log.numericValue
        } else if (aggregate.markerForDay(d)?.streakEffectEnum == StreakEffect.COUNT_DONE) {
          current += section.dailyTarget
        }
      }
    }

    val fraction = (current / target).toFloat().coerceIn(0f, 1f)
    return WeeklyGoalProgress(
      sectionId = section.id,
      sectionName = section.name,
      iconKey = section.iconKey,
      goalType = goalType,
      currentValue = current,
      targetValue = target,
      unitLabel = unitLabel,
      fraction = fraction,
      isMet = current >= target
    )
  }

  /**
   * Matches a study total (in minutes) against the section's daily target (in hours or min)
   * and aboveGoalExtraHours:
   *  - under target -> LITTLE (yellow)
   *  - at/over target -> DONE (green)
   *  - at/over target + aboveGoalExtraHours -> ABOVE_GOAL (deep green)
   */
  fun matchStudyMarker(
    section: HabitSectionEntity,
    markers: List<HabitMarkerEntity>,
    totalMinutesToday: Int
  ): HabitMarkerEntity? {
    val isMin = section.unitLabel.equals("min", ignoreCase = true)
    val targetMinutes = if (isMin) {
      section.dailyTarget
    } else {
      section.dailyTarget * 60.0
    }
    val extraMinutes = section.aboveGoalExtraHours.coerceAtLeast(0.0) * 60.0
    val deepGreenMinutes = targetMinutes + extraMinutes

    val role = when {
      totalMinutesToday <= 0 -> BuiltInRole.MISSED
      totalMinutesToday >= deepGreenMinutes -> BuiltInRole.ABOVE_GOAL
      totalMinutesToday >= targetMinutes -> BuiltInRole.DONE
      else -> BuiltInRole.LITTLE
    }
    return markers.firstOrNull { it.roleEnum == role }
      ?: markers.firstOrNull {
        if (role == BuiltInRole.ABOVE_GOAL || role == BuiltInRole.DONE) {
          it.streakEffectEnum == StreakEffect.COUNT_DONE
        } else {
          it.streakEffectEnum == StreakEffect.BREAK_STREAK
        }
      }
      ?: markers.firstOrNull()
  }

  fun computeColorSplit(
    aggregate: SectionAggregate,
    startEpochDay: Long,
    endEpochDay: Long,
    todayEpochDay: Long
  ): ColorSplitSummary {
    var deepGreen = 0
    var green = 0
    var yellow = 0
    var red = 0
    var rest = 0
    var breakCount = 0

    var d = startEpochDay
    val effectiveEnd = minOf(endEpochDay, todayEpochDay)
    while (d <= effectiveEnd) {
      val marker = aggregate.markerForDay(d)
      if (marker != null) {
        when (marker.roleEnum) {
          BuiltInRole.ABOVE_GOAL -> deepGreen += 1
          BuiltInRole.DONE -> green += 1
          BuiltInRole.LITTLE -> yellow += 1
          BuiltInRole.MISSED -> red += 1
          BuiltInRole.REST -> rest += 1
          BuiltInRole.CUSTOM -> when (marker.streakEffectEnum) {
            StreakEffect.COUNT_DONE -> green += 1
            StreakEffect.PRESERVE_REST -> rest += 1
            StreakEffect.BREAK_STREAK -> red += 1
          }
        }
      } else if (aggregate.isBreakDay(d)) {
        breakCount += 1
      }
      d += 1
    }

    val total = deepGreen + green + yellow + red + rest + breakCount
    return ColorSplitSummary(
      deepGreenDays = deepGreen,
      greenDays = green,
      yellowDays = yellow,
      redDays = red,
      restDays = rest,
      breakDays = breakCount,
      totalLoggedOrBreak = total
    )
  }

  fun computeSundayRecap(
    sections: List<SectionAggregate>,
    todayEpochDay: Long
  ): SundayRecapSummary {
    val weekStart = FolioDate.weekStartMonday(todayEpochDay)
    var green = 0
    var yellow = 0
    var red = 0
    var bestName: String? = null
    var bestCount = 0

    sections.forEach { agg ->
      val split = computeColorSplit(agg, weekStart, todayEpochDay, todayEpochDay)
      green += split.greenTotal
      yellow += split.yellowDays
      red += split.redDays
      if (split.greenTotal > bestCount) {
        bestCount = split.greenTotal
        bestName = agg.section.name
      }
    }

    return SundayRecapSummary(
      greenDays = green,
      yellowDays = yellow,
      redDays = red,
      bestSectionName = bestName,
      bestSectionGreenCount = bestCount,
      totalLogged = green + yellow + red
    )
  }
}
