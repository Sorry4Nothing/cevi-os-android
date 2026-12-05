package io.github.sorry4nothing.cevios.widget

import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Das Datenmodell der Widgets. Es enthält nur, was ein Widget zeigen darf: **keine Kindernamen** (der Stand der Zusagen ist eine Zahl),
 * **keine Chat-Inhalte oder Namen** (nur Zähler), **keine Namen anderer Personen**, **keine Freitexte aus dem Lager** («Wichtig heute»
 * und Aufgaben sind nur Zahlen, F-53), Adressen nur als Treffpunkt in [ProgramRow.place]. Die verbotenen Felder gibt es hier gar nicht;
 * `WidgetRedactionTest` hält das fest. Die Nummern der Notfall-Zeilen werden nie angezeigt, nur gewählt.
 */
enum class WidgetKind(val wire: String, val needsCamp: Boolean) {
    PROGRAM("programm", false),
    CALENDAR("kalender", false),
    CAMP_TODAY("lager_heute", true),
    TASKS("aufgaben", true),
    EMERGENCY("notfall", false),
    CHAT("chat", false),
}

/** Wie die eigenen Zusagen zu einem Programm stehen; die dringendste zuerst (offen, dann abgesagt, dann zugesagt). */
enum class ProgramState { CHILDREN_OPEN, YOU_OPEN, CHILDREN_NO, YOU_NO, ALL_YES, YOU_YES }

/** `count` ist die Zahl der Kinder (nie ihre Namen); bei «Du» ohne Bedeutung. */
data class ProgramStatus(val state: ProgramState, val count: Int = 0)

/** `time` ist `null` bei ganztägigen Terminen. */
data class ProgramRow(
    val id: String,
    val title: String,
    val date: LocalDate?,
    val time: String?,
    /** Der Treffpunkt; nur auf dem Homescreen gezeigt (gross), nie auf dem Sperrbildschirm. */
    val place: String?,
    val status: ProgramStatus?,
)

data class CalendarRow(val id: String, val title: String, val date: LocalDate?, val time: String?)

/** Der eigene Dienst heute: Dienstname und Beginn (nie, wer sonst noch eingeteilt ist). */
data class DutyLine(val title: String, val time: String?)

/** Die Warnungen des Wetters, die das Widget nennt; das Wort steht in den Ressourcen. */
enum class WeatherWarning(val wire: String) {
    THUNDER("gewitter"),
    GUSTS("boeen"),
    HEAT("hitze"),
    RAIN("regen"),
    ;

    companion object {
        /** Die wichtigste Warnung des Tages (Reihenfolge der Entwurfs: Gewitter zuerst); unbekannte Codes fallen weg. */
        fun first(codes: List<String>): WeatherWarning? = entries.firstOrNull { it.wire in codes }
    }
}

/** Eine Zeile des Notfall-Widgets: `role` ist die Beschriftung («Lagerleitung», nie ein Personenname), `number` wird nur gewählt. */
data class DialLine(val role: String, val number: String)

/** Wozu die Fusszeile des Notfall-Widgets etwas sagt. */
enum class EmergencyNote { NONE, OFFLINE, NO_CAMP }

sealed interface WidgetContent {
    val isEmpty: Boolean

    data class Programs(val rows: List<ProgramRow>) : WidgetContent {
        override val isEmpty get() = rows.isEmpty()
    }

    /** `total` zählt alle kommenden Termine, `inThirtyDays` die der nächsten 30 Tage (die Zahl auf dem Sperrbildschirm). */
    data class Calendar(val total: Int, val inThirtyDays: Int, val rows: List<CalendarRow>) : WidgetContent {
        override val isEmpty get() = rows.isEmpty()
    }

    /**
     * `day` ist `null` ausserhalb der Lagertage; `daysToStart` ist dann die Zahl der Tage bis zum Beginn (negativ: vorbei).
     * `important` ist die Zahl der Blöcke «Wichtig heute» (nie ihr Text, F-53); `null` ohne Recht.
     */
    data class CampToday(
        val campId: String,
        val day: Int?,
        val days: Int,
        val daysToStart: Int,
        val duty: DutyLine?,
        val important: Int?,
        val weather: WeatherWarning?,
    ) : WidgetContent {
        override val isEmpty get() = day == null
    }

