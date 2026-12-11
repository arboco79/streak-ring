package de.zeitseit.widget

import android.app.ActivityOptions
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.os.Build
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ElevatedCard
import androidx.compose.foundation.layout.ColumnScope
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
import java.time.format.FormatStyle

private val LightColors = lightColorScheme(
    primary = Color(0xFFB4570F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCC4),
    onPrimaryContainer = Color(0xFF331200),
    secondaryContainer = Color(0xFFFFE6D5),
    onSecondaryContainer = Color(0xFF3A1D08),
    background = Color(0xFFF4F5F7),
    surface = Color(0xFFF4F5F7),
    surfaceContainerLowest = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB683),
    onPrimary = Color(0xFF512400),
    primaryContainer = Color(0xFF8A4209),
    onPrimaryContainer = Color(0xFFFFDCC4),
    secondaryContainer = Color(0xFF5A3A22),
    onSecondaryContainer = Color(0xFFFFE6D5),
    background = Color(0xFF111418),
    surface = Color(0xFF111418),
    surfaceContainerLowest = Color(0xFF1B1F24),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}

// ───────────────────────── Übersicht ─────────────────────────

data class WidgetInfo(val appWidgetId: Int, val title: String, val start: Long?)

suspend fun loadWidgets(context: Context): List<WidgetInfo> {
    // Ids from the system, not from Glance: since widgets are drawn without a Glance session
    // (see WidgetRenderer), Glance's own list of widgets stays empty.
    val manager = GlanceAppWidgetManager(context)
    val ids = AppWidgetManager.getInstance(context)
        .getAppWidgetIds(ComponentName(context, ZeitWidgetReceiver::class.java))
    return ids.map { appWidgetId ->
        val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, manager.getGlanceIdBy(appWidgetId))
        WidgetInfo(appWidgetId, prefs[Keys.TITLE].orEmpty(), prefs[Keys.START])
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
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
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.main_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = {
                val manager = AppWidgetManager.getInstance(context)
                if (manager.isRequestPinAppWidgetSupported) {
                    // Nach dem Platzieren direkt die Einrichtung öffnen (das System ergänzt die Widget-ID).
                    manager.requestPinAppWidget(
                        ComponentName(context, ZeitWidgetReceiver::class.java),
                        null,
                        ConfigActivity.pinCallback(context),
                    )
                } else {
                    Toast.makeText(context, R.string.add_widget_unsupported, Toast.LENGTH_LONG).show()
                }
            }) { Text(stringResource(R.string.add_widget)) }

            Text(stringResource(R.string.your_widgets), style = MaterialTheme.typography.titleMedium)
            if (widgets.isEmpty()) {
                Text(stringResource(R.string.no_widgets), style = MaterialTheme.typography.bodyMedium)
            }
            val now = System.currentTimeMillis()
            val words = ResTimeWords(context)
            widgets.forEach { w ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(w.title.ifBlank { stringResource(R.string.untitled) }, style = MaterialTheme.typography.titleMedium)
                        if (w.start != null) {
                            Text(words.text(W.SINCE, TimeFormat.formatDateTime(w.start, words)), style = MaterialTheme.typography.bodySmall)
                            Text(TimeFormat.human(w.start, now, words), style = MaterialTheme.typography.headlineSmall)
                        } else {
                            Text(stringResource(R.string.not_set_up), style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            context.startActivity(
                                Intent(context, ConfigActivity::class.java)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, w.appWidgetId),
                            )
                        }) { Text(stringResource(R.string.edit)) }
                    }
                }
            }
        }
    }
}

// ───────────────────────── Einrichten ─────────────────────────

/** Werte, mit denen die Einrichtung startet. */
/** Werte, mit denen die Einrichtung startet bzw. die gespeichert werden. */
private data class ConfigInitial(
    val title: String,
    val start: Long,
    val theme: WidgetTheme,
    val goal: Goal?,
    val icon: WidgetIcon?,
)

class ConfigActivity : ComponentActivity() {

