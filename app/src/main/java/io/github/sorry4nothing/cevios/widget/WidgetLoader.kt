package io.github.sorry4nothing.cevios.widget

import io.github.sorry4nothing.cevios.chat.ChatApi
import io.github.sorry4nothing.cevios.child.ChildRules
import io.github.sorry4nothing.cevios.lager.Camp
import io.github.sorry4nothing.cevios.lager.CampApi
import io.github.sorry4nothing.cevios.lager.CampList
import io.github.sorry4nothing.cevios.lager.CampRole
import io.github.sorry4nothing.cevios.lager.CAMP_LIST_PATH
import io.github.sorry4nothing.cevios.lager.Emergency
import io.github.sorry4nothing.cevios.lager.LiveApi
import io.github.sorry4nothing.cevios.net.ApiClient
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.net.ResponseCache
import io.github.sorry4nothing.cevios.programs.Program
import io.github.sorry4nothing.cevios.programs.ProgramsApi
import io.github.sorry4nothing.cevios.programs.SWISS_ZONE
import io.github.sorry4nothing.cevios.programs.groupChips
import kotlinx.serialization.json.Json
import java.time.ZonedDateTime

/** Das Programm-Widget zeigt das nächste Programm der nächsten sechs Monate (Text «Keine Programme in den nächsten sechs Monaten»). */
private const val WINDOW_MONTHS = 6L

/** Mehr als zwei Seiten (200 Termine) braucht ein Widget nie: Es zeigt nur die nächsten. */
private const val WIDGET_PAGES = 2
private const val CALENDAR_ROWS = 4

private val CACHE_JSON = Json { ignoreUnknownKeys = true }

/**
 * Holt für ein Widget nur die Felder, die es zeigt (siehe `WidgetModel`). Jede Aktualisierung fragt den Server mit der Sitzung; der Client
 * hat keinen Speicher. Die Antworten der API (mit Namen und Texten) verlassen diese Klasse nicht. Nur der Notfall liest ohne Netz die
 * verschlüsselte Notfall-Kopie der App (`cache`, F-45), und nur lesend.
 */
class WidgetLoader(private val client: ApiClient, private val choice: String?, private val cache: ResponseCache? = null) {
    private val programs = ProgramsApi(client)

    suspend fun load(kind: WidgetKind, now: ZonedDateTime = ZonedDateTime.now(SWISS_ZONE)): LoadOutcome {
        if (!client.hasSession()) return LoadOutcome.NotSignedIn
        return when (kind) {
            WidgetKind.PROGRAM -> programsContent(now)
            WidgetKind.CALENDAR -> calendarContent(now)
            WidgetKind.CAMP_TODAY -> campToday()
            WidgetKind.TASKS -> tasks()
            WidgetKind.EMERGENCY -> emergency()
            WidgetKind.CHAT -> chat()
        }
    }

    private fun failure(result: ApiResult.Failure, campWidget: Boolean = false): LoadOutcome = when (result.error) {
        ApiError.NOT_SIGNED_IN -> LoadOutcome.NotSignedIn
        ApiError.NETWORK -> LoadOutcome.Offline
        ApiError.FORBIDDEN, ApiError.NOT_FOUND -> if (campWidget) LoadOutcome.NoCamp else LoadOutcome.Failed
        else -> LoadOutcome.Failed
    }

    private suspend fun upcomingPrograms(now: ZonedDateTime): ApiResult<List<Program>> =
        when (val result = programs.list(now.toLocalDate(), now.toLocalDate().plusMonths(WINDOW_MONTHS), WIDGET_PAGES)) {
            is ApiResult.Ok -> ApiResult.Ok(upcoming(result.value.programs, now, limit = Int.MAX_VALUE))
            is ApiResult.Failure -> result
        }

    /** Die Stufe der Konfiguration lässt nur Programme dieser Stufe (oder ohne Stufe) übrig; ohne Wahl gelten alle Gruppen. */
    private fun inStage(program: Program): Boolean {
        val stage = choice ?: return true
        val stages = groupChips(program).mapNotNull { it.stageId }
        return stages.isEmpty() || stage in stages
    }

    private suspend fun programsContent(now: ZonedDateTime): LoadOutcome {
        // Ein Kinder-Konto sieht die Programme, aber nie den Stand der Zusagen: Sie bleiben bei den Eltern (K0).
        val child = when (val profile = programs.profile()) {
            is ApiResult.Ok -> profile.value.isChild
            is ApiResult.Failure -> return failure(profile)
        }
        val next = when (val result = upcomingPrograms(now)) {
            is ApiResult.Ok -> result.value.firstOrNull(::inStage)
            is ApiResult.Failure -> return failure(result)
        } ?: return LoadOutcome.Loaded(WidgetContent.Programs(emptyList()))
        // Die eigenen Kinder und der Treffpunkt stehen nur im Detail; scheitert es, bleibt das Programm ohne Stand stehen.
        val detail = if (child) null else (programs.read(next.id) as? ApiResult.Ok)?.value
        return LoadOutcome.Loaded(WidgetContent.Programs(listOf(programRow(detail ?: next, withStatus = !child))))
    }

