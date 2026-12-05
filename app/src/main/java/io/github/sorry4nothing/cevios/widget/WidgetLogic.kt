package io.github.sorry4nothing.cevios.widget

import io.github.sorry4nothing.cevios.chat.ChatUnread
import io.github.sorry4nothing.cevios.lager.Camp
import io.github.sorry4nothing.cevios.lager.CampWidgetState
import io.github.sorry4nothing.cevios.lager.EmergencyContact
import io.github.sorry4nothing.cevios.lager.LiveRules
import io.github.sorry4nothing.cevios.programs.Program
import io.github.sorry4nothing.cevios.programs.SWISS_ZONE
import io.github.sorry4nothing.cevios.programs.Timing
import io.github.sorry4nothing.cevios.programs.counts
import io.github.sorry4nothing.cevios.programs.startDay
import io.github.sorry4nothing.cevios.programs.time
import io.github.sorry4nothing.cevios.push.WidgetArea
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Was das Laden einer Widget-Quelle ergeben hat. */
sealed interface LoadOutcome {
    data class Loaded(val content: WidgetContent) : LoadOutcome
    data object NotSignedIn : LoadOutcome

    /** Kein aktives Lager oder keine Rolle dafür. */
    data object NoCamp : LoadOutcome

    /** Ein Kinder-Konto ohne Anspruch auf dieses Widget (kein Lager, Chat «aus»). */
    data object NoAccess : LoadOutcome
    data object Offline : LoadOutcome
    data object Failed : LoadOutcome
}

/** Der letzte gesehene Stand; er liegt nur im Arbeitsspeicher (`WidgetMemory`). */
data class Snapshot(val content: WidgetContent, val loadedAt: Instant)

/** Ab so vielen Stunden gilt ein Stand als veraltet (Zustand «Veraltet»). */
const val STALE_AFTER_HOURS = 2L

/**
 * Welcher Zustand bei welchen Daten: das Herz der Widgets. Gibt auch den Stand zurück, der im Arbeitsspeicher bleibt.
 * Bei App-Sperre zeigt ein Widget keine Daten und merkt sich keine. Auf dem Sperrbildschirm (`keyguard`) bleiben nur Zahlen und Zeiten.
 * Die Notfall-Zeilen bleiben immer bedienbar: Die Nummern 144 und 1414 brauchen weder Netz noch Anmeldung noch Entsperren.
 */
fun resolveScreen(
    kind: WidgetKind,
    outcome: LoadOutcome,
    previous: Snapshot?,
    now: Instant,
    appLocked: Boolean,
    keyguard: Boolean = false,
): Pair<WidgetScreen, Snapshot?> {
    val zoned = now.atZone(SWISS_ZONE)
    if (kind == WidgetKind.EMERGENCY) return emergencyScreen(outcome, previous, now, zoned)
    return when {
        outcome == LoadOutcome.NotSignedIn -> WidgetScreen.SignedOut to null
        appLocked -> WidgetScreen.Locked to null
        outcome == LoadOutcome.NoAccess -> WidgetScreen.NoAccess to null
        outcome == LoadOutcome.NoCamp -> WidgetScreen.NoCamp to null
        outcome is LoadOutcome.Loaded -> {
            val stand = Stand(Freshness.FRESH, zoned)
            val screen = if (keyguard) WidgetScreen.LockScreen(redact(outcome.content), stand) else WidgetScreen.Showing(outcome.content, stand)
            screen to Snapshot(outcome.content, now)
        }
        previous != null -> {
            val hours = Duration.between(previous.loadedAt, now).toHours().toInt()
            // «Ohne Netz» gilt nur für einen Netzfehler unter zwei Stunden; sonst heisst es «Neu laden ging nicht».
            val freshness = if (outcome == LoadOutcome.Offline && hours < STALE_AFTER_HOURS) Freshness.OFFLINE else Freshness.STALE
            WidgetScreen.Showing(previous.content, Stand(freshness, previous.loadedAt.atZone(SWISS_ZONE), hours)) to previous
        }
        outcome == LoadOutcome.Offline -> WidgetScreen.NeverOpened(offline = true) to null
        else -> WidgetScreen.Failed to null
    }
}

