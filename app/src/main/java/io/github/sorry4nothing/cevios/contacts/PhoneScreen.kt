package io.github.sorry4nothing.cevios.contacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.auth.joinNames
import io.github.sorry4nothing.cevios.chat.PhoneState
import io.github.sorry4nothing.cevios.ui.ActionBar
import io.github.sorry4nothing.cevios.ui.ButtonKind
import io.github.sorry4nothing.cevios.ui.CeviButton
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.LabeledTextField
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/** Der Satz am Feld zu einem Grund (Board PR6): sagt, was nicht stimmt, und zeigt eine Schreibweise. */
fun phoneProblemText(problem: PhoneProblem): Int = when (problem) {
    PhoneProblem.TOO_SHORT -> R.string.phone_err_short
    PhoneProblem.TOO_LONG -> R.string.phone_err_long
    PhoneProblem.CHARACTERS -> R.string.phone_err_chars
}

/**
 * Die eigene Telefonnummer eintragen, ändern oder entfernen (Board PR6, F-07). Sie ist freiwillig; der Satz oben sagt ehrlich, wer sie
 * sieht: Eltern eines Kindes der Stufe und die Leitenden dieser Stufe. «Nummer speichern» bleibt bedienbar und nennt den Grund am Feld,
 * wenn die Eingabe nicht geht. `canSet` ist falsch, wenn die Person keine Stufenleitung mehr ist: Dann geht nur noch Entfernen.
 */
@Composable
fun PhoneScreen(
    phone: String?,
    canSet: Boolean,
    state: PhoneState,
    /** Namen der Stufen, in denen die Person Stufenleitung ist; leer, wenn unbekannt. */
    stageNames: List<String>,
    onSave: (String) -> Unit,
    onBack: () -> Unit,
) {
    var input by rememberSaveable { mutableStateOf(phone.orEmpty()) }
    // Der Grund steht erst nach dem ersten «Nummer speichern»; danach prüft das Feld bei jeder Änderung mit.
    var tried by rememberSaveable { mutableStateOf(false) }
    // Welcher Knopf läuft: «Entfernen» und «Speichern» schicken beide dieselbe Anfrage.
    var removing by remember { mutableStateOf(false) }
    val trimmed = input.trim()
    val problem = if (tried) PhoneRules.problem(trimmed) ?: PhoneProblem.TOO_SHORT.takeIf { trimmed.isEmpty() } else null
    val who = if (stageNames.isEmpty()) stringResource(R.string.phone_visible_to_own) else stringResource(R.string.phone_visible_to, joinNames(stageNames, stringResource(R.string.profile_and)))
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Header(
                title = stringResource(R.string.phone_title),
                back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_profile), onBack),
                titleStyle = MaterialTheme.typography.headlineMedium,
                focusOnTitle = true,
            )
            Column(Modifier.padding(horizontal = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                Text(stringResource(R.string.phone_visible, who), style = MaterialTheme.typography.bodyLarge)
                if (!canSet) NoticeBanner(NoticeKind.WARNING, stringResource(R.string.phone_no_role))
                LabeledTextField(
                    label = stringResource(R.string.phone_label),
                    value = input,
                    onValueChange = { input = it },
                    maxChars = PhoneRules.MAX_LENGTH,
                    hint = stringResource(R.string.phone_hint),
                    keyboardType = KeyboardType.Phone,
                    enabled = canSet && !state.running,
                    error = problem?.let { stringResource(phoneProblemText(it)) },
                )
                SlowHint(state.running)
                state.error?.let { NoticeBanner(NoticeKind.ERROR, stringResource(it.text)) }
                if (!phone.isNullOrBlank()) {
                    CeviButton(
                        ButtonKind.TEXT,
                        stringResource(R.string.phone_remove),
                        onClick = { removing = true; onSave("") },
                        enabled = !state.running || removing,
                        loading = state.running && removing,
                        loadingText = stringResource(R.string.saving),
                    )
                }
            }
        }
        if (canSet) {
            ActionBar(
                label = stringResource(R.string.phone_save),
                onClick = {
                    removing = false
                    tried = true
                    if (trimmed == phone.orEmpty().trim() && trimmed.isNotEmpty()) onBack()
                    else if (PhoneRules.valid(trimmed)) onSave(trimmed)
                },
                loading = state.running && !removing,
                loadingText = stringResource(R.string.saving),
            )
        }
    }
}
