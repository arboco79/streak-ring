package de.zeitseit.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import de.zeitseit.widget.XmlTimeWords.Companion.DE
import de.zeitseit.widget.XmlTimeWords.Companion.EN

class TimeFormatTest {

    private val zone: ZoneId = ZoneId.of("Europe/Berlin")

    private fun ms(y: Int, mo: Int, d: Int, h: Int = 0, mi: Int = 0): Long =
        LocalDateTime.of(y, mo, d, h, mi).atZone(zone).toInstant().toEpochMilli()

    // ── human() ─────────────────────────────────────────────

    @Test fun `under one day shows hours and minutes`() {
        assertEquals("2 Std 25 Min", TimeFormat.human(ms(2026, 3, 1, 10), ms(2026, 3, 1, 12, 25), DE, zone))
    }

    @Test fun `several days show days hours minutes`() {
        assertEquals("4 T 2 Std 25 Min", TimeFormat.human(ms(2026, 3, 1, 10), ms(2026, 3, 5, 12, 25), DE, zone))
    }

    @Test fun `months follow the calendar`() {
        assertEquals("1 Mon 15 T 5 Std", TimeFormat.human(ms(2026, 1, 10, 8), ms(2026, 2, 25, 13), DE, zone))
    }

    @Test fun `years show years months days`() {
        assertEquals("1 J 2 Mon 3 T", TimeFormat.human(ms(2025, 1, 1), ms(2026, 3, 4), DE, zone))
    }

    @Test fun `month starting on the 31st completes only after the month end`() {
        // java.time: 31.01. → 28.02. ist noch kein voller Monat, ab 01.03. schon
        assertEquals("28 T", TimeFormat.human(ms(2026, 1, 31), ms(2026, 2, 28), DE, zone))
        assertEquals("1 Mon 1 T", TimeFormat.human(ms(2026, 1, 31), ms(2026, 3, 1), DE, zone))
    }

    @Test fun `start in the future never gives negative values`() {
        assertEquals("0 Min", TimeFormat.human(ms(2026, 3, 2), ms(2026, 3, 1), DE, zone))
    }

    // ── span() ──────────────────────────────────────────────

    @Test fun `span formats short and long durations`() {
        assertEquals("5 Std 12 Min", TimeFormat.span(5 * TimeFormat.H + 12 * TimeFormat.M, DE))
        assertEquals("3 T 5 Std", TimeFormat.span(3 * TimeFormat.D + 5 * TimeFormat.H, DE))
        assertEquals("0 Min", TimeFormat.span(-1, DE))
        assertEquals("18 Std", TimeFormat.span(18 * TimeFormat.H, DE))
    }

    // ── state() Tag-Ansicht ─────────────────────────────────

    @Test fun `day mode fills the ring within the current day`() {
        val s = TimeFormat.state(ms(2026, 3, 1, 0), ms(2026, 3, 5, 6), MODE_TAG, DE, zone)
        assertEquals("4 T", s.big)
        assertEquals("Tage", s.label)
        assertEquals(0.25f, s.frac, 0.0001f)
        assertEquals("06:00", s.hm)
        assertEquals("noch 18 Std bis Tag 5", s.sub)
    }

    @Test fun `day mode uses singular for one day`() {
        assertEquals("Tag", TimeFormat.state(ms(2026, 3, 1), ms(2026, 3, 2, 1), MODE_TAG, DE, zone).label)
    }

    @Test fun `future start shows countdown`() {
        val s = TimeFormat.state(ms(2026, 3, 2, 12), ms(2026, 3, 1, 10), MODE_TAG, DE, zone)
        assertEquals(0f, s.frac)
        assertEquals("startet", s.label)
        assertEquals("in 1 T 2 Std", s.sub)
    }

    // ── state() Meilenstein-Ansicht ─────────────────────────

