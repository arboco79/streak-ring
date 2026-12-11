package de.zeitseit.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ColorMathTest {

    private fun close(expected: Int, actual: Int) {
        for (shift in listOf(16, 8, 0)) {
            val e = expected shr shift and 0xFF
            val a = actual shr shift and 0xFF
            assertTrue("%08X vs %08X".format(expected, actual), abs(e - a) <= 1)
        }
        assertEquals(0xFF, actual ushr 24)
    }

    @Test fun `presets survive a round trip through hsv`() {
        WidgetTheme.PRESETS.forEach { (_, c) -> close(c, hsvToArgb(argbToHsv(c))) }
    }

    @Test fun `black white and grey survive a round trip`() {
        listOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF808080.toInt()).forEach {
            close(it, hsvToArgb(argbToHsv(it)))
        }
    }

    @Test fun `pure colours`() {
        assertEquals(0f, argbToHsv(0xFFFF0000.toInt()).h, 0.01f)
        assertEquals(0xFF00FF00.toInt(), hsvToArgb(Hsv(120f, 1f, 1f)))
        assertEquals(0xFF0000FF.toInt(), hsvToArgb(Hsv(240f, 1f, 1f)))
    }

    @Test fun `hex parsing`() {
        assertEquals(0xFFF28C38.toInt(), parseHex("#F28C38"))
        assertEquals(0xFFF28C38.toInt(), parseHex("f28c38"))
        assertEquals(0xFFF28C38.toInt(), parseHex(" #F28C38 "))
        assertNull(parseHex("#F28C3"))
        assertNull(parseHex("#GGGGGG"))
        assertNull(parseHex(""))
        assertEquals("#F28C38", toHex(0xFFF28C38.toInt()))
    }

    @Test fun `light accents get a dark glyph`() {
        // Yellow and the default orange are too light for white (contrast < 3:1).
        assertTrue(needsDarkContent(0xFFF5B700.toInt()))
        assertTrue(needsDarkContent(0xFFF28C38.toInt()))
        assertTrue(needsDarkContent(0xFFFFFFFF.toInt()))
        assertFalse(needsDarkContent(0xFF3B82F6.toInt()))
        assertFalse(needsDarkContent(0xFF7C16CD.toInt()))
        assertFalse(needsDarkContent(0xFF000000.toInt()))
    }
}
