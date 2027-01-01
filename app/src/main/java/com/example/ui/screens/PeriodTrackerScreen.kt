package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FolioDate
import com.example.data.PeriodCramps
import com.example.data.PeriodFlow
import com.example.data.PeriodLogEntity
import com.example.data.PeriodMood
import com.example.domain.PeriodPrediction
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

/**
 * Optional Period Tracker screen (toggled on/off in Settings, no gender question).
 * Daily logs: flow, cramps, mood, and optional note.
 * Next period prediction is pure average of past cycle start dates (labeled Estimate, no AI).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeriodTrackerScreen(
  todayEpochDay: Long,
  logs: List<PeriodLogEntity>,
  prediction: PeriodPrediction?,
  onSaveLog: (epochDay: Long, flow: PeriodFlow, cramps: PeriodCramps, mood: PeriodMood, note: String) -> Unit,
  onDeleteLog: (epochDay: Long) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val logsByDay = remember(logs) { logs.associateBy { it.epochDay } }
  var selectedDay by remember(todayEpochDay) { mutableLongStateOf(todayEpochDay) }
  val existing = logsByDay[selectedDay]

  var flow by remember(selectedDay, existing) { mutableStateOf(existing?.flowEnum ?: PeriodFlow.NONE) }
  var cramps by remember(selectedDay, existing) { mutableStateOf(existing?.crampsEnum ?: PeriodCramps.NONE) }
  var mood by remember(selectedDay, existing) { mutableStateOf(existing?.moodEnum ?: PeriodMood.CALM) }
  var note by remember(selectedDay, existing) { mutableStateOf(existing?.note ?: "") }

  val coral = Color(0xFFD77C74)

  BackHandler { onBack() }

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
        .widthIn(max = 640.dp)
        .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Spacer(modifier = Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text("Private • On this phone only", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
          RetroDisplayHeading(text = "Period Tracker", fontSize = 26.sp)
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Estimate card (simple average of past cycle start dates, no AI)
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = extras.cardSurface,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, coral.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = coral, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Next period (Estimate)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          if (prediction == null) {
            Text(
              text = "Log flow days to start estimating your next cycle. Estimates average your past cycle start dates — no AI.",
              style = MaterialTheme.typography.bodySmall,
              color = extras.mutedInk
            )
          } else {
            val daysText = when {
              prediction.daysUntilNext > 1 -> "In about ${prediction.daysUntilNext} days"
              prediction.daysUntilNext == 1L -> "Estimated tomorrow"
              prediction.daysUntilNext == 0L -> "Estimated today"
              else -> "${-prediction.daysUntilNext} days past estimate"
            }
            Text(
              text = FolioDate.formatFullDay(prediction.estimatedNextEpochDay),
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 22.sp,
              color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = if (prediction.cyclesUsed > 0) {
                "$daysText • Avg ${prediction.averageCycleDays}-day cycle (${prediction.cyclesUsed} past cycle${if (prediction.cyclesUsed == 1) "" else "s"})"
              } else {
                "$daysText • Using 28-day estimate until 2+ cycles are logged"
              },
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 14-day quick selector strip
      Text("LAST 14 DAYS", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
      ) {
        for (offset in 13 downTo 0) {
          val day = todayEpochDay - offset
          val ymd = FolioDate.fromEpochDay(day)
          val log = logsByDay[day]
          val isSel = day == selectedDay
          val hasFlow = log != null && log.flowEnum != PeriodFlow.NONE
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .width(46.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(
                when {
                  isSel -> extras.accentPrimary.copy(alpha = 0.22f)
                  hasFlow -> coral.copy(alpha = 0.28f)
                  else -> extras.cardSurface
                }
              )
              .border(
                width = if (isSel) 2.dp else 1.dp,
                color = if (isSel) extras.accentPrimary else extras.hairline,
                shape = RoundedCornerShape(12.dp)
              )
              .clickable { selectedDay = day }
              .padding(vertical = 8.dp)
          ) {
            Text(
              text = FolioDate.monthShort(ymd.month).take(3),
              style = MaterialTheme.typography.labelSmall,
              fontSize = 9.sp,
              color = extras.mutedInk
            )
            Text(
              text = ymd.day.toString(),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (hasFlow) coral else Color.Transparent)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Daily Log Editor
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = extras.cardSurface,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.2.dp, extras.hairline, RoundedCornerShape(22.dp))
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = FolioDate.formatFullDay(selectedDay),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            if (existing != null) {
              IconButton(onClick = { onDeleteLog(selectedDay) }) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete day log",
                  tint = MaterialTheme.colorScheme.error
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          Text("FLOW", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PeriodFlow.entries.forEach { f ->
              FilterChip(
                selected = flow == f,
                onClick = { flow = f },
                label = { Text(f.label) },
                modifier = Modifier.heightIn(min = 48.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Text("CRAMPS", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PeriodCramps.entries.forEach { c ->
              FilterChip(
                selected = cramps == c,
                onClick = { cramps = c },
                label = { Text(c.label) },
                modifier = Modifier.heightIn(min = 48.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Text("MOOD", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PeriodMood.entries.forEach { m ->
              FilterChip(
                selected = mood == m,
                onClick = { mood = m },
                label = { Text(m.label) },
                modifier = Modifier.heightIn(min = 48.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 160) note = it },
            label = { Text("Optional note") },
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(14.dp))
          Button(
            onClick = { onSaveLog(selectedDay, flow, cramps, mood, note) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("save_period_log_button")
          ) {
            Text("Save log", fontWeight = FontWeight.Bold)
          }
        }
      }

      // Past cycles list
      if (prediction != null && prediction.pastCycles.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = extras.cardSurface,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, extras.hairline, RoundedCornerShape(22.dp))
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text("PAST CYCLES", style = MaterialTheme.typography.labelSmall, color = extras.accentPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            prediction.pastCycles.take(6).forEach { cycle ->
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 5.dp)
              ) {
                Text(
                  text = FolioDate.formatShortDay(cycle.startEpochDay),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium
                )
                Text(
                  text = buildString {
                    append("${cycle.bleedDays}d flow")
                    cycle.cycleLengthToNext?.let { append(" • ${it}d cycle") }
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = extras.mutedInk
                )
              }
            }
          }
        }
      }
    }
  }
}
