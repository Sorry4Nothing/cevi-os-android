package io.github.sorry4nothing.cevios.auth

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.contacts.PhoneRules
import io.github.sorry4nothing.cevios.termine.GroupsSection
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.Avatar
import io.github.sorry4nothing.cevios.ui.ButtonKind
import io.github.sorry4nothing.cevios.ui.CeviButton
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.ListRow
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.UndoBanner
import io.github.sorry4nothing.cevios.ui.rememberStacked
import io.github.sorry4nothing.cevios.ui.theme.Appearance
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/** Was die Zeilen des Profils zeigen und wohin sie führen; alles, was fehlt, ist eine Zeile, die es nicht gibt. */
class ProfileLinks(
    val onOpenPhone: (() -> Unit)?,
    val requestsOpen: Int,
    val onOpenRequests: () -> Unit,
    /** `null`: Die Person entscheidet nicht über Raumanfragen, die Zeile fehlt. */
    val decisionsOpen: Int?,
    val onOpenDecisions: () -> Unit,
    val appearance: Appearance,
    val onOpenAppearance: () -> Unit,
    val hasCamp: Boolean,
    val onOpenNotifications: () -> Unit,
    val lockAvailable: Boolean,
    val lockEnabled: Boolean,
    val onOpenLockCalendar: () -> Unit,
    val onChangePassword: () -> Unit,
    val onOpenPrivacy: () -> Unit,
    val onOpenSupport: () -> Unit,
    val onOpenDeleteAccount: () -> Unit,
    val onSignOut: () -> Unit,
    val version: String,
)

/**
 * Das Profil (Board PR1): eine Seite mit Abschnitten Person, Meine Gruppen, Kontakt, Anfragen, Einstellungen und Konto und
 * Rechtliches. «Bild entfernen» geht sofort und bietet «Rückgängig» an, «Abmelden» fragt nicht (es geht nichts verloren).
 * `onLeave` läuft, wenn der Bildschirm verschwindet (Hinweise gelten nur für diesen Besuch).
 */