private fun emergencyScreen(outcome: LoadOutcome, previous: Snapshot?, now: Instant, zoned: ZonedDateTime): Pair<WidgetScreen, Snapshot?> {
    val fresh = Stand(Freshness.FRESH, zoned)
    val last = previous?.content as? WidgetContent.Emergency
    return when (outcome) {
        is LoadOutcome.Loaded -> WidgetScreen.Showing(outcome.content, fresh) to Snapshot(outcome.content, now)
        LoadOutcome.NoCamp -> WidgetScreen.Showing(WidgetContent.Emergency(null, note = EmergencyNote.NO_CAMP), fresh) to null
        LoadOutcome.NotSignedIn, LoadOutcome.NoAccess -> WidgetScreen.Showing(WidgetContent.Emergency(null), fresh) to null
        LoadOutcome.Offline -> WidgetScreen.Showing(WidgetContent.Emergency(last?.campId, last?.extra.orEmpty(), EmergencyNote.OFFLINE), fresh) to previous
        LoadOutcome.Failed -> WidgetScreen.Showing(WidgetContent.Emergency(last?.campId, last?.extra.orEmpty()), fresh) to previous
    }
}

/** Auf dem Sperrbildschirm bleibt von frischem Inhalt nur, was `redact` übrig lässt; alles andere (Sätze, Sperre) trägt ohnehin keine Daten. */
fun forHost(screen: WidgetScreen, keyguard: Boolean): WidgetScreen =
    if (keyguard && screen is WidgetScreen.Showing && screen.stand.freshness == Freshness.FRESH && screen.content !is WidgetContent.Emergency) {
        WidgetScreen.LockScreen(redact(screen.content), screen.stand)
    } else {
        screen
    }

/** Streicht alles ausser Art, Zeit und Zähler (Sperrbildschirm). */
fun redact(content: WidgetContent): Redacted = when (content) {
    is WidgetContent.Programs -> Redacted(WidgetKind.PROGRAM, whens = content.rows.take(1).map { it.date to it.time })
    is WidgetContent.Calendar -> Redacted(WidgetKind.CALENDAR, counter = content.inThirtyDays)
    is WidgetContent.CampToday -> Redacted(WidgetKind.CAMP_TODAY, counter = content.important, day = content.day, days = content.days)
    is WidgetContent.Tasks -> Redacted(WidgetKind.TASKS, counter = content.open, secondary = content.overdue)
    is WidgetContent.Emergency -> Redacted(WidgetKind.EMERGENCY)
    is WidgetContent.Chat -> Redacted(WidgetKind.CHAT, counter = content.unread)
}

/**
 * Wie viel ein Widget in der gerade gemeldeten Grösse zeigt. `compact` ist der Zustand «Mittel bei 200 %»: nur Hauptzeile und Stand,
 * keine Chips, Orte und Zusatzzeilen. `rows` zählt die Zeilen der Listen (Kalender, Notfall).
 */
data class LayoutPlan(val size: SizeClass, val rows: Int, val showPlace: Boolean, val compact: Boolean, val keyguard: Boolean) {
    /** Chips und Nebenzeilen: erst ab «mittel» und nicht bei grosser Schrift. */
    val showOptions: Boolean get() = size != SizeClass.SMALL && !compact

    /** Die Zusatzzeilen von «gross» (Dienst, Wichtig heute, Notfall-Knopf, Zähler-Zeilen). */
    val showExtras: Boolean get() = size == SizeClass.LARGE && !compact
}

private const val NARROW_DP = 210
private const val TALL_DP = 260
private const val TOLERANCE_DP = 4

/** Ab dieser Schrift gilt der Entwurf «bei 200 %»: Android hat Stufen bis 2,0; die grossen Stufen fangen bei 1,5 an. */
const val COMPACT_FONT_SCALE = 1.5f

/** Rand und Kopf, Stand-Zeile: so viel Höhe frisst der Rahmen eines Widgets, bevor eine Zeile Platz hat (bei grösserer Schrift mehr). */
private const val CALENDAR_CHROME_DP = 76
private const val DIAL_CHROME_DP = 60

/** Zwei Zellen breit ist klein, vier breit und niedrig mittel, vier breit und hoch gross. */
fun sizeClassOf(widthDp: Int, heightDp: Int): SizeClass = when {
    widthDp < NARROW_DP -> SizeClass.SMALL
    heightDp < TALL_DP -> SizeClass.MEDIUM
    else -> SizeClass.LARGE
}

