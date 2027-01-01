package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.folioExtras

/**
 * Computes crisp dark or light foreground ink for any custom marker or break swatch.
 */
fun contrastInkFor(argb: Long): Color {
  val color = Color(argb.toInt())
  val lum = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
  return if (lum > 0.55f) Color(0xFF171717) else Color(0xFFFAF9F6)
}

fun formatNumberClean(value: Double): String {
  val rounded = value.toLong()
  return if (value == rounded.toDouble()) rounded.toString() else "%.1f".format(value)
}

fun iconForKey(key: String): ImageVector = when (key) {
  "menu_book" -> Icons.Rounded.MenuBook
  "fitness_center" -> Icons.Rounded.FitnessCenter
  "water_drop" -> Icons.Rounded.WaterDrop
  "bedtime" -> Icons.Rounded.Bedtime
  "auto_stories" -> Icons.Rounded.AutoStories
  "code" -> Icons.Rounded.Code
  "edit_note" -> Icons.Rounded.EditNote
  "self_improvement" -> Icons.Rounded.SelfImprovement
  "directions_run" -> Icons.Rounded.DirectionsRun
  "directions_walk" -> Icons.Rounded.DirectionsWalk
  "music_note" -> Icons.Rounded.MusicNote
  "brush" -> Icons.Rounded.Brush
  "local_cafe" -> Icons.Rounded.LocalCafe
  "eco" -> Icons.Rounded.Eco
  "favorite" -> Icons.Rounded.Favorite
  "timer" -> Icons.Rounded.Timer
  "star" -> Icons.Rounded.Star
  else -> Icons.Rounded.Star
}

/**
 * Clean architectural graph-grid background matching the modern studio aesthetic.
 * Subtle hairline squares on chalk off-white (or soft navy/charcoal in dark mode).
 */
@Composable
fun PaperBackground(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  val extras = MaterialTheme.folioExtras
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(extras.paperBg)
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val step = 36.dp.toPx()
      val stroke = 0.8.dp.toPx()
      val lineColor = extras.gridLine
      var x = 0f
      while (x <= size.width) {
        drawLine(
          color = lineColor,
          start = Offset(x, 0f),
          end = Offset(x, size.height),
          strokeWidth = stroke
        )
        x += step
      }
      var y = 0f
      while (y <= size.height) {
        drawLine(
          color = lineColor,
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = stroke
        )
        y += step
      }
    }
    content()
  }
}

/**
 * Clean Swiss-grotesk wordmark with tight negative tracking (no retro pink offset).
 */
@Composable
fun RetroWordmark(
  text: String = "Folio",
  fontSize: TextUnit = 34.sp,
  modifier: Modifier = Modifier
) {
  Text(
    text = text,
    style = TextStyle(
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = fontSize,
      lineHeight = fontSize * 1.05f,
      letterSpacing = (-1.1).sp
    ),
    color = MaterialTheme.colorScheme.onBackground,
    modifier = modifier
  )
}

/**
 * Bold neo-grotesk heading with tight modern tracking and zero pink shadow.
 */
@Composable
fun RetroDisplayHeading(
  text: String,
  fontSize: TextUnit = 28.sp,
  maxLines: Int = 2,
  color: Color = MaterialTheme.colorScheme.onSurface,
  modifier: Modifier = Modifier
) {
  Text(
    text = text,
    style = TextStyle(
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = fontSize,
      lineHeight = fontSize * 1.1f,
      letterSpacing = (-0.7).sp
    ),
    color = color,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier
  )
}
