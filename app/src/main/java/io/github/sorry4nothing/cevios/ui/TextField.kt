package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.cevi

/** Wie ein Textfeld gezeichnet wird: Ruhe, Fokus, Fehler oder gesperrt (ein Wert aus dem Konto). Fehler gilt vor Fokus. */
enum class FieldState { REST, FOCUS, ERROR, LOCKED }

fun fieldState(enabled: Boolean, focused: Boolean, error: String?): FieldState = when {
    !enabled -> FieldState.LOCKED
    error != null -> FieldState.ERROR
    focused -> FieldState.FOCUS
    else -> FieldState.REST
}

/** Zähler unter dem Feld: «44 / 300». */
fun fieldCounter(length: Int, max: Int): String = "$length / $max"

/**
 * Textfeld mit Label oben, wie im Design: Das Label ist immer sichtbar, das Feld mindestens 52 dp hoch (bei 200 %: 72), Ecken 12,
 * Rand 1 dp `outline`. Fokus: 2 dp `focus`. Fehler (`error`): 2 dp `error`, darunter Warn-Icon und Satz mit Ursache und Lösung; der
 * Satz wird angesagt, die Eingabe bleibt. `required` setzt das Wort «Pflicht» neben das Label (kein Sternchen). `showCounter` zeigt
 * «44 / 300»; mehr als `maxChars` Zeichen nimmt das Feld nicht an. `enabled = false` ist für Werte aus dem Konto: Der `hint`
 * sagt, wo man sie ändert. `hint` erklärt das Format unter dem Feld. `keyboardType` stellt die passende Tastatur ein.
 * Ein Fehler des ganzen Formulars gehört in ein Banner; wohin der Fokus springt, bestimmt der Bildschirm (`focusRequester`).
 */
@Composable
fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    maxChars: Int,
    modifier: Modifier = Modifier,
    hint: String? = null,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true,
    masked: Boolean = false,
    autofill: ContentType? = null,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    error: String? = null,
    required: Boolean = false,
    showCounter: Boolean = false,
    focusRequester: FocusRequester? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = MaterialTheme.cevi
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val state = fieldState(enabled, focused, error)
    val shape = MaterialTheme.shapes.small
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
            if (required) Text(stringResource(R.string.field_required), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        BasicTextField(
            value = value,
            onValueChange = { if (it.length <= maxChars) onValueChange(it) },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .semantics {
                    contentDescription = label
                    autofill?.let { this.contentType = it }
                    error?.let { this.error(it) }
                },
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = if (state == FieldState.LOCKED) colors.onDisabled else scheme.onSurface),
            cursorBrush = SolidColor(scheme.onSurface),
            singleLine = minLines == 1,
            minLines = minLines,
            interactionSource = interaction,
            visualTransformation = if (masked) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
                autoCorrectEnabled = keyboardType == KeyboardType.Text,
                keyboardType = keyboardType,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
            decorationBox = { inner ->
                val borderWidth = if (state == FieldState.FOCUS || state == FieldState.ERROR) 2.dp else 1.dp
                val borderColor = when (state) {
                    FieldState.REST -> scheme.outline
                    FieldState.FOCUS -> colors.focus
                    FieldState.ERROR -> scheme.error
                    FieldState.LOCKED -> scheme.outlineVariant
                }
                // Mit Knopf am Ende (48 dp) bleibt im Feld nur ein schmaler Rand.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Metrics.textField.dp())
                        .background(if (state == FieldState.LOCKED) colors.disabledContainer else scheme.surfaceContainerLow, shape)
                        .border(borderWidth, borderColor, shape)
                        .padding(
                            start = 16.dp,
                            end = if (trailing == null) 16.dp else 2.dp,
                            top = if (trailing == null) 14.dp else 2.dp,
                            bottom = if (trailing == null) 14.dp else 2.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { inner() }
                    trailing?.invoke()
                }
            },
        )
        if (error != null) {
            Row(
                Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(painterResource(R.drawable.ic_warning), contentDescription = null, tint = scheme.error, modifier = Modifier.padding(top = 1.dp).size(Metrics.smallIcon.dp()))
                Text(error, style = MaterialTheme.typography.bodyMedium, color = scheme.error)
            }
        }
        // Ein Hinweis erscheint nach dem Tippen auf «Speichern»: Der Screenreader sagt ihn an.
        if (hint != null || showCounter) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hint != null) {
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                    )
                } else {
                    Box(Modifier.weight(1f))
                }
                if (showCounter) Text(fieldCounter(value.length, maxChars), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
        }
    }
}
