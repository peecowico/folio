package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DarkSurfaceTone
import com.example.data.FolioColorDefaults
import com.example.data.FolioDate
import com.example.data.ThemeMode
import com.example.domain.BreakWithTargets
import com.example.ui.FolioUiState
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.RetroDisplayHeading
import com.example.ui.theme.folioExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: FolioUiState,
  onSaveUsername: (String) -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
  onDarkToneChange: (DarkSurfaceTone) -> Unit,
  onBreakColorChange: (Long) -> Unit,
  onAddBreak: () -> Unit,
  onEditBreak: (BreakWithTargets) -> Unit,
  onDeleteBreak: (Long) -> Unit,
  onExportBackup: () -> Unit,
  onImportBackup: () -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  var usernameInput by remember(uiState.prefs.username) { mutableStateOf(uiState.prefs.username) }
  var showBreakColorPicker by remember { mutableStateOf(false) }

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
          text = "Soft navy or charcoal blue—never pure black.",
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

        // Break Color Picker Row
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
      }

      Spacer(modifier = Modifier.height(14.dp))

      SettingsSectionCard("ABOUT FOLIO") {
        Text(
          text = "Folio • Offline Habit Tracker",
          style = MaterialTheme.typography.titleSmall
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "No servers, no login, no internet required. Local storage only.",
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
      .border(1.5.dp, extras.hairline, RoundedCornerShape(22.dp))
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
