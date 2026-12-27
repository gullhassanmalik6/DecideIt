package com.decideit.app.feature.wheel

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class WheelColorsTest {
    @Test
    fun allWheelLabelsMeetContrastTarget() {
        WheelColors.palettes.forEach { palette ->
            palette.colors.forEach { color ->
                assertTrue(androidx.core.graphics.ColorUtils.calculateContrast(WheelColors.textOn(color), color) >= 4.5)
            }
        }
    }

    @Test
    fun palettesAreDistinctAndWrapIndexes() {
        assertEquals(4, WheelColors.paletteCount())
        assertNotEquals(WheelColors.color(0, 0), WheelColors.color(1, 0))
        assertEquals(WheelColors.color(0, 0), WheelColors.color(0, 12))
        assertTrue(WheelColors.textOn(0xFFFFFFFF.toInt()) != WheelColors.textOn(0xFF000000.toInt()))
    }
}
