package de.zeitseit.widget

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import java.util.Locale

/** Texts used by [TimeFormat]. Resource name = enum name in lower case. */
enum class W {
    YEARS_SHORT, MONTHS_SHORT, DAYS_SHORT, HOURS_SHORT, MINUTES_SHORT,
    OF_GOAL, GOAL_SUB, GOAL_REACHED, GOAL_DONE, UNTIL_NEXT_DAY,
    STARTS, START_AT, START_IN, SINCE,
}

/** Plurals used by [TimeFormat]. Resource name = enum name in lower case. */
enum class P {
    DAY_LABEL,
    GOAL_DAYS, GOAL_WEEKS, GOAL_MONTHS, GOAL_YEARS,
    GOAL_DAYS_DATIVE, GOAL_WEEKS_DATIVE, GOAL_MONTHS_DATIVE, GOAL_YEARS_DATIVE,
}

/**
 * Source of the words [TimeFormat] puts together. Keeps TimeFormat free of Android, so it can be
 * unit-tested on the JVM against the real string files.
 */
interface TimeWords {
    val locale: Locale
    fun text(key: W, vararg args: Any): String
    fun plural(key: P, count: Int): String
}

/** Name of a goal unit for the unit chips ("Days", "Weeks", …). */
@get:StringRes
val GoalUnit.nameRes: Int
    get() = when (this) {
        GoalUnit.DAYS -> R.string.unit_days
        GoalUnit.WEEKS -> R.string.unit_weeks
        GoalUnit.MONTHS -> R.string.unit_months
        GoalUnit.YEARS -> R.string.unit_years
    }

/**
 * The language the app's texts are actually shown in: "en" or "de". On a phone set to, say,
 * Japanese, Android serves the English texts but keeps Japanese as the configured locale.
 */
fun contentLocale(context: Context): Locale =
    Locale.forLanguageTag(context.getString(R.string.content_locale))

/**
 * TimeWords from the app's resources. Plurals, digits and date formats follow the language
 * of the texts ([contentLocale]), not the system language, so a Japanese phone gets
 * "1 week" (not "1 weeks") and Latin digits.
 */
class ResTimeWords(context: Context) : TimeWords {
    override val locale: Locale = contentLocale(context)
    private val res = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply { setLocale(locale) },
    ).resources

    override fun text(key: W, vararg args: Any): String = res.getString(
        when (key) {
            W.YEARS_SHORT -> R.string.years_short
            W.MONTHS_SHORT -> R.string.months_short
            W.DAYS_SHORT -> R.string.days_short
            W.HOURS_SHORT -> R.string.hours_short
            W.MINUTES_SHORT -> R.string.minutes_short
            W.OF_GOAL -> R.string.of_goal
            W.GOAL_SUB -> R.string.goal_sub
            W.GOAL_REACHED -> R.string.goal_reached
            W.GOAL_DONE -> R.string.goal_done
            W.UNTIL_NEXT_DAY -> R.string.until_next_day
            W.STARTS -> R.string.starts
            W.START_AT -> R.string.start_at
            W.START_IN -> R.string.start_in
            W.SINCE -> R.string.since
        },
        *args,
    )

    override fun plural(key: P, count: Int): String = res.getQuantityString(
        when (key) {
            P.DAY_LABEL -> R.plurals.day_label
            P.GOAL_DAYS -> R.plurals.goal_days
            P.GOAL_WEEKS -> R.plurals.goal_weeks
            P.GOAL_MONTHS -> R.plurals.goal_months
            P.GOAL_YEARS -> R.plurals.goal_years
            P.GOAL_DAYS_DATIVE -> R.plurals.goal_days_dative
            P.GOAL_WEEKS_DATIVE -> R.plurals.goal_weeks_dative
            P.GOAL_MONTHS_DATIVE -> R.plurals.goal_months_dative
            P.GOAL_YEARS_DATIVE -> R.plurals.goal_years_dative
        },
        count,
        count,
    )
}
