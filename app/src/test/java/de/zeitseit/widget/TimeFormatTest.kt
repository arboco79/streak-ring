package de.zeitseit.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class TimeFormatTest {

    private val zone: ZoneId = ZoneId.of("Europe/Berlin")

    private fun ms(y: Int, mo: Int, d: Int, h: Int = 0, mi: Int = 0): Long =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant().toEpochMilli()

    // ── human() ─────────────────────────────────────────────

    @Test fun `under one day shows hours and minutes`() {
        assertEquals("2 Std 25 Min", TimeFormat.human(ms(2026, 3, 1, 10), ms(2026, 3, 1, 12, 25), zone))
    }

    @Test fun `several days show days hours minutes`() {
        assertEquals("4 T 2 Std 25 Min", TimeFormat.human(ms(2026, 3, 1, 10), ms(2026, 3, 5, 12, 25), zone))
    }

    @Test fun `months follow the calendar`() {
        assertEquals("1 Mon 15 T 5 Std", TimeFormat.human(ms(2026, 1, 10, 8), ms(2026, 2, 25, 13), zone))
    }

    @Test fun `years show years months days`() {
        assertEquals("1 J 2 Mon 3 T", TimeFormat.human(ms(2025, 1, 1), ms(2026, 3, 4), zone))
    }

    @Test fun `month starting on the 31st completes only after the month end`() {
        // java.time: 31.01. → 28.02. ist noch kein voller Monat, ab 01.03. schon
        assertEquals("28 T 0 Std 0 Min", TimeFormat.human(ms(2026, 1, 31), ms(2026, 2, 28), zone))
        assertEquals("1 Mon 1 T 0 Std", TimeFormat.human(ms(2026, 1, 31), ms(2026, 3, 1), zone))
    }

    @Test fun `start in the future never gives negative values`() {
        assertEquals("0 Std 0 Min", TimeFormat.human(ms(2026, 3, 2), ms(2026, 3, 1), zone))
    }

    // ── span() ──────────────────────────────────────────────

    @Test fun `span formats short and long durations`() {
        assertEquals("5 Std 12 Min", TimeFormat.span(5 * TimeFormat.H + 12 * TimeFormat.M))
        assertEquals("3 T 5 Std", TimeFormat.span(3 * TimeFormat.D + 5 * TimeFormat.H))
        assertEquals("0 Std 0 Min", TimeFormat.span(-1))
    }

    // ── state() Tag-Ansicht ─────────────────────────────────

    @Test fun `day mode fills the ring within the current day`() {
        val s = TimeFormat.state(ms(2026, 3, 1, 0), ms(2026, 3, 5, 6), MODE_TAG, zone)
        assertEquals("4T", s.big)
        assertEquals("Tage", s.label)
        assertEquals(0.25f, s.frac, 0.0001f)
        assertEquals("06:00", s.hm)
        assertEquals("noch 18 Std 0 Min bis Tag 5", s.sub)
    }

    @Test fun `day mode uses singular for one day`() {
        assertEquals("Tag", TimeFormat.state(ms(2026, 3, 1), ms(2026, 3, 2, 1), MODE_TAG, zone).label)
    }

    @Test fun `future start shows countdown`() {
        val s = TimeFormat.state(ms(2026, 3, 2, 12), ms(2026, 3, 1, 10), MODE_TAG, zone)
        assertEquals(0f, s.frac)
        assertEquals("startet", s.label)
        assertEquals("in 1 T 2 Std", s.sub)
    }

    // ── state() Meilenstein-Ansicht ─────────────────────────

    @Test fun `milestone picks the next goal`() {
        val s = TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 11), MODE_ZIEL, zone) // 10 Tage
        assertEquals("von 2 Wochen", s.label)
        assertEquals("71%", s.big)
    }

    @Test fun `milestone beyond the list counts in years`() {
        val start = 0L
        val now = 1100L * TimeFormat.D
        val s = TimeFormat.state(start, now, MODE_ZIEL, ZoneId.of("UTC"))
        assertEquals("von 4 Jahre", s.label)
        assertTrue(s.frac in 0f..1f)
    }

    @Test fun `milestone ring never exceeds full`() {
        for (days in 0..1500 step 7) {
            val s = TimeFormat.state(0L, days * TimeFormat.D, MODE_ZIEL, ZoneId.of("UTC"))
            assertTrue("Tag $days: ${s.frac}", s.frac in 0f..1f)
        }
    }
}
