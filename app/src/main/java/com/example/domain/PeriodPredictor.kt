package com.example.domain

import com.example.data.PeriodFlow
import com.example.data.PeriodLogEntity
import kotlin.math.roundToInt

data class PeriodCycleSummary(
  val startEpochDay: Long,
  val endEpochDay: Long,
  val bleedDays: Int,
  val cycleLengthToNext: Int?
)

data class PeriodPrediction(
  val averageCycleDays: Int,
  val lastStartEpochDay: Long,
  val estimatedNextEpochDay: Long,
  val daysUntilNext: Long,
  val cyclesUsed: Int,
  val pastCycles: List<PeriodCycleSummary>
)

/**
 * Pure math cycle predictor. Averages gaps between past cycle start dates.
 * No AI, no network. Always shown to the user as an estimate.
 */
object PeriodPredictor {

  private const val MIN_CYCLE_DAYS = 15
  private const val MAX_CYCLE_DAYS = 60
  private const val NEW_CYCLE_GAP_DAYS = 2L

  fun detectCycleStarts(logs: List<PeriodLogEntity>): List<PeriodCycleSummary> {
    val flowDays = logs
      .filter { it.flowEnum != PeriodFlow.NONE }
      .map { it.epochDay }
      .distinct()
      .sorted()
    if (flowDays.isEmpty()) return emptyList()

    val runs = mutableListOf<Pair<Long, Long>>()
    var runStart = flowDays.first()
    var runEnd = flowDays.first()
    for (i in 1 until flowDays.size) {
      val day = flowDays[i]
      if (day - runEnd <= NEW_CYCLE_GAP_DAYS) {
        runEnd = day
      } else {
        runs.add(runStart to runEnd)
        runStart = day
        runEnd = day
      }
    }
    runs.add(runStart to runEnd)

    return runs.mapIndexed { idx, (start, end) ->
      val nextStart = runs.getOrNull(idx + 1)?.first
      val length = nextStart?.let { (it - start).toInt() }
      PeriodCycleSummary(
        startEpochDay = start,
        endEpochDay = end,
        bleedDays = (end - start).toInt() + 1,
        cycleLengthToNext = length
      )
    }
  }

  fun predict(logs: List<PeriodLogEntity>, todayEpochDay: Long): PeriodPrediction? {
    val cycles = detectCycleStarts(logs)
    if (cycles.isEmpty()) return null

    val validLengths = cycles
      .mapNotNull { it.cycleLengthToNext }
      .filter { it in MIN_CYCLE_DAYS..MAX_CYCLE_DAYS }

    if (validLengths.isEmpty()) {
      val lastStart = cycles.last().startEpochDay
      return PeriodPrediction(
        averageCycleDays = 28,
        lastStartEpochDay = lastStart,
        estimatedNextEpochDay = lastStart + 28L,
        daysUntilNext = (lastStart + 28L) - todayEpochDay,
        cyclesUsed = 0,
        pastCycles = cycles.reversed()
      )
    }

    val avg = validLengths.average().roundToInt().coerceIn(MIN_CYCLE_DAYS, MAX_CYCLE_DAYS)
    val lastStart = cycles.last().startEpochDay
    val estimated = lastStart + avg.toLong()
    return PeriodPrediction(
      averageCycleDays = avg,
      lastStartEpochDay = lastStart,
      estimatedNextEpochDay = estimated,
      daysUntilNext = estimated - todayEpochDay,
      cyclesUsed = validLengths.size,
      pastCycles = cycles.reversed()
    )
  }
}
