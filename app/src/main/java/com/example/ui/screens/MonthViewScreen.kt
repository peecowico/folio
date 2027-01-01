package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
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
import com.example.data.FolioDate
import com.example.domain.SectionAggregate
import com.example.domain.StreakCalculator
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.components.SmileyGlyph
import com.example.ui.components.contrastInkFor
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthViewScreen(
  aggregate: SectionAggregate,
  todayEpochDay: Long,
  breakColorArgb: Long,
  onBack: () -> Unit,
  onDayClick: (Long) -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onOpenStudyMode: ((Long) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)
  val extras = MaterialTheme.folioExtras
  val todayYmd = remember(todayEpochDay) { FolioDate.fromEpochDay(todayEpochDay) }
  var monthOffset by remember { mutableIntStateOf(0) }
  val (year, month) = remember(todayYmd, monthOffset) {
    FolioDate.addMonths(todayYmd.year, todayYmd.month, monthOffset)
  }

  val startDay = FolioDate.firstDayOfMonth(year, month)
  val endDay = FolioDate.lastDayOfMonth(year, month)
  val daysInMonth = FolioDate.daysInMonth(year, month)
  val firstDow = FolioDate.dayOfWeek(startDay) // 1 = Mon .. 7 = Sun
  val leadingBlanks = firstDow - 1

  val summary = remember(aggregate, startDay, endDay, todayEpochDay) {
    StreakCalculator.computeRangeSummary(aggregate, startDay, endDay, todayEpochDay)
  }

  val overlappingBreaks = remember(aggregate, startDay, endDay) {
    aggregate.breaks.filter { b ->
      b.appliesTo(aggregate.section.id) &&
        b.period.startEpochDay <= endDay &&
        b.period.endEpochDay >= startDay
    }.map { it.period }
  }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(bottom = 36.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 620.dp)
        .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
      // Top bar
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("month_back_button")) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Go back")
        }
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onEdit, modifier = Modifier.testTag("month_edit_button")) {
          Icon(Icons.Rounded.Edit, contentDescription = "Edit section")
        }
        IconButton(onClick = onDelete, modifier = Modifier.testTag("month_delete_button")) {
          Icon(
            Icons.Rounded.DeleteOutline,
            contentDescription = "Delete section",
            tint = MaterialTheme.colorScheme.error
          )
        }
      }

      Column(modifier = Modifier.padding(horizontal = 6.dp)) {
        RetroDisplayHeading(text = aggregate.section.name, fontSize = 28.sp)

        if (aggregate.section.isStudySection && onOpenStudyMode != null) {
          val todayMins = aggregate.studyMinutesOnDay(todayEpochDay)
          val timeBadge = if (todayMins > 0) {
            val formatted = if (todayMins >= 60) "${todayMins / 60}h ${todayMins % 60}m" else "${todayMins}m"
            "  ·  $formatted today"
          } else ""
          Spacer(modifier = Modifier.height(12.dp))
          Button(
            onClick = { onOpenStudyMode(aggregate.section.id) },
            shape = CircleShape,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("month_start_study_timer_button")
          ) {
            Icon(
              imageVector = Icons.Rounded.Timer,
              contentDescription = null,
              modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Start Study Timer$timeBadge",
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Calendar Card
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = extras.cardSurface,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, extras.hairline, RoundedCornerShape(22.dp))
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth()
            ) {
              IconButton(
                onClick = { monthOffset -= 1 },
                modifier = Modifier.testTag("prev_month_button")
              ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
              }
              Text(
                text = "${FolioDate.monthName(month)} $year",
                style = MaterialTheme.typography.titleMedium
              )
              IconButton(
                onClick = { monthOffset += 1 },
                modifier = Modifier.testTag("next_month_button")
              ) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
              }
            }

            if (overlappingBreaks.isNotEmpty()) {
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color(breakColorArgb.toInt()).copy(alpha = 0.45f))
                  .padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Icon(
                  imageVector = Icons.Rounded.Spa,
                  contentDescription = null,
                  tint = contrastInkFor(breakColorArgb),
                  modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Break: ${overlappingBreaks.joinToString { it.name }}",
                  style = MaterialTheme.typography.labelSmall,
                  color = contrastInkFor(breakColorArgb)
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Tap any day to log or change its color",
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Weekday header row
            Row(modifier = Modifier.fillMaxWidth()) {
              (1..7).forEach { dow ->
                Text(
                  text = FolioDate.weekdayLetter(dow),
                  style = MaterialTheme.typography.labelSmall,
                  color = extras.mutedInk,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.weight(1f)
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))

            val totalCells = leadingBlanks + daysInMonth
            val rows = (totalCells + 6) / 7
            for (r in 0 until rows) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 2.5.dp)
              ) {
                for (c in 0 until 7) {
                  val cellIndex = r * 7 + c
                  val dayNum = cellIndex - leadingBlanks + 1
                  if (dayNum < 1 || dayNum > daysInMonth) {
                    Spacer(modifier = Modifier.weight(1f))
                  } else {
                    val epochDay = FolioDate.toEpochDay(year, month, dayNum)
                    val marker = aggregate.markerForDay(epochDay)
                    val isBreak = aggregate.isBreakDay(epochDay)
                    val isToday = epochDay == todayEpochDay
                    val isScheduled = StreakCalculator.isScheduledOnDay(aggregate.section, epochDay)
                    val bg = when {
                      marker != null -> Color(marker.colorArgb.toInt())
                      isBreak -> Color(breakColorArgb.toInt())
                      else -> MaterialTheme.colorScheme.surfaceVariant.copy(
                        alpha = if (isScheduled) 0.72f else 0.30f
                      )
                    }
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .border(
                          width = if (isToday) 2.2.dp else 0.8.dp,
                          color = if (isToday) extras.accentPrimary else extras.hairline.copy(alpha = 0.7f),
                          shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onDayClick(epochDay) }
                        .testTag("month_day_$dayNum")
                    ) {
                      Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (marker != null) {
                          SmileyGlyph(
                            faceStyle = marker.faceStyleEnum,
                            inkColor = contrastInkFor(marker.colorArgb),
                            modifier = Modifier.size(18.dp)
                          )
                          Text(
                            text = dayNum.toString(),
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            color = contrastInkFor(marker.colorArgb).copy(alpha = 0.85f)
                          )
                        } else {
                          Text(
                            text = dayNum.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isBreak) contrastInkFor(breakColorArgb)
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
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

        Spacer(modifier = Modifier.height(16.dp))

        // Summary stats card
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = extras.cardSurface,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, extras.hairline, RoundedCornerShape(22.dp))
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "MONTH SUMMARY",
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              MiniStat(
                label = "GREEN %",
                value = "${summary.completionPercent}%",
                color = extras.accentSecondary,
                modifier = Modifier.weight(1f)
              )
              MiniStat(
                label = "CURRENT",
                value = "${summary.currentStreak}d",
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
              )
              MiniStat(
                label = "BEST",
                value = "${summary.bestStreak}d",
                color = extras.accentPrimary,
                modifier = Modifier.weight(1f)
              )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = "MARKER COUNTS",
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              aggregate.markers.forEach { marker ->
                val count = summary.markerCounts[marker.id] ?: 0
                val bg = Color(marker.colorArgb.toInt())
                val fg = contrastInkFor(marker.colorArgb)
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                  SmileyGlyph(
                    faceStyle = marker.faceStyleEnum,
                    inkColor = fg,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "${marker.label}: $count",
                    style = MaterialTheme.typography.labelSmall,
                    color = fg
                  )
                }
              }

              if (summary.breakDaysCount > 0) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(breakColorArgb.toInt()))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = null,
                    tint = contrastInkFor(breakColorArgb),
                    modifier = Modifier.size(14.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Break: ${summary.breakDaysCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = contrastInkFor(breakColorArgb)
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

@Composable
private fun MiniStat(
  label: String,
  value: String,
  color: Color,
  modifier: Modifier = Modifier
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
      .padding(vertical = 12.dp, horizontal = 8.dp)
  ) {
    Text(
      text = value,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
      fontSize = 22.sp,
      color = color
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.folioExtras.mutedInk
    )
  }
}