    @Test fun `milestone picks the next goal`() {
        val s = TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 11), MODE_ZIEL, DE, zone) // 10 Tage
        assertEquals("von 2 Wochen", s.label)
        assertEquals("71%", s.big)
    }

    @Test fun `milestone beyond the list counts in years`() {
        val start = 0L
        val now = 1100L * TimeFormat.D
        val s = TimeFormat.state(start, now, MODE_ZIEL, DE, ZoneId.of("UTC"))
        assertEquals("von 4 Jahren", s.label)
        assertTrue(s.frac in 0f..1f)
    }

    @Test fun `milestone ring never exceeds full`() {
        for (days in 0..1500 step 7) {
            val s = TimeFormat.state(0L, days * TimeFormat.D, MODE_ZIEL, DE, ZoneId.of("UTC"))
            assertTrue("Tag $days: ${s.frac}", s.frac in 0f..1f)
        }
    }

    // ── eigenes Ziel ────────────────────────────────────────

    @Test fun `automatic goals use the dative`() {
        val s = TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 21), MODE_ZIEL, DE, zone) // 20 Tage
        assertEquals("von 30 Tagen", s.label)
    }

    @Test fun `custom goal in days replaces the automatic one`() {
        val goal = Goal(90, GoalUnit.DAYS)
        val s = TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 11), MODE_ZIEL, DE, zone, goal) // 10 Tage
        assertEquals("von 90 Tagen", s.label)
        assertEquals("11%", s.big)
        assertEquals("Ziel 90 Tage · noch 80 T", s.sub)
    }

    @Test fun `custom goal in months follows the calendar`() {
        val goal = Goal(6, GoalUnit.MONTHS)
        // 1. Jan bis 1. Jul = 181 Tage; nach 1 Tag also 0 %
        val s = TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 2), MODE_ZIEL, DE, zone, goal)
        assertEquals("von 6 Monaten", s.label)
        assertEquals("0%", s.big)
        val half = TimeFormat.state(ms(2026, 1, 1), ms(2026, 4, 2, 12), MODE_ZIEL, DE, zone, goal) // Zeitumstellung im März eingerechnet
        assertEquals("50%", half.big)
    }

    @Test fun `singular goal labels`() {
        assertEquals("1 Woche", Goal(1, GoalUnit.WEEKS).label(DE))
        assertEquals("1 Monat", Goal(1, GoalUnit.MONTHS).label(DE))
        assertEquals("1 Jahr", Goal(1, GoalUnit.YEARS).label(DE))
        assertEquals("2 Jahre", Goal(2, GoalUnit.YEARS).label(DE))
        assertEquals("von 1 Tag", TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 1, 6), MODE_ZIEL, DE, zone, Goal(1, GoalUnit.DAYS)).label)
    }

    @Test fun `reached goal shows a full ring for one day`() {
        val goal = Goal(10, GoalUnit.DAYS)
        val s = TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 11, 5), MODE_ZIEL, DE, zone, goal)
        assertEquals(1f, s.frac)
        assertEquals("✓", s.big)
        assertEquals("Ziel erreicht", s.label)
        assertEquals("10 Tage geschafft", s.sub)
    }

    @Test fun `after the celebration day the automatic goals continue`() {
        val goal = Goal(10, GoalUnit.DAYS)
        val s = TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 13), MODE_ZIEL, DE, zone, goal) // 12 Tage
        assertEquals("von 2 Wochen", s.label)
    }

    @Test fun `day mode ignores the custom goal`() {
        val s = TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 3), MODE_TAG, DE, zone, Goal(90, GoalUnit.DAYS))
        assertEquals("2 T", s.big)
    }

    // ── zero units, dates, English ──────────────────────────

    @Test fun `whole years and months drop zero units`() {
        assertEquals("1 J", TimeFormat.human(ms(2025, 1, 1), ms(2026, 1, 1), DE, zone))
        assertEquals("1 J 3 T", TimeFormat.human(ms(2025, 1, 1), ms(2026, 1, 4), DE, zone))
        assertEquals("2 Std", TimeFormat.human(ms(2026, 3, 1, 10), ms(2026, 3, 1, 12), DE, zone))
    }

    @Test fun `dates use the German format`() {
        assertEquals("22.11.2026, 08:00", TimeFormat.formatDateTime(ms(2026, 11, 22, 8), DE, zone))
    }

    @Test fun `english texts`() {
        assertEquals("4 d 2 h 25 min", TimeFormat.human(ms(2026, 3, 1, 10), ms(2026, 3, 5, 12, 25), EN, zone))
        assertEquals("1 y 2 mo 3 d", TimeFormat.human(ms(2025, 1, 1), ms(2026, 3, 4), EN, zone))
        val day = TimeFormat.state(ms(2026, 3, 1, 0), ms(2026, 3, 5, 6), MODE_TAG, EN, zone)
        assertEquals("4 d", day.big)
        assertEquals("days", day.label)
        assertEquals("18 h left until day 5", day.sub)
        assertEquals("of 30 days", TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 21), MODE_ZIEL, EN, zone).label)
        val goal = TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 11), MODE_ZIEL, EN, zone, Goal(90, GoalUnit.DAYS))
        assertEquals("Goal 90 days · 80 d left", goal.sub)
        val done = TimeFormat.state(ms(2026, 1, 1), ms(2026, 1, 11, 5), MODE_ZIEL, EN, zone, Goal(10, GoalUnit.DAYS))
        assertEquals("Goal reached", done.label)
        assertEquals("10 days done", done.sub)
        assertEquals("1 week", Goal(1, GoalUnit.WEEKS).label(EN))
        assertTrue(TimeFormat.formatDateTime(ms(2026, 11, 22, 8), EN, zone).contains("2026"))
    }

    @Test fun `every key exists in both languages`() {
        for (words in listOf(DE, EN)) {
            W.entries.forEach { assertTrue("${words.locale}: ${it.name}", it.name.lowercase() in words.strings) }
            P.entries.forEach { assertTrue("${words.locale}: ${it.name}", it.name.lowercase() in words.plurals) }
        }
    }

    @Test fun `clock digits stay latin whatever the default locale`() {
        val old = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar-EG"))
            val s = TimeFormat.state(ms(2026, 3, 1, 0), ms(2026, 3, 5, 6), MODE_TAG, EN, zone)
            assertEquals("06:00", s.hm)
        } finally {
            java.util.Locale.setDefault(old)
        }
    }
}
