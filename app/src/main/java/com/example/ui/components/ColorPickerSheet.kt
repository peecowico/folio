package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.folioExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
  title: String,
  initialColorArgb: Long,
  palette: List<Long>,
  onDismiss: () -> Unit,
  onSelect: (Long) -> Unit
) {
  val initHsl = remember(initialColorArgb) {
    val c = Color(initialColorArgb.toInt())
    val out = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), out)
    out
  }
  var selectedArgb by remember { mutableLongStateOf(initialColorArgb) }
  var hue by remember { mutableFloatStateOf(initHsl[0]) }
  var sat by remember { mutableFloatStateOf(initHsl[1]) }
  var value by remember { mutableFloatStateOf(initHsl[2]) }

  fun syncFromHsv() {
    val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
    selectedArgb = (argb.toLong() and 0xFFFFFFFFL)
  }

  val extras = MaterialTheme.folioExtras
  val hexLabel = "#%06X".format(selectedArgb and 0xFFFFFFL)

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = extras.cardSurface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.5.dp, extras.hairline, RoundedCornerShape(24.dp))
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(14.dp))

        // Live swatch preview + hex
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp)
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(Color(selectedArgb.toInt()))
              .border(1.5.dp, extras.hairline, RoundedCornerShape(10.dp))
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = hexLabel,
            style = MaterialTheme.typography.titleMedium
          )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "PALETTE",
          style = MaterialTheme.typography.labelSmall,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          palette.forEach { swatch ->
            val isSelected = (swatch and 0xFFFFFFL) == (selectedArgb and 0xFFFFFFL)
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable {
                  selectedArgb = swatch
                  val out = FloatArray(3)
                  android.graphics.Color.colorToHSV(Color(swatch.toInt()).toArgb(), out)
                  hue = out[0]
                  sat = out[1]
                  value = out[2]
                }
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(Color(swatch.toInt()))
                  .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else extras.hairline,
                    shape = CircleShape
                  )
              ) {
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected color",
                    tint = contrastInkFor(swatch),
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "CUSTOM SHADE",
          style = MaterialTheme.typography.labelSmall,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(6.dp))

        Text("Hue", style = MaterialTheme.typography.bodySmall, color = extras.mutedInk)
        Slider(
          value = hue,
          onValueChange = {
            hue = it
            syncFromHsv()
          },
          valueRange = 0f..360f,
          colors = SliderDefaults.colors(
            thumbColor = Color(selectedArgb.toInt()),
            activeTrackColor = Color(selectedArgb.toInt())
          )
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Richness", style = MaterialTheme.typography.bodySmall, color = extras.mutedInk)
            Slider(
              value = sat,
              onValueChange = {
                sat = it
                syncFromHsv()
              },
              valueRange = 0.05f..0.85f
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("Lightness", style = MaterialTheme.typography.bodySmall, color = extras.mutedInk)
            Slider(
              value = value,
              onValueChange = {
                value = it
                syncFromHsv()
              },
              valueRange = 0.25f..0.95f
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
          horizontalArrangement = Arrangement.End,
          modifier = Modifier.fillMaxWidth()
        ) {
          TextButton(onClick = onDismiss) {
            Text("Cancel")
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { onSelect(selectedArgb) },
            modifier = Modifier.testTag("confirm_color_button")
          ) {
            Text("Use Color")
          }
        }
      }
    }
  }
}
