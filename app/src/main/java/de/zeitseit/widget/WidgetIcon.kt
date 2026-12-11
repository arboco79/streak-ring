package de.zeitseit.widget

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/**
 * Optional icon shown before a widget's label. [id] is what gets stored in the widget's
 * preferences, so it must never change. Icons: Material Symbols Rounded (Apache 2.0).
 */
enum class WidgetIcon(val id: String, @DrawableRes val drawable: Int, @StringRes val label: Int) {
    SMOKE_FREE("smoke_free", R.drawable.ic_streak_smoke_free, R.string.icon_smoke_free),
    VAPING_ROOMS("vaping_rooms", R.drawable.ic_streak_vaping_rooms, R.string.icon_vaping_rooms),
    NO_DRINKS("no_drinks", R.drawable.ic_streak_no_drinks, R.string.icon_no_drinks),
    MEDICATION("medication", R.drawable.ic_streak_medication, R.string.icon_medication),
    PILL("pill", R.drawable.ic_streak_pill, R.string.icon_pill),
    SYRINGE("syringe", R.drawable.ic_streak_syringe, R.string.icon_syringe),
    CASINO("casino", R.drawable.ic_streak_casino, R.string.icon_casino),
    SPORTS_ESPORTS("sports_esports", R.drawable.ic_streak_sports_esports, R.string.icon_sports_esports),
    SMARTPHONE("smartphone", R.drawable.ic_streak_smartphone, R.string.icon_smartphone),
    COOKIE("cookie", R.drawable.ic_streak_cookie, R.string.icon_cookie),
    FASTFOOD("fastfood", R.drawable.ic_streak_fastfood, R.string.icon_fastfood),
    COFFEE("coffee", R.drawable.ic_streak_coffee, R.string.icon_coffee),
    FITNESS_CENTER("fitness_center", R.drawable.ic_streak_fitness_center, R.string.icon_fitness_center),
    HEALING("healing", R.drawable.ic_streak_healing, R.string.icon_healing),
    FAVORITE("favorite", R.drawable.ic_streak_favorite, R.string.icon_favorite),
    CHILD_CARE("child_care", R.drawable.ic_streak_child_care, R.string.icon_child_care),
    PETS("pets", R.drawable.ic_streak_pets, R.string.icon_pets),
    WORK("work", R.drawable.ic_streak_work, R.string.icon_work),
    STAR("star", R.drawable.ic_streak_star, R.string.icon_star),
    FLAG("flag", R.drawable.ic_streak_flag, R.string.icon_flag),
    ;

    companion object {
        private val byId = entries.associateBy { it.id }

        /** Icon for a stored id; null for no icon or an id this version does not know. */
        fun fromId(id: String?): WidgetIcon? = id?.let { byId[it] }
    }
}
