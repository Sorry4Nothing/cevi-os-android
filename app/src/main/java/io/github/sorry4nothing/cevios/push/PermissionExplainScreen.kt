package io.github.sorry4nothing.cevios.push

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * «Mitteilungen erlauben?» (Board PR5, F-14): Die Erklärung kommt vor der Frage des Systems, einmal nach dem ersten Anmelden. «Später»
 * ist dem «Weiter» gleichwertig (gleich grosser Knopf); wer «Später» wählt, wird nicht mehr von sich aus gefragt. Unter dem Titel
 * steht kein Kopf-Knopf: Die Seite hat nur diese zwei Wege.
 */
@Composable
fun PermissionExplainScreen(onContinue: () -> Unit, onLater: () -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())) {
        Header(title = stringResource(R.string.permission_title), mode = null, profile = null, focusOnTitle = true)
        Column(Modifier.padding(horizontal = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            Text(stringResource(R.string.permission_text), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.permission_next), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                PrimaryButton(stringResource(R.string.permission_continue), onContinue, Modifier.fillMaxWidth())
                OutlinedPillButton(stringResource(R.string.permission_later), onLater, Modifier.fillMaxWidth())
            }
        }
    }
}
