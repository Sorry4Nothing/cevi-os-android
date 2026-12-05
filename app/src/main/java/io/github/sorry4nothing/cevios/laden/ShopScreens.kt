package io.github.sorry4nothing.cevios.laden

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.ActionBar
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ConfirmDialog
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.FieldMessage
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.HeaderWord
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.RadioRow
import io.github.sorry4nothing.cevios.ui.ReselectToTop
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.Spinner
import io.github.sorry4nothing.cevios.ui.StandBar
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.pressedOverlay
import io.github.sorry4nothing.cevios.ui.standTime
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import java.time.LocalDate
import io.github.sorry4nothing.cevios.programs.SWISS_ZONE

private const val TNUM = "tnum"

/**
 * LA1: Das Lädeli (Reiter im Dock): die Artikel der Abteilung mit Preis und Grösse. Ist das Lädeli geschlossen oder ein Artikel nicht zu
 * haben, fehlt der Knopf «In den Warenkorb» (er wird nicht ausgegraut). Der Warenkorb liegt nur im Arbeitsspeicher; «Warenkorb
 * ansehen» steht in der Leiste unten, sobald etwas drin ist, mit der Zahl im Wort und nicht als rote Marke.
 */
@Composable
fun ShopScreen(
    view: ApiResult<ShopView>?,
    stale: Long?,
    cart: Cart,
    picked: Map<String, String>,
    sizeMissing: String?,
    cartNotice: CartResult?,
    onPick: (String, String) -> Unit,
    onAdd: (ShopItem) -> Unit,
    onDismissNotice: () -> Unit,
    onOpenCart: () -> Unit,
    onOrders: () -> Unit,
    onRetry: () -> Unit,
) {
    // Reiter im Dock: Das Gerüst setzt die Ränder, Bereichswechsel und Profil stehen im Kopf.
    Column(Modifier.fillMaxSize()) {
        Header(
            title = stringResource(R.string.store_title),
            wordAction = HeaderWord(stringResource(R.string.store_orders_action), onOrders),
            focusOnTitle = true,
        )
        when (view) {
            null -> CardSkeleton(stringResource(R.string.store_loading))
            is ApiResult.Failure -> ErrorState(view.error, onRetry, noAccessTitle = R.string.store_no_access_title, noAccessText = R.string.store_no_access_text)
            is ApiResult.Ok -> {
                val shop = view.value
                stale?.let { StandBar(stringResource(R.string.stand_offline_at, standTime(it)), R.drawable.ic_cloud_off, Modifier.padding(horizontal = Spacing.s5, vertical = Spacing.s1)) }
                Box(Modifier.weight(1f)) {
                    if (shop.items.isEmpty()) {
                        StatePage(R.drawable.ic_bag, stringResource(R.string.store_empty_title), stringResource(R.string.store_empty_text))
                    } else {
                        val scroll = rememberScrollState()
                        ReselectToTop(scroll)
                        Column(
                            Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = Spacing.s5),
                            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                        ) {
                            ShopBanners(shop, cartNotice, onDismissNotice)
                            shop.items.forEach { item ->
                                ItemCard(item, shop.settings.open, picked[item.id], sizeMissing == item.id, cart.quantityOf(item.id), onPick, { onAdd(item) })
                            }
                            Spacer(Modifier.height(Spacing.s2))
                        }
                    }
                }
                if (shop.settings.open && cart.count > 0) {
                    val total = cart.totalCents(shop.items)
                    ActionBar(
                        label = stringResource(R.string.store_cart_open_summary, cart.count, formatChf(total)),
                        onClick = onOpenCart,
                        icon = R.drawable.ic_bag,
                        spoken = stringResource(R.string.store_cart_open_summary, cart.count, spokenChf(total)),
                    )
                }
            }
        }
    }
}

/**
 * Höchstens ein Banner: der Hinweis zum Warenkorb (Grenze erreicht) zuerst, dann «geschlossen» mit dem Text der Abteilung, sonst der
 * Hinweis zur Bezahlung, falls es einen gibt.
 */
@Composable
private fun ShopBanners(shop: ShopView, cartNotice: CartResult?, onDismissNotice: () -> Unit) {
    val settings = shop.settings
    when {
        cartNotice != null && cartNotice != CartResult.OK -> CartNoticeBanner(cartNotice, shop.limits, onDismissNotice)
        !settings.open -> NoticeBanner(NoticeKind.WARNING, settings.closedText.ifBlank { stringResource(R.string.store_closed) })
        settings.paymentNote.isNotBlank() -> NoticeBanner(NoticeKind.INFO, settings.paymentNote)
    }
}

