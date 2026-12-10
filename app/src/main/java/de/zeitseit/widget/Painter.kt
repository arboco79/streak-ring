package de.zeitseit.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader

/** Farben des Designs (helles Glas, Ring in Orange). */
object Palette {
    val ACCENT = 0xFFF28C38.toInt()
    val TRACK = 0x1A111418          // 10 % Schwarz
    val GLASS = 0xB3FFFFFF.toInt()  // Weiß, 70 % deckend
    val RIM_TOP = 0xD9FFFFFF.toInt()
    val RIM_BOTTOM = 0x40FFFFFF
    val FG = 0xFF111418.toInt()
    val SUB = 0xFF3A414C.toInt()
    val DOT_OFF = 0x2E111418
}

/** Zeichnet Ring und Glasfläche als Bitmaps – Widgets selbst können keine Bögen zeichnen. */
object Painter {

    fun ring(sizePx: Int, strokePx: Float, frac: Float): Bitmap {
        val size = sizePx.coerceAtLeast(8)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
        }
        val inset = strokePx / 2f
        val r = RectF(inset, inset, size - inset, size - inset)
        p.color = Palette.TRACK
        c.drawOval(r, p)
        val f = frac.coerceIn(0f, 1f)
        if (f > 0f) {
            p.color = Palette.ACCENT
            c.drawArc(r, -90f, 360f * f, false, p)
        }
        return bmp
    }

    /** Milchglas: 70 % Weiß, dazu ein Lichtrand, der nach unten ausläuft. */
    fun glass(wPx: Int, hPx: Int, radiusPx: Float, rimPx: Float): Bitmap {
        val w = wPx.coerceAtLeast(8)
        val h = hPx.coerceAtLeast(8)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val half = rimPx / 2f
        val rect = RectF(half, half, w - half, h - half)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.GLASS }
        c.drawRoundRect(rect, radiusPx, radiusPx, fill)

        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = rimPx
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Palette.RIM_TOP, Palette.RIM_BOTTOM, Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(rect, radiusPx, radiusPx, rim)
        return bmp
    }
}
