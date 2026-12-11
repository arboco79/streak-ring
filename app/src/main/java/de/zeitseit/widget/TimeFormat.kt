package de.zeitseit.widget

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

const val MODE_TAG = "tag"
const val MODE_ZIEL = "ziel"

/** Einheit eines selbst gewählten Ziels. Monate und Jahre zählen nach dem Kalender. */
enum class GoalUnit(val one: String, val many: String, val manyDative: String) {
    DAYS("Tag", "Tage", "Tagen"),
    WEEKS("Woche", "Wochen", "Wochen"),
    MONTHS("Monat", "Monate", "Monaten"),
    YEARS("Jahr", "Jahre", "Jahren"),
}

/** Selbst gewähltes Ziel eines Widgets, z. B. 90 Tage oder 6 Monate. */
data class Goal(val amount: Int, val unit: GoalUnit) {
    /** "90 Tage", "1 Woche" */
    val label: String get() = "$amount ${if (amount == 1) unit.one else unit.many}"

    /** "90 Tagen", "1 Woche" – für "von …" */
    val labelDative: String get() = "$amount ${if (amount == 1) unit.one else unit.manyDative}"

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

    val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm")

    /** Automatische Ziele in Tagen, mit Anzeige ("Ziel 1 Woche") und Dativ ("von 1 Woche"). */
    private data class AutoGoal(val days: Int, val label: String, val dative: String)

    private val GOALS = listOf(
        AutoGoal(7, "1 Woche", "1 Woche"), AutoGoal(14, "2 Wochen", "2 Wochen"),
        AutoGoal(30, "30 Tage", "30 Tagen"), AutoGoal(50, "50 Tage", "50 Tagen"),
        AutoGoal(100, "100 Tage", "100 Tagen"), AutoGoal(200, "200 Tage", "200 Tagen"),
        AutoGoal(365, "1 Jahr", "1 Jahr"), AutoGoal(500, "500 Tage", "500 Tagen"),
        AutoGoal(730, "2 Jahre", "2 Jahren"), AutoGoal(1000, "1000 Tage", "1000 Tagen"),
    )

    fun formatDateTime(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(ms).atZone(zone).format(DATE_TIME)

    private fun autoGoal(diff: Long, main: String, hm: String): RingState {
        val goal = GOALS.firstOrNull { diff < it.days * D } ?: run {
            val years = diff / (365 * D) + 1
            AutoGoal((years * 365).toInt(), "$years Jahre", "$years Jahren")
        }
        val goalMs = goal.days * D
        val frac = diff.toFloat() / goalMs
        return RingState(
            frac = frac,
            big = "${(frac * 100).toInt()}%",
            label = "von ${goal.dative}",
            main = main,
            sub = "Ziel ${goal.label} · noch ${span(goalMs - diff)}",
            hm = hm,
        )
    }

    /** Kurze Dauer: "3 T 5 Std" oder "5 Std 12 Min". */
    fun span(ms: Long): String {
        val v = ms.coerceAtLeast(0)
        return if (v >= D) "${v / D} T ${v % D / H} Std" else "${v / H} Std ${v % H / M} Min"
    }

    /** Wächst mit: Std/Min → Tage → Monate → Jahre (immer die drei größten sinnvollen Einheiten). */
    fun human(start: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val diff = (now - start).coerceAtLeast(0)
        val s = Instant.ofEpochMilli(start).atZone(zone)
        val n = Instant.ofEpochMilli(now).atZone(zone)
        val months = ChronoUnit.MONTHS.between(s, n).coerceAtLeast(0)
        val rest = Duration.between(s.plusMonths(months), n).toMillis().coerceAtLeast(0)
        val days = rest / D
        val hours = rest % D / H
        return when {
            months >= 12 -> "${months / 12} J ${months % 12} Mon $days T"
            months >= 1 -> "$months Mon $days T $hours Std"
            diff >= D -> "${diff / D} T ${diff % D / H} Std ${diff % H / M} Min"
            else -> "${diff / H} Std ${diff % H / M} Min"
        }
    }

    fun state(
        start: Long,
        now: Long,
        mode: String,
        zone: ZoneId = ZoneId.systemDefault(),
        goal: Goal? = null,
    ): RingState {
        if (now < start) {
            return RingState(
                frac = 0f, big = "–", label = "startet",
                main = "Start ${formatDateTime(start, zone)}",
                sub = "in ${span(start - now)}", hm = "--:--",
            )
        }
        val diff = now - start
        val d = diff / D
        val hm = "%02d:%02d".format(diff % D / H, diff % H / M)
        val main = human(start, now, zone)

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
                        label = "von ${goal.labelDative}",
                        main = main,
                        sub = "Ziel ${goal.label} · noch ${span(goalEnd - now)}",
                        hm = hm,
                    )
                }
                // Eigenes Ziel erreicht: einen Tag lang feiern, danach automatisch weiter
                goal != null && goalEnd != null && now < goalEnd + D -> RingState(
                    frac = 1f,
                    big = "✓",
                    label = "Ziel erreicht",
                    main = main,
                    sub = "${goal.label} geschafft",
                    hm = hm,
                )
                else -> autoGoal(diff, main, hm)
            }
        } else {
            RingState(
                frac = (diff % D).toFloat() / D,
                big = "${d}T",
                label = if (d == 1L) "Tag" else "Tage",
                main = main,
                sub = "noch ${span(D - diff % D)} bis Tag ${d + 1}",
                hm = hm,
            )
        }
    }
}
