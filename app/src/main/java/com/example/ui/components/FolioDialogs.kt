package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.BuiltInRole
import com.example.data.FolioBackupPayload
import com.example.data.FolioColorDefaults
import com.example.data.FolioDate
import com.example.data.HabitMarkerEntity
import com.example.data.HabitType
import com.example.domain.SectionAggregate
import com.example.domain.StreakCalculator
import com.example.domain.SundayRecapSummary
import com.example.ui.BubbleAlert
import com.example.ui.MilestoneCelebration
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras
import kotlin.random.Random

@Composable
fun FirstLaunchIntroDialog(
  onComplete: (String) -> Unit
) {
  var name by remember { mutableStateOf("") }
  val extras = MaterialTheme.folioExtras

  Dialog(onDismissRequest = {}) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = extras.cardSurface,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, extras.hairline, RoundedCornerShape(28.dp))
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(24.dp)
      ) {
        BubbleMascot(mood = BubbleMood.INTRO, size = 76.dp, wobble = false)
        Spacer(modifier = Modifier.height(10.dp))
        RetroWordmark(text = "Folio", fontSize = 34.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Hey—I'm Folio's little bubble. I'll stay quiet and only pop up gently when you need me.",
          style = MaterialTheme.typography.bodyMedium,
          color = extras.mutedInk,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 28) name = it },
          label = { Text("What should I call you?") },
          placeholder = { Text("Your name") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_username_input")
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = { onComplete(name.trim()) },
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("onboarding_save_button")
        ) {
          Text("Get started")
        }
        Spacer(modifier = Modifier.height(4.dp))
        TextButton(
          onClick = { onComplete("") },
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Skip for now", color = extras.mutedInk)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayMarkDialog(
  aggregate: SectionAggregate,
  epochDay: Long,
  breakColorArgb: Long,
  onDismiss: () -> Unit,
  onMark: (markerId: Long, numericValue: Double?) -> Unit,
  onClear: () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  val existingLog = aggregate.logsByDay[epochDay]
  val isCount = aggregate.section.habitTypeEnum == HabitType.COUNT_DURATION
  val activeBreaks = aggregate.breaksOnDay(epochDay)

  var numericText by remember(epochDay, aggregate.section.id) {
    mutableStateOf(
      existingLog?.numericValue?.let { formatNumberClean(it) } ?: ""
    )
  }

  val parsedValue = numericText.toDoubleOrNull()
  val autoMatchedMarker: HabitMarkerEntity? = remember(parsedValue, aggregate.markers) {
    if (isCount && parsedValue != null) {
      StreakCalculator.matchMarkerForValue(aggregate.markers, parsedValue)
    } else null
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = extras.cardSurface,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, extras.hairline, RoundedCornerShape(26.dp))
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(20.dp)
      ) {
        Text(
          text = FolioDate.formatFullDay(epochDay),
          style = MaterialTheme.typography.labelMedium,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = aggregate.section.name,
          style = MaterialTheme.typography.headlineMedium
        )

        if (activeBreaks.isNotEmpty()) {
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Color(breakColorArgb.toInt()).copy(alpha = 0.45f))
              .padding(horizontal = 12.dp, vertical = 8.dp)
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(breakColorArgb.toInt()))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Break: ${activeBreaks.joinToString { it.name }} — streak safe",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface
            )
          }
        }

        if (isCount) {
          Spacer(modifier = Modifier.height(14.dp))
          val unit = aggregate.section.unitLabel.ifBlank { "units" }
          val targetLabel = buildString {
            append("Goal: ${formatNumberClean(aggregate.section.dailyTarget)} $unit")
            aggregate.section.aboveGoalTarget?.let {
              append("  •  Above: ${formatNumberClean(it)}")
            }
          }
          Text(
            text = targetLabel,
            style = MaterialTheme.typography.labelSmall,
            color = extras.mutedInk
          )
          Spacer(modifier = Modifier.height(6.dp))

          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            aggregate.markers.filter { it.minNumericValue != null }
              .sortedBy { it.minNumericValue ?: 0.0 }
              .forEach { m ->
                val active = autoMatchedMarker?.id == m.id
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(m.colorArgb.toInt()).copy(alpha = if (active) 1f else 0.22f))
                    .border(
                      width = if (active) 2.dp else 1.dp,
                      color = if (active) MaterialTheme.colorScheme.onSurface else Color(m.colorArgb.toInt()),
                      shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                  SmileyGlyph(
                    faceStyle = m.faceStyleEnum,
                    inkColor = if (active) contrastInkFor(m.colorArgb) else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "≥${formatNumberClean(m.minNumericValue ?: 0.0)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) contrastInkFor(m.colorArgb) else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                  )
                }
              }
          }

          Spacer(modifier = Modifier.height(10.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            IconButton(
              onClick = {
                val cur = numericText.toDoubleOrNull() ?: 0.0
                val step = if (aggregate.section.dailyTarget >= 4.0) 1.0 else 0.5
                val next = (cur - step).coerceAtLeast(0.0)
                numericText = formatNumberClean(next)
              }
            ) {
              Icon(Icons.Rounded.Remove, contentDescription = "Decrease value")
            }
            OutlinedTextField(
              value = numericText,
              onValueChange = { s ->
                if (s.isEmpty() || s.matches(Regex("^\\d*\\.?\\d{0,2}$"))) numericText = s
              },
              label = { Text("Amount ($unit)") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier
                .weight(1f)
                .testTag("day_mark_number_input")
            )
            IconButton(
              onClick = {
                val cur = numericText.toDoubleOrNull() ?: 0.0
                val step = if (aggregate.section.dailyTarget >= 4.0) 1.0 else 0.5
                numericText = formatNumberClean(cur + step)
              }
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Increase value")
            }
          }

          if (autoMatchedMarker != null && parsedValue != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
              onClick = { onMark(autoMatchedMarker.id, parsedValue) },
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(autoMatchedMarker.colorArgb.toInt()),
                contentColor = contrastInkFor(autoMatchedMarker.colorArgb)
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_numeric_mark_button")
            ) {
              SmileyGlyph(
                faceStyle = autoMatchedMarker.faceStyleEnum,
                inkColor = contrastInkFor(autoMatchedMarker.colorArgb),
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Save ${formatNumberClean(parsedValue)} $unit • ${autoMatchedMarker.label}")
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = if (isCount) "Or pick a marker" else "Choose a marker",
          style = MaterialTheme.typography.labelMedium,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          aggregate.markers.forEach { marker ->
            val isSelected = existingLog?.markerId == marker.id
            val bg = Color(marker.colorArgb.toInt())
            val fg = contrastInkFor(marker.colorArgb)
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = bg,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                  width = if (isSelected) 2.5.dp else 1.dp,
                  color = if (isSelected) MaterialTheme.colorScheme.onSurface else bg,
                  shape = RoundedCornerShape(14.dp)
                )
                .clickable { onMark(marker.id, parsedValue) }
                .testTag("marker_option_${marker.roleEnum.name.lowercase()}")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
              ) {
                SmileyGlyph(
                  faceStyle = marker.faceStyleEnum,
                  inkColor = fg,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = marker.label,
                  style = MaterialTheme.typography.labelLarge,
                  color = fg
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          if (existingLog != null) {
            TextButton(onClick = onClear, modifier = Modifier.heightIn(min = 48.dp)) {
              Text("Clear", color = MaterialTheme.colorScheme.error)
            }
          } else {
            Spacer(modifier = Modifier.width(1.dp))
          }
          TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Close")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MissedDayMiniDialog(
  aggregate: SectionAggregate,
  yesterdayEpochDay: Long,
  indexText: String?,
  onMark: (markerId: Long) -> Unit,
  onLater: () -> Unit,
  onOpenCountPicker: () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  val isCount = aggregate.section.habitTypeEnum == HabitType.COUNT_DURATION

  Dialog(onDismissRequest = onLater) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = extras.cardSurface,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .border(1.dp, extras.hairline, RoundedCornerShape(26.dp))
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(20.dp)
      ) {
        if (indexText != null) {
          Text(
            text = indexText,
            style = MaterialTheme.typography.labelSmall,
            color = extras.mutedInk
          )
          Spacer(modifier = Modifier.height(4.dp))
        }
        BubbleMascot(mood = BubbleMood.REMINDER, size = 58.dp, wobble = true)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "you missed yesterday, please log it",
          style = MaterialTheme.typography.titleMedium,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "${aggregate.section.name} • ${FolioDate.formatShortDay(yesterdayEpochDay)}",
          style = MaterialTheme.typography.labelSmall,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(14.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          aggregate.markers.forEach { marker ->
            val bg = Color(marker.colorArgb.toInt())
            val fg = contrastInkFor(marker.colorArgb)
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = bg,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onMark(marker.id) }
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
              ) {
                SmileyGlyph(
                  faceStyle = marker.faceStyleEnum,
                  inkColor = fg,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = marker.label,
                  style = MaterialTheme.typography.labelMedium,
                  color = fg
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          if (isCount) {
            TextButton(onClick = onOpenCountPicker, modifier = Modifier.heightIn(min = 48.dp)) {
              Text("Enter amount")
            }
            Spacer(modifier = Modifier.width(6.dp))
          }
          TextButton(
            onClick = onLater,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("missed_day_later_button")
          ) {
            Text("Later", color = extras.mutedInk)
          }
        }
      }
    }
  }
}

@Composable
fun BubbleAlertDialog(
  alert: BubbleAlert,
  onDismiss: () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = extras.cardSurface,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .border(1.dp, extras.hairline, RoundedCornerShape(26.dp))
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(22.dp)
      ) {
        BubbleMascot(mood = BubbleMood.WARNING, size = 56.dp, wobble = true)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = alert.title,
          style = MaterialTheme.typography.headlineSmall,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = alert.message,
          style = MaterialTheme.typography.bodyMedium,
          color = extras.mutedInk,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          if (alert.confirmLabel != null && alert.onConfirm != null) {
            OutlinedButton(
              onClick = onDismiss,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
            ) {
              Text("Cancel")
            }
            Button(
              onClick = {
                val action = alert.onConfirm
                onDismiss()
                action()
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
            ) {
              Text(alert.confirmLabel)
            }
          } else {
            Button(
              onClick = onDismiss,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
            ) {
              Text("Okay")
            }
          }
        }
      }
    }
  }
}

