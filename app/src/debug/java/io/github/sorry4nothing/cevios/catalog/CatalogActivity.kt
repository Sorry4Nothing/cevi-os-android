package io.github.sorry4nothing.cevios.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.ui.ActionBar
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.Avatar
import io.github.sorry4nothing.cevios.ui.BubbleState
import io.github.sorry4nothing.cevios.ui.BusyOverlay
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.CeviCheckbox
import io.github.sorry4nothing.cevios.ui.CeviProgress
import io.github.sorry4nothing.cevios.ui.CeviRadio
import io.github.sorry4nothing.cevios.ui.CeviSwitch
import io.github.sorry4nothing.cevios.ui.ChatBubble
import io.github.sorry4nothing.cevios.ui.ChatReadOnlyNote
import io.github.sorry4nothing.cevios.ui.CheckRow
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ConflictActions
import io.github.sorry4nothing.cevios.ui.ConflictCompare
import io.github.sorry4nothing.cevios.ui.ConflictField
import io.github.sorry4nothing.cevios.ui.CountBadge
import io.github.sorry4nothing.cevios.ui.DangerButton
import io.github.sorry4nothing.cevios.ui.DashedButton
import io.github.sorry4nothing.cevios.ui.DaySeparator
import io.github.sorry4nothing.cevios.ui.DetailSkeleton
import io.github.sorry4nothing.cevios.ui.Destination
import io.github.sorry4nothing.cevios.ui.DotMark
import io.github.sorry4nothing.cevios.ui.EmptyState
import io.github.sorry4nothing.cevios.ui.ErrorInContent
import io.github.sorry4nothing.cevios.ui.ErrorPage
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.ListRow
import io.github.sorry4nothing.cevios.ui.LabeledTextField
import io.github.sorry4nothing.cevios.ui.LoadingSkeleton
import io.github.sorry4nothing.cevios.ui.MainScaffold
import io.github.sorry4nothing.cevios.ui.MaybeSentBanner
import io.github.sorry4nothing.cevios.ui.ModeSwitch
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OpenDutiesChip
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.ProfileEntry
import io.github.sorry4nothing.cevios.ui.ProfileButton
import io.github.sorry4nothing.cevios.ui.RadioRow
import io.github.sorry4nothing.cevios.ui.RoundButton
import io.github.sorry4nothing.cevios.ui.RowSkeleton
import io.github.sorry4nothing.cevios.ui.RsvpCard
import io.github.sorry4nothing.cevios.ui.ScheduleSlot
import io.github.sorry4nothing.cevios.ui.SearchField
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.StageLogo
import io.github.sorry4nothing.cevios.ui.StandBar
import io.github.sorry4nothing.cevios.ui.StandChip
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.SwitchRow
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.TileRow
import io.github.sorry4nothing.cevios.ui.TimelineDay
import io.github.sorry4nothing.cevios.ui.TimelineMonth
import io.github.sorry4nothing.cevios.ui.ToggleRow
import io.github.sorry4nothing.cevios.ui.UndoBanner
import io.github.sorry4nothing.cevios.ui.KanbanMoveButton
import io.github.sorry4nothing.cevios.ui.KanbanSection
import io.github.sorry4nothing.cevios.ui.ActionRowsSheet
import io.github.sorry4nothing.cevios.ui.CeviMenu
import io.github.sorry4nothing.cevios.ui.CeviSheet
import io.github.sorry4nothing.cevios.ui.ConfirmDialog
import io.github.sorry4nothing.cevios.ui.MenuItem
import io.github.sorry4nothing.cevios.ui.SheetAction
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.theme.CeviTheme
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * Der Katalog der Bausteine: jeder Baustein des Design Systems mit seinen Zuständen, in Nacht und Tag und bei normaler Schrift
 * und bei 200 %. Nur in Debug-Fassungen; er gelangt nicht in die Release-App. Die Namen sind erfundene Demo-Namen.
 */
class CatalogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { Catalog() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Catalog() {
    var dark by rememberSaveable { mutableStateOf(true) }
    var large by rememberSaveable { mutableStateOf(false) }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, if (large) 2f else 1f)) {
        CeviTheme(dark) {
            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).safeDrawingPadding()) {
                FlowRow(Modifier.padding(Spacing.s3), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                    PickPill("Nacht", dark, { dark = true })
                    PickPill("Tag", !dark, { dark = false })
                    PickPill("Schrift 200 %", large, { large = !large })
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5, vertical = Spacing.s3),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s6),
                ) { CatalogSections() }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogSections() {
    var pickA by rememberSaveable { mutableStateOf(true) }
    var switchOn by rememberSaveable { mutableStateOf(true) }
    var text by rememberSaveable { mutableStateOf("Kerzenziehen") }
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(true) }
    val none = {}

    Section("Knopf") {
        PrimaryButton("Zusage senden", none)
        PrimaryButton("Zusage senden", none, loading = true, loadingText = "Wird gesendet …")
        PrimaryButton("Senden", none, enabled = false)
        OutlinedPillButton("Nochmals versuchen", none, icon = R.drawable.ic_refresh)
        OutlinedPillButton("Nochmals versuchen", none, enabled = false)
        TextActionButton("Abbrechen", none)
        DashedButton("Einzelchat starten", none, icon = R.drawable.ic_plus)
        DangerButton("Löschen", none)
    }
    Section("Rundknopf, Profil-Knopf, Bereichspille") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            RoundButton(HeaderButton(R.drawable.ic_back, "Zurück zu Programme", none))
            RoundButton(HeaderButton(R.drawable.ic_more_horizontal, "Weitere Aktionen zu Waldspiel", none))
            ProfileButton(ProfileEntry("Mara", null, news = false, onClick = none))
            ProfileButton(ProfileEntry("Mara", null, news = true, onClick = none))
        }
    }
    Section("Kopf") {
        Header(
            title = "Programme", subtitle = "Cevi Stäfa-Hombrechtikon",
            mode = ModeSwitch("Programme", "Lager", news = true, icon = R.drawable.ic_calendar, onClick = none),
            profile = ProfileEntry("Mara", null, news = true, onClick = none),
        )
        Header(title = "Waldweihnacht", back = HeaderButton(R.drawable.ic_back, "Zurück zu Programme", none), profile = ProfileEntry("Mara", null, false, none), titleStyle = MaterialTheme.typography.headlineMedium)
    }
    Section("Dock") {
        MainScaffold(Destination.PROGRAMS, {}, unread = 3, destinations = Destination.PROGRAM) { Column(Modifier.height(1.dp)) {} }
    }
    Section("Chip, Marke") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            StatusChip(ChipKind.YES, "Du kommst")
            StatusChip(ChipKind.NO, "Du kommst nicht")
            StatusChip(ChipKind.PENDING, "Noch offen")
            StatusChip(ChipKind.AGE_GROUP, "Wölfe")
            StatusChip(ChipKind.WAITING)
            StatusChip(ChipKind.SENT)
            StatusChip(ChipKind.CONFLICT)
            StatusChip(ChipKind.REJECTED)
            StandChip("14:05")
            StatusChip(ChipKind.INFO, "Hinweis")
            OpenDutiesChip(2)
            CountBadge("3")
            CountBadge("99+")
            DotMark()
        }
    }
    Section("Pille, Schalter und Auswahl") {
        FlowRow(Modifier.pickGroup("Stufe"), horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            PickPill("Wölfe", pickA, { pickA = true })
            PickPill("Biber", !pickA, { pickA = false })
            PickPill("Gesperrt", false, none, enabled = false)
        }
        ListGroup {
            SwitchRow(R.drawable.ic_bell, "Mitteilungen", "Push auf dieses Telefon", switchOn, true) { switchOn = it }
            ListDivider()
            ToggleRow("Nur Neuigkeiten", !switchOn, { switchOn = !it })
            ListDivider()
            CheckRow("Küche", "Lea", switchOn, { switchOn = !switchOn })
            RadioRow("Dunkel", null, !pickA, { pickA = !pickA })
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) { CeviSwitch(true); CeviSwitch(false); CeviCheckbox(true); CeviCheckbox(false); CeviRadio(true); CeviRadio(false) }
    }
    Section("Zusage") {
        RsvpCard("Lia", "Kommt Lia?", null, true, false, null, null, "Die Anmeldung ist geschlossen.", {})
        RsvpCard("Lia", "Kommt Lia?", "ja", true, false, null, "14:32", "Die Anmeldung ist geschlossen.", {})
        RsvpCard("Noe", "Kommt Noe?", "nein", false, false, null, null, "Die Anmeldung ist geschlossen.", {})
    }
    Section("Karte, Listenzeile") {
        CeviCard(onClick = none) {
            Text("Sa 12.12., 14:00 bis 17:00", style = MaterialTheme.typography.titleLarge)
            Text("Waldweihnacht vorbereiten", style = MaterialTheme.typography.titleMedium)
            Text("Treffpunkt Schulhaus", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ListGroup {
            ListRow(R.drawable.ic_profile, "Mara Demo", value = "Leitung", onClick = none, chevron = true)
            ListDivider()
            ListRow(R.drawable.ic_lock, "Passwort ändern", subtitle = "Zuletzt im Juni", onClick = none, loading = true)
            ListDivider()
            ListRow(R.drawable.ic_logout, "Abmelden", onClick = none, danger = true)
        }
        TileRow(R.drawable.ic_tent, "Lager-Check", none, mark = { DotMark() })
    }
    Section("Textfeld, Suche") {
        LabeledTextField("Titel", text, { text = it }, 300, Modifier.fillMaxWidth(), required = true, showCounter = true)
        LabeledTextField("Titel", "", {}, 300, Modifier.fillMaxWidth(), error = "Der Titel fehlt. Gib einen Titel ein.")
        LabeledTextField("Name", "Mara Demo", {}, 300, Modifier.fillMaxWidth(), enabled = false, hint = "Ändere es im Profil.")
        SearchField(query, { query = it }, "Name suchen")
    }
    Section("Banner, Stand-Leiste") {
        NoticeBanner(NoticeKind.INFO, "Bitte keine Gesundheitsdaten eintragen.")
        NoticeBanner(NoticeKind.SUCCESS, "Dein Passwort ist gespeichert.")
        NoticeBanner(NoticeKind.WARNING, "Die Anmeldung schliesst am Freitag.")
        NoticeBanner(NoticeKind.ERROR, "Speichern ging nicht. Deine Eingabe ist noch da.")
        UndoBanner("Profilbild entfernt.", none, none)
        MaybeSentBanner("Vielleicht angekommen. Prüfe, ob es geklappt hat.", none, none)
        ActionBanner(NoticeKind.ERROR, "Senden ging nicht.", "Nochmals versuchen", none, none)
        StandBar("Ohne Netz, Stand von 14:05", R.drawable.ic_cloud_off, onClick = none)
    }
    Section("Zustandsseite (Fehler je Art)") {
        ErrorPage.entries.forEach { page ->
            Column(Modifier.height(420.dp)) {
                ErrorState(ApiError.UNKNOWN, none, onToPrograms = none, onSignIn = none, onUpdate = none, retryAfterSeconds = 30, page = page)
            }
        }
        Column(Modifier.height(380.dp)) { EmptyState(R.drawable.ic_calendar, "Keine Termine für dich", "Sobald ein Programm da ist, steht es hier.", actionLabel = "Aktualisieren", onAction = none) }
        ErrorInContent("Die Anlässe sind nicht geladen", "Der Rest der Seite geht weiter.", none)
    }
    Section("Skelett (ohne Schimmer)") {
        CardSkeleton("Wird geladen", count = 2)
        RowSkeleton("Wird geladen", count = 2)
        DetailSkeleton("Wird geladen")
        LoadingSkeleton("Wird geladen")
    }
    Section("Sperrschicht") {
        Column(Modifier.height(240.dp)) { BusyOverlay(true, "Wird gesendet …") { Text("Inhalt darunter") } }
    }
    Section("Dialog, Blatt, Menü (Beispiele als Katalog-Blätter)") {
        Windows()
    }
    Section("Aktionsleiste") {
        ActionBar("Noe anmelden", none, note = "Du bekommst keine E-Mail.")
    }
    Section("Zeitleiste, Raster") {
        TimelineMonth("Dezember")
        TimelineDay("Sa", "12", "Samstag, 12. Dezember", isLast = false) { CeviCard { Text("Waldweihnacht vorbereiten") } }
        TimelineDay("Sa", "19", "Samstag, 19. Dezember", isLast = true) { CeviCard { Text("Waldweihnacht") } }
        ScheduleSlot("08:30") { CeviCard { Text("Frühstück") } }
    }
    Section("Chat") {
        DaySeparator("Heute")
        ChatBubble("Wer bringt die Laternen mit?", own = false, time = "14:02", author = "Lea, Leitung")
        ChatBubble("Ich bringe sie.", own = true, time = "14:03", state = BubbleState.SENT)
        ChatBubble("Und die Kerzen auch.", own = true, time = "14:04", state = BubbleState.WAITING)
        ChatBubble("Ich schaue nach.", own = true, time = "14:05", state = BubbleState.NOT_SENT, onRetry = none)
        ChatReadOnlyNote("Du kannst hier mitlesen, aber nicht schreiben.")
    }
    Section("Konflikt") {
        ConflictCompare(
            listOf(ConflictField("Titel", "Küche putzen", "Küche aufräumen", true), ConflictField("Frist", "Fr 11.12.", "Fr 11.12.", false)),
            mineMeta = "Deine Änderung von 14:02",
        )
        ConflictActions({}, {}, {})
    }
    Section("Kanban, Fortschritt") {
        KanbanSection("In Arbeit", 2, expanded, { expanded = !expanded }) {
            CeviCard { Text("Zelte trocknen"); KanbanMoveButton("Zelte trocknen", none) }
        }
        CeviProgress("Menüplan.pdf", 45, none)
        CeviProgress("Menüplan.pdf", null, none)
    }
    Section("Avatar, Stufenlogo, Logo") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            Avatar("Mara Demo")
            Avatar("Mara Demo", size = 72.dp)
            StageLogo("demo", size = 48.dp, name = "Wölfe")
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.ic_logo), contentDescription = null, modifier = Modifier.height(48.dp))
        }
    }
    Section("Icons") {
        val ids = listOf(
            R.drawable.ic_trash, R.drawable.ic_link, R.drawable.ic_filter, R.drawable.ic_car, R.drawable.ic_bed, R.drawable.ic_swap,
            R.drawable.ic_cart, R.drawable.ic_arrow_up, R.drawable.ic_arrow_down, R.drawable.ic_external, R.drawable.ic_moon, R.drawable.ic_sun,
            R.drawable.ic_device, R.drawable.ic_mail, R.drawable.ic_inbox, R.drawable.ic_at, R.drawable.ic_columns, R.drawable.ic_list,
            R.drawable.ic_undo, R.drawable.ic_copy, R.drawable.ic_edit, R.drawable.ic_print, R.drawable.ic_route, R.drawable.ic_flag,
            R.drawable.ic_medical, R.drawable.ic_grid, R.drawable.ic_megaphone, R.drawable.ic_hourglass, R.drawable.ic_checklist,
            R.drawable.ic_key, R.drawable.ic_sliders, R.drawable.ic_cloud_off,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            ids.forEach { androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(it), contentDescription = null, tint = MaterialTheme.colorScheme.onSurface) }
        }
    }
    SectionTitle("Ende des Katalogs")
}

