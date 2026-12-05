package io.github.sorry4nothing.cevios.programs

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException

/** Die Abteilung rechnet in Schweizer Zeit, unabhängig von der Zone des Geräts. */
val SWISS_ZONE: ZoneId = ZoneId.of("Europe/Zurich")

@Serializable
data class ProgramAgeGroup(
    val id: String,
    val name: String,
    /** Pfad zum Stufenlogo; nur in `GET /api/v1/stufen` gefüllt, `null` ohne eigenes Logo. */
    @SerialName("logoUrl") val logoUrl: String? = null,
)

/** Die Stufen der Abteilung (`GET /api/v1/stufen`); gelesen werden ID, Name und Logo. */
@Serializable
data class AgeGroupList(@SerialName("stufen") val ageGroups: List<ProgramAgeGroup>)

/** Eigenes Kind in einer Stufe des Programms. `status` ist «ja», «nein» oder `null` für noch offen. */
@Serializable
data class ProgramChild(val id: String, @SerialName("vorname") val firstName: String, val status: String? = null)

/** Eine Gruppe des Termins (Outlook-Kategorie): `type` ist `stufe`, `funktion`, `team` oder `lager`. Die API liefert nur die eigenen Gruppen. */
@Serializable
data class ProgramTag(val id: String, val name: String, @SerialName("typ") val type: String = "")

/** Der Anlass zu einem Termin, aus Sicht der Person (`anlass` der API): Ziel von `GET /api/v1/anlaesse/{id}`. */
@Serializable
data class ProgramEvent(
    val id: String,
    @SerialName("anmeldeschluss") val deadline: String? = null,
    @SerialName("anmeldungOffen") val open: Boolean = false,
    @SerialName("angemeldet") val registered: Boolean = false,
    /** Feinerer Stand (`noch_nicht_offen`, `offen`, `frist_vorbei`, `geschlossen`, `abgesagt`, `vorbei`); fehlt, solange das Backend ihn nicht liefert (BE-07). */
    @SerialName("anmeldungStatus") val status: String? = null,
    /** Beginn der Anmeldung (ISO-Zeit), falls bekannt (BE-07). */
    @SerialName("anmeldungAb") val opensAt: String? = null,
    /** Zahl der angemeldeten Personen und Kinder der Person und der möglichen (BE-07). */
    @SerialName("anmeldungen") val registrations: Int? = null,
    @SerialName("teilnehmendeZahl") val participantCount: Int? = null,
)

/** Die Zusagen der eigenen Kinder in Zahlen; alles ausser «ja» und «nein» zählt als offen. */
data class ChildCounts(val yes: Int, val no: Int, val open: Int)

fun List<ProgramChild>.counts() = ChildCounts(
    yes = count { it.status == "ja" },
    no = count { it.status == "nein" },
    open = count { it.status != "ja" && it.status != "nein" },
)

/** Listeneintrag und Detail der API. Die Felder ab `attendanceOpen` liefert nur das Detail. */
@Serializable
data class Program(
    val id: String,
    @SerialName("titel") val title: String,
    val status: String,
    @SerialName("ganztaegig") val allDay: Boolean,
    @SerialName("beginn") val start: String? = null,
    @SerialName("ende") val end: String? = null,
    @SerialName("tagVon") val dayFrom: String? = null,
    @SerialName("tagBis") val dayTo: String? = null,
    /** Ort aus dem Kalender (`ort` bei «Mein Kalender»). */
    @SerialName("ort") val place: String? = null,
    /** Nur der ältere Stand (`GET /api/v1/programme`) kennt `googleOrt`. */
    @SerialName("googleOrt") val googleLocation: String? = null,
    @SerialName("treffpunkt") val meetingPoint: String? = null,
    @SerialName("schlussOrt") val closingLocation: String? = null,
    @SerialName("schlussZeit") val closingTime: String? = null,
    @SerialName("mitnehmen") val bringAlong: String? = null,
    @SerialName("stufen") val ageGroups: List<ProgramAgeGroup> = emptyList(),
    /** Die Gruppen, die aus den Kategorien des Termins entstehen (nur die eigenen). */
    @SerialName("tags") val tags: List<ProgramTag> = emptyList(),
    @SerialName("anlass") val event: ProgramEvent? = null,
    /** Wahr, solange das Programm aktiv ist und nicht begonnen hat: nur dann lässt sich antworten. */
    @SerialName("teilnahmeOffen") val attendanceOpen: Boolean = false,
    @SerialName("kinder") val children: List<ProgramChild> = emptyList(),
    /** «ja», «nein» oder «offen»; `null`, wenn die Person keine Leitung dieses Programms ist. */
    @SerialName("eigeneAnmeldung") val ownRegistration: String? = null,
    /** Ob die Person die Anmeldungen ansehen darf; fehlt, solange das Backend es nicht liefert (BE-08): Dann entscheidet die Regel der App. */
    @SerialName("darfAnmeldungenSehen") val mayOpenRegistrations: Boolean? = null,
) {
    val cancelled get() = status == "abgesagt"
    val inReview get() = status == "pruefen"
    /** Ein Programm ohne Stufe gilt für alle Stufen; die API liefert dann eine leere Liste. */
    val allAgeGroups get() = ageGroups.isEmpty()

    /** Der Ort aus dem Kalender. */
    val calendarLocation get() = (place ?: googleLocation)?.takeIf { it.isNotBlank() }

    /** Der Treffpunkt der Leitung, sonst der Ort aus dem Kalender. */
    val location get() = parseMeetingPoint(meetingPoint).place ?: calendarLocation
}

/** Zeit und Ort des Treffpunkts, wie der Server sie in einem Text liefert. */
data class MeetingPoint(val time: String?, val place: String?)

private val MEETING_TIME = Regex("""^(\d{2}:\d{2}) Uhr$""")

/** Der Server schreibt «14:00 Uhr» in die erste Zeile, wenn die Webseite eine Zeit nennt; der Rest ist der Ort. */
fun parseMeetingPoint(text: String?): MeetingPoint {
    val lines = text.orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
    val time = lines.firstOrNull()?.let { MEETING_TIME.matchEntire(it)?.groupValues?.get(1) }
    val place = (if (time != null) lines.drop(1) else lines).joinToString("\n").ifEmpty { null }
    return MeetingPoint(time, place)
}

@Serializable
data class ProgramList(@SerialName("programme") val programs: List<Program>)

/** Eine Seite von «Mein Kalender»; `next` ist undurchsichtig und geht unverändert als `nach` zurück. */
@Serializable
data class ProgramPage(
    @SerialName("termine") val programs: List<Program>,
    @SerialName("weitere") val more: Boolean = false,
    @SerialName("naechste") val next: String? = null,
)

sealed interface Timing {
    /** Schweizer Kalendertage, `until` ist inklusive. */
    data class AllDay(val from: LocalDate, val until: LocalDate) : Timing

    data class Timed(val start: ZonedDateTime, val end: ZonedDateTime) : Timing
}

/** `null`, wenn die Angaben des Servers fehlen oder kein Datum sind. */
fun Program.time(): Timing? = try {
    if (allDay) {
        Timing.AllDay(LocalDate.parse(dayFrom ?: return null), LocalDate.parse(dayTo ?: return null))
    } else {
        Timing.Timed(
            Instant.parse(start ?: return null).atZone(SWISS_ZONE),
            Instant.parse(end ?: return null).atZone(SWISS_ZONE),
        )
    }
} catch (e: DateTimeParseException) {
    null
}
