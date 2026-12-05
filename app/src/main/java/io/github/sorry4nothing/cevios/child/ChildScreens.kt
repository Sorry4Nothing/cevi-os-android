package io.github.sorry4nothing.cevios.child

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.StatePage

/**
 * Das Kind ist inaktiv (`teilnehmer.aktiv` ist `false`): Das Konto sieht nichts mehr. Statt einer Fehlerseite des Servers steht ein
 * Satz; der Avatar im Kopf führt weiter zu Profil und Abmelden.
 */
@Composable
fun ChildInactiveScreen(title: String) {
    Column(Modifier.fillMaxSize()) {
        Header(title = title, focusOnTitle = true)
        StatePage(R.drawable.ic_lock, stringResource(R.string.child_inactive_title), stringResource(R.string.child_inactive_text))
    }
}