/** Dialog, Gefahr-Dialog, Blatt mit Suche und fester Leiste, Aktionsblatt und Menü: je ein Knopf öffnet sie. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Windows() {
    var open by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable { mutableStateOf(false) }
    val close = { open = "" }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        listOf("Dialog", "Gefahr", "Blatt", "Aktionen", "Menü").forEach { OutlinedPillButton(it, { open = it }) }
    }
    when (open) {
        "Dialog" -> ConfirmDialog("Kalender-Link neu erzeugen?", "Der alte Link geht dann nicht mehr.", "Neu erzeugen", close, close)
        "Gefahr" -> ConfirmDialog("Anfrage ablehnen?", "Die anfragende Person sieht deine Begründung.", "Ablehnen", close, close, destructive = true)
        "Blatt" -> CeviSheet(
            close, "Person zuweisen",
            footer = { PrimaryButton("Übernehmen", close, Modifier.fillMaxWidth()); TextActionButton("Abbrechen", close, Modifier.fillMaxWidth()) },
        ) {
            SearchField("", {}, "Name suchen")
            CheckRow("Lea", "Küche", picked, { picked = !picked })
            CheckRow("Kiesel", "Programm", false, {})
        }
        "Aktionen" -> ActionRowsSheet(
            "Aktionen zu Mara",
            listOf(SheetAction("Profil öffnen", {}, R.drawable.ic_profile), SheetAction("Entfernen", {}, R.drawable.ic_trash, danger = true), SheetAction("Nachricht senden", {}, R.drawable.ic_chat)),
            close,
        )
        "Menü" -> CeviMenu("Bereich wechseln", close) {
            MenuItem(R.drawable.ic_calendar, "Programme", close, subtitle = "Programme, Anlässe, Chat", selected = true)
            MenuItem(R.drawable.ic_tent, "Sommerlager", close, subtitle = "Start, Aufgaben, Einteilung")
            MenuItem(R.drawable.ic_tent, "Alle Lager", close, radio = false)
        }
    }
}
