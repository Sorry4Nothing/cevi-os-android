package io.github.sorry4nothing.cevios.lager

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `GET /api/v1/lager/{id}/widget`: der kompakte Stand für die Widgets in einem Aufruf. Hier stehen nur die Felder, die ein Widget zeigt:
 * Die Titel in `wichtigTitel` und `naechsteAufgaben` liest die App absichtlich nicht (F-53, nur Zahlen); der Serialisierer lässt sie weg.
 * Teile ohne Leserecht sind `null`.
 */
@Serializable
data class CampWidgetState(
    @SerialName("heute") val today: String,
    @SerialName("tageBisBeginn") val daysToStart: Int,
    @SerialName("tageBisEnde") val daysToEnd: Int,
    @SerialName("eigeneDienste") val duties: List<CampWidgetDuty>? = null,
    @SerialName("wichtigHeute") val important: Int? = null,
    @SerialName("eigeneAufgaben") val tasks: CampWidgetTasks? = null,
)

/** Eine eigene Schicht heute: Name des Dienstes und Beginn des Tagesabschnitts (`HH:MM`); der Abschnitt selbst bleibt weg. */
@Serializable
data class CampWidgetDuty(@SerialName("dienst") val duty: String, @SerialName("zeit") val time: String? = null)

@Serializable
data class CampWidgetTasks(
    @SerialName("offen") val open: Int,
    @SerialName("ueberfaellig") val overdue: Int,
    @SerialName("heute") val today: Int,
    @SerialName("naechsteFrist") val nextDue: String? = null,
)
