package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/** Die Antwort auf eine Zusage und was gerade damit geschieht. */
enum class RsvpPhase { OPEN, SAVING, SENT, CLOSED }

/** Was der Satz unter den Pillen sagt: erst nichts, beim Speichern «Wird gespeichert …», danach «Gesendet um 14:32». Geschlossen: nichts. */
fun rsvpPhase(isOpen: Boolean, pendingAnswer: Boolean?, sentAt: String?): RsvpPhase = when {
    !isOpen -> RsvpPhase.CLOSED
    pendingAnswer != null -> RsvpPhase.SAVING
    sentAt != null -> RsvpPhase.SENT
    else -> RsvpPhase.OPEN
}

/** TalkBack liest die Pille so: «Ja, Lia» und «Nein, Lia»; der Zustand «ausgewählt» kommt vom System. */
fun rsvpPillDescription(word: String, name: String): String = "$word, $name"

/**
 * Zusage: Ja oder Nein zu einem Programm, für jedes eigene Kind (Eltern) oder für sich selbst (Leitende). Die Frage steht als Satz
 * («Kommt Lia?»), darunter zwei gleich breite Pillen. Nach dem Tipp lädt die Pille, dann ist sie gewählt und «Gesendet um 14:32»
 * steht da; es gibt keinen zweiten Knopf «Senden». Geschlossen (Programm begonnen oder abgesagt) fehlen die Pillen: Es steht ein
 * Chip mit der Antwort da und ein Satz, warum. Nur wen es betrifft, kann zusagen.
 */
@Composable
fun RsvpCard(
    name: String,
    question: String,
    answer: String?,
    isOpen: Boolean,
    locked: Boolean,
    pendingAnswer: Boolean?,
    sentAt: String?,
    closedReason: String?,
    onAnswer: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    avatarName: String? = null,
    avatarUrl: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val phase = rsvpPhase(isOpen, pendingAnswer, sentAt)
    Column(
        modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainerLow, shape)
            .border(1.dp, scheme.outlineVariant, shape)
            .padding(horizontal = Spacing.s4, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            avatarName?.let { Avatar(it, size = 40.dp, imageUrl = avatarUrl) }
            Text(question, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
        }
        if (phase == RsvpPhase.CLOSED) {
            when (answer) {
                "ja" -> StatusChip(ChipKind.YES, stringResource(R.string.rsvp_yes))
                "nein" -> StatusChip(ChipKind.NO, stringResource(R.string.rsvp_no))
                else -> StatusChip(ChipKind.PENDING, stringResource(R.string.rsvp_pending))
            }
            closedReason?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) }
        } else {
            Row(Modifier.selectableGroup().fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                RsvpPill(true, answer == "ja", !locked, pendingAnswer == true, name, Modifier.weight(1f)) { onAnswer(true) }
                RsvpPill(false, answer == "nein", !locked, pendingAnswer == false, name, Modifier.weight(1f)) { onAnswer(false) }
            }
            when (phase) {
                RsvpPhase.SAVING -> Text(
                    stringResource(R.string.registration_saving),
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                RsvpPhase.SENT -> Text(
                    stringResource(R.string.rsvp_sent, sentAt.orEmpty()),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.cevi.onSuccessContainer,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                else -> {}
            }
        }
    }
}

/** Die Pille der Zusage: gleich breit, mittig; gewählt `accent` mit Häkchen, offen mit Rand. Haptik «Confirm» bei Ja, «Reject» bei Nein. */
@Composable
private fun RsvpPill(attending: Boolean, selected: Boolean, active: Boolean, loading: Boolean, name: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.cevi
    val scheme = MaterialTheme.colorScheme
    val content = if (selected) colors.onAccent else scheme.onSurface
    val word = stringResource(if (attending) R.string.button_yes else R.string.button_no)
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = Metrics.pill.dp())
            .focusRing(Pill)
            .clip(Pill)
            .then(if (selected) Modifier.background(colors.accent) else Modifier.border(1.dp, scheme.outline, Pill))
            .pressedOverlay(source, Pill)
            .selectable(selected = selected, enabled = active, role = Role.RadioButton, interactionSource = source, indication = null, onClick = {
                haptic.performHapticFeedback(if (attending) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
                onClick()
            })
            .padding(horizontal = Spacing.s4)
            .clearAndSetSemantics { contentDescription = rsvpPillDescription(word, name) },
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) Spinner(size = Metrics.smallIcon.dp(), color = content)
        else if (selected) Icon(painterResource(R.drawable.ic_check_selected), contentDescription = null, tint = content, modifier = Modifier.size(Metrics.smallIcon.dp()))
        Text(word, style = MaterialTheme.typography.labelLarge, color = content)
    }
}
