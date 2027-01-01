package com.example.data

enum class HabitType(val label: String) {
  YES_NO("Yes / No"),
  COUNT_DURATION("Count / Duration")
}

enum class ScheduleType(val label: String) {
  EVERY_DAY("Every day"),
  WEEKDAYS("Specific weekdays"),
  TIMES_PER_WEEK("X times / week")
}

enum class MarkerFaceStyle(val label: String) {
  BIG_SMILE("Big smile"),
  SUBTLE_SMILE("Subtle smile"),
  NEUTRAL("Neutral"),
  SMALL_FROWN("Small frown"),
  REST_DASH("Rest dash"),
  WINK("Wink"),
  CHEEKY("Cheeky"),
  SERENE("Serene")
}

enum class StreakEffect(val label: String) {
  COUNT_DONE("Counts as done"),
  PRESERVE_REST("Preserves streak"),
  BREAK_STREAK("Resets streak")
}

enum class BuiltInRole {
  ABOVE_GOAL,
  DONE,
  LITTLE,
  MISSED,
  REST,
  CUSTOM
}

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark")
}

enum class DarkSurfaceTone(val label: String) {
  SOFT_NAVY("Deep slate"),
  CHARCOAL_BLUE("Charcoal slate")
}

enum class ChartRange(val label: String) {
  WEEK("Week"),
  MONTH("Month")
}

enum class WeeklyGoalType(val label: String) {
  DAYS("Days / week"),
  AMOUNT_TIME("Time / count")
}

enum class PeriodFlow(val label: String, val level: Int) {
  NONE("None", 0),
  LIGHT("Light", 1),
  MEDIUM("Medium", 2),
  HEAVY("Heavy", 3)
}

enum class PeriodCramps(val label: String) {
  NONE("None"),
  MILD("Mild"),
  MODERATE("Moderate"),
  SEVERE("Severe")
}

enum class PeriodMood(val label: String) {
  CALM("Calm"),
  HAPPY("Happy"),
  LOW("Low"),
  IRRITABLE("Irritable"),
  TIRED("Tired")
}

object FolioColorDefaults {
  // Vibrant yet tasteful non-neon marker palette (used ONLY for markers)
  const val ABOVE_GOAL_GREEN: Long = 0xFF2E7D52
  const val DONE_GREEN: Long = 0xFF5EA86E
  const val LITTLE_AMBER: Long = 0xFFE0B44A
  const val MISSED_CORAL: Long = 0xFFDC655F
  const val REST_SLATE: Long = 0xFF9E9C95

  // Default Break color: soft lavender matching cream, pink & sage
  const val DEFAULT_BREAK_LAVENDER: Long = 0xFFC5B9E0

  val markerPalette: List<Long> = listOf(
    0xFF2E7D52, // Rich forest green
    0xFF3E9465, // Emerald leaf
    0xFF5EA86E, // Clear green
    0xFF7CB67E, // Meadow green
    0xFF4F9A94, // Teal sage
    0xFF4A8BB8, // Crisp sky blue
    0xFF6B7CC4, // Periwinkle
    0xFF956CB4, // Plum berry
    0xFF3E8AF7, // Cobalt blue
    0xFFDC655F, // Coral red
    0xFFE38554, // Terracotta orange
    0xFFE0B44A, // Warm amber
    0xFFD8C65B, // Honey gold
    0xFF8C7A6B, // Warm espresso
    0xFF9E9C95  // Calm slate
  )

  val breakPalette: List<Long> = listOf(
    0xFFC5B9E0, // Soft lavender (default)
    0xFFD6C2E8, // Lilac mist
    0xFFB8C9E8, // Periwinkle wash
    0xFFC0D8D4, // Seafoam mist
    0xFFD6E2F5, // Ice cobalt
    0xFFE6D6BA, // Warm oat
    0xFFC8D6C3, // Matcha mist
    0xFFCFCAC4  // Warm stone
  )

  val folderPalette: List<Long> = listOf(
    0xFFBCE2C4, // Pastel green
    0xFFF7E294, // Pastel yellow
    0xFFF4BCB5, // Pastel coral
    0xFFC2D7F5, // Pastel sky blue
    0xFFD4C9EE, // Pastel lavender
    0xFFF9D5BE, // Pastel peach
    0xFFBFE3DE, // Seafoam mint
    0xFFF6CCD7, // Soft rose
    0xFFE8DFCE, // Warm sand
    0xFFC7CEF5  // Periwinkle
  )

  val iconKeys: List<String> = listOf(
    "menu_book",
    "fitness_center",
    "water_drop",
    "bedtime",
    "auto_stories",
    "code",
    "edit_note",
    "self_improvement",
    "directions_run",
    "directions_walk",
    "music_note",
    "brush",
    "local_cafe",
    "eco",
    "favorite",
    "timer",
    "star"
  )

  val defaultCategories: List<String> = listOf(
    "Study",
    "Health",
    "Mind",
    "Work",
    "Life"
  )
}
