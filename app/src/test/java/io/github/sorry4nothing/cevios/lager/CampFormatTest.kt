package io.github.sorry4nothing.cevios.lager

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class CampFormatTest {
    // Ein hängender Test soll mit Namen scheitern, nicht die CI stundenlang blockieren.
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)
    @Test
    fun datesInWordsInSwissGerman() {
        assertEquals("17. bis 24. Juli 2027", campDates("2027-07-17", "2027-07-24"))
        assertEquals("28. Juli bis 3. August 2027", campDates("2027-07-28", "2027-08-03"))
        assertEquals("30. Dezember 2027 bis 3. Januar 2028", campDates("2027-12-30", "2028-01-03"))
        assertEquals("17. Juli 2027", campDates("2027-07-17", "2027-07-17"))
    }

    @Test
    fun anUnreadableDateStaysAsItIs() {
        assertEquals("gestern bis 2027-07-24", campDates("gestern", "2027-07-24"))
    }

    @Test
    fun permissionsFollowTheGrantedRightsAndWriteProtection() {
        val team = CampPermissions(CampRole.LEADER, readOnly = false, granted = setOf("aufgaben.eigene", "pinnwand.lesen"))
        assertEquals(true, team.mayWrite("aufgaben.eigene"))
        assertEquals(true, team.may("pinnwand.lesen"))
        assertEquals(false, team.mayWrite("pinnwand.bearbeiten"))
        assertEquals(false, CampPermissions(CampRole.LEADERSHIP, readOnly = true, granted = setOf("aufgaben.eigene")).mayWrite("aufgaben.eigene"))
        assertEquals(false, NO_PERMISSIONS.may("aufgaben.eigene"))
        assertEquals(true, CampPermissions(CampRole.LEADER, false).canRead("aufgabe"))
        assertEquals(false, CampPermissions(CampRole.LEADER, false, setOf("ressort")).canRead("aufgabe"))
        assertEquals(true, CampPermissions(CampRole.LEADER, false, setOf("aufgabe")).canRead("aufgabe"))
    }

    @Test
    fun practiceCampsHaveTheirOwnSectionEvenWhenClosed() {
        fun camp(id: String, status: String, practice: Boolean) = Camp(id, id, "2027-07-17", "2027-07-24", null, status, "team", practice = practice)
        val sections = listOf(camp("a", "aktiv", false), camp("b", "abgeschlossen", false), camp("c", "aktiv", true), camp("d", "abgeschlossen", true)).inSections()
        assertEquals(listOf("a"), sections.open.map { it.id })
        assertEquals(listOf("b"), sections.closed.map { it.id })
        assertEquals(listOf("c", "d"), sections.practice.map { it.id })
    }
}
