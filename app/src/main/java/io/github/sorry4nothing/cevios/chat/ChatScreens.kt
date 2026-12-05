package io.github.sorry4nothing.cevios.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.programs.SWISS_ZONE
import io.github.sorry4nothing.cevios.programs.dayAndMonth
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.Avatar
import io.github.sorry4nothing.cevios.ui.BubbleState
import io.github.sorry4nothing.cevios.ui.CeviSheet
import io.github.sorry4nothing.cevios.ui.ChatBubble
import io.github.sorry4nothing.cevios.ui.CountBadge
import io.github.sorry4nothing.cevios.ui.DashedButton
import io.github.sorry4nothing.cevios.ui.DaySeparator
import io.github.sorry4nothing.cevios.ui.EmptyState
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.FieldMessage
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.InitialText
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.ListRow
import io.github.sorry4nothing.cevios.ui.Loading
import io.github.sorry4nothing.cevios.ui.MaybeSentBanner
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.ReselectToTop
import io.github.sorry4nothing.cevios.ui.RowSkeleton
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SendButton
import io.github.sorry4nothing.cevios.ui.StageLogo
import io.github.sorry4nothing.cevios.ui.StandBar
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.chatCounter
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.pressedOverlay
import io.github.sorry4nothing.cevios.ui.scaledWithFont
import io.github.sorry4nothing.cevios.ui.standTime
import io.github.sorry4nothing.cevios.child.ChildRules
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val MAX_CHARS = 2000
private const val MAX_INPUT_LINES = 5
private const val PREVIEW_LINES = 2
private val PREVIEW_DATE = DateTimeFormatter.ofPattern("d.M.")

/** CH1: Gruppen oben, Einzelchats darunter. Ohne Netz bleibt die Liste mit der Stand-Leiste stehen, statt einer Fehlerseite zu weichen. */
@Composable
fun ChatListScreen(
    state: ApiResult<ChatList>?,
    profile: Profile?,
    stale: Long?,
    action: ActionState,
    onOpen: (String) -> Unit,
    onDirectChat: (ageGroupId: String) -> Unit,
    onDismissAction: () -> Unit,
    onRetry: () -> Unit,
    /** Im Lager ist die Chatliste eine Seite mit Zurück (kein Reiter im Dock). */
    back: HeaderButton? = null,
) {
    Column(Modifier.fillMaxSize()) {
        Header(title = stringResource(R.string.chat_title), back = back, focusOnTitle = true)
        when (state) {
            null -> RowSkeleton(stringResource(R.string.chat_loading))
            is ApiResult.Failure -> ErrorState(state.error, onRetry)
            is ApiResult.Ok -> {
                val sections = chatListSections(state.value.chats, profile)
                val startable = ChatRules.ageGroupsForDirectChat(profile, state.value.chats)
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                    stale?.let { StandBar(stringResource(R.string.stand_offline_at, standTime(it)), R.drawable.ic_cloud_off, Modifier.padding(horizontal = Spacing.s5)) }
                    action.error?.let {
                        ActionBanner(NoticeKind.ERROR, stringResource(it.text), null, null, onDismissAction, Modifier.padding(horizontal = Spacing.s5))
                    }
                    if (sections.isEmpty && startable.isEmpty()) {
                        ChatListEmpty(profile, onRetry)
                    } else {
                        ChatSections(sections, startable, profile, action.running, onOpen, onDirectChat, Modifier.weight(1f), child = profile?.isChild == true)
                    }
                }
            }
        }
    }
}

/** Leer: Eltern lesen, was hier hinkommt; wer keine Kinder hat, hört das allgemeine «Du bist in keinem Chat». */
@Composable
private fun ChatListEmpty(profile: Profile?, onRetry: () -> Unit) {
    // Im Konto eines Kindes gibt es nur den Gruppenchat; die Sätze für Eltern gelten dort nicht.
    val parent = profile?.children?.isNotEmpty() == true && !profile.isChild
    EmptyState(
        R.drawable.ic_chat,
        stringResource(if (parent) R.string.chat_empty_parent_title else R.string.chat_empty),
        stringResource(if (parent) R.string.chat_empty_parent_text else R.string.chat_empty_text),
        actionLabel = stringResource(R.string.refresh),
        onAction = onRetry,
    )
}

