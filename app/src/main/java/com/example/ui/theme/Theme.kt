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
import com.example.data.ThemeMode

@Immutable
data class PulseMetricsPalette(
    val stepsStart: Color = StepsCoral,
    val stepsEnd: Color = StepsAmber,
    val water: Color = WaterAqua,
    val sleep: Color = SleepViolet,
    val heart: Color = HeartRed,
    val calories: Color = CaloriesOrange,
    val success: Color = MintSuccess,
    val mutedText: Color,
    val cardElevated: Color,
    val subtleBorder: Color,
)

val LocalPulsePalette = staticCompositionLocalOf {
    PulseMetricsPalette(
        mutedText = LightTextMuted,
        cardElevated = LightSurfaceElevated,
        subtleBorder = LightOutline,
    )
}

private val PulseDarkColorScheme = darkColorScheme(
    primary = StepsCoral,
    onPrimary = Color.White,
    primaryContainer = DarkSurfaceElevated,
    onPrimaryContainer = DarkTextPrimary,
    secondary = WaterAqua,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF13333C),
    onSecondaryContainer = DarkTextPrimary,
    tertiary = SleepViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF232042),
    onTertiaryContainer = DarkTextPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    error = HeartRed,
    onError = Color.White,
)

private val PulseLightColorScheme = lightColorScheme(
    primary = StepsCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEAE6),
    onPrimaryContainer = LightTextPrimary,
    secondary = WaterAqua,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F4FA),
    onSecondaryContainer = LightTextPrimary,
    tertiary = SleepViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFECE9FD),
    onTertiaryContainer = LightTextPrimary,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextMuted,
    outline = LightOutline,
    error = HeartRed,
    onError = Color.White,
)

val PulseShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun PulseTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) PulseDarkColorScheme else PulseLightColorScheme
    val metricsPalette = if (darkTheme) {
        PulseMetricsPalette(
            mutedText = DarkTextMuted,
            cardElevated = DarkSurfaceElevated,
            subtleBorder = DarkOutline,
        )
    } else {
        PulseMetricsPalette(
            mutedText = LightTextMuted,
            cardElevated = LightSurfaceElevated,
            subtleBorder = LightOutline,
        )
    }

    CompositionLocalProvider(LocalPulsePalette provides metricsPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PulseTypography,
            shapes = PulseShapes,
            content = content,
        )
    }
}
