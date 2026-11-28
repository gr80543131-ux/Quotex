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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode

@Immutable
data class SignalPalette(
  val bullish: Color,
  val bullishContainer: Color,
  val bearish: Color,
  val bearishContainer: Color,
  val warning: Color,
  val warningContainer: Color,
  val neutral: Color,
  val emaFast: Color,
  val emaSlow: Color,
  val gridLine: Color,
  val borderSubtle: Color,
  val surfaceElevated: Color,
  val isDark: Boolean,
)

private val DarkSignalPalette =
  SignalPalette(
    bullish = EmeraldBull,
    bullishContainer = EmeraldContainerDark,
    bearish = CoralBear,
    bearishContainer = CoralContainerDark,
    warning = AmberWarn,
    warningContainer = AmberContainerDark,
    neutral = NeutralSlate,
    emaFast = CyanPulse,
    emaSlow = AmberWarn,
    gridLine = Color(0xFF1B2638),
    borderSubtle = BorderDark,
    surfaceElevated = SlateSurfaceElevated,
    isDark = true,
  )

private val LightSignalPalette =
  SignalPalette(
    bullish = EmeraldBullLight,
    bullishContainer = EmeraldContainerLight,
    bearish = CoralBearLight,
    bearishContainer = CoralContainerLight,
    warning = AmberWarnLight,
    warningContainer = AmberContainerLight,
    neutral = NeutralSlateLight,
    emaFast = CyanPulseDeep,
    emaSlow = AmberWarnLight,
    gridLine = Color(0xFFE5EAF2),
    borderSubtle = BorderLight,
    surfaceElevated = PaperSurfaceElevated,
    isDark = false,
  )

val LocalSignalPalette = staticCompositionLocalOf { DarkSignalPalette }

private val DarkColorScheme =
  darkColorScheme(
    primary = CyanPulse,
    onPrimary = Color(0xFF04131E),
    primaryContainer = Color(0xFF0C3654),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = EmeraldBull,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = AmberWarn,
    onTertiary = Color(0xFF2E1400),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = Color(0xFFFDE68A),
    error = CoralBear,
    onError = Color.White,
    errorContainer = CoralContainerDark,
    onErrorContainer = Color(0xFFFECDD3),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderDark,
    outlineVariant = Color(0xFF1B2638),
  )

private val LightColorScheme =
  lightColorScheme(
    primary = CyanPulseDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = EmeraldBullLight,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = AmberWarnLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    error = CoralBearLight,
    onError = Color.White,
    errorContainer = CoralContainerLight,
    onErrorContainer = Color(0xFF881337),
    background = PaperBg,
    onBackground = TextPrimaryLight,
    surface = PaperSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = PaperSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderLight,
    outlineVariant = Color(0xFFE2E8F0),
  )

val AppShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun SignalPulseTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  content: @Composable () -> Unit,
) {
  val useDark =
    when (themeMode) {
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
  val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
  val signalPalette = if (useDark) DarkSignalPalette else LightSignalPalette

  CompositionLocalProvider(LocalSignalPalette provides signalPalette) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = AppShapes,
      content = content,
    )
  }
}