/** Gruppenchats und Einzelchats in eigenen Abschnitten; ein Abschnitt ohne Einträge fällt weg. */
@Composable
private fun ChatSections(
    sections: ChatListSections,
    startable: List<ProfileAgeGroup>,
    profile: Profile?,
    actionRunning: Boolean,
    onOpen: (String) -> Unit,
    onDirectChat: (ageGroupId: String) -> Unit,
    modifier: Modifier = Modifier,
    child: Boolean = false,
) {
    // Welche Stufe gerade einen Einzelchat startet: nur dieser Knopf zeigt den Ladekreis, die anderen sind gesperrt.
    var starting by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    ReselectToTop(listState)
    LazyColumn(
        modifier,
        state = listState,
        contentPadding = PaddingValues(start = Spacing.s5, end = Spacing.s5, bottom = Spacing.s4),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        if (sections.groups.isNotEmpty()) {
            item(key = "title-groups") { SectionTitle(if (child) R.string.child_chat_section else R.string.chat_section_groups) }
            item(key = "groups") { ChatGroupList(sections.groups, profile, onOpen) }
        }
        if (sections.withParents.isNotEmpty()) {
            item(key = "title-parents") { SectionTitle(R.string.chat_section_parents) }
            item(key = "parents") { ChatGroupList(sections.withParents, profile, onOpen) }
        }
        if (sections.withLeaders.isNotEmpty() || startable.isNotEmpty()) {
            item(key = "title-leaders") { SectionTitle(R.string.chat_section_group_leaders) }
            if (sections.withLeaders.isNotEmpty()) item(key = "leaders") { ChatGroupList(sections.withLeaders, profile, onOpen) }
            // Der Einstieg steht im Abschnitt, in den der neue Chat kommt.
            items(startable, key = { "start-" + it.id }) { ageGroup ->
                DashedButton(
                    stringResource(R.string.direct_chat_start, ageGroup.name),
                    onClick = { starting = ageGroup.id; onDirectChat(ageGroup.id) },
                    modifier = Modifier.fillMaxWidth(),
                    icon = R.drawable.ic_plus,
                    enabled = !actionRunning || starting == ageGroup.id,
                    loading = actionRunning && starting == ageGroup.id,
                )
            }
        }
    }
}

@Composable
private fun ChatGroupList(chats: List<Chat>, profile: Profile?, onOpen: (String) -> Unit) {
    ListGroup {
        chats.forEachIndexed { index, chat ->
            if (index > 0) ListDivider()
            ChatRow(chat, profile, onOpen)
        }
    }
}

/**
 * Eine Zeile der Chatliste: Logo oder Avatar, Titel, bei Einzelchats eine Zeile zum Gegenüber, Vorschau der letzten Nachricht, Zeit und
 * Zähler. TalkBack liest die Zeile als einen Satz mit der Zahl der Ungelesenen; der rote Zähler selbst ist stumm.
 */