@Composable
private fun CartNoticeBanner(notice: CartResult, limits: ShopLimits, onClose: () -> Unit) {
    val text = when (notice) {
        CartResult.TOO_MANY_LINES -> stringResource(R.string.store_cart_too_many, limits.positions)
        CartResult.TOO_MUCH -> stringResource(R.string.store_cart_too_much, limits.quantity)
        CartResult.OK -> return
    }
    ActionBanner(NoticeKind.ERROR, text, null, null, onClose)
}

/** Eine Artikelkarte (LA2): Bild, Name, Hinweis und Preis als ein Satz; darunter Grössenwahl und «In den Warenkorb». */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemCard(
    item: ShopItem,
    open: Boolean,
    picked: String?,
    sizeMissing: Boolean,
    inCart: Int,
    onPick: (String, String) -> Unit,
    onAdd: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    CeviCard {
        // Name, Hinweis und Preis lesen sich als ein Satz; die Bedienelemente darunter bleiben einzeln. Das Bild steht daneben und ist dekorativ.
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalAlignment = Alignment.Top) {
            item.mediumId?.let { ItemImage(it) }
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                item.note?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) }
                val spoken = spokenChf(item.priceCents)
                Text(formatChf(item.priceCents), Modifier.semantics { contentDescription = spoken }, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TNUM))
            }
        }
        if (!item.available) {
            StatusChip(ChipKind.REVIEW, stringResource(R.string.store_item_gone))
            return@CeviCard
        }
        if (item.sizeKind == SIZE_LIST) {
            Text(stringResource(R.string.store_size), style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, modifier = Modifier.semantics { heading() })
            FlowRow(
                Modifier.pickGroup(stringResource(R.string.store_size_group, item.name)),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                item.orderableVariants().forEach { size -> PickPill(size, size == picked, { onPick(item.id, size) }, enabled = open) }
            }
            if (item.unavailableVariants.isNotEmpty()) {
                Text(stringResource(R.string.store_sizes_gone, item.unavailableVariants.joinToString(", ")), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
            if (sizeMissing) FieldMessage(stringResource(R.string.store_size_missing))
        }
        // Ohne Bestellung fehlt der Knopf, statt ausgegraut zu sein.
        if (open) {
            val label = stringResource(R.string.store_add_label, item.name)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalAlignment = Alignment.CenterVertically) {
                OutlinedPillButton(stringResource(R.string.store_add), onAdd, Modifier.semantics { contentDescription = label }, icon = R.drawable.ic_plus)
                if (inCart > 0) {
                    Text(
                        stringResource(R.string.store_in_cart, inCart), style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TNUM),
                        color = scheme.onSurfaceVariant, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }
    }
}

/**
 * LA3: Der Warenkorb als Formular: Zeilen mit Menge, Übergabe als Radioliste, Total. «Bestellen» steht mit dem Total in der festen
 * Leiste unten und nimmt während des Sendens keinen zweiten Tipp an. Nach einem Netzfehler führt der Hinweis zu «Meine Bestellungen».
 */
@Composable
fun CartScreen(
    view: ApiResult<ShopView>?,
    cart: Cart,
    handover: String?,
    send: ShopViewModel.SendState,
    cartNotice: CartResult?,
    onChange: (String, String?, Int) -> Unit,
    onHandover: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismissNotice: () -> Unit,
    onDismissSend: () -> Unit,
    onOrders: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    val back = HeaderButton(R.drawable.ic_back, stringResource(R.string.store_back), onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Header(title = stringResource(R.string.store_cart_title), back = back, titleStyle = MaterialTheme.typography.headlineMedium, focusOnTitle = true)
        when (view) {
            null -> CardSkeleton(stringResource(R.string.store_cart_loading))
            is ApiResult.Failure -> ErrorState(view.error, onRetry, onToPrograms = onBack, homeLabel = R.string.store_back)
            is ApiResult.Ok ->
                if (cart.lines.isEmpty()) {
                    // Auch ein leerer Warenkorb sagt, warum er leer ist (zum Beispiel: alles war nicht mehr zu haben).
                    Column(Modifier.fillMaxSize()) {
                        send.notice?.let { Box(Modifier.padding(horizontal = Spacing.s5)) { SendBanner(it, onDismissSend, onOrders) } }
                        StatePage(R.drawable.ic_bag, stringResource(R.string.store_cart_empty_title), stringResource(R.string.store_cart_empty_text), Modifier.weight(1f)) {
                            OutlinedPillButton(stringResource(R.string.store_cart_empty_action), onBack)
                        }
                    }
                } else {
                    CartBody(view.value, cart, handover, send, cartNotice, onChange, onHandover, onSubmit, onDismissNotice, onDismissSend, onOrders)
                }
        }
    }
}

@Composable
private fun CartBody(
    shop: ShopView,
    cart: Cart,
    handover: String?,
    send: ShopViewModel.SendState,
    cartNotice: CartResult?,
    onChange: (String, String?, Int) -> Unit,
    onHandover: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismissNotice: () -> Unit,
    onDismissSend: () -> Unit,
    onOrders: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val problems = send.problems.orEmpty()
    val total = cart.totalCents(shop.items)
    val items = shop.items.associateBy { it.id }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            // Höchstens ein Banner je Ort: Die Antwort des Servers zuerst, dann der Hinweis zum Warenkorb, dann «geschlossen».
            when {
                send.notice != null -> SendBanner(send.notice, onDismissSend, onOrders)
                cartNotice != null && cartNotice != CartResult.OK -> CartNoticeBanner(cartNotice, shop.limits, onDismissNotice)
                !shop.settings.open -> NoticeBanner(NoticeKind.WARNING, shop.settings.closedText.ifBlank { stringResource(R.string.store_closed_cart) })
                problems.isNotEmpty() -> NoticeBanner(NoticeKind.ERROR, stringResource(R.string.store_check))
            }
            val spokenTotal = spokenChf(total)
            ListGroup {
                cart.lines.forEachIndexed { index, line ->
                    val item = items[line.itemId] ?: return@forEachIndexed
                    if (index > 0) ListDivider()
                    LineRow(item, line, shop.limits.quantity, !send.running, onChange)
                }
                ListDivider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Spacing.s4, vertical = Spacing.s3).semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.store_total), style = MaterialTheme.typography.titleMedium)
                    Text(
                        formatChf(total), Modifier.semantics { contentDescription = spokenTotal },
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TNUM, fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
            if (OrderProblem.BELOW_MINIMUM in problems || (shop.settings.minimumCents > total && shop.settings.minimumCents > 0)) {
                FieldMessage(stringResource(R.string.store_minimum, formatChf(shop.settings.minimumCents), formatChf(shop.settings.minimumCents - total)))
            }

            // Übergabe als Radioliste; die einzige Art ist schon gewählt.
            SectionTitle(R.string.store_handover, Modifier.padding(top = Spacing.s2))
            ListGroup(Modifier.selectableGroup()) {
                shop.handovers.forEachIndexed { index, text ->
                    if (index > 0) ListDivider()
                    RadioRow(text, null, text == handover, { onHandover(text) }, Modifier.padding(horizontal = Spacing.s3), enabled = !send.running)
                }
            }
            if (OrderProblem.NO_HANDOVER in problems) FieldMessage(stringResource(R.string.store_handover_error))
            if (shop.settings.handoverNote.isNotBlank()) Text(shop.settings.handoverNote, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            if (shop.settings.paymentMethod.isNotBlank()) {
                Text(stringResource(R.string.store_payment, shop.settings.paymentMethod), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
            if (shop.settings.paymentNote.isNotBlank()) Text(shop.settings.paymentNote, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)

            val terms = termsParagraphs(shop.settings.terms)
            if (terms.isNotEmpty()) {
                SectionTitle(R.string.store_terms, Modifier.padding(top = Spacing.s2))
                terms.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) }
            }
            Spacer(Modifier.height(Spacing.s2))
        }
        // Ohne Bestellung (Lädeli zu) fehlt die Leiste mit dem Knopf.
        if (shop.settings.open) {
            SlowHint(send.running, Modifier.padding(horizontal = Spacing.s5, vertical = Spacing.s1))
            ActionBar(
                label = stringResource(R.string.store_order_bar, formatChf(total)),
                onClick = onSubmit,
                note = stringResource(R.string.store_cart_note),
                loading = send.running,
                loadingText = stringResource(R.string.store_ordering),
                spoken = stringResource(R.string.store_order_bar, spokenChf(total)),
            )
        }
    }
}

