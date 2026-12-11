package de.zeitseit.widget

import kotlin.math.abs
import kotlin.math.roundToInt

/** Colour as hue (0–360), saturation (0–1) and value/brightness (0–1). */
data class Hsv(val h: Float, val s: Float, val v: Float)

/** ARGB → HSV. Greys get hue 0 and saturation 0. */
fun argbToHsv(argb: Int): Hsv {
    val r = (argb shr 16 and 0xFF) / 255f
    val g = (argb shr 8 and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val d = max - min
    val h = when {
        d == 0f -> 0f
        max == r -> 60f * (((g - b) / d) % 6f)
        max == g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }.let { if (it < 0f) it + 360f else it }
    return Hsv(h, if (max == 0f) 0f else d / max, max)
}

/** HSV → opaque ARGB. */
fun hsvToArgb(hsv: Hsv): Int {
    val h = ((hsv.h % 360f) + 360f) % 360f
    val c = hsv.v * hsv.s
    val x = c * (1 - abs((h / 60f) % 2f - 1))
    val m = hsv.v - c
    val (r, g, b) = when ((h / 60f).toInt()) {
        0 -> Triple(c, x, 0f)
        1 -> Triple(x, c, 0f)
        2 -> Triple(0f, c, x)
        3 -> Triple(0f, x, c)
        4 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    fun ch(v: Float) = ((v + m) * 255f).roundToInt().coerceIn(0, 255)
    return (0xFF shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
}

/** "#F28C38" or "F28C38" → opaque colour; null if not exactly six hex digits. */
internal fun parseHex(text: String): Int? {
    val clean = text.trim().removePrefix("#")
    if (clean.length != 6 || clean.any { it.lowercaseChar() !in "0123456789abcdef" }) return null
    return (0xFF000000.toInt()) or clean.toInt(16)
}

/** Colour → "#F28C38". */
internal fun toHex(color: Int): String = "#%06X".format(color and 0xFFFFFF)

/** WCAG relative luminance of an ARGB colour (0 = black, 1 = white). */
internal fun luminance(argb: Int): Float {
    fun lin(c: Int): Float {
        val v = c / 255f
        return if (v <= 0.04045f) v / 12.92f else Math.pow(((v + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    }
    return 0.2126f * lin(argb shr 16 and 0xFF) + 0.7152f * lin(argb shr 8 and 0xFF) + 0.0722f * lin(argb and 0xFF)
}

/**
 * True if white content on [argb] would fall below 3:1 contrast (WCAG non-text),
 * so a dark glyph should be used instead.
 */
internal fun needsDarkContent(argb: Int): Boolean = 1.05f / (luminance(argb) + 0.05f) < 3f
