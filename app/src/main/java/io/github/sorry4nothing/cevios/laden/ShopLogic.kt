package io.github.sorry4nothing.cevios.laden

import io.github.sorry4nothing.cevios.programs.SWISS_ZONE
import io.github.sorry4nothing.cevios.programs.shortDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/** Eine Zeile des Warenkorbs: Artikel, Grösse (nur bei einem Artikel mit Liste) und Menge. Der Warenkorb lebt nur im Arbeitsspeicher. */
data class CartLine(val itemId: String, val variant: String?, val quantity: Int)

data class Cart(val lines: List<CartLine> = emptyList()) {
    val count: Int get() = lines.sumOf { it.quantity }

    fun quantityOf(itemId: String): Int = lines.filter { it.itemId == itemId }.sumOf { it.quantity }
}

enum class CartResult { OK, TOO_MANY_LINES, TOO_MUCH }

/** Das Ergebnis einer Änderung am Warenkorb; bei einem Verstoss gegen die Grenzen bleibt der Warenkorb, wie er war. */
data class CartChange(val cart: Cart, val result: CartResult = CartResult.OK)

/**
 * Ändert die Menge der Zeile (Artikel, Grösse) um `delta`: eine neue Zeile bei +1, Wegfall bei 0. Die Grenzen sind die der Abteilung
 * (`grenzen`); der Server prüft sie bei jeder Bestellung noch einmal.
 */
fun Cart.change(itemId: String, variant: String?, delta: Int, limits: ShopLimits): CartChange {
    val index = lines.indexOfFirst { it.itemId == itemId && it.variant == variant }
    if (index < 0) {
        if (delta <= 0) return CartChange(this)
        if (lines.size >= limits.positions) return CartChange(this, CartResult.TOO_MANY_LINES)
        if (limits.quantity < 1) return CartChange(this, CartResult.TOO_MUCH)
        return CartChange(Cart(lines + CartLine(itemId, variant, 1)))
    }
    val next = lines[index].quantity + delta
    if (next > limits.quantity) return CartChange(this, CartResult.TOO_MUCH)
    val changed = if (next < 1) lines.filterIndexed { i, _ -> i != index } else lines.mapIndexed { i, line -> if (i == index) line.copy(quantity = next) else line }
    return CartChange(Cart(changed))
}

/** Ob der Artikel in dieser Grösse zu haben ist. */
fun ShopItem.canOrder(variant: String?): Boolean = when {
    !available -> false
    sizeKind == SIZE_LIST -> variant != null && variant in variants && variant !in unavailableVariants
    else -> variant == null
}

/** Die Grössen, die sich wählen lassen (ohne die, die nicht zu haben sind). */
fun ShopItem.orderableVariants(): List<String> = if (available) variants.filter { it !in unavailableVariants } else emptyList()

/** Der Warenkorb ohne Zeilen, die es nicht mehr gibt oder die nicht mehr zu haben sind (nach dem Neuladen des Lädelis). */
fun Cart.pruned(items: List<ShopItem>): Cart {
    val byId = items.associateBy { it.id }
    return Cart(lines.filter { line -> byId[line.itemId]?.canOrder(line.variant) == true })
}

/** Die Summe in Rappen aus den Preisen des Lädelis; der Server rechnet bei der Bestellung selbst. */
fun Cart.totalCents(items: List<ShopItem>): Long {
    val byId = items.associateBy { it.id }
    return lines.sumOf { line -> (byId[line.itemId]?.priceCents ?: 0L) * line.quantity }
}

/** Was vor dem Senden noch fehlt. */
enum class OrderProblem { CLOSED, EMPTY, NO_HANDOVER, BELOW_MINIMUM }

fun orderProblems(cart: Cart, view: ShopView, handover: String?, totalCents: Long): Set<OrderProblem> = buildSet {
    if (!view.settings.open) add(OrderProblem.CLOSED)
    if (cart.lines.isEmpty()) add(OrderProblem.EMPTY)
    if (handover == null || handover !in view.handovers) add(OrderProblem.NO_HANDOVER)
    if (cart.lines.isNotEmpty() && totalCents < view.settings.minimumCents) add(OrderProblem.BELOW_MINIMUM)
}

fun orderRequest(cart: Cart, handover: String, totalCents: Long): ShopOrderRequest =
    ShopOrderRequest(cart.lines.map { ShopOrderLineRequest(it.itemId, it.variant, it.quantity) }, handover, totalCents)

/** Die Übergabeart, die gilt, wenn die Person keine wählt: die einzige, sonst keine. */
fun defaultHandover(view: ShopView): String? = view.handovers.singleOrNull()

/** Die Meldung nach dem Bestellen mit der gewählten Übergabeart; `null`, wenn die Abteilung keinen Text hinterlegt hat. */
fun confirmationText(settings: ShopSettings, handover: String): String? =
    settings.confirmation.replace("{uebergabe}", handover).trim().takeIf { it.isNotEmpty() }

/** Die Bedingungen als Absätze (ein Absatz je Zeile). */
fun termsParagraphs(text: String): List<String> = text.lines().map { it.trim() }.filter { it.isNotEmpty() }

enum class OrderStatus { OPEN, READY, HANDED_OVER, CANCELLED, UNKNOWN }

