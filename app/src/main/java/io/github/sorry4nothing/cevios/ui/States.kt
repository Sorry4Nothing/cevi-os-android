package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.remember
import java.time.Instant
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.MaintenanceArea
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import kotlinx.coroutines.delay

/** Wie eine Zustandsseite aussieht: ruhig (leer, nicht gefunden), Warnung (ohne Netz, Wartung, gesperrt) oder Fehler. */
enum class StateTone { NEUTRAL, WARN, ERROR }

/** Welche ganzseitige Zustandsseite ein [ApiError] bekommt (Design System, Komponente «Zustandsseite»). */
enum class ErrorPage(val tone: StateTone, val hasRetry: Boolean) {
    OFFLINE(StateTone.WARN, true),
    NOT_FOUND(StateTone.NEUTRAL, false),
    NO_ACCESS(StateTone.NEUTRAL, false),
    SESSION(StateTone.NEUTRAL, false),
    OUTDATED(StateTone.WARN, false),
    MAINTENANCE(StateTone.WARN, true),
    SECOND_FACTOR(StateTone.NEUTRAL, false),
    ERROR(StateTone.ERROR, true),

    /** Zu viele Anfragen: Der Knopf läuft sichtbar ab, danach geht «Nochmals versuchen». */
    RATE_LIMITED(StateTone.WARN, true),

    /** Informationssperre der Abteilung (423): ohne Knopf, die Seite öffnet sich selbst wieder. */
    LOCKED(StateTone.WARN, false),
    ;

    // `hasRetry`: «Nochmals versuchen» gibt es nur bei vorübergehenden Fehlern (Netz, Zeitlimit, Wartung mit Ende).
    companion object {
        fun from(error: ApiError) = when (error) {
            ApiError.NETWORK -> OFFLINE
            ApiError.NOT_FOUND -> NOT_FOUND
            ApiError.FORBIDDEN -> NO_ACCESS
            ApiError.NOT_SIGNED_IN -> SESSION
            ApiError.APP_OUTDATED -> OUTDATED
            ApiError.MAINTENANCE -> MAINTENANCE
            ApiError.SECOND_FACTOR_MISSING -> SECOND_FACTOR
            ApiError.TOO_MANY_REQUESTS -> RATE_LIMITED
            ApiError.LOCKED -> LOCKED
            ApiError.REGISTRATION_CLOSED, ApiError.CONFLICT, ApiError.PROGRAM_STARTED, ApiError.DIRECT_CHAT_UNAVAILABLE,
            ApiError.MESSAGE_TOO_FAST, ApiError.CHILD_CHAT_READ_ONLY, ApiError.LAGER_CLOSED, ApiError.VERSION_CONFLICT, ApiError.FEED_RELOAD, ApiError.APP_PROOF_INVALID,
            ApiError.APP_PROOF_UNREACHABLE, ApiError.INTEGRITY_UNAVAILABLE, ApiError.UNKNOWN -> ERROR
        }
    }
}

/**
 * Ganzseitiger Zustand für leer und für Fehler, wenn nichts anzuzeigen ist. Linksbündig wie jeder andere Inhalt: Icon im Kreis
 * (72 dp), Titel `titleLarge`, ein Satz, höchstens eine Hauptaktion. Fehler werden angesagt (`liveRegion`). Ist schon Inhalt da,
 * zeigt die App den Fehler im Inhalt ([ErrorInContent]) statt dieser Seite.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatePage(
    @DrawableRes icon: Int,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    tone: StateTone = StateTone.NEUTRAL,
    error: Boolean = tone == StateTone.ERROR,
    actions: @Composable FlowRowScope.() -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val (circle, iconColor) = stateCircleColors(tone)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 28.dp, end = 28.dp, top = Spacing.s6, bottom = 40.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Box(Modifier.size(72.dp).background(circle, Pill), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), contentDescription = null, tint = iconColor, modifier = Modifier.size(36.dp))
            }
            Column(
                Modifier.semantics { liveRegion = if (error) LiveRegionMode.Assertive else LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(Spacing.s3),
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface, modifier = Modifier.semantics { heading() })
                Text(text, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
            }
            FlowRow(Modifier.padding(top = Spacing.s2), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2), content = actions)
        }
    }
}

/** Die Sätze für «nicht gefunden» und «kein Zugriff» eines Bereichs; im Lager sprechen sie vom Lager. */
class AreaErrorTexts(@StringRes val notFound: Int, @StringRes val noAccess: Int)

val LocalAreaErrorTexts = androidx.compose.runtime.compositionLocalOf<AreaErrorTexts?> { null }

