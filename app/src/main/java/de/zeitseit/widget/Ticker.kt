package de.zeitseit.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.GlanceAppWidget
import android.appwidget.AppWidgetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Aktuelle Minute als Zustand im Speicher. Ändert sich der Wert, zeichnet Glance laufende
 * Widgets neu – ohne dass dafür jede Minute in den Speicher (DataStore) geschrieben wird.
 */
object TickClock {
    private val _now = MutableStateFlow(System.currentTimeMillis())
    val now: StateFlow<Long> = _now.asStateFlow()
    fun tick() { _now.value = System.currentTimeMillis() }
}

/**
 * Plant die nächste Aktualisierung zur vollen Minute.
 * Der Alarm weckt das Gerät nicht: Bei ausgeschaltetem Bildschirm wird er
 * beim nächsten Einschalten nachgeholt – das schont den Akku.
 */
object Ticker {
    const val ACTION_TICK = "de.zeitseit.widget.TICK"

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0,
            Intent(context, TickReceiver::class.java).setAction(ACTION_TICK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun schedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val next = (System.currentTimeMillis() / 60_000L + 1) * 60_000L + 500L
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exactAllowed) {
            am.setExact(AlarmManager.RTC, next, pendingIntent(context))
        } else {
            am.setWindow(AlarmManager.RTC, next, 60_000L, pendingIntent(context))
        }
    }

    /**
     * Zeichnet alle Widgets in etwa einer Sekunde noch einmal neu (danach läuft der Minutentakt weiter).
     * Nötig nach dem Einrichten: Solange die Einrichtungsseite über dem Startbildschirm liegt, übernehmen
     * manche Launcher (u. a. Samsung, Pixel) das erste Update nur teilweise – z. B. neue Schrift- und
     * Ringfarbe, aber noch den alten Hintergrund.
     */
    fun refreshSoon(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val at = System.currentTimeMillis() + 1_000L
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exactAllowed) {
            am.setExact(AlarmManager.RTC, at, pendingIntent(context))
        } else {
            am.setWindow(AlarmManager.RTC, at, 1_000L, pendingIntent(context))
        }
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(context))
    }

    /** Alle Widgets neu zeichnen und den nächsten Takt planen (oder stoppen, wenn keins mehr da ist). */
    suspend fun refreshAll(context: Context) {
        // Direkt beim System nachfragen statt bei Glance: Glance registriert Widgets nur in
        // GlanceAppWidgetReceiver.onUpdate, das hier bewusst übersprungen wird.
        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, ZeitWidgetReceiver::class.java))
        TickClock.tick()
        ids.forEach { id -> WidgetRenderer.render(context, id) }
        if (ids.isEmpty()) cancel(context) else schedule(context)
    }
}

private fun BroadcastReceiver.runAsync(context: Context, block: suspend (Context) -> Unit) {
    val pending = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(Dispatchers.Default).launch {
        try {
            block(appContext)
        } finally {
            pending.finish()
        }
    }
}

class TickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Ticker.ACTION_TICK) runAsync(context) { Ticker.refreshAll(it) }
    }
}

/** Nach Neustart, App-Update oder Zeit-/Zeitzonenwechsel wieder anlaufen. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Nur die erwarteten System-Broadcasts verarbeiten.
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> runAsync(context) { Ticker.refreshAll(it) }
        }
    }
}

class ZeitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ZeitWidget()

    // Bewusst ohne super: Glance würde dafür seine Session per WorkManager starten,
    // die Samsung im Hintergrund abbricht. Stattdessen direkt zeichnen.
    @SuppressLint("MissingSuperCall")
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        runAsync(context) { ctx -> appWidgetIds.forEach { WidgetRenderer.render(ctx, it) } }
        Ticker.schedule(context)
    }

    @SuppressLint("MissingSuperCall")
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        runAsync(context) { WidgetRenderer.render(it, appWidgetId) }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        Ticker.schedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        Ticker.cancel(context)
    }
}
