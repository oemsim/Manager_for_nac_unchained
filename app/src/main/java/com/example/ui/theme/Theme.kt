package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = CockpitCyan,
    onPrimary = Color(0xFF001F28),
    primaryContainer = CockpitCyanDark,
    onPrimaryContainer = CockpitCyan,
    secondary = SignalAmber,
    onSecondary = Color(0xFF281A00),
    secondaryContainer = SignalAmberContainer,
    onSecondaryContainer = SignalAmber,
    tertiary = EmeraldOk,
    onTertiary = Color(0xFF002116),
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldOk,
    error = CoralDanger,
    onError = Color(0xFF2D0409),
    errorContainer = CoralContainer,
    onErrorContainer = CoralDanger,
    background = ObsidianBackground,
    onBackground = InkLight,
    surface = ObsidianSurface,
    onSurface = InkLight,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = Color(0xFF07090D),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2A354A),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
)

private val LightColorScheme = lightColorScheme(
    primary = DaylightCyan,
    onPrimary = Color.White,
    primaryContainer = DaylightCyanContainer,
    onPrimaryContainer = Color(0xFF002A37),
    secondary = DaylightAmber,
    onSecondary = Color.White,
    secondaryContainer = DaylightAmberContainer,
    onSecondaryContainer = Color(0xFF3A2100),
    tertiary = DaylightEmerald,
    onTertiary = Color.White,
    tertiaryContainer = DaylightEmeraldContainer,
    onTertiaryContainer = Color(0xFF00291B),
    error = DaylightDanger,
    onError = Color.White,
    errorContainer = DaylightDangerContainer,
    onErrorContainer = Color(0xFF42060E),
    background = DaylightBackground,
    onBackground = InkDark,
    surface = DaylightSurface,
    onSurface = InkDark,
    surfaceVariant = DaylightSurfaceHigh,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FBFD),
    surfaceContainer = DaylightSurfaceHigh,
    surfaceContainerHigh = DaylightSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD2DCE9),
    outline = DaylightOutline,
    outlineVariant = DaylightOutlineVariant,
)

val NacShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NacUnchainedTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = NacShapes,
        content = content,
    )
}