@Composable
fun RestoreConfirmDialog(
  payload: FolioBackupPayload,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = extras.cardSurface,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, extras.hairline, RoundedCornerShape(26.dp))
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(22.dp)
      ) {
        BubbleMascot(mood = BubbleMood.WARNING, size = 56.dp, wobble = false)
        Spacer(modifier = Modifier.height(10.dp))
        Text("Restore backup?", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "This replaces your local data with:\n" +
            "${payload.sections.size} sections • ${payload.logs.size} logs • ${payload.breaks.size} breaks • ${payload.badges.size} badges",
          style = MaterialTheme.typography.bodyMedium,
          color = extras.mutedInk,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
          ) {
            Text("Cancel")
          }
          Button(
            onClick = onConfirm,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
          ) {
            Text("Restore")
          }
        }
      }
    }
  }
}

@Composable
fun MilestoneCelebrationDialog(
  celebration: MilestoneCelebration,
  onDismiss: () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  val progress = remember { Animatable(0f) }
  LaunchedEffect(celebration) {
    progress.snapTo(0f)
    progress.animateTo(1f, tween(durationMillis = 1600, easing = LinearEasing))
  }
  val particles = remember {
    val rng = Random(celebration.milestoneDays)
    val colors = listOf(
      Color(0xFF3E8AF7),
      Color(0xFFFFCF1F),
      Color(0xFF34C886),
      Color(0xFFFF9F1C),
      Color(0xFFBBA8EC),
      Color(0xFF2E7D52)
    )
    List(36) {
      ConfettiPiece(
        x = rng.nextFloat(),
        speed = 0.6f + rng.nextFloat() * 0.9f,
        size = 5f + rng.nextFloat() * 6f,
        rotation = rng.nextFloat() * 360f,
        drift = (rng.nextFloat() - 0.5f) * 0.25f,
        color = colors[it % colors.size],
        isCircle = it % 2 == 0
      )
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = extras.cardSurface,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.5.dp, extras.accentSecondary, RoundedCornerShape(28.dp))
    ) {
      Box {
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
        ) {
          val t = progress.value
          val alpha = (1f - (t - 0.65f).coerceAtLeast(0f) / 0.35f).coerceIn(0f, 1f)
          particles.forEach { p ->
            val cx = (p.x + p.drift * t) * size.width
            val cy = (t * p.speed * 1.15f - 0.08f) * size.height
            if (cy in -16f..size.height) {
              if (p.isCircle) {
                drawCircle(
                  color = p.color.copy(alpha = alpha),
                  radius = p.size,
                  center = Offset(cx, cy)
                )
              } else {
                rotate(p.rotation + t * 220f, Offset(cx, cy)) {
                  drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(cx - p.size, cy - p.size * 0.6f),
                    size = Size(p.size * 2f, p.size * 1.2f)
                  )
                }
              }
            }
          }
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
        ) {
          BubbleMascot(mood = BubbleMood.CELEBRATE, size = 62.dp, wobble = false)
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(extras.accentSecondary.copy(alpha = 0.16f))
              .padding(horizontal = 10.dp, vertical = 4.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = "Milestone badge",
              tint = extras.accentSecondary,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "Streak milestone",
              style = MaterialTheme.typography.labelSmall,
              color = extras.accentSecondary
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          RetroDisplayHeading(text = "${celebration.milestoneDays} days", fontSize = 30.sp)
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "New badge unlocked for ${celebration.sectionName}.",
            style = MaterialTheme.typography.bodyMedium,
            color = extras.mutedInk,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(18.dp))
          Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
          ) {
            Text("Keep going")
          }
        }
      }
    }
  }
}

