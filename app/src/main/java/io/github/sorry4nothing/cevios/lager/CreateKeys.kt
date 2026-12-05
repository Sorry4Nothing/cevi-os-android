package io.github.sorry4nothing.cevios.lager

import java.util.UUID

/**
 * Der `Idempotency-Key` für das Anlegen (To-do, Höck, Mitteilung, Check-Punkt): Derselbe Körper bekommt denselben Schlüssel, auch
 * wenn die Person nach einem Netzfehler von Hand nochmals sendet; der Server legt dann nichts doppelt an. Ein anderer Körper
 * bekommt einen neuen Schlüssel (sonst antwortete der Server 422 `IDEMPOTENZ_KONFLIKT`). Nach dem Erfolg ist der Schlüssel verbraucht.
 * Die App wiederholt nie von selbst.
 */
class CreateKeys {
    private var last: Pair<String, String>? = null

    fun forBody(body: String): String = last?.takeIf { it.first == body }?.second ?: UUID.randomUUID().toString().also { last = body to it }

    fun done() {
        last = null
    }
}
