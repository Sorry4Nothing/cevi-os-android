package io.github.sorry4nothing.cevios.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.sorry4nothing.cevios.MainActivity
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.lager.CampApi
import io.github.sorry4nothing.cevios.net.ApiClient
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.programs.ProgramsApi
import io.github.sorry4nothing.cevios.ui.ActionBar
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.RadioRow
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StateTone
import io.github.sorry4nothing.cevios.ui.theme.CeviTheme
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.applyAppearance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Eine Zeile der Auswahl: nur die Kennung und ein Name (Stufe oder Lager), nie ein Kindername. */
data class ChoiceOption(val id: String, val title: String, val subtitle: String?)

internal sealed interface ChoiceState {
    data object Loading : ChoiceState

    /** Es gibt etwas zu wählen: mehr als eine Stufe, mehr als ein aktives Lager. */
    data class Ready(val options: List<ChoiceOption>) : ChoiceState

    /** Es gibt nichts zu wählen: Das Widget richtet sich selbst ein (Board W4: nur wenn es mehr als eine Möglichkeit gibt). */
    data object Single : ChoiceState
    data object SignedOut : ChoiceState
    data object Failed : ChoiceState
}

/** Die Kennung der Wahl «Alle meine Gruppen»: Das Widget bekommt dann keine Stufe, sondern zeigt alle. */
internal const val ALL_GROUPS = ""

/** Mehr als eine Möglichkeit gibt es erst ab zwei Einträgen; vorher richtet sich das Widget selbst ein. */
internal fun <T> needsChoice(options: List<T>): Boolean = options.size > 1

/** «Wölfe und Adler»: die Namen der Stufen als Aufzählung; nie ein Kindername. */
internal fun listNames(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names.first()
    else -> names.dropLast(1).joinToString(", ") + " und " + names.last()
}

/**
 * Einrichtung beim Hinzufügen (Board W4): W1 «Stufe wählen» (nur bei mehr als einer Stufe; mit der Wahl «Alle meine Gruppen»), die
 * Lager-Widgets W3, W6 und W7 «Lager wählen» (nur bei mehr als einem aktiven Lager). Gibt es nichts zu wählen, schliesst sich die Seite
 * von selbst. Ohne Anmeldung sagt sie, dass zuerst die App an die Reihe kommt. Die Wahl bleibt als Kennung beim Widget (`WidgetChoice`).
 */