@Composable
private fun ChatRow(chat: Chat, profile: Profile?, onOpen: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val heading = chatHeading(chat, profile)
    val title = when (heading) {
        is ChatHeading.Group -> heading.stage
        is ChatHeading.WithLeaders -> stringResource(R.string.chat_leaders_title, heading.stage)
        is ChatHeading.WithParent -> heading.parent
        null -> stringResource(R.string.chat_title)
    }
    val detail = when (heading) {
        is ChatHeading.WithLeaders -> heading.leaders.joinToString(", ").takeIf { it.isNotEmpty() }
        is ChatHeading.WithParent -> parentLine(heading)
        else -> null
    }
    val preview = chat.lastMessage?.let { last ->
        if (last.own) stringResource(R.string.chat_preview_own, last.text) else stringResource(R.string.chat_preview_other, last.author.displayName, last.text)
    }
    val unread = if (chat.unread > 0) pluralStringResource(R.plurals.unread_messages, chat.unread, chat.unread) else null
    val spokenTitle = if (chat.isGroup) stringResource(R.string.chat_group, title) else title
    val spoken = listOfNotNull(spokenTitle, detail, unread, preview).joinToString(", ")
    val source = remember { MutableInteractionSource() }
    val time = chat.lastMessage?.let { previewTimeText(it.createdAt) }.orEmpty()
    val badge = unreadBadgeText(chat.unread)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .focusRing(RectangleShape)
            .pressedOverlay(source, RectangleShape)
            .clickable(interactionSource = source, indication = null, onClickLabel = stringResource(R.string.chat_open), role = Role.Button) { onOpen(chat.id) }
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (heading) {
            is ChatHeading.Group -> StageLogo(chat.ageGroup.id, size = scaledWithFont(56.dp))
            is ChatHeading.WithParent -> Avatar(heading.parent, size = 48.dp, imageUrl = chat.parent?.imageUrl)
            else -> LeadersAvatar()
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) }
            preview?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = PREVIEW_LINES, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
        if (badge != null || time.isNotEmpty()) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                if (time.isNotEmpty()) Text(time, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = scheme.onSurfaceVariant)
                badge?.let { CountBadge(it) }
            }
        }
    }
}

/** «Elternteil von Lia» (F-50); ohne Vornamen von der API nur «Elternteil» mit der Stufe. */
@Composable
private fun parentLine(heading: ChatHeading.WithParent): String =
    if (heading.childNames.isNotEmpty()) stringResource(R.string.chat_parent_of, joinNames(heading.childNames, stringResource(R.string.chat_and)))
    else stringResource(R.string.chat_parent_plain_stage, heading.stage)

/** Uhrzeit, wenn die Nachricht von heute ist, sonst «Gestern» oder das Datum (Schweizer Zeit). */
@Composable
private fun previewTimeText(createdAt: String): String {
    val day = dayOf(createdAt) ?: return ""
    return when (val label = dayLabel(day, LocalDate.now(SWISS_ZONE))) {
        DayLabel.Today -> timeOf(createdAt)
        DayLabel.Yesterday -> stringResource(R.string.day_yesterday)
        is DayLabel.On -> PREVIEW_DATE.format(label.date)
    }
}

/** Einzelchat mit der Stufenleitung: «SL» auf `secondaryContainer`. Dekorativ, der Name steht daneben. */
@Composable
private fun LeadersAvatar() {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.size(scaledWithFont(48.dp)).background(scheme.secondaryContainer, Pill), contentAlignment = Alignment.Center) {
        InitialText(stringResource(R.string.avatar_group_leaders), MaterialTheme.typography.labelLarge.fontSize, scheme.onSecondaryContainer)
    }
}

/**
 * CH2: das Gespräch. Der Verlauf steht neueste unten; eigene Nachrichten, die noch nicht beim Server sind, stehen als Blasen darin
 * («Wird gesendet …», «Nicht gesendet» mit «Nochmals senden»). Ohne Netz bleibt der Verlauf stehen, mit der Stand-Leiste darüber (F-28).
 */
