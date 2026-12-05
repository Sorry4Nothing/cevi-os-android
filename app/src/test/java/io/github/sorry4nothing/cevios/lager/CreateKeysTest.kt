package io.github.sorry4nothing.cevios.lager

import io.github.sorry4nothing.cevios.net.ApiClient
import io.github.sorry4nothing.cevios.net.SessionStorage
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/** Der `Idempotency-Key` beim Anlegen: derselbe Körper, derselbe Schlüssel; nach dem Erfolg ein neuer. Die App wiederholt nie von selbst. */
class CreateKeysTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)
    private lateinit var server: MockWebServer
    private lateinit var client: ApiClient
    private val camp = "7c9e6679-7425-40de-944b-e07fc1f90ae7"

    @Before
    fun start() {
        server = MockWebServer().apply { start() }
        val storage = object : SessionStorage {
            override fun read(): String? = null
            override fun write(value: String?) = Unit
        }
        client = ApiClient(server.url("/").toString(), ApiClient.httpClient(storage, "1.0.0"))
    }

    @After
    fun stop() = server.close()

    @Test
    fun `derselbe Koerper behaelt den Schluessel, ein anderer bekommt einen neuen`() {
        val keys = CreateKeys()
        val first = keys.forBody("a")
        assertEquals(first, keys.forBody("a"))
        assertNotEquals(first, keys.forBody("b"))
    }

    @Test
    fun `nach dem Erfolg ist der Schluessel verbraucht`() {
        val keys = CreateKeys()
        val first = keys.forBody("a")
        keys.done()
        assertNotEquals(first, keys.forBody("a"))
    }

    @Test
    fun `To-do, Check-Punkt, Hoeck und Mitteilung senden den Schluessel`() {
        repeat(4) { server.enqueue(MockResponse.Builder().code(500).body("{}").build()) }
        runBlocking {
            LiveApi(client).addTodo(camp, "Taschenlampe laden", "k-todo")
            CheckApi(client).addPoint(camp, "Apotheke auffüllen", "k-check")
            MeetingsApi(client).createMeeting(camp, buildJsonObject { put("titel", "Höck") }, "k-hoeck")
            CommsApi(client).createPost(camp, buildJsonObject { put("titel", "Hallo") }, "k-pin")
        }
        val sent = List(4) { server.takeRequest() }
        assertEquals(
            listOf("/api/v1/lager/$camp/todos", "/api/v1/lager/$camp/check/punkte", "/api/v1/lager/$camp/hoecks", "/api/v1/lager/$camp/pinnwand"),
            sent.map { it.url.encodedPath },
        )
        assertEquals(listOf("k-todo", "k-check", "k-hoeck", "k-pin"), sent.map { it.headers["Idempotency-Key"] })
    }

    @Test
    fun `ohne Schluessel fehlt der Kopf`() {
        server.enqueue(MockResponse.Builder().code(500).body("{}").build())
        runBlocking { LiveApi(client).addTodo(camp, "Text") }
        assertNull(server.takeRequest().headers["Idempotency-Key"])
    }
}
