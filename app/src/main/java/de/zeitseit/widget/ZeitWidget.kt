package de.zeitseit.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.net.toUri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.ColorFilter
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

/** Pro Widget gespeicherte Werte. */
object Keys {
    val START = longPreferencesKey("start_ms")
    val TITLE = stringPreferencesKey("title")
    val MODE = stringPreferencesKey("mode")
    val ACCENT = intPreferencesKey("accent")
    val DARK = booleanPreferencesKey("dark")
    val ALPHA = intPreferencesKey("alpha")

    /** Eigenes Ziel; fehlt einer der beiden Werte, gelten die automatischen Ziele. */
    val GOAL_AMOUNT = intPreferencesKey("goal_amount")
    val GOAL_UNIT = stringPreferencesKey("goal_unit")

    /** Optional icon before the label ([WidgetIcon.id]); missing or unknown = no icon. */
    val ICON = stringPreferencesKey("icon")

    fun icon(prefs: Preferences): WidgetIcon? = WidgetIcon.fromId(prefs[ICON])

    fun goal(prefs: Preferences): Goal? {
        val amount = prefs[GOAL_AMOUNT] ?: return null
        val unit = prefs[GOAL_UNIT]?.let { name -> GoalUnit.entries.firstOrNull { it.name == name } } ?: return null
        return Goal(amount, unit)
    }
}

class ZeitWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            val prefs = currentState<Preferences>()
            val now by TickClock.now.collectAsState()
            WidgetContent(context, prefs, appWidgetId, now)
        }
    }
}

/**
 * Zeichnet Widgets direkt, ohne Glance-Session.
 *
 * Glance hält für jedes Widget eine Session in einem WorkManager-Job. Samsung (One UI) beendet
 * diesen Job wenige Sekunden, nachdem die App den Vordergrund verlässt ("background restriction"),
 * und verschiebt ihn auf unbestimmte Zeit – dann kommen Farbwechsel und Antippen nicht mehr an.
 * Hier wird die Oberfläche einmalig berechnet und sofort an den Launcher übergeben.
 */
object WidgetRenderer {
    suspend fun render(context: Context, glanceId: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        renderInternal(context, appWidgetId, glanceId)
    }

    suspend fun render(context: Context, appWidgetId: Int) {
        val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
        renderInternal(context, appWidgetId, glanceId)
    }

    private suspend fun renderInternal(context: Context, appWidgetId: Int, glanceId: GlanceId) {
        val manager = AppWidgetManager.getInstance(context)
        val views = ZeitWidget().compose(context, glanceId, options = manager.getAppWidgetOptions(appWidgetId))
        manager.updateAppWidget(appWidgetId, views)
    }
}

/** Antippen: zwischen Tag und Meilenstein wechseln. */
class ToggleModeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[Keys.MODE] = if (prefs[Keys.MODE] == MODE_ZIEL) MODE_TAG else MODE_ZIEL
        }
        WidgetRenderer.render(context, glanceId)
    }
}

private fun color(argb: Int) = ColorProvider(Color(argb))

private fun style(size: TextUnit, argb: Int, bold: Boolean = false, center: Boolean = false) =
    TextStyle(
        color = color(argb),
        fontSize = size,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
    )

