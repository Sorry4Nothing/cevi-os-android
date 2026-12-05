package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * Menü unter dem Kopf: Wechsel des Bereichs oder der Ansicht, Fläche `surfaceContainerHigh`, Ecken 24, Rand 1 dp
 * `outlineVariant`. Ein Tipp daneben oder Zurück schliesst es; das Wählen eines Eintrags auch. `title` ist der Name der Gruppe für
 * den Screenreader («Bereich wechseln»). Einträge: [MenuItem].
 */
@Composable
fun CeviMenu(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 56.dp, start = Spacing.s3, end = Spacing.s3),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                // Antippen im Menü schliesst es nicht: nur das Wählen eines Eintrags.
                Modifier.fillMaxWidth().clickable(enabled = false) {},
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(8.dp).selectableGroup().semantics { paneTitle = title },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) { content() }
            }
        }
    }
}

/** Trennlinie zwischen zwei Gruppen im Menü. */
@Composable
fun MenuDivider() = HorizontalDivider(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

/**
 * Ein Eintrag im Menü (`cv-menu__item`): mindestens 56 dp, Icon in `accent` (gedämpft bei `muted`), Titel, Zweittext, rechts
 * `mark` und bei der Wahl ein Häkchen. `radio`: Teil einer Auswahl (Rolle «Radio»), sonst ein Knopf.
 */
@Composable
fun MenuItem(
    @DrawableRes icon: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    selected: Boolean = false,
    radio: Boolean = true,
    muted: Boolean = false,
    mark: (@Composable () -> Unit)? = null,
) {
    val shape = MaterialTheme.shapes.medium
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .focusRing(shape)
            .clip(shape)
            .then(if (selected) Modifier.background(MaterialTheme.colorScheme.surfaceContainer) else Modifier)
            .pressedOverlay(source, shape)
            .then(
                if (radio) Modifier.selectable(selected = selected, role = Role.RadioButton, interactionSource = source, indication = null, onClick = onClick)
                else Modifier.clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick),
            )
            .padding(horizontal = 14.dp, vertical = Spacing.s2),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.cevi.accent, modifier = Modifier.size(Metrics.icon.dp()))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        mark?.invoke()
        if (selected) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = MaterialTheme.cevi.accent, modifier = Modifier.size(Metrics.smallIcon.dp()))
    }
}
