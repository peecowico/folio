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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.components.BubbleMascot
import com.example.ui.components.BubbleMood
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

/**
 * Optional Period Tracker screen (toggled on/off in Settings, no gender question).
 * Warm pastel pink & peach styling with rounded cards, emoji-style choices,
 * gentle bubble mascot messages, and a soft next-period estimate (average only, no AI).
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
  val palette = remember(extras.isDark) { periodPalette(extras.isDark) }

  val logsByDay = remember(logs) { logs.associateBy { it.epochDay } }
  var selectedDay by remember(todayEpochDay) { mutableLongStateOf(todayEpochDay) }
  val existing = logsByDay[selectedDay]

  var flow by remember(selectedDay, existing) { mutableStateOf(existing?.flowEnum ?: PeriodFlow.NONE) }
  var cramps by remember(selectedDay, existing) { mutableStateOf(existing?.crampsEnum ?: PeriodCramps.NONE) }
  var mood by remember(selectedDay, existing) { mutableStateOf(existing?.moodEnum ?: PeriodMood.CALM) }
  var note by remember(selectedDay, existing) { mutableStateOf(existing?.note ?: "") }

  val mascotMessage = remember(flow, cramps, mood) {
    when {
      cramps == PeriodCramps.SEVERE || cramps == PeriodCramps.MODERATE ->
        "take it easy today — warm tea & soft blankets"
      flow == PeriodFlow.HEAVY ->
        "take it easy today, slow breaths & plenty of water"
      mood == PeriodMood.TIRED ->
        "cozy rest day vibes — naps totally count"
      mood == PeriodMood.LOW ->
        "be extra gentle with yourself today"
      mood == PeriodMood.IRRITABLE ->
        "deep breath — it's okay to need a little quiet"
      mood == PeriodMood.HAPPY ->
        "so glad you're feeling bright today"
      else ->
        "take it easy today — check in whenever you like"
    }
  }

  val isToday = selectedDay == todayEpochDay
  val dayTitle = if (isToday) "How's today feeling?" else "How did ${FolioDate.formatShortDay(selectedDay)} feel?"

  BackHandler { onBack() }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(palette.screenTop, palette.screenBottom)
        )
      )
      .verticalScroll(rememberScrollState())
      .padding(bottom = 36.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 640.dp)
        .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
      // Friendly top bar
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("period_back_button")) {
          Icon(
            Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            tint = palette.ink
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Just for you • stays on this phone",
            style = MaterialTheme.typography.labelSmall,
            color = palette.mutedInk
          )
          Text(
            text = "Period care",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 27.sp,
            color = palette.ink
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Cozy bubble mascot companion card
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = palette.blushCard,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.2.dp, palette.blushBorder, RoundedCornerShape(28.dp))
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
          BubbleMascot(
            mood = BubbleMood.PERIOD,
            size = 62.dp,
            wobble = true
          )
          Spacer(modifier = Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = palette.pillFill
            ) {
              Text(
                text = mascotMessage,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = palette.ink,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Soft next-period estimate card (pure average of past cycle starts, no AI)
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = palette.peachCard,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.2.dp, palette.peachBorder, RoundedCornerShape(28.dp))
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "Next time",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = palette.ink
            )
            Surface(
              shape = CircleShape,
              color = palette.peachPill
            ) {
              Text(
                text = "gentle guess",
                style = MaterialTheme.typography.labelSmall,
                color = palette.ink.copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          if (prediction == null) {
            Text(
              text = "Whenever you log a few flow days, I'll quietly average them to give you a soft idea of next time — no AI, just simple math.",
              style = MaterialTheme.typography.bodyMedium,
              color = palette.mutedInk
            )
          } else {
            val softEstimate = FolioDate.formatSoftEstimate(
              targetEpochDay = prediction.estimatedNextEpochDay,
              todayEpochDay = todayEpochDay
            )
            val rhythmLine = when {
              prediction.daysUntilNext > 1 -> "about ${prediction.daysUntilNext} days away"
              prediction.daysUntilNext == 1L -> "maybe tomorrow"
              prediction.daysUntilNext == 0L -> "could be around today"
              else -> "a little past the usual window"
            }
            Text(
              text = softEstimate,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 23.sp,
              color = palette.ink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = if (prediction.cyclesUsed > 0) {
                "$rhythmLine • usually ~${prediction.averageCycleDays} days apart (${prediction.cyclesUsed} past cycle${if (prediction.cyclesUsed == 1) "" else "s"})"
              } else {
                "$rhythmLine • using a gentle 28-day guess until you log a couple cycles"
              },
              style = MaterialTheme.typography.bodySmall,
              color = palette.mutedInk
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Warm 14-day quick selector strip
      Text(
        text = "Recent days",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = palette.ink,
        modifier = Modifier.padding(start = 4.dp)
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
              .width(50.dp)
              .heightIn(min = 66.dp)
              .clip(RoundedCornerShape(20.dp))
              .background(
                when {
                  isSel -> palette.selectedChip
                  hasFlow -> palette.flowDayTint
                  else -> palette.blushCard
                }
              )
              .border(
                width = if (isSel) 2.dp else 1.dp,
                color = if (isSel) palette.roseAccent else palette.blushBorder,
                shape = RoundedCornerShape(20.dp)
              )
              .clickable { selectedDay = day }
              .padding(vertical = 10.dp)
          ) {
            Text(
              text = FolioDate.monthShort(ymd.month).take(3),
              style = MaterialTheme.typography.labelSmall,
              fontSize = 10.sp,
              color = if (isSel) palette.selectedChipInk.copy(alpha = 0.85f) else palette.mutedInk
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
              text = ymd.day.toString(),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (isSel) palette.selectedChipInk else palette.ink
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
              modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(
                  when {
                    hasFlow && isSel -> palette.selectedChipInk
                    hasFlow -> palette.roseAccent
                    else -> Color.Transparent
                  }
                )
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Warm Daily Check-in Card
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = palette.blushCard,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.2.dp, palette.blushBorder, RoundedCornerShape(28.dp))
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = dayTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.ink
              )
              Text(
                text = FolioDate.formatFullDay(selectedDay),
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedInk
              )
            }
            if (existing != null) {
              IconButton(onClick = { onDeleteLog(selectedDay) }) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = "Clear this day",
                  tint = palette.roseAccent
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          WarmSectionLabel("Flow", palette.ink)
          Spacer(modifier = Modifier.height(8.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            PeriodFlow.entries.forEach { f ->
              EmojiChoicePill(
                emoji = flowEmoji(f),
                label = f.label,
                selected = flow == f,
                palette = palette,
                onClick = { flow = f },
                testTag = "period_flow_${f.name.lowercase()}"
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          WarmSectionLabel("Cramps", palette.ink)
          Spacer(modifier = Modifier.height(8.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            PeriodCramps.entries.forEach { c ->
              EmojiChoicePill(
                emoji = crampsEmoji(c),
                label = c.label,
                selected = cramps == c,
                palette = palette,
                onClick = { cramps = c },
                testTag = "period_cramps_${c.name.lowercase()}"
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          WarmSectionLabel("Mood", palette.ink)
          Spacer(modifier = Modifier.height(8.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            PeriodMood.entries.forEach { m ->
              EmojiChoicePill(
                emoji = moodEmoji(m),
                label = m.label,
                selected = mood == m,
                palette = palette,
                onClick = { mood = m },
                testTag = "period_mood_${m.name.lowercase()}"
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 160) note = it },
            label = { Text("Little note for yourself", color = palette.mutedInk) },
            placeholder = { Text("Anything you want to remember…", color = palette.mutedInk.copy(alpha = 0.7f)) },
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = palette.roseAccent,
              unfocusedBorderColor = palette.blushBorder,
              focusedTextColor = palette.ink,
              unfocusedTextColor = palette.ink,
              cursorColor = palette.roseAccent
            ),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(16.dp))

          Button(
            onClick = { onSaveLog(selectedDay, flow, cramps, mood, note) },
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = palette.roseAccent,
              contentColor = palette.onRoseAccent
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("save_period_log_button")
          ) {
            Text(
              text = if (isToday) "Save today" else "Save this day",
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp
            )
          }
        }
      }

      // Past cycles card (soft, friendly rows)
      if (prediction != null && prediction.pastCycles.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          shape = RoundedCornerShape(28.dp),
          color = palette.peachCard,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, palette.peachBorder, RoundedCornerShape(28.dp))
        ) {
          Column(modifier = Modifier.padding(20.dp)) {
            Text(
              text = "Past cycles",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = palette.ink
            )
            Spacer(modifier = Modifier.height(10.dp))
            prediction.pastCycles.take(6).forEach { cycle ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(palette.pillFill)
                  .padding(horizontal = 14.dp, vertical = 10.dp)
              ) {
                Text(
                  text = FolioDate.formatShortDay(cycle.startEpochDay),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.ink
                )
                Text(
                  text = buildString {
                    append("${cycle.bleedDays} day${if (cycle.bleedDays == 1) "" else "s"} of flow")
                    cycle.cycleLengthToNext?.let { append(" • ~${it} days") }
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.mutedInk
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WarmSectionLabel(text: String, ink: Color) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.SemiBold,
    color = ink
  )
}

@Composable
private fun EmojiChoicePill(
  emoji: String,
  label: String,
  selected: Boolean,
  palette: PeriodPalette,
  onClick: () -> Unit,
  testTag: String
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = if (selected) palette.selectedChip else palette.pillFill,
    modifier = Modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(20.dp))
      .border(
        width = if (selected) 1.6.dp else 1.dp,
        color = if (selected) palette.roseAccent else palette.blushBorder,
        shape = RoundedCornerShape(20.dp)
      )
      .clickable(onClick = onClick)
      .testTag(testTag)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
      Text(text = emoji, fontSize = 17.sp)
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) palette.selectedChipInk else palette.ink
      )
    }
  }
}

private fun flowEmoji(flow: PeriodFlow): String = when (flow) {
  PeriodFlow.NONE -> "✨"
  PeriodFlow.LIGHT -> "🌸"
  PeriodFlow.MEDIUM -> "🌷"
  PeriodFlow.HEAVY -> "🌺"
}

private fun crampsEmoji(cramps: PeriodCramps): String = when (cramps) {
  PeriodCramps.NONE -> "😌"
  PeriodCramps.MILD -> "🫧"
  PeriodCramps.MODERATE -> "😣"
  PeriodCramps.SEVERE -> "🫶"
}

private fun moodEmoji(mood: PeriodMood): String = when (mood) {
  PeriodMood.CALM -> "🌿"
  PeriodMood.HAPPY -> "😊"
  PeriodMood.LOW -> "☁️"
  PeriodMood.IRRITABLE -> "😤"
  PeriodMood.TIRED -> "😴"
}

private data class PeriodPalette(
  val screenTop: Color,
  val screenBottom: Color,
  val blushCard: Color,
  val blushBorder: Color,
  val peachCard: Color,
  val peachBorder: Color,
  val peachPill: Color,
  val pillFill: Color,
  val flowDayTint: Color,
  val selectedChip: Color,
  val selectedChipInk: Color,
  val roseAccent: Color,
  val onRoseAccent: Color,
  val ink: Color,
  val mutedInk: Color
)

private fun periodPalette(isDark: Boolean): PeriodPalette = if (isDark) {
  PeriodPalette(
    screenTop = Color(0xFF191419),
    screenBottom = Color(0xFF161318),
    blushCard = Color(0xFF261D24),
    blushBorder = Color(0xFF493440),
    peachCard = Color(0xFF28201E),
    peachBorder = Color(0xFF4E3B33),
    peachPill = Color(0xFF3E2D26),
    pillFill = Color(0xFF31242C),
    flowDayTint = Color(0xFF442834),
    selectedChip = Color(0xFF633747),
    selectedChipInk = Color(0xFFFFEEF2),
    roseAccent = Color(0xFFE598AB),
    onRoseAccent = Color(0xFF2F151D),
    ink = Color(0xFFF6EBF0),
    mutedInk = Color(0xFFC2ABB5)
  )
} else {
  PeriodPalette(
    screenTop = Color(0xFFFFF5F6),
    screenBottom = Color(0xFFFFF6EF),
    blushCard = Color(0xFFFDF2F4),
    blushBorder = Color(0xFFF1D4DC),
    peachCard = Color(0xFFFDF3EC),
    peachBorder = Color(0xFFF3DAC7),
    peachPill = Color(0xFFFBE4D4),
    pillFill = Color(0xFFFFFFFF),
    flowDayTint = Color(0xFFF9DDE4),
    selectedChip = Color(0xFFF8D9E0),
    selectedChipInk = Color(0xFF4A2B33),
    roseAccent = Color(0xFFC97A8A),
    onRoseAccent = Color(0xFFFFFFFF),
    ink = Color(0xFF4A3338),
    mutedInk = Color(0xFF83666D)
  )
}