/**
 * Die Zustandsseite zu einem [ApiError]. Eine Aktion, die es nicht gibt, fehlt auch als Knopf: «Anmelden» erscheint nur, wo
 * `onSignIn` gesetzt ist (nach abgelaufener Sitzung), «Zu den Programmen» nur, wo `onToPrograms` gesetzt ist, «Im Play Store öffnen»
 * nur mit `onUpdate`. Bei zu vielen Anfragen nennt `retryAfterSeconds` die Wartezeit: Dann steht sie im Satz und der Knopf zeigt sie
 * deaktiviert, mit dem Grund daneben.
 */
@Composable
fun ErrorState(
    error: ApiError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onToPrograms: (() -> Unit)? = null,
    onSignIn: (() -> Unit)? = null,
    @StringRes notFoundText: Int? = null,
    @StringRes noAccessText: Int? = null,
    /** Eigene Titel für «nicht gefunden» und «kein Zugriff» (Boards: «Diesen Chat gibt es nicht mehr», «Du bist in diesem Lager nicht dabei»). */
    @StringRes notFoundTitle: Int? = null,
    @StringRes noAccessTitle: Int? = null,
    /** Beschriftung des Knopfs `onToPrograms` (im Lager «Zu deinen Lagern»). */
    @StringRes homeLabel: Int = R.string.to_programs,
    onUpdate: (() -> Unit)? = null,
    retryAfterSeconds: Int? = null,
    page: ErrorPage = ErrorPage.from(error),
    /** Titel und Satz für «ohne Netz» in Bereichen, die nichts auf dem Telefon speichern («Geht ohne Netz nicht», F-46). */
    @StringRes offlineTitle: Int? = null,
    @StringRes offlineText: Int? = null,
    /** Satz für die Wartung, wo keine Änderungen warten (Einteilung: alles geht direkt hinaus). */
    @StringRes maintenanceText: Int? = null,
) {
    val retry = stringResource(R.string.retry)
    // Ohne eigenen Satz gilt der des Bereichs: Im Lager steht nichts von «Programm» (Boards U1 bis U5).
    val area = LocalAreaErrorTexts.current
    val notFoundText = notFoundText ?: area?.notFound ?: R.string.state_404_text
    val noAccessText = noAccessText ?: area?.noAccess ?: R.string.state_access_text
    when (page) {
        ErrorPage.OFFLINE -> StatePage(
            R.drawable.ic_offline, stringResource(offlineTitle ?: R.string.state_offline_title), stringResource(offlineText ?: R.string.state_offline_text), modifier, page.tone,
        ) {
            PrimaryButton(retry, onRetry, icon = R.drawable.ic_refresh)
        }

        ErrorPage.NOT_FOUND -> StatePage(R.drawable.ic_not_found, stringResource(notFoundTitle ?: R.string.state_404_title), stringResource(notFoundText), modifier, page.tone) {
            onToPrograms?.let { OutlinedPillButton(stringResource(homeLabel), it) }
        }

        ErrorPage.NO_ACCESS -> StatePage(R.drawable.ic_lock, stringResource(noAccessTitle ?: R.string.state_access_title), stringResource(noAccessText), modifier, page.tone) {
            onToPrograms?.let { OutlinedPillButton(stringResource(homeLabel), it) }
        }

        ErrorPage.SESSION -> StatePage(R.drawable.ic_clock, stringResource(R.string.state_session_title), stringResource(R.string.state_session_text), modifier, page.tone) {
            onSignIn?.let { PrimaryButton(stringResource(R.string.login_submit), it) }
        }

        ErrorPage.OUTDATED -> {
            // Der Weg zum Store braucht nichts vom Server: Die App kennt ihr Paket (F-54). Mindestversion und Adresse im 426-Body fehlen noch.
            val store = onUpdate ?: LocalOpenStore.current
            StatePage(R.drawable.ic_download, stringResource(R.string.state_outdated_title), stringResource(R.string.state_outdated_text), modifier, page.tone) {
                store?.let { PrimaryButton(stringResource(R.string.state_outdated_action), it, icon = R.drawable.ic_external) }
            }
        }

        ErrorPage.SECOND_FACTOR -> StatePage(R.drawable.ic_device, stringResource(R.string.state_second_factor_title), stringResource(R.string.state_second_factor_text), modifier, page.tone) {
            // Board AU10: einfach «Zurück»; die Aktion gibt es in der App nicht, der Weg ist der Computer.
            onToPrograms?.let { OutlinedPillButton(stringResource(R.string.back_label_plain), it) }
        }

        ErrorPage.MAINTENANCE -> {
            // Bereich, Ende und Text der Abteilung kommen vom Server (503); die Seite sagt, was geht («lesen») und bis wann.
            val maintenance = LocalMaintenance.current
            val (sentence, args) = remember(maintenance) { maintenanceSentence(maintenanceUntil(maintenance?.end, Instant.now())) }
            val queue = LocalOpenQueue.current
            val lead = maintenanceText?.let { stringResource(it) } ?: stringResource(sentence, *args.toTypedArray())
            val body = listOfNotNull(lead, maintenance?.hint).joinToString("\n\n")
            StatePage(R.drawable.ic_settings, stringResource(maintenanceTitle(maintenance?.area)), body, modifier, page.tone) {
                OutlinedPillButton(retry, onRetry, icon = R.drawable.ic_refresh)
                if (maintenance?.area == MaintenanceArea.CAMP) queue?.let { TextActionButton(stringResource(R.string.state_maint_queue_action), it) }
            }
        }

        ErrorPage.ERROR -> StatePage(R.drawable.ic_warning, stringResource(R.string.state_error_title), stringResource(R.string.state_error_text), modifier, page.tone) {
            PrimaryButton(retry, onRetry, icon = R.drawable.ic_refresh)
            onToPrograms?.let { TextActionButton(stringResource(homeLabel), it) }
        }

        ErrorPage.RATE_LIMITED -> {
            // Die Wartezeit läuft sichtbar ab; bei 0 geht «Nochmals versuchen».
            val left = rememberCountdown(retryAfterSeconds)
            val waiting = retryAfterSeconds != null && left > 0
            StatePage(
                R.drawable.ic_hourglass, stringResource(R.string.state_rate_title),
                if (retryAfterSeconds != null) stringResource(R.string.state_rate_text, countdownText(retryAfterSeconds)) else stringResource(R.string.state_rate_text_plain),
                modifier, page.tone,
            ) {
                if (waiting) PrimaryButton(stringResource(R.string.state_rate_wait, countdownText(left)), onRetry, enabled = false)
                else PrimaryButton(retry, onRetry, icon = R.drawable.ic_refresh)
            }
        }

        ErrorPage.LOCKED -> StatePage(R.drawable.ic_lock, stringResource(R.string.state_locked_title), stringResource(R.string.state_locked_text), modifier, page.tone)
    }
}

