package io.github.sorry4nothing.cevios.widget

import io.github.sorry4nothing.cevios.chat.ChatUnread
import io.github.sorry4nothing.cevios.chat.ChatUnreadEntry
import io.github.sorry4nothing.cevios.lager.CampWidgetDuty
import io.github.sorry4nothing.cevios.lager.CampWidgetState
import io.github.sorry4nothing.cevios.lager.CampWidgetTasks
import io.github.sorry4nothing.cevios.lager.EmergencyContact
import io.github.sorry4nothing.cevios.programs.Program
import io.github.sorry4nothing.cevios.programs.ProgramChild
import io.github.sorry4nothing.cevios.programs.ProgramTag
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.io.File
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Datenschutz der Widgets (F-47, F-53): Das Datenmodell hat keine Felder für Kindernamen, Chat-Inhalte, Telefonnummern, Namen anderer
 * Personen und Freitexte aus dem Lager, und aus API-Antworten voller Namen und Texte entsteht in jedem Zustand und jeder Grösse
 * nichts davon. Auf dem Sperrbildschirm bleiben nur Zahlen und Zeiten.
 */
class WidgetRedactionTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    // Erfundene Marker; steht einer in einem Widget, ist ein Name oder Text durchgerutscht.
    private val childName = "KINDNAME-ZACHARIAS"
    private val otherChild = "KINDNAME-ZORA"
    private val chatText = "CHATTEXT-GEHEIM"
    private val chatAuthor = "AUTORNAME-FREMD"
    private val phone = "+41 00 000 00 00"
    private val personName = "PERSONNAME-ANDERE"
    private val importantText = "WICHTIGTEXT-MIT-NAME"
    private val taskTitle = "AUFGABENTITEL-MIT-NAME"

    private val modelClasses = listOf(
        ProgramRow::class.java, ProgramStatus::class.java, CalendarRow::class.java, DutyLine::class.java, DialLine::class.java,
        WidgetContent.Programs::class.java, WidgetContent.Calendar::class.java, WidgetContent.CampToday::class.java,
        WidgetContent.Tasks::class.java, WidgetContent.Emergency::class.java, WidgetContent.Chat::class.java, Redacted::class.java,
        Snapshot::class.java, WidgetScreen.Showing::class.java, WidgetScreen.LockScreen::class.java, WidgetScreen.NeverOpened::class.java,
        Stand::class.java,
    )

    @Test
    fun theModelHasNoFieldForForbiddenData() {
        val forbidden = setOf(
            "name", "firstName", "vorname", "ceviName", "childName", "children", "kinder", "phone", "telefon", "message", "messages",
            "nachricht", "lastMessage", "sender", "author", "autor", "address", "adresse", "email", "person", "persons", "assignee",
            "supporters", "participants", "contacts",
            // Freitexte aus dem Lager (F-53): «Wichtig heute» und Aufgaben sind nur Zahlen.
            "importantTitles", "titles", "taskTitles", "rows",
        )
        for (type in modelClasses) {
            val names = type.declaredFields.map { it.name }.filter { it != "Companion" && !it.startsWith("$") }
            // `rows` der Listen mit Titeln gibt es nur bei Programmen und im Kalender (Titel von Programmen, keine Personen).
            val allowed = if (type == WidgetContent.Programs::class.java || type == WidgetContent.Calendar::class.java) setOf("rows") else emptySet()
            assertTrue("$type: ${names.filter { it in forbidden && it !in allowed }}", names.none { it in forbidden && it !in allowed })
        }
    }

    @Test
    fun campTextsAreOnlyNumbers() {
        // «Wichtig heute» ist eine Zahl, Aufgaben sind Zahlen und ein Datum.
        val important = WidgetContent.CampToday::class.java.declaredFields.single { it.name == "important" }
        assertEquals("Integer", important.type.simpleName)
        val tasks = WidgetContent.Tasks::class.java.declaredFields.filter { !it.name.startsWith("$") && it.name != "Companion" }.associate { it.name to it.type.simpleName }
        assertEquals(mapOf("campId" to "String", "open" to "int", "overdue" to "int", "dueToday" to "int", "nextDue" to "LocalDate"), tasks)
    }

    @Test
    fun onlyTheMeetingPointIsAnAddressAndOnlyInTheProgramRow() {
        for (type in modelClasses) {
            val places = type.declaredFields.map { it.name }.filter { it in setOf("place", "location", "address", "adresse", "ort", "meetingPoint") }
            if (type == ProgramRow::class.java) assertEquals(listOf("place"), places) else assertTrue("$type: $places", places.isEmpty())
        }
    }

    private val now = Instant.parse("2026-12-05T13:05:00Z")
    private val programWithNames = Program(
        id = "p", title = "Waldweihnacht", status = "aktiv", allDay = false, start = "2026-12-12T13:00:00Z", end = "2026-12-12T15:00:00Z",
        place = "Schulhaus Felsenau", meetingPoint = "Schulhaus Felsenau, Eingang Nord\nKontakt $phone",
        tags = listOf(ProgramTag("s", "Wölfe", "stufe")),
        children = listOf(ProgramChild("1", childName, null), ProgramChild("2", otherChild, "ja")),
        ownRegistration = "ja",
    )

    // Die Antwort von `GET /chats/ungelesen` hat nur IDs und Zahlen; ein Chat ohne Ungelesenes steht gar nicht darin.
    private val chats = ChatUnread(3, listOf(ChatUnreadEntry("c", 3)))

    // Die Antwort des Servers für das Lager-Widget enthält auch Titel; die App liest sie nicht.
    private val widgetJson = """
        {"heute":"2026-12-05","tageBisBeginn":-1,"tageBisEnde":12,"eigeneDiensteHeute":1,
         "eigeneDienste":[{"dienst":"Küche","abschnitt":"Frühstück","zeit":"07:00"}],
         "wichtigHeute":2,"wichtigTitel":["$importantText"],
         "eigeneAufgaben":{"offen":3,"ueberfaellig":1,"heute":0,"naechsteFrist":"2026-12-20"},
         "naechsteAufgaben":[{"id":"123e4567-e89b-12d3-a456-426614174000","titel":"$taskTitle","frist":null}],"ungelesen":1}
    """.trimIndent()
    private val widgetState = Json { ignoreUnknownKeys = true }.decodeFromString<CampWidgetState>(widgetJson)
    private val contacts = listOf(EmergencyContact(source = "lager", role = "Lagerleitung", name = personName, phone = phone))

    private val contents: List<Pair<WidgetKind, WidgetContent>> = listOf(
        WidgetKind.PROGRAM to WidgetContent.Programs(listOf(programRow(programWithNames))),
        WidgetKind.CALENDAR to calendarContent(listOf(programWithNames), 5),
        WidgetKind.CAMP_TODAY to campTodayContent("c", widgetState, WeatherWarning.THUNDER),
        WidgetKind.TASKS to requireNotNull(tasksContent("c", widgetState)),
        WidgetKind.EMERGENCY to WidgetContent.Emergency("c", emergencyLines(contacts)),
        WidgetKind.CHAT to chatContent(chats),
    )

    private val markers = listOf(childName, otherChild, chatText, chatAuthor, phone, personName, importantText, taskTitle, "Frühstück")

    @Test
    fun mappedContentCarriesNoNamesTextsOrNumbers() {
        for ((kind, content) in contents) {
            for (marker in markers) {
                // Die Nummer des Notfall-Kontakts steckt nur im Wählziel der Zeile und wird nie angezeigt.
                if (kind == WidgetKind.EMERGENCY && marker == phone) continue
                assertFalse("$content enthält $marker", content.toString().contains(marker))
            }
        }
        val program = (contents[0].second as WidgetContent.Programs).rows.single()
        assertEquals(ProgramStatus(ProgramState.CHILDREN_OPEN, 1), program.status)
        // Der Treffpunkt ist der Ort ohne die Zeile mit der Nummer.
        assertTrue(program.place!!.startsWith("Schulhaus Felsenau"))
        assertEquals(3, (contents[5].second as WidgetContent.Chat).unread)
        assertEquals(1, (contents[5].second as WidgetContent.Chat).chats)
        assertEquals(2, (contents[2].second as WidgetContent.CampToday).important)
        assertEquals("Lagerleitung", (contents[4].second as WidgetContent.Emergency).extra.single().role)
    }

    @Test
    fun theServerTitlesNeverReachTheApp() {
        // `CampWidgetState` hat keine Felder für die Titel: Sie gehen beim Lesen verloren.
        val names = CampWidgetState::class.java.declaredFields.map { it.name }
        assertFalse(names.any { "title" in it.lowercase() || "titel" in it.lowercase() })
        assertFalse(widgetState.toString().contains(importantText))
        assertFalse(widgetState.toString().contains(taskTitle))
    }

    private val outcomes = listOf<(WidgetContent?) -> LoadOutcome>(
        { LoadOutcome.Loaded(it!!) }, { LoadOutcome.Offline }, { LoadOutcome.Failed }, { LoadOutcome.NotSignedIn }, { LoadOutcome.NoCamp },
        { LoadOutcome.NoAccess },
    )

    private val sizes = listOf(172 to 172, 360 to 172, 360 to 360)

    @Test
    fun noKindStateOrSizeLetsAForbiddenFieldThrough() {
        for ((kind, content) in contents) {
            for (previous in listOf<Snapshot?>(null, Snapshot(content, now.minusSeconds(3 * 3600)), Snapshot(content, now.minusSeconds(600)))) {
                for (locked in listOf(false, true)) {
                    for (keyguard in listOf(false, true)) {
                        for (outcome in outcomes) {
                            val (screen, kept) = resolveScreen(kind, outcome(content), previous, now, locked, keyguard)
                            for ((w, h) in sizes) {
                                val plan = layoutPlan(kind, w, h, keyguard = keyguard)
                                val text = screen.toString() + kept.toString()
                                for (marker in markers) {
                                    if (kind == WidgetKind.EMERGENCY && marker == phone) continue
                                    assertFalse("$kind $screen $w×$h: $marker", text.contains(marker))
                                }
                                // Gesperrt und Sperrbildschirm: weder Titel noch Treffpunkt noch Dienst, nur Art, Zeit und Zähler.
                                if (screen is WidgetScreen.Locked || screen is WidgetScreen.LockScreen) {
                                    for (secret in listOf("Waldweihnacht", "Schulhaus", "Wölfe", "Küche")) {
                                        assertFalse("$kind gesperrt zeigt $secret", screen.toString().contains(secret))
                                    }
                                }
                                // Auf dem Sperrbildschirm gibt es nie einen Treffpunkt.
                                if (keyguard) assertFalse(plan.showPlace)
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun onTheLockScreenEveryKindKeepsOnlyNumbersAndTimes() {
        for ((kind, content) in contents.filter { it.first != WidgetKind.EMERGENCY }) {
            val (screen, _) = resolveScreen(kind, LoadOutcome.Loaded(content), null, now, appLocked = false, keyguard = true)
            screen as WidgetScreen.LockScreen
            val redacted = screen.redacted
            // Nur Zahlen, Tage und Zeiten: keine Zeichenketten ausser der Zeit eines Programms.
            val strings = Redacted::class.java.declaredFields.filter { it.type == String::class.java }
            assertTrue(strings.isEmpty())
            assertEquals(kind, redacted.kind)
            assertTrue(redacted.whens.all { (_, time) -> time == null || Regex("\\d\\d:\\d\\d").matches(time) })
        }
    }

    @Test
    fun everyStateIsReachableAtEverySize() {
        for ((kind, content) in contents) {
            val screens = buildSet {
                add(resolveScreen(kind, LoadOutcome.Loaded(content), null, now, false).first::class)
                add(resolveScreen(kind, LoadOutcome.Loaded(content), null, now, true).first::class)
                add(resolveScreen(kind, LoadOutcome.Loaded(content), null, now, false, keyguard = true).first::class)
                add(resolveScreen(kind, LoadOutcome.Offline, Snapshot(content, now.minusSeconds(60)), now, false).first::class)
                add(resolveScreen(kind, LoadOutcome.NotSignedIn, null, now, false).first::class)
                add(resolveScreen(kind, LoadOutcome.Failed, null, now, false).first::class)
                add(resolveScreen(kind, LoadOutcome.NoCamp, null, now, false).first::class)
                add(resolveScreen(kind, LoadOutcome.Offline, null, now, false).first::class)
            }
            // Inhalt, Sperrbildschirm, Gesperrt, Abgemeldet, Kein Lager, Fehler, Ohne Netz ohne Daten; der Notfall zeigt immer seine Zeilen.
            assertTrue("$kind: $screens", screens.size >= if (kind == WidgetKind.EMERGENCY) 1 else 5)
            for ((w, h) in sizes) assertTrue(layoutPlan(kind, w, h).rows >= 1)
        }
    }

    @Test
    fun thePreviewsCarryOnlyMadeUpExamples() {
        // Die Vorschau der Widget-Auswahl zeigt erfundene Beispiele: keine Namen von Personen, keine Nummern.
        for ((_, content) in WidgetPreviews.demoContents()) {
            val text = content.toString()
            assertFalse(text, Regex("""\d{3} \d{3}|\+41""").containsMatchIn(text))
            for (marker in markers) assertFalse("$content enthält $marker", text.contains(marker))
        }
    }

    // ---- Texte und Ressourcen ----

    private fun resource(path: String) = File("src/main/res/$path").readText()

    @Test
    fun theWidgetTextsHaveNoEmojiNoDotSeparatorsAndSwissSpelling() {
        val strings = resource("values/strings_widget.xml")
        assertFalse("Trennpunkt «·»", strings.contains('·'))
        assertFalse("ß", strings.contains('ß'))
        assertFalse("Emoji", strings.codePoints().anyMatch { it in 0x1F000..0x1FFFF || it in 0x2600..0x27BF })
    }

    @Test
    fun everyTapRowIsAtLeast48DpHigh() {
        for (layout in listOf("widget_dial_row", "widget_row_when", "widget_row_text")) {
            assertTrue("$layout hat keine Mindesthöhe von 48 dp", resource("layout/$layout.xml").contains("android:minHeight=\"48dp\""))
        }
    }

    @Test
    fun everyWidgetOffersAGalleryPreviewAndADescription() {
        for (info in listOf("programs", "calendar", "camp_today", "tasks", "emergency", "chat")) {
            val xml = resource("xml/${info}_widget_info.xml")
            assertTrue("$info: Beschreibung", xml.contains("android:description="))
            assertTrue("$info: Vorschau", xml.contains("android:previewLayout=\"@layout/widget_preview_"))
        }
        // Nur Programme und die drei Lager-Widgets (Lager wählen) haben eine Einrichtung; Kalender und Chat richten sich selbst ein.
        for (info in listOf("programs", "camp_today", "tasks", "emergency")) assertTrue(info, resource("xml/${info}_widget_info.xml").contains("android:configure="))
        for (info in listOf("calendar", "chat")) assertFalse(info, resource("xml/${info}_widget_info.xml").contains("android:configure="))
    }
}
