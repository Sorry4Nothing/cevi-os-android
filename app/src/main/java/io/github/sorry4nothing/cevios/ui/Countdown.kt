package io.github.sorry4nothing.cevios.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.sorry4nothing.cevios.R
import kotlinx.coroutines.delay

/** Ab so vielen Sekunden zählt die Anzeige in Minuten («4:32 Minuten»), darunter in Sekunden. */
private const val MINUTES_FROM_SECONDS = 60

/** Minuten und Sekunden einer Wartezeit, wenn sie als «4:32» gezeigt wird; `null` darunter (dann zählt sie in Sekunden). */
fun countdownMinutes(seconds: Int): Pair<Int, Int>? =
    if (seconds >= MINUTES_FROM_SECONDS) seconds / 60 to seconds % 60 else null

/** Die Wartezeit läuft sichtbar ab (Sekunde für Sekunde) und endet bei 0; der Wert wird bei einer neuen Wartezeit neu gesetzt. */
@Composable
fun rememberCountdown(seconds: Int?): Int {
    var left by remember(seconds) { mutableIntStateOf(seconds ?: 0) }
    LaunchedEffect(seconds) {
        while (left > 0) {
            delay(1_000)
            left -= 1
        }
    }
    return left
}

/** «30 Sekunden» oder «4:32 Minuten». */
@Composable
fun countdownText(seconds: Int): String {
    val minutes = countdownMinutes(seconds)
    return if (minutes != null) stringResource(R.string.wait_countdown_minutes, minutes.first, minutes.second)
    else pluralStringResource(R.plurals.wait_seconds, seconds.coerceAtLeast(1), seconds.coerceAtLeast(1))
}
