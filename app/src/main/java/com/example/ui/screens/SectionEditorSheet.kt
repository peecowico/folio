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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BuiltInRole
import com.example.data.FolioColorDefaults
import com.example.data.FolioDate
import com.example.data.FolioTemplates
import com.example.data.HabitSectionEntity
import com.example.data.HabitType
import com.example.data.MarkerDraft
import com.example.data.MarkerFaceStyle
import com.example.data.ScheduleType
import com.example.data.SectionTemplate
import com.example.data.StreakEffect
import com.example.data.WeeklyGoalType
import com.example.domain.SectionAggregate
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.SmileyGlyph
import com.example.ui.components.SmileyMarkerTile
import com.example.ui.components.contrastInkFor
import com.example.ui.components.formatNumberClean
import com.example.ui.components.iconForKey
import com.example.ui.theme.folioExtras

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SectionEditorDialog(
  existing: SectionAggregate?,
  template: SectionTemplate?,
  onDismiss: () -> Unit,
  onSave: (HabitSectionEntity, List<MarkerDraft>) -> Unit,
  onDelete: (() -> Unit)? = null,
  onValidationError: (String, String) -> Unit
) {
  val extras = MaterialTheme.folioExtras
  val isEditing = existing != null

  var name by remember { mutableStateOf(existing?.section?.name ?: template?.name ?: "") }
  var iconKey by remember { mutableStateOf(existing?.section?.iconKey ?: template?.iconKey ?: "menu_book") }
  var folderColorArgb by remember { mutableStateOf(existing?.section?.folderColorArgb ?: -1L) }
  var category by remember { mutableStateOf(existing?.section?.category ?: template?.category ?: "Life") }
  var habitType by remember {
    mutableStateOf(existing?.section?.habitTypeEnum ?: template?.habitType ?: HabitType.YES_NO)
  }
  var unitLabel by remember { mutableStateOf(existing?.section?.unitLabel ?: template?.unitLabel ?: "") }
  var dailyTargetText by remember {
    mutableStateOf(formatNumberClean(existing?.section?.dailyTarget ?: template?.dailyTarget ?: 1.0))
  }
  var aboveGoalText by remember {
    mutableStateOf(
      (existing?.section?.aboveGoalTarget ?: template?.aboveGoalTarget)?.let { formatNumberClean(it) } ?: ""
    )
  }
  var littleText by remember {
    mutableStateOf(formatNumberClean(existing?.section?.littleThreshold ?: template?.littleThreshold ?: 0.5))
  }
  var scheduleType by remember {
    mutableStateOf(existing?.section?.scheduleTypeEnum ?: template?.scheduleType ?: ScheduleType.EVERY_DAY)
  }
  var weekdaysMask by remember {
    mutableIntStateOf(existing?.section?.weekdaysMask ?: template?.weekdaysMask ?: 0b1111111)
  }
  var timesPerWeek by remember {
    mutableIntStateOf(existing?.section?.timesPerWeekTarget ?: template?.timesPerWeekTarget ?: 4)
  }
  var countdownEpochDay by remember { mutableStateOf(existing?.section?.countdownDateEpochDay) }
  var countdownLabel by remember { mutableStateOf(existing?.section?.countdownLabel ?: "") }
  var weeklyGoalType by remember {
    mutableStateOf(existing?.section?.weeklyGoalTypeEnum ?: template?.weeklyGoalType ?: WeeklyGoalType.DAYS)
  }
  var weeklyGoalTargetText by remember {
    mutableStateOf(formatNumberClean(existing?.section?.weeklyGoalTarget ?: template?.weeklyGoalTarget ?: 5.0))
  }
  var aboveGoalExtraHoursText by remember {
    mutableStateOf(formatNumberClean(existing?.section?.aboveGoalExtraHours ?: template?.aboveGoalExtraHours ?: 1.0))
  }
  val isStudyLike = category.equals("Study", ignoreCase = true) ||
    name.equals("Study", ignoreCase = true) ||
    name.equals("Studies", ignoreCase = true)

  val markers = remember {
    mutableStateListOf<MarkerDraft>().apply {
      if (existing != null) {
        addAll(
          existing.markers.map {
            MarkerDraft(
              id = it.id,
              label = it.label,
              colorArgb = it.colorArgb,
              faceStyle = it.faceStyleEnum,
              streakEffect = it.streakEffectEnum,
              builtInRole = it.roleEnum,
              minNumericValue = it.minNumericValue
            )
          }
        )
      } else {
        addAll(
          FolioTemplates.defaultMarkerDrafts(
            habitType = template?.habitType ?: HabitType.YES_NO,
            dailyTarget = template?.dailyTarget ?: 1.0,
            aboveGoalTarget = template?.aboveGoalTarget,
            littleThreshold = template?.littleThreshold ?: 0.5
          )
        )
      }
    }
  }

  var showCountdownPicker by remember { mutableStateOf(false) }
  var editingMarkerIndex by remember { mutableStateOf<Int?>(null) }
  var showAddCustomMarker by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      color = extras.paperBg,
      modifier = Modifier.fillMaxSize()
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
      ) {
        // Header bar
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .background(extras.cardSurface)
            .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Close editor")
          }
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (isEditing) "Edit Section" else "New Section",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f)
          )
          if (isEditing && onDelete != null) {
            IconButton(
              onClick = onDelete,
              modifier = Modifier.testTag("editor_delete_section_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete section",
                tint = MaterialTheme.colorScheme.error
              )
            }
          }
          Button(
            onClick = {
              val cleanName = name.trim()
              if (cleanName.isEmpty()) {
                onValidationError("Missing name", "Please give your section a short name before saving.")
                return@Button
              }
              val target = dailyTargetText.toDoubleOrNull() ?: 1.0
              val little = littleText.toDoubleOrNull() ?: 0.5
              val above = aboveGoalText.toDoubleOrNull()
              if (habitType == HabitType.COUNT_DURATION && target <= 0.0) {
                onValidationError("Check your goal", "Daily target should be greater than 0.")
                return@Button
              }
              if (habitType == HabitType.COUNT_DURATION && above != null && above <= target) {
                onValidationError("Check thresholds", "Above Goal should be higher than your daily goal.")
                return@Button
              }
              if (scheduleType == ScheduleType.WEEKDAYS && weekdaysMask == 0) {
                onValidationError("Pick a weekday", "Select at least one weekday for this schedule.")
                return@Button
              }

              // Sync built-in numeric thresholds when saving a count/duration habit
              val finalMarkers = markers.map { m ->
                if (habitType == HabitType.COUNT_DURATION) {
                  when (m.builtInRole) {
                    BuiltInRole.ABOVE_GOAL -> m.copy(minNumericValue = above)
                    BuiltInRole.DONE -> m.copy(minNumericValue = target)
                    BuiltInRole.LITTLE -> m.copy(minNumericValue = little)
                    else -> m
                  }
                } else {
                  m.copy(minNumericValue = null)
                }
              }

              val entity = HabitSectionEntity(
                id = existing?.section?.id ?: 0L,
                name = cleanName,
                iconKey = iconKey,
                category = category.trim().ifEmpty { "Life" },
                sortOrder = existing?.section?.sortOrder ?: 0,
                habitType = habitType.name,
                unitLabel = unitLabel.trim(),
                dailyTarget = target,
                aboveGoalTarget = above,
                littleThreshold = little,
                scheduleType = scheduleType.name,
                weekdaysMask = weekdaysMask,
                timesPerWeekTarget = timesPerWeek.coerceIn(1, 7),
                countdownDateEpochDay = countdownEpochDay,
                countdownLabel = countdownLabel.trim().ifEmpty { null },
                createdDateEpochDay = existing?.section?.createdDateEpochDay ?: FolioDate.today(),
                weeklyGoalType = weeklyGoalType.name,
                weeklyGoalTarget = weeklyGoalTargetText.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 5.0,
                aboveGoalExtraHours = aboveGoalExtraHoursText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1.0,
                folderColorArgb = folderColorArgb
              )
              onSave(entity, finalMarkers)
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .height(48.dp)
              .padding(end = 6.dp)
              .testTag("save_section_button")
          ) {
            Text("Save")
          }
        }

        Column(
          modifier = Modifier
            .weight(1f)
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
          // Quick templates strip when creating new
          if (!isEditing) {
            Text(
              text = "START FROM TEMPLATE",
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
              FolioTemplates.all.forEach { t ->
                FilterChip(
                  selected = name == t.name && iconKey == t.iconKey,
                  onClick = {
                    name = t.name
                    iconKey = t.iconKey
                    category = t.category
                    habitType = t.habitType
                    unitLabel = t.unitLabel
                    dailyTargetText = formatNumberClean(t.dailyTarget)
                    aboveGoalText = t.aboveGoalTarget?.let { formatNumberClean(it) } ?: ""
                    littleText = formatNumberClean(t.littleThreshold)
                    scheduleType = t.scheduleType
                    weekdaysMask = t.weekdaysMask
                    timesPerWeek = t.timesPerWeekTarget
                    weeklyGoalType = t.weeklyGoalType
                    weeklyGoalTargetText = formatNumberClean(t.weeklyGoalTarget)
                    aboveGoalExtraHoursText = formatNumberClean(t.aboveGoalExtraHours)
                  },
                  label = {
                    Text(if (t.key == "studies") "${t.name} (Built-in)" else t.name)
                  },
                  leadingIcon = {
                    Icon(iconForKey(t.iconKey), contentDescription = null, modifier = Modifier.size(16.dp))
                  },
                  modifier = Modifier.heightIn(min = 48.dp)
                )
              }
            }
            Spacer(modifier = Modifier.height(14.dp))
          }

          // Basics card
          EditorCard("DETAILS") {
            OutlinedTextField(
              value = name,
              onValueChange = { if (it.length <= 24) name = it },
              label = { Text("Section name") },
              placeholder = { Text("e.g., Studies, Workout") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("section_name_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
              value = category,
              onValueChange = { if (it.length <= 18) category = it },
              label = { Text("Category") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
              modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
              FolioColorDefaults.defaultCategories.forEach { cat ->
                FilterChip(
                  selected = category.equals(cat, ignoreCase = true),
                  onClick = { category = cat },
                  label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                  modifier = Modifier.heightIn(min = 48.dp)
                )
              }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("CARD COLOR", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              FolioColorDefaults.folderPalette.forEach { colorVal ->
                val selected = folderColorArgb == colorVal
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { folderColorArgb = colorVal }
                ) {
                  Box(
                    modifier = Modifier
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(Color(colorVal.toInt()))
                      .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else extras.hairline,
                        shape = CircleShape
                      )
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("ICON", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              FolioColorDefaults.iconKeys.forEach { key ->
                val selected = key == iconKey
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                      if (selected) extras.accentPrimary.copy(alpha = 0.16f)
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                    .border(
                      width = if (selected) 2.dp else 1.dp,
                      color = if (selected) extras.accentPrimary else extras.hairline,
                      shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { iconKey = key }
                ) {
                  Icon(
                    imageVector = iconForKey(key),
                    contentDescription = key,
                    tint = if (selected) extras.accentPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Habit type card
          EditorCard("HABIT TYPE") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              HabitType.entries.forEach { type ->
                FilterChip(
                  selected = habitType == type,
                  onClick = { habitType = type },
                  label = { Text(type.label) },
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                )
              }
            }
            if (habitType == HabitType.COUNT_DURATION) {
              Spacer(modifier = Modifier.height(12.dp))
              OutlinedTextField(
                value = unitLabel,
                onValueChange = { if (it.length <= 12) unitLabel = it },
                label = { Text("Unit (e.g., hrs, min, glasses)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
              Spacer(modifier = Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = littleText,
                  onValueChange = { littleText = it },
                  label = { Text("A little ≥") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                  value = dailyTargetText,
                  onValueChange = { dailyTargetText = it },
                  label = { Text("Goal ≥") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                  value = aboveGoalText,
                  onValueChange = { aboveGoalText = it },
                  label = { Text("Above ≥") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  modifier = Modifier.weight(1f)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Schedule card
          EditorCard("SCHEDULE") {
            Text(
              text = "Unscheduled days preserve your streak automatically.",
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              ScheduleType.entries.forEach { st ->
                FilterChip(
                  selected = scheduleType == st,
                  onClick = { scheduleType = st },
                  label = { Text(st.label) },
                  modifier = Modifier.heightIn(min = 48.dp)
                )
              }
            }

            if (scheduleType == ScheduleType.WEEKDAYS) {
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                (1..7).forEach { dow ->
                  val bit = 1 shl (dow - 1)
                  val on = (weekdaysMask and bit) != 0
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(
                        if (on) extras.accentSecondary else MaterialTheme.colorScheme.surfaceVariant
                      )
                      .clickable { weekdaysMask = weekdaysMask xor bit }
                  ) {
                    Text(
                      text = FolioDate.weekdayLetter(dow),
                      style = MaterialTheme.typography.labelLarge,
                      color = if (on) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                    )
                  }
                }
              }
            }

            if (scheduleType == ScheduleType.TIMES_PER_WEEK) {
              Spacer(modifier = Modifier.height(10.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Target:", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { timesPerWeek = (timesPerWeek - 1).coerceAtLeast(1) }) {
                  Icon(Icons.Rounded.Remove, contentDescription = "Fewer days per week")
                }
                Text(
                  text = "$timesPerWeek / wk",
                  style = MaterialTheme.typography.titleMedium
                )
                IconButton(onClick = { timesPerWeek = (timesPerWeek + 1).coerceAtMost(7) }) {
                  Icon(Icons.Rounded.Add, contentDescription = "More days per week")
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Weekly goal card (+ Study extra hours for deep green)
          EditorCard("WEEKLY GOAL") {
            Text(
              text = "Shown first on your Home screen as a live progress bar.",
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              WeeklyGoalType.entries.forEach { gt ->
                FilterChip(
                  selected = weeklyGoalType == gt,
                  onClick = { weeklyGoalType = gt },
                  label = { Text(gt.label) },
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            val unitHint = if (weeklyGoalType == WeeklyGoalType.DAYS) {
              "days / week"
            } else {
              "${unitLabel.ifBlank { if (isStudyLike) "hrs" else "units" }} / week"
            }
            OutlinedTextField(
              value = weeklyGoalTargetText,
              onValueChange = { s ->
                if (s.isEmpty() || s.matches(Regex("^\\d*\\.?\\d{0,2}$"))) weeklyGoalTargetText = s
              },
              label = { Text("Weekly target ($unitHint)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("weekly_goal_target_input")
            )
            if (isStudyLike) {
              Spacer(modifier = Modifier.height(10.dp))
              OutlinedTextField(
                value = aboveGoalExtraHoursText,
                onValueChange = { s ->
                  if (s.isEmpty() || s.matches(Regex("^\\d*\\.?\\d{0,2}$"))) aboveGoalExtraHoursText = s
                },
                label = { Text("Extra hours over goal for Deep Green") },
                supportingText = { Text("Under goal = yellow • at goal = green • +extra = deep green") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("study_deep_green_extra_input")
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Countdown card
          EditorCard("OPTIONAL COUNTDOWN") {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              OutlinedButton(
                onClick = { showCountdownPicker = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
              ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  countdownEpochDay?.let { FolioDate.formatFullDay(it) } ?: "Set target date"
                )
              }
              if (countdownEpochDay != null) {
                TextButton(
                  onClick = {
                    countdownEpochDay = null
                    countdownLabel = ""
                  },
                  modifier = Modifier.heightIn(min = 48.dp)
                ) {
                  Text("Clear")
                }
              }
            }
            if (countdownEpochDay != null) {
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedTextField(
                value = countdownLabel,
                onValueChange = { if (it.length <= 20) countdownLabel = it },
                label = { Text("Countdown label (e.g., Finals)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Smiley Markers & Custom Marker Builder
          EditorCard("MARKERS & SMILEYS") {
            Text(
              text = "Tap any marker to customize color, label, and smiley face. Add extra custom markers below.",
              style = MaterialTheme.typography.labelSmall,
              color = extras.mutedInk
            )
            Spacer(modifier = Modifier.height(10.dp))

            markers.forEachIndexed { idx, marker ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                  .clickable { editingMarkerIndex = idx }
                  .padding(horizontal = 10.dp, vertical = 8.dp)
              ) {
                SmileyMarkerTile(
                  colorArgb = marker.colorArgb,
                  faceStyle = marker.faceStyle,
                  size = 38.dp,
                  cornerRadius = 11.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(marker.label, style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = "${marker.faceStyle.label} • ${marker.streakEffect.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.mutedInk
                  )
                }
                if (marker.builtInRole == BuiltInRole.CUSTOM) {
                  IconButton(onClick = { markers.removeAt(idx) }) {
                    Icon(
                      Icons.Rounded.DeleteOutline,
                      contentDescription = "Remove custom marker",
                      tint = MaterialTheme.colorScheme.error
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
              onClick = { showAddCustomMarker = true },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_custom_marker_button")
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Add Custom Marker")
            }
          }

          Spacer(modifier = Modifier.height(30.dp))
        }
      }
    }
  }

  if (showCountdownPicker) {
    val pickerState = rememberDatePickerState(
      initialSelectedDateMillis = countdownEpochDay?.let { FolioDate.toMillisUtc(it) }
        ?: FolioDate.toMillisUtc(FolioDate.today() + 30)
    )
    DatePickerDialog(
      onDismissRequest = { showCountdownPicker = false },
      confirmButton = {
        TextButton(onClick = {
          pickerState.selectedDateMillis?.let { countdownEpochDay = FolioDate.fromMillisUtc(it) }
          showCountdownPicker = false
        }) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCountdownPicker = false }) { Text("Cancel") }
      }
    ) {
      DatePicker(state = pickerState)
    }
  }

  editingMarkerIndex?.let { idx ->
    if (idx in markers.indices) {
      MarkerEditorDialog(
        title = "Edit Marker",
        initial = markers[idx],
        allowStreakEffectEdit = markers[idx].builtInRole == BuiltInRole.CUSTOM,
        showThreshold = habitType == HabitType.COUNT_DURATION && markers[idx].builtInRole == BuiltInRole.CUSTOM,
        onDismiss = { editingMarkerIndex = null },
        onSave = { updated ->
          markers[idx] = updated
          editingMarkerIndex = null
        }
      )
    }
  }

  if (showAddCustomMarker) {
    MarkerEditorDialog(
      title = "New Custom Marker",
      initial = MarkerDraft(
        label = "",
        colorArgb = FolioColorDefaults.markerPalette[5],
        faceStyle = MarkerFaceStyle.WINK,
        streakEffect = StreakEffect.COUNT_DONE,
        builtInRole = BuiltInRole.CUSTOM,
        minNumericValue = null
      ),
      allowStreakEffectEdit = true,
      showThreshold = habitType == HabitType.COUNT_DURATION,
      onDismiss = { showAddCustomMarker = false },
      onSave = { added ->
        markers.add(added)
        showAddCustomMarker = false
      }
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarkerEditorDialog(
  title: String,
  initial: MarkerDraft,
  allowStreakEffectEdit: Boolean,
  showThreshold: Boolean,
  onDismiss: () -> Unit,
  onSave: (MarkerDraft) -> Unit
) {
  val extras = MaterialTheme.folioExtras
  var label by remember { mutableStateOf(initial.label) }
  var colorArgb by remember { mutableStateOf(initial.colorArgb) }
  var faceStyle by remember { mutableStateOf(initial.faceStyle) }
  var streakEffect by remember { mutableStateOf(initial.streakEffect) }
  var thresholdText by remember {
    mutableStateOf(initial.minNumericValue?.let { formatNumberClean(it) } ?: "")
  }
  var showColorPicker by remember { mutableStateOf(false) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = extras.cardSurface,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.5.dp, extras.hairline, RoundedCornerShape(24.dp))
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(20.dp)
      ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(12.dp))

        // Preview row
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(12.dp)
        ) {
          SmileyMarkerTile(
            colorArgb = colorArgb,
            faceStyle = faceStyle,
            size = 44.dp,
            cornerRadius = 12.dp
          )
          Spacer(modifier = Modifier.width(12.dp))
          OutlinedTextField(
            value = label,
            onValueChange = { if (it.length <= 18) label = it },
            label = { Text("Marker label") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("COLOR", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(Color(colorArgb.toInt()))
              .border(1.5.dp, extras.hairline, CircleShape)
          )
          OutlinedButton(
            onClick = { showColorPicker = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp)
          ) {
            Text("Pick Color / Shade")
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("SMILEY FACE", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          MarkerFaceStyle.entries.forEach { face ->
            val selected = face == faceStyle
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (selected) Color(colorArgb.toInt())
                  else MaterialTheme.colorScheme.surfaceVariant
                )
                .border(
                  width = if (selected) 2.dp else 1.dp,
                  color = if (selected) MaterialTheme.colorScheme.onSurface else extras.hairline,
                  shape = RoundedCornerShape(12.dp)
                )
                .clickable { faceStyle = face }
            ) {
              SmileyGlyph(
                faceStyle = face,
                inkColor = if (selected) contrastInkFor(colorArgb) else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(26.dp)
              )
            }
          }
        }

        if (allowStreakEffectEdit) {
          Spacer(modifier = Modifier.height(12.dp))
          Text("STREAK EFFECT", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StreakEffect.entries.forEach { effect ->
              FilterChip(
                selected = streakEffect == effect,
                onClick = { streakEffect = effect },
                label = { Text(effect.label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.heightIn(min = 48.dp)
              )
            }
          }
        }

        if (showThreshold) {
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = thresholdText,
            onValueChange = { thresholdText = it },
            label = { Text("Optional min value (auto-match)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
          )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
          TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Cancel")
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              onSave(
                initial.copy(
                  label = label.trim().ifEmpty { "Custom" },
                  colorArgb = colorArgb,
                  faceStyle = faceStyle,
                  streakEffect = streakEffect,
                  minNumericValue = thresholdText.toDoubleOrNull()
                )
              )
            },
            modifier = Modifier.height(48.dp)
          ) {
            Text("Done")
          }
        }
      }
    }
  }

  if (showColorPicker) {
    ColorPickerDialog(
      title = "Marker Color",
      initialColorArgb = colorArgb,
      palette = FolioColorDefaults.markerPalette,
      onDismiss = { showColorPicker = false },
      onSelect = {
        colorArgb = it
        showColorPicker = false
      }
    )
  }
}

@Composable
private fun EditorCard(
  title: String,
  content: @Composable () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = extras.cardSurface,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.2.dp, extras.hairline, RoundedCornerShape(20.dp))
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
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
