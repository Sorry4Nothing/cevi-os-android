package io.github.sorry4nothing.cevios.termine

import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.programs.Program
import io.github.sorry4nothing.cevios.programs.ProgramEvent
import io.github.sorry4nothing.cevios.programs.ProgramList
import io.github.sorry4nothing.cevios.programs.SWISS_ZONE
import io.github.sorry4nothing.cevios.programs.Timing
import io.github.sorry4nothing.cevios.programs.shortDay
import io.github.sorry4nothing.cevios.programs.time
import io.github.sorry4nothing.cevios.ui.ChipKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/** Ein Anlass aus «Mein Kalender»: der Termin und sein Anlass (Anmeldung). */
data class EventEntry(val program: Program, val event: ProgramEvent)

/**
 * Die Anlässe der Person in vier Abschnitten: Anmeldung offen (auch wenn erst ein Teil der Kinder angemeldet ist), angemeldet, Anmeldung
 * noch nicht offen und geschlossen (nur lesen). Die Reihenfolge innerhalb eines Abschnitts bleibt die des Servers (nach Beginn).
 */
data class EventSections(
    val open: List<EventEntry>,
    val registered: List<EventEntry>,
    val notYet: List<EventEntry>,
    val closed: List<EventEntry>,
) {
    val isEmpty get() = open.isEmpty() && registered.isEmpty() && notYet.isEmpty() && closed.isEmpty()
}

/** Wahr, wenn alle möglichen Teilnehmenden angemeldet sind. Ohne Zahlen (das Backend liefert sie noch nicht) gilt «angemeldet» als alle. */
fun ProgramEvent.fullyRegistered(): Boolean {
    val done = registrations
    val all = participantCount
    return if (done != null && all != null) all > 0 && done >= all else registered
}

/** Wahr, wenn jemand angemeldet ist, aber nicht alle. Nur mit den Zahlen des Backends bekannt. */
fun ProgramEvent.partlyRegistered(): Boolean {
    val done = registrations
    val all = participantCount
    return done != null && all != null && done > 0 && done < all
}

private fun ProgramEvent.notYetOpen() = status == "noch_nicht_offen"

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
        open = shown.filter { it.event.open && !it.event.fullyRegistered() },
        registered = shown.filter { it.event.registered && (it.event.fullyRegistered() || !it.event.open) },
        notYet = shown.filter { it.event.notYetOpen() && !it.event.registered },
        closed = shown.filter { !it.event.open && !it.event.registered && !it.event.notYetOpen() },
    )
}

/** Die Anlässe im Konto eines Kindes (Board T1-K): wo es angemeldet ist, und alles Übrige als «Bald». Nur Stand, das Kind meldet nichts an. */
data class ChildEventSections(val registered: List<EventEntry>, val soon: List<EventEntry>) {
    val isEmpty get() = registered.isEmpty() && soon.isEmpty()
}

fun childEventSections(programs: List<Program>, now: ZonedDateTime = ZonedDateTime.now(SWISS_ZONE)): ChildEventSections {
    val shown = programs.mapNotNull { program -> program.event?.let { EventEntry(program, it) } }
        .filter { it.program.notOver(now) && (it.event.registered || !it.program.cancelled) }
    return ChildEventSections(shown.filter { it.event.registered }, shown.filterNot { it.event.registered })
}

/** Das Etikett im Konto eines Kindes: ohne Zahlen von Kindern, es ist ein einziges Kind (dieses). */
fun childEventChip(event: ProgramEvent): EventChip = eventChip(event.copy(registrations = null, participantCount = null))

/** Welcher Satz im Etikett einer Anlass-Karte steht. */
enum class EventChipText { REGISTERED, ALL_REGISTERED, PARTLY, NOT_REGISTERED, NOT_YET_FROM, NOT_YET, CLOSED }

/** Das Etikett der Karte: `count` und `total` für «1 von 2 angemeldet», `date` für «Ab Fr 1.1.2027». */
data class EventChip(val kind: ChipKind, val text: EventChipText, val count: Int = 0, val total: Int = 0, val date: String? = null)

