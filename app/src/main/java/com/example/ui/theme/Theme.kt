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

private val CoinRingDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = Color(0xFF1D1605),
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = BrightGold,
    secondary = AntiqueBronze,
    onSecondary = IvoryText,
    secondaryContainer = ObsidianSurfaceHigh,
    onSecondaryContainer = IvoryText,
    tertiary = StatusSuccess,
    onTertiary = Color(0xFF0A2214),
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = MutedSand,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = OutlineDark,
    outlineVariant = Color(0xFF332E22),
    error = StatusError,
    onError = Color(0xFF2B0D0D),
)

private val CoinRingLightColorScheme = lightColorScheme(
    primary = DeepGold,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = Color(0xFF2C2004),
    secondary = AntiqueBronze,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = CreamSurfaceHigh,
    onSecondaryContainer = EspressoText,
    tertiary = Color(0xFF216E3F),
    onTertiary = Color(0xFFFFFFFF),
    background = CreamBg,
    onBackground = EspressoText,
    surface = CreamSurface,
    onSurface = EspressoText,
    surfaceVariant = CreamSurfaceHigh,
    onSurfaceVariant = WarmSlate,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = CreamBg,
    surfaceContainer = CreamSurface,
    surfaceContainerHigh = CreamSurfaceHigh,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE0D7C5),
    error = StatusErrorLight,
    onError = Color(0xFFFFFFFF),
)

val CoinRingShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CoinRingLegendsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) CoinRingDarkColorScheme else CoinRingLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = CoinRingShapes,
        content = content,
    )
}
