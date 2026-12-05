package io.github.sorry4nothing.cevios.lager

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.ListRow

/**
 * Pinnwand und Chat liegen im Lager nicht mehr im Dock, sondern im Start und oben im Blatt «Mehr» (Board N0). Diese zwei Zeilen
 * sind der Einstieg im Start, bis die Abschnitte des Starts (Paket Lager) die Pinnwand selbst zeigen.
 */
@Composable
fun CampLinks(unreadChats: Int, onPinboard: () -> Unit, onChat: () -> Unit) {
    ListGroup {
        ListRow(R.drawable.ic_pin, stringResource(R.string.pinboard_title), onClick = onPinboard, chevron = true)
        ListDivider()
        ListRow(
            R.drawable.ic_chat, stringResource(R.string.chat_title),
            value = if (unreadChats > 0) pluralStringResource(R.plurals.unread_messages, unreadChats, unreadChats) else null,
            onClick = onChat, chevron = true,
        )
    }
}
