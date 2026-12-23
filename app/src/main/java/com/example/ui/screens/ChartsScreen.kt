package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChartRange
import com.example.data.FolioDate
import com.example.domain.StreakCalculator
import com.example.ui.FolioUiState
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.components.SmileyMarkerTile
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

@Composable
fun ChartsScreen(
  uiState: FolioUiState,
  onSelectSection: (Long) -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  var range by remember { mutableStateOf(ChartRange.WEEK) }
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
        .widthIn(max = 640.dp)
        .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
      RetroDisplayHeading(text = "Charts", fontSize = 30.sp)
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
            Text("Nothing charted yet", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "Create a section and log a few days to see weekly and monthly progress trends.",
              style = MaterialTheme.typography.bodySmall,
              color = extras.mutedInk
            )
          }
        }
        return@Column
      }

      // Section switcher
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

      Spacer(modifier = Modifier.height(8.dp))

      // Week / Month toggle
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChartRange.entries.forEach { r ->
          FilterChip(
            selected = range == r,
            onClick = { range = r },
            label = { Text("By ${r.label}") },
            modifier = Modifier.heightIn(min = 48.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      val points = remember(active, range, uiState.todayEpochDay) {
        when (range) {
          ChartRange.WEEK -> StreakCalculator.computeWeekChartSeries(active, uiState.todayEpochDay, 8)
          ChartRange.MONTH -> StreakCalculator.computeMonthChartSeries(active, uiState.todayEpochDay, 6)
        }
      }

      val barColor = extras.accentSecondary
      val breakBarColor = Color(uiState.prefs.breakColorArgb.toInt())
      val trackColor = MaterialTheme.colorScheme.surfaceVariant
      val avgPercent = if (points.isEmpty()) 0 else {
        (points.filterNot { it.isBreak }.map { it.completedRatio }.average() * 100).let {
          if (it.isNaN()) 0 else it.toInt()
        }
      }

      // Bar Chart Card
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = extras.cardSurface,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, extras.hairline, RoundedCornerShape(22.dp))
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column {
              Text(
                text = if (range == ChartRange.WEEK) "LAST 8 WEEKS" else "LAST 6 MONTHS",
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedInk
              )
              Text(
                text = active.section.name,
                style = MaterialTheme.typography.headlineSmall
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "$avgPercent%",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontSize = 26.sp,
                color = extras.accentSecondary
              )
              Text(
                text = "AVG",
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedInk
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Canvas bar chart
          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(170.dp)
          ) {
            val n = points.size.coerceAtLeast(1)
            val gap = 12.dp.toPx()
            val barW = ((size.width - gap * (n - 1)) / n).coerceAtLeast(12f)
            val maxH = size.height - 6.dp.toPx()

            // Horizontal guideline at 50% and 100%
            drawLine(
              color = trackColor,
              start = Offset(0f, maxH * 0.5f),
              end = Offset(size.width, maxH * 0.5f),
              strokeWidth = 1.dp.toPx()
            )
            drawLine(
              color = trackColor,
              start = Offset(0f, 0f),
              end = Offset(size.width, 0f),
              strokeWidth = 1.dp.toPx()
            )

            points.forEachIndexed { idx, pt ->
              val left = idx * (barW + gap)
              drawRoundRect(
                color = trackColor.copy(alpha = 0.65f),
                topLeft = Offset(left, 0f),
                size = Size(barW, maxH),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
              )
              if (pt.isBreak) {
                drawRoundRect(
                  color = breakBarColor,
                  topLeft = Offset(left, maxH * 0.35f),
                  size = Size(barW, maxH * 0.65f),
                  cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
              } else if (pt.completedRatio > 0f) {
                val fillH = (maxH * pt.completedRatio).coerceAtLeast(10.dp.toPx())
                drawRoundRect(
                  color = barColor,
                  topLeft = Offset(left, maxH - fillH),
                  size = Size(barW, fillH),
                  cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(6.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            points.forEach { pt ->
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
              ) {
                Text(pt.label, style = MaterialTheme.typography.labelSmall)
                Text(
                  pt.subLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = extras.mutedInk
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Marker Breakdown card
      val todayYmd = FolioDate.fromEpochDay(uiState.todayEpochDay)
      val windowStart = if (range == ChartRange.WEEK) uiState.todayEpochDay - 55 else FolioDate.firstDayOfMonth(
        FolioDate.addMonths(todayYmd.year, todayYmd.month, -5).first,
        FolioDate.addMonths(todayYmd.year, todayYmd.month, -5).second
      )
      val rangeSummary = remember(active, windowStart, uiState.todayEpochDay) {
        StreakCalculator.computeRangeSummary(active, windowStart, uiState.todayEpochDay, uiState.todayEpochDay)
      }
      val totalMarks = rangeSummary.markerCounts.values.sum().coerceAtLeast(1)

      Surface(
        shape = RoundedCornerShape(22.dp),
        color = extras.cardSurface,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, extras.hairline, RoundedCornerShape(22.dp))
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text(
            text = "MARKER BREAKDOWN",
            style = MaterialTheme.typography.labelSmall,
            color = extras.mutedInk
          )
          Spacer(modifier = Modifier.height(12.dp))

          active.markers.forEach { marker ->
            val count = rangeSummary.markerCounts[marker.id] ?: 0
            val fraction = (count.toFloat() / totalMarks.toFloat()).coerceIn(0f, 1f)
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
            ) {
              SmileyMarkerTile(
                colorArgb = marker.colorArgb,
                faceStyle = marker.faceStyleEnum,
                size = 28.dp,
                cornerRadius = 8.dp
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text(marker.label, style = MaterialTheme.typography.labelMedium)
                  Text("$count", style = MaterialTheme.typography.labelMedium, color = extras.mutedInk)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                  if (count > 0) {
                    Box(
                      modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(marker.colorArgb.toInt()))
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
