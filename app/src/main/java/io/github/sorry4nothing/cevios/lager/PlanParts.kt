package io.github.sorry4nothing.cevios.lager

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.Avatar
import io.github.sorry4nothing.cevios.ui.CeviSheet
import io.github.sorry4nothing.cevios.ui.CheckRow
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.RadioRow
import io.github.sorry4nothing.cevios.ui.RoundButton
import io.github.sorry4nothing.cevios.ui.SearchField
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.needsSearch
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.pressedOverlay
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Box

/**
 * Eine Zeile mit Avatar und Name (Boards B6-01 bis B6-03): Name, darunter eine Angabe, rechts Etiketten und, wenn die Person etwas
 * ändern darf, ein runder Knopf «Aktionen für Name». Die Zeile ist für den Screenreader ein ganzer Satz (`spoken`); der Avatar ist
 * dekorativ. Ohne `onClick` ist die Zeile nur Anzeige. Die Zeile ist mindestens 56 dp hoch.
 */
@Composable
fun AvatarRow(
    name: String,
    imageUrl: String?,
    spoken: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    menu: HeaderButton? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val shape = MaterialTheme.shapes.small
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touchTarget)
            .then(
                if (onClick != null) {
                    Modifier.focusRing(shape).clip(shape).pressedOverlay(source, shape)
                        .clickable(interactionSource = source, indication = null, onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(vertical = Spacing.s1),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = spoken },
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(name, imageUrl = imageUrl)
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge)
                subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            trailing?.invoke(this)
        }
        menu?.let { RoundButton(it, plain = true) }
    }
}

/** Die Zeilen einer Karte mit Trennlinie dazwischen. */
@Composable
fun PersonRows(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), content = content)
}

/** Das Blatt «Verschieben nach …» mit Suche und einer Zeile je Ziel (Board B6-02.2); «Übernehmen» gilt erst mit einer Wahl. */
class MoveTarget(val key: String, val label: String, val detail: String?, val here: Boolean = false)

@Composable
fun MoveSheet(title: String, searchLabel: String, targets: List<MoveTarget>, onApply: (String) -> Unit, onDismiss: () -> Unit) {
    var picked by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val shown = if (query.isBlank()) targets else targets.filter { it.label.contains(query.trim(), ignoreCase = true) }
    CeviSheet(
        onDismiss, title,
        footer = {
            PrimaryButton(stringResource(R.string.task_apply), { picked?.let(onApply) }, Modifier.fillMaxWidth(), enabled = picked != null)
            TextActionButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
        },
    ) {
        if (needsSearch(targets.size)) SearchField(query, { query = it }, searchLabel)
        Column(Modifier.pickGroup(title)) {
            shown.forEach { t ->
                RadioRow(t.label, t.detail, picked == t.key, { picked = t.key }, enabled = !t.here)
            }
        }
    }
}

/**
 * Mehrere Personen wählen (Boards B6-02.3, B6-03.2, B6-04.2): Suchfeld, eine Zeile je Person mit Kästchen, unten «n Personen
 * zuweisen», aktiv erst mit einer Wahl. `header` steht über der Liste (Auswahl des Ziels).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PickPeopleSheet(
    title: String,
    searchLabel: String,
    items: List<PickItem>,
    confirmLabel: @Composable (Int) -> String,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    emptyText: String,
    loading: Boolean = false,
    busy: Boolean = false,
    enabledExtra: Boolean = true,
    /** Schon gewählt (die Besetzung eines Dienstes); mit `canConfirm` lässt sich auch eine leere Wahl übernehmen. */
    initial: Set<String> = emptySet(),
    canConfirm: (Set<String>) -> Boolean = { it.isNotEmpty() },
    header: @Composable ColumnScope.() -> Unit = {},
) {
    var picked by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    val shown = if (query.isBlank()) items else items.filter { it.label.contains(query.trim(), ignoreCase = true) || it.detail?.contains(query.trim(), ignoreCase = true) == true }
    CeviSheet(
        onDismiss, title,
        footer = {
            PrimaryButton(
                confirmLabel(picked.size), { onConfirm(picked) }, Modifier.fillMaxWidth(),
                enabled = canConfirm(picked) && enabledExtra, loading = busy, loadingText = stringResource(R.string.plan_saving),
            )
            TextActionButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
        },
    ) {
        header()
        if (needsSearch(items.size)) SearchField(query, { query = it }, searchLabel)
        when {
            loading -> Text(stringResource(R.string.plan_loading), style = MaterialTheme.typography.bodyMedium)
            items.isEmpty() -> Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> shown.forEach { item -> CheckRow(item.label, item.detail, item.key in picked, { picked = picked.toggled(item.key) }) }
        }
    }
}

/** Pillen einer Auswahl (Stufe, Gruppe, Zimmer) mit Namen für den Screenreader. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillChoice(name: String, options: List<Pair<String, String>>, picked: String?, onPick: (String) -> Unit) {
    FlowRow(Modifier.pickGroup(name), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        options.forEach { (key, label) -> PickPill(label, picked == key, { onPick(key) }) }
    }
}

/** Das Scrollen der Seite mit einer festen Leiste darunter (Aktionsleiste): der Inhalt scrollt, die Leiste bleibt. */
@Composable
fun ScrollPage(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s3, vertical = Spacing.s2),
        verticalArrangement = Arrangement.spacedBy(Spacing.s2), content = content,
    )
}
