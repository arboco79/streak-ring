package de.zeitseit.widget

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.datastore.preferences.core.Preferences

/** Setzt die Deckkraft (0–100 %) einer ARGB-Farbe. */
fun withAlpha(color: Int, percent: Int): Int =
    (color and 0x00FFFFFF) or ((percent.coerceIn(0, 100) * 255 / 100) shl 24)

/** Aussehen eines Widgets – wird pro Widget gespeichert und in der App eingestellt. */
data class WidgetTheme(
    val accent: Int = DEFAULT_ACCENT,
    val dark: Boolean = false,
    val alpha: Int = DEFAULT_ALPHA,
) {
    val glass: Int get() = withAlpha(if (dark) 0xFF111418.toInt() else 0xFFFFFFFF.toInt(), alpha)
    val rimTop: Int get() = if (dark) 0x40FFFFFF else 0xD9FFFFFF.toInt()
    val rimBottom: Int get() = if (dark) 0x0DFFFFFF else 0x40FFFFFF
    val track: Int get() = if (dark) 0x24FFFFFF else 0x1A111418
    val fg: Int get() = if (dark) 0xFFF5F5F5.toInt() else 0xFF111418.toInt()
    val sub: Int get() = if (dark) 0xFFB4BAC4.toInt() else 0xFF3A414C.toInt()
    val dotOff: Int get() = if (dark) 0x40FFFFFF else 0x2E111418

    companion object {
        val DEFAULT_ACCENT = 0xFFF28C38.toInt()
        const val DEFAULT_ALPHA = 70

        /** Vorgaben für die Ringfarbe (Name zu Farbe). */
        /** Preset ring colours: name resource and colour. */
        val PRESETS: List<Pair<Int, Int>> = listOf(
            R.string.color_orange to 0xFFF28C38.toInt(),
            R.string.color_red to 0xFFE5484D.toInt(),
            R.string.color_pink to 0xFFE93D82.toInt(),
            R.string.color_violet to 0xFF7C5CFF.toInt(),
            R.string.color_blue to 0xFF3B82F6.toInt(),
            R.string.color_teal to 0xFF1FA68E.toInt(),
            R.string.color_green to 0xFF46A758.toInt(),
            R.string.color_yellow to 0xFFF5B700.toInt(),
            R.string.color_gray to 0xFF6B7280.toInt(),
        )

        fun from(prefs: Preferences) = WidgetTheme(
            accent = prefs[Keys.ACCENT] ?: DEFAULT_ACCENT,
            dark = prefs[Keys.DARK] ?: false,
            alpha = prefs[Keys.ALPHA] ?: DEFAULT_ALPHA,
        )
    }
}

/** Zeichnet den Ring als kleine Bitmap – Widgets selbst können keine Bögen zeichnen. */
object Painter {

    fun ring(sizePx: Int, strokePx: Float, frac: Float, theme: WidgetTheme): Bitmap {
        val size = sizePx.coerceAtLeast(8)
        val bmp = createBitmap(size, size)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
        }
        val inset = strokePx / 2f
        val r = RectF(inset, inset, size - inset, size - inset)
        p.color = theme.track
        c.drawOval(r, p)
        val f = frac.coerceIn(0f, 1f)
        if (f > 0f) {
            p.color = theme.accent
            c.drawArc(r, -90f, 360f * f, false, p)
        }
        return bmp
    }

    /** Nur für Android 8–11 (dort kein Eckenradius in Widgets): Glasfläche in der gewählten Deckkraft, dazu ein Lichtrand, der nach unten ausläuft. */
    fun glass(wPx: Int, hPx: Int, radiusPx: Float, rimPx: Float, theme: WidgetTheme): Bitmap {
        val w = wPx.coerceAtLeast(8)
        val h = hPx.coerceAtLeast(8)
        val bmp = createBitmap(w, h)
        val c = Canvas(bmp)
        val half = rimPx / 2f
        val rect = RectF(half, half, w - half, h - half)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.glass }
        c.drawRoundRect(rect, radiusPx, radiusPx, fill)

        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = rimPx
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), theme.rimTop, theme.rimBottom, Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(rect, radiusPx, radiusPx, rim)
        return bmp
    }
}
