package io.github.sorry4nothing.cevios.push

import android.content.Intent
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.auth.FormState
import io.github.sorry4nothing.cevios.auth.formErrorText
import io.github.sorry4nothing.cevios.lager.NOTIFICATION_KINDS
import io.github.sorry4nothing.cevios.lager.notificationKindText
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.SwitchRow

/**
 * Welche Mitteilungen die Person bekommt: neue Chat-Nachrichten, Mitteilungen und Erinnerungen, und für Leitende die An- und
 * Abmeldungen für Programme. Die Schalter gelten beim
 * Server, nicht auf diesem Gerät; ob das Gerät der App Mitteilungen zeigen lässt, entscheidet das System, und der
 * Bildschirm sagt es, wenn es sie sperrt.
 */
@Composable
fun NotificationsScreen(
    switches: PushViewModel.Switches,
    form: FormState,
    onChat: (Boolean) -> Unit,
    onPrograms: (Boolean) -> Unit,
    onRegistrations: (Boolean) -> Unit,
    onBack: () -> Unit,
    /** Wer Termine vorschlagen darf, bekommt den Entscheid dazu; für alle anderen fehlt der Schalter. */
    mayPropose: Boolean = false,
    onProposalDecision: (Boolean) -> Unit = {},
    onRoomDecision: (Boolean) -> Unit = {},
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
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())) {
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
                    Modifier.fillMaxWidth(),
                )
            }
            ListGroup {
                SwitchRow(
                    R.drawable.ic_chat, stringResource(R.string.notifications_chat), stringResource(R.string.notifications_chat_hint),
                    switches.chat, enabled = !form.running, onChange = onChat,
                )
                ListDivider()
                SwitchRow(
                    R.drawable.ic_calendar, stringResource(R.string.notifications_programs), stringResource(R.string.notifications_programs_hint),
                    switches.programs, enabled = !form.running, onChange = onPrograms,
                )
                switches.registrations?.let {
                    ListDivider()
                    SwitchRow(
                        R.drawable.ic_group, stringResource(R.string.notifications_registrations),
                        stringResource(R.string.notifications_registrations_hint),
                        it, enabled = !form.running, onChange = onRegistrations,
                    )
                }
                if (mayPropose) {
                    ListDivider()
                    SwitchRow(
                        R.drawable.ic_calendar_plus, stringResource(R.string.notifications_proposal_decision),
                        stringResource(R.string.notifications_proposal_decision_hint),
                        switches.proposalDecision, enabled = !form.running, onChange = onProposalDecision,
                    )
                }
                ListDivider()
                SwitchRow(
                    R.drawable.ic_door, stringResource(R.string.notifications_room_decision),
                    stringResource(R.string.notifications_room_decision_hint),
                    switches.roomDecision, enabled = !form.running, onChange = onRoomDecision,
                )
            }
            SlowHint(form.running)
            formErrorText(form)?.let { NoticeBanner(NoticeKind.ERROR, it) }
            LagerSwitches(lager, onLager, onLagerRetry, lagerBanner)
            Text(
                stringResource(R.string.notifications_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }
    }
}

/**
 * Die Arten der Lager-Benachrichtigungen (Entwurf A7), dieselben Schalter wie im Lager unter «Benachrichtigungen». Sie gelten für
 * alle Lager der Person, in der Liste und als Push. Ein Fehler hier stört die Schalter oben nicht: Es fehlt nur dieser Abschnitt.
 */
@Composable
private fun LagerSwitches(
    lager: ApiResult<Map<String, Boolean>>?,
    onChange: (String, Boolean) -> Unit,
    onRetry: () -> Unit,
    banner: @Composable () -> Unit,
) {
    Text(
        stringResource(R.string.notifications_lager_title),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, top = Spacing.s2).semantics { heading() },
    )
    when (lager) {
        null -> Text(stringResource(R.string.notif_loading), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
        is ApiResult.Failure -> {
            NoticeBanner(NoticeKind.ERROR, stringResource(R.string.notifications_lager_failed))
            OutlinedPillButton(stringResource(R.string.retry), onRetry, Modifier.fillMaxWidth())
        }
        is ApiResult.Ok -> {
            Text(stringResource(R.string.notif_settings_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
            banner()
            ListGroup {
                NOTIFICATION_KINDS.forEachIndexed { index, kind ->
                    if (index > 0) ListDivider()
                    SwitchRow(R.drawable.ic_bell, stringResource(notificationKindText(kind)), null, lager.value[kind] ?: true, enabled = true) { onChange(kind, it) }
                }
            }
        }
    }
}

