package io.github.sorry4nothing.cevios.laden

import io.github.sorry4nothing.cevios.net.ApiClient
import io.github.sorry4nothing.cevios.net.ApiResult

/** So viele Bestellungen holt eine Seite von «Meine Bestellungen» (der Server erlaubt 1 bis 100). */
const val ORDERS_PAGE_SIZE = 20

/** Das Lädeli aus Sicht einer angemeldeten Person. Keine Route unter `/admin`: Die Verwaltung gibt es nur im Web. */
class ShopApi(private val api: ApiClient) {
    suspend fun shop(): ApiResult<ShopView> = api.get("/api/v1/laden")

    /**
     * Bestellt. Der `idempotencyKey` gehört zu genau diesem Körper: Wiederholt die Person nach einem Netzfehler mit demselben Schlüssel,
     * gibt der Server die erste Antwort zurück und legt nichts doppelt an. Wiederholt wird nur nach einer Handlung der Person.
     */
    suspend fun order(request: ShopOrderRequest, idempotencyKey: String): ApiResult<ShopOrder> =
        api.post("/api/v1/laden/bestellungen", request, idempotencyKey)

    /** Eine Seite der eigenen Bestellungen in jedem Stand, neueste zuerst. `after` ist `naechste` der Vorseite. */
    suspend fun myOrders(after: String? = null): ApiResult<ShopOrderPage> =
        api.get("/api/v1/laden/bestellungen/meine?limit=$ORDERS_PAGE_SIZE" + if (after == null) "" else "&nach=$after")

    /** Storniert die eigene Bestellung, solange sie `offen` ist (sonst 409 `STATUS_UNGUELTIG`). */
    suspend fun cancel(id: String): ApiResult<Unit> = api.delete("/api/v1/laden/bestellungen/$id")
}
