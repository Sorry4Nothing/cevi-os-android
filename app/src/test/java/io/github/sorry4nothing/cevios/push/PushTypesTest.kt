package io.github.sorry4nothing.cevios.push

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.io.File
import java.util.concurrent.TimeUnit

private const val ID = "123e4567-e89b-42d3-a456-426614174000"

/** PU1: alle 14 Werte von `PushTyp` und alle Kanäle sind abgedeckt; drei haben bewusst kein Ziel. */
class PushTypesTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val projectRoot: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "api-vertrag/openapi.yaml").isFile }

    /** Die Werte unter `PushTyp:` im Vertrag (`enum:`-Liste). */
    private fun contractTypes(): List<String> {
        val lines = File(projectRoot, "api-vertrag/openapi.yaml").readLines()
        val start = lines.indexOfFirst { it == "    PushTyp:" }
        val enumStart = (start until lines.size).first { lines[it].trim() == "enum:" }
        return lines.drop(enumStart + 1).takeWhile { it.trim().startsWith("- ") }.map { it.trim().removePrefix("- ") }
    }

    @Test
    fun everyTypeOfTheContractIsKnownToTheApp() {
        val types = contractTypes()
        assertEquals(14, types.size)
        assertEquals(types.toSet(), PushType.entries.map { it.wire }.toSet())
    }

    @Test
    fun everyChannelIsOneThatTheAppCreates() {
        PushType.entries.forEach { assertEquals("Kanal fehlt für ${it.wire}", it.channel, Notifications.channelOf(it.channel)) }
        // Der Kanal eines unbekannten Typs fällt auf «Mitteilungen»: Der Push geht nie verloren.
        assertEquals(Notifications.MESSAGES_CHANNEL, Notifications.channelOf("unbekannt"))
        assertEquals(Notifications.MESSAGES_CHANNEL, Notifications.channelOf(null))
    }

    @Test
    fun typesWithATargetOpenOneAndTheOthersOpenNothing() {
        PushType.entries.forEach { type ->
            val target = PushTarget.from(type.wire, ID)
            if (type.opens) assertNotNull("Ziel fehlt für ${type.wire}", target) else assertNull("${type.wire} hat kein Ziel", target)
        }
        // `mitteilung` trägt keine Kennung: Es bleibt bei der Mitteilung selbst.
        assertNull(PushTarget.from("mitteilung", ""))
        assertNull(PushTarget.from("mitteilung", null))
        assertEquals(setOf("mitteilung", "plattform", "termin_vorschlag"), PushType.entries.filter { !it.opens }.map { it.wire }.toSet())
    }

    @Test
    fun theTargetsKeepTheirKind() {
        assertEquals(PushTarget.Chat(ID), PushTarget.from("chat", ID))
        assertEquals(PushTarget.Program(ID), PushTarget.from("programm", ID))
        assertEquals(PushTarget.Proposal(ID), PushTarget.from("termin_entscheid", ID))
        assertEquals(PushTarget.RoomDecision(ID), PushTarget.from("raum_entscheid", ID))
        assertEquals(PushTarget.RoomToDecide(ID), PushTarget.from("raum_anfrage", ID))
        PushTarget.CAMP_TYPES.forEach { assertEquals(PushTarget.Camp(it, ID), PushTarget.from(it, ID)) }
        assertEquals(6, PushTarget.CAMP_TYPES.size)
    }

    @Test
    fun anIdThatIsNoUuidLeadsNowhere() {
        PushType.entries.filter { it.opens }.forEach { assertNull(PushTarget.from(it.wire, "../../admin")) }
        assertNull(PushTarget.from("unbekannt", ID))
        assertNull(PushTarget.from(null, ID))
    }

    @Test
    fun widgetsKeepTheirOwnTargets() {
        WidgetArea.entries.forEach { assertTrue(PushTarget.from(it.wire, null) is PushTarget.Area) }
    }
}
