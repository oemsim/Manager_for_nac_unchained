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
    primary = SapphireLight,
    onPrimary = Color(0xFF062149),
    primaryContainer = SapphireDarkContainer,
    onPrimaryContainer = SapphireOnDarkContainer,
    secondary = WarmAmber,
    onSecondary = Color(0xFF2B1A00),
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = WarmAmberOnContainer,
    tertiary = MintEmerald,
    onTertiary = Color(0xFF00261A),
    tertiaryContainer = MintEmeraldContainer,
    onTertiaryContainer = MintEmeraldOnContainer,
    error = RoseDanger,
    onError = Color(0xFF33050B),
    errorContainer = RoseContainer,
    onErrorContainer = RoseOnContainer,
    background = GraphiteBackground,
    onBackground = InkLight,
    surface = GraphiteSurface,
    onSurface = InkLight,
    surfaceVariant = GraphiteSurfaceHigh,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = Color(0xFF151922),
    surfaceContainerLow = GraphiteSurfaceLow,
    surfaceContainer = GraphiteSurfaceHigh,
    surfaceContainerHigh = GraphiteSurfaceHighest,
    surfaceContainerHighest = Color(0xFF323C50),
    outline = GraphiteOutline,
    outlineVariant = GraphiteOutlineVariant,
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltOnContainer,
    secondary = LightAmber,
    onSecondary = Color.White,
    secondaryContainer = LightAmberContainer,
    onSecondaryContainer = LightAmberOnContainer,
    tertiary = LightEmerald,
    onTertiary = Color.White,
    tertiaryContainer = LightEmeraldContainer,
    onTertiaryContainer = LightEmeraldOnContainer,
    error = LightDanger,
    onError = Color.White,
    errorContainer = LightDangerContainer,
    onErrorContainer = LightDangerOnContainer,
    background = PearlBackground,
    onBackground = InkDark,
    surface = PearlSurface,
    onSurface = InkDark,
    surfaceVariant = PearlSurfaceHigh,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = PearlSurfaceLow,
    surfaceContainerLow = PearlSurfaceLow,
    surfaceContainer = PearlSurfaceHigh,
    surfaceContainerHigh = PearlSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD6DFEB),
    outline = PearlOutline,
    outlineVariant = PearlOutlineVariant,
)

val NacShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NacUnchainedTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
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