class WidgetConfigActivity : ComponentActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    /** Die gewählte Darstellung gilt von der ersten Zeichnung an (Einstellung «Darstellung»). */
    override fun attachBaseContext(newBase: Context) {
        applyAppearance(newBase)
        super.attachBaseContext(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Ohne Abschluss gilt «Abbrechen»: Das System nimmt das Widget wieder weg.
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        // Die Aktivität ist von aussen erreichbar: Sie gilt nur für ein Widget dieser App.
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider
        val stage = provider?.className == ProgramsWidget::class.java.name
        val camp = provider?.className in setOf(CampTodayWidget::class.java.name, TasksWidget::class.java.name, EmergencyWidget::class.java.name)
        if (provider?.packageName != packageName || !(stage || camp)) {
            finish()
            return
        }
        val client = ApiClient.create(applicationContext)
        setContent {
            CeviTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    ChoiceScreen(
                        title = stringResource(if (stage) R.string.widget_config_stage_title else R.string.widget_config_camp_title),
                        load = { withContext(Dispatchers.IO) { if (!client.hasSession()) ChoiceState.SignedOut else if (stage) stageOptions(client) else campOptions(client) } },
                        onDone = { chosen -> finishWith(chosen) },
                        onCancel = { finish() },
                        onOpenApp = {
                            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            finish()
                        },
                    )
                }
            }
        }
    }

    private fun finishWith(chosen: String?) {
        if (!chosen.isNullOrEmpty()) WidgetChoice(this).write(widgetId, chosen) else WidgetChoice(this).remove(widgetId)
        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        WidgetProvider.refreshAll(applicationContext)
        finish()
    }

    /** Die Stufen der eigenen Kinder und Rollen, nur mit Namen der Stufe; mit der Wahl «Alle meine Gruppen» zuoberst. */
    private suspend fun stageOptions(client: ApiClient): ChoiceState {
        val profile = when (val result = ProgramsApi(client).profile()) {
            is ApiResult.Ok -> result.value
            is ApiResult.Failure -> return ChoiceState.Failed
        }
        val names = profile.ageGroups.associate { it.id to it.name }
        val ids = (profile.children.map { it.ageGroupId } + profile.roles.map { it.ageGroupId } + listOfNotNull(profile.child?.ageGroupId))
            .filter { it.isNotBlank() }.distinct()
        val stages = ids.mapNotNull { id -> names[id]?.let { ChoiceOption(id, it, null) } }
        if (!needsChoice(stages)) return ChoiceState.Single
        val all = ChoiceOption(ALL_GROUPS, getString(R.string.widget_config_all_groups), listNames(stages.map { it.title }))
        return ChoiceState.Ready(listOf(all) + stages)
    }

    private suspend fun campOptions(client: ApiClient): ChoiceState {
        val camps = when (val result = CampApi(client).list()) {
            is ApiResult.Ok -> result.value.camps.filter { it.active }
            is ApiResult.Failure -> return ChoiceState.Failed
        }
        val options = camps.map { ChoiceOption(it.id, it.title, campDates(it.from, it.until)) }
        return if (needsChoice(options)) ChoiceState.Ready(options) else ChoiceState.Single
    }
}

@Composable
private fun ChoiceScreen(
    title: String,
    load: suspend () -> ChoiceState,
    onDone: (String?) -> Unit,
    onCancel: () -> Unit,
    onOpenApp: () -> Unit,
) {
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<ChoiceState>(ChoiceState.Loading) }
    var chosen by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(attempt) {
        state = ChoiceState.Loading
        state = load()
        (state as? ChoiceState.Ready)?.let { chosen = chosen ?: it.options.first().id }
        // Es gibt nichts zu wählen: Das Widget richtet sich selbst ein.
        if (state == ChoiceState.Single) onDone(null)
    }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Header(
            title = title,
            back = HeaderButton(R.drawable.ic_cross, stringResource(R.string.widget_config_cancel), onCancel),
            mode = null,
            profile = null,
            titleStyle = MaterialTheme.typography.headlineSmall,
            focusOnTitle = true,
        )
        Box(Modifier.weight(1f)) {
            when (val s = state) {
                ChoiceState.Loading, ChoiceState.Single -> CardSkeleton(stringResource(R.string.widget_config_loading), count = 2)
                is ChoiceState.Ready -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                ) {
                    Text(stringResource(R.string.widget_config_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.selectableGroup()) {
                        s.options.forEach { option -> RadioRow(option.title, option.subtitle, selected = option.id == chosen, onSelect = { chosen = option.id }) }
                    }
                }
                ChoiceState.SignedOut -> StatePage(R.drawable.ic_profile, stringResource(R.string.widget_config_signin_title), stringResource(R.string.widget_config_signin_text)) {
                    PrimaryButton(stringResource(R.string.widget_config_open_app), onOpenApp)
                }
                ChoiceState.Failed -> StatePage(
                    R.drawable.ic_warning,
                    stringResource(R.string.widget_config_error_title),
                    stringResource(R.string.widget_config_error_text),
                    tone = StateTone.ERROR,
                ) { PrimaryButton(stringResource(R.string.widget_config_retry), { attempt++ }) }
            }
        }
        if (state is ChoiceState.Ready) ActionBar(stringResource(R.string.widget_config_add), { onDone(chosen) }, Modifier.fillMaxWidth())
    }
}