fun orderStatus(status: String): OrderStatus = when (status) {
    "offen" -> OrderStatus.OPEN
    "bereit" -> OrderStatus.READY
    "uebergeben" -> OrderStatus.HANDED_OVER
    "storniert" -> OrderStatus.CANCELLED
    else -> OrderStatus.UNKNOWN
}

/** Stornieren geht nur bei einer offenen Bestellung; ist sie bereit oder übergeben, gibt es den Knopf nicht. */
fun canCancelOrder(order: ShopOrder): Boolean = orderStatus(order.status) == OrderStatus.OPEN

/** «CHF 12.50», ab tausend mit Hochkomma («CHF 1'250.00»); Preis null heisst «gratis». */
fun formatChf(cents: Long): String {
    if (cents == 0L) return "gratis"
    val francs = (cents / 100).toString().reversed().chunked(3).joinToString("'").reversed()
    return "CHF $francs.${(cents % 100).toString().padStart(2, '0')}"
}

/** Wie [formatChf], aber zum Vorlesen: TalkBack liest «CHF» sonst Buchstabe für Buchstabe. */
fun spokenChf(cents: Long): String {
    if (cents == 0L) return "gratis"
    val francs = cents / 100
    val rest = cents % 100
    return if (rest == 0L) "$francs Franken" else "$francs Franken $rest Rappen"
}

private val ORDER_DAY = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMAN)
private val ORDER_DAY_SPOKEN = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", Locale.GERMAN)
private val ORDER_TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.GERMAN)

/** «12.12.2026» in der Zone der Abteilung; leer, wenn die Zeit nicht lesbar ist. */
fun orderDay(iso: String): String = formatDay(iso, ORDER_DAY)

/** «Samstag, 12. Dezember 2026» zum Vorlesen. */
fun orderDaySpoken(iso: String): String = formatDay(iso, ORDER_DAY_SPOKEN)

/** «Sa 5.12.» (im laufenden Jahr) oder «Sa 5.12.2025» (sonst): der Tag einer Bestellung in der Zone der Abteilung; leer, wenn unlesbar. */
fun orderShortDay(iso: String, today: LocalDate): String {
    val date = zoned(iso)?.toLocalDate() ?: return ""
    return shortDay(date) + if (date.year == today.year) "" else date.year.toString()
}

/** «Sa 5.12., 14:31»: Tag und Uhrzeit einer Bestellung (Titel der Karte); leer, wenn unlesbar. */
fun orderTitle(iso: String, today: LocalDate): String {
    val time = zoned(iso)?.let { ORDER_TIME.format(it) } ?: return ""
    return orderShortDay(iso, today) + ", " + time
}

private fun zoned(iso: String): ZonedDateTime? = try {
    Instant.parse(iso).atZone(SWISS_ZONE)
} catch (e: DateTimeParseException) {
    null
}

private fun formatDay(iso: String, format: DateTimeFormatter): String = zoned(iso)?.let { format.format(it) } ?: ""

/** Name der Position mit Grösse: «Pullover, Grösse M». */
fun ShopOrderLine.nameWithSize(sizeWord: String): String = if (variant != null) "$name, $sizeWord $variant" else name

/** Hängt die nächste Seite an die bisherigen an; `weitere` und `naechste` gelten ab der neuen Seite. Doppelte Bestellungen fallen weg. */
fun ShopOrderPage.plusPage(next: ShopOrderPage): ShopOrderPage {
    val known = orders.mapTo(HashSet()) { it.id }
    return ShopOrderPage(orders + next.orders.filter { it.id !in known }, next.more, next.next)
}

/** Ob unter der Liste «Weitere laden» steht: nur, wenn der Server `weitere` sagt und einen Anfang für die nächste Seite nennt. */
fun ShopOrderPage.hasMore(): Boolean = more && next != null

/**
 * Der Versuch zu bestellen: Anfrage und Schlüssel gehören zusammen. Nach einem Netzfehler, bei dem offen ist, ob die Bestellung
 * ankam, gilt derselbe Schlüssel nur für dieselbe Anfrage; ändert die Person den Warenkorb, gibt es einen neuen Schlüssel. Die App
 * wiederholt nie von selbst.
 */
data class OrderAttempt(val request: ShopOrderRequest, val key: String, val at: Long) {
    companion object {
        /** Der Server behält einen Schlüssel 24 Stunden; die App hält ihn höchstens 12 Stunden (und nur im Arbeitsspeicher). */
        const val KEEP_MS = 12 * 60 * 60 * 1000L

        /** Den Schlüssel des offenen Versuchs weiterverwenden, wenn die Anfrage gleich und der Versuch nicht zu alt ist, sonst einen neuen. */
        fun next(open: OrderAttempt?, request: ShopOrderRequest, now: Long, newKey: () -> String): OrderAttempt =
            if (open != null && open.request == request && now - open.at < KEEP_MS) open else OrderAttempt(request, newKey(), now)
    }
}

/** Eine Zeile der Bestätigung und der Rückfrage: «1 Cevi-Krawatte, 1 Pullover (134)», ohne Preise. */
fun orderSummary(lines: List<ShopOrderLine>): String =
    lines.joinToString(", ") { line -> if (line.variant != null) "${line.quantity} ${line.name} (${line.variant})" else "${line.quantity} ${line.name}" }
