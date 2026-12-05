package io.github.sorry4nothing.cevios.termine

import io.github.sorry4nothing.cevios.net.ApiResult

/** Die Reiter von «Meine Anfragen». */
enum class RequestTab { PROPOSALS, ROOMS }

/**
 * Die Reiter, die die Person sieht. Termine vorschlagen darf nur, wem `darfVorschlagen` es sagt: Sagt es «nein», fehlt der Reiter
 * (nicht ausgegraut). Ist es noch nicht bekannt (lädt oder Fehler), bleibt er, damit ein Push zu einem Entscheid nicht ins Leere führt.
 */
fun requestTabs(mayPropose: Boolean?): List<RequestTab> = if (mayPropose == false) listOf(RequestTab.ROOMS) else RequestTab.entries

/** Der gewählte Reiter, oder der erste, wenn er nicht (mehr) zur Wahl steht. */
fun requestTab(wanted: RequestTab, tabs: List<RequestTab>): RequestTab = if (wanted in tabs) wanted else tabs.first()

/** Der Stand einer Anfrage als ein Etikett (Wortset «Senden und Stand»): wartet auf Entscheid, bestätigt oder abgelehnt. */
enum class RequestState { WAITING, CONFIRMED, REJECTED }

fun proposalState(status: String): RequestState = when (status) {
    "freigegeben", "in_outlook_eingetragen" -> RequestState.CONFIRMED
    "abgelehnt" -> RequestState.REJECTED
    else -> RequestState.WAITING
}

fun roomRequestState(status: String): RequestState = when (roomStatus(status)) {
    RoomStatus.CONFIRMED -> RequestState.CONFIRMED
    RoomStatus.REJECTED -> RequestState.REJECTED
    else -> RequestState.WAITING
}

/** Namen als Aufzählung: «Wölfe», «Wölfe und Adler», «Wölfe, Adler und Biber». */
fun joinNames(names: List<String>, and: String): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    else -> names.dropLast(1).joinToString(", ") + " $and " + names.last()
}

/** Für wen der Vorschlag gilt, wie die Karte es sagt: der Satz hängt an der Art der Gruppen (Stufen: Eltern und Leitende, Funktion und Team: Leitende). */
enum class AudienceKind { STAGES, LEADERS, GROUPS, NONE }

fun proposalAudience(tags: List<ProposalTag>): Pair<AudienceKind, List<String>> {
    if (tags.isEmpty()) return AudienceKind.NONE to emptyList()
    val sections = tags.map { tagSection(it.type) }.toSet()
    val kind = when {
        sections == setOf(TagSection.STAGES) -> AudienceKind.STAGES
        sections == setOf(TagSection.LEADERS) -> AudienceKind.LEADERS
        else -> AudienceKind.GROUPS
    }
    return kind to tags.map { it.name }
}

/** Offene Terminvorschläge der Liste; eine Liste, die noch lädt oder fehlschlug, zählt 0. */
fun openProposalCount(mine: ApiResult<ProposalPage>?): Int = (mine as? ApiResult.Ok)?.value?.proposals.orEmpty().count { it.status == "offen" }

/** Offene Raumanfragen der Liste; eine Liste, die noch lädt oder fehlschlug, zählt 0. */
fun openRoomRequestCount(mine: ApiResult<RoomRequestPage>?): Int =
    (mine as? ApiResult.Ok)?.value?.requests.orEmpty().count { roomStatus(it.status) == RoomStatus.OPEN }

/**
 * Der Zähler am Eintrag «Meine Anfragen»: alles, worauf die Person noch wartet. Den Reiter für Terminvorschläge zählt er nur mit, wenn
 * er zu sehen ist.
 */
fun openRequestCount(mayPropose: Boolean?, proposals: ApiResult<ProposalPage>?, rooms: ApiResult<RoomRequestPage>?): Int =
    (if (RequestTab.PROPOSALS in requestTabs(mayPropose)) openProposalCount(proposals) else 0) + openRoomRequestCount(rooms)