/** Leer: sagt, was hier hinkommt, und bietet die erste Aktion an (`actionLabel`), falls es eine gibt. */
@Composable
fun EmptyState(
    @DrawableRes icon: Int,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    StatePage(icon, title, text, modifier) {
        if (actionLabel != null && onAction != null) PrimaryButton(actionLabel, onAction)
    }
}

/**
 * Fehler im Inhalt: ersetzt nur den Abschnitt, der nicht geladen werden konnte; der Rest der Seite bleibt bedienbar. Titel, ein
 * Satz und der Nebenknopf «Nochmals versuchen», verknüpft mit genau dieser Abfrage.
 */
@Composable
fun ErrorInContent(title: String, text: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainerLow, shape)
            .border(1.dp, scheme.outlineVariant, shape)
            .padding(Spacing.s4)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Icon(painterResource(R.drawable.ic_warning), contentDescription = null, tint = scheme.error, modifier = Modifier.size(Metrics.icon.dp()))
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, modifier = Modifier.semantics { heading() })
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        OutlinedPillButton(stringResource(R.string.retry), onRetry, Modifier.padding(top = Spacing.s1))
    }
}

/** Ab so vielen Millisekunden sagt der Screenreader «Wird geladen». */
const val SKELETON_ANNOUNCE_MS = 1_000L

/** Ab so vielen Millisekunden steht unter dem Skelett «Das dauert länger als sonst.». */
const val SKELETON_SLOW_MS = 4_000L

enum class SkeletonPhase { QUIET, ANNOUNCED, SLOW }

/** Was das Skelett nach `elapsedMs` tut: erst still, nach 1 s angesagt, nach 4 s mit dem Satz zur langen Wartezeit. */
fun skeletonPhase(elapsedMs: Long): SkeletonPhase = when {
    elapsedMs >= SKELETON_SLOW_MS -> SkeletonPhase.SLOW
    elapsedMs >= SKELETON_ANNOUNCE_MS -> SkeletonPhase.ANNOUNCED
    else -> SkeletonPhase.QUIET
}

