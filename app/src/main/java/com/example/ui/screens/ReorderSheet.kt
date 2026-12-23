package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.domain.SectionAggregate
import com.example.ui.components.iconForKey
import com.example.ui.theme.folioExtras

/**
 * Dedicated drag-to-reorder dialog for folder stack order (plus accessible arrow buttons).
 */
@Composable
fun ReorderSectionsDialog(
  sections: List<SectionAggregate>,
  onDismiss: () -> Unit,
  onSaveOrder: (List<Long>) -> Unit
) {
  val extras = MaterialTheme.folioExtras
  val items = remember(sections) { mutableStateListOf(*sections.toTypedArray()) }
  var draggedIndex by remember { mutableStateOf<Int?>(null) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }
  val rowHeightPx = with(LocalDensity.current) { 64.dp.toPx() }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = extras.cardSurface,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.5.dp, extras.hairline, RoundedCornerShape(24.dp))
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text("Reorder Sections", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Long-press and drag a row—or use arrows—to arrange your folder tabs.",
          style = MaterialTheme.typography.bodySmall,
          color = extras.mutedInk
        )
        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items.forEachIndexed { idx, agg ->
            val isDragging = draggedIndex == idx
            val tabColor = extras.folderTabs[idx % extras.folderTabs.size]
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .zIndex(if (isDragging) 10f else 0f)
                .graphicsLayer {
                  if (isDragging) {
                    translationY = dragOffsetY
                    scaleX = 1.03f
                    scaleY = 1.03f
                    shadowElevation = 12f
                  }
                }
                .background(tabColor, RoundedCornerShape(14.dp))
                .border(
                  width = if (isDragging) 2.dp else 1.dp,
                  color = if (isDragging) extras.accentPrimary else extras.hairline,
                  shape = RoundedCornerShape(14.dp)
                )
                .pointerInput(agg.section.id) {
                  detectDragGesturesAfterLongPress(
                    onDragStart = {
                      draggedIndex = items.indexOfFirst { it.section.id == agg.section.id }
                      dragOffsetY = 0f
                    },
                    onDrag = { change, dragAmount ->
                      change.consume()
                      dragOffsetY += dragAmount.y
                      val curIdx = draggedIndex ?: return@detectDragGesturesAfterLongPress
                      if (dragOffsetY > rowHeightPx * 0.7f && curIdx < items.lastIndex) {
                        val moved = items.removeAt(curIdx)
                        items.add(curIdx + 1, moved)
                        draggedIndex = curIdx + 1
                        dragOffsetY -= rowHeightPx
                      } else if (dragOffsetY < -rowHeightPx * 0.7f && curIdx > 0) {
                        val moved = items.removeAt(curIdx)
                        items.add(curIdx - 1, moved)
                        draggedIndex = curIdx - 1
                        dragOffsetY += rowHeightPx
                      }
                    },
                    onDragEnd = {
                      draggedIndex = null
                      dragOffsetY = 0f
                    },
                    onDragCancel = {
                      draggedIndex = null
                      dragOffsetY = 0f
                    }
                  )
                }
                .padding(horizontal = 10.dp)
            ) {
              Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = "Drag handle",
                tint = extras.mutedInk
              )
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                imageVector = iconForKey(agg.section.iconKey),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = agg.section.name,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
              )
              IconButton(
                enabled = idx > 0,
                onClick = {
                  val moved = items.removeAt(idx)
                  items.add(idx - 1, moved)
                }
              ) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
              }
              IconButton(
                enabled = idx < items.lastIndex,
                onClick = {
                  val moved = items.removeAt(idx)
                  items.add(idx + 1, moved)
                }
              ) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
          TextButton(onClick = onDismiss) { Text("Cancel") }
          Spacer(modifier = Modifier.width(8.dp))
          Button(onClick = { onSaveOrder(items.map { it.section.id }) }) {
            Text("Save Order")
          }
        }
      }
    }
  }
}
