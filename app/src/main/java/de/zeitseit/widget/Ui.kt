package de.zeitseit.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFFB4570F),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFDCC4),
            onPrimaryContainer = Color(0xFF331200),
            background = Color(0xFFF4F5F7),
            surface = Color(0xFFF4F5F7),
        ),
        content = content,
    )
}

// ───────────────────────── Übersicht ─────────────────────────

data class WidgetInfo(val appWidgetId: Int, val title: String, val start: Long?)

suspend fun loadWidgets(context: Context): List<WidgetInfo> {
    val manager = GlanceAppWidgetManager(context)
    return manager.getGlanceIds(ZeitWidget::class.java).map { id ->
        val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
        WidgetInfo(manager.getAppWidgetId(id), prefs[Keys.TITLE].orEmpty(), prefs[Keys.START])
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppTheme { MainScreen() } }
    }
}

@Composable
private fun MainScreen() {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var widgets by remember { mutableStateOf<List<WidgetInfo>>(emptyList()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    LaunchedEffect(refresh) { widgets = loadWidgets(context) }

    Scaffold { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Time since...", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Lege das Widget auf den Startbildschirm und wähle Datum und Uhrzeit. " +
                    "Antippen des Widgets wechselt zwischen Tag und Meilenstein. " +
                    "Du kannst mehrere Widgets mit eigenem Startzeitpunkt anlegen.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = {
                val manager = AppWidgetManager.getInstance(context)
                if (manager.isRequestPinAppWidgetSupported) {
                    manager.requestPinAppWidget(ComponentName(context, ZeitWidgetReceiver::class.java), null, null)
                } else {
                    Toast.makeText(context, "Bitte über das Widget-Menü des Startbildschirms hinzufügen.", Toast.LENGTH_LONG).show()
                }
            }) { Text("Widget zum Startbildschirm hinzufügen") }

            Text("Deine Widgets", style = MaterialTheme.typography.titleMedium)
            if (widgets.isEmpty()) {
                Text("Noch kein Widget platziert.", style = MaterialTheme.typography.bodyMedium)
            }
            val now = System.currentTimeMillis()
            widgets.forEach { w ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(w.title.ifBlank { "Ohne Bezeichnung" }, style = MaterialTheme.typography.titleMedium)
                        if (w.start != null) {
                            Text("seit " + TimeFormat.formatDateTime(w.start), style = MaterialTheme.typography.bodySmall)
                            Text(TimeFormat.human(w.start, now), style = MaterialTheme.typography.headlineSmall)
                        } else {
                            Text("noch nicht eingerichtet", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            context.startActivity(
                                Intent(context, ConfigActivity::class.java)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, w.appWidgetId),
                            )
                        }) { Text("Bearbeiten") }
                    }
                }
            }
        }
    }
}

// ───────────────────────── Einrichten ─────────────────────────

class ConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Abbrechen = Widget wird nicht angelegt
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        lifecycleScope.launch {
            val glanceId = GlanceAppWidgetManager(this@ConfigActivity).getGlanceIdBy(appWidgetId)
            val prefs = getAppWidgetState(this@ConfigActivity, PreferencesGlanceStateDefinition, glanceId)
            val initialStart = prefs[Keys.START] ?: (System.currentTimeMillis() / 60_000L * 60_000L)
            val initialTitle = prefs[Keys.TITLE].orEmpty()

            setContent {
                AppTheme {
                    ConfigScreen(
                        initialTitle = initialTitle,
                        initialStart = initialStart,
                        onCancel = { finish() },
                        onSave = { title, start ->
                            lifecycleScope.launch {
                                updateAppWidgetState(this@ConfigActivity, glanceId) {
                                    it[Keys.START] = start
                                    it[Keys.TITLE] = title.trim()
                                    if (it[Keys.MODE] == null) it[Keys.MODE] = MODE_TAG
                                }
                                ZeitWidget().update(this@ConfigActivity, glanceId)
                                Ticker.schedule(this@ConfigActivity)
                                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
                                finish()
                            }
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfigScreen(
    initialTitle: String,
    initialStart: Long,
    onCancel: () -> Unit,
    onSave: (String, Long) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val initial = remember { LocalDateTime.ofInstant(Instant.ofEpochMilli(initialStart), zone) }
    var title by remember { mutableStateOf(initialTitle) }
    var date by remember { mutableStateOf(initial.toLocalDate()) }
    var time by remember { mutableStateOf(initial.toLocalTime().withSecond(0).withNano(0)) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    val startMs = LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()

    Scaffold { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Startzeitpunkt festlegen", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(40) },
                label = { Text("Bezeichnung (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row {
                OutlinedButton(onClick = { showDate = true }) {
                    Text(date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")))
                }
                Spacer(Modifier.width(12.dp))
                OutlinedButton(onClick = { showTime = true }) {
                    Text(time.format(DateTimeFormatter.ofPattern("HH:mm")) + " Uhr")
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Vorschau", style = MaterialTheme.typography.labelMedium)
                    val st = TimeFormat.state(startMs, System.currentTimeMillis(), MODE_TAG)
                    Text(st.main, style = MaterialTheme.typography.headlineSmall)
                    Text(st.sub, style = MaterialTheme.typography.bodySmall)
                }
            }
            Row {
                TextButton(onClick = onCancel) { Text("Abbrechen") }
                Spacer(Modifier.width(12.dp))
                Button(onClick = { onSave(title, startMs) }) { Text("Speichern") }
            }
        }
    }

    if (showDate) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Abbrechen") } },
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTime) {
        val timeState = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    time = LocalTime.of(timeState.hour, timeState.minute)
                    showTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Abbrechen") } },
            text = { TimePicker(state = timeState) },
        )
    }
}