@Composable
fun ChatConversationScreen(
    chat: Chat?,
    profile: Profile?,
    state: ApiResult<Conversation>?,
    stale: Long?,
    outbox: Outbox,
    loadingOlder: Boolean,
    olderError: ApiError?,
    send: SendState,
    action: ActionState,
    draft: String,
    onDraft: (String) -> Unit,
    onSend: (text: String, onOutcome: (SendOutcome) -> Unit) -> Unit,
    onRetryMessage: (String) -> Unit,
    onDiscard: (String) -> Unit,
    onOlder: () -> Unit,
    onDismissOlder: () -> Unit,
    onDirectChat: (ageGroupId: String, parentUserId: String) -> Unit,
    onReloadHistory: () -> Unit,
    onDismissSend: () -> Unit,
    onDismissAction: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    // Safe-Drawing-Padding enthält die Tastatur: Die Eingabe bleibt sichtbar.
    // In einem niedrigen Fenster (Querformat) mit offener Tastatur bliebe für den grossen Kopf alles, für die Eingabe nichts:
    // Dort entfällt der Kopf, bis die Tastatur zu ist.
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val compact = keyboardOpen && windowHeight < COMPACT_HEIGHT
    val heading = chatHeading(chat, profile)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        // Alles ausser Eingabe: Die Eingabe wird zuerst gemessen und behält immer ihren Platz.
        Column(Modifier.weight(1f)) {
            if (!compact) {
                Header(
                    title = conversationTitle(heading),
                    subtitle = conversationSubtitle(heading),
                    back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_chat), onBack),
                    titleStyle = MaterialTheme.typography.headlineMedium,
                    focusOnTitle = true,
                )
            }
            // Im Einzelchat lesen alle Stufenleitungen der Stufe mit; das steht fest über dem Verlauf und scrollt nicht weg.
            if (chat != null && !chat.isGroup && chat.groupLeaders.isNotEmpty() && !compact) {
                val leader = directRole(chat, profile) == DirectRole.LEADER
                NoticeBanner(
                    NoticeKind.INFO,
                    stringResource(
                        if (leader) R.string.chat_read_along_leader else R.string.chat_read_along_parent,
                        chat.ageGroup.name,
                        joinNames(chat.groupLeaders.map { it.displayName }, stringResource(R.string.chat_and)),
                    ),
                    Modifier.padding(horizontal = Spacing.s5, vertical = Spacing.s1),
                )
            }
            if (stale != null && state is ApiResult.Ok) {
                StandBar(stringResource(R.string.stand_offline_at, standTime(stale)), R.drawable.ic_cloud_off, Modifier.padding(horizontal = Spacing.s5, vertical = Spacing.s1))
            }
            Column(Modifier.weight(1f)) {
                when (state) {
                    null -> Loading()
                    is ApiResult.Failure -> ErrorState(
                        state.error, onRetry, onToPrograms = onBack, homeLabel = R.string.chat_back_to_list,
                        notFoundTitle = R.string.state_chat_not_found_title, notFoundText = R.string.state_chat_not_found_text,
                    )
                    is ApiResult.Ok -> Messages(state.value, outbox, chat, heading, profile, loadingOlder, onOlder, onDirectChat, onRetryMessage, onDiscard)
                }
            }
        }
        if (olderError != null || action.error != null || action.running || send.error != null || send.maybeSent) {
            Column(Modifier.padding(horizontal = Spacing.s5, vertical = Spacing.s1), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                olderError?.let { ActionBanner(NoticeKind.ERROR, stringResource(it.text), null, null, onDismissOlder) }
                ActionNotice(action, onDismissAction)
                SendNotice(send, onReloadHistory, onDismissSend)
            }
        }
        // «lesen» im Konto eines Kindes (CH6): statt des Eingabefelds ein Satz.
        if (profile?.child?.chat?.let { !ChildRules.mayWrite(it) } == true) ReadOnlyNote() else MessageInput(send, draft, onDraft, onSend)
    }
}

/** CH6: Das Konto darf im Chat nur mitlesen; der Satz steht dort, wo sonst das Eingabefeld ist. */
@Composable
private fun ReadOnlyNote() {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(scheme.surfaceContainer)) {
        HorizontalDivider(color = scheme.outlineVariant)
        Text(
            stringResource(R.string.child_chat_read_only),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.s5, vertical = Spacing.s4),
        )
    }
}

@Composable
private fun conversationTitle(heading: ChatHeading?): String = when (heading) {
    is ChatHeading.Group -> heading.stage
    is ChatHeading.WithLeaders -> stringResource(R.string.chat_leaders_title, heading.stage)
    is ChatHeading.WithParent -> heading.parent
    null -> stringResource(R.string.chat_title)
}

