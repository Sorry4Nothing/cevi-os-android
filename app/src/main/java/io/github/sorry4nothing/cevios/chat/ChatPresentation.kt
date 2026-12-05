package io.github.sorry4nothing.cevios.chat

/**
 * Reine Logik der Chat-Bildschirme CH1 bis CH3 (Board): Wer sieht welchen Abschnitt und welchen Titel, wie weit der Entwurf geht,
 * und was mit einer Nachricht ist, die noch nicht beim Server ist. Die Texte kommen aus den Ressourcen; hier stehen nur Werte.
 */

/** Wie die Person an einem Einzelchat beteiligt ist: als Elternteil (schreibt der Stufenleitung) oder als Stufenleitung (schreibt einem Elternteil). */
enum class DirectRole { PARENT, LEADER }

/** Stufenleitung dieser Stufe, sonst Elternteil. Ohne Profil gilt «Elternteil»: Dann zeigt die Liste weniger, nie mehr. */
fun directRole(chat: Chat, profile: Profile?): DirectRole =
    if (profile?.isGroupLeader(chat.ageGroup.id) == true) DirectRole.LEADER else DirectRole.PARENT

/** Die Abschnitte der Chatliste: Gruppen, Einzelchats mit der Stufenleitung (als Elternteil) und mit Eltern (als Stufenleitung). */
data class ChatListSections(val groups: List<Chat>, val withLeaders: List<Chat>, val withParents: List<Chat>) {
    val isEmpty get() = groups.isEmpty() && withLeaders.isEmpty() && withParents.isEmpty()
}

fun chatListSections(chats: List<Chat>, profile: Profile?): ChatListSections {
    // Ein Kind hat nie einen Einzelchat (K0): Was die API trotzdem liefern sollte, zeigt die App nicht.
    if (profile?.isChild == true) return ChatListSections(chats.filter { it.isGroup }, emptyList(), emptyList())
    val direct = chats.filterNot { it.isGroup }
    return ChatListSections(
        groups = chats.filter { it.isGroup },
        withLeaders = direct.filter { directRole(it, profile) == DirectRole.PARENT },
        withParents = direct.filter { directRole(it, profile) == DirectRole.LEADER },
    )
}

/**
 * Titel und Untertitel eines Chats als Werte. Gruppenchat: die Stufe. Einzelchat als Elternteil: «Stufenleitung <Stufe>». Einzelchat
 * als Stufenleitung: der Name des Elternteils, darunter «Elternteil von <Vorname>» (F-50); nennt die API keinen Vornamen (`kinder`),
 * steht nur «Elternteil» mit der Stufe.
 */
sealed interface ChatHeading {
    data class Group(val stage: String) : ChatHeading

    data class WithLeaders(val stage: String, val leaders: List<String>) : ChatHeading

    data class WithParent(val parent: String, val childNames: List<String>, val stage: String) : ChatHeading
}

fun chatHeading(chat: Chat?, profile: Profile?): ChatHeading? = when {
    chat == null -> null
    chat.isGroup -> ChatHeading.Group(chat.ageGroup.name)
    directRole(chat, profile) == DirectRole.LEADER ->
        ChatHeading.WithParent(chat.parent?.displayName.orEmpty(), chat.children.map { it.firstName }.filter { it.isNotBlank() }, chat.ageGroup.name)
    else -> ChatHeading.WithLeaders(chat.ageGroup.name, chat.groupLeaders.map { it.displayName })
}

/** «Mara, Kiesel» oder «Mara und Kiesel»: Namen für einen Satz. */
fun joinNames(names: List<String>, and: String): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    else -> names.dropLast(1).joinToString(", ") + " $and " + names.last()
}

/** Ergebnis, wenn der Text in das Feld kommt: Mehr als `max` Zeichen nimmt das Feld nicht an, und es sagt es. */
data class LimitedText(val text: String, val cut: Boolean)

fun limitText(input: String, max: Int): LimitedText = if (input.length > max) LimitedText(input.take(max), true) else LimitedText(input, false)

/** Eine Nachricht, die die Person abgeschickt hat und die noch nicht (sicher) beim Server ist. Sie bleibt sichtbar, bis sie ankommt. */
enum class PendingState { SENDING, NOT_SENT }

data class PendingMessage(val localId: String, val text: String, val state: PendingState)

/**
 * Die Nachrichten eines Chats, die noch nicht beim Server sind, in der Reihenfolge des Absendens. Die App sendet eine
 * «nicht gesendete» Nachricht nie von selbst nochmals: Nur [retry] auf einen Tipp der Person.
 */
data class Outbox(val messages: List<PendingMessage> = emptyList()) {
    fun add(message: PendingMessage) = Outbox(messages + message)

    fun mark(localId: String, state: PendingState) = Outbox(messages.map { if (it.localId == localId) it.copy(state = state) else it })

    fun remove(localId: String) = Outbox(messages.filterNot { it.localId == localId })

    /** Nur für «Nochmals senden»: die Nachricht steht schon da und wird wieder «gesendet …». */
    fun retry(localId: String): Outbox = mark(localId, PendingState.SENDING)

    fun find(localId: String) = messages.firstOrNull { it.localId == localId }

    val isEmpty get() = messages.isEmpty()
}

/** Wie ein Fehler beim Senden den Entwurf behandelt. */
enum class SendOutcome {
    /** Die Nachricht ist angenommen: Das Feld wird leer. */
    SENT,

    /** Ohne Antwort: Die Nachricht kann angekommen sein. Sie bleibt als «Nicht gesendet» im Verlauf, das Feld wird leer. */
    UNSURE,

    /** Der Server hat sie abgelehnt (zu viele, kein Recht): Sie wurde sicher nicht gesendet. Der Text bleibt im Feld. */
    REFUSED,
}
