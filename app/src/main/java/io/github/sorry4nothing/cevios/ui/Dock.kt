package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import io.github.sorry4nothing.cevios.ui.theme.dockLabelStyle
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.chat.unreadBadgeText
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.WideBreakpoint
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * Die Ziele der beiden Docks (Board N0). Programme: [PROGRAM], Lager: [CAMP]. Das Profil ist kein Ziel, sondern der Avatar im Kopf;
 * Pinnwand und Chat liegen im Lager im Start und im Blatt «Mehr». «Mehr» öffnet ein Blatt und ist nur aktiv, solange eine Seite
 * daraus offen ist.
 */
enum class Destination(@StringRes val text: Int, @DrawableRes val icon: Int) {
    START(R.string.tab_start, R.drawable.ic_home),
    TASKS(R.string.tab_tasks, R.drawable.ic_list_check),
    PLAN(R.string.tab_plan, R.drawable.ic_bed),
    PROGRAMS(R.string.tab_programs, R.drawable.ic_calendar),
    EVENTS(R.string.tab_events, R.drawable.ic_calendar_plus),
    CHAT(R.string.tab_chat, R.drawable.ic_chat),
    SHOP(R.string.tab_shop, R.drawable.ic_bag),
    MORE(R.string.tab_more, R.drawable.ic_more_horizontal),
    ;

    /** Zu welchem Bereich das Ziel gehört. */
    val area: Area get() = if (this in CAMP) Area.CAMP else Area.PROGRAMS

    companion object {
        val PROGRAM = listOf(PROGRAMS, EVENTS, CHAT, SHOP)
        val CAMP = listOf(START, TASKS, PLAN, MORE)
    }
}

/**
 * Ein Hinweis an einem Reiter, der nicht der Chat ist: ein Punkt (`text` ist `null`) oder eine kurze Zahl. `description` sagt der
 * Screenreader als Zustand des Reiters («2 offene Anmeldungen»); der Punkt oder die Zahl allein wären stumm.
 */
data class DockMark(val text: String?, val description: String)

/** Die Hinweise je Reiter. Jedes Gerüst mit Dock liest sie hier, damit sie auf jedem Bildschirm mit Dock gleich stehen. */
val LocalDockMarks = compositionLocalOf<Map<Destination, DockMark>> { emptyMap() }

private val DockShape = RoundedCornerShape(24.dp)
private val DestinationShape = RoundedCornerShape(18.dp)

/**
 * Gerüst mit schwebendem Dock: unten im Hochformat, ab [WideBreakpoint] senkrecht links (Querformat, Tablet).
 * Das Dock sitzt unter dem Inhalt, nichts scrollt dahinter durch.
 */
@Composable
fun MainScaffold(
    active: Destination?,
    onDestination: (Destination) -> Unit,
    unread: Int = 0,
    destinations: List<Destination> = Destination.PROGRAM,
    content: @Composable () -> Unit,
) {
    val motion = rememberMotionEnabled()
    // Beim Wechsel des Bereichs überblendet das Dock mit dem Inhalt (260 ms); ein Dock mit einem Ziel weniger tauscht nur still aus.
    val dock: @Composable (List<Destination>, Boolean, Modifier) -> Unit = { list, vertical, modifier ->
        AnimatedContent(
            list,
            modifier = modifier,
            transitionSpec = { areaTransition(motion) },
            contentKey = { it.firstOrNull()?.area },
            label = "dock",
        ) { shown -> Dock(active, shown, onDestination, unread, vertical, Modifier) }
    }
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (maxWidth >= WideBreakpoint) {
            Row(Modifier.fillMaxSize().padding(start = Spacing.s3)) {
                dock(destinations, true, Modifier.padding(vertical = Spacing.s3).widthIn(min = Sizes.dockWidth).width(IntrinsicSize.Max))
                Spacer(Modifier.width(Spacing.s4))
                content()
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f)) { content() }
                dock(destinations, false, Modifier.padding(start = Spacing.s3, end = Spacing.s3, top = Spacing.s2, bottom = Spacing.s3))
            }
        }
    }
}

