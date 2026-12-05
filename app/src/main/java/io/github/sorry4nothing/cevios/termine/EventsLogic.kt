package io.github.sorry4nothing.cevios.termine

import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.programs.Program
import io.github.sorry4nothing.cevios.programs.ProgramEvent
import io.github.sorry4nothing.cevios.programs.ProgramList
import io.github.sorry4nothing.cevios.programs.SWISS_ZONE
import io.github.sorry4nothing.cevios.programs.Timing
import io.github.sorry4nothing.cevios.programs.time
import java.time.ZonedDateTime

/** Ein Anlass aus «Mein Kalender»: der Termin und sein Anlass (Anmeldung). */
data class EventEntry(val program: Program, val event: ProgramEvent)

/**
 * Die Anlässe der Person in drei Abschnitten: Anmeldung offen (noch nicht angemeldet), angemeldet, Anmeldung geschlossen (nur lesen).
 * Die Reihenfolge innerhalb eines Abschnitts bleibt die des Servers (nach Beginn).
 */
data class EventSections(val open: List<EventEntry>, val registered: List<EventEntry>, val closed: List<EventEntry>) {
    val isEmpty get() = open.isEmpty() && registered.isEmpty() && closed.isEmpty()
}

/** Wahr, wenn der Termin noch nicht vorbei ist; ohne lesbare Zeit bleibt er (lieber zeigen als verschweigen). */
private fun Program.notOver(now: ZonedDateTime): Boolean = when (val time = time()) {
    is Timing.AllDay -> !time.until.isBefore(now.toLocalDate())
    is Timing.Timed -> !time.end.isBefore(now)
    null -> true
}

/**
 * Sortiert die Termine mit Anlass in die Abschnitte. Vorbei ist vorbei: Ein Termin, der zu Ende ist, fehlt. Ein abgesagter Termin
 * steht nur, wenn die Person angemeldet ist (sie soll wissen, dass er ausfällt), sonst fehlt er; ein Termin ohne Anlass nie.
 */
fun eventSections(programs: List<Program>, now: ZonedDateTime = ZonedDateTime.now(SWISS_ZONE)): EventSections {
    val entries = programs.mapNotNull { program -> program.event?.let { EventEntry(program, it) } }.filter { it.program.notOver(now) }
    val shown = entries.filter { it.event.registered || !it.program.cancelled }
    return EventSections(
        open = shown.filter { it.event.open && !it.event.registered },
        registered = shown.filter { it.event.registered },
        closed = shown.filter { !it.event.open && !it.event.registered },
    )
}

/** Anzahl der Anlässe mit offener Anmeldung (Punkt am Reiter); eine Liste, die lädt oder fehlschlug, zählt 0. */
fun openEventCount(list: ApiResult<ProgramList>?, now: ZonedDateTime = ZonedDateTime.now(SWISS_ZONE)): Int =
    (list as? ApiResult.Ok)?.value?.programs?.let { eventSections(it, now).open.size } ?: 0