/**
 * Zwischengrössen: Es gibt so viele Zeilen, wie in die gemeldete Höhe passen (höchstens so viele wie der Entwurf in 4×4); passt nicht
 * einmal eine Zeile, bleibt eine. Die Schrift macht den Rahmen und die Zeilen höher (`fontScale`), also gibt es dann weniger.
 */
fun layoutPlan(kind: WidgetKind, widthDp: Int, heightDp: Int, fontScale: Float = 1f, keyguard: Boolean = false): LayoutPlan {
    val size = sizeClassOf(widthDp, heightDp)
    val scale = fontScale.coerceIn(1f, 2f)
    val compact = scale >= COMPACT_FONT_SCALE
    fun fit(chrome: Int, row: Float, cap: Int): Int {
        val avail = heightDp - chrome * (1 + (scale - 1) / 2) + TOLERANCE_DP
        return (avail / row).toInt().coerceIn(1, cap)
    }
    val rows = when (kind) {
        WidgetKind.CALENDAR -> when (size) {
            SizeClass.SMALL -> 1
            SizeClass.MEDIUM -> fit(CALENDAR_CHROME_DP, 48f.coerceAtLeast(40f * scale), 2)
            SizeClass.LARGE -> fit(CALENDAR_CHROME_DP, 48f.coerceAtLeast(40f * scale), 4)
        }
        WidgetKind.EMERGENCY -> when (size) {
            SizeClass.SMALL -> 1
            SizeClass.MEDIUM -> fit(DIAL_CHROME_DP, 54f, 2)
            SizeClass.LARGE -> if (compact) 2 else fit(DIAL_CHROME_DP, 54f, 4)
        }
        else -> 1
    }
    return LayoutPlan(size, rows, showPlace = kind == WidgetKind.PROGRAM && size == SizeClass.LARGE && !compact && !keyguard, compact = compact, keyguard = keyguard)
}

// ---- Daten zu Inhalt ----

/** Der Stand der Zusagen ohne Namen; `null`, wenn es nichts zu sagen gibt. Offen vor abgesagt vor zugesagt. */
fun programStatus(program: Program): ProgramStatus? {
    val children = program.children.counts()
    val own = program.ownRegistration
    return when {
        children.open > 0 -> ProgramStatus(ProgramState.CHILDREN_OPEN, children.open)
        own != null && own != "ja" && own != "nein" -> ProgramStatus(ProgramState.YOU_OPEN)
        children.no > 0 -> ProgramStatus(ProgramState.CHILDREN_NO, children.no)
        own == "nein" -> ProgramStatus(ProgramState.YOU_NO)
        children.yes > 0 -> ProgramStatus(ProgramState.ALL_YES, children.yes)
        own == "ja" -> ProgramStatus(ProgramState.YOU_YES)
        else -> null
    }
}

private val HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm")

/** `null` bei ganztägigen Terminen und ohne lesbare Zeit. */
fun timeOf(program: Program): String? = (program.time() as? Timing.Timed)?.let { HOUR_MINUTE.format(it.start) }

private val PHONE_LIKE = Regex("""\+?\d[\d\s()/.-]{6,}\d""")

/** Der Treffpunkt für das Widget: die erste Zeile ohne Nummern; was die Leitung sonst ins Feld schreibt (Kontakt, Hinweise), bleibt weg. */
fun meetingPlace(text: String?, max: Int = 80): String? {
    val line = text.orEmpty().lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() && !PHONE_LIKE.containsMatchIn(it) } ?: return null
    return if (line.length <= max) line else line.take(max - 1).trimEnd() + "…"
}

/** Mit `withStatus = false` (Kinder-Konto) fehlt der Stand der Zusagen: Sie bleiben bei den Eltern. */
fun programRow(program: Program, withStatus: Boolean = true): ProgramRow = ProgramRow(
    id = program.id,
    title = program.title,
    date = program.startDay(),
    time = timeOf(program),
    place = meetingPlace(program.location),
    status = if (withStatus) programStatus(program) else null,
)

fun calendarRow(program: Program): CalendarRow = CalendarRow(program.id, program.title, program.startDay(), timeOf(program))

private const val CALENDAR_DAYS = 30L