    companion object {
        /**
         * PendingIntent, den der Launcher nach dem Platzieren eines Widgets auslöst.
         * Muss MUTABLE sein, damit das System die neue Widget-ID einsetzen kann;
         * der Intent ist explizit (feste Komponente), daher kann ihn niemand umleiten.
         */
        fun pinCallback(context: Context): PendingIntent {
            val intent = Intent(context, ConfigActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ActivityOptions.makeBasic().setPendingIntentCreatorBackgroundActivityStartMode(
                    if (Build.VERSION.SDK_INT >= 36) {
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                    } else {
                        @Suppress("DEPRECATION")
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    },
                ).toBundle()
            } else {
                null
            }
            return PendingIntent.getActivity(
                context, 1, intent,
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                options,
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Abbrechen = Widget wird nicht angelegt
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        // Nur Widgets dieser App bearbeiten – fremde Apps dürfen keine beliebigen IDs einschleusen.
        if (!isOwnWidget(appWidgetId)) {
            finish()
            return
        }

        setContent {
            AppTheme {
                var initial by remember { mutableStateOf<ConfigInitial?>(null) }
                LaunchedEffect(appWidgetId) {
                    val glanceId = GlanceAppWidgetManager(this@ConfigActivity).getGlanceIdBy(appWidgetId)
                    val prefs = getAppWidgetState(this@ConfigActivity, PreferencesGlanceStateDefinition, glanceId)
                    initial = ConfigInitial(
                        title = prefs[Keys.TITLE].orEmpty(),
                        start = prefs[Keys.START] ?: (System.currentTimeMillis() / 60_000L * 60_000L),
                        theme = WidgetTheme.from(prefs),
                        goal = Keys.goal(prefs),
                        icon = Keys.icon(prefs),
                    )
                }
                val loaded = initial
                if (loaded == null) {
                    // Sofort eine Fläche in Theme-Farbe zeigen – kein weißer Blitz.
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                } else {
                    ConfigScreen(
                        initial = loaded,
                        onCancel = { finish() },
                        onSave = { save(appWidgetId, it, goalChanged = it.goal != loaded.goal) },
                    )
                }
            }
        }
    }

    private fun isOwnWidget(appWidgetId: Int): Boolean {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return false
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId) ?: return false
        return info.provider == ComponentName(this, ZeitWidgetReceiver::class.java)
    }

    private fun save(appWidgetId: Int, values: ConfigInitial, goalChanged: Boolean) {
        val (title, start, theme, goal, icon) = values
        lifecycleScope.launch {
            val glanceId = GlanceAppWidgetManager(this@ConfigActivity).getGlanceIdBy(appWidgetId)
            updateAppWidgetState(this@ConfigActivity, glanceId) {
                it[Keys.START] = start
                it[Keys.TITLE] = title.trim()
                it[Keys.ACCENT] = theme.accent
                it[Keys.DARK] = theme.dark
                it[Keys.ALPHA] = theme.alpha
                if (icon != null) it[Keys.ICON] = icon.id else it.remove(Keys.ICON)
                if (goal != null) {
                    it[Keys.GOAL_AMOUNT] = goal.amount
                    it[Keys.GOAL_UNIT] = goal.unit.name
                } else {
                    it.remove(Keys.GOAL_AMOUNT)
                    it.remove(Keys.GOAL_UNIT)
                }
                // Neues eigenes Ziel gewählt → gleich die Meilenstein-Ansicht zeigen.
                if (goal != null && goalChanged) {
                    it[Keys.MODE] = MODE_ZIEL
                } else if (it[Keys.MODE] == null) {
                    it[Keys.MODE] = MODE_TAG
                }
            }
            WidgetRenderer.render(this@ConfigActivity, glanceId)
            Ticker.refreshSoon(this@ConfigActivity)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            finish()
        }
    }
}

/** Meilenstein: automatische Zielreihe oder ein eigenes Ziel (Zahl + Einheit). */
@Composable
private fun GoalSection(
    customGoal: Boolean,
    onCustomGoalChange: (Boolean) -> Unit,
    amount: String,
    onAmountChange: (String) -> Unit,
    unit: GoalUnit,
    onUnitChange: (GoalUnit) -> Unit,
    valid: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(selected = !customGoal, onClick = { onCustomGoalChange(false) }, label = { Text(stringResource(R.string.goal_auto)) })
            FilterChip(selected = customGoal, onClick = { onCustomGoalChange(true) }, label = { Text(stringResource(R.string.goal_custom)) })
        }
        if (customGoal) {
            OutlinedTextField(
                value = amount,
                onValueChange = onAmountChange,
                label = { Text(stringResource(R.string.goal_amount)) },
                singleLine = true,
                isError = !valid,
                supportingText = if (!valid) {
                    { Text(stringResource(R.string.goal_amount_error, Goal.MAX_AMOUNT)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(160.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                GoalUnit.entries.forEach { u ->
                    FilterChip(selected = unit == u, onClick = { onUnitChange(u) }, label = { Text(stringResource(u.nameRes)) })
                }
            }
        }
        Text(
            if (customGoal) {
                stringResource(R.string.goal_hint_custom)
            } else {
                stringResource(R.string.goal_hint_auto)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}


/** A titled Material 3 card that groups part of the setup form. */
@Composable
private fun SectionCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

/** Round 48-dp choice; [selected] fills it with the ring colour. */
@Composable
private fun ChoiceCircle(
    selected: Boolean,
    fill: Color,
    label: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (selected) fill else MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(
                width = if (selected) 3.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                shape = CircleShape,
            )
            .clickable(onClickLabel = label, onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Icon choice: "no icon" first, then all [WidgetIcon]s. */
@Composable
private fun IconPicker(selected: WidgetIcon?, accent: Int, onSelect: (WidgetIcon?) -> Unit) {
    val onAccent = if (needsDarkContent(accent)) Color.Black else Color.White
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val noneColor = MaterialTheme.colorScheme.onSurfaceVariant
        ChoiceCircle(selected == null, Color(accent), stringResource(R.string.icon_none), { onSelect(null) }) {
            val tint = if (selected == null) onAccent else noneColor
            Canvas(Modifier.size(20.dp)) {
                val stroke = 2.dp.toPx()
                drawCircle(tint, radius = size.minDimension / 2 - stroke / 2, style = Stroke(stroke))
                drawLine(tint, Offset(size.width * 0.2f, size.height * 0.8f), Offset(size.width * 0.8f, size.height * 0.2f), stroke)
            }
        }
        WidgetIcon.entries.forEach { icon ->
            val isSelected = icon == selected
            ChoiceCircle(isSelected, Color(accent), stringResource(icon.label), { onSelect(icon) }) {
                Icon(
                    painter = painterResource(icon.drawable),
                    contentDescription = null,
                    tint = if (isSelected) onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** Preset colours, the current custom colour (if any) and "+" for the colour dialog. */
@Composable
private fun ColorChoices(accent: Int, onSelect: (Int) -> Unit, onCustom: () -> Unit) {
    val presets = WidgetTheme.PRESETS.map { it.second }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WidgetTheme.PRESETS.forEach { (nameRes, color) ->
            ColorSwatch(color, color == accent, stringResource(nameRes)) { onSelect(color) }
        }
        if (accent !in presets) {
            ColorSwatch(accent, true, stringResource(R.string.custom_color) + " " + toHex(accent), onCustom)
        }
        val label = stringResource(R.string.custom_color)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .clickable(onClickLabel = label, onClick = onCustom)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Text("+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ColorSwatch(color: Int, selected: Boolean, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(color))
            .border(
                width = if (selected) 3.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                shape = CircleShape,
            )
            .clickable(onClickLabel = label, onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
            },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfigScreen(
    initial: ConfigInitial,
    onCancel: () -> Unit,
    onSave: (ConfigInitial) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val start = remember { LocalDateTime.ofInstant(Instant.ofEpochMilli(initial.start), zone) }
    var title by rememberSaveable { mutableStateOf(initial.title) }
    var iconId by rememberSaveable { mutableStateOf(initial.icon?.id) }
    val icon = WidgetIcon.fromId(iconId)
    var date by rememberSaveable { mutableStateOf(start.toLocalDate()) }
    var time by rememberSaveable { mutableStateOf(start.toLocalTime().withSecond(0).withNano(0)) }
    var accent by rememberSaveable { mutableIntStateOf(initial.theme.accent) }
    var dark by rememberSaveable { mutableStateOf(initial.theme.dark) }
    var alpha by rememberSaveable { mutableFloatStateOf(initial.theme.alpha.toFloat()) }
    var showDate by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(false) }
    var showColor by rememberSaveable { mutableStateOf(false) }
    var customGoal by rememberSaveable { mutableStateOf(initial.goal != null) }
    var goalAmount by rememberSaveable { mutableStateOf(initial.goal?.amount?.toString() ?: "30") }
    var goalUnit by rememberSaveable { mutableStateOf(initial.goal?.unit ?: GoalUnit.DAYS) }
    val goal: Goal? = if (customGoal) {
        goalAmount.toIntOrNull()?.takeIf { it in 1..Goal.MAX_AMOUNT }?.let { Goal(it, goalUnit) }
    } else {
        null
    }
    val goalValid = !customGoal || goal != null
    val startMs = LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
    val theme = WidgetTheme(accent = accent, dark = dark, alpha = alpha.roundToInt())
    val context = LocalContext.current
    val locale = contentLocale(context)

    Scaffold { pad ->
        val header: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.config_title), style = MaterialTheme.typography.headlineSmall)
                WidgetPreview(
                    theme,
                    TimeFormat.state(
                        startMs,
                        System.currentTimeMillis(),
                        if (goal != null) MODE_ZIEL else MODE_TAG,
                        ResTimeWords(context),
                        goal = goal,
                    ),
                    icon,
                    title.trim(),
                )
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(pad)) {
            // Pin the preview while the form scrolls, so every change is visible at once –
            // but only when there is room; in landscape on a phone it scrolls with the form.
            val pinned = maxHeight >= 560.dp
            Column(Modifier.fillMaxSize()) {
                if (pinned) {
                    Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)) { header() }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = if (pinned) 0.dp else 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (!pinned) header()
                    SectionCard(stringResource(R.string.section_what)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(40) },
                            label = { Text(stringResource(R.string.label_optional)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(stringResource(R.string.icon_section), style = MaterialTheme.typography.labelLarge)
                        IconPicker(icon, accent) { iconId = it?.id }
                        Text(stringResource(R.string.start_time), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { showDate = true }) {
                                Text(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)))
                            }
                            OutlinedButton(onClick = { showTime = true }) {
                                Text(stringResource(R.string.time_suffix, time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))))
                            }
                        }
                    }

                    SectionCard(stringResource(R.string.section_goal)) {
                        GoalSection(
                            customGoal = customGoal,
                            onCustomGoalChange = { customGoal = it },
                            amount = goalAmount,
                            onAmountChange = { goalAmount = it.filter(Char::isDigit).take(4) },
                            unit = goalUnit,
                            onUnitChange = { goalUnit = it },
                            valid = goalValid,
                        )
                    }

                    SectionCard(stringResource(R.string.section_look)) {
                        Text(stringResource(R.string.ring_color), style = MaterialTheme.typography.labelLarge)
                        ColorChoices(accent, onSelect = { accent = it }, onCustom = { showColor = true })
                        Text(stringResource(R.string.background), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(selected = !dark, onClick = { dark = false }, label = { Text(stringResource(R.string.light)) })
                            FilterChip(selected = dark, onClick = { dark = true }, label = { Text(stringResource(R.string.dark)) })
                        }
                        Text(stringResource(R.string.opacity, alpha.roundToInt()), style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = alpha,
                            onValueChange = { alpha = it },
                            valueRange = 0f..100f,
                            steps = 19,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(accent),
                                activeTrackColor = Color(accent),
                                activeTickColor = Color(accent).copy(alpha = 0.5f),
                                inactiveTrackColor = Color(accent).copy(alpha = 0.24f),
                            ),
                        )
                        Text(
                            stringResource(R.string.opacity_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = { onSave(ConfigInitial(title, startMs, theme, goal, icon)) },
                            enabled = goalValid,
                        ) { Text(stringResource(R.string.save)) }
                    }
                }
            }
        }
    }

    if (showColor) {
        ColorPickerDialog(
            initial = accent,
            onDismiss = { showColor = false },
            onPick = {
                accent = it
                showColor = false
            },
        )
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
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text(stringResource(R.string.cancel)) } },
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTime) {
        val timeState = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = DateFormat.is24HourFormat(LocalContext.current),
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    time = LocalTime.of(timeState.hour, timeState.minute)
                    showTime = false
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text(stringResource(R.string.cancel)) } },
            text = { TimePicker(state = timeState) },
        )
    }
}

