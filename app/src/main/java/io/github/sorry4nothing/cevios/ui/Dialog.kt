package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * Dialog nach der Regeltabelle des Design Systems: Ja/Nein-Rückfrage und eine kurze Eingabe. Alles mit Auswahl, Aktionen zu einem
 * Objekt oder einem kurzen Formular ist ein Blatt ([CeviSheet]), alles mit mehr als drei Feldern eine Seite.
 *
 * Fläche `surfaceContainerHigh`, Ecken 24, Innenabstand 24. Der Titel ist die Frage, ein Satz sagt die Folge, der Knopf nennt sie
 * («Neu erzeugen», nicht «OK»), «Abbrechen» steht als Textknopf links davon. Der Dialog ist nur so hoch wie sein Inhalt und
 * scrollt bei grosser Schrift.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CeviDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(Spacing.s6).widthIn(max = 560.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(Spacing.s6),
                verticalArrangement = Arrangement.spacedBy(Spacing.s3),
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) { content() }
                FlowRow(
                    Modifier.fillMaxWidth().padding(top = Spacing.s2),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

/** Fliesstext im Dialog: `body` in `onSurfaceVariant`. */
@Composable
fun DialogText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * Rückfrage vor einer seltenen, folgenreichen Aktion (Kalender-Link neu erzeugen, Person «Nicht dabei», Bestellung stornieren): Der
 * Titel ist die Frage, der Knopf nennt die Folge. `destructive` setzt die Bestätigung als Knopf «Gefahr» (Rand und Wort in `error`,
 * nie rot gefüllt). Häufige, umkehrbare Aktionen fragen nicht, sie bieten «Rückgängig» im Banner an ([UndoBanner]).
 */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    /** Wort für den Rückzug, wenn «Abbrechen» nicht passt («Behalten»). */
    dismissLabel: String? = null,
) {
    CeviDialog(
        title = title,
        onDismiss = onDismiss,
        confirmButton = { if (destructive) DangerButton(confirmLabel, onConfirm) else PrimaryButton(confirmLabel, onConfirm) },
        dismissButton = { TextActionButton(dismissLabel ?: stringResource(R.string.cancel), onDismiss) },
    ) { DialogText(text) }
}

/** Das Muster für einen Wunsch der Person, nach den Regeln des Design Systems: Dialog, Blatt, Menü oder Seite. */
enum class WindowKind { DIALOG, SHEET, MENU, PAGE }

/** Was die Person tun will: so wählt man das Fenster (Regeltabelle «Dialog, Blatt, Menü: wann was»). */
enum class WindowNeed { CONFIRM, SHORT_INPUT, CHOOSE, ACTIONS_FOR_OBJECT, SHORT_FORM, SWITCH_AREA, SWITCH_VIEW, LONG_FORM }

fun windowFor(need: WindowNeed, fieldCount: Int = 0): WindowKind = when (need) {
    WindowNeed.CONFIRM, WindowNeed.SHORT_INPUT -> WindowKind.DIALOG
    WindowNeed.CHOOSE, WindowNeed.ACTIONS_FOR_OBJECT -> WindowKind.SHEET
    WindowNeed.SHORT_FORM -> if (fieldCount > 3) WindowKind.PAGE else WindowKind.SHEET
    WindowNeed.SWITCH_AREA, WindowNeed.SWITCH_VIEW -> WindowKind.MENU
    WindowNeed.LONG_FORM -> WindowKind.PAGE
}

/** Wie eine umkehrbare oder folgenreiche Aktion bestätigt wird. */
enum class Confirmation { UNDO, QUESTION, NONE }

/** Häufig und umkehrbar: «Rückgängig»; selten und folgenreich: Rückfrage; Abmelden: nichts, es geht nichts verloren. */
fun confirmationFor(frequent: Boolean, reversible: Boolean, losesNothing: Boolean = false): Confirmation = when {
    losesNothing -> Confirmation.NONE
    frequent && reversible -> Confirmation.UNDO
    else -> Confirmation.QUESTION
}