@Composable
private fun WidgetContent(context: Context, prefs: Preferences, appWidgetId: Int, nowMs: Long) {
    val size = LocalSize.current
    val density = context.resources.displayMetrics.density
    val t = WidgetTheme.from(prefs)
    val start = prefs[Keys.START]

    // Ab Android 12: Glas = Hintergrundfarbe mit Deckkraft + System-Eckenradius, Rand = Ressource.
    // Es entsteht keine Bitmap in Widget-Größe, die bei jedem Update übertragen werden müsste.
    // Android 8–11 kennt keine abgerundeten Widget-Ecken → dort wie bisher eine Glas-Bitmap.
    val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val boxModifier = if (modern) {
        GlanceModifier.fillMaxSize().background(color(t.glass)).cornerRadius(R.dimen.widget_radius)
    } else {
        GlanceModifier.fillMaxSize()
    }
    Box(modifier = boxModifier) {
        if (modern) {
            Image(
                provider = ImageProvider(if (t.dark) R.drawable.widget_rim_dark else R.drawable.widget_rim_light),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
        } else {
            Image(
                provider = ImageProvider(
                    Painter.glass(
                        wPx = (size.width.value * density).toInt(),
                        hPx = (size.height.value * density).toInt(),
                        radiusPx = 24f * density,
                        rimPx = 1.2f * density,
                        theme = t,
                    ),
                ),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
        }
        if (start == null) {
            val intent = Intent(context, ConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = "zeitseit://config/$appWidgetId".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            Box(
                modifier = GlanceModifier.fillMaxSize().padding(16.dp).clickable(actionStartActivity(intent)),
                contentAlignment = Alignment.Center,
            ) {
                Text(context.getString(R.string.widget_tap_to_set_up), style = style(14.sp, t.fg, center = true))
            }
        } else {
            val mode = prefs[Keys.MODE] ?: MODE_TAG
            val words = ResTimeWords(context)
            val st = TimeFormat.state(start, nowMs, mode, words, goal = Keys.goal(prefs))
            val title = prefs[Keys.TITLE].orEmpty()
            val icon = Keys.icon(prefs)
            val since = words.text(W.SINCE, TimeFormat.formatDateTime(start, words))
            val modeName = context.getString(if (mode == MODE_ZIEL) R.string.milestone else R.string.mode_day)
            val description = listOf(title, st.main, st.sub, context.getString(R.string.widget_a11y_mode, modeName))
                .filter { it.isNotBlank() }.joinToString(", ")
            Box(
                modifier = GlanceModifier.fillMaxSize()
                    .clickable(actionRunCallback<ToggleModeAction>())
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                val w = size.width
                val h = size.height
                val tall = h >= 120.dp
                val wide = w >= 220.dp
                when {
                    tall && wide -> Large(t, st, mode, icon, title, since, density, h, w)
                    tall -> Square(t, st, mode, icon, title, density, h, w)
                    wide -> Wide(t, st, mode, icon, title, density, h)
                    else -> Small(t, st, density, h)
                }
            }
        }
    }
}

/**
 * Text size (sp) for text inside the ring. The ring has a fixed size in dp, but sp grows with the
 * system font scale, so larger scales are compensated; texts longer than 4 characters shrink.
 */
internal fun ringTextSp(ringDp: Float, factor: Float, text: String, fontScale: Float): Float {
    val base = ringDp * factor / fontScale.coerceAtLeast(1f)
    return if (text.length > 4) base * 4 / text.length else base
}

@Composable
private fun Ring(t: WidgetTheme, st: RingState, ringDp: Dp, density: Float, withLabel: Boolean) {
    val fontScale = LocalContext.current.resources.configuration.fontScale
    val px = (ringDp.value * density).toInt()
    val stroke = (ringDp.value * 0.09f).coerceAtLeast(4f) * density
    Box(modifier = GlanceModifier.size(ringDp), contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(Painter.ring(px, stroke, st.frac, t)),
            contentDescription = null,
            modifier = GlanceModifier.size(ringDp),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(st.big, style = style(ringTextSp(ringDp.value, 0.26f, st.big, fontScale).sp, t.fg, bold = true, center = true), maxLines = 1)
            if (withLabel) {
                Text(st.label, style = style((ringDp.value * 0.09f / fontScale.coerceAtLeast(1f)).coerceAtLeast(8f).sp, t.sub, center = true), maxLines = 1)
            }
        }
    }
}

@Composable
private fun Dot(t: WidgetTheme, active: Boolean) {
    // Tint verwirft die Deckkraft → inaktive (halbtransparente) Punkte als feste Drawables.
    when {
        active -> Image(
            provider = ImageProvider(R.drawable.widget_dot),
            contentDescription = null,
            modifier = GlanceModifier.size(6.dp),
            colorFilter = ColorFilter.tint(color(t.accent)),
        )
        // Auch hier immer einen Tint setzen: Der Launcher übernimmt beim Neuzeichnen die alte
        // Ansicht und setzt einen früheren Tint (Ringfarbe) sonst nicht zurück. Die Deckkraft
        // steckt im Drawable, der Tint (SRC_IN) liefert nur die deckende Grundfarbe.
        else -> Image(
            provider = ImageProvider(if (t.dark) R.drawable.widget_dot_off_dark else R.drawable.widget_dot_off_light),
            contentDescription = null,
            modifier = GlanceModifier.size(6.dp),
            colorFilter = ColorFilter.tint(color(t.dotOff or 0xFF000000.toInt())),
        )
    }
}

@Composable
private fun DotsColumn(t: WidgetTheme, mode: String) {
    Column {
        Dot(t, mode == MODE_TAG)
        Spacer(GlanceModifier.height(5.dp))
        Dot(t, mode == MODE_ZIEL)
    }
}

@Composable
private fun DotsRow(t: WidgetTheme, mode: String) {
    Row {
        Dot(t, mode == MODE_TAG)
        Spacer(GlanceModifier.width(5.dp))
        Dot(t, mode == MODE_ZIEL)
    }
}

/**
 * Label line: the optional icon, tinted in the ring colour, then the text. The icon is decorative;
 * the widget's content description already names the label.
 */
@Composable
private fun TitleRow(
    t: WidgetTheme,
    icon: WidgetIcon?,
    text: String,
    size: TextUnit,
    center: Boolean = false,
    maxLines: Int = 1,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Image(
                provider = ImageProvider(icon.drawable),
                contentDescription = null,
                modifier = GlanceModifier.size((size.value * 1.3f).dp),
                colorFilter = ColorFilter.tint(color(t.accent)),
            )
            if (text.isNotBlank()) Spacer(GlanceModifier.width(4.dp))
        }
        if (text.isNotBlank()) {
            Text(text, style = style(size, t.sub, center = center), maxLines = maxLines)
        }
    }
}

