package de.zeitseit.widget

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

const val MODE_TAG = "tag"
const val MODE_ZIEL = "ziel"

/** Einheit eines selbst gewählten Ziels. Monate und Jahre zählen nach dem Kalender. */
enum class GoalUnit(val plural: P, val dative: P) {
    DAYS(P.GOAL_DAYS, P.GOAL_DAYS_DATIVE),
    WEEKS(P.GOAL_WEEKS, P.GOAL_WEEKS_DATIVE),
    MONTHS(P.GOAL_MONTHS, P.GOAL_MONTHS_DATIVE),
    YEARS(P.GOAL_YEARS, P.GOAL_YEARS_DATIVE),
}

/** Selbst gewähltes Ziel eines Widgets, z. B. 90 Tage oder 6 Monate. */
data class Goal(val amount: Int, val unit: GoalUnit) {
    /** "90 Tage", "1 week" */
    fun label(words: TimeWords): String = words.plural(unit.plural, amount)

    /** "90 Tagen" – für "von …" */
    fun labelDative(words: TimeWords): String = words.plural(unit.dative, amount)

    /** Zeitpunkt, an dem das Ziel erreicht ist. */
    fun endMs(start: Long, zone: ZoneId): Long {
        // Tage und Wochen als feste 24 Stunden – wie der Tageszähler des Widgets, sonst
        // verschiebt die Zeitumstellung das Ziel um eine Stunde. Monate und Jahre nach Kalender.
        val s = Instant.ofEpochMilli(start).atZone(zone)
        return when (unit) {
            GoalUnit.DAYS -> start + amount * TimeFormat.D
            GoalUnit.WEEKS -> start + amount * 7 * TimeFormat.D
            GoalUnit.MONTHS -> s.plusMonths(amount.toLong()).toInstant().toEpochMilli()
            GoalUnit.YEARS -> s.plusYears(amount.toLong()).toInstant().toEpochMilli()
        }
    }

    companion object {
        const val MAX_AMOUNT = 9999
    }
}

/** Alles, was ein Widget zum Zeichnen braucht. */
data class RingState(
    val frac: Float,   // Füllgrad des Rings 0..1
    val big: String,   // Text in der Ringmitte, z. B. "4T" oder "58%"
    val label: String, // kleine Zeile unter der Ringmitte, z. B. "Tage" oder "von 1 Woche"
    val main: String,  // Hauptzeile, z. B. "4 T 2 Std 25 Min"
    val sub: String,   // Zusatzzeile, z. B. "noch 21 Std 35 Min bis Tag 5"
    val hm: String,    // Stunden:Minuten im laufenden Tag, z. B. "02:25"
)

object TimeFormat {
    const val D = 86_400_000L
    const val H = 3_600_000L
    const val M = 60_000L

    /** Automatische Ziele: Länge in Tagen und wie sie heißen (z. B. 14 Tage = "2 Wochen"). */
    private data class AutoGoal(val days: Int, val goal: Goal)

    private val GOALS = listOf(
        AutoGoal(7, Goal(1, GoalUnit.WEEKS)), AutoGoal(14, Goal(2, GoalUnit.WEEKS)),
        AutoGoal(30, Goal(30, GoalUnit.DAYS)), AutoGoal(50, Goal(50, GoalUnit.DAYS)),
        AutoGoal(100, Goal(100, GoalUnit.DAYS)), AutoGoal(200, Goal(200, GoalUnit.DAYS)),
        AutoGoal(365, Goal(1, GoalUnit.YEARS)), AutoGoal(500, Goal(500, GoalUnit.DAYS)),
        AutoGoal(730, Goal(2, GoalUnit.YEARS)), AutoGoal(1000, Goal(1000, GoalUnit.DAYS)),
    )

