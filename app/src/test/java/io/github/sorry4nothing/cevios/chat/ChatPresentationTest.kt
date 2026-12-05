package io.github.sorry4nothing.cevios.chat

import io.github.sorry4nothing.cevios.net.ApiError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class ChatPresentationTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val wolves = ChatAgeGroup("s1", "Wölfe", "WÖ")
    private val eagles = ChatAgeGroup("s2", "Adler", "AD")
    private val mara = ChatPerson("l1", "Mara Beispiel", ceviName = "Mara")
    private val kiesel = ChatPerson("l2", "Kai Beispiel", ceviName = "Kiesel")

    private val group = Chat("c1", "stufe", wolves, null, listOf(mara, kiesel))
    private val withParent = Chat("c2", "direkt", wolves, ChatPerson("p1", "Sandra Beispiel"), listOf(mara, kiesel), children = listOf(ChatChild("Lia")))
    private val withLeaders = Chat("c3", "direkt", eagles, ChatPerson("p2", "Rahel Beispiel"), listOf(mara))

    private val leader = Profile("l1", roles = listOf(ProfileRole("s1", "stufenleitung")))
    private val parent = Profile("p2", ageGroups = listOf(ProfileAgeGroup("s2", "Adler")), children = listOf(ProfileChild("k1", "s2", "Mila")))

    @Test
    fun aLeaderSeesParentsAndAParentSeesTheLeadersInTheirOwnSections() {
        val chats = listOf(group, withParent, withLeaders)
        val asLeader = chatListSections(chats, leader)
        assertEquals(listOf("c1"), asLeader.groups.map { it.id })
        assertEquals(listOf("c2"), asLeader.withParents.map { it.id })
        // In einer Stufe, in der die Person nicht Stufenleitung ist, ist sie Elternteil: Der Chat gehört zu «Mit der Stufenleitung».
        assertEquals(listOf("c3"), asLeader.withLeaders.map { it.id })

        val asParent = chatListSections(chats, parent)
        assertEquals(listOf("c2", "c3"), asParent.withLeaders.map { it.id })
        assertTrue(asParent.withParents.isEmpty())
        assertTrue(chatListSections(emptyList(), parent).isEmpty)
    }

    @Test
    fun theLeaderSeesTheParentAndTheChildTheParentSeesTheLeaders() {
        assertEquals(ChatHeading.Group("Wölfe"), chatHeading(group, leader))
        assertEquals(ChatHeading.WithParent("Sandra Beispiel", listOf("Lia"), "Wölfe"), chatHeading(withParent, leader))
        // Ohne Vornamen von der API (Route fehlt) steht nur das Elternteil.
        assertEquals(ChatHeading.WithParent("Rahel Beispiel", emptyList(), "Adler"), chatHeading(withLeaders, Profile("l9", roles = listOf(ProfileRole("s2", "stufenleitung")))))
        assertEquals(ChatHeading.WithLeaders("Adler", listOf("Mara")), chatHeading(withLeaders, parent))
        assertNull(chatHeading(null, parent))
    }

    @Test
    fun theChildrenWithoutANameAreLeftOut() {
        val chat = withParent.copy(children = listOf(ChatChild("Lia"), ChatChild(" "), ChatChild("Noe")))
        assertEquals(listOf("Lia", "Noe"), (chatHeading(chat, leader) as ChatHeading.WithParent).childNames)
        assertEquals("Lia und Noe", joinNames(listOf("Lia", "Noe"), "und"))
        assertEquals("Mara, Kiesel und Wolke", joinNames(listOf("Mara", "Kiesel", "Wolke"), "und"))
        assertEquals("Mara", joinNames(listOf("Mara"), "und"))
        assertEquals("", joinNames(emptyList(), "und"))
    }

    @Test
    fun theDirectChatsReadChildrenFromTheListWhenTheServerNamesThem() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val chat = json.decodeFromString<Chat>(
            """{"id":"c","typ":"direkt","stufe":{"id":"s1","name":"Wölfe","kuerzel":"WÖ"},"eltern":{"id":"p1","name":"Sandra Beispiel"},
                "stufenleitung":[],"ungelesen":0,"letzteNachricht":null,"kinder":[{"vorname":"Lia"}]}""",
        )
        assertEquals("Lia", chat.children.single().firstName)
        // Ohne das Feld (der Vertrag kennt es heute nicht) bleibt die Liste leer.
        val plain = json.decodeFromString<Chat>("""{"id":"c","typ":"stufe","stufe":{"id":"s1","name":"Wölfe","kuerzel":"WÖ"},"eltern":null,"stufenleitung":[],"ungelesen":0,"letzteNachricht":null}""")
        assertTrue(plain.children.isEmpty())
    }

    @Test
    fun theFieldDoesNotTakeMoreThanTheLimitAndSaysSo() {
        assertEquals(LimitedText("abc", false), limitText("abc", 5))
        assertEquals(LimitedText("abcde", false), limitText("abcde", 5))
        // Mehr nimmt das Feld nicht an: Der Rest fällt weg, aber die Person erfährt es.
        assertEquals(LimitedText("abcde", true), limitText("abcdefg", 5))
        assertEquals(2000, limitText("x".repeat(2500), 2000).text.length)
        assertTrue(limitText("x".repeat(2500), 2000).cut)
    }

    @Test
    fun aMessageThatIsNotThereYetStaysVisibleUntilItArrivesOrThePersonDropsIt() {
        var box = Outbox()
        assertTrue(box.isEmpty)
        box = box.add(PendingMessage("a", "Hallo", PendingState.SENDING))
        box = box.add(PendingMessage("b", "Noch eins", PendingState.SENDING))
        // Ohne Antwort: «Nicht gesendet»; die App sendet es nie von selbst nochmals.
        box = box.mark("a", PendingState.NOT_SENT)
        assertEquals(PendingState.NOT_SENT, box.find("a")?.state)
        assertEquals(PendingState.SENDING, box.find("b")?.state)
        // Nur «Nochmals senden» (ein Tipp) macht daraus wieder «Wird gesendet».
        assertEquals(PendingState.SENDING, box.retry("a").find("a")?.state)
        // Angekommen oder verworfen: weg.
        box = box.remove("a")
        assertNull(box.find("a"))
        assertFalse(box.isEmpty)
        assertTrue(box.remove("b").isEmpty)
    }

    @Test
    fun theHistoryShowsTheNewestFirstWithWhatIsNotSentYetOnTop() {
        fun message(id: String, at: String) = ChatMessage(id, "t$id", at, ChatPerson("p", "P"), own = true)
        val messages = listOf(message("3", "2026-12-05T10:00:00Z"), message("2", "2026-12-05T09:00:00Z"), message("1", "2026-12-04T09:00:00Z"))
        val box = Outbox().add(PendingMessage("a", "erste", PendingState.NOT_SENT)).add(PendingMessage("b", "zweite", PendingState.SENDING))
        val items = conversationItems(messages, box)
        // Neueste zuerst: die zuletzt abgeschickte, dann die ältere; danach die gesendeten mit ihren Tagestrennern.
        assertEquals(listOf("b", "a"), items.take(2).map { (it as ConversationItem.Pending).message.localId })
        assertTrue(items[2] is ConversationItem.Message)
        assertEquals(2, items.count { it is ConversationItem.DayDivider })
    }

    @Test
    fun withoutAnAnswerTheAppDoesNotKnowIfAMessageArrived() {
        assertTrue(isUnsure(ApiError.NETWORK))
        // Auch eine Antwort, die sich nicht lesen lässt, oder ein Serverfehler sagt nicht, ob die Nachricht angelegt wurde.
        assertTrue(isUnsure(ApiError.UNKNOWN))
        // Eine klare Absage ist sicher «nicht gesendet».
        assertFalse(isUnsure(ApiError.MESSAGE_TOO_FAST))
        assertFalse(isUnsure(ApiError.FORBIDDEN))
        assertFalse(isUnsure(ApiError.NOT_FOUND))
        assertFalse(isUnsure(ApiError.MAINTENANCE))
    }
}