private data class ConfettiPiece(
  val x: Float,
  val speed: Float,
  val size: Float,
  val rotation: Float,
  val drift: Float,
  val color: Color,
  val isCircle: Boolean
)

fun BuiltInRole.isBuiltIn(): Boolean = this != BuiltInRole.CUSTOM

@Composable
fun SundayWeeklyRecapDialog(
  recap: SundayRecapSummary,
  onDismiss: () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = extras.cardSurface,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .border(1.2.dp, extras.hairline, RoundedCornerShape(28.dp))
        .testTag("sunday_recap_dialog")
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(22.dp)
      ) {
        BubbleMascot(mood = BubbleMood.CELEBRATE, size = 72.dp, wobble = true)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Sunday recap",
          style = MaterialTheme.typography.headlineSmall,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "quick peek at your week from bubble",
          style = MaterialTheme.typography.bodySmall,
          color = extras.mutedInk,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          RecapPill("Green", recap.greenDays, Color(FolioColorDefaults.DONE_GREEN.toInt()), Modifier.weight(1f))
          RecapPill("Yellow", recap.yellowDays, Color(FolioColorDefaults.LITTLE_AMBER.toInt()), Modifier.weight(1f))
          RecapPill("Red", recap.redDays, Color(FolioColorDefaults.MISSED_CORAL.toInt()), Modifier.weight(1f))
        }

        recap.bestSectionName?.let { best ->
          Spacer(modifier = Modifier.height(14.dp))
          val bannerBg = if (extras.isDark) Color(0xFF1D3127) else Color(0xFFE7F6EC)
          val bannerBorder = if (extras.isDark) Color(0xFF355C48) else Color(0xFFCBE8D5)
          val bannerMuted = if (extras.isDark) Color(0xFF9AC5AC) else Color(0xFF3E634D)
          val bannerInk = if (extras.isDark) Color(0xFFD5EFE0) else Color(0xFF1F3829)
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = bannerBg,
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, bannerBorder, RoundedCornerShape(16.dp))
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
              Text(
                text = "best section this week",
                style = MaterialTheme.typography.labelSmall,
                color = bannerMuted
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "$best (${recap.bestSectionGreenCount} green)",
                style = MaterialTheme.typography.titleMedium,
                color = bannerInk
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("sunday_recap_done_button")
        ) {
          Text("Nice!")
        }
      }
    }
  }
}

@Composable
private fun RecapPill(
  label: String,
  count: Int,
  color: Color,
  modifier: Modifier = Modifier
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(color.copy(alpha = 0.22f))
      .padding(vertical = 12.dp, horizontal = 6.dp)
  ) {
    Text(
      text = count.toString(),
      fontFamily = SpaceGroteskFontFamily,
      fontSize = 24.sp,
      color = MaterialTheme.colorScheme.onSurface
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.folioExtras.mutedInk
    )
  }
}
