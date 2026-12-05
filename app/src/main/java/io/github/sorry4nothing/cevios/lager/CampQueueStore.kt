package io.github.sorry4nothing.cevios.lager

import io.github.sorry4nothing.cevios.net.ResponseCache
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private const val QUEUE_KEY = "warteschlange"
private val queueJson = Json { ignoreUnknownKeys = true }

/**
 * Die Warteschlange der Änderungen auf dem Gerät (F-45): verschlüsselt (AES-GCM, Schlüssel im Keystore) im Ordner des Lagers, neben
 * dem Zwischenspeicher. Wartende Änderungen überleben so das Schliessen der App; ohne diese Ablage gingen sie mit dem Prozess weg.
 *
 * Gespeichert wird, was noch offen ist: wartend, im Konflikt, abgelehnt. Gesendete Änderungen bleiben nur im Arbeitsspeicher (bis die
 * Person den Bildschirm verlässt). Die Löschwege sind die des Zwischenspeichers: Das Lager steht nicht mehr in der Liste, ist
 * abgeschlossen oder archiviert, der Server meldet 404 oder 403, Abmelden, Sitzungsende und nach 30 Tagen ohne Änderung. Nichts davon
 * steht je in einem Log. Ohne Zwischenspeicher (`null`: Tests) bleibt es beim Arbeitsspeicher.
 *
 * Grenzen: Eine Warteschlange über 1 MiB wird nicht gespeichert (der Zwischenspeicher nimmt nicht mehr); sie bleibt dann nur bis zum
 * Ende des Prozesses. Eine kaputte oder fremde Datei gilt als leere Warteschlange und wird gelöscht.
 */
class CampQueueStore(private val cache: ResponseCache?) : QueueStore {
    private val memory = mutableMapOf<String, List<QueuedChange>>()

    /** Die Lager, die offen sind (aus der frischen Lagerliste); `null`, solange die Liste fehlt. */
    private var open: Set<String>? = null

    @Synchronized
    override fun load(campId: String): List<QueuedChange> = memory.getOrPut(campId) { read(campId) }

    @Synchronized
    override fun save(campId: String, changes: List<QueuedChange>) {
        memory[campId] = changes
        val store = cache ?: return
        val keep = persistable(changes)
        // Ohne offene Änderung oder für ein Lager, das nicht mehr offen ist, liegt nichts auf dem Gerät.
        if (keep.isEmpty() || open?.contains(campId) == false) {
            store.deleteLocal(campId, QUEUE_KEY)
        } else {
            store.storeLocal(campId, QUEUE_KEY, encode(keep))
        }
    }

    @Synchronized
    override fun clear(campId: String) {
        memory.remove(campId)
        cache?.deleteLocal(campId, QUEUE_KEY)
    }

    @Synchronized
    override fun retainOnly(openCampIds: Set<String>) {
        open = openCampIds.map { it.lowercase() }.toSet()
        memory.keys.filter { it.lowercase() !in open.orEmpty() }.forEach { cache?.deleteLocal(it, QUEUE_KEY) }
    }

    private fun read(campId: String): List<QueuedChange> {
        val text = cache?.loadLocal(campId, QUEUE_KEY) ?: return emptyList()
        return decode(text) ?: emptyList<QueuedChange>().also { cache.deleteLocal(campId, QUEUE_KEY) }
    }

    companion object {
        /** Was auf das Gerät gehört: alles ausser dem, was angekommen ist. */
        fun persistable(changes: List<QueuedChange>): List<QueuedChange> = changes.filter { it.state != ChangeState.SENT }

        fun encode(changes: List<QueuedChange>): String = queueJson.encodeToString(ListSerializer(QueuedChange.serializer()), changes)

        /** `null`, wenn der Text nicht lesbar ist. */
        fun decode(text: String): List<QueuedChange>? = try {
            queueJson.decodeFromString(ListSerializer(QueuedChange.serializer()), text)
        } catch (e: IllegalArgumentException) { // auch SerializationException
            null
        }
    }
}
