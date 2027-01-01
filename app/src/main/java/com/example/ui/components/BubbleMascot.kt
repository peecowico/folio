package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

enum class BubbleMood {
  INTRO,
  REMINDER,
  WARNING,
  CELEBRATE,
  PERIOD
}

/**
 * Round, balanced 32x32 pixel-art bubble mascot matching Folio's launcher logo:
 * crisp square pixels, soft pastel green shading (tinted for Period / Warning),
 * curved soap-bubble highlight, tiny glossy eyes, rosy cheeks, and gentle smile.
 */
private val BUBBLE_GRID_32 = listOf(
  "................................",
  "................................",
  "................................",
  "................................",
  "............SSSSSSSS............",
  "..........SSMMMMMMMMSS..........",
  "........SSLLLLLMMMMMMMSS........",
  ".......SSLHHHLLLMMMMMMMSS.......",
  "......SSHHHHLLLLLMMMMMMMSS......",
  ".....SSHHHLLLLLLLLMMMMMMMSS.....",
  ".....SLHHLLLLLLLLLMMMMMMMSD.....",
  "....SSLHLLLLLLLLLLMMMMMMMSDD....",
  "....SMLLLLLLLLLLLLMMMMMMMSSD....",
  "....SMHLLLLLLLLLLMMMMMMMMSSD....",
  "...SSMHLLLLLLLLLLMMMMMMMMSSDD...",
  "...SSMMMLLEKLLLLMMMMEKMMSSSDD...",
  "...SSMMMMMKKLLMMMMMMKKMMSSSDD...",
  "...SSMMMMMKKMMMMMMMMKKMSSSSDD...",
  "....SMMMMMMMMMKMMKMMMMMSSSSD....",
  "....SMMMBBMMMMMKKMMMMMBBSSSD....",
  "....SSMMMMMMMMMMMMMMMSSSSSDD....",
  ".....SMMMMMMMMMMMMMMSSSSSSD.....",
  ".....SSMMMMMMMMMMMSSSSSSSDD.....",
  "......SSSMMMMMMSSSSSSSSSDD......",
  ".......SSSSSSSSSSSSSSSSDD.......",
  "........SSSSSSSSSSSSSSDD........",
  "..........DDSSSSSSSSDD..........",
  "............DDDDDDDD............",
  "................................",
  "................................",
  "................................",
  "................................"
)

@Composable
fun BubbleMascot(
  mood: BubbleMood = BubbleMood.INTRO,
  size: Dp = 64.dp,
  wobble: Boolean = false,
  modifier: Modifier = Modifier
) {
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

  val palette = when (mood) {
    BubbleMood.INTRO, BubbleMood.REMINDER, BubbleMood.CELEBRATE -> BubblePalette(
      h = Color(0xFFF4FDF8),
      l = Color(0xFFD8F4E5),
      m = Color(0xFFB6E5CB),
      s = Color(0xFF96D2B2),
      d = Color(0xFF7ABE9A),
      k = Color(0xFF2A3C32),
      e = Color(0xFFF8FEFB),
      b = Color(0xFFF4C8CC)
    )
    BubbleMood.WARNING -> BubblePalette(
      h = Color(0xFFFFFCF0),
      l = Color(0xFFFEEDCA),
      m = Color(0xFFF9DFAA),
      s = Color(0xFFF0CB82),
      d = Color(0xFFDFAF5A),
      k = Color(0xFF3A3022),
      e = Color(0xFFFFFEF8),
      b = Color(0xFFF2BC9D)
    )
    BubbleMood.PERIOD -> BubblePalette(
      h = Color(0xFFFFF6F8),
      l = Color(0xFFFDE3E8),
      m = Color(0xFFF9CBD5),
      s = Color(0xFFF2B2C1),
      d = Color(0xFFE393A7),
      k = Color(0xFF4A2B33),
      e = Color(0xFFFFFBFB),
      b = Color(0xFFF5A9B8)
    )
  }

  Canvas(
    modifier = modifier
      .size(size)
      .semantics { contentDescription = "Folio pixel bubble mascot" }
      .graphicsLayer {
        translationX = wobbleOffset.value * density
        rotationZ = wobbleOffset.value * 0.65f
      }
  ) {
    val cols = BUBBLE_GRID_32[0].length
    val rows = BUBBLE_GRID_32.size
    val px = minOf(this.size.width / cols, this.size.height / rows)
    val startX = (this.size.width - px * cols) / 2f
    val startY = (this.size.height - px * rows) / 2f
    // Slight overlap removes anti-aliasing seams between square pixels
    val cellSize = Size(ceil(px) + 0.35f, ceil(px) + 0.35f)

    for (r in 0 until rows) {
      val rowStr = BUBBLE_GRID_32[r]
      for (c in 0 until cols) {
        val color = when (rowStr[c]) {
          'H' -> palette.h
          'L' -> palette.l
          'M' -> palette.m
          'S' -> palette.s
          'D' -> palette.d
          'K' -> palette.k
          'E' -> palette.e
          'B' -> palette.b
          else -> null
        }
        if (color != null) {
          drawRect(
            color = color,
            topLeft = Offset(startX + c * px, startY + r * px),
            size = cellSize
          )
        }
      }
    }
  }
}

private data class BubblePalette(
  val h: Color,
  val l: Color,
  val m: Color,
  val s: Color,
  val d: Color,
  val k: Color,
  val e: Color,
  val b: Color
)
