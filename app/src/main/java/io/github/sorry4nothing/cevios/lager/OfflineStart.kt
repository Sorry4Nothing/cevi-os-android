package io.github.sorry4nothing.cevios.lager

import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.net.ResponseCache
import io.github.sorry4nothing.cevios.ui.NavMemory
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val ACCOUNT_KEY = "konto"
private val accountJson = Json { ignoreUnknownKeys = true }

/**
 * Was die App ohne Netz von der angemeldeten Person braucht, um das Lager aus dem Zwischenspeicher zu öffnen: ihre Kennung (die Aufgaben
 * «Ich übernehme» und «Meine» brauchen sie) und den Anzeigenamen. Nicht mehr: kein Telefon, keine Kinder, keine Gruppen.
 */
@Serializable
private data class OfflineAccount(val id: String, val name: String = "", val ceviName: String? = null)

/** Das Lager, das die App ohne Netz öffnet, und die Person, die darin angemeldet bleibt. */
class OfflineEntry(val profile: Profile, val campId: String)

/**
 * Kaltstart ohne Netz mit gespeicherter Sitzung (F-45): Statt einer Fehlerseite öffnet die App das zuletzt benutzte Lager aus dem
 * verschlüsselten Zwischenspeicher (Heute, Packliste, Notfall, Aufgaben). Die Person wird mit dem Lager gespeichert, im Ordner des
 * Lagers, und geht mit ihm weg: Lager nicht mehr in der Liste, abgeschlossen, 404 oder 403, Abmelden, Sitzungsende, nach 30 Tagen.
 */
class OfflineStart(private val cache: ResponseCache?) {
    /** Merkt sich die Person beim Lager; Kinder nie (ihre Oberfläche kennt kein Lager). */
    fun remember(campId: String, profile: Profile) {
        if (profile.isChild) return
        val text = accountJson.encodeToString(OfflineAccount.serializer(), OfflineAccount(profile.id, profile.name, profile.ceviName))
        cache?.storeLocal(campId, ACCOUNT_KEY, text)
    }

    /**
     * Das Lager für den Start ohne Netz: das zuletzt benutzte, sonst das erste offene der gespeicherten Liste. Es muss in der
     * gespeicherten Liste der offenen Lager stehen und eine gespeicherte Person haben, sonst `null` (dann bleibt es bei der Fehlerseite).
     */
    fun entry(memory: NavMemory): OfflineEntry? {
        val store = cache ?: return null
        val open = store.loadList().orEmpty().filterNot { it.readOnly }.map { it.id }
        val ordered = listOfNotNull(memory.campId).filter { it in open } + open.filter { it != memory.campId }
        ordered.forEach { id ->
            val account = readAccount(id) ?: return@forEach
            return OfflineEntry(Profile(id = account.id, name = account.name, ceviName = account.ceviName), id)
        }
        return null
    }

    private fun readAccount(campId: String): OfflineAccount? {
        val text = cache?.loadLocal(campId, ACCOUNT_KEY) ?: return null
        return try {
            accountJson.decodeFromString(OfflineAccount.serializer(), text).takeIf { it.id.isNotBlank() }
        } catch (e: IllegalArgumentException) { // auch SerializationException
            null
        }
    }
}
