package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.DarkSurfaceTone
import com.example.data.ThemeMode

@Immutable
data class FolioExtras(
  val isDark: Boolean,
  val paperBg: Color,
  val cardSurface: Color,
  val gridLine: Color,
  val hairline: Color,
  val mutedInk: Color,
  val heroSurface: Color,
  val heroInk: Color,
  val heroMuted: Color,
  val folderTabs: List<Color>,
  val accentPrimary: Color,
  val accentSecondary: Color,
  val accentWarm: Color,
  val navPillSurface: Color,
  val navPillActive: Color,
  val navPillActiveInk: Color
)

private val LightExtras = FolioExtras(
  isDark = false,
  paperBg = ChalkBg,
  cardSurface = ChalkCard,
  gridLine = ChalkGrid,
  hairline = ChalkBorder,
  mutedInk = StudioMuted,
  heroSurface = Color(0xFF232623),
  heroInk = Color(0xFFFAF9F5),
  heroMuted = Color(0xFFC2C0B8),
  folderTabs = listOf(
    PastelGreenFolder,
    PastelYellowFolder,
    PastelRedFolder,
    PastelBlueFolder,
    PastelLavenderFolder,
    PastelSandFolder
  ),
  accentPrimary = CobaltAccent,
  accentSecondary = EmeraldAccent,
  accentWarm = Color(0xFFE6B645),
  navPillSurface = Color(0xFFFFFFFF),
  navPillActive = StudioInk,
  navPillActiveInk = Color(0xFFFFFFFF)
)

private val SoftNavyExtras = FolioExtras(
  isDark = true,
  paperBg = NavyBg,
  cardSurface = NavyCard,
  gridLine = NavyGrid,
  hairline = NavyBorder,
  mutedInk = DarkMuted,
  heroSurface = Color(0xFF1F2736),
  heroInk = DarkInk,
  heroMuted = Color(0xFFB4BFCE),
  folderTabs = listOf(
    DarkFolderGreen,
    DarkFolderYellow,
    DarkFolderRed,
    DarkFolderBlue,
    DarkFolderLavender,
    DarkFolderSlate
  ),
  accentPrimary = DarkCobalt,
  accentSecondary = DarkEmerald,
  accentWarm = DarkMarigold,
  navPillSurface = Color(0xFF202836),
  navPillActive = DarkInk,
  navPillActiveInk = NavyBg
)

private val CharcoalBlueExtras = FolioExtras(
  isDark = true,
  paperBg = CharcoalBlueBg,
  cardSurface = CharcoalBlueCard,
  gridLine = CharcoalBlueGrid,
  hairline = CharcoalBlueBorder,
  mutedInk = DarkMuted,
  heroSurface = Color(0xFF252B33),
  heroInk = DarkInk,
  heroMuted = Color(0xFFB8C0CB),
  folderTabs = listOf(
    DarkFolderGreen,
    DarkFolderYellow,
    DarkFolderRed,
    DarkFolderBlue,
    DarkFolderLavender,
    DarkFolderSlate
  ),
  accentPrimary = DarkCobalt,
  accentSecondary = DarkEmerald,
  accentWarm = DarkMarigold,
  navPillSurface = Color(0xFF232830),
  navPillActive = DarkInk,
  navPillActiveInk = CharcoalBlueBg
)

val LocalFolioExtras = staticCompositionLocalOf { LightExtras }

private val FolioLightScheme = lightColorScheme(
  primary = StudioInk,
  onPrimary = Color.White,
  primaryContainer = CobaltSoft,
  onPrimaryContainer = StudioInk,
  secondary = EmeraldAccent,
  onSecondary = Color.White,
  secondaryContainer = EmeraldSoft,
  onSecondaryContainer = StudioInk,
  tertiary = CobaltAccent,
  onTertiary = Color.White,
  background = ChalkBg,
  onBackground = StudioInk,
  surface = ChalkCard,
  onSurface = StudioInk,
  surfaceVariant = ChalkSurfaceHigh,
  onSurfaceVariant = StudioMuted,
  outline = ChalkBorder,
  outlineVariant = ChalkGrid,
  error = Color(0xFFC9443F),
  onError = Color.White
)

private val SoftNavyScheme = darkColorScheme(
  primary = DarkCobalt,
  onPrimary = Color(0xFF0A1D3B),
  primaryContainer = NavySurfaceHigh,
  onPrimaryContainer = DarkInk,
  secondary = DarkEmerald,
  onSecondary = Color(0xFF082417),
  secondaryContainer = Color(0xFF214235),
  onSecondaryContainer = DarkInk,
  tertiary = DarkMarigold,
  onTertiary = Color(0xFF2B2002),
  background = NavyBg,
  onBackground = DarkInk,
  surface = NavyCard,
  onSurface = DarkInk,
  surfaceVariant = NavySurfaceHigh,
  onSurfaceVariant = DarkMuted,
  outline = NavyBorder,
  outlineVariant = NavyGrid,
  error = Color(0xFFF28B82),
  onError = Color(0xFF3A1210)
)

private val CharcoalBlueScheme = darkColorScheme(
  primary = DarkCobalt,
  onPrimary = Color(0xFF0A1D3B),
  primaryContainer = CharcoalBlueSurfaceHigh,
  onPrimaryContainer = DarkInk,
  secondary = DarkEmerald,
  onSecondary = Color(0xFF082417),
  secondaryContainer = Color(0xFF203A2F),
  onSecondaryContainer = DarkInk,
  tertiary = DarkMarigold,
  onTertiary = Color(0xFF2B2002),
  background = CharcoalBlueBg,
  onBackground = DarkInk,
  surface = CharcoalBlueCard,
  onSurface = DarkInk,
  surfaceVariant = CharcoalBlueSurfaceHigh,
  onSurfaceVariant = DarkMuted,
  outline = CharcoalBlueBorder,
  outlineVariant = CharcoalBlueGrid,
  error = Color(0xFFF28B82),
  onError = Color(0xFF3A1210)
)

val FolioShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FolioTheme(
  themeMode: ThemeMode = ThemeMode.LIGHT,
  darkSurfaceTone: DarkSurfaceTone = DarkSurfaceTone.SOFT_NAVY,
  content: @Composable () -> Unit
) {
  val useDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }
  val scheme = when {
    !useDark -> FolioLightScheme
    darkSurfaceTone == DarkSurfaceTone.SOFT_NAVY -> SoftNavyScheme
    else -> CharcoalBlueScheme
  }
  val extras = when {
    !useDark -> LightExtras
    darkSurfaceTone == DarkSurfaceTone.SOFT_NAVY -> SoftNavyExtras
    else -> CharcoalBlueExtras
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !useDark
      controller.isAppearanceLightNavigationBars = !useDark
    }
  }

  CompositionLocalProvider(LocalFolioExtras provides extras) {
    MaterialTheme(
      colorScheme = scheme,
      typography = FolioTypography,
      shapes = FolioShapes,
      content = content
    )
  }
}

val MaterialTheme.folioExtras: FolioExtras
  @Composable get() = LocalFolioExtras.current
