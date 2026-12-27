package com.dhikr.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/**
 * Largest system font scale the layouts are designed to absorb. Android lets the user pick up to
 * 2.0x; past ~1.4x labels start running out of fixed-height buttons, cards and the bottom bar, so
 * the in-app scale is clamped here to keep every label fully visible instead of clipped.
 */
const val MAX_SUPPORTED_FONT_SCALE = 1.4f

/**
 * Maps the device font scale to the scale the app actually renders with: smaller settings are
 * respected, oversized ones are capped at [MAX_SUPPORTED_FONT_SCALE]. Invalid values fall back to 1.
 */
fun effectiveFontScale(systemFontScale: Float): Float =
    if (!systemFontScale.isFinite() || systemFontScale <= 0f) 1f
    else systemFontScale.coerceAtMost(MAX_SUPPORTED_FONT_SCALE)

private val DhikrShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun DhikrTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    val systemDensity = LocalDensity.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    // Clamp the system font scale so oversized accessibility settings never clip labels.
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = systemDensity.density,
            fontScale = effectiveFontScale(systemDensity.fontScale)
        )
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = DhikrTypography,
            shapes = DhikrShapes,
            content = content
        )
    }
}
