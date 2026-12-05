package io.github.sorry4nothing.cevios.lager

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.CeviDialog
import io.github.sorry4nothing.cevios.ui.DialogText
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.UndoBanner
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.CheckRow
import io.github.sorry4nothing.cevios.ui.CeviSheet
import io.github.sorry4nothing.cevios.ui.SearchField
import io.github.sorry4nothing.cevios.ui.needsSearch

/** Ein Eintrag einer Auswahl in einem Blatt: Schlüssel, Name und eine Angabe darunter (zum Beispiel die Stufe). */
data class PickItem(val key: String, val label: String, val detail: String? = null)



/**
 * Ein Blatt mit Mehrfachauswahl: Titel, optionaler Kopf (zum Beispiel Reiter), die Zeilen mit Kontrollkästchen, «Übernehmen» und
 * «Abbrechen». `initial` sind die schon gewählten Schlüssel. Ohne Zeilen steht `emptyText`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerSheet(
    title: String,
    items: List<PickItem>,
    confirmText: String,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    emptyText: String,
    initial: Set<String> = emptySet(),
    loading: Boolean = false,
    header: @Composable ColumnScope.() -> Unit = {},
) {
    var picked by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    val shown = if (query.isBlank()) items else items.filter { it.label.contains(query.trim(), ignoreCase = true) || it.detail?.contains(query.trim(), ignoreCase = true) == true }
    CeviSheet(
        onDismiss,
        title,
        footer = {
            PrimaryButton(confirmText, { onConfirm(picked) }, Modifier.fillMaxWidth(), enabled = picked.isNotEmpty() || initial.isNotEmpty(), loading = loading)
            TextActionButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
        },
    ) {
        header()
        // Ab sechs Einträgen steht oben ein Suchfeld (Design System, Komponente «Blatt»).
        if (needsSearch(items.size)) SearchField(query, { query = it }, stringResource(R.string.pick_search))
        if (items.isEmpty()) {
            Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        shown.forEach { item -> CheckRow(item.label, item.detail, item.key in picked, { picked = picked.toggled(item.key) }) }
    }
}


/** Der Hinweis nach einer Aktion; er bleibt, bis die Person ihn schliesst, und wird angesagt. */
@Composable
fun PlanNoticeBanner(vm: PlanningViewModel) {
    val notice by vm.notice.collectAsState()
    val undo by vm.undo.collectAsState()
    undo?.let { u ->
        val text = when (u.kind) {
            PlanUndo.Kind.TAKEN_OUT -> stringResource(R.string.plan_undo_taken_out, u.name, u.place.orEmpty())
            PlanUndo.Kind.EXCLUDED -> stringResource(R.string.plan_undo_excluded, u.name)
        }
        UndoBanner(text, { vm.dismissNotice(); u.undo() }, vm::dismissNotice)
        return
    }
    val text = when (notice) {
        null -> return
        PlanNotice.SWAP_ACCEPTED -> R.string.plan_notice_swap_accepted
        PlanNotice.SWAP_DECLINED -> R.string.plan_notice_swap_declined
        PlanNotice.SWAP_REQUESTED -> R.string.plan_notice_swap_requested
        PlanNotice.SWAP_WITHDRAWN -> R.string.plan_notice_swap_withdrawn
        PlanNotice.SWAP_REVERTED -> R.string.plan_notice_swap_reverted
        PlanNotice.COUNT_RESET -> R.string.plan_notice_count_reset
        PlanNotice.MIX_APPLIED -> R.string.plan_notice_mix_applied
        PlanNotice.SUGGESTION_APPLIED -> R.string.plan_notice_suggestion_applied
        PlanNotice.IMPORTED -> R.string.plan_notice_imported
    }
    ActionBanner(NoticeKind.INFO, stringResource(text), null, null, vm::dismissNotice)
}

/**
 * Die Zustandsseite der Einteilung: Ohne Netz steht «Geht ohne Netz nicht» (die App speichert Namen von Kindern nicht auf dem Telefon,
 * F-46), bei Wartung ein Satz ohne das Versprechen, Änderungen würden warten (die Einteilung kennt keine Warteschlange).
 */
@Composable
fun PlanErrorState(error: io.github.sorry4nothing.cevios.net.ApiError, onRetry: () -> Unit) =
    io.github.sorry4nothing.cevios.ui.ErrorState(
        error, onRetry,
        offlineTitle = R.string.state_no_net_title, offlineText = R.string.state_no_net_plan,
        maintenanceText = R.string.state_maintenance_direct,
    )

/** Die Zustandsseite für Bereiche mit Namen, die die App nicht speichert: ohne Netz «Geht ohne Netz nicht» mit dem Satz `offlineText`. */
@Composable
fun NoNetErrorState(error: io.github.sorry4nothing.cevios.net.ApiError, @androidx.annotation.StringRes offlineText: Int, modifier: Modifier = Modifier, onRetry: () -> Unit) =
    io.github.sorry4nothing.cevios.ui.ErrorState(
        error, onRetry, modifier,
        offlineTitle = R.string.state_no_net_title, offlineText = offlineText,
        maintenanceText = R.string.state_maintenance_direct,
    )

/** Ein Wort für Stufe oder Art mit der Zahl dahinter: «Wölfe, 5». */
fun joinDetail(vararg parts: String?): String? = parts.filterNotNull().filter { it.isNotBlank() }.joinToString(", ").ifBlank { null }

/** Die Bereiche der Einteilung; je einer ist ein Bildschirm, den das Blatt «Mehr» öffnet. */
enum class PlanArea { PARTICIPANTS, ROOMS, TRIPS, GROUPS, SHIFTS, SWAPS, COUNT }

/** Zeigt den Bildschirm zu einem Bereich der Einteilung. Schichtplan und Diensttausch verweisen aufeinander. */
@Composable
fun PlanScreen(
    area: PlanArea,
    vm: PlanningViewModel,
    camp: Camp?,
    rights: PlanRights,
    queue: QueueState,
    online: Boolean,
    onOpenQueue: () -> Unit,
    onOpenArea: (PlanArea) -> Unit,
    onBack: () -> Unit,
) {
    when (area) {
        PlanArea.PARTICIPANTS -> ParticipantsScreen(vm, camp, rights, queue, online, onOpenQueue, onBack)
        PlanArea.ROOMS -> RoomsScreen(vm, camp, rights, queue, online, onOpenQueue, onBack)
        PlanArea.TRIPS -> TripsScreen(vm, camp, rights, queue, online, onOpenQueue, onBack)
        PlanArea.GROUPS -> GroupsScreen(vm, camp, rights, queue, online, onOpenQueue, onBack)
        PlanArea.SHIFTS -> ShiftPlanScreen(vm, camp, rights, queue, online, onOpenQueue, onOpenSwaps = { onOpenArea(PlanArea.SWAPS) }, onBack = onBack)
        PlanArea.SWAPS -> SwapsScreen(vm, camp, rights, queue, online, onOpenQueue, onOpenShifts = { onOpenArea(PlanArea.SHIFTS) }, onBack = onBack)
        PlanArea.COUNT -> CountScreen(vm, camp, queue, online, onOpenQueue, onBack)
    }
}
