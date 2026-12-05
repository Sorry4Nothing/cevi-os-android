package io.github.sorry4nothing.cevios.push

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.auth.FormState
import io.github.sorry4nothing.cevios.auth.formErrorText
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.ErrorInContent
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.SwitchRow
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * «Mitteilungen» (Board PR4, früher «Benachrichtigungen»): Schalter je Art, gruppiert nach Abteilung, Team und Lager; es steht nur,
 * was die Rolle betrifft. Die Schalter gelten beim Server, nicht auf diesem Gerät. Ob das Gerät der App Mitteilungen zeigen lässt,
 * entscheidet das System: Sperrt es sie, sagt ein Banner, was fehlt, und führt in die Systemeinstellungen.
 */
@Composable
fun NotificationsScreen(
    switches: PushViewModel.Switches,
    form: FormState,
    onChat: (Boolean) -> Unit,
    onPrograms: (Boolean) -> Unit,
    onRegistrations: (Boolean) -> Unit,
    /** «Antwort auf meine Anfragen»: Entscheid zur Raumanfrage und, mit `mayPropose`, zum Terminvorschlag. */
    onAnswers: (Boolean) -> Unit,
    onBack: () -> Unit,
    /** Wer Termine vorschlagen darf, bekommt auch den Entscheid dazu; der Satz unter dem Schalter sagt es. */
    mayPropose: Boolean = false,
    /** Ob die Person ein Lager hat: Nur dann stehen die Lager-Schalter da. */
    hasCamp: Boolean = false,
    /** Die Schalter der Lager-Arten (`GET /api/v1/ich/lager-benachrichtigungen`); `null`, solange sie laden. */
    lager: ApiResult<Map<String, Boolean>>? = null,
    onLager: (kind: String, active: Boolean) -> Unit = { _, _ -> },
    onLagerRetry: () -> Unit = {},
    /** Fehler beim Speichern eines Lager-Schalters. */
    lagerBanner: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    // Nach den Einstellungen des Systems kommt die Person zurück: dann gilt der neue Stand.
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val deviceAllows = remember(lifecycleState) { Notifications.enabled(context) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header(
            title = stringResource(R.string.notifications_title),
            back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_profile), onBack),
            titleStyle = MaterialTheme.typography.headlineMedium,
            focusOnTitle = true,
        )
        Column(Modifier.padding(horizontal = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            if (!deviceAllows) {
                NoticeBanner(NoticeKind.WARNING, stringResource(R.string.notifications_device_off))
                OutlinedPillButton(
                    stringResource(R.string.notifications_open_settings),
                    {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    },
                )
            }
            Text(stringResource(R.string.notifications_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            GroupTitle(R.string.notifications_group_department)
            ListGroup {
                SwitchRow(R.drawable.ic_chat, stringResource(R.string.notifications_chat), null, switches.chat, enabled = !form.running, onChange = onChat)
                ListDivider()
                SwitchRow(
                    R.drawable.ic_calendar, stringResource(R.string.notifications_programs), stringResource(R.string.notifications_programs_hint),
                    switches.programs, enabled = !form.running, onChange = onPrograms,
                )
                ListDivider()
                SwitchRow(
                    R.drawable.ic_inbox, stringResource(R.string.notifications_answers),
                    stringResource(if (mayPropose) R.string.notifications_answers_both else R.string.notifications_answers_room),
                    switches.answersOn(mayPropose), enabled = !form.running, onChange = onAnswers,
                )
            }
            switches.registrations?.let { registrations ->
                GroupTitle(R.string.notifications_group_team)
                ListGroup {
                    SwitchRow(
                        R.drawable.ic_group, stringResource(R.string.notifications_registrations), stringResource(R.string.notifications_registrations_hint),
                        registrations, enabled = !form.running, onChange = onRegistrations,
                    )
                }
            }
            SlowHint(form.running)
            formErrorText(form)?.let { NoticeBanner(NoticeKind.ERROR, it) }
            if (hasCamp) LagerSwitches(lager, onLager, onLagerRetry, lagerBanner)
        }
    }
}

@Composable
private fun GroupTitle(title: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = Spacing.s2).semantics { heading() },
    )
}

/**
 * Die Lager-Arten (Board PR4), nach Aufgabe zusammengefasst ([LAGER_GROUPS]). Sie gelten für alle Lager der Person, in der Liste
 * «Neuigkeiten» und als Mitteilung. Ein Fehler hier stört die Schalter oben nicht: Es fehlt nur dieser Abschnitt.
 */
@Composable
private fun LagerSwitches(
    lager: ApiResult<Map<String, Boolean>>?,
    onChange: (String, Boolean) -> Unit,
    onRetry: () -> Unit,
    banner: @Composable () -> Unit,
) {
    GroupTitle(R.string.notifications_lager_title)
    when (lager) {
        null -> Text(stringResource(R.string.notif_loading), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        is ApiResult.Failure -> ErrorInContent(stringResource(R.string.notifications_lager_failed_title), stringResource(lager.error.text), onRetry)
        is ApiResult.Ok -> {
            Text(stringResource(R.string.notifications_camp_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            banner()
            ListGroup {
                LAGER_GROUPS.forEachIndexed { index, group ->
                    if (index > 0) ListDivider()
                    val partial = group.isPartial(lager.value)
                    SwitchRow(
                        group.icon, stringResource(group.title), if (partial) stringResource(R.string.notifications_partial) else null,
                        group.isOn(lager.value), enabled = true,
                    ) { on -> group.kindsToSet(lager.value, on).forEach { onChange(it, on) } }
                }
            }
        }
    }
}
