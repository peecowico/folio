package com.example.data

import java.util.Calendar
import kotlin.math.floor

/**
 * Lightweight, API-24-safe Gregorian calendar date helper backed by epoch days
 * (days since 1970-01-01). Keeps the domain layer free of desugaring requirements
 * and ready for reuse in home screen widgets.
 */
data class Ymd(val year: Int, val month: Int, val day: Int) {
  val epochDay: Long
    get() = FolioDate.toEpochDay(year, month, day)

  fun formatShort(): String = "${FolioDate.monthShort(month)} $day"

  fun formatFull(): String = "${FolioDate.monthShort(month)} $day, $year"

  fun formatIso(): String = "%04d-%02d-%02d".format(year, month, day)
}

object FolioDate {

  fun today(): Long {
    val cal = Calendar.getInstance()
    return toEpochDay(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH)
    )
  }

  fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

  fun greetingForHour(hour: Int, username: String): String {
    val prefix = when (hour) {
      in 5..11 -> "Good morning"
      in 12..16 -> "Good afternoon"
      else -> "Good evening"
    }
    val clean = username.trim()
    return if (clean.isEmpty()) prefix else "$prefix, $clean"
  }

  /**
   * Howard Hinnant's civil-to-days algorithm (accurate for all Gregorian dates).
   */
  fun toEpochDay(year: Int, month: Int, day: Int): Long {
    val y = if (month <= 2) year - 1L else year.toLong()
    val era = if (y >= 0) y / 400 else (y - 399) / 400
    val yoe = y - era * 400
    val m = month.toLong()
    val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
  }

  /**
   * Howard Hinnant's days-to-civil algorithm.
   */
  fun fromEpochDay(epochDay: Long): Ymd {
    val z = epochDay + 719468
    val era = if (z >= 0) z / 146097 else (z - 146096) / 146097
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val y = yoe + era * 400
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
    val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
    val finalYear = (if (m <= 2) y + 1 else y).toInt()
    return Ymd(finalYear, m, d)
  }

  /**
   * Returns 1 = Monday ... 7 = Sunday.
   * 1970-01-01 (epochDay 0) was Thursday (4).
   */
  fun dayOfWeek(epochDay: Long): Int {
    val mod = ((epochDay + 3L) % 7L + 7L) % 7L
    return mod.toInt() + 1
  }

  /**
   * Returns Monday epochDay for the week containing [epochDay].
   */
  fun weekStartMonday(epochDay: Long): Long {
    val dow = dayOfWeek(epochDay)
    return epochDay - (dow - 1)
  }

  fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

  fun daysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (isLeapYear(year)) 29 else 28
    else -> 30
  }

  fun firstDayOfMonth(year: Int, month: Int): Long = toEpochDay(year, month, 1)

  fun lastDayOfMonth(year: Int, month: Int): Long = toEpochDay(year, month, daysInMonth(year, month))

  fun addMonths(year: Int, month: Int, delta: Int): Pair<Int, Int> {
    val totalMonths = year * 12 + (month - 1) + delta
    val newYear = floor(totalMonths / 12.0).toInt()
    val newMonth = ((totalMonths % 12) + 12) % 12 + 1
    return newYear to newMonth
  }

  fun monthName(month: Int): String = when (month) {
    1 -> "January"
    2 -> "February"
    3 -> "March"
    4 -> "April"
    5 -> "May"
    6 -> "June"
    7 -> "July"
    8 -> "August"
    9 -> "September"
    10 -> "October"
    11 -> "November"
    12 -> "December"
    else -> ""
  }

  fun monthShort(month: Int): String = when (month) {
    1 -> "Jan"
    2 -> "Feb"
    3 -> "Mar"
    4 -> "Apr"
    5 -> "May"
    6 -> "Jun"
    7 -> "Jul"
    8 -> "Aug"
    9 -> "Sep"
    10 -> "Oct"
    11 -> "Nov"
    12 -> "Dec"
    else -> ""
  }

  fun weekdayLetter(dow: Int): String = when (dow) {
    1 -> "M"
    2 -> "T"
    3 -> "W"
    4 -> "T"
    5 -> "F"
    6 -> "S"
    7 -> "S"
    else -> ""
  }

  fun weekdayShort(dow: Int): String = when (dow) {
    1 -> "Mon"
    2 -> "Tue"
    3 -> "Wed"
    4 -> "Thu"
    5 -> "Fri"
    6 -> "Sat"
    7 -> "Sun"
    else -> ""
  }

  fun formatShortDay(epochDay: Long): String = fromEpochDay(epochDay).formatShort()

  fun formatFullDay(epochDay: Long): String = fromEpochDay(epochDay).formatFull()

  fun formatOrdinal(day: Int): String {
    val mod100 = day % 100
    val suffix = when {
      mod100 in 11..13 -> "th"
      day % 10 == 1 -> "st"
      day % 10 == 2 -> "nd"
      day % 10 == 3 -> "rd"
      else -> "th"
    }
    return "$day$suffix"
  }

  fun formatSoftEstimate(targetEpochDay: Long, todayEpochDay: Long): String {
    val target = fromEpochDay(targetEpochDay)
    val today = fromEpochDay(todayEpochDay)
    val ordinal = formatOrdinal(target.day)
    return if (target.month == today.month && target.year == today.year) {
      "probably around the $ordinal"
    } else {
      "probably around the $ordinal of ${monthName(target.month)}"
    }
  }

  fun toMillisUtc(epochDay: Long): Long = epochDay * 86_400_000L

  fun fromMillisUtc(millis: Long): Long = floor(millis / 86_400_000.0).toLong()
}
