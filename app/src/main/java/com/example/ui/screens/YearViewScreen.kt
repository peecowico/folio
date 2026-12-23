package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Spa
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FolioDate
import com.example.domain.SectionAggregate
import com.example.domain.StreakCalculator
import com.example.ui.FolioUiState
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.components.SmileyGlyph
import com.example.ui.components.contrastInkFor
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YearViewScreen(
  uiState: FolioUiState,
  onSelectSection: (Long) -> Unit,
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
        .widthIn(max = 660.dp)
        .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
      RetroDisplayHeading(text = "Year Grid", fontSize = 30.sp)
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
          Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No habits yet", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "Add a section on Home to see all 12 months filled with colored squares.",
              style = MaterialTheme.typography.bodySmall,
              color = extras.mutedInk
            )
          }
        }
        return@Column
      }

      // Section switcher chips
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
            modifier = Modifier.heightIn(min = 48.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Year selector + yearly percentage summary
      val yearStart = FolioDate.toEpochDay(selectedYear, 1, 1)
      val yearEnd = FolioDate.toEpochDay(selectedYear, 12, 31)
      val summary = remember(active, selectedYear, uiState.todayEpochDay) {
        StreakCalculator.computeRangeSummary(active, yearStart, yearEnd, uiState.todayEpochDay)
      }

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
                text = selectedYear.toString(),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontSize = 24.sp
              )
              Text(
                text = "${summary.completionPercent}% green • ${summary.completedDaysCount} logged",
                style = MaterialTheme.typography.labelSmall,
                color = extras.accentSecondary
              )
            }
            IconButton(onClick = { selectedYear += 1 }) {
              Icon(Icons.Rounded.ChevronRight, contentDescription = "Next year")
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            active.markers.forEach { marker ->
              val bg = Color(marker.colorArgb.toInt())
              val fg = contrastInkFor(marker.colorArgb)
              val count = summary.markerCounts[marker.id] ?: 0
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(bg)
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                SmileyGlyph(
                  faceStyle = marker.faceStyleEnum,
                  inkColor = fg,
                  modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "${marker.label} $count",
                  style = MaterialTheme.typography.labelSmall,
                  color = fg
                )
              }
            }
            if (summary.breakDaysCount > 0) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(Color(uiState.prefs.breakColorArgb.toInt()))
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Icon(
                  Icons.Rounded.Spa,
                  contentDescription = null,
                  tint = contrastInkFor(uiState.prefs.breakColorArgb),
                  modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Break ${summary.breakDaysCount}",
                  style = MaterialTheme.typography.labelSmall,
                  color = contrastInkFor(uiState.prefs.breakColorArgb)
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 12-month mini square grids (3 columns x 4 rows)
      val emptyCellColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
      val breakColor = Color(uiState.prefs.breakColorArgb.toInt())

      for (row in 0 until 4) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
        ) {
          for (col in 0 until 3) {
            val month = row * 3 + col + 1
            MiniMonthCard(
              year = selectedYear,
              month = month,
              aggregate = active,
              todayEpochDay = uiState.todayEpochDay,
              emptyCellColor = emptyCellColor,
              breakColor = breakColor,
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MiniMonthCard(
  year: Int,
  month: Int,
  aggregate: SectionAggregate,
  todayEpochDay: Long,
  emptyCellColor: Color,
  breakColor: Color,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val daysInMonth = FolioDate.daysInMonth(year, month)
  val firstDow = FolioDate.dayOfWeek(FolioDate.firstDayOfMonth(year, month))
  val leading = firstDow - 1
  val accentPrimary = extras.accentPrimary

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = extras.cardSurface,
    modifier = modifier.border(1.dp, extras.hairline, RoundedCornerShape(14.dp))
  ) {
    Column(modifier = Modifier.padding(8.dp)) {
      Text(
        text = FolioDate.monthShort(month).uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = extras.mutedInk
      )
      Spacer(modifier = Modifier.height(6.dp))
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(68.dp)
      ) {
        val cols = 7
        val rows = 6
        val gap = 2.dp.toPx()
        val cellW = (size.width - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows
        val side = minOf(cellW, cellH)
        val xPad = (size.width - (side * cols + gap * (cols - 1))) / 2f

        for (d in 1..daysInMonth) {
          val idx = leading + d - 1
          val r = idx / 7
          val c = idx % 7
          val epochDay = FolioDate.toEpochDay(year, month, d)
          val marker = aggregate.markerForDay(epochDay)
          val isBreak = aggregate.isBreakDay(epochDay)
          val color = when {
            marker != null -> Color(marker.colorArgb.toInt())
            isBreak -> breakColor
            epochDay > todayEpochDay -> emptyCellColor.copy(alpha = 0.42f)
            else -> emptyCellColor
          }
          val left = xPad + c * (side + gap)
          val top = r * (side + gap)
          drawRoundRect(
            color = color,
            topLeft = Offset(left, top),
            size = Size(side, side),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
          )
          if (epochDay == todayEpochDay) {
            drawRoundRect(
              color = accentPrimary,
              topLeft = Offset(left - 0.8f, top - 0.8f),
              size = Size(side + 1.6f, side + 1.6f),
              cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
              style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
            )
          }
        }
      }
    }
  }
}
