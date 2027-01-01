package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BuiltInRole
import com.example.data.FolioColorDefaults
import com.example.data.FolioDate
import com.example.data.HabitType
import com.example.data.SectionTemplate
import com.example.domain.SectionAggregate
import com.example.domain.StreakCalculator
import com.example.domain.WeeklyGoalProgress
import com.example.ui.FolioUiState
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.components.RetroWordmark
import com.example.ui.components.SmileyGlyph
import com.example.ui.components.adaptCardBorderForTheme
import com.example.ui.components.adaptCardStyleForTheme
import com.example.ui.components.contrastInkFor
import com.example.ui.components.formatNumberClean
import com.example.ui.components.iconForKey
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

@Composable
fun HomeScreen(
  uiState: FolioUiState,
  onSelectCategory: (String) -> Unit,
  onDeleteCategory: (String) -> Unit,
  onSelectSection: (Long) -> Unit,
  onDeleteSection: (SectionAggregate) -> Unit,
  onChangeSectionColor: (sectionId: Long, colorArgb: Long) -> Unit,
  onMarkToday: (sectionId: Long, markerId: Long) -> Unit,
  onClearToday: (sectionId: Long) -> Unit,
  onOpenDayMark: (sectionId: Long, epochDay: Long) -> Unit,
  onOpenMonthView: (Long) -> Unit,
  onEditSection: (Long) -> Unit,
  onAddCustomSection: () -> Unit,
  onStartFromTemplate: (SectionTemplate) -> Unit,
  onOpenReorder: () -> Unit,
  onStartQuickFlow: () -> Unit,
  onOpenDailyWrapUp: () -> Unit,
  onOpenStudyMode: (Long) -> Unit,
  onAddBuiltInStudy: () -> Unit,
  onOpenPeriodTracker: () -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val haptics = LocalHapticFeedback.current
  val scroll = rememberScrollState()
  val todayYmd = remember(uiState.todayEpochDay) { FolioDate.fromEpochDay(uiState.todayEpochDay) }
  var colorPickerTarget by remember { mutableStateOf<Pair<SectionAggregate, Long>?>(null) }

  val todayCounts = remember(uiState.sections, uiState.todayEpochDay) {
    var green = 0
    var yellow = 0
    var red = 0
    var left = 0
    uiState.sections.forEach { agg ->
      val marker = agg.markerForDay(uiState.todayEpochDay)
      when {
        marker == null -> if (!agg.isBreakDay(uiState.todayEpochDay)) left += 1
        marker.roleEnum == BuiltInRole.ABOVE_GOAL || marker.roleEnum == BuiltInRole.DONE -> green += 1
        marker.roleEnum == BuiltInRole.LITTLE -> yellow += 1
        marker.roleEnum == BuiltInRole.MISSED -> red += 1
        else -> {
          val argb = marker.colorArgb
          val r = ((argb shr 16) and 0xFF).toInt()
          val g = ((argb shr 8) and 0xFF).toInt()
          when {
            g >= r + 20 -> green += 1
            r >= 190 && g >= 145 -> yellow += 1
            else -> red += 1
          }
        }
      }
    }
    val total = uiState.sections.size
    TodayStatusCounts(green = green, yellow = yellow, red = red, left = left, logged = green + yellow + red, total = total)
  }

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scroll)
        .padding(bottom = 94.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 720.dp)
          .padding(horizontal = 16.dp, vertical = 12.dp)
      ) {
        // Editorial header
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          RetroWordmark()
          Surface(
            shape = CircleShape,
            color = extras.cardSurface,
            modifier = Modifier.border(1.dp, extras.hairline, CircleShape)
          ) {
            Text(
              text = "${FolioDate.weekdayShort(FolioDate.dayOfWeek(uiState.todayEpochDay))}, ${todayYmd.formatShort()}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        RetroDisplayHeading(text = uiState.greeting, fontSize = 27.sp)

        if (uiState.sections.isNotEmpty()) {
          Spacer(modifier = Modifier.height(12.dp))

          // Daily Overview + Weekly Overview (round & crisp)
          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 560.dp
            if (sideBySide && uiState.weeklyGoalProgresses.isNotEmpty()) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                DailyOverviewCard(
                  counts = todayCounts,
                  studyMinutes = uiState.todayStudyMinutesTotal,
                  reflection = uiState.todayReflection,
                  onOpenWrapUp = onOpenDailyWrapUp,
                  modifier = Modifier.weight(1f)
                )
                WeeklyOverviewCard(
                  goals = uiState.weeklyGoalProgresses,
                  onSelectSection = onSelectSection,
                  modifier = Modifier.weight(1f)
                )
              }
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DailyOverviewCard(
                  counts = todayCounts,
                  studyMinutes = uiState.todayStudyMinutesTotal,
                  reflection = uiState.todayReflection,
                  onOpenWrapUp = onOpenDailyWrapUp,
                  modifier = Modifier.fillMaxWidth()
                )
                if (uiState.weeklyGoalProgresses.isNotEmpty()) {
                  WeeklyOverviewCard(
                    goals = uiState.weeklyGoalProgresses,
                    onSelectSection = onSelectSection,
                    modifier = Modifier.fillMaxWidth()
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Today actions row
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
          ) {
            TintedActionPill(
              icon = Icons.Rounded.Bolt,
              label = if (uiState.unmarkedTodaySections.isEmpty()) "Quick-flow" else "Quick-flow (${uiState.unmarkedTodaySections.size})",
              tint = extras.accentPrimary,
              bgColor = extras.accentPrimary.copy(alpha = if (extras.isDark) 0.22f else 0.14f),
              onClick = onStartQuickFlow,
              testTag = "start_quick_flow_button"
            )
            TintedActionPill(
              icon = Icons.Rounded.CheckCircle,
              label = "Wrap-up",
              tint = extras.accentSecondary,
              bgColor = extras.accentSecondary.copy(alpha = if (extras.isDark) 0.22f else 0.14f),
              onClick = onOpenDailyWrapUp,
              testTag = "open_wrap_up_button"
            )
            if (uiState.sections.none { it.section.isStudySection }) {
              val studyTint = Color(FolioColorDefaults.DONE_GREEN.toInt())
              TintedActionPill(
                icon = Icons.Rounded.MenuBook,
                label = "Add Study",
                tint = studyTint,
                bgColor = studyTint.copy(alpha = if (extras.isDark) 0.22f else 0.14f),
                onClick = onAddBuiltInStudy,
                testTag = "add_builtin_study_button"
              )
            }
            if (uiState.prefs.periodTrackerEnabled) {
              val rose = Color(0xFFC97A8A)
              TintedActionPill(
                icon = Icons.Rounded.WaterDrop,
                label = "Period care",
                tint = rose,
                bgColor = rose.copy(alpha = if (extras.isDark) 0.25f else 0.16f),
                onClick = onOpenPeriodTracker,
                testTag = "open_period_tracker_button"
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Habits header + reorder
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "Your habits",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.width(8.dp))
              Surface(
                shape = CircleShape,
                color = extras.accentPrimary.copy(alpha = 0.15f)
              ) {
                Text(
                  text = "${uiState.filteredSections.size}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = extras.accentPrimary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
              }
            }
            if (uiState.sections.size > 1) {
              IconButton(
                onClick = onOpenReorder,
                modifier = Modifier.testTag("reorder_sections_button")
              ) {
                Icon(
                  Icons.Rounded.DragHandle,
                  contentDescription = "Reorder habits",
                  tint = extras.mutedInk
                )
              }
            }
          }

          // Category filter pills (only shown when custom categories exist)
          if (uiState.categories.size > 2) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
            ) {
              uiState.categories.forEachIndexed { idx, cat ->
                val selected = uiState.selectedCategory.equals(cat, ignoreCase = true)
                val isCustom = !cat.equals("All", ignoreCase = true)
                val pillColor = if (selected) {
                  extras.folderTabs[idx % extras.folderTabs.size]
                } else {
                  extras.cardSurface
                }
                val inkColor = if (selected) {
                  contrastInkFor(pillColor.toArgb().toLong() and 0xFFFFFFFFL)
                } else {
                  MaterialTheme.colorScheme.onSurface
                }
                val pillBorder = if (selected) {
                  adaptCardBorderForTheme(pillColor, extras.isDark)
                } else {
                  extras.hairline
                }
                Surface(
                  shape = CircleShape,
                  color = pillColor,
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .border(1.dp, pillBorder, CircleShape)
                    .clip(CircleShape)
                    .clickable { onSelectCategory(cat) }
                    .testTag("category_chip_${cat.lowercase().replace(" ", "_")}")
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(
                      start = 14.dp,
                      end = if (isCustom && selected) 4.dp else 14.dp,
                      top = 8.dp,
                      bottom = 8.dp
                    )
                  ) {
                    Text(
                      text = cat,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color = inkColor
                    )
                    if (isCustom && selected) {
                      IconButton(
                        onClick = { onDeleteCategory(cat) },
                        modifier = Modifier.testTag("delete_category_${cat.lowercase().replace(" ", "_")}")
                      ) {
                        Icon(
                          Icons.Rounded.Close,
                          contentDescription = "Delete $cat category",
                          tint = if (inkColor.red > 0.5f) Color(0xFFFFB2AC) else Color(0xFF8C2D29),
                          modifier = Modifier.size(16.dp)
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Clean, rounded 2-column habit grid (2 habits per row!)
          val rows = remember(uiState.filteredSections) { uiState.filteredSections.chunked(2) }
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEachIndexed { rowIdx, pair ->
              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                pair.forEachIndexed { colIdx, agg ->
                  val overallIdx = rowIdx * 2 + colIdx
                  val fallbackColor = extras.folderTabs[overallIdx % extras.folderTabs.size]
                  val rawColor = if (agg.section.folderColorArgb != -1L) {
                    Color(agg.section.folderColorArgb.toInt())
                  } else {
                    fallbackColor
                  }
                  val rawArgb = rawColor.toArgb().toLong() and 0xFFFFFFFFL
                  val cardStyle = adaptCardStyleForTheme(rawColor, extras.isDark)
                  HabitGridCard(
                    aggregate = agg,
                    cardColor = cardStyle.surface,
                    borderColor = cardStyle.border,
                    accentColor = cardStyle.accent,
                    todayEpochDay = uiState.todayEpochDay,
                    breakColorArgb = uiState.prefs.breakColorArgb,
                    onSelectMarker = { markerId ->
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onSelectSection(agg.section.id)
                      onMarkToday(agg.section.id, markerId)
                    },
                    onClearToday = {
                      onSelectSection(agg.section.id)
                      onClearToday(agg.section.id)
                    },
                    onOpenColorPicker = {
                      colorPickerTarget = agg to rawArgb
                    },
                    onOpenDayMark = {
                      onSelectSection(agg.section.id)
                      onOpenDayMark(agg.section.id, uiState.todayEpochDay)
                    },
                    onOpenMonthView = {
                      onSelectSection(agg.section.id)
                      onOpenMonthView(agg.section.id)
                    },
                    onOpenStudyMode = {
                      onSelectSection(agg.section.id)
                      onOpenStudyMode(agg.section.id)
                    },
                    onEdit = { onEditSection(agg.section.id) },
                    onDelete = { onDeleteSection(agg) },
                    modifier = Modifier.weight(1f)
                  )
                }
                if (pair.size == 1) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        } else {
          // Friendly rounded empty state (templates stay tucked inside + Add)
          Spacer(modifier = Modifier.height(22.dp))
          val welcomeColor = extras.folderTabs.first()
          val welcomeBorder = adaptCardBorderForTheme(welcomeColor, extras.isDark)
          val welcomeInk = contrastInkFor(welcomeColor.toArgb().toLong() and 0xFFFFFFFFL)
          Surface(
            shape = RoundedCornerShape(28.dp),
            color = welcomeColor,
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, welcomeBorder, RoundedCornerShape(28.dp))
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(24.dp)
            ) {
              Text(
                text = "Start your first habit",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = welcomeInk
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Tap below to create one or pick a preset template.",
                style = MaterialTheme.typography.bodySmall,
                color = welcomeInk.copy(alpha = 0.78f)
              )
              Spacer(modifier = Modifier.height(16.dp))
              Button(
                onClick = onAddCustomSection,
                shape = CircleShape,
                modifier = Modifier
                  .height(48.dp)
                  .testTag("empty_add_habit_button")
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add habit", fontWeight = FontWeight.SemiBold)
              }
            }
          }

          if (uiState.prefs.periodTrackerEnabled) {
            Spacer(modifier = Modifier.height(12.dp))
            val rose = Color(0xFFC97A8A)
            TintedActionPill(
              icon = Icons.Rounded.WaterDrop,
              label = "Open Period care",
              tint = rose,
              bgColor = rose.copy(alpha = if (extras.isDark) 0.25f else 0.16f),
              onClick = onOpenPeriodTracker,
              testTag = "open_period_tracker_button"
            )
          }
        }
      }
    }

    FloatingActionButton(
      onClick = onAddCustomSection,
      shape = CircleShape,
      containerColor = extras.accentPrimary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 18.dp, bottom = 16.dp)
        .testTag("add_section_fab")
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Add habit")
    }
  }

  colorPickerTarget?.let { (agg, currentArgb) ->
    ColorPickerDialog(
      title = "${agg.section.name} color",
      initialColorArgb = currentArgb,
      palette = FolioColorDefaults.folderPalette,
      onDismiss = { colorPickerTarget = null },
      onSelect = { newColor ->
        onChangeSectionColor(agg.section.id, newColor)
        colorPickerTarget = null
      }
    )
  }
}

private data class TodayStatusCounts(
  val green: Int,
  val yellow: Int,
  val red: Int,
  val left: Int,
  val logged: Int,
  val total: Int
) {
  val percent: Int get() = if (total == 0) 0 else ((logged * 100f) / total).toInt()
}

@Composable
private fun DailyOverviewCard(
  counts: TodayStatusCounts,
  studyMinutes: Int,
  reflection: String,
  onOpenWrapUp: () -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val greenColor = Color(FolioColorDefaults.DONE_GREEN.toInt())
  val yellowColor = Color(FolioColorDefaults.LITTLE_AMBER.toInt())
  val redColor = Color(FolioColorDefaults.MISSED_CORAL.toInt())
  val totalF = counts.total.coerceAtLeast(1).toFloat()

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = extras.cardSurface,
    modifier = modifier
      .border(1.dp, extras.hairline, RoundedCornerShape(24.dp))
      .clip(RoundedCornerShape(24.dp))
      .clickable(onClick = onOpenWrapUp)
      .testTag("daily_overview_card")
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column {
          Text(
            text = "Daily overview",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = if (studyMinutes > 0) {
              val t = if (studyMinutes >= 60) "${studyMinutes / 60}h ${studyMinutes % 60}m" else "${studyMinutes}m"
              "${counts.logged}/${counts.total} logged · $t study"
            } else {
              "${counts.logged}/${counts.total} logged today"
            },
            style = MaterialTheme.typography.labelSmall,
            color = extras.mutedInk
          )
        }
        Surface(
          shape = CircleShape,
          color = if (counts.percent == 100) greenColor.copy(alpha = 0.22f) else extras.accentPrimary.copy(alpha = 0.14f)
        ) {
          Text(
            text = "${counts.percent}%",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = if (counts.percent == 100) greenColor else extras.accentPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceVariant)
      ) {
        if (counts.green > 0) Box(Modifier.weight(counts.green / totalF).height(8.dp).background(greenColor))
        if (counts.yellow > 0) Box(Modifier.weight(counts.yellow / totalF).height(8.dp).background(yellowColor))
        if (counts.red > 0) Box(Modifier.weight(counts.red / totalF).height(8.dp).background(redColor))
        if (counts.left > 0) Box(Modifier.weight(counts.left / totalF).height(8.dp).background(Color.Transparent))
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        OverviewCountDot(greenColor, counts.green, "Green")
        OverviewCountDot(yellowColor, counts.yellow, "Yellow")
        OverviewCountDot(redColor, counts.red, "Red")
        OverviewCountDot(extras.mutedInk.copy(alpha = 0.45f), counts.left, "Left")
      }

      if (reflection.isNotBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "“$reflection”",
          style = MaterialTheme.typography.labelSmall,
          color = extras.mutedInk,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
private fun OverviewCountDot(color: Color, count: Int, label: String) {
  val extras = MaterialTheme.folioExtras
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color)
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = "$count",
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp,
      color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.width(3.dp))
    Text(
      text = label,
      fontSize = 10.5.sp,
      color = extras.mutedInk
    )
  }
}

@Composable
private fun WeeklyOverviewCard(
  goals: List<WeeklyGoalProgress>,
  onSelectSection: (Long) -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val metCount = remember(goals) { goals.count { it.isMet } }
  val avgPercent = remember(goals) {
    if (goals.isEmpty()) 0 else (goals.map { it.fraction.coerceIn(0f, 1f) }.average() * 100).toInt()
  }

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = extras.cardSurface,
    modifier = modifier
      .border(1.dp, extras.hairline, RoundedCornerShape(24.dp))
      .testTag("weekly_goals_card")
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column {
          Text(
            text = "Weekly overview",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "$metCount/${goals.size} goals met",
            style = MaterialTheme.typography.labelSmall,
            color = extras.mutedInk
          )
        }
        Surface(
          shape = CircleShape,
          color = extras.accentSecondary.copy(alpha = 0.16f)
        ) {
          Text(
            text = "$avgPercent%",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = extras.accentSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      goals.forEachIndexed { idx, goal ->
        val barColor = when {
          goal.isMet -> Color(FolioColorDefaults.DONE_GREEN.toInt())
          goal.fraction >= 0.45f -> Color(FolioColorDefaults.LITTLE_AMBER.toInt())
          else -> Color(FolioColorDefaults.MISSED_CORAL.toInt())
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectSection(goal.sectionId) }
            .padding(vertical = 3.dp)
        ) {
          Text(
            text = goal.sectionName,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Box(
            modifier = Modifier
              .width(74.dp)
              .height(6.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceVariant)
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(if (goal.currentValue == 0.0) 0f else goal.fraction.coerceIn(0.06f, 1f))
                .height(6.dp)
                .clip(CircleShape)
                .background(barColor)
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "${formatNumberClean(goal.currentValue)}/${formatNumberClean(goal.targetValue)}",
            style = MaterialTheme.typography.labelSmall,
            color = extras.mutedInk
          )
        }
        if (idx < goals.lastIndex) {
          Spacer(modifier = Modifier.height(1.dp))
        }
      }
    }
  }
}

@Composable
private fun TintedActionPill(
  icon: ImageVector,
  label: String,
  tint: Color,
  bgColor: Color,
  onClick: () -> Unit,
  testTag: String
) {
  Surface(
    shape = CircleShape,
    color = bgColor,
    modifier = Modifier
      .heightIn(min = 48.dp)
      .border(1.dp, tint.copy(alpha = 0.24f), CircleShape)
      .clip(CircleShape)
      .clickable(onClick = onClick)
      .testTag(testTag)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(17.dp)
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
      )
    }
  }
}