@Composable
private fun Dock(active: Destination?, destinations: List<Destination>, onDestination: (Destination) -> Unit, unread: Int, vertical: Boolean, modifier: Modifier) {
    val shell = modifier
        .clip(DockShape)
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, DockShape)
        .padding(6.dp)
        .selectableGroup()
    if (vertical) {
        Column(shell, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            destinations.forEach { DockDestination(it, it == active, onDestination, unread, Modifier.fillMaxWidth().heightIn(min = 64.dp)) }
        }
    } else {
        Row(shell.heightIn(min = Metrics.dock.dp()).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            destinations.forEach { DockDestination(it, it == active, onDestination, unread, Modifier.weight(1f).fillMaxHeight().heightIn(min = Metrics.dockItem.dp())) }
        }
    }
}

/**
 * Der Satz zu einem Ziel für den Screenreader: Zahl = Ungelesenes (nur Chat), Punkt = Neues. Eine Marke hat nie eine andere
 * Bedeutung; die Zahl selbst ist stumm, darum steht sie hier: «3 ungelesene Nachrichten».
 */
fun dockStateText(unreadText: String?, markDescription: String?): String? = unreadText ?: markDescription

/** Ein Ziel über die ganze Fläche (mindestens 48 dp): aktiv `accent` mit `onAccent`, Wort fett; inaktiv ruhig. Das Wort steht immer da. */
@Composable
private fun DockDestination(destination: Destination, active: Boolean, onDestination: (Destination) -> Unit, unread: Int, modifier: Modifier) {
    val color = if (active) MaterialTheme.cevi.onAccent else MaterialTheme.colorScheme.onSurfaceVariant
    // Der Zähler gehört dem Chat; die Zahl steht für den Screenreader als Zustand am Reiter.
    val badge = if (destination == Destination.CHAT) unreadBadgeText(unread) else null
    val unreadText = if (badge != null) pluralStringResource(R.plurals.unread_messages, unread, unread) else null
    val mark = LocalDockMarks.current[destination]
    val stateText = dockStateText(unreadText, mark?.description)
    val source = remember { MutableInteractionSource() }
    val labelStyle = dockLabelStyle()
    Column(
        modifier
            .focusRing(DestinationShape)
            .clip(DestinationShape)
            .then(if (active) Modifier.background(MaterialTheme.cevi.accent) else Modifier)
            .pressedOverlay(source, DestinationShape)
            .selectable(selected = active, role = Role.Tab, interactionSource = source, indication = null, onClick = { onDestination(destination) })
            .semantics { stateText?.let { stateDescription = it } },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Box {
            Icon(painterResource(destination.icon), contentDescription = null, tint = color, modifier = Modifier.size(Metrics.dockIcon.dp()))
            badge?.let { CountBadge(it, Modifier.align(Alignment.TopEnd).offset(x = 18.dp, y = (-10).dp)) }
            mark?.let { entry ->
                if (entry.text != null) {
                    CountBadge(entry.text, Modifier.align(Alignment.TopEnd).offset(x = 18.dp, y = (-10).dp))
                } else {
                    // Der Punkt sitzt am Symbol und trägt einen Ring in der Farbe des Docks, damit er auch auf dem aktiven Reiter sichtbar bleibt.
                    DotMark(Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-6).dp), ring = if (active) MaterialTheme.cevi.accent else MaterialTheme.colorScheme.surfaceContainer)
                }
            }
        }
        Text(
            stringResource(destination.text),
            style = labelStyle,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
            color = color,
            textAlign = TextAlign.Center,
            // Das Wort wächst nur bis 16 sp (`dockLabelStyle`) und bleibt einzeilig. Bei mehr als vier Zielen schrumpft es bis 8 sp,
            // statt mitten im Wort umzubrechen.
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = labelStyle.fontSize),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
