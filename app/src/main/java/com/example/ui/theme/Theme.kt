package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CbtExtendedColors(
  val correctBg: Color,
  val correctFg: Color,
  val correctBorder: Color,
  val wrongBg: Color,
  val wrongFg: Color,
  val wrongBorder: Color,
  val flagBg: Color,
  val flagFg: Color,
  val flagBorder: Color,
  val warningBg: Color,
  val warningFg: Color,
  val timerUrgent: Color,
  val heroStart: Color,
  val heroEnd: Color,
  val isDark: Boolean,
)

private val LightExtendedColors =
  CbtExtendedColors(
    correctBg = CorrectBgLight,
    correctFg = CorrectFgLight,
    correctBorder = CorrectBorderLight,
    wrongBg = WrongBgLight,
    wrongFg = WrongFgLight,
    wrongBorder = WrongBorderLight,
    flagBg = FlagBgLight,
    flagFg = FlagFgLight,
    flagBorder = FlagBorderLight,
    warningBg = WarningBgLight,
    warningFg = WarningFgLight,
    timerUrgent = TimerUrgentLight,
    heroStart = EmeraldBright,
    heroEnd = EmeraldDeep,
    isDark = false,
  )

private val DarkExtendedColors =
  CbtExtendedColors(
    correctBg = CorrectBgDark,
    correctFg = CorrectFgDark,
    correctBorder = CorrectBorderDark,
    wrongBg = WrongBgDark,
    wrongFg = WrongFgDark,
    wrongBorder = WrongBorderDark,
    flagBg = FlagBgDark,
    flagFg = FlagFgDark,
    flagBorder = FlagBorderDark,
    warningBg = WarningBgDark,
    warningFg = WarningFgDark,
    timerUrgent = TimerUrgentDark,
    heroStart = Color(0xFF145238),
    heroEnd = Color(0xFF0A291C),
    isDark = true,
  )

val LocalCbtColors = staticCompositionLocalOf { LightExtendedColors }

private val DarkColorScheme =
  darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = EmeraldOnPrimaryDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = EmeraldBright,
    onSecondary = Color.White,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextMutedDark,
    outline = OutlineDark,
    error = WrongBorderDark,
    errorContainer = WrongBgDark,
    onErrorContainer = WrongFgDark,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = EmeraldOnPrimaryLight,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnEmeraldContainerLight,
    secondary = EmeraldBright,
    onSecondary = Color.White,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextMutedLight,
    outline = OutlineLight,
    error = WrongBorderLight,
    errorContainer = WrongBgLight,
    onErrorContainer = WrongFgLight,
  )

private val CbtShapes =
  Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
  )

@Composable
fun KatsinaCbtTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalCbtColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = CbtShapes,
      content = content,
    )
  }
}

object CbtTheme {
  val colors: CbtExtendedColors
    @Composable @ReadOnlyComposable get() = LocalCbtColors.current
}
