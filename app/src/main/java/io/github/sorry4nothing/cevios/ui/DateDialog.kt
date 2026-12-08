package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Ob ein Tag wählbar ist: heute und später. Der Kalender rechnet in UTC-Mitternacht. */
fun isSelectableDay(utcMillis: Long, today: LocalDate): Boolean =
    !Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate().isBefore(today)

/**
 * Datum wählen (Dialog D1): ein Kalender, vergangene Tage sind gesperrt und das steht als Satz darunter. «Übernehmen» setzt den Tag,
 * «Abbrechen» ändert nichts. Für Termin und Raumanfrage; die Aufgaben im Lager haben ihren eigenen Dialog mit «Frist entfernen».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CeviDateDialog(initial: LocalDate?, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = isSelectableDay(utcTimeMillis, today)
            override fun isSelectableYear(year: Int) = year >= today.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            PrimaryButton(stringResource(R.string.date_apply), {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: onDismiss()
            })
        },
        dismissButton = { TextActionButton(stringResource(R.string.cancel), onDismiss) },
    ) {
        Column {
            DatePicker(state, title = { Text(stringResource(R.string.proposal_pick_date), Modifier.padding(start = 24.dp, top = 16.dp), style = MaterialTheme.typography.titleLarge) }, showModeToggle = false)
            Text(
                stringResource(R.string.date_past_hint),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
    }
}
