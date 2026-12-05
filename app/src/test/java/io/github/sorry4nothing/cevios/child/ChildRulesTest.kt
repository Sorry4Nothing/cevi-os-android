package io.github.sorry4nothing.cevios.child

import io.github.sorry4nothing.cevios.chat.Chat
import io.github.sorry4nothing.cevios.chat.ChatAgeGroup
import io.github.sorry4nothing.cevios.chat.ChatApi
import io.github.sorry4nothing.cevios.chat.ChatMessage
import io.github.sorry4nothing.cevios.chat.ChatPerson
import io.github.sorry4nothing.cevios.chat.ChatRules
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.chat.ProfileAgeGroup
import io.github.sorry4nothing.cevios.chat.ProfileChild
import io.github.sorry4nothing.cevios.chat.chatListSections
import io.github.sorry4nothing.cevios.net.ApiClient
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.net.SessionStorage
import io.github.sorry4nothing.cevios.push.PushTarget
import io.github.sorry4nothing.cevios.push.WidgetArea
import io.github.sorry4nothing.cevios.ui.Destination
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class ChildRulesTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private lateinit var server: MockWebServer
    private lateinit var chat: ChatApi

    @Before
    fun start() {
        server = MockWebServer().apply { start() }
        val storage = object : SessionStorage {
            override fun read(): String? = null
            override fun write(value: String?) = Unit
        }
        chat = ChatApi(ApiClient(server.url("/").toString(), ApiClient.httpClient(storage, "1.0.0")))
    }

    @After
    fun stop() = server.close()

    private fun profile(body: String): Profile {
        server.enqueue(MockResponse.Builder().code(200).body(body).build())
        return (runBlocking { chat.profile() } as ApiResult.Ok).value
    }

    private val id = "00000000-0000-4000-8000-000000000001"

    @Test
    fun theFieldDecidesWhoIsAChild() {
        val kid = profile("""{"id":"u1","name":"Kind","teilnehmer":{"kindId":"k1","stufeId":"s1","aktiv":true,"chat":"lesen"}}""")
        val adult = profile("""{"id":"u2","name":"Eltern","kinder":[{"id":"k1","vorname":"Mia","stufeId":"s1"}]}""")
        assertTrue(kid.isChild)
        assertEquals(ChildChat.READ, kid.child?.chat)
        assertFalse(adult.isChild)
        assertNull(adult.child)
    }

    @Test
    fun chatSettingsMapAndUnknownMeansOff() {
        assertEquals(ChildChat.OFF, ChildChat.of("aus"))
        assertEquals(ChildChat.READ, ChildChat.of("lesen"))
        assertEquals(ChildChat.WRITE, ChildChat.of("schreiben"))
        assertEquals("unbekannt: im Zweifel weniger", ChildChat.OFF, ChildChat.of("alles"))
        assertEquals(ChildChat.OFF, ChildChat.of(null))
    }

    @Test
    fun anIncompleteFieldStillMakesTheAccountAChildAccount() {
        val kid = profile("""{"id":"u1","name":"Kind","teilnehmer":{}}""")
        assertTrue(kid.isChild)
        assertEquals(ChildChat.OFF, kid.child?.chat)
    }

    @Test
    fun theDockShowsProgramsEventsAndChatOnlyWhenChatIsOn() {
        val withChat = listOf(Destination.PROGRAMS, Destination.EVENTS, Destination.CHAT)
        assertEquals(listOf(Destination.PROGRAMS, Destination.EVENTS), ChildRules.dock(ChildChat.OFF))
        assertEquals(withChat, ChildRules.dock(ChildChat.READ))
        assertEquals(withChat, ChildRules.dock(ChildChat.WRITE))
        ChildChat.entries.forEach { assertFalse("kein Lädeli, kein Lager", Destination.SHOP in ChildRules.dock(it) || Destination.CAMP.any { c -> c in ChildRules.dock(it) }) }
    }

    @Test
    fun onlyWriteHasAnInputField() {
        assertFalse(ChildRules.mayWrite(ChildChat.OFF))
        assertFalse(ChildRules.mayWrite(ChildChat.READ))
        assertTrue(ChildRules.mayWrite(ChildChat.WRITE))
    }

    @Test
    fun aPushOrWidgetNeverLeadsAChildIntoAnotherArea() {
        val read = ChildChat.READ
        assertTrue(ChildRules.allows(PushTarget.Program(id), read))
        assertTrue(ChildRules.allows(PushTarget.Chat(id), read))
        assertFalse("Chat aus", ChildRules.allows(PushTarget.Chat(id), ChildChat.OFF))
        assertFalse(ChildRules.allows(PushTarget.Proposal(id), read))
        assertFalse(ChildRules.allows(PushTarget.RoomDecision(id), read))
        assertFalse(ChildRules.allows(PushTarget.RoomToDecide(id), read))
        assertFalse(ChildRules.allows(PushTarget.Camp("lager_aufgabe", id), read))
        assertTrue(ChildRules.allows(PushTarget.Area(WidgetArea.PROGRAMS, null), ChildChat.OFF))
        assertFalse(ChildRules.allows(PushTarget.Area(WidgetArea.CHAT, null), ChildChat.OFF))
        assertTrue(ChildRules.allows(PushTarget.Area(WidgetArea.CHAT, null), read))
        listOf(WidgetArea.CAMP_TODAY, WidgetArea.CAMP_TASKS, WidgetArea.CAMP_EMERGENCY).forEach {
            assertFalse(it.name, ChildRules.allows(PushTarget.Area(it, id), ChildChat.WRITE))
        }
    }

    @Test
    fun everyTargetTypeIsDecidedExplicitly() {
        // Ein neuer Push-Typ muss hier eine Entscheidung bekommen: Unbekanntes öffnet für ein Kind nichts.
        assertNull(PushTarget.from("etwas_neues", id))
        listOf("termin_entscheid", "raum_entscheid", "raum_anfrage", "lager_aufgabe", "lager_pinnwand").forEach {
            assertFalse(it, ChildRules.allows(PushTarget.from(it, id)!!, ChildChat.WRITE))
        }
    }

    @Test
    fun aChildNeverGetsADirectChatOrAStartButton() {
        val ageGroup = ChatAgeGroup("s1", "Wölfe", "W")
        val group = Chat("c1", "stufe", ageGroup)
        val direct = Chat("c2", "direkt", ageGroup, ChatPerson("e1", "Eltern"))
        val kid = Profile(
            "u1",
            ageGroups = listOf(ProfileAgeGroup("s1", "Wölfe")),
            children = listOf(ProfileChild("k1", "s1", "Kind")),
            child = ChildAccount("k1", "s1", true, "schreiben"),
        )
        assertEquals(listOf(group), chatListSections(listOf(group, direct), kid).groups)
        assertTrue(chatListSections(listOf(group, direct), kid).withLeaders.isEmpty())
        assertTrue(chatListSections(listOf(group, direct), kid).withParents.isEmpty())
        assertTrue(ChatRules.ageGroupsForDirectChat(kid, listOf(group)).isEmpty())
        val message = ChatMessage("m1", "Hallo", "2027-01-01T10:00:00Z", ChatPerson("e9", "Eltern"))
        assertFalse(ChatRules.mayOpenDirectChat(group, message, kid))
    }

    @Test
    fun theReadOnlyErrorHasItsOwnText() {
        assertEquals(ApiError.CHILD_CHAT_READ_ONLY, ApiError.from(403, "KIND_CHAT_NUR_LESEN"))
        assertEquals(ApiError.FORBIDDEN, ApiError.from(403, "ANDERES"))
        assertNotNull(ApiError.CHILD_CHAT_READ_ONLY.text)
    }
}