/** Gruppenchat: «Gruppenchat»; Einzelchat als Elternteil: «Einzelchat»; als Stufenleitung: «Elternteil von Lia, Wölfe». */
@Composable
private fun conversationSubtitle(heading: ChatHeading?): String? = when (heading) {
    is ChatHeading.Group -> stringResource(R.string.chat_subtitle_group)
    is ChatHeading.WithLeaders -> stringResource(R.string.chat_subtitle_direct)
    is ChatHeading.WithParent ->
        if (heading.childNames.isNotEmpty()) {
            stringResource(R.string.chat_parent_of_stage, joinNames(heading.childNames, stringResource(R.string.chat_and)), heading.stage)
        } else {
            stringResource(R.string.chat_parent_plain_stage, heading.stage)
        }
    null -> null
}

/**
 * Sagt neue Nachrichten anderer gesammelt an («2 neue Nachrichten»), ohne eine laufende Ansage abzubrechen. Es gibt dafür
 * eine winzige, unsichtbare Fläche mit Live-Region; der Text steht kurz da und wird dann geleert, damit dieselbe Ansage
 * beim nächsten Mal wieder gesprochen wird.
 */
@Composable
private fun NewMessagesAnnouncer(conversation: Conversation) {
    var known by remember { mutableStateOf<String?>(null) }
    var count by remember { mutableIntStateOf(0) }
    val newest = conversation.messages.firstOrNull()?.id
    LaunchedEffect(newest) {
        val added = conversation.newFromOthers(known)
        known = newest
        if (added > 0) {
            count = added
            delay(ANNOUNCEMENT_MS)
            count = 0
        }
    }
    val text = if (count > 0) pluralStringResource(R.plurals.new_messages, count, count) else ""
    Box(Modifier.size(1.dp).semantics { liveRegion = LiveRegionMode.Polite; contentDescription = text })
}

private const val ANNOUNCEMENT_MS = 3_000L

/** Fenster, die niedriger sind (Querformat eines Telefons), zeigen mit offener Tastatur den Kopf nicht. */
private val COMPACT_HEIGHT = 500.dp

/** Was ein Tipp auf eine Blase öffnet (CH3): das Blatt zu einer Nachricht oder zu einer, die nicht gesendet ist. */
private sealed interface SheetTarget {
    data class Sent(val message: ChatMessage) : SheetTarget

    data class NotSent(val pending: PendingMessage) : SheetTarget
}

