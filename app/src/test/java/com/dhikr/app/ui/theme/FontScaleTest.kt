package com.dhikr.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class FontScaleTest {

    @Test
    fun oversizedSystemFontScaleIsClampedToTheSupportedMaximum() {
        assertEquals(MAX_SUPPORTED_FONT_SCALE, effectiveFontScale(2.0f), 0.0001f)
        assertEquals(MAX_SUPPORTED_FONT_SCALE, effectiveFontScale(1.5f), 0.0001f)
        assertEquals(MAX_SUPPORTED_FONT_SCALE, effectiveFontScale(MAX_SUPPORTED_FONT_SCALE), 0.0001f)
    }

    @Test
    fun fontScaleWithinSupportedRangeIsKept() {
        assertEquals(1.0f, effectiveFontScale(1.0f), 0.0001f)
        assertEquals(1.15f, effectiveFontScale(1.15f), 0.0001f)
        assertEquals(1.3f, effectiveFontScale(1.3f), 0.0001f)
        assertEquals(0.85f, effectiveFontScale(0.85f), 0.0001f)
    }

    @Test
    fun invalidFontScaleFallsBackToDefault() {
        assertEquals(1.0f, effectiveFontScale(Float.NaN), 0.0001f)
        assertEquals(1.0f, effectiveFontScale(0f), 0.0001f)
        assertEquals(1.0f, effectiveFontScale(-1.5f), 0.0001f)
        assertEquals(1.0f, effectiveFontScale(Float.POSITIVE_INFINITY), 0.0001f)
    }
}
