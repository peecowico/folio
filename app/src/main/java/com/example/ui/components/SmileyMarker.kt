package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.MarkerFaceStyle

/**
 * Pure geometric smiley face glyph drawn on Compose Canvas so markers remain
 * ultra-sharp at every size (tiny Year-grid squares to large Mark dialog tiles).
 */
@Composable
fun SmileyGlyph(
  faceStyle: MarkerFaceStyle,
  inkColor: Color,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val strokeW = (minOf(w, h) * 0.11f).coerceAtLeast(1.4f)
    val eyeR = (minOf(w, h) * 0.085f).coerceAtLeast(1.1f)
    val leftEyeX = w * 0.32f
    val rightEyeX = w * 0.68f
    val eyeY = h * 0.38f

    when (faceStyle) {
      MarkerFaceStyle.BIG_SMILE -> {
        drawCircle(inkColor, eyeR, Offset(leftEyeX, eyeY))
        drawCircle(inkColor, eyeR, Offset(rightEyeX, eyeY))
        drawArc(
          color = inkColor,
          startAngle = 15f,
          sweepAngle = 150f,
          useCenter = false,
          topLeft = Offset(w * 0.22f, h * 0.34f),
          size = Size(w * 0.56f, h * 0.44f),
          style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round)
        )
      }
      MarkerFaceStyle.SUBTLE_SMILE -> {
        drawCircle(inkColor, eyeR, Offset(leftEyeX, eyeY))
        drawCircle(inkColor, eyeR, Offset(rightEyeX, eyeY))
        drawArc(
          color = inkColor,
          startAngle = 25f,
          sweepAngle = 130f,
          useCenter = false,
          topLeft = Offset(w * 0.28f, h * 0.46f),
          size = Size(w * 0.44f, h * 0.26f),
          style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
      }
      MarkerFaceStyle.NEUTRAL -> {
        drawCircle(inkColor, eyeR, Offset(leftEyeX, eyeY))
        drawCircle(inkColor, eyeR, Offset(rightEyeX, eyeY))
        drawLine(
          color = inkColor,
          start = Offset(w * 0.32f, h * 0.64f),
          end = Offset(w * 0.68f, h * 0.64f),
          strokeWidth = strokeW,
          cap = StrokeCap.Round
        )
      }
      MarkerFaceStyle.SMALL_FROWN -> {
        drawCircle(inkColor, eyeR, Offset(leftEyeX, eyeY))
        drawCircle(inkColor, eyeR, Offset(rightEyeX, eyeY))
        drawArc(
          color = inkColor,
          startAngle = 205f,
          sweepAngle = 130f,
          useCenter = false,
          topLeft = Offset(w * 0.29f, h * 0.58f),
          size = Size(w * 0.42f, h * 0.24f),
          style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
      }
      MarkerFaceStyle.REST_DASH -> {
        drawLine(
          color = inkColor,
          start = Offset(w * 0.25f, h * 0.50f),
          end = Offset(w * 0.75f, h * 0.50f),
          strokeWidth = strokeW * 1.15f,
          cap = StrokeCap.Round
        )
      }
      MarkerFaceStyle.WINK -> {
        drawCircle(inkColor, eyeR, Offset(leftEyeX, eyeY))
        drawLine(
          color = inkColor,
          start = Offset(rightEyeX - eyeR * 1.2f, eyeY),
          end = Offset(rightEyeX + eyeR * 1.2f, eyeY),
          strokeWidth = strokeW,
          cap = StrokeCap.Round
        )
        drawArc(
          color = inkColor,
          startAngle = 20f,
          sweepAngle = 140f,
          useCenter = false,
          topLeft = Offset(w * 0.26f, h * 0.42f),
          size = Size(w * 0.48f, h * 0.34f),
          style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
      }
      MarkerFaceStyle.CHEEKY -> {
        drawCircle(inkColor, eyeR, Offset(leftEyeX, eyeY))
        drawCircle(inkColor, eyeR, Offset(rightEyeX, eyeY))
        drawArc(
          color = inkColor,
          startAngle = 10f,
          sweepAngle = 140f,
          useCenter = false,
          topLeft = Offset(w * 0.28f, h * 0.46f),
          size = Size(w * 0.46f, h * 0.28f),
          style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
      }
      MarkerFaceStyle.SERENE -> {
        // Soft closed eyes + calm smile
        drawArc(
          color = inkColor,
          startAngle = 20f,
          sweepAngle = 140f,
          useCenter = false,
          topLeft = Offset(leftEyeX - eyeR * 1.5f, eyeY - eyeR * 0.8f),
          size = Size(eyeR * 3f, eyeR * 2f),
          style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
        )
        drawArc(
          color = inkColor,
          startAngle = 20f,
          sweepAngle = 140f,
          useCenter = false,
          topLeft = Offset(rightEyeX - eyeR * 1.5f, eyeY - eyeR * 0.8f),
          size = Size(eyeR * 3f, eyeR * 2f),
          style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
        )
        drawArc(
          color = inkColor,
          startAngle = 25f,
          sweepAngle = 130f,
          useCenter = false,
          topLeft = Offset(w * 0.32f, h * 0.50f),
          size = Size(w * 0.36f, h * 0.22f),
          style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round)
        )
      }
    }
  }
}

@Composable
fun SmileyMarkerTile(
  colorArgb: Long,
  faceStyle: MarkerFaceStyle,
  size: Dp = 32.dp,
  cornerRadius: Dp = 10.dp,
  borderColor: Color? = null,
  borderWidth: Dp = 1.5.dp,
  modifier: Modifier = Modifier
) {
  val bg = Color(colorArgb.toInt())
  val ink = contrastInkFor(colorArgb)
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(bg)
      .then(
        if (borderColor != null) Modifier.border(borderWidth, borderColor, shape)
        else Modifier
      )
  ) {
    SmileyGlyph(
      faceStyle = faceStyle,
      inkColor = ink,
      modifier = Modifier.size(size * 0.72f)
    )
  }
}
