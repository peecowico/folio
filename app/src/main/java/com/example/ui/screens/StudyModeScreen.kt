package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.SectionAggregate
import com.example.study.LaunchableAppInfo
import com.example.study.StudyFocusService
import com.example.study.StudySessionController
import com.example.study.StudyUsageGuard
import com.example.study.formatTimerMmSs
import com.example.study.loadLaunchableApps
import com.example.ui.components.BubbleMascot
import com.example.ui.components.BubbleMood
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

private val STUDY_MOTIVATIONAL_TEXTS = listOf(
  "keep going",
  "you got ts",
  "lock in for a bit",
  "stay with it",
  "future you says thanks",
  "small steps count",
  "one page at a time",
  "don't break the flow",
  "quiet focus",
  "you're doing great",
  "almost there",
  "gentle pace, steady mind"
)

/**
 * Quiet, low-glare muted dark palette for Study Mode (soft charcoal instead of harsh black).
 */
private object QuietStudyPalette {
  val bg = Color(0xFF181C1E)
  val surface = Color(0xFF202527)
  val surfaceElevated = Color(0xFF262C2E)
  val hairline = Color(0xFF2E3538)
  val ink = Color(0xFFCBD3CE)
  val muted = Color(0xFF818D87)
  val sage = Color(0xFF82B398)
  val sageFill = Color(0xFF355444)
  val sageOnFill = Color(0xFFDCEBE2)
  val sand = Color(0xFFCFA66B)
  val sandBg = Color(0xFF2A251D)
  val clay = Color(0xFFC47A74)
}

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
  val view = LocalView.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val runtime by StudySessionController.state.collectAsStateWithLifecycle()

  val hasStarted = runtime.isActive &&
    (runtime.sectionId == aggregate.section.id || runtime.sectionId == -1L)
  val elapsedSeconds = if (hasStarted) runtime.elapsedSeconds else 0
  val breakRemainingSeconds = if (hasStarted) runtime.breakRemainingSeconds else 0
  val breaksTaken = if (hasStarted) runtime.breaksTaken else 0
  val isOnBreak = hasStarted && runtime.isOnBreak
  val isBlockedPaused = hasStarted && runtime.isBlockedAppActive

  var softDimEnabled by remember { mutableStateOf(true) }
  var showOptionsSheet by remember { mutableStateOf(false) }
  var showBreakPicker by remember { mutableStateOf(false) }
  var showAppPicker by remember { mutableStateOf(false) }
  var showExitConfirm by remember { mutableStateOf(false) }
  var exitFromUnderMin by remember { mutableStateOf(false) }
  var availableApps by remember { mutableStateOf<List<LaunchableAppInfo>>(emptyList()) }

  var hasUsageAccess by remember { mutableStateOf(StudyUsageGuard.hasUsageAccess(context)) }
  var hasOverlayAccess by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(context) else true
    )
  }
  var hasDndAccess by remember { mutableStateOf(StudyUsageGuard.hasDndAccess(context)) }

  val shuffledQuotes = remember(hasStarted, runtime.startedAtMillis) {
    STUDY_MOTIVATIONAL_TEXTS.shuffled()
  }
  val activeQuote = shuffledQuotes[runtime.currentQuoteIndex % shuffledQuotes.size]

  val isFirstSessionToday = previousSessionsToday == 0
  val isMinUnit = aggregate.section.unitLabel.equals("min", ignoreCase = true)
  val targetMinutes = if (isMinUnit) {
    aggregate.section.dailyTarget
  } else {
    aggregate.section.dailyTarget * 60.0
  }.coerceAtLeast(10.0)
  val totalMinutesSoFar = previousMinutesToday + (elapsedSeconds / 60)
  val progressFrac = (totalMinutesSoFar / targetMinutes.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)

  val missingGuardSetup = !hasUsageAccess || !hasOverlayAccess

  // Refresh permission states when returning from Android Settings
  DisposableEffect(lifecycleOwner) {
    val obs = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasUsageAccess = StudyUsageGuard.hasUsageAccess(context)
        hasOverlayAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
          Settings.canDrawOverlays(context)
        } else true
        hasDndAccess = StudyUsageGuard.hasDndAccess(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
  }

  // Gentle soft screen dimming (not painfully dark) while Study Mode timer is active
  val activity = context as? Activity
  val appIsDark = MaterialTheme.folioExtras.isDark
  LaunchedEffect(hasStarted, softDimEnabled) {
    val window = activity?.window ?: return@LaunchedEffect
    val lp = window.attributes
    lp.screenBrightness = if (hasStarted && softDimEnabled) {
      0.22f
    } else {
      WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }
    window.attributes = lp
    val controller = WindowCompat.getInsetsController(window, view)
    controller.isAppearanceLightStatusBars = false
    controller.isAppearanceLightNavigationBars = false
  }

  // Restore original brightness & system bar icons on dispose (keep background timer alive!)
  DisposableEffect(activity, view, appIsDark) {
    onDispose {
      val window = activity?.window ?: return@onDispose
      val lp = window.attributes
      lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
      window.attributes = lp
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !appIsDark
      controller.isAppearanceLightNavigationBars = !appIsDark
    }
  }

  LaunchedEffect(allowedPackages) {
    if (hasStarted) {
      StudyFocusService.updateAllowedPackages(context, allowedPackages)
    }
  }

  LaunchedEffect(showAppPicker) {
    if (showAppPicker && availableApps.isEmpty()) {
      availableApps = loadLaunchableApps(context)
    }
  }

  val leaveWithoutSaving: () -> Unit = {
    StudyFocusService.stop(context)
    showExitConfirm = false
    exitFromUnderMin = false
    onBack()
  }

  val requestLeave: () -> Unit = {
    if (hasStarted) {
      exitFromUnderMin = false
      showExitConfirm = true
    } else {
      StudyFocusService.stop(context)
      onBack()
    }
  }

  val saveAndFinish: () -> Unit = {
    val mins = (elapsedSeconds / 60).coerceAtLeast(1)
    val startMs = runtime.startedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
    val breaks = breaksTaken
    StudyFocusService.stop(context)
    showExitConfirm = false
    onSaveSession(mins, startMs, System.currentTimeMillis(), breaks, true)
  }

  BackHandler { requestLeave() }

  val statusDotColor = when {
    isBlockedPaused -> QuietStudyPalette.sand
    isOnBreak -> QuietStudyPalette.muted
    hasStarted -> QuietStudyPalette.sage
    else -> QuietStudyPalette.muted.copy(alpha = 0.6f)
  }
  val statusWord = when {
    isBlockedPaused -> "Paused · ${runtime.blockedAppLabel ?: "other app"}"
    isOnBreak -> "Break"
    hasStarted -> "Focusing"
    else -> aggregate.section.name
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .fillMaxSize()
      .background(QuietStudyPalette.bg)
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 560.dp)
        .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
      // Minimal quiet top bar
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        IconButton(onClick = requestLeave, modifier = Modifier.testTag("study_back_button")) {
          Icon(
            Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            tint = QuietStudyPalette.muted
          )
        }
        Spacer(modifier = Modifier.weight(1f))
        TextButton(
          onClick = requestLeave,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("study_leave_button")
        ) {
          Text(
            text = "Leave",
            color = QuietStudyPalette.muted,
            fontWeight = FontWeight.Medium
          )
        }
      }

      // Generous open calm space centering the timer
      Spacer(modifier = Modifier.weight(1f))

      // Quiet status indicator
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Box(
          modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(statusDotColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = statusWord,
          style = MaterialTheme.typography.bodySmall,
          color = if (isBlockedPaused) QuietStudyPalette.sand else QuietStudyPalette.muted
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Serene, uncluttered timer readout
      Text(
        text = if (isOnBreak) formatTimerMmSs(breakRemainingSeconds) else formatTimerMmSs(elapsedSeconds),
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 68.sp,
        letterSpacing = (-2).sp,
        color = if (isBlockedPaused) QuietStudyPalette.sand else QuietStudyPalette.ink,
        modifier = Modifier.testTag("study_timer_display")
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Single small rotating motivational text (or gentle pause note)
      Crossfade(
        targetState = when {
          isBlockedPaused -> "exit ${runtime.blockedAppLabel ?: "that app"} to resume"
          isOnBreak -> "rest your eyes a bit"
          hasStarted -> activeQuote
          else -> "quiet focus mode"
        },
        label = "quiet_study_quote"
      ) { line ->
        Text(
          text = line,
          style = MaterialTheme.typography.bodyMedium,
          color = when {
            isBlockedPaused -> QuietStudyPalette.sand
            hasStarted && !isOnBreak -> QuietStudyPalette.sage
            else -> QuietStudyPalette.muted
          },
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("study_motivational_text")
        )
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Whisper-thin calm progress line (only once started)
      if (hasStarted) {
        Box(
          modifier = Modifier
            .fillMaxWidth(0.62f)
            .height(4.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(QuietStudyPalette.surfaceElevated)
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(progressFrac)
              .height(4.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(if (isBlockedPaused) QuietStudyPalette.sand else QuietStudyPalette.sage)
          )
        }
        Spacer(modifier = Modifier.height(34.dp))
      }

      // Simple primary controls (never more than 2 quiet buttons!)
      if (!hasStarted) {
        Button(
          onClick = {
            StudyFocusService.startSession(
              context = context,
              sectionId = aggregate.section.id,
              sectionName = aggregate.section.name,
              allowedPackages = allowedPackages
            )
          },
          shape = CircleShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = QuietStudyPalette.sageFill,
            contentColor = QuietStudyPalette.sageOnFill
          ),
          modifier = Modifier
            .widthIn(min = 180.dp)
            .height(52.dp)
            .testTag("study_start_button")
        ) {
          Text(
            text = "Start",
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            modifier = Modifier.padding(horizontal = 24.dp)
          )
        }

        if (missingGuardSetup) {
          Spacer(modifier = Modifier.height(14.dp))
          TextButton(
            onClick = { showOptionsSheet = true },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("study_setup_guard_link")
          ) {
            Text(
              text = "Set up app guard",
              style = MaterialTheme.typography.bodySmall,
              color = QuietStudyPalette.muted
            )
          }
        }
      } else {
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (isOnBreak) {
            Button(
              onClick = { StudyFocusService.resumeFromBreak(context) },
              shape = CircleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = QuietStudyPalette.sageFill,
                contentColor = QuietStudyPalette.sageOnFill
              ),
              modifier = Modifier
                .height(48.dp)
                .widthIn(min = 124.dp)
            ) {
              Text("Resume", fontWeight = FontWeight.Medium)
            }
          } else {
            OutlinedButton(
              onClick = { showBreakPicker = true },
              shape = CircleShape,
              border = androidx.compose.foundation.BorderStroke(1.dp, QuietStudyPalette.hairline),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = QuietStudyPalette.surface,
                contentColor = QuietStudyPalette.ink
              ),
              modifier = Modifier
                .height(48.dp)
                .widthIn(min = 112.dp)
                .testTag("study_break_button")
            ) {
              Icon(
                Icons.Rounded.Coffee,
                contentDescription = null,
                tint = QuietStudyPalette.muted,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Break", fontWeight = FontWeight.Medium)
            }
          }

          OutlinedButton(
            onClick = {
              val mins = elapsedSeconds / 60
              if (isFirstSessionToday && mins < 10) {
                exitFromUnderMin = true
                showExitConfirm = true
              } else {
                saveAndFinish()
              }
            },
            shape = CircleShape,
            border = androidx.compose.foundation.BorderStroke(1.dp, QuietStudyPalette.hairline),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = QuietStudyPalette.surface,
              contentColor = QuietStudyPalette.ink
            ),
            modifier = Modifier
              .height(48.dp)
              .widthIn(min = 112.dp)
              .testTag("study_finish_button")
          ) {
            Text("End", fontWeight = FontWeight.Medium)
          }
        }
      }

      Spacer(modifier = Modifier.weight(1.15f))

      // Single unobtrusive bottom row for Options (Apps, Guard, Dim, DND)
      Surface(
        shape = CircleShape,
        color = QuietStudyPalette.surface,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .clip(CircleShape)
          .clickable { showOptionsSheet = true }
          .testTag("study_options_button")
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
          Icon(
            Icons.Rounded.Tune,
            contentDescription = null,
            tint = QuietStudyPalette.muted,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (allowedPackages.isEmpty()) "Options · calls only" else "Options · ${allowedPackages.size} apps allowed",
            style = MaterialTheme.typography.labelMedium,
            color = QuietStudyPalette.muted
          )
          if (missingGuardSetup) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(QuietStudyPalette.sand)
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(14.dp))
    }
  }

  // Compact Break Duration Picker (10 / 15 / 30 min)
  if (showBreakPicker) {
    Dialog(onDismissRequest = { showBreakPicker = false }) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = QuietStudyPalette.surfaceElevated,
        modifier = Modifier.fillMaxWidth(0.88f)
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(20.dp)
        ) {
          Text(
            text = "Take a short break",
            style = MaterialTheme.typography.titleMedium,
            color = QuietStudyPalette.ink
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Timer pauses while you rest",
            style = MaterialTheme.typography.bodySmall,
            color = QuietStudyPalette.muted
          )
          Spacer(modifier = Modifier.height(16.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            listOf(10, 15, 30).forEach { mins ->
              OutlinedButton(
                onClick = {
                  StudyFocusService.startBreak(context, mins)
                  showBreakPicker = false
                },
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, QuietStudyPalette.hairline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = QuietStudyPalette.ink),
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
    }
  }

  // Calm consolidated Options sheet (keeps the main study screen completely clutter-free!)
  if (showOptionsSheet) {
    Dialog(
      onDismissRequest = { showOptionsSheet = false },
      properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = QuietStudyPalette.surfaceElevated,
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .border(1.dp, QuietStudyPalette.hairline, RoundedCornerShape(26.dp))
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = "Study options",
            style = MaterialTheme.typography.titleLarge,
            color = QuietStudyPalette.ink
          )
          Spacer(modifier = Modifier.height(14.dp))

          // Soft screen dim toggle
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(QuietStudyPalette.surface)
              .padding(horizontal = 14.dp, vertical = 10.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                Icons.Rounded.BrightnessLow,
                contentDescription = null,
                tint = QuietStudyPalette.sage,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text("Soft dim", style = MaterialTheme.typography.bodyMedium, color = QuietStudyPalette.ink)
                Text("Gently dims screen while active", style = MaterialTheme.typography.labelSmall, color = QuietStudyPalette.muted)
              }
            }
            Switch(
              checked = softDimEnabled,
              onCheckedChange = { softDimEnabled = it },
              colors = SwitchDefaults.colors(
                checkedThumbColor = QuietStudyPalette.sageOnFill,
                checkedTrackColor = QuietStudyPalette.sageFill
              ),
              modifier = Modifier.testTag("study_dim_toggle")
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          // Allowed apps row
          OptionActionRow(
            icon = Icons.Rounded.Apps,
            title = "Allowed apps",
            subtitle = if (allowedPackages.isEmpty()) "Calls & launchers only" else "${allowedPackages.size} selected · calls & launchers OK",
            actionLabel = "Choose",
            isDone = false,
            onClick = {
              showOptionsSheet = false
              showAppPicker = true
            },
            testTag = "study_pick_apps_button"
          )

          Spacer(modifier = Modifier.height(8.dp))

          // Strict app guard row
          OptionActionRow(
            icon = Icons.Rounded.Shield,
            title = "App guard",
            subtitle = if (hasUsageAccess) "Pauses on non-allowed apps" else "Needs Usage Access",
            actionLabel = if (hasUsageAccess) "On" else "Allow",
            isDone = hasUsageAccess,
            onClick = { StudyUsageGuard.openUsageAccessSettings(context) },
            testTag = "study_usage_access_button"
          )

          Spacer(modifier = Modifier.height(8.dp))

          // Floating warning overlay row
          OptionActionRow(
            icon = Icons.Rounded.Layers,
            title = "Warning banner",
            subtitle = if (hasOverlayAccess) "Shows over distractions" else "Optional overlay",
            actionLabel = if (hasOverlayAccess) "On" else "Allow",
            isDone = hasOverlayAccess,
            onClick = {
              val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
              )
              runCatching { context.startActivity(intent) }
            },
            testTag = "study_overlay_button"
          )

          Spacer(modifier = Modifier.height(8.dp))

          // Quiet alerts (DND)
          OptionActionRow(
            icon = Icons.Rounded.DoNotDisturbOn,
            title = "Quiet alerts",
            subtitle = if (hasDndAccess) "Silences notifications · calls ring" else "Optional Do Not Disturb",
            actionLabel = if (hasDndAccess) "On" else "Allow",
            isDone = hasDndAccess,
            onClick = { StudyUsageGuard.openDndSettings(context) },
            testTag = "study_dnd_button"
          )

          Spacer(modifier = Modifier.height(10.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Rounded.Call,
              contentDescription = null,
              tint = QuietStudyPalette.muted,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Phone calls and all home launchers never pause your timer.",
              style = MaterialTheme.typography.labelSmall,
              color = QuietStudyPalette.muted
            )
          }

          Spacer(modifier = Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            TextButton(
              onClick = { showOptionsSheet = false },
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Text("Done", color = QuietStudyPalette.sage)
            }
          }
        }
      }
    }
  }

  // Easy Exit Dialog — never traps the user behind a single "Okay" button
  if (showExitConfirm) {
    val mins = elapsedSeconds / 60
    val canSave = !isFirstSessionToday || mins >= 10
    Dialog(onDismissRequest = { showExitConfirm = false }) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = QuietStudyPalette.surfaceElevated,
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .testTag("study_exit_dialog")
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(22.dp)
        ) {
          BubbleMascot(
            mood = if (exitFromUnderMin) BubbleMood.WARNING else BubbleMood.REMINDER,
            size = 56.dp,
            wobble = true
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = if (exitFromUnderMin) "Leave before 10 min?" else "Leave Study Mode?",
            style = MaterialTheme.typography.titleLarge,
            color = QuietStudyPalette.ink,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (!canSave) {
              "First session needs 10 minutes to save. Keep going or leave now without saving."
            } else {
              "Save your ${mins.coerceAtLeast(1)}m session or leave without saving?"
            },
            style = MaterialTheme.typography.bodySmall,
            color = QuietStudyPalette.muted,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(18.dp))

          Button(
            onClick = { showExitConfirm = false },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = QuietStudyPalette.sageFill,
              contentColor = QuietStudyPalette.sageOnFill
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("study_keep_going_button")
          ) {
            Text("Keep studying", fontWeight = FontWeight.Medium)
          }

          if (canSave) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
              onClick = saveAndFinish,
              shape = CircleShape,
              border = androidx.compose.foundation.BorderStroke(1.dp, QuietStudyPalette.hairline),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = QuietStudyPalette.ink),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("study_save_and_leave_button")
            ) {
              Text("Save & Leave")
            }
          }

          Spacer(modifier = Modifier.height(6.dp))
          TextButton(
            onClick = leaveWithoutSaving,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("study_leave_without_saving_button")
          ) {
            Text(
              text = "Leave without saving",
              color = QuietStudyPalette.clay,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    }
  }

  // Allowed apps picker dialog
  if (showAppPicker) {
    Dialog(
      onDismissRequest = { showAppPicker = false },
      properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = QuietStudyPalette.surfaceElevated,
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .heightIn(max = 540.dp)
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text(
            "Allowed apps",
            style = MaterialTheme.typography.titleLarge,
            color = QuietStudyPalette.ink
          )
          Text(
            text = "Calls and all launchers are always allowed automatically.",
            style = MaterialTheme.typography.labelSmall,
            color = QuietStudyPalette.muted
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
                  },
                  colors = CheckboxDefaults.colors(
                    checkedColor = QuietStudyPalette.sageFill,
                    uncheckedColor = QuietStudyPalette.muted,
                    checkmarkColor = QuietStudyPalette.sageOnFill
                  )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = app.label,
                  style = MaterialTheme.typography.bodyMedium,
                  color = QuietStudyPalette.ink,
                  modifier = Modifier.weight(1f)
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            TextButton(
              onClick = { showAppPicker = false },
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Icon(Icons.Rounded.Check, contentDescription = null, tint = QuietStudyPalette.sage, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Done", color = QuietStudyPalette.sage)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OptionActionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String,
  isDone: Boolean,
  onClick: () -> Unit,
  testTag: String
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(QuietStudyPalette.surface)
      .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isDone) QuietStudyPalette.sage else QuietStudyPalette.muted,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = QuietStudyPalette.ink)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = QuietStudyPalette.muted)
      }
    }
    TextButton(
      onClick = onClick,
      modifier = Modifier
        .heightIn(min = 48.dp)
        .testTag(testTag)
    ) {
      Text(
        text = actionLabel,
        color = if (isDone) QuietStudyPalette.sage else QuietStudyPalette.sand,
        fontWeight = FontWeight.Medium
      )
    }
  }
}
