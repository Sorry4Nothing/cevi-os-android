package io.github.sorry4nothing.cevios.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.sorry4nothing.cevios.MainActivity
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.contacts.PhoneRules
import io.github.sorry4nothing.cevios.lager.SwissEmergency
import io.github.sorry4nothing.cevios.programs.SWISS_ZONE
import io.github.sorry4nothing.cevios.programs.weekdayLong
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val STAND_TIME = DateTimeFormatter.ofPattern("HH:mm")

/** Die Hauptzeile wächst bei grosser Schrift nur bis 34 statt 56 (Board, «Mittel bei 200 %»): 28 sp mal 1,21. */
private const val BIG_SP = 28f
private const val BIG_SMALL_SP = 22f
private const val BIG_MAX_GROWTH = 34f / 28f

/**
 * Baut aus einem [WidgetScreen] die RemoteViews. Alle Texte stammen aus Ressourcen, alle Farben aus den Layouts (sie folgen so dem Thema
 * des Systems), nichts ist als Farbwert eingebrannt. Jede Fläche mit Ziel trägt eine Beschreibung als ganzer Satz. Titel von Aufgaben,
 * Texte aus dem Lager und Namen von Personen gibt es im Modell nicht, also auch hier nicht.
 */
class WidgetRenderer(private val context: Context) {
    fun render(kind: WidgetKind, screen: WidgetScreen, plan: LayoutPlan, widgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_frame)
        views.setTextViewText(R.id.widget_name, context.getString(nameOf(kind)))
        views.removeAllViews(R.id.widget_content)
        views.removeAllViews(R.id.widget_stand)
        val name = context.getString(nameOf(kind))
        val describe = when (screen) {
            is WidgetScreen.Showing -> showing(views, kind, screen, plan, widgetId)
            is WidgetScreen.LockScreen -> lockScreen(views, screen, plan)
            WidgetScreen.Placeholder -> {
                views.addView(R.id.widget_content, RemoteViews(context.packageName, R.layout.widget_bars))
                context.getString(R.string.widget_loading)
            }
            is WidgetScreen.NeverOpened -> message(views, R.string.widget_offline_no_data)
            WidgetScreen.SignedOut -> message(views, signedOutText(kind), foot = R.string.widget_foot_open_app to R.drawable.ic_info)
            WidgetScreen.Locked -> message(views, R.string.widget_locked, foot = R.string.widget_foot_locked to R.drawable.ic_lock)
            WidgetScreen.NoCamp -> message(views, R.string.widget_no_camp, foot = R.string.widget_foot_open_app to R.drawable.ic_info)
            WidgetScreen.NoAccess -> message(views, R.string.widget_no_access)
            WidgetScreen.Failed -> message(views, R.string.widget_error, foot = R.string.widget_foot_retry to R.drawable.ic_refresh)
        }
        // Die Fläche trägt den ganzen Satz (Name und Inhalt); Zeilen mit eigenem Ziel haben ihren eigenen.
        views.setContentDescription(R.id.widget_root, if (describe.startsWith(name) || screen is WidgetScreen.Placeholder) describe else "$name. $describe")
        // Die ganze Fläche öffnet das Ziel; «Fehler» lädt neu; ohne Ziel die App.
        views.setOnClickPendingIntent(R.id.widget_root, open(kind, widgetId, screenTarget(kind, screen)))
        return views
    }

    // ---- Inhalt ----

    private fun showing(views: RemoteViews, kind: WidgetKind, screen: WidgetScreen.Showing, plan: LayoutPlan, widgetId: Int): String {
        val content = screen.content
        if (content is WidgetContent.Emergency) return emergency(views, content, plan, widgetId)
        // Ohne Netz oder veraltet: der Satz und die Zeit statt des Inhalts. Nie ein alter Stand, der wie ein frischer aussieht.
        if (screen.stand.freshness != Freshness.FRESH) {
            val text = if (screen.stand.freshness == Freshness.OFFLINE) R.string.widget_offline else R.string.widget_stale
            return message(views, text, stand = screen.stand)
        }
        val sentence = when (content) {
            is WidgetContent.Programs -> programs(views, content, plan)
            is WidgetContent.Calendar -> calendar(views, content, plan, widgetId)
            is WidgetContent.CampToday -> campToday(views, content, plan, widgetId)
            is WidgetContent.Tasks -> tasks(views, content, plan)
            is WidgetContent.Chat -> chat(views, content, plan)
            is WidgetContent.Emergency -> ""
        }
        foot(views, standText(screen.stand), standIcon(screen.stand))
        return sentence
    }

    private fun programs(views: RemoteViews, content: WidgetContent.Programs, plan: LayoutPlan): String {
        val program = content.rows.firstOrNull() ?: return empty(views, R.string.widget_empty_programs)
        val hero = hero(plan)
        hero.setTextViewText(R.id.hero_big, whenBig(program.date, program.time))
        hero.setViewVisibility(R.id.hero_title, View.VISIBLE)
        hero.setTextViewText(R.id.hero_title, program.title)
        if (plan.showOptions) {
            if (plan.showPlace && program.place != null) optionText(hero, program.place, muted = true)
            program.status?.let { status -> chips(hero, listOf(statusChip(status))) }
        }
        views.addView(R.id.widget_content, hero)
        val place = if (program.place != null && plan.showPlace) context.getString(R.string.widget_a11y_program_place, program.place) else ""
        val status = program.status?.let { " " + statusText(it) + "." }.orEmpty()
        return context.getString(R.string.widget_a11y_program, program.title, spokenWhen(program.date, program.time), place, status)
    }

    private fun calendar(views: RemoteViews, content: WidgetContent.Calendar, plan: LayoutPlan, widgetId: Int): String {
        if (content.isEmpty) return empty(views, R.string.widget_empty_programs)
        val rows = content.rows.take(plan.rows)
        rows.forEachIndexed { i, entry ->
            val row = RemoteViews(context.packageName, R.layout.widget_row_when)
            row.setTextViewText(R.id.row_day, entry.date?.let(::dayShort).orEmpty())
            row.setTextViewText(R.id.row_time, entry.time ?: context.getString(R.string.time_list_all_day))
            row.setTextViewText(R.id.row_title, entry.title)
            if (i > 0) row.setViewVisibility(R.id.row_divider, View.VISIBLE)
            row.setContentDescription(R.id.row_root, context.getString(R.string.widget_a11y_row, "${entry.title}, ${spokenWhen(entry.date, entry.time)}"))
            row.setOnClickPendingIntent(R.id.row_root, open(WidgetKind.CALENDAR, widgetId, WidgetTarget.Program(entry.id)))
            views.addView(R.id.widget_content, row)
        }
        val first = rows.first()
        val count = context.resources.getQuantityString(R.plurals.widget_a11y_calendar_count, content.total, content.total)
        return context.getString(R.string.widget_a11y_calendar, count, first.title, spokenWhen(first.date, first.time))
    }

    private fun campToday(views: RemoteViews, content: WidgetContent.CampToday, plan: LayoutPlan, widgetId: Int): String {
        val day = content.day
        if (day == null) {
            val text = when {
                content.daysToStart > 1 -> context.getString(R.string.widget_camp_in_days, content.daysToStart)
                content.daysToStart == 1 -> context.getString(R.string.widget_camp_tomorrow)
                else -> context.getString(R.string.widget_camp_over)
            }
            views.addView(R.id.widget_content, messageView(text))
            return text
        }
        val dayText = context.getString(R.string.widget_day_of, day, content.days)
        val hero = hero(plan)
        hero.setTextViewText(R.id.hero_big, dayText)
        val weather = content.weather?.let { warning ->
            context.getString(weatherText(warning))
        }
        val dutyText = content.duty?.let { duty ->
            if (duty.time != null) context.getString(R.string.widget_duty_line, duty.title, duty.time) else context.getString(R.string.widget_duty_line_plain, duty.title)
        }
        val importantText = content.important?.takeIf { it > 0 }?.let { context.getString(R.string.widget_important_count, it) }
        if (plan.showOptions) {
            weather?.let { chips(hero, listOf(R.layout.widget_chip_warn to it)) }
            if (plan.showExtras) {
                dutyText?.let { optionText(hero, it) }
                importantText?.let { optionText(hero, it) }
            }
        }
        views.addView(R.id.widget_content, hero)
        if (plan.showExtras) {
            // Der Weg zum Notfall ist ein eigener Knopf; er öffnet die Notfall-Seite des Lagers.
            val button = RemoteViews(context.packageName, R.layout.widget_dial_row)
            button.setTextViewText(R.id.dial_label, context.getString(R.string.widget_emergency_button))
            button.setImageViewResource(R.id.dial_icon, R.drawable.ic_warning)
            button.setContentDescription(R.id.dial_root, context.getString(R.string.widget_a11y_emergency_button))
            button.setOnClickPendingIntent(R.id.dial_root, open(WidgetKind.CAMP_TODAY, widgetId, WidgetTarget.CampEmergency(content.campId)))
            views.addView(R.id.widget_content, button)
        }
        val parts = listOfNotNull(weather, dutyText, importantText).joinToString("") { context.getString(R.string.widget_a11y_camp_part, it) }
        return context.getString(R.string.widget_a11y_camp, dayText, parts)
    }

    private fun tasks(views: RemoteViews, content: WidgetContent.Tasks, plan: LayoutPlan): String {
        if (content.isEmpty) {
            empty(views, R.string.widget_empty_tasks, title = true)
            return context.getString(R.string.widget_a11y_tasks_empty)
        }
        val hero = hero(plan)
        hero.setTextViewText(R.id.hero_big, context.getString(R.string.widget_tasks_open, content.open))
        if (plan.showOptions && content.overdue > 0) chips(hero, listOf(R.layout.widget_chip_error to context.getString(R.string.widget_overdue, content.overdue)))
        views.addView(R.id.widget_content, hero)
        if (plan.showExtras) {
            // Nur Zahlen und ein Datum, nie ein Aufgabentitel (F-53): Titel könnten Namen enthalten.
            val lines = listOfNotNull(
                content.dueToday.takeIf { it > 0 }?.let { context.getString(R.string.widget_tasks_today, it) },
                content.nextDue?.let { context.getString(R.string.widget_tasks_next, dayShort(it)) },
            )
            lines.forEach { line ->
                val row = RemoteViews(context.packageName, R.layout.widget_row_text)
                row.setTextViewText(R.id.row_text, line)
                row.setViewVisibility(R.id.row_divider, View.VISIBLE)
                views.addView(R.id.widget_content, row)
            }
        }
        return context.getString(R.string.widget_a11y_tasks, content.open, content.overdue)
    }

    private fun chat(views: RemoteViews, content: WidgetContent.Chat, plan: LayoutPlan): String {
        if (content.isEmpty) {
            empty(views, R.string.widget_empty_chat, title = true)
            return context.getString(R.string.widget_a11y_chat_none)
        }
        val hero = hero(plan)
        hero.setTextViewText(R.id.hero_big, content.unread.toString())
        hero.setViewVisibility(R.id.hero_sub, View.VISIBLE)
        val unit = context.resources.getQuantityString(R.plurals.widget_chat_messages, content.unread)
        val chats = context.resources.getQuantityString(R.plurals.widget_chat_chats, content.chats, content.chats)
        hero.setTextViewText(R.id.hero_sub, "$unit $chats")
        views.addView(R.id.widget_content, hero)
        return context.resources.getQuantityString(R.plurals.widget_a11y_chat, content.unread, content.unread)
    }

    /** Der Notfall: jede Zeile ein Anruf; die Nummern stehen nur in der Beschriftung der festen Zeilen und werden sonst nie gezeigt. */
    private fun emergency(views: RemoteViews, content: WidgetContent.Emergency, plan: LayoutPlan, widgetId: Int): String {
        val lines = buildList {
            add(DialSpec(context.getString(R.string.widget_call_ambulance), SwissEmergency.AMBULANCE, strong = true))
            add(DialSpec(context.getString(R.string.widget_call_rega), SwissEmergency.RESCUE_FLIGHT, strong = true))
            content.extra.forEach { add(DialSpec(it.role, it.number, strong = false)) }
        }.take(plan.rows)
        lines.forEach { line ->
            val row = RemoteViews(context.packageName, R.layout.widget_dial_row)
            row.setTextViewText(R.id.dial_label, line.label)
            if (!line.strong) {
                row.setInt(R.id.dial_root, "setBackgroundResource", R.drawable.widget_sos_neutral)
            }
            val ink = context.getColor(if (line.strong) R.color.widget_no_text else R.color.widget_text)
            row.setTextColor(R.id.dial_label, ink)
            row.setInt(R.id.dial_icon, "setColorFilter", ink)
            row.setContentDescription(R.id.dial_root, context.getString(R.string.widget_a11y_call, line.label))
            row.setOnClickPendingIntent(R.id.dial_root, open(WidgetKind.EMERGENCY, widgetId, WidgetTarget.Call(line.number)))
            views.addView(R.id.widget_content, row)
        }
        if (!plan.compact) {
            when (content.note) {
                EmergencyNote.OFFLINE -> foot(views, context.getString(R.string.widget_foot_emergency_offline), R.drawable.ic_offline)
                EmergencyNote.NO_CAMP -> foot(views, context.getString(R.string.widget_foot_emergency_no_camp), R.drawable.ic_info)
                EmergencyNote.NONE -> Unit
            }
        }
        return context.getString(R.string.widget_a11y_emergency)
    }

    /** Auf dem Sperrbildschirm: nur Art, Zeit und Zähler; der Satz zum Öffnen steht in der Beschreibung. */
    private fun lockScreen(views: RemoteViews, screen: WidgetScreen.LockScreen, plan: LayoutPlan): String {
        val redacted = screen.redacted
        val hero = hero(plan)
        val sentence: String
        when (redacted.kind) {
            WidgetKind.PROGRAM -> {
                val (date, time) = redacted.whens.firstOrNull() ?: return empty(views, R.string.widget_empty_programs)
                val text = whenBig(date, time)
                hero.setTextViewText(R.id.hero_big, text)
                sentence = context.getString(R.string.widget_a11y_program_lock, spokenWhen(date, time))
            }
            WidgetKind.CALENDAR -> {
                val count = redacted.counter ?: 0
                hero.setTextViewText(R.id.hero_big, count.toString())
                val label = context.resources.getQuantityString(R.plurals.widget_calendar_30, count)
                hero.setViewVisibility(R.id.hero_sub, View.VISIBLE)
                hero.setTextViewText(R.id.hero_sub, label)
                sentence = context.getString(R.string.widget_a11y_calendar_lock, "$count $label")
            }
            WidgetKind.CAMP_TODAY -> {
                val day = redacted.day ?: return empty(views, R.string.widget_camp_over)
                val text = context.getString(R.string.widget_day_of, day, redacted.days ?: day)
                hero.setTextViewText(R.id.hero_big, text)
                val important = redacted.counter?.takeIf { it > 0 }?.let { context.getString(R.string.widget_important_count, it) }
                important?.let { hero.setViewVisibility(R.id.hero_sub, View.VISIBLE); hero.setTextViewText(R.id.hero_sub, it) }
                sentence = listOfNotNull(text, important).joinToString(". ") + ". " + context.getString(R.string.widget_locked)
            }
            WidgetKind.TASKS -> {
                val open = redacted.counter ?: 0
                if (open == 0) return empty(views, R.string.widget_empty_tasks, title = true)
                hero.setTextViewText(R.id.hero_big, context.getString(R.string.widget_tasks_open, open))
                val overdue = redacted.secondary?.takeIf { it > 0 }?.let { context.getString(R.string.widget_overdue, it) }
                overdue?.let { hero.setViewVisibility(R.id.hero_sub, View.VISIBLE); hero.setTextViewText(R.id.hero_sub, it) }
                sentence = context.getString(R.string.widget_a11y_tasks, open, redacted.secondary ?: 0)
            }
            WidgetKind.CHAT -> {
                val unread = redacted.counter ?: 0
                if (unread == 0) return empty(views, R.string.widget_empty_chat, title = true)
                hero.setTextViewText(R.id.hero_big, unread.toString())
                hero.setViewVisibility(R.id.hero_sub, View.VISIBLE)
                hero.setTextViewText(R.id.hero_sub, context.getString(R.string.widget_unread))
                sentence = context.getString(R.string.widget_a11y_chat_lock, unread)
            }
            WidgetKind.EMERGENCY -> return ""
        }
        views.addView(R.id.widget_content, hero)
        foot(views, standText(screen.stand), standIcon(screen.stand))
        return sentence
    }

    // ---- Bausteine ----

    /** Die Hauptzeile in der Grösse des Entwurfs: klein 22 sp, sonst 28 sp, bei grosser Schrift höchstens 34. */
    private fun hero(plan: LayoutPlan): RemoteViews {
        val hero = RemoteViews(context.packageName, R.layout.widget_hero)
        val base = if (plan.size == SizeClass.SMALL) BIG_SMALL_SP else BIG_SP
        val scale = context.resources.configuration.fontScale.coerceIn(1f, 2f)
        hero.setTextViewTextSize(R.id.hero_big, TypedValue.COMPLEX_UNIT_DIP, base * minOf(scale, BIG_MAX_GROWTH))
        return hero
    }

    private fun optionText(hero: RemoteViews, text: String, muted: Boolean = false) {
        val line = RemoteViews(context.packageName, R.layout.widget_option_text)
        line.setTextViewText(R.id.option_text, text)
        if (muted) line.setTextColor(R.id.option_text, context.getColor(R.color.widget_muted))
        hero.addView(R.id.hero_option, line)
    }

    private fun chips(hero: RemoteViews, chips: List<Pair<Int, String>>) {
        val row = RemoteViews(context.packageName, R.layout.widget_option_chips)
        chips.forEach { (layout, text) ->
            val chip = RemoteViews(context.packageName, layout)
            chip.setTextViewText(R.id.chip_text, text)
            row.addView(R.id.chips, chip)
        }
        hero.addView(R.id.hero_option, row)
    }

    private fun messageView(text: String): RemoteViews {
        val message = RemoteViews(context.packageName, R.layout.widget_message)
        message.setTextViewText(R.id.msg_text, text)
        return message
    }

    /** «Leer»: ein Satz in Titelschrift (Boards W6 und W8) oder in Fliesschrift (W1, W2 und W3); der Stand steht in der Fusszeile. */
    private fun empty(views: RemoteViews, @StringRes text: Int, title: Boolean = false): String {
        if (title) {
            val hero = RemoteViews(context.packageName, R.layout.widget_hero)
            hero.setViewVisibility(R.id.hero_big, View.GONE)
            hero.setViewVisibility(R.id.hero_title, View.VISIBLE)
            hero.setTextViewText(R.id.hero_title, context.getString(text))
            views.addView(R.id.widget_content, hero)
        } else {
            views.addView(R.id.widget_content, messageView(context.getString(text)))
        }
        return context.getString(text)
    }

    /** Ein Satz statt des Inhalts; `foot` oder `stand` sagen darunter, was das Tippen tut oder von wann der Stand ist. */
    private fun message(views: RemoteViews, @StringRes text: Int, foot: Pair<Int, Int>? = null, stand: Stand? = null): String {
        views.addView(R.id.widget_content, messageView(context.getString(text)))
        foot?.let { (label, icon) -> foot(views, context.getString(label), icon) }
        stand?.let { foot(views, standText(it), standIcon(it)) }
        val sentence = context.getString(text)
        return if (stand != null) sentence + " " + standText(stand) + "." else sentence
    }

    private fun foot(views: RemoteViews, text: String, @DrawableRes icon: Int) {
        val line = RemoteViews(context.packageName, R.layout.widget_foot)
        line.setTextViewText(R.id.foot_text, text)
        line.setImageViewResource(R.id.foot_icon, icon)
        views.addView(R.id.widget_stand, line)
    }

    private fun standIcon(stand: Stand): Int = when (stand.freshness) {
        Freshness.FRESH -> R.drawable.ic_clock
        Freshness.OFFLINE -> R.drawable.ic_offline
        Freshness.STALE -> R.drawable.ic_warning
    }

    /** «Stand 14:05», ohne Netz «Stand von 09:12», von gestern «Stand von gestern, 18:40»: nie ein alter Stand, der frisch wirkt. */
    private fun standText(stand: Stand): String {
        val time = stand.at.format(STAND_TIME)
        if (stand.freshness == Freshness.FRESH) return context.getString(R.string.widget_stand, time)
        return when (standDay(stand.at, ZonedDateTime.now(SWISS_ZONE))) {
            StandDay.TODAY -> context.getString(R.string.widget_stand_since, time)
            StandDay.YESTERDAY -> context.getString(R.string.widget_stand_yesterday, time)
            StandDay.EARLIER -> context.getString(R.string.widget_stand_earlier, dayShort(stand.at.toLocalDate()), time)
        }
    }

    private fun statusChip(status: ProgramStatus): Pair<Int, String> = when (status.state) {
        ProgramState.CHILDREN_OPEN -> R.layout.widget_chip_open to statusText(status)
        ProgramState.YOU_OPEN -> R.layout.widget_chip_open to statusText(status)
        ProgramState.CHILDREN_NO, ProgramState.YOU_NO -> R.layout.widget_chip_no to statusText(status)
        ProgramState.ALL_YES, ProgramState.YOU_YES -> R.layout.widget_chip_yes to statusText(status)
    }

    private fun statusText(status: ProgramStatus): String = when (status.state) {
        ProgramState.CHILDREN_OPEN -> countText(R.string.widget_status_open_one_long, R.string.widget_status_open_many_long, status.count)
        ProgramState.YOU_OPEN -> context.getString(R.string.widget_status_you_open)
        ProgramState.CHILDREN_NO -> countText(R.string.widget_status_no_one, R.string.widget_status_no_many, status.count)
        ProgramState.YOU_NO -> context.getString(R.string.widget_status_you_no)
        ProgramState.ALL_YES -> context.getString(R.string.widget_status_all_yes)
        ProgramState.YOU_YES -> context.getString(R.string.widget_status_you_yes)
    }

    private fun countText(@StringRes one: Int, @StringRes many: Int, count: Int) =
        if (count == 1) context.getString(one) else context.getString(many, count)

    private fun weatherText(warning: WeatherWarning): Int = when (warning) {
        WeatherWarning.THUNDER -> R.string.weather_thunder
        WeatherWarning.GUSTS -> R.string.weather_gusts
        WeatherWarning.HEAT -> R.string.weather_heat
        WeatherWarning.RAIN -> R.string.weather_rain
    }

    @StringRes
    private fun signedOutText(kind: WidgetKind): Int = when (kind) {
        WidgetKind.PROGRAM -> R.string.widget_signed_out_programs
        WidgetKind.CALENDAR -> R.string.widget_signed_out_calendar
        WidgetKind.CAMP_TODAY -> R.string.widget_signed_out_camp
        WidgetKind.TASKS -> R.string.widget_signed_out_tasks
        WidgetKind.EMERGENCY -> R.string.widget_signed_out_programs
        WidgetKind.CHAT -> R.string.widget_signed_out_chat
    }

    private fun spokenWhen(date: LocalDate?, time: String?): String {
        date ?: return ""
        val day = "${weekdayLong(date)}, ${date.dayOfMonth}. ${date.month.getDisplayName(TextStyle.FULL, Locale.GERMAN)}"
        return if (time != null) "$day, $time" else day
    }

    /**
     * Öffnet die App mit dem Ziel (derselbe Weg wie das Tippen auf einen Push, auch beim Kaltstart), wählt eine Nummer (die Person tippt
     * in der Telefon-App selbst auf «Anrufen»), lädt das Widget neu oder öffnet die App dort, wo die Person zuletzt war.
     */
    private fun open(kind: WidgetKind, widgetId: Int, target: WidgetTarget?): PendingIntent = when (target) {
        is WidgetTarget.Call -> PendingIntent.getActivity(
            context,
            0,
            Intent(Intent.ACTION_DIAL, Uri.parse(PhoneRules.dialUri(target.number))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        WidgetTarget.Retry -> PendingIntent.getBroadcast(
            context,
            widgetId,
            Intent(context, WidgetProvider.providerOf(kind))
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId)),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        else -> openApp(widgetId, target as WidgetTarget.InApp?)
    }

    private fun openApp(widgetId: Int, target: WidgetTarget.InApp?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        var key = "app"
        if (target != null) {
            val (type, id) = intentExtras(target)
            intent.putExtra("typ", type)
            if (id != null) intent.putExtra("id", id)
            key = "$type/${id.orEmpty()}"
        }
        // Eigene Adresse je Widget und Ziel: Sonst überschriebe ein PendingIntent den anderen (Extras zählen nicht).
        intent.data = Uri.parse("cevios-widget://$widgetId/${Uri.encode(key)}")
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun nameOf(kind: WidgetKind) = when (kind) {
        WidgetKind.PROGRAM -> R.string.widget_name_programs
        WidgetKind.CALENDAR -> R.string.widget_name_calendar
        WidgetKind.CAMP_TODAY -> R.string.widget_name_camp
        WidgetKind.TASKS -> R.string.widget_name_tasks
        WidgetKind.EMERGENCY -> R.string.widget_name_emergency
        WidgetKind.CHAT -> R.string.widget_name_chat
    }

    private class DialSpec(val label: String, val number: String, val strong: Boolean)
}
