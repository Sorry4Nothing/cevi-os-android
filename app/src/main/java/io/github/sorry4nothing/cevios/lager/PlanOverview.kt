package io.github.sorry4nothing.cevios.lager

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.EmptyState
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.ListRow
import io.github.sorry4nothing.cevios.ui.ReselectToTop
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * Die Seiten der Einteilung in der Reihenfolge des Boards E0 (Teilnehmende, Zimmer und Zelte, Fahrten, Programmgruppen,
 * Schichtplan, Diensttausch, Abzählen), die diese Rolle sehen darf. Die Rechte kommen aus dem Lagerdetail (`rechte`), nie aus der Rolle.
 */
object PlanOverviewRules {
    fun areas(p: CampPermissions): List<PlanArea> = buildList {
        if (p.may("teilnehmer.lesen")) add(PlanArea.PARTICIPANTS)
        if (p.may("einteilung.lesen")) addAll(listOf(PlanArea.ROOMS, PlanArea.TRIPS, PlanArea.GROUPS, PlanArea.SHIFTS))
        if (p.may("diensttausch.anfragen", "diensttausch.entscheiden")) add(PlanArea.SWAPS)
        if (p.may("teilnehmer.lesen")) add(PlanArea.COUNT)
    }

    /** Ob der Reiter «Einteilung» im Dock steht: Solange das Lagerdetail fehlt (`known` ist `false`), steht er, danach nur mit mindestens einer Seite. */
    fun showTab(known: Boolean, p: CampPermissions): Boolean = !known || areas(p).isNotEmpty()

    @StringRes
    fun title(area: PlanArea): Int = when (area) {
        PlanArea.PARTICIPANTS -> R.string.participants_title
        PlanArea.ROOMS -> R.string.rooms_title
        PlanArea.TRIPS -> R.string.trips_title
        PlanArea.GROUPS -> R.string.groups_title
        PlanArea.SHIFTS -> R.string.shifts_title
        PlanArea.SWAPS -> R.string.swaps_title
        PlanArea.COUNT -> R.string.count_title
    }

    @DrawableRes
    fun icon(area: PlanArea): Int = when (area) {
        PlanArea.PARTICIPANTS -> R.drawable.ic_profile
        PlanArea.ROOMS -> R.drawable.ic_tent
        PlanArea.TRIPS -> R.drawable.ic_location
        PlanArea.GROUPS -> R.drawable.ic_group
        PlanArea.SHIFTS -> R.drawable.ic_list_check
        PlanArea.SWAPS -> R.drawable.ic_refresh
        PlanArea.COUNT -> R.drawable.ic_check
    }
}

/**
 * Der Reiter «Einteilung» (Board E0): der Einstieg in die Seiten der Einteilung. Das Gerüst zeigt nur die Zeilen zu den vorhandenen
 * Bildschirmen; die Übersicht mit offenen Punkten je Teil und «Dein Platz» des Teams gehören zum Paket Lager.
 */
@Composable
fun PlanOverviewScreen(
    camp: Camp?,
    permissions: CampPermissions,
    queue: QueueState,
    online: Boolean,
    onOpenQueue: () -> Unit,
    onOpen: (PlanArea) -> Unit,
) {
    CampPage(title = stringResource(R.string.tab_plan), camp = camp, queue = queue, online = online, onOpenQueue = onOpenQueue, writer = null) {
        val areas = PlanOverviewRules.areas(permissions)
        when {
            camp == null -> CardSkeleton(stringResource(R.string.camp_loading), count = 2)
            areas.isEmpty() -> EmptyState(R.drawable.ic_bed, stringResource(R.string.plan_empty_title), stringResource(R.string.plan_empty_text))
            else -> {
                val scroll = rememberScrollState()
                ReselectToTop(scroll)
                Column(
                    Modifier.verticalScroll(scroll).padding(horizontal = Spacing.s3, vertical = Spacing.s2),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                ) {
                    Text(
                        stringResource(R.string.plan_intro),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.s2),
                    )
                    ListGroup {
                        areas.forEachIndexed { index, area ->
                            if (index > 0) ListDivider()
                            ListRow(PlanOverviewRules.icon(area), stringResource(PlanOverviewRules.title(area)), onClick = { onOpen(area) }, chevron = true)
                        }
                    }
                }
            }
        }
    }
}