/** Die elf Meldungen beim Bestellen (Board LA3, Bereich 4): jede mit eigenem Satz, Fehler dringend, Warnungen höflich angesagt. */
@Composable
private fun SendBanner(message: OrderMessage, onClose: () -> Unit, onOrders: () -> Unit) {
    val (kind, text) = when (message.kind) {
        OrderNotice.CLOSED -> NoticeKind.ERROR to stringResource(R.string.store_notice_closed)
        OrderNotice.PRICE_CHANGED -> NoticeKind.WARNING to (
            message.newTotalCents?.let { stringResource(R.string.store_notice_price_total, formatChf(it)) } ?: stringResource(R.string.store_notice_price)
            )
        OrderNotice.MINIMUM -> NoticeKind.ERROR to (
            message.minimumCents?.let { stringResource(R.string.store_notice_minimum_amount, formatChf(it)) } ?: stringResource(R.string.store_notice_minimum)
            )
        OrderNotice.UNAVAILABLE -> NoticeKind.ERROR to (
            message.removed.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.store_notice_unavailable_names, it.joinToString(", ")) }
                ?: stringResource(R.string.store_notice_unavailable)
            )
        OrderNotice.LIMIT -> NoticeKind.ERROR to stringResource(R.string.store_notice_limit)
        OrderNotice.TOO_MANY_LINES -> NoticeKind.ERROR to stringResource(R.string.store_notice_lines)
        OrderNotice.TOO_MUCH -> NoticeKind.ERROR to stringResource(R.string.store_notice_much)
        OrderNotice.CHANGED -> NoticeKind.WARNING to stringResource(R.string.store_notice_changed)
        OrderNotice.TOO_FAST -> NoticeKind.ERROR to stringResource(R.string.store_notice_fast)
        OrderNotice.IN_PROGRESS -> NoticeKind.WARNING to stringResource(R.string.store_notice_in_progress)
        OrderNotice.UNSURE -> NoticeKind.WARNING to stringResource(R.string.store_notice_unsure)
        OrderNotice.FAILED -> NoticeKind.ERROR to stringResource(R.string.store_notice_failed)
    }
    // «Meine Bestellungen» gibt es dort, wo offen ist, ob die Bestellung ankam.
    val check = message.kind == OrderNotice.UNSURE || message.kind == OrderNotice.IN_PROGRESS
    val action = if (check) stringResource(R.string.store_notice_unsure_action) else null
    ActionBanner(kind, text, action, if (check) onOrders else null, onClose)
}

