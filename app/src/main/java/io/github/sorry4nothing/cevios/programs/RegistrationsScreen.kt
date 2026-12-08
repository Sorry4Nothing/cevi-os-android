package io.github.sorry4nothing.cevios.programs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.images.LocalStageNames
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.Avatar
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * P4: wer zu einem Programm ja, nein oder noch nichts gesagt hat, für Leitende, Stufenleitungen, Abteilungsleitung und Entwickler. Nur zum
 * Ansehen: Eine fehlende Antwort bleibt offen, niemand ändert sie hier. Die Offenen stehen zuerst, ein Satz fasst die Zahlen zusammen.
 * `subtitle` nennt das Programm.
 */
@Composable
fun RegistrationsScreen(
    subtitle: String?,
    state: ApiResult<Registrations>?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Header(
            title = stringResource(R.string.registrations_title),
            subtitle = subtitle,
            back = HeaderButton(R.drawable.ic_back, if (subtitle != null) stringResource(R.string.back_to_program_named, subtitle) else stringResource(R.string.back_to_program), onBack),
            titleStyle = MaterialTheme.typography.headlineSmall,
            focusOnTitle = true,
        )
        when (state) {
            null -> CardSkeleton(stringResource(R.string.registrations_loading))
            is ApiResult.Failure -> ErrorState(state.error, onRetry, onToPrograms = onBack, homeLabel = R.string.back_to_program)
            is ApiResult.Ok -> RegistrationsContent(state.value)
        }
    }
}

private enum class Tab { CHILDREN, LEADERS }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegistrationsContent(data: Registrations) {
    var tab by rememberSaveable { mutableIntStateOf(Tab.CHILDREN.ordinal) }
    val selected = Tab.entries[tab]
    val counts = if (selected == Tab.CHILDREN) data.counts.children else data.counts.leaders
    val stages = LocalStageNames.current
    val tabsName = stringResource(R.string.registrations_people)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        Text(
            pluralStringResource(
                if (selected == Tab.CHILDREN) R.plurals.registrations_summary_children else R.plurals.registrations_summary_leaders,
                counts.total, counts.ja, counts.nein, counts.offen, counts.total,
            ),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = Spacing.s5).semantics { liveRegion = LiveRegionMode.Polite },
        )
        FlowRow(Modifier.padding(horizontal = Spacing.s5).pickGroup(tabsName), horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            PickPill(stringResource(R.string.registrations_tab_children, data.counts.children.total), selected == Tab.CHILDREN, { tab = Tab.CHILDREN.ordinal }, role = Role.Tab)
            PickPill(stringResource(R.string.registrations_tab_leaders, data.counts.leaders.total), selected == Tab.LEADERS, { tab = Tab.LEADERS.ordinal }, role = Role.Tab)
        }
        LazyColumn(
            contentPadding = PaddingValues(start = Spacing.s5, end = Spacing.s5, bottom = Spacing.s4),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selected == Tab.CHILDREN) {
                if (data.children.isEmpty()) item { NoticeBanner(NoticeKind.INFO, stringResource(R.string.registrations_empty_children)) }
                sectionsByAnswer(data.children) { it.status }.forEach { (group, people) ->
                    item(key = "children-$group") { SectionTitle(sectionTitle(group, people.size), Modifier.padding(top = Spacing.s2)) }
                    items(people, key = { it.id }) { PersonRow(it.name, stages[it.ageGroupId], null, it.status) }
                }
            } else {
                if (data.leaders.isEmpty()) item { NoticeBanner(NoticeKind.INFO, stringResource(R.string.registrations_empty_leaders)) }
                sectionsByAnswer(data.leaders) { it.status }.forEach { (group, people) ->
                    item(key = "leaders-$group") { SectionTitle(sectionTitle(group, people.size), Modifier.padding(top = Spacing.s2)) }
                    items(people, key = { it.id }) {
                        val role = stringResource(if (it.isGroupLeader) R.string.role_group_leader else R.string.role_leader)
                        PersonRow(it.title, listOfNotNull(it.fullName, role).joinToString(", "), it.imageUrl, it.status)
                    }
                }
            }
        }
    }
}

@Composable
private fun sectionTitle(group: AnswerGroup, count: Int): String = stringResource(
    when (group) {
        AnswerGroup.OPEN -> R.string.registrations_section_open
        AnswerGroup.YES -> R.string.registrations_section_yes
        AnswerGroup.NO -> R.string.registrations_section_no
    },
    count,
)

/** Eine Person: Profilbild oder Initiale, Name, darunter die Stufe (bei Leitenden Cevi-Name als Titel, voller Name und Rolle darunter) und der Stand als Wort. Name und Stand lesen sich als ein Element. */
@Composable
private fun PersonRow(name: String, subtitle: String?, imageUrl: String?, status: String) {
    val kind = registrationChip(status)
    val word = stringResource(
        when (kind) {
            ChipKind.YES -> R.string.button_yes
            ChipKind.NO -> R.string.button_no
            else -> R.string.registrations_chip_open
        },
    )
    CeviCard(description = listOfNotNull(name, subtitle, word).joinToString(", ")) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalAlignment = Alignment.CenterVertically) {
            Avatar(name, size = 36.dp, imageUrl = imageUrl, initialSize = 13.sp)
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge)
                subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            StatusChip(kind, word)
        }
    }
}