/** «Mein Kalender»: jeder Termin einmal, auch bei mehreren Gruppen. `today` bestimmt die 30 Tage für die Zahl auf dem Sperrbildschirm. */
fun calendarContent(upcoming: List<Program>, limit: Int, today: LocalDate = LocalDate.now(SWISS_ZONE)): WidgetContent.Calendar {
    val unique = upcoming.distinctBy { it.id }
    val horizon = today.plusDays(CALENDAR_DAYS)
    val within = unique.count { program -> program.startDay()?.let { !it.isAfter(horizon) } ?: false }
    return WidgetContent.Calendar(unique.size, within, unique.take(limit).map(::calendarRow))
}

/** Nur die Zahlen aus `GET /chats/ungelesen`: Der Server liefert gar keine Vorschau, Absender oder Namen; sie kommen nie auf das Gerät. */
fun chatContent(unread: ChatUnread): WidgetContent.Chat {
    val counts = unread.chats.map { it.unread }.filter { it > 0 }
    return WidgetContent.Chat(counts.sum(), counts.size)
}

/** Das Lager, das ein Lager-Widget zeigt: das gewählte, sonst das einzige oder erste aktive. */
fun pickCamp(camps: List<Camp>, chosenId: String?): Camp? {
    val active = camps.filter { it.active }
    return active.firstOrNull { it.id == chosenId } ?: active.firstOrNull()
}

/**
 * «Tag 3 von 8»: `day` ist `null` ausserhalb der Lagertage. Aus den Zahlen des Servers (`tageBisBeginn`, `tageBisEnde`, ab heute in
 * Zürcher Zeit): Tag = 1 − tageBisBeginn, Länge = tageBisEnde − tageBisBeginn + 1.
 */
fun campDay(daysToStart: Int, daysToEnd: Int): Pair<Int?, Int> {
    val days = daysToEnd - daysToStart + 1
    val day = if (daysToStart > 0 || daysToEnd < 0) null else 1 - daysToStart
    return day to days
}

/** Der Dienst heute (der erste in der Reihenfolge der Tagesabschnitte) ohne den Abschnitt; die Zeit ist der Beginn. */
fun campTodayContent(campId: String, state: CampWidgetState, weather: WeatherWarning?): WidgetContent.CampToday {
    val (day, days) = campDay(state.daysToStart, state.daysToEnd)
    val duty = state.duties?.firstOrNull()?.let { DutyLine(it.duty, it.time) }
    return WidgetContent.CampToday(campId, day, days, state.daysToStart, duty, state.important, if (day == null) null else weather)
}

/** Meine Aufgaben als Zahlen; `null` ohne Leserecht für Aufgaben (das Widget zeigt dann «Kein Lager»). */
fun tasksContent(campId: String, state: CampWidgetState): WidgetContent.Tasks? = state.tasks?.let {
    WidgetContent.Tasks(campId, it.open, it.overdue, it.today, it.nextDue?.let { due -> runCatching { LocalDate.parse(due) }.getOrNull() })
}

/** Die Zeilen des Notfall-Widgets aus den Kontakten mit Nummer: die ersten zwei, mit der Funktion als Beschriftung, nie dem Namen. */
fun emergencyLines(contacts: List<EmergencyContact>): List<DialLine> =
    LiveRules.callable(contacts).take(EXTRA_DIAL_LINES).map { DialLine(it.role.trim(), it.phone.orEmpty()) }

private const val EXTRA_DIAL_LINES = 2

// ---- Texte der Daten (rein, ohne Ressourcen) ----

private fun weekday(date: LocalDate) = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.GERMAN).take(2)

/** «Sa 12.12.»: Wochentag und Datum kurz. */
fun dayShort(date: LocalDate): String = "${weekday(date)} ${date.dayOfMonth}.${date.monthValue}."

/** «Sa 12.12., 14:00» (die Hauptzeile von W1); ganztägig ohne Zeit. */
fun whenBig(date: LocalDate?, time: String?): String {
    date ?: return ""
    val day = dayShort(date)
    return if (time != null) "$day, $time" else day
}