    /** Datum und Uhrzeit im Format der Sprache, z. B. "22.11.2026, 08:00" oder "Nov 22, 2026, 8:00 AM". */
    fun formatDateTime(ms: Long, words: TimeWords, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(ms).atZone(zone).format(
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(words.locale),
        )

    /** Setzt Einheiten zusammen und lässt Nullen weg; ist alles 0, bleibt "0 Min". */
    private fun join(words: TimeWords, vararg parts: Pair<W, Long>): String =
        parts.filter { it.second != 0L }
            .joinToString(" ") { words.text(it.first, it.second) }
            .ifEmpty { words.text(W.MINUTES_SHORT, 0L) }

    private fun autoGoal(diff: Long, main: String, hm: String, words: TimeWords): RingState {
        val auto = GOALS.firstOrNull { diff < it.days * D } ?: run {
            val years = (diff / (365 * D) + 1).toInt()
            AutoGoal(years * 365, Goal(years, GoalUnit.YEARS))
        }
        val goalMs = auto.days * D
        val frac = diff.toFloat() / goalMs
        return RingState(
            frac = frac,
            big = "${(frac * 100).toInt()}%",
            label = words.text(W.OF_GOAL, auto.goal.labelDative(words)),
            main = main,
            sub = words.text(W.GOAL_SUB, auto.goal.label(words), span(goalMs - diff, words)),
            hm = hm,
        )
    }

    /** Kurze Dauer: "3 T 5 Std" oder "5 Std 12 Min", Nullen fallen weg. */
    fun span(ms: Long, words: TimeWords): String {
        val v = ms.coerceAtLeast(0)
        return if (v >= D) {
            join(words, W.DAYS_SHORT to v / D, W.HOURS_SHORT to v % D / H)
        } else {
            join(words, W.HOURS_SHORT to v / H, W.MINUTES_SHORT to v % H / M)
        }
    }

    /** Wächst mit: Std/Min → Tage → Monate → Jahre (die drei größten Einheiten, Nullen fallen weg). */
    fun human(start: Long, now: Long, words: TimeWords, zone: ZoneId = ZoneId.systemDefault()): String {
        val diff = (now - start).coerceAtLeast(0)
        val s = Instant.ofEpochMilli(start).atZone(zone)
        val n = Instant.ofEpochMilli(now).atZone(zone)
        val months = ChronoUnit.MONTHS.between(s, n).coerceAtLeast(0)
        val rest = Duration.between(s.plusMonths(months), n).toMillis().coerceAtLeast(0)
        val days = rest / D
        val hours = rest % D / H
        return when {
            months >= 12 -> join(words, W.YEARS_SHORT to months / 12, W.MONTHS_SHORT to months % 12, W.DAYS_SHORT to days)
            months >= 1 -> join(words, W.MONTHS_SHORT to months, W.DAYS_SHORT to days, W.HOURS_SHORT to hours)
            diff >= D -> join(words, W.DAYS_SHORT to diff / D, W.HOURS_SHORT to diff % D / H, W.MINUTES_SHORT to diff % H / M)
            else -> join(words, W.HOURS_SHORT to diff / H, W.MINUTES_SHORT to diff % H / M)
        }
    }

    fun state(
        start: Long,
        now: Long,
        mode: String,
        words: TimeWords,
        zone: ZoneId = ZoneId.systemDefault(),
        goal: Goal? = null,
    ): RingState {
        if (now < start) {
            return RingState(
                frac = 0f, big = "–", label = words.text(W.STARTS),
                main = words.text(W.START_AT, formatDateTime(start, words, zone)),
                sub = words.text(W.START_IN, span(start - now, words)), hm = "--:--",
            )
        }
        val diff = now - start
        val d = diff / D
        val hm = String.format(Locale.ROOT, "%02d:%02d", diff % D / H, diff % H / M)
        val main = human(start, now, words, zone)

        return if (mode == MODE_ZIEL) {
            val goalEnd = goal?.endMs(start, zone)
            when {
                // Eigenes Ziel noch nicht erreicht
                goal != null && goalEnd != null && now < goalEnd -> {
                    val goalMs = goalEnd - start
                    val frac = diff.toFloat() / goalMs
                    RingState(
                        frac = frac,
                        big = "${(frac * 100).toInt()}%",
                        label = words.text(W.OF_GOAL, goal.labelDative(words)),
                        main = main,
                        sub = words.text(W.GOAL_SUB, goal.label(words), span(goalEnd - now, words)),
                        hm = hm,
                    )
                }
                // Eigenes Ziel erreicht: einen Tag lang feiern, danach automatisch weiter
                goal != null && goalEnd != null && now < goalEnd + D -> RingState(
                    frac = 1f,
                    big = "✓",
                    label = words.text(W.GOAL_REACHED),
                    main = main,
                    sub = words.text(W.GOAL_DONE, goal.label(words)),
                    hm = hm,
                )
                else -> autoGoal(diff, main, hm, words)
            }
        } else {
            RingState(
                frac = (diff % D).toFloat() / D,
                big = words.text(W.DAYS_SHORT, d),
                label = words.plural(P.DAY_LABEL, d.toInt()),
                main = main,
                sub = words.text(W.UNTIL_NEXT_DAY, span(D - diff % D, words), d + 1),
                hm = hm,
            )
        }
    }
}
