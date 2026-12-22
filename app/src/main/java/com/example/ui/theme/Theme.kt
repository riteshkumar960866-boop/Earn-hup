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

private val EarnHubLightColors = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldMintSoft,
    onPrimaryContainer = EmeraldMidnight,
    secondary = GoldPrimary,
    onSecondary = Color.White,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = GoldOnContainer,
    tertiary = AdminSlate,
    onTertiary = Color.White,
    tertiaryContainer = AdminIndigoSoft,
    onTertiaryContainer = AdminSlateDeep,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceContainerLowestLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceContainerLowLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLowLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    outline = OutlineLight,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorSoft,
    onErrorContainer = ErrorDarkText
)

private val EarnHubDarkColors = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = EmeraldMidnight,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = EmeraldMintSoft,
    secondary = GoldBright,
    onSecondary = AdminSlateDeep,
    secondaryContainer = Color(0xFF451A03),
    onSecondaryContainer = GoldSoft,
    tertiary = Color(0xFF94A3B8),
    onTertiary = AdminSlateDeep,
    tertiaryContainer = AdminSlate,
    onTertiaryContainer = Color(0xFFE2E8F0),
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceContainerLowestDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceContainerLowDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerLowDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    outline = OutlineDark,
    error = Color(0xFFF87171),
    onError = ErrorDarkBg,
    errorContainer = ErrorDarkBg,
    onErrorContainer = ErrorSoft
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EarnHubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EarnHubDarkColors else EarnHubLightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
