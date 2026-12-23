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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.BreakPeriodEntity
import com.example.data.FolioDate
import com.example.domain.BreakWithTargets
import com.example.domain.SectionAggregate
import com.example.ui.theme.folioExtras

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BreakEditorDialog(
  existing: BreakWithTargets?,
  sections: List<SectionAggregate>,
  breakColorArgb: Long,
  onDismiss: () -> Unit,
  onSave: (BreakPeriodEntity, List<Long>) -> Unit,
  onValidationError: (String, String) -> Unit
) {
  val extras = MaterialTheme.folioExtras
  val today = remember { FolioDate.today() }
  var name by remember { mutableStateOf(existing?.period?.name ?: "") }
  var startDay by remember { mutableLongStateOf(existing?.period?.startEpochDay ?: today) }
  var endDay by remember { mutableLongStateOf(existing?.period?.endEpochDay ?: (today + 6)) }
  var appliesToAll by remember { mutableStateOf(existing?.period?.appliesToAll ?: true) }
  val selectedSectionIds = remember {
    mutableStateListOf<Long>().apply {
      existing?.targetSectionIds?.let { addAll(it) }
    }
  }

  var pickingStart by remember { mutableStateOf(false) }
  var pickingEnd by remember { mutableStateOf(false) }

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
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(16.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(Color(breakColorArgb.toInt()))
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = if (existing != null) "Edit Break" else "New Break",
            style = MaterialTheme.typography.headlineSmall
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Break days never break your streak and stay soft in calendar & year views.",
          style = MaterialTheme.typography.bodySmall,
          color = extras.mutedInk
        )

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 28) name = it },
          label = { Text("Break name") },
          placeholder = { Text("e.g., Exam season") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("break_name_input")
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = { pickingStart = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
          ) {
            androidx.compose.material3.Icon(
              Icons.Rounded.CalendarMonth,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(FolioDate.formatShortDay(startDay), maxLines = 1)
          }
          OutlinedButton(
            onClick = { pickingEnd = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
          ) {
            androidx.compose.material3.Icon(
              Icons.Rounded.CalendarMonth,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(FolioDate.formatShortDay(endDay), maxLines = 1)
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text("APPLIES TO", style = MaterialTheme.typography.labelSmall, color = extras.mutedInk)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = appliesToAll,
            onClick = { appliesToAll = true },
            label = { Text("All sections") },
            modifier = Modifier.heightIn(min = 48.dp)
          )
          FilterChip(
            selected = !appliesToAll,
            onClick = { appliesToAll = false },
            label = { Text("Selected only") },
            modifier = Modifier.heightIn(min = 48.dp)
          )
        }

        if (!appliesToAll) {
          Spacer(modifier = Modifier.height(8.dp))
          if (sections.isEmpty()) {
            Text(
              "No sections yet—create a section first or apply to all.",
              style = MaterialTheme.typography.bodySmall,
              color = extras.mutedInk
            )
          } else {
            sections.forEach { sec ->
              val checked = sec.section.id in selectedSectionIds
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    if (checked) selectedSectionIds.remove(sec.section.id)
                    else selectedSectionIds.add(sec.section.id)
                  }
                  .padding(horizontal = 4.dp)
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = {
                    if (it) {
                      if (sec.section.id !in selectedSectionIds) selectedSectionIds.add(sec.section.id)
                    } else {
                      selectedSectionIds.remove(sec.section.id)
                    }
                  }
                )
                Text(sec.section.name, style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
          TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Cancel")
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              val clean = name.trim()
              if (clean.isEmpty()) {
                onValidationError("Name your break", "Please enter a short name like \"Exam season\".")
                return@Button
              }
              if (endDay < startDay) {
                onValidationError("Check the dates", "The end date needs to be on or after the start date.")
                return@Button
              }
              if (!appliesToAll && selectedSectionIds.isEmpty()) {
                onValidationError("Pick a section", "Select at least one section or choose All sections.")
                return@Button
              }
              onSave(
                BreakPeriodEntity(
                  id = existing?.period?.id ?: 0L,
                  name = clean,
                  startEpochDay = startDay,
                  endEpochDay = endDay,
                  appliesToAll = appliesToAll
                ),
                if (appliesToAll) emptyList() else selectedSectionIds.toList()
              )
            },
            modifier = Modifier
              .height(48.dp)
              .testTag("save_break_button")
          ) {
            Text("Save Break")
          }
        }
      }
    }
  }

  if (pickingStart) {
    val state = rememberDatePickerState(initialSelectedDateMillis = FolioDate.toMillisUtc(startDay))
    DatePickerDialog(
      onDismissRequest = { pickingStart = false },
      confirmButton = {
        TextButton(onClick = {
          state.selectedDateMillis?.let {
            startDay = FolioDate.fromMillisUtc(it)
            if (endDay < startDay) endDay = startDay
          }
          pickingStart = false
        }) { Text("OK") }
      },
      dismissButton = { TextButton(onClick = { pickingStart = false }) { Text("Cancel") } }
    ) {
      DatePicker(state = state)
    }
  }

  if (pickingEnd) {
    val state = rememberDatePickerState(initialSelectedDateMillis = FolioDate.toMillisUtc(endDay))
    DatePickerDialog(
      onDismissRequest = { pickingEnd = false },
      confirmButton = {
        TextButton(onClick = {
          state.selectedDateMillis?.let { endDay = FolioDate.fromMillisUtc(it) }
          pickingEnd = false
        }) { Text("OK") }
      },
      dismissButton = { TextButton(onClick = { pickingEnd = false }) { Text("Cancel") } }
    ) {
      DatePicker(state = state)
    }
  }
}
