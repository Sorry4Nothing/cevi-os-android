package io.github.sorry4nothing.cevios.child

import io.github.sorry4nothing.cevios.ui.Destination
import io.github.sorry4nothing.cevios.push.PushTarget
import io.github.sorry4nothing.cevios.push.WidgetArea
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Was ein Kinder-Konto im Gruppenchat seiner Stufe darf (`teilnehmer.chat` in `GET /api/v1/ich`). */
enum class ChildChat {
    /** Der Reiter «Chat» fehlt. */
    OFF,

    /** Der Verlauf steht, das Eingabefeld fehlt (CH6). */
    READ,

    /** Text schreiben, ohne Bild- und Nummernknopf. */
    WRITE,
    ;

    companion object {
        /** Aus dem Wort der API. Was die App nicht kennt, gilt als «aus»: Im Zweifel sieht ein Kind weniger. */
        fun of(wire: String?): ChildChat = when (wire) {
            "schreiben" -> WRITE
            "lesen" -> READ
            else -> OFF
        }
    }
}

/**
 * Das Feld `teilnehmer` in `GET /api/v1/ich`: Es gibt es nur beim eigenen Konto eines Kindes. `active` ist `false`, wenn das Kind
 * inaktiv ist; das Konto sieht dann nichts mehr. Die Felder haben Vorgaben, damit ein unvollständiges Feld das Konto nicht zum
 * Konto einer erwachsenen Person macht: Das Feld selbst entscheidet.
 */
@Serializable
data class ChildAccount(
    @SerialName("kindId") val childId: String = "",
    @SerialName("stufeId") val ageGroupId: String = "",
    @SerialName("aktiv") val active: Boolean = true,
    /** Das Wort der API («aus», «lesen», «schreiben»); [chat] übersetzt es. */
    @SerialName("chat") val chatWire: String? = null,
) {
    val chat get() = ChildChat.of(chatWire)
}

/** Die Regeln der Kinder-Oberfläche (Board K0) ohne Oberfläche: Wer ein Kind ist, sieht nur, was hier steht. */
object ChildRules {
    /** Das Dock des Kindes: Programme, Anlässe, Chat. Bei Chat «aus» fehlt der Reiter; ein Lädeli gibt es nie. */
    fun dock(chat: ChildChat): List<Destination> =
        if (chat == ChildChat.OFF) listOf(Destination.PROGRAMS, Destination.EVENTS) else listOf(Destination.PROGRAMS, Destination.EVENTS, Destination.CHAT)

    /** Das Eingabefeld steht nur bei «schreiben». */
    fun mayWrite(chat: ChildChat) = chat == ChildChat.WRITE

    /** Der Chat steht (lesen oder schreiben). */
    fun hasChat(chat: ChildChat) = chat != ChildChat.OFF

    /**
     * Wohin ein Tippen auf einen Push oder ein Widget ein Kind führen darf: in den Chat (wenn er an ist), in ein Programm und in die
     * Listen der Programme und des Chats. Alles andere (Anfragen, Räume, Lager) gehört dem Kind nicht; es öffnet sich nichts.
     */
    fun allows(target: PushTarget, chat: ChildChat): Boolean = when (target) {
        is PushTarget.Chat -> hasChat(chat)
        is PushTarget.Program -> true
        is PushTarget.Area -> when (target.area) {
            WidgetArea.PROGRAMS -> true
            WidgetArea.CHAT -> hasChat(chat)
            else -> false
        }
        is PushTarget.Proposal, is PushTarget.RoomDecision, is PushTarget.RoomToDecide, is PushTarget.Camp -> false
    }
}