@Composable
private fun Messages(
    conversation: Conversation,
    outbox: Outbox,
    chat: Chat?,
    heading: ChatHeading?,
    profile: Profile?,
    loadingOlder: Boolean,
    onOlder: () -> Unit,
    onDirectChat: (ageGroupId: String, parentUserId: String) -> Unit,
    onRetryMessage: (String) -> Unit,
    onDiscard: (String) -> Unit,
) {
    if (conversation.messages.isEmpty() && outbox.isEmpty) {
        EmptyConversation(heading)
        return
    }
    var selected by remember { mutableStateOf<SheetTarget?>(null) }
    val items = remember(conversation.messages, outbox) { conversationItems(conversation.messages, outbox) }
    val today = LocalDate.now(SWISS_ZONE)

    val context = LocalContext.current
    fun perform(message: ChatMessage, action: MessageAction) {
        when (action) {
            MessageAction.OPEN_DIRECT_CHAT -> chat?.let { onDirectChat(it.ageGroup.id, message.author.id) }
            MessageAction.COPY -> message.text?.let { copyToClipboard(context, it) }
        }
    }

    // Eine eben gesendete Nachricht soll sichtbar sein, auch wenn man weiter oben gelesen hat.
    val listState = rememberLazyListState()
    val newestOwnId = conversation.messages.firstOrNull()?.takeIf { it.own }?.id
    LaunchedEffect(newestOwnId, outbox.messages.size) { if (newestOwnId != null || !outbox.isEmpty) listState.scrollToItem(0) }

    Box(Modifier.fillMaxSize()) {
        // Neueste zuerst und von unten nach oben: so wächst der Verlauf wie in jedem Chat nach oben.
        LazyColumn(
            state = listState,
            reverseLayout = true,
            contentPadding = PaddingValues(Spacing.s5),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3, Alignment.Bottom),
        ) {
            items(
                items,
                key = {
                    when (it) {
                        is ConversationItem.Message -> it.message.id
                        is ConversationItem.DayDivider -> "day-" + it.date
                        is ConversationItem.Pending -> "pending-" + it.message.localId
                    }
                },
            ) { item ->
                when (item) {
                    is ConversationItem.Message -> MessageBubble(
                        item.message,
                        ChatRules.actions(chat, item.message, profile),
                        onOpenSheet = { selected = SheetTarget.Sent(item.message) },
                        onAction = { perform(item.message, it) },
                    )
                    is ConversationItem.DayDivider -> DayDividerText(dayLabel(item.date, today))
                    is ConversationItem.Pending -> PendingBubble(
                        item.message,
                        onRetry = { onRetryMessage(item.message.localId) },
                        onOpenSheet = { selected = SheetTarget.NotSent(item.message) },
                        onCopy = { copyToClipboard(context, item.message.text) },
                        onDiscard = { onDiscard(item.message.localId) },
                    )
                }
            }
            if (conversation.next != null) {
                item(key = "older") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        OutlinedPillButton(
                            stringResource(R.string.messages_older),
                            onClick = onOlder,
                            loading = loadingOlder,
                            loadingText = stringResource(R.string.loading),
                        )
                    }
                }
            }
        }
        NewMessagesAnnouncer(conversation)
    }

    when (val target = selected) {
        null -> Unit
        is SheetTarget.Sent -> {
            val message = target.message
            val actions = ChatRules.actions(chat, message, profile).sortedBy { if (it == MessageAction.COPY) 0 else 1 }
            val name = message.author.displayName
            MessageSheet(
                title = if (message.own) stringResource(R.string.chat_sheet_own) else stringResource(R.string.actions_title, name),
                entries = actions.map { action ->
                    when (action) {
                        MessageAction.COPY -> SheetEntry(R.drawable.ic_copy, stringResource(R.string.action_copy)) { perform(message, action) }
                        MessageAction.OPEN_DIRECT_CHAT ->
                            SheetEntry(R.drawable.ic_chat, stringResource(R.string.action_direct_chat_row, name), stringResource(R.string.chat_sheet_direct_note), chevron = true) { perform(message, action) }
                    }
                },
            ) { selected = null }
        }
        is SheetTarget.NotSent -> {
            val pending = target.pending
            MessageSheet(
                title = stringResource(R.string.chat_sheet_not_sent),
                entries = listOf(
                    SheetEntry(R.drawable.ic_copy, stringResource(R.string.action_copy)) { copyToClipboard(context, pending.text) },
                    SheetEntry(R.drawable.ic_trash, stringResource(R.string.chat_discard), danger = true) { onDiscard(pending.localId) },
                ),
            ) { selected = null }
        }
    }
}

/** Leerer Verlauf: sagt, was hier hinkommt und wer mitliest. */
@Composable
private fun EmptyConversation(heading: ChatHeading?) {
    val text = when (heading) {
        is ChatHeading.WithLeaders -> stringResource(R.string.chat_conversation_empty_leaders, heading.stage)
        is ChatHeading.WithParent -> stringResource(R.string.chat_conversation_empty_parent, heading.parent, heading.stage)
        else -> stringResource(R.string.chat_conversation_empty_group)
    }
    StatePage(R.drawable.ic_chat, stringResource(R.string.chat_conversation_empty_title), text)
}

