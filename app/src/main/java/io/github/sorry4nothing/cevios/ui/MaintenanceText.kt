package io.github.sorry4nothing.cevios.ui

import androidx.annotation.StringRes
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.MaintenanceArea
import io.github.sorry4nothing.cevios.programs.shortDay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Bis wann die Wartung dauert, so wie die Person es liest: heute, morgen, an einem Tag oder unbekannt. */
sealed interface MaintenanceUntil {
    /** Der Server nennt kein Ende (`ende` ist leer). */
    data object Unknown : MaintenanceUntil

    /** Das Ende ist schon vorbei, die Wartung dauert aber an: Die Person soll es nochmals versuchen. */
    data object Overdue : MaintenanceUntil
    data class Today(val time: String) : MaintenanceUntil
    data class Tomorrow(val time: String) : MaintenanceUntil
    data class Day(val day: String, val time: String) : MaintenanceUntil
}

private val SWISS = ZoneId.of("Europe/Zurich")
private val TIME = DateTimeFormatter.ofPattern("HH:mm")

fun maintenanceUntil(end: Instant?, now: Instant, zone: ZoneId = SWISS): MaintenanceUntil {
    if (end == null) return MaintenanceUntil.Unknown
    if (!end.isAfter(now)) return MaintenanceUntil.Overdue
    val at = end.atZone(zone)
    val time = TIME.format(at)
    val today = now.atZone(zone).toLocalDate()
    return when (at.toLocalDate()) {
        today -> MaintenanceUntil.Today(time)
        today.plusDays(1) -> MaintenanceUntil.Tomorrow(time)
        else -> MaintenanceUntil.Day(shortDay(at.toLocalDate()), time)
    }
}

/** Der Titel der Seite «in Wartung»: nennt den Bereich, wenn die App ihn kennt (Board SYS5: «Der Chat ist in Wartung»). */
@StringRes
fun maintenanceTitle(area: MaintenanceArea?): Int = when (area) {
    MaintenanceArea.CHAT -> R.string.state_maint_title_chat
    MaintenanceArea.CAMP -> R.string.state_maint_title_camp
    MaintenanceArea.PROGRAMS -> R.string.state_maint_title_programs
    MaintenanceArea.OTHER, null -> R.string.state_maint_title_other
}

/** Satz zum Ende der Wartung als Ressource und Argumente. In Wartung ist ein Bereich nur lesbar: Das sagt der Satz mit. */
fun maintenanceSentence(until: MaintenanceUntil): Pair<Int, List<String>> = when (until) {
    is MaintenanceUntil.Today -> R.string.state_maint_today to listOf(until.time)
    is MaintenanceUntil.Tomorrow -> R.string.state_maint_tomorrow to listOf(until.time)
    is MaintenanceUntil.Day -> R.string.state_maint_day to listOf(until.day, until.time)
    MaintenanceUntil.Overdue -> R.string.state_maint_overdue to emptyList()
    MaintenanceUntil.Unknown -> R.string.state_maint_unknown to emptyList()
}
