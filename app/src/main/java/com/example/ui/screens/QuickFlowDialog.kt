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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.SectionAggregate
import com.example.ui.components.SmileyGlyph
import com.example.ui.components.contrastInkFor
import com.example.ui.components.iconForKey
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

/**
 * Quick-flow modal: steps through every unmarked habit across every section in one
 * continuous flow with progress dots. Once a habit is marked, the next unmarked
 * habit appears immediately. Exit anytime without losing marks. Ends in Daily Wrap-up.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickFlowDialog(
  allSections: List<SectionAggregate>,
  unmarkedSections: List<SectionAggregate>,
  onMark: (sectionId: Long, markerId: Long) -> Unit,
  onExit: (openWrapUp: Boolean) -> Unit
) {
  val extras = MaterialTheme.folioExtras
  val current = unmarkedSections.firstOrNull()
  val totalCount = allSections.size.coerceAtLeast(1)
  val unmarkedIds = remember(unmarkedSections) { unmarkedSections.map { it.section.id }.toSet() }

  if (current == null) {
    onExit(true)
    return
  }

  Dialog(onDismissRequest = { onExit(false) }) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = extras.cardSurface,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.5.dp, extras.hairline, RoundedCornerShape(28.dp))
        .testTag("quick_flow_dialog")
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(20.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Quick-flow",
            style = MaterialTheme.typography.labelMedium,
            color = extras.accentSecondary,
            fontWeight = FontWeight.Bold
          )
          IconButton(
            onClick = { onExit(false) },
            modifier = Modifier.testTag("quick_flow_exit_button")
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "Exit quick-flow")
          }
        }

        // Progress dots (filled = marked today, outlined/highlighted = current)
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
        ) {
          allSections.take(16).forEach { sec ->
            val isCurrent = sec.section.id == current.section.id
            val isMarked = sec.section.id !in unmarkedIds
            Box(
              modifier = Modifier
                .size(if (isCurrent) 12.dp else 8.dp)
                .clip(CircleShape)
                .background(
                  when {
                    isMarked -> extras.accentSecondary
                    isCurrent -> extras.accentPrimary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                  }
                )
            )
          }
        }
        Text(
          text = "${totalCount - unmarkedSections.size} of $totalCount done today",
          style = MaterialTheme.typography.labelSmall,
          color = extras.mutedInk
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(extras.accentPrimary.copy(alpha = 0.14f))
        ) {
          Icon(
            imageVector = iconForKey(current.section.iconKey),
            contentDescription = null,
            tint = extras.accentPrimary,
            modifier = Modifier.size(28.dp)
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = current.section.name,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 26.sp,
          textAlign = TextAlign.Center
        )
        Text(
          text = current.section.category,
          style = MaterialTheme.typography.labelMedium,
          color = extras.mutedInk
        )

        Spacer(modifier = Modifier.height(18.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          current.markers.forEach { marker ->
            val bg = Color(marker.colorArgb.toInt())
            val fg = contrastInkFor(marker.colorArgb)
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = bg,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onMark(current.section.id, marker.id) }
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
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = marker.label,
                  style = MaterialTheme.typography.labelLarge,
                  color = fg
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        TextButton(
          onClick = { onExit(false) },
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Exit (marks are saved)", color = extras.mutedInk)
        }
      }
    }
  }
}
