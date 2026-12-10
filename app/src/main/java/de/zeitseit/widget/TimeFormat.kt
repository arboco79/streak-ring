package de.zeitseit.widget

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

const val MODE_TAG = "tag"
const val MODE_ZIEL = "ziel"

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

    private val GOALS = listOf(
        7 to "1 Woche", 14 to "2 Wochen", 30 to "30 Tage", 50 to "50 Tage",
        100 to "100 Tage", 200 to "200 Tage", 365 to "1 Jahr", 500 to "500 Tage",
        730 to "2 Jahre", 1000 to "1000 Tage",
    )

    fun formatDateTime(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(ms).atZone(zone).format(DATE_TIME)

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

    fun state(start: Long, now: Long, mode: String, zone: ZoneId = ZoneId.systemDefault()): RingState {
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
            val goal = GOALS.firstOrNull { diff < it.first * D } ?: run {
                val years = diff / (365 * D) + 1
                (years * 365).toInt() to "$years Jahre"
            }
            val goalMs = goal.first * D
            val frac = diff.toFloat() / goalMs
            RingState(
                frac = frac,
                big = "${(frac * 100).toInt()}%",
                label = "von ${goal.second}",
                main = main,
                sub = "Ziel ${goal.second} · noch ${span(goalMs - diff)}",
                hm = hm,
            )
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
