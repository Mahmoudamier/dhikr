package com.dhikr.app.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies that DhikrTheme caps an oversized system font scale (e.g. the "largest" font setting)
 * so in-app labels never get clipped, while normal/smaller scales are passed through untouched.
 */
@RunWith(AndroidJUnit4::class)
class ThemeFontScaleTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun hugeSystemFontScaleIsClampedToTheSupportedMaximum() {
        var renderedFontScale = 0f
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 2.0f)) {
                DhikrTheme(darkTheme = false) {
                    renderedFontScale = LocalDensity.current.fontScale
                }
            }
        }
        compose.waitForIdle()
        assertEquals(MAX_SUPPORTED_FONT_SCALE, renderedFontScale, 0.001f)
    }

    @Test
    fun normalSystemFontScaleIsKept() {
        var renderedFontScale = 0f
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 1.15f)) {
                DhikrTheme(darkTheme = false) {
                    renderedFontScale = LocalDensity.current.fontScale
                }
            }
        }
        compose.waitForIdle()
        assertEquals(1.15f, renderedFontScale, 0.001f)
    }
}
