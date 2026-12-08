package io.github.sorry4nothing.cevios.termine

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.ButtonKind
import io.github.sorry4nothing.cevios.ui.CeviButton
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ConfirmDialog
import io.github.sorry4nothing.cevios.ui.ErrorInContent
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.Spinner
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/** Eine Gruppe der Person mit ihrem Typ als Wort («Stufe Wölfe»); `stageId` nur bei einer Stufe, für das Logo. */
data class GroupLabel(val type: Int, val name: String, val stageId: String? = null)

/**
 * Die Gruppen der Person, wie `GET /api/v1/ich` sie nennt: ihre Stufen (aus Rollen und Kindern), ihre Funktion in der Stufe und ihre
 * Gruppen vom Typ Team und Lager (`tags`, nach Name; eine unbekannte Art lässt die App weg, ohne Typ-Wort wäre der Chip nicht lesbar).
 */
fun groupLabels(profile: Profile, leadershipName: String, groupLeaderName: String, leaderName: String): List<GroupLabel> = buildList {
    profile.ageGroups.forEach { add(GroupLabel(R.string.group_type_stufe, it.name, it.id)) }
    if (profile.departmentLead) add(GroupLabel(R.string.group_type_funktion, leadershipName))
    if (profile.roles.any { it.type == "stufenleitung" }) add(GroupLabel(R.string.group_type_funktion, groupLeaderName))
    else if (profile.roles.any { it.type == "leitung" }) add(GroupLabel(R.string.group_type_funktion, leaderName))
    profile.tags.forEach { tag -> tagTypeName(tag.kind)?.let { add(GroupLabel(it, tag.name)) } }
}

/** Das Typ-Wort einer eigenen Gruppe: `team` oder `lager`, sonst `null`. */
private fun tagTypeName(kind: String): Int? = when (kind) {
    "team" -> R.string.group_type_team
    "lager" -> R.string.group_type_lager
    else -> null
}

/**
 * «Meine Gruppen» (Board PR1): Stufen mit Logo, die Funktion und «Team …» als Wort, ein Lager mit Zelt-Symbol. Das Typ-Wort steht im
 * Satz für den Screenreader («Lager Sommerlager»), auch wo es sichtbar nur das Symbol ist. Ohne Gruppe steht ein Satz.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupsSection(profile: Profile) {
    val groups = groupLabels(
        profile, stringResource(R.string.role_function_department_lead), stringResource(R.string.role_function_leader), stringResource(R.string.role_function_leading),
    )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        SectionTitle(R.string.profile_groups_title)
        if (groups.isEmpty()) {
            Text(stringResource(R.string.profile_groups_none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Column
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            groups.forEach { group ->
                val spoken = stringResource(R.string.group_chip, stringResource(group.type), group.name)
                val (kind, text) = when (group.type) {
                    R.string.group_type_team -> ChipKind.AGE_GROUP to spoken
                    R.string.group_type_lager -> ChipKind.PRACTICE to group.name
                    else -> ChipKind.AGE_GROUP to group.name
                }
                StatusChip(kind, text, Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }, stageId = group.stageId)
            }
        }
        Text(stringResource(R.string.profile_groups_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Was die Person mit dem Link gerade tun will; «Neu erzeugen» und «Widerrufen» fragen vorher (F-15). */
private enum class LinkAction { CREATE, RENEW, REVOKE }