    /** Nur Zahlen (F-53): offene und überfällige eigene Aufgaben, die heute fälligen und die nächste Frist (ein Datum, kein Titel). */
    data class Tasks(val campId: String, val open: Int, val overdue: Int, val dueToday: Int, val nextDue: LocalDate?) : WidgetContent {
        override val isEmpty get() = open == 0
    }

    /** `campId` ist `null`, solange kein Lager bekannt ist; `extra` sind die Zeilen aus den Nummern des Lagers (höchstens zwei). */
    data class Emergency(val campId: String?, val extra: List<DialLine> = emptyList(), val note: EmergencyNote = EmergencyNote.NONE) : WidgetContent {
        override val isEmpty get() = false
    }

    /** `chats` ist die Zahl der Chats mit ungelesenen Nachrichten. */
    data class Chat(val unread: Int, val chats: Int) : WidgetContent {
        override val isEmpty get() = unread == 0
    }
}

/** Was auf dem Sperrbildschirm bleibt: Art, Zeit und Zähler. */
data class Redacted(
    val kind: WidgetKind,
    /** Datum und Zeit der Zeilen; ohne Titel, Ort und Gruppe. */
    val whens: List<Pair<LocalDate?, String?>> = emptyList(),
    val counter: Int? = null,
    /** Die zweite Zahl: überfällige Aufgaben. */
    val secondary: Int? = null,
    val day: Int? = null,
    val days: Int? = null,
)

/** Wie aktuell der gezeigte Stand ist. */
enum class Freshness { FRESH, OFFLINE, STALE }

data class Stand(val freshness: Freshness, val at: ZonedDateTime, val hours: Int = 0)

/** Der Zustand des Widgets; die Buchstaben sind die Codes des Entwurfs. */
sealed interface WidgetScreen {
    /** Inhalt mit Stand. Ist der Stand nicht frisch (ohne Netz, veraltet), zeigt das Widget statt des Inhalts den Satz und die Zeit. */
    data class Showing(val content: WidgetContent, val stand: Stand) : WidgetScreen

    /** Auf dem Sperrbildschirm (Host «keyguard»): nur Zahlen und Zeiten, nie Titel, Namen oder Texte. */
    data class LockScreen(val redacted: Redacted, val stand: Stand) : WidgetScreen

    /** Platzhalter: statische Balken. */
    data object Placeholder : WidgetScreen

    /** Nichts geladen und nichts da; `offline`, wenn das Netz fehlt. */
    data class NeverOpened(val offline: Boolean = false) : WidgetScreen

    data object SignedOut : WidgetScreen

    /** App-Sperre aktiv: nur der Satz und «Gesperrt», keine Daten. */
    data object Locked : WidgetScreen

    /** Kein Lager oder keine Rolle. */
    data object NoCamp : WidgetScreen

    /** Das Konto darf dieses Widget nicht haben (Kinder-Konto ohne Chat oder ohne Lager): nur der Satz. */
    data object NoAccess : WidgetScreen

    data object Failed : WidgetScreen
}

/** Die Grössenklasse eines Widgets: 2×2, 4×2 oder 4×4. */
enum class SizeClass { SMALL, MEDIUM, LARGE }

/** Wohin ein Tippen führt. Die App baut daraus dasselbe Ziel wie bei einem Push (`PushTarget`). */
sealed interface WidgetTarget {
    /** Ziele, die die App öffnen. */
    sealed interface InApp : WidgetTarget

    data object Programs : InApp
    data class Program(val id: String) : InApp
    data object Chat : InApp
    data class CampToday(val campId: String?) : InApp
    data class CampTasks(val campId: String?) : InApp
    data class CampEmergency(val campId: String?) : InApp

    /** Ein Anruf: öffnet die Telefon-App mit der Nummer (die Person wählt selbst). */
    data class Call(val number: String) : WidgetTarget

    /** «Tippe, um es nochmals zu versuchen»: lädt das Widget neu, ohne die App zu öffnen. */
    data object Retry : WidgetTarget
}
