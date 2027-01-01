package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FolioColorDefaults
import com.example.data.FolioDate
import com.example.domain.ColorSplitSummary
import com.example.domain.StreakCalculator
import com.example.ui.FolioUiState
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

/**
 * Year View matrix:
 *  - 12 months across horizontally (Jan..Dec)
 *  - Days 1..31 going down vertically (February stops at 28 or 29; 30-day months stop at 30)
 *  - Each cell colored green / deep green / yellow / red (or rest grey / lavender break)
 *  - Shown per section so the user sees the color split for each subject.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YearViewScreen(
  uiState: FolioUiState,
  onSelectSection: (Long) -> Unit,
  onOpenDayMark: (sectionId: Long, epochDay: Long) -> Unit = { _, _ -> },
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val currentYear = remember(uiState.todayEpochDay) { FolioDate.fromEpochDay(uiState.todayEpochDay).year }
  var selectedYear by remember(currentYear) { mutableIntStateOf(currentYear) }
  val active = uiState.activeSection

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(bottom = 104.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 760.dp)
        .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
      RetroDisplayHeading(text = "Year View", fontSize = 30.sp)
      Spacer(modifier = Modifier.height(6.dp))

      if (active == null) {
        Spacer(modifier = Modifier.height(24.dp))
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = extras.cardSurface,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, extras.hairline, RoundedCornerShape(22.dp))
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text("No sections yet", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "Add a section on Home to see the 12-month × 31-day color matrix.",
              style = MaterialTheme.typography.bodySmall,
              color = extras.mutedInk
            )
          }
        }
        return@Column
      }

      // Per-section switcher chips
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
      ) {
        uiState.sections.forEach { sec ->
          FilterChip(
            selected = sec.section.id == active.section.id,
            onClick = { onSelectSection(sec.section.id) },
            label = { Text(sec.section.name, style = MaterialTheme.typography.labelMedium) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("year_section_chip_${sec.section.id}")
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      val yearStart = FolioDate.toEpochDay(selectedYear, 1, 1)
      val yearEnd = FolioDate.toEpochDay(selectedYear, 12, 31)
      val split = remember(active, selectedYear, uiState.todayEpochDay) {
        StreakCalculator.computeColorSplit(active, yearStart, yearEnd, uiState.todayEpochDay)
      }

      // Year selector + color split card
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = extras.cardSurface,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, extras.hairline, RoundedCornerShape(22.dp))
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            IconButton(onClick = { selectedYear -= 1 }) {
              Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous year")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "$selectedYear • ${active.section.name}",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurface
              )
              val febDays = FolioDate.daysInMonth(selectedYear, 2)
              Text(
                text = "${split.totalLoggedOrBreak} days logged • Feb has $febDays days",
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedInk
              )
            }
            IconButton(onClick = { selectedYear += 1 }) {
              Icon(Icons.Rounded.ChevronRight, contentDescription = "Next year")
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          ColorSplitBar(split = split, breakColorArgb = uiState.prefs.breakColorArgb)
          Spacer(modifier = Modifier.height(10.dp))

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            SplitChip("Deep Green", split.deepGreenDays, split.pct(split.deepGreenDays), Color(FolioColorDefaults.ABOVE_GOAL_GREEN.toInt()))
            SplitChip("Green", split.greenDays, split.pct(split.greenDays), Color(FolioColorDefaults.DONE_GREEN.toInt()))
            SplitChip("Yellow", split.yellowDays, split.pct(split.yellowDays), Color(FolioColorDefaults.LITTLE_AMBER.toInt()))
            SplitChip("Red", split.redDays, split.pct(split.redDays), Color(FolioColorDefaults.MISSED_CORAL.toInt()))
            if (split.restDays > 0) {
              SplitChip("Rest", split.restDays, split.pct(split.restDays), Color(FolioColorDefaults.REST_SLATE.toInt()))
            }
            if (split.breakDays > 0) {
              SplitChip("Break", split.breakDays, split.pct(split.breakDays), Color(uiState.prefs.breakColorArgb.toInt()))
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 12-month horizontal x 31-day vertical grid with sticky day-number column
      val emptyCellColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (extras.isDark) 0.7f else 0.9f)
      val futureCellColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
      val breakColor = Color(uiState.prefs.breakColorArgb.toInt())
      val hScroll = rememberScrollState()
      val cellW = 28.dp
      val cellH = 22.dp
      val cellGap = 3.dp

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = extras.cardSurface,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, extras.hairline, RoundedCornerShape(20.dp))
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text(
            text = "Months across • Days 1–31 down (tap any day to log)",
            style = MaterialTheme.typography.labelSmall,
            color = extras.mutedInk
          )
          Spacer(modifier = Modifier.height(10.dp))

          Row(modifier = Modifier.fillMaxWidth()) {
            // Sticky day-number column (1..31)
            Column(
              verticalArrangement = Arrangement.spacedBy(cellGap),
              modifier = Modifier.width(28.dp)
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .width(28.dp)
                  .height(22.dp)
              ) {
                Text(
                  text = "D",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = extras.mutedInk
                )
              }
              for (day in 1..31) {
                Box(
                  contentAlignment = Alignment.CenterEnd,
                  modifier = Modifier
                    .width(28.dp)
                    .height(cellH)
                    .padding(end = 6.dp)
                ) {
                  Text(
                    text = day.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = extras.mutedInk
                  )
                }
              }
            }

            // Horizontally scrollable 12 months
            Row(
              horizontalArrangement = Arrangement.spacedBy(cellGap),
              modifier = Modifier
                .weight(1f)
                .horizontalScroll(hScroll)
                .testTag("year_matrix_grid")
            ) {
              for (month in 1..12) {
                val daysInMonth = FolioDate.daysInMonth(selectedYear, month)
                Column(
                  verticalArrangement = Arrangement.spacedBy(cellGap),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  // Month header (J F M ... / Jan Feb ...)
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .width(cellW)
                      .height(22.dp)
                  ) {
                    Text(
                      text = FolioDate.monthShort(month).take(3),
                      style = MaterialTheme.typography.labelSmall,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                      textAlign = TextAlign.Center,
                      maxLines = 1
                    )
                  }

                  for (day in 1..31) {
                    if (day > daysInMonth) {
                      // Empty slot for Feb 29/30/31 and 30-day months' 31st
                      Spacer(
                        modifier = Modifier
                          .width(cellW)
                          .height(cellH)
                      )
                    } else {
                      val epochDay = FolioDate.toEpochDay(selectedYear, month, day)
                      val marker = active.markerForDay(epochDay)
                      val isBreak = active.isBreakDay(epochDay)
                      val isToday = epochDay == uiState.todayEpochDay
                      val cellColor = when {
                        marker != null -> Color(marker.colorArgb.toInt())
                        isBreak -> breakColor
                        epochDay > uiState.todayEpochDay -> futureCellColor
                        else -> emptyCellColor
                      }

                      Box(
                        modifier = Modifier
                          .width(cellW)
                          .height(cellH)
                          .clip(RoundedCornerShape(5.dp))
                          .background(cellColor)
                          .then(
                            if (isToday) Modifier.border(
                              2.dp,
                              extras.accentPrimary,
                              RoundedCornerShape(5.dp)
                            ) else Modifier
                          )
                          .clickable { onOpenDayMark(active.section.id, epochDay) }
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ColorSplitBar(
  split: ColorSplitSummary,
  breakColorArgb: Long
) {
  val total = split.totalLoggedOrBreak
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(14.dp)
      .clip(RoundedCornerShape(999.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant)
  ) {
    if (total > 0) {
      Row(modifier = Modifier.fillMaxSize()) {
        if (split.deepGreenDays > 0) {
          Box(
            modifier = Modifier
              .weight(split.deepGreenDays.toFloat())
              .fillMaxSize()
              .background(Color(FolioColorDefaults.ABOVE_GOAL_GREEN.toInt()))
          )
        }
        if (split.greenDays > 0) {
          Box(
            modifier = Modifier
              .weight(split.greenDays.toFloat())
              .fillMaxSize()
              .background(Color(FolioColorDefaults.DONE_GREEN.toInt()))
          )
        }
        if (split.yellowDays > 0) {
          Box(
            modifier = Modifier
              .weight(split.yellowDays.toFloat())
              .fillMaxSize()
              .background(Color(FolioColorDefaults.LITTLE_AMBER.toInt()))
          )
        }
        if (split.redDays > 0) {
          Box(
            modifier = Modifier
              .weight(split.redDays.toFloat())
              .fillMaxSize()
              .background(Color(FolioColorDefaults.MISSED_CORAL.toInt()))
          )
        }
        if (split.restDays > 0) {
          Box(
            modifier = Modifier
              .weight(split.restDays.toFloat())
              .fillMaxSize()
              .background(Color(FolioColorDefaults.REST_SLATE.toInt()))
          )
        }
        if (split.breakDays > 0) {
          Box(
            modifier = Modifier
              .weight(split.breakDays.toFloat())
              .fillMaxSize()
              .background(Color(breakColorArgb.toInt()))
          )
        }
      }
    }
  }
}

@Composable
private fun SplitChip(
  label: String,
  count: Int,
  pct: Int,
  color: Color
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(color.copy(alpha = 0.22f))
      .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
      .padding(horizontal = 8.dp, vertical = 4.dp)
  ) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(RoundedCornerShape(3.dp))
        .background(color)
    )
    Spacer(modifier = Modifier.width(5.dp))
    Text(
      text = "$label $count ($pct%)",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}