/** Vorschau des 4×1-Widgets – halb auf hellem, halb auf dunklem Hintergrund, damit man die Transparenz sieht. */
@Composable
private fun WidgetPreview(t: WidgetTheme, st: RingState, icon: WidgetIcon?, title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp)
            .clip(RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Row(Modifier.matchParentSize()) {
            Box(
                Modifier.weight(1f).fillMaxHeight().background(
                    Brush.linearGradient(listOf(Color(0xFFFFC4A3), Color(0xFFC9B8FF), Color(0xFFA9D8FF))),
                ),
            )
            Box(
                Modifier.weight(1f).fillMaxHeight().background(
                    Brush.linearGradient(listOf(Color(0xFF1F6F8B), Color(0xFF2D2140), Color(0xFF8A4A2A))),
                ),
            )
        }
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .heightIn(min = 88.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(t.glass))
                .border(1.dp, Brush.verticalGradient(listOf(Color(t.rimTop), Color(t.rimBottom))), RoundedCornerShape(24.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val sw = 6.dp.toPx()
                    val inset = sw / 2
                    val arcSize = Size(size.width - sw, size.height - sw)
                    drawArc(Color(t.track), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(sw))
                    drawArc(Color(t.accent), -90f, 360f * st.frac.coerceIn(0f, 1f), false, Offset(inset, inset), arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                }
                Text(st.big, color = Color(t.fg), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                if (icon != null || title.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (icon != null) {
                            Icon(painterResource(icon.drawable), null, tint = Color(t.accent), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(title, color = Color(t.sub), fontSize = 11.sp, maxLines = 1)
                    }
                }
                Text(st.main, color = Color(t.fg), fontWeight = FontWeight.Bold, fontSize = 19.sp, maxLines = 1)
                Text(st.sub, color = Color(t.sub), fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}
