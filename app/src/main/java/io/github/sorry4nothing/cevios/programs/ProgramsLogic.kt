package io.github.sorry4nothing.cevios.programs

import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.GroupChip
import io.github.sorry4nothing.cevios.ui.MAX_CHIPS_PER_CARD

/** Die Gruppen des Termins für Chips: je eine Kategorie (nur die eigenen), bei einer Stufe mit der ID für das Logo, falls es eins gibt. */
internal fun groupChips(program: Program): List<GroupChip> =
    if (program.tags.isNotEmpty()) {
        program.tags.map { GroupChip(it.name, it.id.takeIf { _ -> it.type == "stufe" }) }
    } else {
        program.ageGroups.map { GroupChip(it.name, it.id) }
    }

/** Die Gruppen, nach denen sich die Liste filtern lässt, ohne Doppelte, in der Reihenfolge ihres ersten Auftretens. */
fun filterGroups(programs: List<Program>): List<GroupChip> = programs.flatMap { groupChips(it) }.distinctBy { it.name }

/** Der Filter nach Gruppe steht nur, wenn es mehr als eine gibt (F-18). */
fun showsFilter(groups: List<GroupChip>): Boolean = groups.size > 1

/** Die Programme einer Gruppe; ohne Wahl (`null`) alle. Eine Wahl, die es nicht mehr gibt, zeigt alle. */
fun filterPrograms(programs: List<Program>, group: String?, groups: List<GroupChip> = filterGroups(programs)): List<Program> =
    if (group == null || groups.none { it.name == group }) programs else programs.filter { p -> groupChips(p).any { it.name == group } }

/** Welcher Satz der Antwort-Chip der Karte sagt. */
enum class AnswerText { CHILDREN_YES, CHILDREN_NO, CHILDREN_OPEN, CHILDREN_MIXED, OWN_YES, OWN_NO, OWN_OPEN }

/** Der eine Antwort-Chip der Karte: `count` ist die Zahl der Kinder, bei [AnswerText.CHILDREN_MIXED] `count` Ja und `second` Nein. */
data class Answer(val text: AnswerText, val kind: ChipKind, val count: Int = 0, val second: Int = 0)

/**
 * Was die Karte zur Zusage sagt: höchstens ein Chip, das Offene zuerst (dort fehlt etwas). Bei einem abgesagten Programm gibt es
 * keinen, die Zusagen sind dann ohne Bedeutung.
 */
fun programAnswer(program: Program): Answer? {
    if (program.cancelled) return null
    val counts = program.children.counts()
    val children = when {
        program.children.isEmpty() -> null
        counts.open > 0 -> Answer(AnswerText.CHILDREN_OPEN, ChipKind.PENDING, counts.open)
        counts.yes > 0 && counts.no > 0 -> Answer(AnswerText.CHILDREN_MIXED, ChipKind.PENDING, counts.yes, counts.no)
        counts.yes > 0 -> Answer(AnswerText.CHILDREN_YES, ChipKind.YES, counts.yes)
        else -> Answer(AnswerText.CHILDREN_NO, ChipKind.NO, counts.no)
    }
    val own = when (program.ownRegistration) {
        null -> null
        "ja" -> Answer(AnswerText.OWN_YES, ChipKind.YES)
        "nein" -> Answer(AnswerText.OWN_NO, ChipKind.NO)
        else -> Answer(AnswerText.OWN_OPEN, ChipKind.PENDING)
    }
    val all = listOfNotNull(children, own)
    return all.firstOrNull { it.kind == ChipKind.PENDING } ?: all.firstOrNull()
}

/**
 * Was die Karte im Konto eines Kindes sagt (Board P1-K): die Antwort der Eltern für das Kind selbst, «Du kommst». Die API nennt im
 * Konto eines Kindes nur dieses Kind in `kinder`; ohne Eintrag gibt es nichts zu sagen. Bei einem abgesagten Programm fehlt der Chip.
 */
fun childAnswer(program: Program): Answer? {
    val own = program.children.firstOrNull()
    if (program.cancelled || own == null) return null
    return when (own.status) {
        "ja" -> Answer(AnswerText.OWN_YES, ChipKind.YES)
        "nein" -> Answer(AnswerText.OWN_NO, ChipKind.NO)
        else -> Answer(AnswerText.OWN_OPEN, ChipKind.PENDING)
    }
}

/** Was auf der Karte steht: die Gruppen und, falls es etwas zu sagen gibt, der Zustand; zusammen höchstens zwei Chips. */
sealed interface CardChip {
    data class Group(val chip: GroupChip) : CardChip
    data class Status(val answer: Answer) : CardChip
    data object Cancelled : CardChip
    data object Review : CardChip
}

fun cardChips(program: Program, child: Boolean = false): List<CardChip> {
    val groups = groupChips(program).map { CardChip.Group(it) }
    val state: CardChip? = when {
        program.cancelled -> CardChip.Cancelled
        program.inReview -> CardChip.Review
        else -> (if (child) childAnswer(program) else programAnswer(program))?.let { CardChip.Status(it) }
    }
    return if (state == null) groups.take(MAX_CHIPS_PER_CARD) else groups.take(MAX_CHIPS_PER_CARD - 1) + state
}

/** «Zusage» der Zusagen-Liste bei geschlossener Anmeldung: der Zustand eines Kindes als Wort. */
fun childAnswerChip(status: String?): ChipKind = when (status) {
    "ja" -> ChipKind.YES
    "nein" -> ChipKind.NO
    else -> ChipKind.PENDING
}

/** Die Zusammenfassung unter «Für Leitende»: «9 Ja, 2 Nein, 3 offen von 14 Kindern». `null`, solange die Zahlen fehlen. */
data class RegistrationSummary(val yes: Int, val no: Int, val open: Int, val total: Int)

fun childSummary(registrations: Registrations?): RegistrationSummary? =
    registrations?.counts?.children?.let { RegistrationSummary(it.ja, it.nein, it.offen, it.total) }

/** P4: Abschnitte der Liste, offene zuerst (für die Leitung zählen sie am meisten), dann «Kommen», dann «Kommen nicht». */
enum class AnswerGroup { OPEN, YES, NO }

fun answerGroupOf(status: String): AnswerGroup = when (status) {
    "ja" -> AnswerGroup.YES
    "nein" -> AnswerGroup.NO
    else -> AnswerGroup.OPEN
}

/** Gruppiert in der Reihenfolge Offen, Kommen, Kommen nicht; leere Abschnitte fehlen. */
fun <T> sectionsByAnswer(items: List<T>, status: (T) -> String): List<Pair<AnswerGroup, List<T>>> =
    AnswerGroup.entries.mapNotNull { g -> items.filter { answerGroupOf(status(it)) == g }.takeIf { it.isNotEmpty() }?.let { g to it } }