/**
 * LA4: Die Bestellung ist gesendet. Zusammenfassung mit Übergabe und Total, dazu der nächste Schritt. Der Text der Abteilung steht im
 * Banner, wenn sie einen hinterlegt hat.
 */
@Composable
fun SentScreen(order: ShopOrder, settings: ShopSettings?, onOrders: () -> Unit, onBack: () -> Unit) {
    val back = HeaderButton(R.drawable.ic_back, stringResource(R.string.store_back), onBack)
    val today = remember { LocalDate.now(SWISS_ZONE) }
    Column(Modifier.fillMaxSize()) {
        Header(title = stringResource(R.string.store_sent_title), back = back, titleStyle = MaterialTheme.typography.headlineMedium, focusOnTitle = true)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            NoticeBanner(NoticeKind.SUCCESS, settings?.let { confirmationText(it, order.handover) } ?: stringResource(R.string.store_sent_banner))
            val spokenTotal = stringResource(R.string.store_sent_total, spokenChf(order.totalCents))
            CeviCard {
                Text(stringResource(R.string.store_sent_card_title, orderTitle(order.createdAt, today)), style = MaterialTheme.typography.titleMedium)
                Text(orderSummary(order.lines), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.store_order_handover, order.handover), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    stringResource(R.string.store_sent_total, formatChf(order.totalCents)),
                    Modifier.semantics { contentDescription = spokenTotal },
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TNUM),
                )
            }
            OutlinedPillButton(stringResource(R.string.store_sent_orders), onOrders)
            TextActionButton(stringResource(R.string.store_sent_back), onBack)
            Spacer(Modifier.height(Spacing.s5))
        }
    }
}