    private suspend fun calendarContent(now: ZonedDateTime): LoadOutcome =
        when (val result = upcomingPrograms(now)) {
            is ApiResult.Ok -> LoadOutcome.Loaded(calendarContent(result.value, CALENDAR_ROWS, now.toLocalDate()))
            is ApiResult.Failure -> failure(result)
        }

    private suspend fun chat(): LoadOutcome {
        // Ein Kind sieht den Chat nur nach der Einstellung seines Kontos; bei «aus» gibt es auch kein Widget dafür.
        when (val profile = programs.profile()) {
            is ApiResult.Ok -> profile.value.child?.let { if (!ChildRules.hasChat(it.chat)) return LoadOutcome.NoAccess }
            is ApiResult.Failure -> return failure(profile)
        }
        return when (val result = ChatApi(client).unread()) {
            is ApiResult.Ok -> LoadOutcome.Loaded(chatContent(result.value))
            is ApiResult.Failure -> failure(result)
        }
    }

    /** Das Lager des Widgets: das gewählte, sonst das einzige aktive. */
    private suspend fun camp(): Pair<Camp?, LoadOutcome?> =
        when (val result = CampApi(client).list()) {
            is ApiResult.Ok -> pickCamp(result.value.camps, choice) to null
            is ApiResult.Failure -> null to failure(result, campWidget = true)
        }

    private suspend fun campToday(): LoadOutcome {
        val (camp, failed) = camp()
        if (failed != null) return failed
        camp ?: return LoadOutcome.NoCamp
        // Ein Aufruf liefert Tag, Dienst, Zahl «Wichtig heute» (nie den Text, F-53) und die Zahlen der Aufgaben.
        val state = when (val result = CampApi(client).widget(camp.id)) {
            is ApiResult.Ok -> result.value
            is ApiResult.Failure -> return failure(result, campWidget = true)
        }
        val (day, _) = campDay(state.daysToStart, state.daysToEnd)
        // Die Wetterwarnung gehört zu den Lagertagen; fehlt das Recht oder das Netz, fehlt nur der Chip.
        val warning = if (day == null) null else {
            val weather = (LiveApi(client).weather(camp.id) as? ApiResult.Ok)?.value
            WeatherWarning.first(weather?.days?.firstOrNull { it.date == state.today }?.warnings.orEmpty())
        }
        return LoadOutcome.Loaded(campTodayContent(camp.id, state, warning))
    }

    private suspend fun tasks(): LoadOutcome {
        val (camp, failed) = camp()
        if (failed != null) return failed
        // Aufgaben gibt es für Lagerleitung und Leitung; für alle anderen Rollen ist das Widget ohne Rolle.
        if (camp == null || (camp.role != CampRole.LEADERSHIP && camp.role != CampRole.LEADER)) return LoadOutcome.NoCamp
        return when (val result = CampApi(client).widget(camp.id)) {
            is ApiResult.Ok -> tasksContent(camp.id, result.value)?.let { LoadOutcome.Loaded(it) } ?: LoadOutcome.NoCamp
            is ApiResult.Failure -> failure(result, campWidget = true)
        }
    }

    /**
     * Die Notfall-Zeilen: 144 und 1414 stehen immer da. Dazu kommen die ersten Kontakte des Lagers mit Nummer, ohne Netz aus der
     * verschlüsselten Kopie der App. Ein Fehler des Servers lässt die festen Nummern stehen (`LoadOutcome.Failed` bleibt bedienbar).
     */
    private suspend fun emergency(): LoadOutcome {
        val camps = CampApi(client).list()
        val camp = when (camps) {
            is ApiResult.Ok -> pickCamp(camps.value.camps, choice) ?: return LoadOutcome.NoCamp
            is ApiResult.Failure -> return if (camps.error == ApiError.NETWORK) offlineEmergency() else failure(camps, campWidget = true)
        }
        return when (val result = LiveApi(client).emergency(camp.id)) {
            is ApiResult.Ok -> LoadOutcome.Loaded(WidgetContent.Emergency(camp.id, emergencyLines(result.value.contacts)))
            is ApiResult.Failure -> if (result.error == ApiError.NETWORK) offlineEmergency() else LoadOutcome.Failed
        }
    }

    /** Ohne Netz: die Kopie des Notfalls auf dem Gerät (nur, was die App ohnehin für den Notfall speichert), sonst nur die festen Nummern. */
    private fun offlineEmergency(): LoadOutcome {
        val stored = cache ?: return LoadOutcome.Offline
        val camp = stored.load(CAMP_LIST_PATH)?.let { runCatching { CACHE_JSON.decodeFromString<CampList>(it.text) }.getOrNull() }
            ?.let { pickCamp(it.camps, choice) } ?: return LoadOutcome.Offline
        val emergency = stored.load("/api/v1/lager/${camp.id}/notfall")
            ?.let { runCatching { CACHE_JSON.decodeFromString<Emergency>(it.text) }.getOrNull() } ?: return LoadOutcome.Offline
        return LoadOutcome.Loaded(WidgetContent.Emergency(camp.id, emergencyLines(emergency.contacts), EmergencyNote.OFFLINE))
    }
}