/** Eine Zeile im Blatt zu einer Nachricht (CH3). */
private class SheetEntry(
    @DrawableRes val icon: Int,
    val title: String,
    val subtitle: String? = null,
    val chevron: Boolean = false,
    val danger: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * CH3: Das Blatt zu einer Nachricht, nach langem Drücken oder Tipp auf die Blase (die sichtbare Alternative). Keine Antworten,
 * Reaktionen oder Melden (F-27). Jede Aktion schliesst das Blatt und führt sie aus; ohne erlaubte Aktion öffnet sich nichts.
 */
@Composable
private fun MessageSheet(title: String, entries: List<SheetEntry>, onDismiss: () -> Unit) {
    CeviSheet(onDismiss, title) {
        ListGroup {
            entries.forEachIndexed { index, entry ->
                if (index > 0) ListDivider()
                ListRow(
                    entry.icon, entry.title, subtitle = entry.subtitle, chevron = entry.chevron, danger = entry.danger,
                    onClick = { onDismiss(); entry.onClick() },
                )
            }
        }
    }
}

/** Legt den Text in die Zwischenablage. Ab Android 13 bestätigt das System selbst, davor zeigt die App einen Hinweis. */
private fun copyToClipboard(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, text))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
}

@Composable
private fun DayDividerText(label: DayLabel) {
    DaySeparator(
        when (label) {
            DayLabel.Today -> stringResource(R.string.day_today)
            DayLabel.Yesterday -> stringResource(R.string.day_yesterday)
            is DayLabel.On -> dayAndMonth(label.date)
        },
    )
}

/**
 * Eine Nachricht als Blase ([ChatBubble]). Fremde stehen links mit Name und Rolle darüber, eigene rechts. Die Aktionen (Text kopieren,
 * Einzelchat öffnen) liegen auf langem Drücken, auf einem Tipp und als Screenreader-Aktion; ohne erlaubte Aktion gibt es keine.
 */
@Composable
private fun MessageBubble(message: ChatMessage, actions: List<MessageAction>, onOpenSheet: () -> Unit, onAction: (MessageAction) -> Unit) {
    val own = message.own
    val labels = actions.map { it to actionLabel(it, message) }
    ChatBubble(
        text = message.text.orEmpty(),
        own = own,
        time = message.timeText(),
        state = if (own) BubbleState.SENT else null,
        author = if (own) null else if (message.author.groupLeader) stringResource(R.string.message_author_leader, message.author.displayName) else message.author.displayName,
        subline = message.program?.let { stringResource(R.string.message_program, it.title) },
        screenReaderActions = labels.map { (action, label) -> label to { onAction(action) } },
        onActions = if (actions.isNotEmpty()) onOpenSheet else null,
    )
}

/** Eine eigene Nachricht, die noch nicht beim Server ist: «Wird gesendet …» oder «Nicht gesendet» mit «Nochmals senden». */
@Composable
private fun PendingBubble(message: PendingMessage, onRetry: () -> Unit, onOpenSheet: () -> Unit, onCopy: () -> Unit, onDiscard: () -> Unit) {
    val notSent = message.state == PendingState.NOT_SENT
    ChatBubble(
        text = message.text,
        own = true,
        time = "",
        state = if (notSent) BubbleState.NOT_SENT else BubbleState.SENDING,
        onRetry = if (notSent) onRetry else null,
        screenReaderActions = if (notSent) listOf(stringResource(R.string.action_copy) to onCopy, stringResource(R.string.chat_discard) to onDiscard) else emptyList(),
        onActions = if (notSent) onOpenSheet else null,
    )
}

@Composable
private fun actionLabel(action: MessageAction, message: ChatMessage): String = when (action) {
    MessageAction.OPEN_DIRECT_CHAT -> stringResource(R.string.action_direct_chat, message.author.displayName)
    MessageAction.COPY -> stringResource(R.string.action_copy)
}

