package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.DarkSurfaceTone
import com.example.data.FolioColorDefaults
import com.example.data.FolioDate
import com.example.data.ThemeMode
import com.example.domain.BreakWithTargets
import com.example.health.HealthAvailability
import com.example.health.HealthConnectManager
import com.example.study.StudyUsageGuard
import com.example.ui.FolioUiState
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: FolioUiState,
  onSaveUsername: (String) -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
  onDarkToneChange: (DarkSurfaceTone) -> Unit,
  onBreakColorChange: (Long) -> Unit,
  onPeriodTrackerToggle: (Boolean) -> Unit,
  onOpenPeriodTracker: () -> Unit,
  onHealthAutoSyncToggle: (Boolean) -> Unit,
  onSyncHealthNow: () -> Unit,
  onRemindersToggle: (Boolean) -> Unit,
  onPreview9pmNotification: () -> Unit,
  onPreviewSundayRecap: () -> Unit,
  onAddBreak: () -> Unit,
  onEditBreak: (BreakWithTargets) -> Unit,
  onDeleteBreak: (Long) -> Unit,
  onExportBackup: () -> Unit,
  onImportBackup: () -> Unit,
  onExportCsv: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val extras = MaterialTheme.folioExtras
  var usernameInput by remember(uiState.prefs.username) { mutableStateOf(uiState.prefs.username) }
  var showBreakColorPicker by remember { mutableStateOf(false) }

  var hcGranted by remember { mutableStateOf(false) }
  val hcAvailability = remember { HealthConnectManager.availability(context) }

  var canDrawOverlays by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(context) else true
    )
  }
  var hasUsageAccess by remember { mutableStateOf(StudyUsageGuard.hasUsageAccess(context)) }
  var notifGranted by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    )
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val obs = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        canDrawOverlays = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
          Settings.canDrawOverlays(context)
        } else true
        hasUsageAccess = StudyUsageGuard.hasUsageAccess(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
  }

  val hcLauncher = rememberLauncherForActivityResult(
    contract = HealthConnectManager.permissionContract()
  ) { granted ->
    hcGranted = granted.containsAll(HealthConnectManager.permissions)
    if (hcGranted) onSyncHealthNow()
  }

  val notifLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    notifGranted = granted
  }

  LaunchedEffect(Unit) {
    hcGranted = HealthConnectManager.hasPermissions(context)
  }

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
      RetroDisplayHeading(text = "Settings", fontSize = 30.sp)
      Spacer(modifier = Modifier.height(14.dp))

      // Profile / Greeting Username
      SettingsSectionCard("GREETING & PROFILE") {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          OutlinedTextField(
            value = usernameInput,
            onValueChange = { if (it.length <= 28) usernameInput = it },
            label = { Text("Username") },
            placeholder = { Text("Your name") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("settings_username_input")
          )
          Button(
            onClick = { onSaveUsername(usernameInput) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .height(52.dp)
              .testTag("settings_save_username_button")
          ) {
            Text("Save")
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Preview: \"${FolioDate.greetingForHour(FolioDate.currentHour(), usernameInput)}\"",
          style = MaterialTheme.typography.labelSmall,
          color = extras.mutedInk
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Optional Period Tracker toggle (no gender question)
      SettingsSectionCard("OPTIONAL SECTIONS") {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = Icons.Rounded.WaterDrop,
              contentDescription = null,
              tint = Color(0xFFD77C74),
              modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text("Period tracker", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "Daily flow, cramps, mood & cycle estimate",
                style = MaterialTheme.typography.bodySmall,
                color = extras.mutedInk
              )
            }
          }
          Switch(
            checked = uiState.prefs.periodTrackerEnabled,
            onCheckedChange = onPeriodTrackerToggle,
            modifier = Modifier.testTag("period_tracker_toggle")
          )
        }
        if (uiState.prefs.periodTrackerEnabled) {
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = onOpenPeriodTracker,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
          ) {
            Text("Open Period Tracker")
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Health Connect & Permissions (NO GPS tracking)
      SettingsSectionCard("HEALTH CONNECT & PERMISSIONS") {
        Text(
          text = "Read sleep & steps into habits. Optional Usage Access powers strict Study Mode app guarding. No GPS tracking.",
          style = MaterialTheme.typography.bodySmall,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Health Connect row
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Rounded.Favorite,
              contentDescription = null,
              tint = extras.accentSecondary,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text("Health Connect", style = MaterialTheme.typography.titleSmall)
              Text(
                text = when {
                  hcAvailability == HealthAvailability.NOT_SUPPORTED -> "Needs Android 8.0+"
                  hcAvailability == HealthAvailability.NOT_INSTALLED -> "Install Health Connect"
                  hcGranted -> "Connected (steps & sleep)"
                  else -> "Tap Allow to read steps & sleep"
                },
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedInk
              )
            }
          }
          OutlinedButton(
            onClick = {
              if (hcAvailability == HealthAvailability.AVAILABLE) {
                hcLauncher.launch(HealthConnectManager.permissions)
              } else {
                val uri = Uri.parse("market://details?id=com.google.android.apps.healthdata")
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
              }
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("health_connect_permission_button")
          ) {
            Text(if (hcGranted) "Manage" else "Allow")
          }
        }

        if (hcGranted) {
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text("Auto-sync when Folio opens", style = MaterialTheme.typography.bodySmall)
            Switch(
              checked = uiState.prefs.healthConnectAutoSync,
              onCheckedChange = onHealthAutoSyncToggle
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Button(
            onClick = onSyncHealthNow,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("health_sync_now_button")
          ) {
            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sync Steps & Sleep Now")
          }
        }

        uiState.healthSyncStatus?.let { status ->
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = extras.accentSecondary
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Draw over other apps permission
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Rounded.Layers,
              contentDescription = null,
              tint = extras.accentPrimary,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text("Draw over other apps", style = MaterialTheme.typography.titleSmall)
              Text(
                text = if (canDrawOverlays) "Enabled for Study Mode pill" else "Shows Study Mode focus timer",
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedInk
              )
            }
          }
          OutlinedButton(
            onClick = {
              val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
              )
              runCatching { context.startActivity(intent) }
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("overlay_permission_button")
          ) {
            Text(if (canDrawOverlays) "On" else "Allow")
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Notifications permission
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Rounded.Notifications,
              contentDescription = null,
              tint = extras.accentWarm,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text("Notifications", style = MaterialTheme.typography.titleSmall)
              Text(
                text = if (notifGranted) "Allowed" else "Needed for reminders & Study timer",
                style = MaterialTheme.typography.labelSmall,
                color = extras.mutedInk
              )
            }
          }
          OutlinedButton(
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
            enabled = !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("notifications_permission_button")
          ) {
            Text(if (notifGranted) "On" else "Allow")
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Daily 9 p.m. & 11 p.m. bubble reminders + Sunday weekly recap toggle
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .weight(1f)
              .padding(end = 10.dp)
          ) {
            Text("Daily reminders & Sunday recap", style = MaterialTheme.typography.titleSmall)
            Text(
              text = "9 p.m. & 11 p.m. bubble nudges if unfilled, plus Sunday recap",
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk
            )
          }
          Switch(
            checked = uiState.prefs.remindersEnabled,
            onCheckedChange = onRemindersToggle,
            modifier = Modifier.testTag("reminders_toggle")
          )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          OutlinedButton(
            onClick = {
              if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                onPreview9pmNotification()
              }
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("preview_9pm_button")
          ) {
            Text("Preview 9 p.m.", style = MaterialTheme.typography.labelMedium)
          }
          OutlinedButton(
            onClick = {
              if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
              onPreviewSundayRecap()
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("preview_sunday_button")
          ) {
            Text("Preview Sunday", style = MaterialTheme.typography.labelMedium)
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Strict Study Mode app guard (Usage Access)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .weight(1f)
              .padding(end = 10.dp)
          ) {
            Text("Strict Study Mode guard", style = MaterialTheme.typography.titleSmall)
            Text(
              text = if (hasUsageAccess) "On • pauses timer on non-allowed apps" else "Usage Access needed to pause on distractions",
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk
            )
          }
          OutlinedButton(
            onClick = { StudyUsageGuard.openUsageAccessSettings(context) },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("settings_usage_access_button")
          ) {
            Text(if (hasUsageAccess) "On" else "Allow")
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Adjustable Light / Dark Theme
      SettingsSectionCard("APPEARANCE") {
        Text("THEME MODE", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ThemeMode.entries.forEach { mode ->
            FilterChip(
              selected = uiState.prefs.themeMode == mode,
              onClick = { onThemeModeChange(mode) },
              label = { Text(mode.label) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("theme_mode_${mode.name.lowercase()}")
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("DARK SURFACE TONE", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "High-contrast soft navy or charcoal blue—never pure black.",
          style = MaterialTheme.typography.bodySmall,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          DarkSurfaceTone.entries.forEach { tone ->
            FilterChip(
              selected = uiState.prefs.darkSurfaceTone == tone,
              onClick = { onDarkToneChange(tone) },
              label = { Text(tone.label) },
              modifier = Modifier.heightIn(min = 48.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Breaks Manager + Customizable Break Color
      SettingsSectionCard("BREAKS & PAUSES") {
        Text(
          text = "Schedule named breaks like \"Exam season\". Break days never break your streak.",
          style = MaterialTheme.typography.bodySmall,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable { showBreakColorPicker = true }
            .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(Color(uiState.prefs.breakColorArgb.toInt()))
              .border(1.5.dp, extras.hairline, CircleShape)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("Break Color", style = MaterialTheme.typography.titleSmall)
            Text(
              "Shown on calendar & year grids",
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk
            )
          }
          Text(
            text = "Change",
            style = MaterialTheme.typography.labelMedium,
            color = extras.accentPrimary
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (uiState.breaks.isEmpty()) {
          Text(
            text = "No breaks scheduled.",
            style = MaterialTheme.typography.bodySmall,
            color = extras.mutedInk
          )
        } else {
          uiState.breaks.forEach { b ->
            val scopeText = if (b.period.appliesToAll) "All sections"
            else "${b.targetSectionIds.size} selected"
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(uiState.prefs.breakColorArgb.toInt()).copy(alpha = 0.25f))
                .border(1.dp, extras.hairline, RoundedCornerShape(14.dp))
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(b.period.name, style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "${FolioDate.formatShortDay(b.period.startEpochDay)} – ${FolioDate.formatShortDay(b.period.endEpochDay)} • $scopeText",
                  style = MaterialTheme.typography.labelSmall,
                  color = extras.mutedInk
                )
              }
              IconButton(onClick = { onEditBreak(b) }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit break", modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = { onDeleteBreak(b.period.id) }) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete break",
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
          onClick = onAddBreak,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("add_break_button")
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add Break")
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Local Backup & Restore
      SettingsSectionCard("BACKUP & RESTORE") {
        Text(
          text = "All data stays strictly on your phone. Export a JSON file anytime to save or move your habits.",
          style = MaterialTheme.typography.bodySmall,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          Button(
            onClick = onExportBackup,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("export_backup_button")
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Backup")
          }
          OutlinedButton(
            onClick = onImportBackup,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("import_backup_button")
          ) {
            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Restore")
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
          onClick = onExportCsv,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("export_csv_button")
        ) {
          Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Export CSV spreadsheet")
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      SettingsSectionCard("ABOUT FOLIO") {
        Text(
          text = buildAnnotatedString {
            withStyle(
              SpanStyle(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
              )
            ) {
              append("Folio ")
            }
            withStyle(
              SpanStyle(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = extras.mutedInk
              )
            ) {
              append("by ")
            }
            withStyle(
              SpanStyle(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = extras.mutedInk
              )
            ) {
              append("Pico")
            }
          }
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "offline habit tracker, no service, no login, no internet required, local storage only.",
          style = MaterialTheme.typography.bodySmall,
          color = extras.mutedInk
        )
      }
    }
  }

  if (showBreakColorPicker) {
    ColorPickerDialog(
      title = "Break Color",
      initialColorArgb = uiState.prefs.breakColorArgb,
      palette = FolioColorDefaults.breakPalette,
      onDismiss = { showBreakColorPicker = false },
      onSelect = {
        onBreakColorChange(it)
        showBreakColorPicker = false
      }
    )
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = extras.cardSurface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, extras.hairline, RoundedCornerShape(22.dp))
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = extras.accentPrimary
      )
      Spacer(modifier = Modifier.height(10.dp))
      content()
    }
  }
}
