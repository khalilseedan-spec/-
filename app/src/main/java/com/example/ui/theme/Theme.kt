package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ClockDarkColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = OnSolarAmber,
    primaryContainer = SolarAmberSoft,
    onPrimaryContainer = SolarAmberText,
    secondary = HorizonTeal,
    onSecondary = OnHorizonTeal,
    secondaryContainer = HorizonTealSoft,
    onSecondaryContainer = HorizonTeal,
    tertiary = EmberRose,
    onTertiary = OnSolarAmber,
    tertiaryContainer = EmberRoseSoft,
    onTertiaryContainer = EmberRose,
    background = MidnightBg,
    onBackground = DawnIvory,
    surface = MidnightBg,
    onSurface = DawnIvory,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = MistSlate,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurface,
    surfaceContainerHigh = MidnightSurfaceHigh,
    surfaceContainerHighest = MidnightSurfaceHighest,
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineVariant,
    error = EmberRose,
    onError = OnSolarAmber,
    errorContainer = EmberRoseSoft,
    onErrorContainer = EmberRose
)

private val ClockLightColorScheme = lightColorScheme(
    primary = BurnishedGold,
    onPrimary = OnBurnishedGold,
    primaryContainer = BurnishedGoldSoft,
    onPrimaryContainer = BurnishedGoldText,
    secondary = DeepTeal,
    onSecondary = OnDeepTeal,
    secondaryContainer = DeepTealSoft,
    onSecondaryContainer = DeepTeal,
    tertiary = CrimsonAlert,
    onTertiary = OnBurnishedGold,
    tertiaryContainer = CrimsonAlertSoft,
    onTertiaryContainer = CrimsonAlert,
    background = AlabasterBg,
    onBackground = InkObsidian,
    surface = AlabasterBg,
    onSurface = InkObsidian,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = InkSlate,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = AlabasterSurface,
    surfaceContainer = AlabasterSurface,
    surfaceContainerHigh = AlabasterSurfaceHigh,
    surfaceContainerHighest = AlabasterSurfaceHighest,
    outline = AlabasterOutline,
    outlineVariant = AlabasterOutlineVariant,
    error = CrimsonAlert,
    onError = OnBurnishedGold,
    errorContainer = CrimsonAlertSoft,
    onErrorContainer = CrimsonAlert
)

val ClockShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ClockAppTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ClockDarkColorScheme else ClockLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = ClockShapes,
        content = content
    )
}
