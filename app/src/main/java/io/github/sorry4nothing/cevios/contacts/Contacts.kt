package io.github.sorry4nothing.cevios.contacts

import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.chat.displayName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Eine Kontaktperson (Stufenleitung). `phone` ist nur für Eltern mit einem aktiven Kind in der Stufe gefüllt, sonst `null`. */
@Serializable
data class Contact(
    val id: String,
    val name: String,
    @SerialName("telefon") val phone: String? = null,
    @SerialName("bildUrl") val imageUrl: String? = null,
    /** Cevi-Name (Spitzname); `null` oder leer ohne Angabe. */
    val ceviName: String? = null,
) {
    /** Name für den Screenreader und den Initialen-Avatar: der Cevi-Name, ohne ihn der volle Name. */
    val title get() = displayName(name, ceviName)

    /** Titel der Karte (Board P2): «Mara Lehner (Funke)»; ohne Cevi-Name der volle Name. */
    val label get() = title.takeIf { it != name }?.let { "$name ($it)" } ?: name
}

@Serializable
data class ContactList(@SerialName("kontakte") val contacts: List<Contact>)

/** Body von `PATCH /api/v1/ich` für die eigene Nummer; leerer Text entfernt sie. */
@Serializable
data class PhoneRequest(@SerialName("telefon") val phone: String)

/** Warum eine Nummer nicht geht; jeder Grund hat seinen eigenen Satz am Feld (Board PR6). */
enum class PhoneProblem { TOO_SHORT, TOO_LONG, CHARACTERS }

/** Was die App zur Telefonnummer prüft. Die Grenzen sind die der API; der Server prüft trotzdem. */
object PhoneRules {
    const val MAX_LENGTH = 30
    private val ALLOWED = Regex("[0-9+()/. \\-]+")

    /**
     * Ziffern und `+ ( ) / . -` sowie Leerzeichen, höchstens 30 Zeichen nach dem Trimmen und mindestens [MIN_DIGITS] Ziffern.
     * Das ist enger als der Server (6 Zeichen, eine Ziffer): Die App fängt Tippfehler früher ab, der Server prüft trotzdem.
     */
    fun valid(text: String): Boolean = text.trim().isNotEmpty() && problem(text) == null

    const val MIN_DIGITS = 7

    /** Was an einer Eingabe nicht stimmt, damit der Satz am Feld den Grund nennt; `null`: nichts oder alles in Ordnung. */
    fun problem(text: String): PhoneProblem? {
        val number = text.trim()
        return when {
            number.isEmpty() -> null
            !ALLOWED.matches(number) || number.none(Char::isDigit) -> PhoneProblem.CHARACTERS
            number.count(Char::isDigit) < MIN_DIGITS -> PhoneProblem.TOO_SHORT
            number.length > MAX_LENGTH -> PhoneProblem.TOO_LONG
            else -> null
        }
    }

    /**
     * Die Stufen, in denen das Profil Stufenleitung ist: Ihre Namen stehen im Satz, wer die Nummer sieht. Die Nummer sehen Eltern
     * eines Kindes der Stufe sowie Leitende und Stufenleitung dieser Stufe (Backend `GET /programme/{id}/kontakte`).
     */
    fun visibleStageNames(profile: Profile?): List<String> {
        if (profile == null) return emptyList()
        val ids = profile.roles.filter { it.type == "stufenleitung" }.map { it.ageGroupId }.toSet()
        return profile.ageGroups.filter { it.id in ids }.map { it.name }
    }

    /** `tel:`-Adresse nur mit Ziffern und einem führenden Plus: So wählt die Telefon-App ohne Sonderzeichen. */
    fun dialUri(number: String): String = "tel:" + number.filter { it.isDigit() || it == '+' }

    /** Eine Nummer eintragen darf nur eine Stufenleitung. */
    fun maySet(profile: Profile?): Boolean = profile != null && profile.roles.any { it.type == "stufenleitung" }

    /** Der Bildschirm ist offen für eine Stufenleitung und für jede Person, die noch eine Nummer hinterlegt hat (Entfernen). */
    fun mayEdit(profile: Profile?): Boolean = maySet(profile) || !profile?.phone.isNullOrBlank()
}
