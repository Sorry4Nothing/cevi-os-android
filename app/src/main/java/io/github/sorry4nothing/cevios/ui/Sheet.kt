package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Radius
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/** Der Blattgriff (`cv-sheet__grip`): 32 × 4 dp in `outline`. */
@Composable
private fun SheetGrip() {
    Box(Modifier.padding(top = 14.dp, bottom = 8.dp).width(32.dp).height(4.dp).background(MaterialTheme.colorScheme.outline, Pill))
}

/**
 * Nur der Rahmen des Blatts (Fläche, Ecken, Griff, Scrim) für Blätter mit eigenem Inhalt und eigenen Überschriften, etwa die
 * Editoren der Lager-Module. Alles mit Titel und Schliessen-Knopf geht über [CeviSheet].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CeviSheetFrame(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl),
        scrimColor = MaterialTheme.colorScheme.scrim,
        dragHandle = { SheetGrip() },
        content = content,
    )
}

/**
 * Das Blatt von unten: Fläche `surfaceContainerHigh`, Ecken oben 24, Griff, Titel und ein Schliessen-Knopf. Es schliesst mit
 * Zurück, mit «Schliessen» und mit Ziehen, und es wird nie auf ein anderes Blatt gestapelt. `footer` ist eine feste Leiste unten
 * («Übernehmen»); der Inhalt scrollt darüber. Ohne `title` fehlt die Kopfzeile (das Blatt hat dann eigene Überschriften).
 */
@Composable
fun CeviSheet(
    onDismiss: () -> Unit,
    title: String? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    CeviSheetFrame(onDismiss) {
        if (title != null) {
            Row(
                Modifier.fillMaxWidth().padding(start = Spacing.s5, end = Spacing.s2),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f).semantics { heading() })
                RoundButton(HeaderButton(R.drawable.ic_cross, stringResource(R.string.close), onDismiss), plain = true)
            }
        }
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5, vertical = Spacing.s2),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
            content = content,
        )
        if (footer != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.s5, vertical = Spacing.s3), verticalArrangement = Arrangement.spacedBy(Spacing.s2), content = footer)
        } else {
            Box(Modifier.height(Spacing.s4))
        }
    }
}

/** Eine Aktion im Aktionsblatt: Wort, Icon, und ob sie gefährlich ist (steht zuletzt, in `error`). */
class SheetAction(val label: String, val onClick: () -> Unit, @DrawableRes val icon: Int? = null, val danger: Boolean = false)

/** Gefährliche Aktionen stehen immer zuletzt; sonst bleibt die Reihenfolge. Aktionen ohne Recht fehlen schon vorher in der Liste. */
fun List<SheetAction>.dangerLast(): List<SheetAction> = filterNot { it.danger } + filter { it.danger }

/** Aktionsblatt: Zeilen mit Icon zu einem Objekt, nur Aktionen mit Recht, gefährliche zuletzt. Jede Aktion schliesst das Blatt. */
@Composable
fun ActionRowsSheet(title: String, actions: List<SheetAction>, onDismiss: () -> Unit) {
    CeviSheet(onDismiss, title) {
        ListGroup {
            actions.dangerLast().forEachIndexed { index, action ->
                if (index > 0) ListDivider()
                ListRow(action.icon, action.label, onClick = { onDismiss(); action.onClick() }, danger = action.danger)
            }
        }
    }
}

/** Aktionsblatt aus Wort und Aktion; ohne Icons und ohne gefährliche Einträge. */
@Composable
fun ActionSheet(title: String, entries: List<Pair<String, () -> Unit>>, onDismiss: () -> Unit) =
    ActionRowsSheet(title, entries.map { (label, action) -> SheetAction(label, action) }, onDismiss)