/** Läuft oder Fehler eines Einzelchat-Starts aus dem Gespräch heraus; angesagt als Live-Region. */
@Composable
private fun ActionNotice(action: ActionState, onDismiss: () -> Unit) {
    when {
        action.error != null -> ActionBanner(NoticeKind.ERROR, stringResource(action.error.text), null, null, onDismiss)
        action.running -> NoticeBanner(NoticeKind.INFO, stringResource(R.string.action_running), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
}

/**
 * Meldung zum Senden: Eine klare Absage (zu viele Nachrichten, kein Recht) ist ein Fehler, der Text bleibt im Feld. Ohne Antwort
 * sagt die App ehrlich, dass die Nachricht vielleicht angekommen ist, und lässt die Person den Verlauf prüfen.
 */
@Composable
private fun SendNotice(send: SendState, onReloadHistory: () -> Unit, onDismiss: () -> Unit) {
    when {
        send.error != null -> ActionBanner(NoticeKind.ERROR, stringResource(send.error.text), null, null, onDismiss)
        send.maybeSent -> MaybeSentBanner(stringResource(R.string.chat_maybe_sent), onReloadHistory, onDismiss, actionLabel = stringResource(R.string.chat_reload_history))
    }
}

/**
 * Die Eingabezeile ersetzt das Dock: Fläche `surfaceContainer` mit Linie oben, Textfeld und runder Sende-Knopf. Ab 1800 Zeichen steht
 * ein Zähler da; mehr als 2000 nimmt das Feld nicht an, und es sagt es. Der Text bleibt im Feld, bis die Nachricht angenommen ist oder
 * als Blase «Nicht gesendet» im Verlauf steht.
 */
@Composable
private fun MessageInput(send: SendState, initialDraft: String, onDraft: (String) -> Unit, onSend: (String, (SendOutcome) -> Unit) -> Unit) {
    // Der Entwurf lebt auch im Chatmodell, damit er das Verlassen des Chats überdauert.
    var draft by rememberSaveable { mutableStateOf(initialDraft) }
    var emptyHint by remember { mutableStateOf(false) }
    var limitHit by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val label = stringResource(R.string.message_input)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val fieldShape = RoundedCornerShape(24.dp)
    val counter = chatCounter(draft.length, MAX_CHARS)
    Column(Modifier.background(scheme.surfaceContainer)) {
        HorizontalDivider(color = scheme.outlineVariant)
        Column(
            Modifier.padding(start = Spacing.s3, end = Spacing.s3, top = Spacing.s2, bottom = Spacing.s2),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.Bottom) {
                BasicTextField(
                    value = draft,
                    onValueChange = {
                        val limited = limitText(it, MAX_CHARS)
                        draft = limited.text
                        limitHit = limited.cut
                        onDraft(limited.text)
                        emptyHint = false
                    },
                    modifier = Modifier.weight(1f).semantics { contentDescription = label },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                    cursorBrush = SolidColor(scheme.onSurface),
                    maxLines = MAX_INPUT_LINES,
                    interactionSource = interaction,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    decorationBox = { inner ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.touchTarget)
                                .background(scheme.surfaceContainerLow, fieldShape)
                                .border(if (focused) 2.dp else 1.dp, if (focused) MaterialTheme.cevi.focus else scheme.outline, fieldShape)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (draft.isEmpty()) {
                                Text(stringResource(R.string.message_placeholder), style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
                            }
                            inner()
                        }
                    },
                )
                SendButton(
                    description = stringResource(R.string.message_send),
                    runningDescription = stringResource(R.string.message_sending),
                    running = send.running,
                    onClick = {
                        if (draft.isBlank()) {
                            emptyHint = true
                        } else {
                            val text = draft
                            // Angenommen oder ohne Antwort (die Nachricht steht dann als Blase im Verlauf): Das Feld wird leer.
                            // Bei einer klaren Absage bleibt der Text stehen.
                            onSend(text) { outcome -> if (outcome != SendOutcome.REFUSED) { draft = ""; limitHit = false; onDraft("") } }
                        }
                    },
                )
            }
            counter?.let {
                Text(
                    it, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.s4).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (limitHit) FieldMessage(stringResource(R.string.chat_limit_hit, MAX_CHARS), Modifier.padding(horizontal = Spacing.s4))
            if (emptyHint) {
                Text(
                    stringResource(R.string.message_empty_hint),
                    modifier = Modifier.padding(horizontal = Spacing.s4).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}