/**
 * «Mein Kalender-Link» (Board PR1c). Den Klartext gibt es nur direkt nach dem Erzeugen: Dann steht «Link kopieren» da. Danach nennt
 * der Abschnitt nur noch die Endung. «Link neu erzeugen» und «Link widerrufen» fragen vorher, denn der alte Link hört sofort auf und
 * Kalender-Apps, die ihn abonniert haben, bekommen nichts mehr. Kopiert wird über die Zwischenablage mit dem Vermerk «vertraulich».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarLinkSection(
    status: ApiResult<CalendarLinkStatus>?,
    hasFresh: Boolean,
    busy: CalendarLinkViewModel.Busy,
    url: () -> String?,
    onCreate: () -> Unit,
    onRevoke: () -> Unit,
    onReload: () -> Unit,
    onDismissError: () -> Unit,
) {
    val context = LocalContext.current
    val clipboardLabel = stringResource(R.string.cal_link_clipboard_label)
    var copied by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf<LinkAction?>(null) }
    // Was zuletzt lief: «Nochmals versuchen» wiederholt genau das, nicht etwas anderes (und ohne zweite Rückfrage).
    var last by remember { mutableStateOf(LinkAction.CREATE) }
    val run: (LinkAction) -> Unit = { action ->
        last = action
        if (action == LinkAction.REVOKE) onRevoke() else onCreate()
    }
    LaunchedEffect(hasFresh) { if (!hasFresh) copied = false }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        SectionTitle(R.string.cal_link_title)
        CeviCard {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                when (status) {
                    null -> Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.CenterVertically) {
                        Spinner(size = 20.dp, color = MaterialTheme.cevi.accent)
                        Text(stringResource(R.string.cal_link_loading), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    }
                    is ApiResult.Failure -> ErrorInContent(stringResource(R.string.cal_link_failed_title), stringResource(status.error.text), onReload)
                    is ApiResult.Ok -> {
                        val link = status.value
                        when {
                            hasFresh -> NoticeBanner(NoticeKind.SUCCESS, stringResource(R.string.cal_link_fresh))
                            link.active -> Text(stringResource(R.string.cal_link_active, link.ending.orEmpty()), style = MaterialTheme.typography.bodyMedium)
                            else -> Text(stringResource(R.string.cal_link_none), style = MaterialTheme.typography.bodyMedium)
                        }
                        if (copied) ActionBanner(NoticeKind.SUCCESS, stringResource(R.string.cal_link_copied), null, null, { copied = false })
                        val loadingText = stringResource(R.string.cal_link_saving)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                            if (hasFresh) {
                                // Direkt nach dem Erzeugen gibt es nur das Kopieren (Board PR1c): Der Klartext zeigt sich einmal.
                                CeviButton(
                                    ButtonKind.PRIMARY, stringResource(R.string.cal_link_copy),
                                    { url()?.let { copySecret(context, clipboardLabel, it); copied = true } },
                                    icon = R.drawable.ic_copy,
                                )
                            } else if (link.active) {
                                CeviButton(
                                    ButtonKind.SECONDARY, stringResource(R.string.cal_link_renew), { asking = LinkAction.RENEW },
                                    icon = R.drawable.ic_refresh, enabled = !busy.running, loading = busy.running && last == LinkAction.RENEW, loadingText = loadingText,
                                )
                                CeviButton(
                                    ButtonKind.TEXT, stringResource(R.string.cal_link_revoke), { asking = LinkAction.REVOKE },
                                    enabled = !busy.running, loading = busy.running && last == LinkAction.REVOKE,
                                )
                            } else {
                                CeviButton(
                                    ButtonKind.SECONDARY, stringResource(R.string.cal_link_create), { run(LinkAction.CREATE) },
                                    enabled = !busy.running, loading = busy.running && last == LinkAction.CREATE, loadingText = loadingText,
                                )
                            }
                        }
                        SlowHint(busy.running)
                        busy.error?.let { ActionBanner(NoticeKind.ERROR, stringResource(R.string.cal_link_failed), stringResource(R.string.retry), { run(last) }, onDismissError) }
                    }
                }
            }
        }
    }
    when (asking) {
        LinkAction.RENEW -> ConfirmDialog(
            stringResource(R.string.cal_link_renew_title), stringResource(R.string.cal_link_renew_text), stringResource(R.string.cal_link_renew_confirm),
            onConfirm = { asking = null; run(LinkAction.RENEW) }, onDismiss = { asking = null },
        )
        LinkAction.REVOKE -> ConfirmDialog(
            stringResource(R.string.cal_link_revoke_title), stringResource(R.string.cal_link_revoke_text), stringResource(R.string.cal_link_revoke_confirm),
            onConfirm = { asking = null; run(LinkAction.REVOKE) }, onDismiss = { asking = null }, destructive = true,
        )
        else -> Unit
    }
}

/** Legt einen geheimen Wert in die Zwischenablage und vermerkt ihn als vertraulich (das System zeigt ihn dann nicht in der Vorschau). */
fun copySecret(context: Context, label: String, text: String) {
    val clip = ClipData.newPlainText(label, text)
    clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}
