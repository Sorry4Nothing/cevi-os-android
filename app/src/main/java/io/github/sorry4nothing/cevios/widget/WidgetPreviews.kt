package io.github.sorry4nothing.cevios.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import io.github.sorry4nothing.cevios.programs.SWISS_ZONE
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Die Karten der Widget-Auswahl (Board W5): ab Android 15 zeichnet die App die Vorschau selbst, mit denselben Bausteinen wie das
 * Widget und erfundenen Beispieldaten (nie echte Daten, nie Namen von Personen). Davor zeigt die Auswahl eine feste Ansicht
 * (`previewLayout`, ab Android 12) und den Beschreibungssatz. Das System begrenzt, wie oft eine App Vorschauen setzen darf; ein
 * abgelehnter Aufruf schadet nicht.
 */
object WidgetPreviews {
    private val standAt = ZonedDateTime.of(2026, 12, 5, 14, 5, 0, 0, SWISS_ZONE)
    private val demoStand = Stand(Freshness.FRESH, standAt)

    /** Erfundene Beispiele: Die Titel der Programme sind Anlässe, keine Personen. */
    private val demo: Map<Class<out AppWidgetProvider>, Pair<WidgetKind, WidgetContent>> = mapOf(
        ProgramsWidget::class.java to (
            WidgetKind.PROGRAM to WidgetContent.Programs(
                listOf(
                    ProgramRow(
                        "demo", "Waldweihnacht vorbereiten", LocalDate.of(2026, 12, 12), "14:00", "Schulhaus Felsenau",
                        ProgramStatus(ProgramState.CHILDREN_OPEN, 1),
                    ),
                ),
            )
            ),
        CalendarWidget::class.java to (
            WidgetKind.CALENDAR to WidgetContent.Calendar(
                4,
                4,
                listOf(
                    CalendarRow("1", "Waldweihnacht vorbereiten", LocalDate.of(2026, 12, 12), "14:00"),
                    CalendarRow("2", "Kerzenziehen", LocalDate.of(2026, 12, 16), "14:00"),
                ),
            )
            ),
        CampTodayWidget::class.java to (
            WidgetKind.CAMP_TODAY to WidgetContent.CampToday("demo", 2, 14, -1, DutyLine("Küche", "07:00"), 2, WeatherWarning.THUNDER)
            ),
        TasksWidget::class.java to (WidgetKind.TASKS to WidgetContent.Tasks("demo", 3, 1, 0, null)),
        EmergencyWidget::class.java to (WidgetKind.EMERGENCY to WidgetContent.Emergency(null)),
        ChatWidget::class.java to (WidgetKind.CHAT to WidgetContent.Chat(3, 2)),
    )

    fun publish(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val manager = AppWidgetManager.getInstance(context)
        val renderer = WidgetRenderer(context)
        demo.forEach { (provider, entry) ->
            val (kind, content) = entry
            // Vorschau im Format 4×2 (Board W5), in der Schriftgrösse 1.
            val plan = layoutPlan(kind, 360, 172)
            runCatching {
                manager.setWidgetPreview(
                    ComponentName(context, provider),
                    AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                    renderer.render(kind, WidgetScreen.Showing(content, demoStand), plan, widgetId = 0),
                )
            }
        }
    }

    /** Für die Tests: der Inhalt jeder Vorschau, damit geprüft werden kann, dass er keine Namen trägt. */
    internal fun demoContents(): List<Pair<WidgetKind, WidgetContent>> = demo.values.toList()
}
