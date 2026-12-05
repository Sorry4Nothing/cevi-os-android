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