/**
 * Clean, rounded 2-column habit card with customizable pastel color,
 * compact overflow menu (color, edit, month, study), visible delete icon,
 * and a single simplified selectable status dropdown menu.
 */
@Composable
private fun HabitGridCard(
  aggregate: SectionAggregate,
  cardColor: Color,
  borderColor: Color,
  accentColor: Color,
  todayEpochDay: Long,
  breakColorArgb: Long,
  onSelectMarker: (Long) -> Unit,
  onClearToday: () -> Unit,
  onOpenColorPicker: () -> Unit,
  onOpenDayMark: () -> Unit,
  onOpenMonthView: () -> Unit,
  onOpenStudyMode: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val cardArgb = cardColor.toArgb().toLong() and 0xFFFFFFFFL
  val ink = contrastInkFor(cardArgb)
  val mutedInk = ink.copy(alpha = 0.72f)
  val selectedMarker = aggregate.markerForDay(todayEpochDay)
  val isBreak = aggregate.isBreakDay(todayEpochDay)
  val (currentStreak, _) = remember(aggregate, todayEpochDay) {
    StreakCalculator.computeStreaks(aggregate, todayEpochDay)
  }

  var showStatusMenu by remember { mutableStateOf(false) }
  var showMoreMenu by remember { mutableStateOf(false) }

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = cardColor,
    modifier = modifier
      .border(1.dp, borderColor, RoundedCornerShape(24.dp))
      .testTag("habit_card_${aggregate.section.id}")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 4.dp, end = 2.dp, top = 6.dp, bottom = 6.dp)
    ) {
      // Top row: icon + category/streak badge + compact overflow menu
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 8.dp)
      ) {
        Icon(
          imageVector = iconForKey(aggregate.section.iconKey),
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = if (currentStreak > 0) "${currentStreak}d streak" else aggregate.section.category,
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (extras.isDark) accentColor.copy(alpha = 0.88f) else mutedInk,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )

        Box {
          IconButton(
            onClick = { showMoreMenu = true },
            modifier = Modifier.testTag("habit_more_button_${aggregate.section.id}")
          ) {
            Icon(
              Icons.Rounded.MoreVert,
              contentDescription = "More options for ${aggregate.section.name}",
              tint = ink.copy(alpha = 0.85f),
              modifier = Modifier.size(18.dp)
            )
          }

          DropdownMenu(
            expanded = showMoreMenu,
            onDismissRequest = { showMoreMenu = false },
            shape = RoundedCornerShape(18.dp)
          ) {
            DropdownMenuItem(
              text = { Text("Month calendar") },
              leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
              onClick = {
                showMoreMenu = false
                onOpenMonthView()
              }
            )
            DropdownMenuItem(
              text = { Text("Change color") },
              leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
              onClick = {
                showMoreMenu = false
                onOpenColorPicker()
              }
            )
            DropdownMenuItem(
              text = { Text("Edit habit") },
              leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
              onClick = {
                showMoreMenu = false
                onEdit()
              }
            )
          }
        }
      }

      // Habit name (tapping opens month calendar)
      Text(
        text = aggregate.section.name,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 20.sp,
        color = ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onOpenMonthView)
          .padding(start = 8.dp, end = 10.dp)
      )

      Spacer(modifier = Modifier.height(8.dp))

      // Bottom row: smooth circular Mark icon + designated Study Timer button + visible delete icon
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        Box {
          val iconBg = when {
            selectedMarker != null -> Color(selectedMarker.colorArgb.toInt())
            isBreak -> Color(breakColorArgb.toInt())
            else -> if (extras.isDark) Color(0xFF151922).copy(alpha = 0.72f) else extras.cardSurface.copy(alpha = 0.92f)
          }
          val iconFg = when {
            selectedMarker != null -> contrastInkFor(selectedMarker.colorArgb)
            isBreak -> contrastInkFor(breakColorArgb)
            else -> if (extras.isDark) accentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
          }
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .clickable { showStatusMenu = true }
              .testTag("habit_status_menu_${aggregate.section.id}")
          ) {
            Surface(
              shape = CircleShape,
              color = iconBg,
              border = BorderStroke(
                width = 1.dp,
                color = if (selectedMarker != null) iconFg.copy(alpha = 0.28f) else accentColor.copy(alpha = if (extras.isDark) 0.40f else 0.16f)
              ),
              modifier = Modifier.size(38.dp)
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                when {
                  selectedMarker != null -> SmileyGlyph(
                    faceStyle = selectedMarker.faceStyleEnum,
                    inkColor = iconFg,
                    modifier = Modifier.size(19.dp)
                  )
                  isBreak -> Icon(
                    Icons.Rounded.Spa,
                    contentDescription = "Break day for ${aggregate.section.name}",
                    tint = iconFg,
                    modifier = Modifier.size(18.dp)
                  )
                  else -> Icon(
                    Icons.Rounded.Mood,
                    contentDescription = "Mark ${aggregate.section.name}",
                    tint = iconFg,
                    modifier = Modifier.size(20.dp)
                  )
                }
              }
            }
          }

          // Simplified selectable menu for this habit's markers
          DropdownMenu(
            expanded = showStatusMenu,
            onDismissRequest = { showStatusMenu = false },
            shape = RoundedCornerShape(18.dp)
          ) {
            aggregate.markers.forEach { marker ->
              val isChosen = selectedMarker?.id == marker.id
              val dotColor = Color(marker.colorArgb.toInt())
              val dotInk = contrastInkFor(marker.colorArgb)
              DropdownMenuItem(
                text = {
                  Text(
                    text = marker.label,
                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                  )
                },
                leadingIcon = {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .size(24.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(dotColor)
                  ) {
                    SmileyGlyph(
                      faceStyle = marker.faceStyleEnum,
                      inkColor = dotInk,
                      modifier = Modifier.size(14.dp)
                    )
                  }
                },
                trailingIcon = if (isChosen) {
                  { Icon(Icons.Rounded.Check, contentDescription = "Selected", modifier = Modifier.size(16.dp)) }
                } else null,
                onClick = {
                  showStatusMenu = false
                  onSelectMarker(marker.id)
                }
              )
            }

            if (aggregate.section.habitTypeEnum != HabitType.YES_NO) {
              HorizontalDivider()
              DropdownMenuItem(
                text = { Text("Log exact amount…") },
                onClick = {
                  showStatusMenu = false
                  onOpenDayMark()
                }
              )
            }

            if (selectedMarker != null) {
              HorizontalDivider()
              DropdownMenuItem(
                text = {
                  Text(
                    text = "Clear today",
                    color = MaterialTheme.colorScheme.error
                  )
                },
                onClick = {
                  showStatusMenu = false
                  onClearToday()
                }
              )
            }
          }
        }

        // Designated Study Timer button — prominent right on the Study card
        if (aggregate.section.isStudySection) {
          val timerBg = if (extras.isDark) accentColor else ink
          val timerFg = if (extras.isDark) contrastInkFor(accentColor.toArgb().toLong() and 0xFFFFFFFFL) else cardColor
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .clickable(onClick = onOpenStudyMode)
              .testTag("study_timer_button_${aggregate.section.id}")
          ) {
            Surface(
              shape = CircleShape,
              color = timerBg,
              modifier = Modifier.size(38.dp)
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                  imageVector = Icons.Rounded.Timer,
                  contentDescription = "Start Study Timer for ${aggregate.section.name}",
                  tint = timerFg,
                  modifier = Modifier.size(19.dp)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Visible delete icon on every habit card
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_section_button_${aggregate.section.id}")
        ) {
          Icon(
            Icons.Rounded.DeleteOutline,
            contentDescription = "Delete ${aggregate.section.name}",
            tint = if (ink.red > 0.5f) Color(0xFFFFB2AC) else Color(0xFF8C2D29),
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }
  }
}
