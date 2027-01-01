package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.FolioColorDefaults
import com.example.domain.SectionAggregate
import com.example.study.LaunchableAppInfo
import com.example.study.StudyFocusService
import com.example.study.loadLaunchableApps
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.components.formatNumberClean
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyModeScreen(
  aggregate: SectionAggregate,
  todayEpochDay: Long,
  previousMinutesToday: Int,
  previousSessionsToday: Int,
  allowedPackages: Set<String>,
  onUpdateAllowedPackages: (Set<String>) -> Unit,
  onSaveSession: (durationMinutes: Int, startedAt: Long, endedAt: Long, breaksTaken: Int, openWrapUp: Boolean) -> Unit,
  onShowMinWarning: (String, String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val extras = MaterialTheme.folioExtras

  var isRunning by remember { mutableStateOf(false) }
  var hasStarted by remember { mutableStateOf(false) }
  var startedAtMillis by remember { mutableLongStateOf(0L) }
  var elapsedSeconds by remember { mutableIntStateOf(0) }
  var breakRemainingSeconds by remember { mutableIntStateOf(0) }
  var breaksTaken by remember { mutableIntStateOf(0) }
  var showAppPicker by remember { mutableStateOf(false) }
  var availableApps by remember { mutableStateOf<List<LaunchableAppInfo>>(emptyList()) }

  val isOnBreak = breakRemainingSeconds > 0
  val isFirstSessionToday = previousSessionsToday == 0

  val isMinUnit = aggregate.section.unitLabel.equals("min", ignoreCase = true)
  val targetMinutes = if (isMinUnit) {
    aggregate.section.dailyTarget
  } else {
    aggregate.section.dailyTarget * 60.0
  }.coerceAtLeast(10.0)
  val deepGreenMinutes = targetMinutes + aggregate.section.aboveGoalExtraHours.coerceAtLeast(0.0) * 60.0
  val totalMinutesSoFar = previousMinutesToday + (elapsedSeconds / 60)

  val statusColor = when {
    totalMinutesSoFar >= deepGreenMinutes -> Color(FolioColorDefaults.ABOVE_GOAL_GREEN.toInt())
    totalMinutesSoFar >= targetMinutes -> Color(FolioColorDefaults.DONE_GREEN.toInt())
    else -> Color(FolioColorDefaults.LITTLE_AMBER.toInt())
  }
  val statusLabel = when {
    totalMinutesSoFar >= deepGreenMinutes -> "Deep green • Above goal!"
    totalMinutesSoFar >= targetMinutes -> "Green • Daily target reached"
    else -> "Yellow • Under target"
  }

  BackHandler {
    StudyFocusService.stop(context)
    onBack()
  }

  DisposableEffect(Unit) {
    onDispose {
      StudyFocusService.stop(context)
    }
  }

  LaunchedEffect(isRunning, isOnBreak) {
    while (isRunning || isOnBreak) {
      delay(1000L)
      if (isOnBreak) {
        breakRemainingSeconds = (breakRemainingSeconds - 1).coerceAtLeast(0)
        StudyFocusService.startOrUpdate(
          context = context,
          sectionName = aggregate.section.name,
          elapsedText = formatMmSs(breakRemainingSeconds),
          isBreak = true,
          isStart = false
        )
        if (breakRemainingSeconds == 0) {
          isRunning = true
        }
      } else if (isRunning) {
        elapsedSeconds += 1
        if (elapsedSeconds % 5 == 0) {
          StudyFocusService.startOrUpdate(
            context = context,
            sectionName = aggregate.section.name,
            elapsedText = formatMmSs(elapsedSeconds),
            isBreak = false,
            isStart = false
          )
        }
      }
    }
  }

  LaunchedEffect(showAppPicker) {
    if (showAppPicker && availableApps.isEmpty()) {
      availableApps = loadLaunchableApps(context)
    }
  }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(bottom = 32.dp)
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
        IconButton(
          onClick = {
            StudyFocusService.stop(context)
            onBack()
          }
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Spacer(modifier = Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text("Study Mode", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
          RetroDisplayHeading(text = aggregate.section.name, fontSize = 24.sp)
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Calls always allowed banner
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(Color(FolioColorDefaults.DONE_GREEN.toInt()).copy(alpha = 0.16f))
          .border(1.dp, Color(FolioColorDefaults.DONE_GREEN.toInt()).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp)
      ) {
        Icon(
          Icons.Rounded.Call,
          contentDescription = null,
          tint = Color(FolioColorDefaults.ABOVE_GOAL_GREEN.toInt()),
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Phone calls are always allowed during Study Mode. Pick allowed study apps below.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Main Timer Card (NO manual add-time button!)
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = extras.heroSurface,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(24.dp)
        ) {
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(if (isOnBreak) Color(FolioColorDefaults.DEFAULT_BREAK_LAVENDER.toInt()) else statusColor.copy(alpha = 0.25f))
              .padding(horizontal = 14.dp, vertical = 6.dp)
          ) {
            Text(
              text = if (isOnBreak) "Break paused timer" else statusLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (isOnBreak) Color(0xFF1A1B19) else extras.heroInk
            )
          }

          Spacer(modifier = Modifier.height(18.dp))

          Text(
            text = if (isOnBreak) formatMmSs(breakRemainingSeconds) else formatMmSs(elapsedSeconds),
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 60.sp,
            letterSpacing = (-1.5).sp,
            color = extras.heroInk,
            modifier = Modifier.testTag("study_timer_display")
          )

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (isOnBreak) {
              "Break time left • main timer paused"
            } else if (isFirstSessionToday && elapsedSeconds < 600) {
              "First session minimum: 10 min (${10 - (elapsedSeconds / 60)}m left)"
            } else {
              "Stacked today: ${totalMinutesSoFar}m / ${targetMinutes.toInt()}m target"
            },
            style = MaterialTheme.typography.bodySmall,
            color = extras.heroMuted,
            textAlign = TextAlign.Center
          )

          Spacer(modifier = Modifier.height(16.dp))

          // Progress bar toward Deep Green
          val frac = (totalMinutesSoFar / deepGreenMinutes.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(10.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(extras.heroInk.copy(alpha = 0.16f))
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(frac)
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(statusColor)
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text("Yellow < ${targetMinutes.toInt()}m", style = MaterialTheme.typography.labelSmall, color = extras.heroMuted)
            Text("Green ${targetMinutes.toInt()}m", style = MaterialTheme.typography.labelSmall, color = extras.heroMuted)
            Text("Deep +${formatNumberClean(aggregate.section.aboveGoalExtraHours)}h", style = MaterialTheme.typography.labelSmall, color = extras.heroMuted)
          }

          Spacer(modifier = Modifier.height(22.dp))

          if (!hasStarted) {
            Button(
              onClick = {
                hasStarted = true
                isRunning = true
                startedAtMillis = System.currentTimeMillis()
                StudyFocusService.startOrUpdate(
                  context = context,
                  sectionName = aggregate.section.name,
                  elapsedText = formatMmSs(elapsedSeconds),
                  isBreak = false,
                  isStart = true
                )
              },
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(FolioColorDefaults.DONE_GREEN.toInt()),
                contentColor = Color.White
              ),
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("study_start_button")
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Start Focus Session", fontWeight = FontWeight.Bold)
            }
          } else {
            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              if (isOnBreak) {
                Button(
                  onClick = {
                    breakRemainingSeconds = 0
                    isRunning = true
                  },
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = Color(FolioColorDefaults.DONE_GREEN.toInt()),
                    contentColor = Color.White
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                ) {
                  Text("Resume Study", fontWeight = FontWeight.Bold)
                }
              }

              Button(
                onClick = {
                  val mins = elapsedSeconds / 60
                  if (isFirstSessionToday && mins < 10) {
                    onShowMinWarning(
                      "Keep going a bit longer",
                      "Your first study session of the day needs at least 10 minutes before saving."
                    )
                    return@Button
                  }
                  isRunning = false
                  breakRemainingSeconds = 0
                  StudyFocusService.stop(context)
                  onSaveSession(
                    mins.coerceAtLeast(1),
                    startedAtMillis,
                    System.currentTimeMillis(),
                    breaksTaken,
                    true
                  )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = Color(FolioColorDefaults.MISSED_CORAL.toInt()),
                  contentColor = Color.White
                ),
                modifier = Modifier
                  .weight(1f)
                  .height(50.dp)
                  .testTag("study_finish_button")
              ) {
                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("End & Save", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Break buttons (10, 15, or 30 minutes pause the timer)
      if (hasStarted && !isOnBreak) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = extras.cardSurface,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, extras.hairline, RoundedCornerShape(22.dp))
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Coffee, contentDescription = null, tint = extras.mutedInk, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Take a break (pauses timer)", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              listOf(10, 15, 30).forEach { mins ->
                OutlinedButton(
                  onClick = {
                    isRunning = false
                    breakRemainingSeconds = mins * 60
                    breaksTaken += 1
                    StudyFocusService.startOrUpdate(
                      context = context,
                      sectionName = aggregate.section.name,
                      elapsedText = formatMmSs(breakRemainingSeconds),
                      isBreak = true,
                      isStart = false
                    )
                  },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("study_break_${mins}m")
                ) {
                  Text("${mins}m")
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
      }

      // Allowed apps picker card
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = extras.cardSurface,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.2.dp, extras.hairline, RoundedCornerShape(22.dp))
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Apps, contentDescription = null, tint = extras.accentPrimary, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text("Allowed focus apps", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = if (allowedPackages.isEmpty()) "Calls only selected" else "${allowedPackages.size} apps + Calls allowed",
                  style = MaterialTheme.typography.labelSmall,
                  color = extras.mutedInk
                )
              }
            }
            OutlinedButton(
              onClick = { showAppPicker = true },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("study_pick_apps_button")
            ) {
              Text("Choose")
            }
          }
        }
      }
    }
  }

  if (showAppPicker) {
    Dialog(
      onDismissRequest = { showAppPicker = false },
      properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = extras.cardSurface,
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .heightIn(max = 560.dp)
          .border(1.dp, extras.hairline, RoundedCornerShape(24.dp))
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text("Allowed apps", style = MaterialTheme.typography.headlineSmall)
          Text(
            text = "Phone calls are always allowed.",
            style = MaterialTheme.typography.labelSmall,
            color = extras.mutedInk
          )
          Spacer(modifier = Modifier.height(10.dp))
          LazyColumn(
            modifier = Modifier
              .weight(1f, fill = false)
              .fillMaxWidth()
          ) {
            items(availableApps, key = { it.packageName }) { app ->
              val checked = app.packageName in allowedPackages
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    val next = allowedPackages.toMutableSet()
                    if (checked) next.remove(app.packageName) else next.add(app.packageName)
                    onUpdateAllowedPackages(next)
                  }
                  .padding(vertical = 8.dp)
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = { on ->
                    val next = allowedPackages.toMutableSet()
                    if (on) next.add(app.packageName) else next.remove(app.packageName)
                    onUpdateAllowedPackages(next)
                  }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = app.label,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.weight(1f)
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { showAppPicker = false }, modifier = Modifier.heightIn(min = 48.dp)) {
              Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Done")
            }
          }
        }
      }
    }
  }
}

private fun formatMmSs(totalSeconds: Int): String {
  val h = totalSeconds / 3600
  val m = (totalSeconds % 3600) / 60
  val s = totalSeconds % 60
  return if (h > 0) {
    "%d:%02d:%02d".format(h, m, s)
  } else {
    "%02d:%02d".format(m, s)
  }
}