/**
 * Eine Zeile des Warenkorbs: Name, Grösse (oder «Einheitsgrösse») und Zeilensumme; darunter Menge mit «weniger» und «mehr». Bei einem
 * Stück entfernt «weniger» die Zeile und heisst dann «Entfernen». «Mehr» fehlt bei der höchsten Menge.
 */
@Composable
private fun LineRow(item: ShopItem, line: CartLine, maxQuantity: Int, enabled: Boolean, onChange: (String, String?, Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val sum = item.priceCents * line.quantity
    val spokenSum = spokenChf(sum)
    val size = if (line.variant != null) stringResource(R.string.store_line_size, line.variant) else stringResource(R.string.store_line_unit)
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.s4, vertical = Spacing.s3), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalAlignment = Alignment.Top) {
            item.mediumId?.let { ItemImage(it, size = 56.dp) }
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalAlignment = Alignment.Top) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(formatChf(sum), Modifier.semantics { contentDescription = spokenSum }, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TNUM))
                }
                Text(size, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                if (line.quantity > 1) {
                    val each = stringResource(R.string.store_line_each, formatChf(item.priceCents))
                    val eachSpoken = stringResource(R.string.store_line_each, spokenChf(item.priceCents))
                    Text(each, Modifier.semantics { contentDescription = eachSpoken }, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TNUM), color = scheme.onSurfaceVariant)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2, Alignment.End), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            val lessLabel = if (line.quantity > 1) stringResource(R.string.store_less_label, item.name) else stringResource(R.string.store_remove_label, item.name)
            StepButton("−", lessLabel, enabled) { onChange(line.itemId, line.variant, -1) }
            Text(
                line.quantity.toString(),
                Modifier.widthIn(min = 32.dp).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TNUM),
            )
            if (line.quantity < maxQuantity) {
                StepButton("+", stringResource(R.string.store_more_label, item.name), enabled) { onChange(line.itemId, line.variant, +1) }
            } else {
                Spacer(Modifier.size(Sizes.touchTarget))
            }
        }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(Sizes.touchTarget)
            .focusRing(CircleShape)
            .clip(CircleShape)
            .pressedOverlay(source, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * LA5: «Meine Bestellungen»: jede mit Tag und Uhrzeit, Stand (Icon und Wort), Positionen mit Einzelpreisen, Übergabe und Total.
 * «Stornieren» gibt es nur bei einer offenen Bestellung (danach fehlt der Knopf) und fragt vorher nach. Weitere Seiten lädt «Weitere laden».
 */
@Composable
fun OrdersScreen(
    orders: ApiResult<ShopOrderPage>?,
    stale: Long?,
    list: ShopViewModel.ListState,
    onCancel: (ShopOrder) -> Unit,
    onMore: () -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    val back = HeaderButton(R.drawable.ic_back, stringResource(R.string.store_back), onBack)
    var confirming by remember { mutableStateOf<ShopOrder?>(null) }
    val today = remember { LocalDate.now(SWISS_ZONE) }
    Column(Modifier.fillMaxSize()) {
        Header(title = stringResource(R.string.store_orders_title), back = back, titleStyle = MaterialTheme.typography.headlineMedium, focusOnTitle = true)
        when (orders) {
            null -> CardSkeleton(stringResource(R.string.store_orders_loading))
            is ApiResult.Failure -> ErrorState(orders.error, onRetry, onToPrograms = onBack, homeLabel = R.string.store_back)
            is ApiResult.Ok -> {
                stale?.let { StandBar(stringResource(R.string.stand_offline_at, standTime(it)), R.drawable.ic_cloud_off, Modifier.padding(horizontal = Spacing.s5, vertical = Spacing.s1)) }
                if (orders.value.orders.isEmpty() && list.notice == null) {
                    StatePage(R.drawable.ic_bag, stringResource(R.string.store_orders_empty_title), stringResource(R.string.store_orders_empty_text)) {
                        OutlinedPillButton(stringResource(R.string.store_orders_empty_action), onBack)
                    }
                } else {
                    val scroll = rememberScrollState()
                    ReselectToTop(scroll)
                    Column(
                        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = Spacing.s5),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                    ) {
                        ListBanner(list.notice, onDismiss)
                        orders.value.orders.forEach { order -> OrderCard(order, today, running = list.cancelling == order.id, onCancel = { confirming = order }) }
                        if (orders.value.hasMore()) {
                            OutlinedPillButton(
                                stringResource(R.string.store_orders_more), onMore, Modifier.fillMaxWidth(),
                                loading = list.loadingMore, loadingText = stringResource(R.string.loading),
                            )
                        }
                        Spacer(Modifier.height(Spacing.s5))
                    }
                }
            }
        }
    }
    confirming?.let { order ->
        ConfirmDialog(
            stringResource(R.string.store_order_cancel_title),
            stringResource(R.string.store_order_cancel_text, orderShortDay(order.createdAt, today), orderSummary(order.lines), formatChf(order.totalCents)),
            stringResource(R.string.store_order_cancel_confirm),
            onConfirm = { confirming = null; onCancel(order) },
            onDismiss = { confirming = null },
            destructive = true,
            dismissLabel = stringResource(R.string.store_order_cancel_keep),
        )
    }
}

