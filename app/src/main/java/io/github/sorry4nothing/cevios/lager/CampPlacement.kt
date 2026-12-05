package io.github.sorry4nothing.cevios.lager

import io.github.sorry4nothing.cevios.push.WidgetArea
import io.github.sorry4nothing.cevios.ui.Area
import io.github.sorry4nothing.cevios.ui.Destination

/**
 * Wo ein Ziel von aussen (Push, «Neu für dich», Widget) in der neuen Struktur liegt (Board N0, «Einstiege von aussen»): auf welchem
 * Reiter des Bereichs es steht (Zurück führt dorthin) und ob es eine Seite aus «Mehr» ist (dann ist «Mehr» im Dock aktiv).
 */
data class Placement(val area: Area, val tab: Destination, val fromMore: Boolean = false)

/** Der Reiter eines Ziels im Lager: Aufgabe unter «Aufgaben», Pinnwand unter «Start», Diensttausch unter «Einteilung», der Rest unter «Mehr». */
fun placementOf(goal: CampTarget): Placement = when (goal) {
    is CampTarget.Task -> Placement(Area.CAMP, Destination.TASKS)
    CampTarget.Pinboard, CampTarget.Start -> Placement(Area.CAMP, Destination.START)
    CampTarget.Swaps -> Placement(Area.CAMP, Destination.PLAN)
    CampTarget.Mentions, CampTarget.Inbox, CampTarget.Notifications, CampTarget.Attendance, CampTarget.AddressBook -> Placement(Area.CAMP, Destination.START, fromMore = true)
}

/** Der Reiter, auf dem ein Widget landet: Programme, Chat in Programme, die drei Lager-Seiten unter «Start» bzw. «Aufgaben». */
fun placementOf(area: WidgetArea): Placement = when (area) {
    WidgetArea.PROGRAMS -> Placement(Area.PROGRAMS, Destination.PROGRAMS)
    WidgetArea.CHAT -> Placement(Area.PROGRAMS, Destination.CHAT)
    WidgetArea.CAMP_TODAY, WidgetArea.CAMP_EMERGENCY -> Placement(Area.CAMP, Destination.START)
    WidgetArea.CAMP_TASKS -> Placement(Area.CAMP, Destination.TASKS)
}
