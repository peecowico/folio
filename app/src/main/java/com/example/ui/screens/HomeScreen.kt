package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FolioColorDefaults
import com.example.data.FolioDate
import com.example.data.FolioTemplates
import com.example.data.HabitType
import com.example.data.ScheduleType
import com.example.data.SectionTemplate
import com.example.domain.SectionAggregate
import com.example.domain.StreakCalculator
import com.example.domain.WeeklyGoalProgress
import com.example.ui.FolioUiState
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.components.RetroWordmark
import com.example.ui.components.SmileyGlyph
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
  onOpenDayMark: (sectionId: Long, epochDay: Long) -> Unit,
  onOpenMonthView: (Long) -> Unit,
  onEditSection: (Long) -> Unit,
  onAddCustomSection: () -> Unit,
  onStartFromTemplate: (SectionTemplate) -> Unit,
  onOpenReorder: () -> Unit,
  onStartQuickFlow: () -> Unit,
  onOpenDailyWrapUp: () -> Unit,
  onOpenStudyMode: (Long) -> Unit,
  onOpenPeriodTracker: () -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val scroll = rememberScrollState()
  val todayYmd = FolioDate.fromEpochDay(uiState.todayEpochDay)

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scroll)
        .padding(bottom = 84.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 640.dp)
          .padding(horizontal = 20.dp, vertical = 14.dp)
      ) {
        // Editorial top header
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.weight(1f)) {
            RetroWordmark(text = "Folio", fontSize = 34.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = uiState.greeting,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = extras.mutedInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("home_greeting_text")
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(CircleShape)
                .background(extras.cardSurface)
                .border(1.dp, extras.hairline, CircleShape)
                .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(extras.accentWarm)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${FolioDate.monthShort(todayYmd.month)} ${todayYmd.day}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            if (uiState.sections.size > 1) {
              Surface(
                shape = CircleShape,
                color = extras.cardSurface,
                modifier = Modifier
                  .border(1.dp, extras.hairline, CircleShape)
                  .testTag("reorder_sections_button")
              ) {
                IconButton(onClick = onOpenReorder) {
                  Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Reorder sections",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (uiState.sections.isEmpty()) {
          EmptyTemplatePicker(
            onSelectTemplate = onStartFromTemplate,
            onCreateCustom = onAddCustomSection
          )
        } else {
          // 1. Weekly Goals progress bars FIRST on the Home screen
          if (uiState.weeklyGoalProgresses.isNotEmpty()) {
            WeeklyGoalsCard(
              goals = uiState.weeklyGoalProgresses,
              onSelectSection = onSelectSection
            )
            Spacer(modifier = Modifier.height(12.dp))
          }

          // Compact Quick-flow / Wrap-up action strip
          val unmarkedCount = uiState.unmarkedTodaySections.size
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Button(
              onClick = if (unmarkedCount > 0) onStartQuickFlow else onOpenDailyWrapUp,
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (unmarkedCount > 0) extras.accentSecondary else extras.cardSurface,
                contentColor = if (unmarkedCount > 0) Color.White else MaterialTheme.colorScheme.onSurface
              ),
              border = if (unmarkedCount > 0) null else BorderStroke(1.dp, extras.hairline),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("quick_flow_button")
            ) {
              Icon(
                imageVector = if (unmarkedCount > 0) Icons.Rounded.Bolt else Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (unmarkedCount > 0) "Quick-flow ($unmarkedCount left)" else "Daily wrap-up",
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }

            if (uiState.prefs.periodTrackerEnabled) {
              OutlinedButton(
                onClick = onOpenPeriodTracker,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("open_period_tracker_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.WaterDrop,
                  contentDescription = "Period tracker",
                  tint = Color(0xFFD77C74),
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Cycle", maxLines = 1)
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // 2. Active habit dark editorial hero card
          val deck = uiState.filteredSections
          val active = uiState.activeSection
          if (active != null && deck.isNotEmpty()) {
            val activeIdx = deck.indexOfFirst { it.section.id == active.section.id }.coerceAtLeast(0)
            val activeAccent = extras.folderTabs[activeIdx % extras.folderTabs.size]
            AnimatedContent(
              targetState = active,
              transitionSpec = {
                (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                  scaleIn(initialScale = 0.97f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
                  .togetherWith(fadeOut(spring(stiffness = Spring.StiffnessMedium)))
              },
              label = "hero_habit_card"
            ) { current ->
              HeroHabitCard(
                aggregate = current,
                accentColor = activeAccent,
                todayEpochDay = uiState.todayEpochDay,
                breakColorArgb = uiState.prefs.breakColorArgb,
                onOpenDayMark = onOpenDayMark,
                onOpenMonthView = onOpenMonthView,
                onEditSection = onEditSection,
                onDeleteSection = { onDeleteSection(current) },
                onOpenStudyMode = { onOpenStudyMode(current.section.id) }
              )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Folder deck section header + count badge
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = "Your sections",
                style = MaterialTheme.typography.headlineSmall
              )
              Text(
                text = "${deck.size} ${if (deck.size == 1) "section" else "sections"}",
                style = MaterialTheme.typography.labelMedium,
                color = extras.mutedInk
              )
            }

            // Category filter pills WITH visible delete button on each custom/active category
            if (uiState.categories.size > 1) {
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
              ) {
                uiState.categories.forEach { cat ->
                  val isSelected = uiState.selectedCategory.equals(cat, ignoreCase = true)
                  val canDelete = cat != "All"
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else extras.cardSurface,
                    border = BorderStroke(
                      1.dp,
                      if (isSelected) extras.accentPrimary else extras.hairline
                    ),
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .clickable { onSelectCategory(cat) }
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.padding(start = 12.dp, end = if (canDelete) 2.dp else 12.dp)
                    ) {
                      Text(
                        text = cat,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                      if (canDelete) {
                        IconButton(
                          onClick = { onDeleteCategory(cat) },
                          modifier = Modifier.testTag("delete_category_$cat")
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete $cat category",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Colorful 2-column tabbed folder grid WITH visible delete icon on each section
            val rows = deck.chunked(2)
            rows.forEachIndexed { rIdx, pair ->
              Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 6.dp)
              ) {
                pair.forEachIndexed { cIdx, item ->
                  val globalIdx = rIdx * 2 + cIdx
                  val folderColor = extras.folderTabs[globalIdx % extras.folderTabs.size]
                  val isSelected = item.section.id == active.section.id
                  val snap = StreakCalculator.buildSnapshot(item, uiState.todayEpochDay)
                  HabitFolderCard(
                    aggregate = item,
                    folderColor = folderColor,
                    isSelected = isSelected,
                    currentStreak = snap.currentStreak,
                    activeBreakName = snap.activeBreakName,
                    onClick = { onSelectSection(item.section.id) },
                    onDelete = { onDeleteSection(item) },
                    modifier = Modifier.weight(1f)
                  )
                }
                if (pair.size == 1) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }

        // Show period tracker shortcut even when user has no habit sections yet
        if (uiState.sections.isEmpty() && uiState.prefs.periodTrackerEnabled) {
          Spacer(modifier = Modifier.height(14.dp))
          OutlinedButton(
            onClick = onOpenPeriodTracker,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.WaterDrop,
              contentDescription = null,
              tint = Color(0xFFD77C74),
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Open Period Tracker")
          }
        }
      }
    }

    FloatingActionButton(
      onClick = onAddCustomSection,
      containerColor = extras.accentPrimary,
      contentColor = Color.White,
      shape = CircleShape,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 20.dp, bottom = 16.dp)
        .testTag("add_section_fab")
    ) {
      Icon(
        imageVector = Icons.Rounded.Add,
        contentDescription = "Add new section",
        modifier = Modifier.size(26.dp)
      )
    }
  }
}

@Composable
private fun WeeklyGoalsCard(
  goals: List<WeeklyGoalProgress>,
  onSelectSection: (Long) -> Unit
) {
  val extras = MaterialTheme.folioExtras
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = extras.cardSurface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.2.dp, extras.hairline, RoundedCornerShape(22.dp))
      .testTag("weekly_goals_card")
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = "Weekly goals",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        val metCount = goals.count { it.isMet }
        Text(
          text = "$metCount/${goals.size} met",
          style = MaterialTheme.typography.labelSmall,
          color = extras.accentSecondary,
          fontWeight = FontWeight.SemiBold
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      goals.forEach { goal ->
        val barColor = when {
          goal.isMet -> Color(FolioColorDefaults.DONE_GREEN.toInt())
          goal.fraction >= 0.45f -> Color(FolioColorDefaults.LITTLE_AMBER.toInt())
          else -> Color(FolioColorDefaults.MISSED_CORAL.toInt())
        }
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onSelectSection(goal.sectionId) }
            .padding(vertical = 5.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = iconForKey(goal.iconKey),
                contentDescription = null,
                tint = extras.mutedInk,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = goal.sectionName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
            Text(
              text = "${formatNumberClean(goal.currentValue)} / ${formatNumberClean(goal.targetValue)} ${goal.unitLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = if (goal.isMet) Color(FolioColorDefaults.ABOVE_GOAL_GREEN.toInt()) else extras.mutedInk
            )
          }
          Spacer(modifier = Modifier.height(5.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(goal.fraction.coerceIn(0.03f, 1f).let { if (goal.currentValue == 0.0) 0f else it })
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(barColor)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HeroHabitCard(
  aggregate: SectionAggregate,
  accentColor: Color,
  todayEpochDay: Long,
  breakColorArgb: Long,
  onOpenDayMark: (Long, Long) -> Unit,
  onOpenMonthView: (Long) -> Unit,
  onEditSection: (Long) -> Unit,
  onDeleteSection: () -> Unit,
  onOpenStudyMode: () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  val snapshot = StreakCalculator.buildSnapshot(aggregate, todayEpochDay)

  Surface(
    shape = RoundedCornerShape(28.dp),
    color = extras.heroSurface,
    tonalElevation = 4.dp,
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accentColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${aggregate.section.category}  •  ${scheduleSummaryText(aggregate)}",
              style = MaterialTheme.typography.labelSmall,
              color = extras.heroMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          RetroDisplayHeading(
            text = aggregate.section.name,
            fontSize = 28.sp,
            color = extras.heroInk
          )
        }

        Row {
          IconButton(
            onClick = { onEditSection(aggregate.section.id) },
            modifier = Modifier.testTag("edit_active_section_button")
          ) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = "Edit section",
              tint = extras.heroMuted
            )
          }
          IconButton(
            onClick = onDeleteSection,
            modifier = Modifier.testTag("delete_active_section_button")
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Delete section",
              tint = Color(0xFFF08A82)
            )
          }
        }
      }

      if (snapshot.activeBreakName != null || snapshot.countdownDaysLeft != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
          snapshot.activeBreakName?.let { breakName ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(CircleShape)
                .background(Color(breakColorArgb.toInt()))
                .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
              Icon(
                imageVector = Icons.Rounded.Spa,
                contentDescription = null,
                tint = contrastInkFor(breakColorArgb),
                modifier = Modifier.size(13.dp)
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "Break: $breakName",
                style = MaterialTheme.typography.labelSmall,
                color = contrastInkFor(breakColorArgb)
              )
            }
          }
          snapshot.countdownDaysLeft?.let { daysLeft ->
            val text = when {
              daysLeft > 1 -> "$daysLeft days left"
              daysLeft == 1L -> "1 day left"
              daysLeft == 0L -> "Today"
              else -> "${-daysLeft}d ago"
            }
            val label = aggregate.section.countdownLabel?.takeIf { it.isNotBlank() }?.let { "$it · $text" } ?: text
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(CircleShape)
                .background(extras.heroInk.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
              Icon(
                imageVector = Icons.Rounded.Flag,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = extras.heroInk
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(extras.heroInk.copy(alpha = 0.08f))
            .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
          Text("Current streak", style = MaterialTheme.typography.labelSmall, color = extras.heroMuted)
          Spacer(modifier = Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = "${snapshot.currentStreak}",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 26.sp,
              color = extras.heroInk
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (snapshot.currentStreak == 1) "day" else "days",
              style = MaterialTheme.typography.bodySmall,
              color = extras.heroMuted,
              modifier = Modifier.padding(bottom = 3.dp)
            )
          }
        }
        Column(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(extras.heroInk.copy(alpha = 0.08f))
            .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
          Text("Best streak", style = MaterialTheme.typography.labelSmall, color = extras.heroMuted)
          Spacer(modifier = Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = "${snapshot.bestStreak}",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 26.sp,
              color = accentColor
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (snapshot.bestStreak == 1) "day" else "days",
              style = MaterialTheme.typography.bodySmall,
              color = extras.heroMuted,
              modifier = Modifier.padding(bottom = 3.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        snapshot.weekDayCells.forEach { cell ->
          val marker = cell.marker
          val cellBg = when {
            marker != null -> Color(marker.colorArgb.toInt())
            cell.isBreakDay -> Color(breakColorArgb.toInt())
            else -> extras.heroInk.copy(alpha = if (cell.isScheduled) 0.12f else 0.05f)
          }
          val borderColor = if (cell.isToday) accentColor else Color.Transparent
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onOpenDayMark(aggregate.section.id, cell.epochDay) }
              .padding(vertical = 4.dp)
              .testTag("week_day_cell_${cell.epochDay}")
          ) {
            Text(
              text = cell.weekdayLetter,
              style = MaterialTheme.typography.labelSmall,
              color = if (cell.isToday) accentColor else extras.heroMuted
            )
            Spacer(modifier = Modifier.height(5.dp))
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cellBg)
                .border(
                  width = if (cell.isToday) 2.2.dp else 0.dp,
                  color = borderColor,
                  shape = RoundedCornerShape(12.dp)
                )
            ) {
              if (marker != null) {
                SmileyGlyph(
                  faceStyle = marker.faceStyleEnum,
                  inkColor = contrastInkFor(marker.colorArgb),
                  modifier = Modifier.size(24.dp)
                )
              } else if (cell.isBreakDay) {
                Icon(
                  imageVector = Icons.Rounded.Spa,
                  contentDescription = "Break day",
                  tint = contrastInkFor(breakColorArgb).copy(alpha = 0.85f),
                  modifier = Modifier.size(16.dp)
                )
              } else {
                Text(
                  text = cell.dayNumber.toString(),
                  style = MaterialTheme.typography.labelMedium,
                  color = extras.heroInk.copy(alpha = if (cell.isFuture) 0.35f else 0.78f)
                )
              }
            }
            if (cell.numericValue != null) {
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = formatNumberClean(cell.numericValue),
                style = MaterialTheme.typography.labelSmall,
                color = extras.heroMuted
              )
            }
          }
        }
      }

      if (snapshot.unlockedMilestones.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          snapshot.unlockedMilestones.sorted().forEach { days ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(CircleShape)
                .background(extras.heroInk.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
              Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = "$days day badge",
                tint = accentColor,
                modifier = Modifier.size(13.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "${days}d",
                style = MaterialTheme.typography.labelSmall,
                color = extras.heroInk
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        OutlinedButton(
          onClick = { onOpenMonthView(aggregate.section.id) },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = extras.heroInk),
          border = BorderStroke(1.dp, extras.heroInk.copy(alpha = 0.25f)),
          contentPadding = PaddingValues(horizontal = 12.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("open_month_view_button")
        ) {
          Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Calendar", maxLines = 1)
        }
        Button(
          onClick = { onOpenDayMark(aggregate.section.id, todayEpochDay) },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = accentColor,
            contentColor = contrastInkFor(accentColor.toArgb().toLong())
          ),
          contentPadding = PaddingValues(horizontal = 12.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("mark_today_button")
        ) {
          Text(
            text = if (aggregate.logsByDay.containsKey(todayEpochDay)) "Edit Today" else "Mark Today",
            fontWeight = FontWeight.Bold,
            maxLines = 1
          )
        }
      }

      // Study Mode button strictly on Study sections
      if (aggregate.section.isStudySection) {
        Spacer(modifier = Modifier.height(10.dp))
        Button(
          onClick = onOpenStudyMode,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(FolioColorDefaults.DONE_GREEN.toInt()),
            contentColor = Color.White
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("start_study_mode_button")
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(6.dp))
          val todayMins = aggregate.studyMinutesOnDay(todayEpochDay)
          Text(
            text = if (todayMins > 0) "Start Study Mode (${todayMins}m today)" else "Start Study Mode",
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

@Composable
private fun HabitFolderCard(
  aggregate: SectionAggregate,
  folderColor: Color,
  isSelected: Boolean,
  currentStreak: Int,
  activeBreakName: String?,
  onClick: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val ink = contrastInkFor(folderColor.toArgb().toLong())

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("folder_tab_${aggregate.section.id}")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.fillMaxWidth()
      ) {
        Box(
          modifier = Modifier
            .width(62.dp)
            .height(12.dp)
            .background(folderColor, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
          modifier = Modifier
            .weight(1f)
            .height(7.dp)
            .padding(end = 14.dp)
            .background(
              color = if (extras.isDark) Color.White.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.85f),
              shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
            )
        )
      }

      Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 108.dp)
          .clip(RoundedCornerShape(topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
          .background(folderColor)
          .then(
            if (isSelected) Modifier.border(
              2.5.dp,
              MaterialTheme.colorScheme.onBackground,
              RoundedCornerShape(topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
            ) else Modifier
          )
          .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .weight(1f)
              .padding(top = 4.dp)
          ) {
            Text(
              text = aggregate.section.name,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
              lineHeight = 19.sp,
              color = ink,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = activeBreakName?.let { "Break · $it" } ?: aggregate.section.category,
              style = MaterialTheme.typography.labelSmall,
              color = ink.copy(alpha = 0.72f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          IconButton(
            onClick = onDelete,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("delete_section_${aggregate.section.id}")
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Delete ${aggregate.section.name}",
              tint = ink.copy(alpha = 0.78f),
              modifier = Modifier.size(18.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier
            .fillMaxWidth()
            .padding(end = 8.dp)
        ) {
          Text(
            text = "$currentStreak day${if (currentStreak == 1) "" else "s"}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = ink
          )
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(ink.copy(alpha = 0.14f))
          ) {
            Icon(
              imageVector = iconForKey(aggregate.section.iconKey),
              contentDescription = null,
              tint = ink,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyTemplatePicker(
  onSelectTemplate: (SectionTemplate) -> Unit,
  onCreateCustom: () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  Column(modifier = Modifier.fillMaxWidth()) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = extras.cardSurface,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, extras.hairline, RoundedCornerShape(26.dp))
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = "Pick a starter section",
          style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Tap any template below to begin tracking. Customize colors, smiley markers, and weekly goals anytime.",
          style = MaterialTheme.typography.bodySmall,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(16.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          FolioTemplates.all.forEachIndexed { index, template ->
            val tabColor = extras.folderTabs[index % extras.folderTabs.size]
            val ink = contrastInkFor(tabColor.toArgb().toLong())
            Column(
              modifier = Modifier
                .fillMaxWidth(0.47f)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onSelectTemplate(template) }
                .testTag("template_card_${template.key}")
            ) {
              Box(
                modifier = Modifier
                  .width(46.dp)
                  .height(9.dp)
                  .background(tabColor, RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
              )
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(tabColor, RoundedCornerShape(topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                  .padding(14.dp)
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.14f))
                ) {
                  Icon(
                    imageVector = iconForKey(template.iconKey),
                    contentDescription = template.name,
                    tint = ink,
                    modifier = Modifier.size(17.dp)
                  )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = template.name,
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 16.sp,
                  color = ink
                )
                Text(
                  text = template.subtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color = ink.copy(alpha = 0.72f)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = onCreateCustom,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("empty_create_custom_button")
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Create Custom Section")
        }
      }
    }
  }
}

private fun scheduleSummaryText(agg: SectionAggregate): String {
  val sec = agg.section
  val sched = when (sec.scheduleTypeEnum) {
    ScheduleType.EVERY_DAY -> "Daily"
    ScheduleType.WEEKDAYS -> {
      val days = (1..7).filter { (sec.weekdaysMask and (1 shl (it - 1))) != 0 }
        .joinToString(" ") { FolioDate.weekdayShort(it).take(2) }
      if (days.isEmpty()) "Custom" else days
    }
    ScheduleType.TIMES_PER_WEEK -> "${sec.timesPerWeekTarget}x / week"
  }
  return if (sec.habitTypeEnum == HabitType.COUNT_DURATION) {
    val unit = sec.unitLabel.ifBlank { "units" }
    "$sched · Goal ${formatNumberClean(sec.dailyTarget)} $unit"
  } else {
    sched
  }
}