@Composable
fun ProfileScreen(
    profile: Profile,
    phoneProfile: Profile?,
    back: HeaderButton,
    passwordSaved: Boolean,
    form: FormState,
    imageForm: FormState,
    imageRemoved: ImageRemoved?,
    onUndoImage: () -> Unit,
    onCloseImageNotice: () -> Unit,
    onPickImage: (Uri) -> Unit,
    onRemoveImage: () -> Unit,
    links: ProfileLinks,
    onLeave: () -> Unit,
) {
    DisposableEffect(Unit) { onDispose(onLeave) }
    // Die Systemauswahl braucht keine Berechtigung: Die Person wählt, die App bekommt nur dieses eine Bild.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onPickImage) }
    var removing by remember { mutableStateOf(false) }
    val pick = { removing = false; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header(title = stringResource(R.string.profile_title), back = back, focusOnTitle = true)
        Column(Modifier.padding(horizontal = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            if (passwordSaved) {
                NoticeBanner(NoticeKind.INFO, stringResource(R.string.password_saved), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            imageRemoved?.let { removed ->
                if (removed.previous != null) UndoBanner(stringResource(R.string.profile_image_removed), onUndoImage, onCloseImageNotice)
                else ActionBanner(NoticeKind.INFO, stringResource(R.string.profile_image_removed), null, null, onCloseImageNotice)
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                PersonRow(profile)
                ImageButtons(
                    hasImage = profile.imageUrl != null,
                    uploading = imageForm.running && !removing,
                    removing = imageForm.running && removing,
                    onChange = pick,
                    onRemove = { removing = true; onRemoveImage() },
                )
                SlowHint(imageForm.running)
                formErrorText(imageForm)?.let { NoticeBanner(NoticeKind.ERROR, it) }
            }
            GroupsSection(profile)
            links.onOpenPhone?.let { open -> ContactSection(phoneProfile ?: profile, open) }
            RequestsSection(links)
            SettingsSection(links)
            AccountSection(links, signingOut = form.running)
            SlowHint(form.running)
            formErrorText(form)?.let { NoticeBanner(NoticeKind.ERROR, it) }
        }
    }
}

/** Name als Überschrift, darunter Cevi-Name und, bei Eltern, «Elternteil von Lia und Noe». Bei grosser Schrift steht das Bild darüber. */
@Composable
private fun PersonRow(profile: Profile) {
    val and = stringResource(R.string.profile_and)
    val lines = buildList {
        profile.ceviName?.trim()?.takeIf { it.isNotEmpty() }?.let { add(stringResource(R.string.profile_cevi_name, it)) }
        if (profile.children.isNotEmpty()) {
            val names = joinNames(profile.children.map { it.firstName }, and)
            add(if (names.isEmpty()) stringResource(R.string.role_parent) else stringResource(R.string.profile_parent_of, names))
        }
    }
    val texts: @Composable () -> Unit = {
        Text(profile.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    if (rememberStacked()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            Avatar(profile.name, size = 72.dp, imageUrl = profile.imageUrl, initialSize = 28.sp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { texts() }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s4), verticalAlignment = Alignment.CenterVertically) {
            Avatar(profile.name, size = 72.dp, imageUrl = profile.imageUrl, initialSize = 28.sp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { texts() }
        }
    }
}

/** «Profilbild wählen», oder mit Bild «Bild ändern» und «Bild entfernen» (ohne Rückfrage, dafür mit «Rückgängig»). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageButtons(hasImage: Boolean, uploading: Boolean, removing: Boolean, onChange: () -> Unit, onRemove: () -> Unit) {
    val saving = stringResource(R.string.profile_image_saving)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        CeviButton(
            ButtonKind.SECONDARY,
            stringResource(if (hasImage) R.string.profile_image_change else R.string.profile_image_choose),
            onChange,
            icon = R.drawable.ic_camera,
            enabled = !removing,
            loading = uploading,
            loadingText = saving,
        )
        if (hasImage) {
            CeviButton(ButtonKind.TEXT, stringResource(R.string.profile_image_remove), onRemove, enabled = !uploading, loading = removing)
        }
    }
}

/** «Kontakt»: die Telefonnummer, nur für die Stufenleitung. Der Satz sagt ehrlich, wer sie sieht (F-51). */
@Composable
private fun ContactSection(profile: Profile, onOpen: () -> Unit) {
    val stages = PhoneRules.visibleStageNames(profile)
    val sub = profile.phone?.takeIf { it.isNotBlank() }?.let { number ->
        val who = if (stages.isEmpty()) stringResource(R.string.phone_visible_to_own) else stringResource(R.string.phone_visible_to, joinNames(stages, stringResource(R.string.profile_and)))
        stringResource(R.string.profile_phone_sub, number, who)
    } ?: stringResource(R.string.profile_phone_none)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        SectionTitle(R.string.profile_section_contact)
        ListGroup { ListRow(R.drawable.ic_phone, stringResource(R.string.phone_title), subtitle = sub, onClick = onOpen, chevron = true) }
    }
}

@Composable
private fun RequestsSection(links: ProfileLinks) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        SectionTitle(R.string.profile_section_requests)
        ListGroup {
            ListRow(
                R.drawable.ic_inbox, stringResource(R.string.requests_row),
                subtitle = if (links.requestsOpen > 0) stringResource(R.string.profile_requests_sub_open, links.requestsOpen) else stringResource(R.string.profile_requests_sub),
                onClick = links.onOpenRequests, chevron = true,
            )
            // Zuständig ist, wem `GET /ich` es sagt (auch bei leerer Liste); sonst fehlt die Zeile.
            links.decisionsOpen?.let { count ->
                ListDivider()
                ListRow(
                    R.drawable.ic_door, stringResource(R.string.decide_row),
                    subtitle = if (count > 0) stringResource(R.string.decide_row_count, count) else null,
                    onClick = links.onOpenDecisions, chevron = true,
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(links: ProfileLinks) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        SectionTitle(R.string.profile_section_settings)
        ListGroup {
            ListRow(R.drawable.ic_moon, stringResource(R.string.profile_appearance), subtitle = stringResource(appearanceText(links.appearance)), onClick = links.onOpenAppearance, chevron = true)
            ListDivider()
            ListRow(R.drawable.ic_bell, stringResource(R.string.profile_notifications), subtitle = stringResource(notificationsSummary(links.hasCamp)), onClick = links.onOpenNotifications, chevron = true)
            ListDivider()
            // Ohne starke Biometrie gibt es nichts zu entsperren: Dann heisst die Zeile nur «Kalender-Link».
            ListRow(
                R.drawable.ic_lock,
                stringResource(if (links.lockAvailable) R.string.profile_lock_calendar else R.string.profile_calendar_only),
                subtitle = if (links.lockAvailable) stringResource(if (links.lockEnabled) R.string.profile_lock_on else R.string.profile_lock_off) else null,
                onClick = links.onOpenLockCalendar, chevron = true,
            )
        }
    }
}

@Composable
private fun AccountSection(links: ProfileLinks, signingOut: Boolean) {
    val open = stringResource(R.string.profile_privacy_open)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        SectionTitle(R.string.profile_section_account_legal)
        ListGroup {
            ListRow(R.drawable.ic_key, stringResource(R.string.profile_change_password), onClick = links.onChangePassword, chevron = true)
            ListDivider()
            ListRow(R.drawable.ic_shield, stringResource(R.string.profile_privacy), onClick = links.onOpenPrivacy, clickLabel = open, chevron = true)
            ListDivider()
            ListRow(R.drawable.ic_question, stringResource(R.string.profile_support), onClick = links.onOpenSupport, clickLabel = open, chevron = true)
            ListDivider()
            ListRow(R.drawable.ic_info, stringResource(R.string.profile_delete_account), onClick = links.onOpenDeleteAccount, clickLabel = open, chevron = true)
            ListDivider()
            // Abmelden ohne Rückfrage (F-15): Es geht nichts verloren, die Person meldet sich wieder an. Immer zuletzt.
            ListRow(
                R.drawable.ic_logout, stringResource(R.string.profile_sign_out),
                subtitle = stringResource(R.string.profile_version, links.version),
                onClick = links.onSignOut, loading = signingOut, danger = true,
            )
        }
    }
}