/** «17. bis 24. Juli 2027» (W4); leer, wenn ein Datum fehlt. */
fun campDates(from: String, until: String): String {
    val a = runCatching { LocalDate.parse(from.take(10)) }.getOrNull() ?: return ""
    val b = runCatching { LocalDate.parse(until.take(10)) }.getOrNull() ?: return ""
    fun month(d: LocalDate) = d.month.getDisplayName(TextStyle.FULL, Locale.GERMAN)
    return when {
        a.year == b.year && a.month == b.month -> "${a.dayOfMonth}. bis ${b.dayOfMonth}. ${month(b)} ${b.year}"
        a.year == b.year -> "${a.dayOfMonth}. ${month(a)} bis ${b.dayOfMonth}. ${month(b)} ${b.year}"
        else -> "${a.dayOfMonth}. ${month(a)} ${a.year} bis ${b.dayOfMonth}. ${month(b)} ${b.year}"
    }
}

/** Wann der Stand war, im Verhältnis zu heute: «Stand von 09:12», «Stand von gestern, 18:40», «Stand von Mo 30.11., 18:40». */
enum class StandDay { TODAY, YESTERDAY, EARLIER }

fun standDay(at: ZonedDateTime, now: ZonedDateTime): StandDay =
    when (ChronoUnit.DAYS.between(at.toLocalDate(), now.toLocalDate())) {
        0L -> StandDay.TODAY
        1L -> StandDay.YESTERDAY
        else -> StandDay.EARLIER
    }

// ---- Ziele ----

/** Die Extras des Intents (`typ`, `id`), mit denen die App das Ziel baut, auch beim Kaltstart. */
fun intentExtras(target: WidgetTarget.InApp): Pair<String, String?> = when (target) {
    WidgetTarget.Programs -> WidgetArea.PROGRAMS.wire to null
    is WidgetTarget.Program -> "programm" to target.id
    WidgetTarget.Chat -> WidgetArea.CHAT.wire to null
    is WidgetTarget.CampToday -> WidgetArea.CAMP_TODAY.wire to target.campId
    is WidgetTarget.CampTasks -> WidgetArea.CAMP_TASKS.wire to target.campId
    is WidgetTarget.CampEmergency -> WidgetArea.CAMP_EMERGENCY.wire to target.campId
}

/** Wohin ein Tippen auf die Fläche eines Widgets führt (Entwurf: W1 das Programm, W2 die Liste, W3 «Heute», W6 «Meine», W8 der Chat). */
fun surfaceTarget(content: WidgetContent?, kind: WidgetKind): WidgetTarget.InApp = when (kind) {
    WidgetKind.PROGRAM -> (content as? WidgetContent.Programs)?.rows?.firstOrNull()?.let { WidgetTarget.Program(it.id) } ?: WidgetTarget.Programs
    WidgetKind.CALENDAR -> WidgetTarget.Programs
    WidgetKind.CAMP_TODAY -> WidgetTarget.CampToday((content as? WidgetContent.CampToday)?.campId)
    WidgetKind.TASKS -> WidgetTarget.CampTasks((content as? WidgetContent.Tasks)?.campId)
    WidgetKind.EMERGENCY -> WidgetTarget.CampEmergency((content as? WidgetContent.Emergency)?.campId)
    WidgetKind.CHAT -> WidgetTarget.Chat
}

/** Die Ziele der Zeilen im Kalender: jede Zeile öffnet ihr Programm. */
fun rowTargets(content: WidgetContent): List<WidgetTarget.InApp> = when (content) {
    is WidgetContent.Calendar -> content.rows.map { WidgetTarget.Program(it.id) }
    else -> emptyList()
}

/**
 * Das Tippen auf die Fläche je Zustand: Inhalt öffnet sein Ziel, «Fehler» lädt neu («Tippe, um es nochmals zu versuchen»), alles andere
 * öffnet die App (Anmelden, Entsperren, Kein Lager). `null` heisst: die App, dort wo die Person zuletzt war.
 */
fun screenTarget(kind: WidgetKind, screen: WidgetScreen): WidgetTarget? = when (screen) {
    is WidgetScreen.Showing -> surfaceTarget(screen.content, kind)
    WidgetScreen.Failed -> WidgetTarget.Retry
    is WidgetScreen.NeverOpened -> if (kind == WidgetKind.PROGRAM) WidgetTarget.Programs else null
    is WidgetScreen.LockScreen, WidgetScreen.Locked, WidgetScreen.NoAccess, WidgetScreen.NoCamp, WidgetScreen.Placeholder, WidgetScreen.SignedOut -> null
}