/** Ein Balken des Skeletts: grau, ohne Schimmer und ohne Bewegung. Die Höhe wächst mit der Schrift (14 → 26 dp). */
@Composable
private fun Bar(barWidth: Int, normalHeight: Int, modifier: Modifier = Modifier, round: Boolean = false) {
    val height = Metric(normalHeight.toFloat(), normalHeight * 26f / 14f).dp()
    Box(
        modifier.width(barWidth.dp).height(height)
            .background(MaterialTheme.cevi.skeleton, if (round) Pill else RoundedCornerShape(if (normalHeight >= 26) 10.dp else 8.dp)),
    )
}

/** Gemeinsamer Rahmen der Skelette: für Screenreader verborgen, nach 1 s «Wird geladen», nach 4 s der Satz zur langen Wartezeit. */
@Composable
private fun SkeletonHost(description: String, modifier: Modifier, horizontal: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    val phase by produceState(SkeletonPhase.QUIET) {
        delay(SKELETON_ANNOUNCE_MS)
        value = SkeletonPhase.ANNOUNCED
        delay(SKELETON_SLOW_MS - SKELETON_ANNOUNCE_MS)
        value = SkeletonPhase.SLOW
    }
    Column(
        modifier.fillMaxWidth().padding(horizontal = horizontal).then(
            if (phase != SkeletonPhase.QUIET) {
                Modifier.semantics {
                    contentDescription = description
                    liveRegion = LiveRegionMode.Polite
                }
            } else {
                Modifier.semantics { contentDescription = "" }
            },
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        Box(Modifier.clearAndSetSemantics {}) { content() }
        if (phase == SkeletonPhase.SLOW) {
            Text(
                stringResource(R.string.slow_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.s1),
            )
        }
    }
}

/**
 * Skelett der Programmliste: Datumsspalte mit Linie, Karten. Kopf, Bereichspille und Dock sind beim Laden schon echt; hier steht
 * nur der Inhalt, ohne Schimmer.
 */
@Composable
fun LoadingSkeleton(description: String, modifier: Modifier = Modifier) {
    SkeletonHost(description, modifier, horizontal = Spacing.s5) {
        Column {
            val days = listOf(listOf(0, 1), listOf(2), listOf(3))
            days.forEachIndexed { index, cards ->
                val isLast = index == days.lastIndex
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                    Column(Modifier.width(52.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Bar(22, 10)
                        Spacer(Modifier.height(6.dp))
                        Bar(30, 26)
                        if (!isLast) {
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.width(2.dp).weight(1f).background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(1.dp)))
                        }
                    }
                    Column(Modifier.weight(1f).padding(bottom = if (isLast) 0.dp else 18.dp), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                        cards.forEach { SkeletonCard(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonCard(number: Int) {
    val widths = listOf(listOf(110, 200, 90), listOf(110, 150, 120), listOf(110, 180, 100), listOf(110, 170, 80))[number % 4]
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium).padding(Spacing.s4),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Bar(widths[0], 12)
        Bar(widths[1], 18)
        Bar(widths[2], 12)
    }
}

/** Skelett für Listen aus Karten: `count` Karten mit drei Balken. Angesagt wie bei [LoadingSkeleton]. */
@Composable
fun CardSkeleton(description: String, modifier: Modifier = Modifier, count: Int = 3) {
    SkeletonHost(description, modifier, horizontal = Spacing.s5) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) { repeat(count) { SkeletonCard(it) } }
    }
}

/** Skelett für Zeilenlisten mit Avatar (Teilnehmende, Chatliste): runder Kreis, zwei Balken je Zeile. */
@Composable
fun RowSkeleton(description: String, modifier: Modifier = Modifier, count: Int = 5) {
    SkeletonHost(description, modifier, horizontal = Spacing.s5) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            repeat(count) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(Metrics.avatar.dp()).background(MaterialTheme.cevi.skeleton, Pill))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Bar(160, 18)
                        Bar(110, 12)
                    }
                }
            }
        }
    }
}

/** Skelett für Detailseiten: Titel, Meta und zwei Abschnitte. */
@Composable
fun DetailSkeleton(description: String, modifier: Modifier = Modifier) {
    SkeletonHost(description, modifier, horizontal = Spacing.s5) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s6)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Bar(220, 30)
                Bar(140, 14)
            }
            repeat(2) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Bar(120, 18)
                    SkeletonCard(it)
                }
            }
        }
    }
}

/** Zustand der Farbe für Vorschauen und Tests: der Kreis der Zustandsseite je Ton. */
@Composable
internal fun stateCircleColors(tone: StateTone): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val extra = MaterialTheme.cevi
    return when (tone) {
        StateTone.NEUTRAL -> scheme.surfaceContainerHigh to extra.accent
        StateTone.WARN -> extra.warningContainer to extra.onWarningContainer
        StateTone.ERROR -> scheme.errorContainer to scheme.onErrorContainer
    }
}
