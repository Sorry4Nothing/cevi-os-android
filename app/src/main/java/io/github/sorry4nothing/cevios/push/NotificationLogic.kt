package io.github.sorry4nothing.cevios.push

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.sorry4nothing.cevios.R

/**
 * Eine Zeile der Lager-Schalter auf der Seite «Mitteilungen» (Board PR4): Sie fasst die Arten des Servers nach Aufgabe zusammen.
 * Jede Art gehört zu genau einer Zeile, damit nichts ohne Schalter bleibt; die Seite «Neuigkeiten» im Lager zeigt weiter jede Art.
 */
class LagerGroup(@StringRes val title: Int, @DrawableRes val icon: Int, val kinds: List<String>)

val LAGER_GROUPS = listOf(
    LagerGroup(R.string.notif_group_tasks, R.drawable.ic_checklist, listOf("aufgabe_zugeteilt", "aufgabe_geaendert", "frist")),
    LagerGroup(R.string.notif_group_mentions, R.drawable.ic_at, listOf("erwaehnung")),
    LagerGroup(R.string.notif_group_pinboard, R.drawable.ic_megaphone, listOf("pinnwand_wichtig", "adressbuch_aufraeumen")),
    LagerGroup(R.string.notif_group_swaps, R.drawable.ic_swap, listOf("diensttausch_anfrage", "diensttausch_entscheid", "anwesenheit_anfrage")),
    LagerGroup(R.string.notif_kind_inbox_reply, R.drawable.ic_inbox, listOf("eingang_antwort")),
)

/** Fehlende Arten gelten als an (Standard des Servers). */
private fun Map<String, Boolean>.on(kind: String) = this[kind] ?: true

/** Die Zeile steht an, wenn jede Art an ist. */
fun LagerGroup.isOn(settings: Map<String, Boolean>) = kinds.all { settings.on(it) }

/** Ein Teil der Arten ist an, ein Teil aus (zum Beispiel einzeln im Lager eingestellt): Die Zeile sagt es. */
fun LagerGroup.isPartial(settings: Map<String, Boolean>) = kinds.any { settings.on(it) } && !isOn(settings)

/** Die Arten, die für den neuen Stand der Zeile noch umzustellen sind (jede Art ist ein eigener Aufruf beim Server). */
fun LagerGroup.kindsToSet(settings: Map<String, Boolean>, on: Boolean) = kinds.filter { settings.on(it) != on }

/**
 * Die Anfragen für «Antwort auf meine Anfragen»: Der Server kennt zwei Schalter, den Entscheid zum Terminvorschlag (nur, wer Termine
 * vorschlagen darf) und den zur Raumanfrage. Jede Anfrage trägt genau ein Feld.
 */
fun answerRequests(on: Boolean, withProposals: Boolean): List<PushSwitchesRequest> = buildList {
    if (withProposals) add(PushSwitchesRequest(proposalDecision = on))
    add(PushSwitchesRequest(roomDecision = on))
}

/** Die Zeile «Antwort auf meine Anfragen» steht an, wenn jeder Schalter dahinter an ist. */
fun PushViewModel.Switches.answersOn(withProposals: Boolean) = roomDecision && (!withProposals || proposalDecision)
