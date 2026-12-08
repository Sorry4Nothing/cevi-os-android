package io.github.sorry4nothing.cevios.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.ui.Avatar
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.ListRow
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.rememberStacked
import io.github.sorry4nothing.cevios.ui.theme.Appearance
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/** Was die Zeilen des Profils im Konto eines Kindes tun. Mehr gibt es dort nicht: kein Bild, keine Anfragen, keine Telefonnummer. */
class ChildProfileLinks(
    val appearance: Appearance,
    val onOpenAppearance: () -> Unit,
    val onOpenPrivacy: () -> Unit,
    val onOpenSupport: () -> Unit,
    val onSignOut: () -> Unit,
    val version: String,
)

/** Der Name der Stufe des Kindes, sonst leer. */
fun childStageName(profile: Profile): String? =
    profile.ageGroups.firstOrNull { it.id == profile.child?.ageGroupId }?.name ?: profile.ageGroups.firstOrNull()?.name

/** PR1-K: Name und Stufe, Darstellung, Rechtliches, Abmelden und ein Satz dazu, wer Fragen zum Konto beantwortet. */
@Composable
fun ChildProfileScreen(profile: Profile, back: HeaderButton, form: FormState, links: ChildProfileLinks) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header(title = stringResource(R.string.profile_title), back = back, focusOnTitle = true)
        Column(Modifier.padding(horizontal = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            val stage = childStageName(profile)
            val texts: @Composable () -> Unit = {
                Text(profile.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                stage?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            if (rememberStacked()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                    Avatar(profile.name, size = 72.dp, imageUrl = null, initialSize = 28.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { texts() }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s4), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(profile.name, size = 72.dp, imageUrl = null, initialSize = 28.sp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { texts() }
                }
            }
            val open = stringResource(R.string.profile_privacy_open)
            ListGroup {
                ListRow(R.drawable.ic_moon, stringResource(R.string.profile_appearance), subtitle = stringResource(appearanceText(links.appearance)), onClick = links.onOpenAppearance, chevron = true)
                ListDivider()
                ListRow(R.drawable.ic_shield, stringResource(R.string.profile_privacy), onClick = links.onOpenPrivacy, clickLabel = open, chevron = true)
                ListDivider()
                ListRow(R.drawable.ic_question, stringResource(R.string.profile_support), onClick = links.onOpenSupport, clickLabel = open, chevron = true)
                ListDivider()
                // Abmelden ohne Rückfrage wie im Profil der Erwachsenen (F-15).
                ListRow(
                    R.drawable.ic_logout, stringResource(R.string.profile_sign_out),
                    subtitle = stringResource(R.string.profile_version, links.version),
                    onClick = links.onSignOut, loading = form.running, danger = true,
                )
            }
            SlowHint(form.running)
            formErrorText(form)?.let { NoticeBanner(NoticeKind.ERROR, it) }
            Text(stringResource(R.string.child_profile_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
