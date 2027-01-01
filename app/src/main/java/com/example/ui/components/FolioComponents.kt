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
import androidx.compose.ui.graphics.toArgb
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
  return if (lum > 0.55f) Color(0xFF171717) else Color(0xFFF2F4F8)
}

data class AdaptedCardStyle(
  val surface: Color,
  val border: Color,
  val accent: Color
)

private val curatedDarkStyles: Map<Long, AdaptedCardStyle> = mapOf(
  0xFFBCE2C4 to AdaptedCardStyle(Color(0xFF1D2C26), Color(0xFF345749), Color(0xFF9AD9AE)), // Green
  0xFFF7E294 to AdaptedCardStyle(Color(0xFF2A271D), Color(0xFF5A5134), Color(0xFFF2D87C)), // Yellow
  0xFFF4BCB5 to AdaptedCardStyle(Color(0xFF2C2022), Color(0xFF5C3B40), Color(0xFFF2A79E)), // Coral
  0xFFC2D7F5 to AdaptedCardStyle(Color(0xFF1E2735), Color(0xFF384D6B), Color(0xFFA5C8F5)), // Sky
  0xFFD4C9EE to AdaptedCardStyle(Color(0xFF252132), Color(0xFF4C4268), Color(0xFFC5B4EE)), // Lavender
  0xFFF9D5BE to AdaptedCardStyle(Color(0xFF2C221E), Color(0xFF5B4237), Color(0xFFF5C1A0)), // Peach
  0xFFBFE3DE to AdaptedCardStyle(Color(0xFF1C2A2B), Color(0xFF355557), Color(0xFF9BDAD2)), // Seafoam
  0xFFF6CCD7 to AdaptedCardStyle(Color(0xFF2C1F27), Color(0xFF5C3B4D), Color(0xFFF2B3C5)), // Rose
  0xFFE8DFCE to AdaptedCardStyle(Color(0xFF272522), Color(0xFF4E4940), Color(0xFFE0D3B8)), // Sand
  0xFFC7CEF5 to AdaptedCardStyle(Color(0xFF202334), Color(0xFF3F476B), Color(0xFFB3BDF5))  // Periwinkle
)

private val fallbackDarkStyles: Map<Long, AdaptedCardStyle> = mapOf(
  0xFF1D2C26 to AdaptedCardStyle(Color(0xFF1D2C26), Color(0xFF345749), Color(0xFF9AD9AE)),
  0xFF2A271D to AdaptedCardStyle(Color(0xFF2A271D), Color(0xFF5A5134), Color(0xFFF2D87C)),
  0xFF2C2022 to AdaptedCardStyle(Color(0xFF2C2022), Color(0xFF5C3B40), Color(0xFFF2A79E)),
  0xFF1E2735 to AdaptedCardStyle(Color(0xFF1E2735), Color(0xFF384D6B), Color(0xFFA5C8F5)),
  0xFF252132 to AdaptedCardStyle(Color(0xFF252132), Color(0xFF4C4268), Color(0xFFC5B4EE)),
  0xFF242830 to AdaptedCardStyle(Color(0xFF242830), Color(0xFF444C5C), Color(0xFFC2C9D6))
)

/**
 * Resolves a cohesive card surface, delicate border, and icon/button accent color.
 * In dark mode, light pastels map to curated clean slate-tinted cards with vibrant pastel accents
 * (never muddy HSV-darkened browns). Light mode preserves original pastels unchanged.
 */
fun adaptCardStyleForTheme(color: Color, isDark: Boolean): AdaptedCardStyle {
  val argb = color.toArgb().toLong() and 0xFFFFFFFFL
  if (!isDark) {
    val ink = contrastInkFor(argb)
    return AdaptedCardStyle(
      surface = color,
      border = ink.copy(alpha = 0.12f),
      accent = ink
    )
  }
  curatedDarkStyles[argb]?.let { return it }
  fallbackDarkStyles[argb]?.let { return it }

  // Clean subtle wash over Deep Slate for any custom color
  val base = Color(0xFF1A202B)
  val baseBorder = Color(0xFF2F3A4D)
  return AdaptedCardStyle(
    surface = androidx.compose.ui.graphics.lerp(base, color, 0.14f),
    border = androidx.compose.ui.graphics.lerp(baseBorder, color, 0.36f),
    accent = color
  )
}

fun adaptCardColorForTheme(color: Color, isDark: Boolean): Color =
  adaptCardStyleForTheme(color, isDark).surface

fun adaptCardBorderForTheme(color: Color, isDark: Boolean): Color =
  adaptCardStyleForTheme(color, isDark).border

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