/** Der Stand der Anmeldung als ein Etikett mit Symbol und Wort. Den feineren Stand und die Zahlen nutzt es, sobald das Backend sie liefert. */
fun eventChip(event: ProgramEvent): EventChip {
    val count = event.registrations
    val total = event.participantCount
    return when {
        event.partlyRegistered() && event.open -> EventChip(ChipKind.PENDING, EventChipText.PARTLY, count ?: 0, total ?: 0)
        event.registered && total != null && total > 1 && count != null -> EventChip(ChipKind.YES, EventChipText.ALL_REGISTERED, count)
        event.registered -> EventChip(ChipKind.YES, EventChipText.REGISTERED)
        event.notYetOpen() -> event.opensAt?.let { eventDayYear(it) }?.let { EventChip(ChipKind.INFO, EventChipText.NOT_YET_FROM, date = it) }
            ?: EventChip(ChipKind.INFO, EventChipText.NOT_YET)
        event.open -> EventChip(ChipKind.PENDING, EventChipText.NOT_REGISTERED)
        else -> EventChip(ChipKind.NO, EventChipText.CLOSED)
    }
}

private val CLOCK = DateTimeFormatter.ofPattern("HH:mm")

/** «Fr 1.1.2027» für eine Zeit des Servers; `null`, wenn sie sich nicht lesen lässt. */
fun eventDayYear(iso: String): String? = try {
    val day = Instant.parse(iso).atZone(SWISS_ZONE)
    "${shortDay(day.toLocalDate())}${day.year}"
} catch (e: DateTimeParseException) {
    null
}

/** «Fr 11.12., 20:00» für den Anmeldeschluss; der Text selbst, wenn er sich nicht lesen lässt. */
fun eventDeadlineShort(iso: String): String = try {
    val at = Instant.parse(iso).atZone(SWISS_ZONE)
    "${shortDay(at.toLocalDate())}, ${CLOCK.format(at)}"
} catch (e: DateTimeParseException) {
    iso
}

/**
 * Wann der Termin ist, kurz: «Mi 16.12., 14:00 bis 16:30», «Fr 9.4. bis So 11.4.2027» (ganztägig, mehrere Tage). Das Jahr steht nur, wenn
 * es nicht das laufende ist. `until` ist das Wort «bis». Leer ohne lesbare Zeit.
 */
fun eventWhen(program: Program, until: String, today: LocalDate = LocalDate.now(SWISS_ZONE)): String {
    fun day(date: LocalDate) = shortDay(date) + (if (date.year != today.year) date.year.toString() else "")
    return when (val time = program.time()) {
        is Timing.AllDay -> if (time.from == time.until) day(time.from) else "${shortDay(time.from)} $until ${day(time.until)}"
        is Timing.Timed ->
            if (time.start.toLocalDate() == time.end.toLocalDate()) {
                "${day(time.start.toLocalDate())}, ${CLOCK.format(time.start)} $until ${CLOCK.format(time.end)}"
            } else {
                "${day(time.start.toLocalDate())}, ${CLOCK.format(time.start)} $until ${day(time.end.toLocalDate())}, ${CLOCK.format(time.end)}"
            }
        null -> ""
    }
}

/** Dasselbe für das Formular der Anmeldung (T2): die Zeit des Anlasses kurz. */
fun eventWhenForm(form: EventForm, until: String): String =
    eventWhen(Program("", form.title, "aktiv", form.allDay, form.start, form.end, form.dayFrom, form.dayTo), until)

/** Anzahl der Anlässe mit offener Anmeldung (Punkt am Reiter); eine Liste, die lädt oder fehlschlug, zählt 0. */
fun openEventCount(list: ApiResult<ProgramList>?, now: ZonedDateTime = ZonedDateTime.now(SWISS_ZONE)): Int =
    (list as? ApiResult.Ok)?.value?.programs?.let { eventSections(it, now).open.size } ?: 0
