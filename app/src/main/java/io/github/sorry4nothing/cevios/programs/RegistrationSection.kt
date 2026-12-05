package io.github.sorry4nothing.cevios.programs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.ui.RsvpCard
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.Spinner
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * Ja/Nein für die eigenen Kinder und, falls vorhanden, für die eigene Anmeldung als Leitung.
 * Die Pillen erscheinen nur, solange die API `attendanceOpen` meldet; sonst steht nur der Stand da.
 */
@Composable
fun RegistrationSection(
    program: Program,
    rsvp: RsvpState,
    account: Profile,
    onChild: (childId: String, attending: Boolean) -> Unit,
    onLeader: (attending: Boolean) -> Unit,
) {
    val leader = program.ownRegistration
    if (program.children.isEmpty() && leader == null) return

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        Text(
            stringResource(if (program.children.isEmpty()) R.string.section_leader_registration else R.string.section_children),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 6.dp).semantics { heading() },
        )
        program.children.forEach { child ->
            RsvpCard(
                name = child.firstName,
                question = stringResource(R.string.rsvp_question, child.firstName),
                answer = child.status,
                isOpen = program.attendanceOpen,
                locked = rsvp.running,
                pendingAnswer = rsvp.pendingAttending.takeIf { rsvp.pendingKey == child.id },
                sentAt = rsvp.sentAt[child.id],
                closedReason = stringResource(R.string.registration_closed),
                onAnswer = { onChild(child.id, it) },
            )
        }
        if (leader != null) {
            RsvpCard(
                name = stringResource(R.string.message_you),
                question = stringResource(R.string.rsvp_question_self),
                answer = leader.takeIf { it == "ja" || it == "nein" },
                isOpen = program.attendanceOpen,
                locked = rsvp.running,
                pendingAnswer = rsvp.pendingAttending.takeIf { rsvp.pendingKey == LEADER_KEY },
                sentAt = rsvp.sentAt[LEADER_KEY],
                closedReason = stringResource(R.string.registration_closed),
                onAnswer = onLeader,
                avatarName = account.name,
                avatarUrl = account.imageUrl,
            )
        }

        SlowHint(rsvp.running)
        rsvp.error?.let { NoticeBanner(NoticeKind.ERROR, stringResource(it.text)) }
    }
}
