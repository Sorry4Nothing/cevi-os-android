package io.github.sorry4nothing.cevios.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import kotlinx.coroutines.launch

/**
 * Die Logik der Navigation ohne Oberfläche (Board N0): welche Ziele ein Dock zeigt, was erneutes Tippen und Zurück tun, welchen
 * Bereich und Reiter die App für den nächsten Start merkt. Alles hier ist prüfbar ohne Gerät.
 */

/** Die zwei Bereiche der App. Das Profil ist kein Bereich, sondern liegt als Avatar im Kopf über beiden. */
enum class Area { PROGRAMS, CAMP }

/** Die Zusammensetzung der Docks. «Lädeli» und «Einteilung» fehlen, wenn es sie für die Person nicht gibt (Board N0, F-26). */
object Docks {
    /**
     * Programme, Anlässe, Chat, Lädeli. `hasShop` ist `false`, wenn `GET /laden` keine Artikel liefert; solange das unbekannt ist
     * (noch nicht geladen, Fehler), steht der Reiter, damit der Fehler mit «Nochmals versuchen» erreichbar bleibt.
     */
    fun programs(hasShop: Boolean): List<Destination> = Destination.PROGRAM.filter { hasShop || it != Destination.SHOP }

    /** Start, Aufgaben, Einteilung, Mehr. `hasPlan` ist `false`, wenn die Rolle nichts aus der Einteilung lesen darf. */
    fun camp(hasPlan: Boolean): List<Destination> = Destination.CAMP.filter { hasPlan || it != Destination.PLAN }

    fun of(area: Area, hasShop: Boolean, hasPlan: Boolean): List<Destination> = if (area == Area.CAMP) camp(hasPlan) else programs(hasShop)

    /** Der Reiter, der nach einer Änderung des Docks gilt: bleibt der bisherige im Dock, bleibt er, sonst der erste. */
    fun keep(active: Destination, dock: List<Destination>): Destination = if (active in dock && active != Destination.MORE) active else dock.first()
}

/** Das Ziel des Docks, das beim Zurück auf dem Reiter gilt: erst der erste Reiter des Bereichs, dann verlässt die App den Bildschirm (`null`). */
fun backOnTab(active: Destination, dock: List<Destination>): Destination? = dock.first().takeIf { active != it }

/**
 * Erneutes Tippen auf das aktive Ziel. `scrollToTop` springt nach oben und sagt, ob die Seite nicht schon oben war; war sie es nicht,
 * ist das alles. Sonst geht ein zweites Tippen zur Wurzel des Reiters (`toRoot`), falls man tiefer ist. Liefert, was geschah.
 */
enum class ReselectResult { SCROLLED, ROOT, NOTHING }

fun reselect(atRoot: Boolean, scrollToTop: () -> Boolean, toRoot: () -> Unit): ReselectResult = when {
    scrollToTop() -> ReselectResult.SCROLLED
    !atRoot -> { toRoot(); ReselectResult.ROOT }
    else -> ReselectResult.NOTHING
}

/**
 * Der Bereich und der Reiter, die der nächste Kaltstart öffnet (Board N0: «zuletzt benutzter Bereich und Reiter, wenn das Lager noch
 * aktiv ist; sonst Programme»). `campId` gehört zum Bereich Lager.
 */
data class NavMemory(val area: Area = Area.PROGRAMS, val tab: Destination = Destination.PROGRAMS, val campId: String? = null) {
    /**
     * Was beim Start gilt. `activeCamps` sind die Lager, die noch aktiv sind (`null`: noch nicht bekannt, dann bleibt es beim
     * Gemerkten und wird erst geprüft, wenn die Liste da ist). Ein Lager, das es nicht mehr gibt oder das abgeschlossen ist, führt
     * zu Programme; ein Reiter, der nicht zum Bereich gehört, zum ersten Reiter.
     */
    fun resolve(activeCamps: Set<String>?): NavMemory {
        val fallback = NavMemory()
        if (area == Area.CAMP) {
            if (campId == null || (activeCamps != null && campId !in activeCamps)) return fallback
            return copy(tab = if (tab in Destination.CAMP && tab != Destination.MORE) tab else Destination.START)
        }
        return copy(tab = if (tab in Destination.PROGRAM) tab else Destination.PROGRAMS, campId = null)
    }

    companion object {
        /** Aus dem gespeicherten Text; was nicht lesbar ist, ergibt den Standard (Programme). */
        fun parse(area: String?, tab: String?, campId: String?): NavMemory {
            val a = Area.entries.firstOrNull { it.name == area } ?: return NavMemory()
            val t = Destination.entries.firstOrNull { it.name == tab } ?: return NavMemory()
            return NavMemory(a, t, campId?.takeIf { it.matches(ID) }).resolve(null)
        }

        private val ID = Regex("^[0-9a-fA-F-]{36}$")
    }
}

/**
 * Speichert Bereich und Reiter für den nächsten Start. Es sind nur zwei Namen und die Kennung des offenen Lagers, keine Inhalte;
 * beim Abmelden und beim Ende der Sitzung ist der Speicher leer ([clear]).
 */
class NavStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun read(): NavMemory = NavMemory.parse(prefs.getString(AREA, null), prefs.getString(TAB, null), prefs.getString(CAMP, null))

    fun write(memory: NavMemory) {
        prefs.edit().putString(AREA, memory.area.name).putString(TAB, memory.tab.name).putString(CAMP, memory.campId).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val FILE = "navigation"
        private const val AREA = "bereich"
        private const val TAB = "reiter"
        private const val CAMP = "lager"

        fun clear(context: Context) = NavStore(context).clear()
    }
}

/**
 * Wer gerade «nach oben springen» kann: Der sichtbare Reiter meldet sich an ([ReselectToTop]); erneutes Tippen im Dock fragt ihn.
 * Mehrere gleichzeitig (Übergang): der zuletzt angemeldete gilt.
 */
class ReselectHost {
    private val handlers = mutableListOf<() -> Boolean>()

    fun register(handler: () -> Boolean) {
        handlers += handler
    }

    fun unregister(handler: () -> Boolean) {
        handlers -= handler
    }

    /** Springt nach oben, wenn die Seite nicht schon oben ist; `true`, wenn sie gesprungen ist. */
    fun scrollUp(): Boolean = handlers.lastOrNull()?.invoke() ?: false
}

val LocalReselect = compositionLocalOf { ReselectHost() }

/** Meldet die Liste dieses Reiters für «erneutes Tippen springt nach oben» an. */
@Composable
fun ReselectToTop(state: LazyListState) {
    ReselectToTop(canScroll = { state.canScrollBackward }, toTop = { state.animateScrollToItem(0) })
}

@Composable
fun ReselectToTop(state: ScrollState) {
    ReselectToTop(canScroll = { state.canScrollBackward }, toTop = { state.animateScrollTo(0) })
}

@Composable
private fun ReselectToTop(canScroll: () -> Boolean, toTop: suspend () -> Unit) {
    val host = LocalReselect.current
    val scope = rememberCoroutineScope()
    val canScrollNow by rememberUpdatedState(canScroll)
    val toTopNow by rememberUpdatedState(toTop)
    val handler = remember(host) { { if (canScrollNow()) { scope.launch { toTopNow() }; true } else false } }
    DisposableEffect(host) {
        host.register(handler)
        onDispose { host.unregister(handler) }
    }
}