@Composable
private fun ListBanner(notice: ShopViewModel.ListNotice?, onClose: () -> Unit) {
    when (notice) {
        null -> Unit
        ShopViewModel.ListNotice.CANCELLED -> ActionBanner(NoticeKind.SUCCESS, stringResource(R.string.store_list_cancelled), null, null, onClose)
        ShopViewModel.ListNotice.FAILED -> ActionBanner(NoticeKind.ERROR, stringResource(R.string.store_list_failed), null, null, onClose)
        ShopViewModel.ListNotice.NOT_POSSIBLE -> ActionBanner(NoticeKind.ERROR, stringResource(R.string.store_list_not_possible), null, null, onClose)
        ShopViewModel.ListNotice.MORE_FAILED -> ActionBanner(NoticeKind.ERROR, stringResource(R.string.store_list_more_failed), null, null, onClose)
    }
}

@Composable
private fun OrderCard(order: ShopOrder, today: LocalDate, running: Boolean, onCancel: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val status = orderStatus(order.status)
    val title = orderTitle(order.createdAt, today)
    val daySpoken = orderDaySpoken(order.createdAt)
    val spokenTotal = spokenChf(order.totalCents)
    val sizeWord = stringResource(R.string.store_size)
    CeviCard {
        // Der Text der Karte ist ein Satz für den Screenreader; der Knopf darunter bleibt eigenständig.
        Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
            Text(title, Modifier.semantics { contentDescription = daySpoken }, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TNUM))
            order.lines.forEach { line ->
                val name = line.nameWithSize(sizeWord)
                val text = if (line.quantity > 1) stringResource(R.string.store_order_line_each, line.quantity, name, formatChf(line.unitCents))
                else stringResource(R.string.store_order_line, line.quantity, name, formatChf(line.unitCents))
                val spoken = if (line.quantity > 1) stringResource(R.string.store_order_line_each, line.quantity, name, spokenChf(line.unitCents))
                else stringResource(R.string.store_order_line, line.quantity, name, spokenChf(line.unitCents))
                Text(text, Modifier.semantics { contentDescription = spoken }, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TNUM))
            }
            Text(stringResource(R.string.store_order_handover, order.handover), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            Text(
                formatChf(order.totalCents), Modifier.semantics { contentDescription = spokenTotal },
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TNUM, fontWeight = FontWeight.ExtraBold),
            )
            val (kind, label) = when (status) {
                OrderStatus.READY -> ChipKind.INFO to R.string.store_status_ready
                OrderStatus.HANDED_OVER -> ChipKind.YES to R.string.store_status_done
                OrderStatus.CANCELLED -> ChipKind.NO to R.string.store_status_cancelled
                else -> ChipKind.PENDING to R.string.store_status_open
            }
            StatusChip(kind, stringResource(label))
        }
        when {
            running -> Row(
                Modifier.height(Sizes.touchTarget).semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.CenterVertically,
            ) {
                Spinner(size = 20.dp, color = MaterialTheme.cevi.accent)
                Text(stringResource(R.string.store_order_cancelling), style = MaterialTheme.typography.bodyMedium)
            }
            canCancelOrder(order) -> {
                val description = stringResource(R.string.store_order_cancel_label, orderShortDay(order.createdAt, today))
                TextActionButton(stringResource(R.string.store_order_cancel), onCancel, Modifier.semantics { contentDescription = description })
            }
        }
    }
}
