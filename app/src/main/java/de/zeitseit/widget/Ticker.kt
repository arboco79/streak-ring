package de.zeitseit.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.state.updateAppWidgetState
import android.appwidget.AppWidgetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Plant die nächste Aktualisierung zur vollen Minute.
 * Der Alarm weckt das Gerät nicht: Bei ausgeschaltetem Bildschirm wird er
 * beim nächsten Einschalten nachgeholt – das schont den Akku.
 */
object Ticker {
    private const val ACTION_TICK = "de.zeitseit.widget.TICK"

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

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(context))
    }

    /** Alle Widgets neu zeichnen und den nächsten Takt planen (oder stoppen, wenn keins mehr da ist). */
    suspend fun refreshAll(context: Context) {
        val ids = GlanceAppWidgetManager(context).getGlanceIds(ZeitWidget::class.java)
        val now = System.currentTimeMillis()
        val widget = ZeitWidget()
        ids.forEach { id ->
            updateAppWidgetState(context, id) { it[Keys.TICK] = now }
            widget.update(context, id)
        }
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
        runAsync(context) { Ticker.refreshAll(it) }
    }
}

/** Nach Neustart, App-Update oder Zeit-/Zeitzonenwechsel wieder anlaufen. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync(context) { Ticker.refreshAll(it) }
    }
}

class ZeitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ZeitWidget()

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        Ticker.schedule(context)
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