/** 4×1 – Ring links, Text daneben, Ansichtspunkte rechts. */
@Composable
private fun Wide(t: WidgetTheme, st: RingState, mode: String, icon: WidgetIcon?, title: String, density: Float, h: Dp) {
    val ring = (h.value - 16f).coerceIn(40f, 72f).dp
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Ring(t, st, ring, density, withLabel = false)
        Spacer(GlanceModifier.width(14.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            if ((title.isNotBlank() || icon != null) && h >= 64.dp) {
                TitleRow(t, icon, title, 11.sp)
            }
            Text(st.main, style = style(19.sp, t.fg, bold = true), maxLines = 1)
            Text(st.sub, style = style(11.sp, t.sub), maxLines = 1)
        }
        Spacer(GlanceModifier.width(10.dp))
        DotsColumn(t, mode)
    }
}

/** 2×1 – Ring mit Tagen bzw. Prozent, daneben die Uhrzeit im laufenden Tag. */
@Composable
private fun Small(t: WidgetTheme, st: RingState, density: Float, h: Dp) {
    val ring = (h.value - 16f).coerceIn(36f, 60f).dp
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Ring(t, st, ring, density, withLabel = false)
        Spacer(GlanceModifier.width(10.dp))
        Column {
            Text(st.label, style = style(11.sp, t.sub), maxLines = 1)
            Text(st.hm, style = style(19.sp, t.fg, bold = true), maxLines = 1)
        }
    }
}

/** 2×2 – großer Ring, darunter die Hauptzeile. */
@Composable
private fun Square(t: WidgetTheme, st: RingState, mode: String, icon: WidgetIcon?, title: String, density: Float, h: Dp, w: Dp) {
    val ring = minOf(w.value - 32f, h.value - 74f).coerceIn(56f, 150f).dp
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (title.isNotBlank() || icon != null) {
            TitleRow(t, icon, title, 11.sp, center = true)
            Spacer(GlanceModifier.height(4.dp))
        }
        Ring(t, st, ring, density, withLabel = true)
        Spacer(GlanceModifier.height(8.dp))
        Text(st.main, style = style(13.sp, t.fg, bold = true, center = true), maxLines = 1)
        Spacer(GlanceModifier.height(6.dp))
        DotsRow(t, mode)
    }
}

/** 4×2 – großer Ring links, rechts Titel, Startzeit, Hauptzeile, Zusatzzeile. */
@Composable
private fun Large(t: WidgetTheme, st: RingState, mode: String, icon: WidgetIcon?, title: String, since: String, density: Float, h: Dp, w: Dp) {
    val ring = minOf(h.value - 32f, w.value * 0.42f).coerceIn(70f, 160f).dp
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Ring(t, st, ring, density, withLabel = true)
        Spacer(GlanceModifier.width(16.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            val head = if (title.isNotBlank()) "$title · $since" else since
            TitleRow(t, icon, head, 11.sp, maxLines = 2)
            Spacer(GlanceModifier.height(6.dp))
            Text(st.main, style = style(20.sp, t.fg, bold = true), maxLines = 1)
            Spacer(GlanceModifier.height(4.dp))
            Text(st.sub, style = style(12.sp, t.sub), maxLines = 2)
            Spacer(GlanceModifier.height(10.dp))
            DotsRow(t, mode)
        }
    }
}
