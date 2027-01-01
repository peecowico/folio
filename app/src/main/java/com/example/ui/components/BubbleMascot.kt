package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PastelBlueFolder
import com.example.ui.theme.PastelGreenFolder
import com.example.ui.theme.PastelLavenderFolder
import com.example.ui.theme.PastelYellowFolder
import com.example.ui.theme.folioExtras

enum class BubbleMood {
  INTRO,
  REMINDER,
  WARNING,
  CELEBRATE
}

/**
 * Redesigned Folio bubble mascot: a crisp, playful flat-editorial glossy bubble orb
 * (zero pink, zero retro wireframe outline, never human or personified).
 * Matches the bold cobalt/lavender/tangerine/mint studio colourway and performs a
 * small, calm wobble on missed-day reminders.
 */
@Composable
fun BubbleMascot(
  mood: BubbleMood = BubbleMood.INTRO,
  size: Dp = 58.dp,
  wobble: Boolean = false,
  modifier: Modifier = Modifier
) {
  val extras = MaterialTheme.folioExtras
  val wobbleOffset = remember { Animatable(0f) }

  LaunchedEffect(wobble) {
    if (wobble) {
      wobbleOffset.animateTo(
        targetValue = 0f,
        animationSpec = keyframes {
          durationMillis = 820
          0f at 0 using FastOutSlowInEasing
          -5f at 130 using FastOutSlowInEasing
          4.5f at 280 using FastOutSlowInEasing
          -2.8f at 440 using FastOutSlowInEasing
          1.8f at 600 using FastOutSlowInEasing
          0f at 820 using FastOutSlowInEasing
        }
      )
    } else {
      wobbleOffset.snapTo(0f)
    }
  }

  val primaryColor = when (mood) {
    BubbleMood.INTRO -> PastelBlueFolder
    BubbleMood.REMINDER -> PastelLavenderFolder
    BubbleMood.WARNING -> PastelYellowFolder
    BubbleMood.CELEBRATE -> PastelGreenFolder
  }
  val deepColor = when (mood) {
    BubbleMood.INTRO -> Color(0xFF2162CC)
    BubbleMood.REMINDER -> Color(0xFF8C77CC)
    BubbleMood.WARNING -> Color(0xFFE07A0E)
    BubbleMood.CELEBRATE -> Color(0xFF1F9B66)
  }
  val highlightDot = when (mood) {
    BubbleMood.INTRO -> Color(0xFFFFCF1F)
    BubbleMood.REMINDER -> Color(0xFF3E8AF7)
    BubbleMood.WARNING -> Color(0xFFFFCF1F)
    BubbleMood.CELEBRATE -> Color(0xFFFFCF1F)
  }

  Canvas(
    modifier = modifier
      .size(size)
      .semantics { contentDescription = "Folio bubble mascot" }
      .graphicsLayer {
        translationX = wobbleOffset.value * density
        rotationZ = wobbleOffset.value * 0.7f
      }
  ) {
    val w = this.size.width
    val h = this.size.height
    val mainR = minOf(w, h) * 0.38f
    val cx = w * 0.45f
    val cy = h * 0.56f

    // Subtle grounded soft shadow
    drawOval(
      color = (if (extras.isDark) Color.Black else Color(0xFF171717)).copy(alpha = if (extras.isDark) 0.3f else 0.10f),
      topLeft = Offset(cx - mainR * 0.72f, cy + mainR * 0.88f),
      size = Size(mainR * 1.44f, mainR * 0.24f)
    )

    // Smooth glossy studio orb gradient
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          primaryColor.copy(alpha = 0.88f),
          primaryColor,
          deepColor
        ),
        center = Offset(cx - mainR * 0.30f, cy - mainR * 0.32f),
        radius = mainR * 1.45f
      ),
      radius = mainR,
      center = Offset(cx, cy)
    )

    // Clean tilted pill specular sheen (flat modern vinyl toy feel)
    rotate(degrees = -34f, pivot = Offset(cx - mainR * 0.35f, cy - mainR * 0.36f)) {
      drawRoundRect(
        color = Color.White.copy(alpha = 0.82f),
        topLeft = Offset(cx - mainR * 0.55f, cy - mainR * 0.48f),
        size = Size(mainR * 0.44f, mainR * 0.20f),
        cornerRadius = CornerRadius(mainR * 0.12f, mainR * 0.12f)
      )
    }

    // Small crisp secondary sheen dot
    drawCircle(
      color = Color.White.copy(alpha = 0.72f),
      radius = mainR * 0.085f,
      center = Offset(cx - mainR * 0.02f, cy - mainR * 0.62f)
    )

    // Subtle bottom inner bounce tint
    drawCircle(
      color = Color.White.copy(alpha = 0.16f),
      radius = mainR * 0.48f,
      center = Offset(cx + mainR * 0.22f, cy + mainR * 0.38f)
    )

    // Twin playful floating micro-bubbles (matching the bold studio palette)
    val b1R = mainR * 0.22f
    val b1C = Offset(w * 0.82f, h * 0.24f)
    drawCircle(color = highlightDot, radius = b1R, center = b1C)
    drawCircle(
      color = Color.White.copy(alpha = 0.78f),
      radius = b1R * 0.32f,
      center = Offset(b1C.x - b1R * 0.28f, b1C.y - b1R * 0.28f)
    )

    val b2R = mainR * 0.12f
    val b2C = Offset(w * 0.72f, h * 0.11f)
    drawCircle(color = primaryColor.copy(alpha = 0.85f), radius = b2R, center = b2C)
  }
}
