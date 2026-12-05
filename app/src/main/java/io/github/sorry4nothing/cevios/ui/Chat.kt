package io.github.sorry4nothing.cevios.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Radius
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * Zustand einer eigenen Nachricht unter dem Text: wird gesendet, gesendet, wartet (noch nicht beim Server) oder nicht gesendet (mit
 * «Nochmals senden»).
 */
enum class BubbleState(@StringRes val text: Int) {
    SENDING(R.string.message_sending),
    SENT(R.string.change_sent),
    WAITING(R.string.change_waiting),
    NOT_SENT(R.string.bubble_not_sent),
}

/** Ab so vielen Zeichen zeigt die Eingabezeile den Zähler («1820 / 2000»). */
const val CHAT_COUNTER_FROM = 1_800

/** Der Zähler unter der Eingabe: leer bis 1800 Zeichen, danach «1820 / 2000». */
fun chatCounter(length: Int, max: Int): String? = if (length >= CHAT_COUNTER_FROM) fieldCounter(length, max) else null

/** Die Blase nimmt höchstens 82 % der Breite, bei 200 % Schrift 94 %. */
fun bubbleMaxWidthFraction(fontScale: Float): Float = Metric(0.82f, 0.94f).at(fontScale)

/**
 * Der Satz, den TalkBack zur Blase liest: Name (bei fremden), Text, Zeit und Zustand als ein Satz; die Aktionen stehen als
 * Screenreader-Aktionen daneben.
 */
fun bubbleSpokenText(author: String?, text: String, time: String, state: String?): String =
    listOfNotNull(author?.takeIf { it.isNotBlank() }?.let { "$it:" }, text, bubbleMeta(time, state).takeIf { it.isNotEmpty() }).joinToString(" ")

/**
 * Die Zeile unter dem Text: «13:10, gesendet». Der Zustand steht klein nach der Zeit; steht keine Zeit da (die Nachricht ist noch
 * nicht beim Server), steht er allein und gross geschrieben: «Nicht gesendet».
 */
fun bubbleMeta(time: String, state: String?): String = when {
    state.isNullOrBlank() -> time
    time.isBlank() -> state
    else -> "$time, ${state.replaceFirstChar { it.lowercase() }}"
}

/**
 * Eine Nachricht als Blase. Fremde stehen links (`surfaceContainerLow` mit Rand, Name darüber in `accent`), eigene rechts (`secondary`).
 * Zeit und Zustand stehen unter dem Text. «Nicht gesendet» bietet «Nochmals senden» an, das die Person selbst tippt; die App
 * sendet nie still nochmals. `onActions` öffnet die Aktionen: mit langem Drücken und, als sichtbare Alternative, mit einem Tipp auf
 * die Blase. Ohne Aktion gibt es keines von beiden.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatBubble(
    text: String,
    own: Boolean,
    time: String,
    modifier: Modifier = Modifier,
    author: String? = null,
    subline: String? = null,
    state: BubbleState? = null,
    onRetry: (() -> Unit)? = null,
    screenReaderActions: List<Pair<String, () -> Unit>> = emptyList(),
    onActions: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Radius.lg)
    val content = if (own) scheme.onSecondary else scheme.onSurface
    val muted = if (own) MaterialTheme.cevi.onSecondaryMuted else scheme.onSurfaceVariant
    val stateText = state?.let { stringResource(it.text) }
    val spoken = bubbleSpokenText(author, text, time, stateText)
    val source = remember { MutableInteractionSource() }
    val fraction = bubbleMaxWidthFraction(LocalDensity.current.fontScale)
    Box(modifier.fillMaxWidth(), contentAlignment = if (own) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            Modifier
                .fillMaxWidth(fraction)
                .clip(shape)
                .background(if (own) scheme.secondary else scheme.surfaceContainerLow)
                .then(if (own) Modifier else Modifier.border(1.dp, scheme.outlineVariant, shape))
                .pressedOverlay(source, shape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = if (own) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(Spacing.s1),
        ) {
            // Der Satz für TalkBack deckt Name, Text, Zeit und Zustand ab; «Nochmals senden» bleibt ein eigener Knopf daneben.
            Column(
                Modifier
                    .focusRing(MaterialTheme.shapes.small)
                    .semantics(mergeDescendants = true) {
                        contentDescription = spoken
                        customActions = screenReaderActions.map { (label, run) -> CustomAccessibilityAction(label) { run(); true } }
                    }
                    .then(
                        if (onActions != null) {
                            Modifier.combinedClickable(interactionSource = source, indication = null, role = Role.Button, onLongClick = onActions, onClick = onActions)
                        } else {
                            Modifier
                        },
                    ),
                horizontalAlignment = if (own) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(Spacing.s1),
            ) {
                if (!own && author != null) Text(author, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.cevi.accent)
                Text(text, style = MaterialTheme.typography.bodyLarge, color = content)
                subline?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = content) }
                bubbleMeta(time, stateText).takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = muted) }
            }
            if (state == BubbleState.NOT_SENT && onRetry != null) {
                Text(
                    stringResource(R.string.bubble_retry),
                    style = MaterialTheme.typography.labelLarge.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
                    color = content,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .focusRing(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button, onClick = onRetry)
                        .padding(vertical = 12.dp),
                )
            }
        }
    }
}

/** Tagestrenner im Gespräch: «Heute», «Gestern» oder «Sa 5.12.» in einer Pille `surfaceContainer`. Der einzige zentrierte Chat-Baustein. */
@Composable
fun DaySeparator(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer, Pill).padding(horizontal = Spacing.s3, vertical = Spacing.s1),
        )
    }
}

/**
 * Der Sende-Knopf der Eingabezeile: rund, `primary`, 48 dp (bei 200 %: 64). Beim Senden steht ein Ladekreis statt des Pfeils, der
 * Knopf nimmt keinen zweiten Tipp an und der Screenreader hört den Zustand. Er sperrt nie die App: Die Ladeanzeige bleibt am Knopf.
 */
@Composable
fun SendButton(description: String, runningDescription: String, running: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val size = Metrics.sendButton.dp()
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(size)
            .focusRing(Pill)
            .clip(Pill)
            .background(scheme.primary)
            .pressedOverlay(source, Pill)
            .clickable(interactionSource = source, indication = null, enabled = !running, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = description
                if (running) stateDescription = runningDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        if (running) Spinner(size = Metrics.icon.dp(), color = scheme.onPrimary)
        else Icon(painterResource(R.drawable.ic_send), contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(Metrics.icon.dp()))
    }
}

/** Statt der Eingabe: Der Satz mit Auge-Icon für Konten, die nur lesen. Es gibt dann weder Bild- noch Nummernknöpfe. */
@Composable
fun ChatReadOnlyNote(text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainer)
            .padding(horizontal = Spacing.s5, vertical = Spacing.s4)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_eye), contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(Metrics.icon.dp()))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
    }
}
