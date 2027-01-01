package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FolioColorDefaults
import com.example.data.FolioDate
import com.example.domain.StreakCalculator
import com.example.ui.FolioUiState
import com.example.ui.components.BubbleMascot
import com.example.ui.components.BubbleMood
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.components.SmileyMarkerTile
import com.example.ui.components.formatNumberClean
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

@Composable
fun DailyWrapUpScreen(
  uiState: FolioUiState,
  onSaveReflection: (String) -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val markedToday = uiState.sections.filter { it.logsByDay.containsKey(uiState.todayEpochDay) }
  val totalSections = uiState.sections.size
  val studyMins = uiState.todayStudyMinutesTotal
  var reflection by remember(uiState.todayEpochDay, uiState.todayReflection) {
    mutableStateOf(uiState.todayReflection)
  }

  BackHandler {
    onSaveReflection(reflection)
    onDone()
  }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 20.dp)
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
    ) {
      Spacer(modifier = Modifier.height(12.dp))
      BubbleMascot(mood = BubbleMood.CELEBRATE, size = 78.dp, wobble = false)
      Spacer(modifier = Modifier.height(12.dp))
      RetroDisplayHeading(text = "Daily Wrap-Up", fontSize = 30.sp)
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = FolioDate.formatFullDay(uiState.todayEpochDay),
        style = MaterialTheme.typography.labelMedium,
        color = extras.mutedInk
      )
      Spacer(modifier = Modifier.height(18.dp))

      // Summary stats row
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = extras.cardSurface,
          modifier = Modifier
            .weight(1f)
            .border(1.2.dp, extras.hairline, RoundedCornerShape(20.dp))
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(16.dp)
          ) {
            Text("Logged today", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "${markedToday.size}/$totalSections",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 28.sp,
              color = extras.accentSecondary
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = extras.cardSurface,
          modifier = Modifier
            .weight(1f)
            .border(1.2.dp, extras.hairline, RoundedCornerShape(20.dp))
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(16.dp)
          ) {
            Text("Study time", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = if (studyMins >= 60) "${studyMins / 60}h ${studyMins % 60}m" else "${studyMins}m",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 28.sp,
              color = extras.accentPrimary
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Today's logged habits list
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = extras.cardSurface,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.2.dp, extras.hairline, RoundedCornerShape(22.dp))
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "Today's check-in",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(10.dp))
          if (uiState.sections.isEmpty()) {
            Text(
              text = "No habits yet.",
              style = MaterialTheme.typography.bodySmall,
              color = extras.mutedInk
            )
          } else {
            uiState.sections.forEach { agg ->
              val marker = agg.markerForDay(uiState.todayEpochDay)
              val (streak, _) = StreakCalculator.computeStreaks(agg, uiState.todayEpochDay)
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 6.dp)
              ) {
                if (marker != null) {
                  SmileyMarkerTile(
                    colorArgb = marker.colorArgb,
                    faceStyle = marker.faceStyleEnum,
                    size = 36.dp,
                    cornerRadius = 10.dp
                  )
                } else {
                  Box(
                    modifier = Modifier
                      .size(36.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(MaterialTheme.colorScheme.surfaceVariant)
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(agg.section.name, style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = marker?.label ?: "Not marked yet",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.mutedInk
                  )
                }
                Text(
                  text = "${streak}d streak",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (marker != null) extras.accentSecondary else extras.mutedInk
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Weekly goal snapshot
      if (uiState.weeklyGoalProgresses.isNotEmpty()) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = extras.cardSurface,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, extras.hairline, RoundedCornerShape(22.dp))
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "Weekly goals snapshot",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            uiState.weeklyGoalProgresses.forEach { goal ->
              val barColor = when {
                goal.isMet -> Color(FolioColorDefaults.DONE_GREEN.toInt())
                goal.fraction >= 0.45f -> Color(FolioColorDefaults.LITTLE_AMBER.toInt())
                else -> Color(FolioColorDefaults.MISSED_CORAL.toInt())
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(goal.sectionName, style = MaterialTheme.typography.labelMedium)
                Text(
                  text = "${formatNumberClean(goal.currentValue)} / ${formatNumberClean(goal.targetValue)} ${goal.unitLabel}",
                  style = MaterialTheme.typography.labelSmall,
                  color = extras.mutedInk
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(7.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth(if (goal.currentValue == 0.0) 0f else goal.fraction.coerceIn(0.03f, 1f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      OutlinedTextField(
        value = reflection,
        onValueChange = { if (it.length <= 160) reflection = it },
        label = { Text("One line about today") },
        placeholder = { Text("How did today go?") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("wrap_up_reflection_input")
      )

      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = "Nice work checking in with yourself today.",
        style = MaterialTheme.typography.bodySmall,
        color = extras.mutedInk,
        textAlign = TextAlign.Center
      )
      Spacer(modifier = Modifier.height(14.dp))
      Button(
        onClick = {
          onSaveReflection(reflection)
          onDone()
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("wrap_up_done_button")
      ) {
        Text("Done", fontWeight = FontWeight.Bold)
      }
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
