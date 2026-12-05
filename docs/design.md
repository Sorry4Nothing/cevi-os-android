# Design

«Cevi OS Android» (Design-Neustart, Dezember 2026): ruhig, klar, draussen lesbar. **Nacht ist die Hauptrichtung, Tag ist gleichwertig.** Cevi-Blau führt, Cevi-Rot spart. Grosse, fette Titel in Archivo, runde Formen, Karten mit feinem Rand statt Schatten, Strich-Icons. Die App ist ein Werkzeug für unterwegs: kurze Wege zu Zusage, Anmeldung, Chat und dem Tag im Lager.

Namen in den Beispielen unten (Lia, Noe, Mara und andere) sind erfundene Demo-Namen des Entwurfs. Sie gehören nur in Previews und Tests, nie in Produktivtexte.

## Vorlage (verbindlich)

| Was | Wo |
| --- | --- |
| Design System «Cevi OS Android 2» (`tokens.json` Version 3, Themen Nacht und Tag): Farben, Schrift normal und bei 200 %, Abstände, Grössen, Ecken, Brandbook, Wörterbuch, 33 Komponenten mit Zuständen | Entwurf des Auftraggebers. Die Werte stehen als Kopie in `app/src/test/resources/design/tokens.json`; `TokensTest` vergleicht sie mit dem Code |
| Canvas «Cevi OS Android»: 92 Boards mit Kennung (N0, P1, T1, CH1, LA1, PR1, K0, L1, E0, B6-01, SYS1, AU4, W1 …), je in Nacht und Tag, normaler Schrift und 200 %, mit den Rollen und Zuständen | Entwurf des Auftraggebers |
| Design-Abweichungen des Entwurfs (wo er vom Briefing, von den Notizen oder vom Code abweicht) | Entwurf des Auftraggebers |

Die Entwürfe gehören dem Projekt und sind nicht öffentlich: Zum Lesen braucht es Zugang. Die Werte, die der Code braucht, stehen deshalb in den Theme-Dateien und hier. Die Kennungen der Boards sind die Schlüssel der Tabellen unten. «F-nn» ist die Nummer eines Entscheids des Auftraggebers, «BE-nn» die eines Backend-Bedarfs.

**Rangfolge:** Projekt-Doku in diesem Repo (dieses Dokument, Checkliste Barrierefreiheit) → Handbuch `ux-handbuch` → allgemeines Wissen (so in `AGENTS.md`). Im Entwurf gilt: Boards und Design System, dann die Entscheide, dann die Bereichsnotizen, dann der heutige Code. Die Regeln für Barrierefreiheit gehen dem Entwurf vor; wer deshalb abweicht, nennt es im PR. **Das Design System gilt vor den Boards**: Die Boards zeigen Aufbau und Anordnung, die Werte kommen aus den Tokens (Entscheid 2026-10-30).

Weicht der Code vom Entwurf ab, ist das ein Fehler im Code, ausser der Entwurf wurde geändert: Dann zuerst den Entwurf anpassen, dann den Code, und dieses Dokument nachführen.

**Stand:** Die Pakete 1 bis 8 des Design-Neustarts sind umgesetzt (PR #294 bis #316), dieses Dokument ist Paket 9. «umgesetzt» heisst hier: gebaut, von Unit-Tests und Lint geprüft. **Auf einem Gerät ist nichts geprüft** (Nacht, Tag, 200 %, TalkBack, Widgets, Splash); der Gerätedurchgang steht aus.

## Regeln aus dem Brandbook

- **Sprache:** nur Deutsch, Schweizer Schreibweise (ss, «so», innen ‹so›), «du», kurze Sätze (höchstens 25 Wörter), Knöpfe sind Verben mit Objekt, keine Emojis, keine «·»-Trenner («Ohne Netz, Stand von 14:05»). Formate: `08.11.2026`, `Sa 8.11.`, `14:30`, `079 123 45 67`, `CHF 12.50`.
- **Themen:** Nacht (neutral dunkel, `surface` #141412) und Tag (kühles Blaugrau) sind gleichwertig. Nacht ist der Standard der Ressourcen (`values/`), Tag liegt in `values-notnight/`. Die App hat einen eigenen Umschalter unter Profil, «Darstellung»: «Wie das Telefon» (Standard), «Dunkel», «Hell» (PR9, F-09). Kein Dynamic Color, kein Violett, kein Marineblau als Nachtgrund. Vier Flächenstufen je Thema: `surface`, `surface-container-low` (Karten), `surface-container` (Dock, Leisten), `surface-container-high` (Dialog, Blatt, Menü); höher heisst in der Nacht heller.
- **Farbe nach Zweck:** `primary` (Cevi-Rot) nur für die eine Hauptaktion, Zähler (Zahl = Ungelesenes) und Punkt (= Neues), nie als Text; `accent` mit `on-accent` für «Hier bist du» und «an» (aktives Dock-Ziel, gewählte Pille, Häkchen, Schalter an, Links, Bereichspille); `secondary` (Cevi-Blau) als Fläche für eigene Chat-Blasen und Avatare ohne Bild; `error`, `success-…`, `warning-…`, `stufe-…` für Zustände und Gruppen. **Kein Zustand nur über Farbe:** immer Icon und Wort. Das Cevi-Logo bleibt in beiden Themen unverändert (`logo-red` #C41333, `logo-blue` #323394, `CeviLogo`).
- **Schrift:** Archivo, mitgeliefert, alles in `sp`. Jeder Stil hat Werte für normal und für 200 % (Android 14 skaliert nicht linear); `dock-label` wächst nur bis 16 sp.
- **Mass:** jedes bedienbare Element mindestens 48 dp, Hauptknopf 56 dp, Feld 52 dp, Dock mindestens 68 dp (bei 200 %: 84). Seitenrand 20, Karten innen 16, zwischen Karten 12, zwischen Abschnitten 24. Nur Hochformat, eine Spalte, Textbreite höchstens 640 dp.
- **Barrierefreiheit:** TalkBack liest Karten als ganzen Satz, Titel sind Überschriften, Fokus nach Navigation auf den Titel, Statuswechsel als Live-Region (Fehler assertive), langes Drücken hat immer eine sichtbare Alternative.
- **Die App zeigt nur, was die API erlaubt.** Fehlt die Aktion in der Antwort, fehlt der Knopf, er wird nie ausgegraut. Ausgegraut ist nur, was technisch gerade nicht geht, mit dem Grund daneben. Ungültige Formulare bleiben bedienbar: Der Tipp zeigt die Fehler am Feld.
- **Zustände gehören zu jedem Bildschirm:** Skelett (ohne Schimmer, ohne Bewegung), leer (Satz und erste Aktion), Fehler je Art (im Inhalt, wenn Inhalt da ist; ganze Seite nur sonst), ohne Netz und veraltet (Stand-Leiste), Wartet, Konflikt, gesperrt, Wartung, App zu alt.
- **Nichts verschwindet von selbst, was ein Fehler, eine Warnung oder eine Rückfrage ist.** Keine Toasts, keine Snackbars. Höchstens ein Banner je Ort. **Nichts wird still wiederholt:** Nach einem Netzfehler bei Bestellen, Entscheiden oder Senden sagt die App «vielleicht angekommen» und lässt die Person prüfen.
- **Rückgängig oder Rückfrage:** Rückgängig (Banner mit Aktion) bei häufigen, umkehrbaren Aktionen (Bild oder Datei entfernen, aus dem Zimmer nehmen, Aufgabe löschen). Rückfrage (Dialog) bei seltenen, folgenreichen (Kalender-Link erneuern oder widerrufen, «Mit Passwort anmelden» in der Sperre, «Nicht dabei», Bestellung stornieren, Raumanfrage bestätigen). Nichts bei Abmelden.
- **Dialog, Blatt, Menü, Seite:** Dialog für Ja/Nein und eine kurze Eingabe; Blatt für Auswahl (ab sechs Werten mit Suche), Aktionen zu einem Objekt und kurze Formulare; Menü nur für «Bereich wechseln»; Seite für alles Lange und alles mit mehr als drei Feldern (darum ist «Schnell erfassen» eine Seite). Nie gestapelt.
- **Kinderdaten:** Namen und Stufen nur, wo die Rolle sie braucht. Widgets, Pushes und Vorschauen nie mit Namen von Kindern oder Chatinhalt.
- **Was wir bewusst nicht machen:** keine Überzeile und kein Badge über Titeln, nichts zentriert ausser der Sperrschicht, keine Karten in Karten, keine farbigen Seitenkanten, Verläufe, Glas oder Glows, keine Grossbuchstaben-Labels, kein Tablet- und Querformat-Layout.
- **Wörterbuch (ein Wort je Ding):** Programm (regelmässiger Termin mit Zusage), Anlass (Termin mit Anmeldung), Zusage, Anmeldung, Lädeli, Einkaufsliste (nur im Lager), **Mitteilungen** (Push-Schalter im Profil), **Neuigkeiten** (Feed des Lagers), Meine Anfragen, Start (erster Ort im Lager; Heute ist der Tag), **Wartet** (nur: noch nicht gesendet), **Blockiert** (Status einer Aufgabe), Höck, Ressort.

## Von Design zu Compose

### Grundlagen und Bausteine

| Design | Compose | Stand | Bemerkung |
| --- | --- | --- | --- |
| Farben `tokens.json` (Nacht, Tag), Rollen `error`, `disabled-container`, `on-disabled`, `state-pressed` | `ui/theme/Colors.kt`: `ColorScheme` und `CeviColors` (`MaterialTheme.cevi`), `CeviLogo` | umgesetzt (#294) | `on-disabled` auf `disabled-container` hat im Tag 3.8:1, geprüft wird 3:1 (WCAG nimmt Deaktiviertes aus) |
| Schrift (normal und 200 %), `dock-label` | `ui/theme/Typography.kt` (`TypeToken`, `CeviType`, `dockLabelStyle()`), Schrift `res/font/archivo.ttf` (Lizenz in `assets/licenses`) | umgesetzt (#294) | `body` ist 16/24; der Deckel von 16 sp beim Dock-Wort rechnet in dp des Systems |
| Abstände, Grössen, Ecken | `ui/theme/Dimensions.kt` (`Spacing`, `Sizes` mit `dock`, `Radius`, `CeviShapes`, `Pill`), `ui/Metrics.kt` (Masse normal und bei 200 %, linear dazwischen) | umgesetzt (#294, #296) | |
| Theme, Darstellung (PR9) | `ui/theme/Theme.kt` (`CeviTheme`), `ui/theme/Appearance.kt` (`Appearance`, `AppearanceStore`, `applyAppearance`, `changeAppearance`) | umgesetzt (#294, #304) | `applyOverrideConfiguration` in `attachBaseContext`; SharedPreferences `darstellung`, synchron gelesen. Das System-Splash ab Android 12 zeigt die Farbe des Telefons (siehe «Splash») |
| Icons (Strich, 24 dp, Strichstärke 1.8, gewählt 2.6) | `res/drawable/ic_*.xml`, Einfärben mit `Icon(painterResource(...), tint = ...)`; `IconsTest` | umgesetzt (#296) | 32 Icons des Design Systems ergänzt (`ic_trash` bis `ic_cloud_off`), 3 selbst gezeichnet (`ic_filter`, `ic_mail`, `ic_megaphone`) |
| Logo | `ic_logo.xml`, Farben fest | umgesetzt | |
| Knopf (Haupt, Neben, Text, Gestrichelt, Gefahr), Rundknopf, Fokusring | `ui/Buttons.kt` (`PrimaryButton`, `OutlinedPillButton`, `TextActionButton`, `DashedButton`), `ui/Header.kt` (`RoundButton`, `HeaderButton`, `HeaderWord`), `ui/Press.kt` (`pressedOverlay`), `ui/Focus.kt` (`focusRing`), `ui/Loading.kt` (`Spinner`, `SlowHint`) | umgesetzt (#38, #296) | **Jede Aktion antwortet** (#71): Der Knopf hat `loading` (Ladekreis statt Symbol, Wort wechselt, kein zweiter Tipp, Ansage über `stateDescription`); nach 4 s sagt `SlowHint`, dass es länger dauert |
| Sperrschicht | `ui/BusyOverlay.kt` | umgesetzt (#103, #296) | Läuft eine Anfrage, die eine Person ausgelöst hat (`ApiClient.pending`), liegt nach 250 ms die Sperrschicht über allem (fängt alle Berührungen, verbirgt den Inhalt für TalkBack, «Einen Moment …», nach 4 s «Das dauert länger als sonst.»). Hintergrundanfragen (`launch(Background())`: Nachladen, «gelesen», Bilder, Stufenlogos) sperren nie. Nicht über Anmelden und Passwort: Dort zeigt der Knopf den Lauf |
| Kopf, Bereichspille, Profil-Knopf | `ui/Header.kt` (`Header`, `ModeSwitch`, `LocalModeSwitch`, `ProfileEntry`, `LocalProfileEntry`, `LocalAreaSubtitle`) | umgesetzt (#38, #298) | siehe «Navigation» |
| Dock, Marken (Zahl, Punkt) | `ui/Dock.kt` (`Destination`, `DockMark`), `ui/Navigation.kt` (`Docks`) | umgesetzt (#298) | siehe «Navigation». Die Zahl im Warenkorb ist keine Marke, sie steht als Wort im Knopf |
| Chip, Marke | `ui/Chips.kt` (`StatusChip`, `ChipKind`: Wartet, Gesendet, Konflikt, Abgelehnt, Stand von, Übung), `CountBadge` | umgesetzt (#296) | höchstens zwei Chips je Karte; jeder Zustand mit Icon und Wort |
| Pille | `ui/PickPill.kt` | umgesetzt | 48 dp (bei 200 %: 64), bricht um, scrollt nie seitlich; ab etwa sechs Werten ein Auswahlblatt mit Suche |
| Zusage | `ui/Rsvp.kt` (`RsvpCard`) | umgesetzt (#296) | siehe P2 |
| Karte, Abschnittstitel | `ui/Cards.kt` (`CeviCard`, `SectionTitle`) | umgesetzt (#296) | `InfoCard` ist darin aufgegangen |
| Listenzeile, Listengruppe | `ui/Lists.kt` (`ListGroup`, `ListRow`, `ListDivider`, `TileRow`) | umgesetzt (#296) | ersetzt `SettingsCard`, `SettingsRow`, `SettingsDivider` |
| Schalter, Kästchen, Radio | `ui/Selection.kt` (`SwitchRow`, `CheckRow`, `RadioRow`, `ToggleRow`) | umgesetzt (#296) | ganze Zeile als Trefferfläche; an = Häkchen im Daumen |
| Textfeld, Auswahlfelder, Suche | `ui/TextField.kt` (`LabeledTextField`), `ui/FormFields.kt` (`PickerField`, `ChoiceField`, `FieldMessage`), `ui/Search.kt` (`SearchField`) | umgesetzt (#53, #296, #300) | Fehler am Feld (Rand 2 dp `error`, Satz, Fokus aufs erste Fehlerfeld), Zähler, «Pflicht» als Wort, gesperrt. Passwort: `masked` mit Auge, `autofill`, `imeAction` |
| Banner, Rückgängig, «vielleicht angekommen» | `ui/Notice.kt` (`NoticeBanner`, `ActionBanner`, `UndoBanner`, `MaybeSentBanner`) | umgesetzt (#296) | `NoticeBanner` und `ActionBanner` bleiben als Namen (125 Aufrufe), teilen eine Zeichnung |
| Stand-Leiste | `ui/Stand.kt` (`StandBar`, `standKind`) | umgesetzt (#296) | ein Zustand unter dem Kopf: «Ohne Netz, Stand von HH:mm», «n Änderungen warten», «n Änderungen brauchen dich» |
| Zustandsseite, Fehler im Inhalt, Skelette | `ui/States.kt` (`ErrorState`, `ErrorPage`, `StatePage`, `ErrorInContent`, `CardSkeleton`, `RowSkeleton`, `DetailSkeleton`, `LoadingSkeleton`) | umgesetzt (#38, #296, #314) | linksbündig mit Icon im Kreis; «Nochmals versuchen» nur, wo es helfen kann; nach 4 s «Das dauert länger als sonst.» |
| Dialog, Blatt, Menü, Datum | `ui/Dialog.kt` (`CeviDialog`, `ConfirmDialog` mit `destructive`, `windowFor`), `ui/Sheet.kt` (`CeviSheet`, `CeviSheetFrame`), `ui/Menu.kt` (`CeviMenu`, `MenuItem`), `ui/DateDialog.kt` (`CeviDateDialog`), `lager/TaskDialogs.kt` (`TextDialog`, `ChoiceSheet`) | umgesetzt (#39, #296, #300) | Zerstörende Bestätigung als Knopf «Gefahr», nie rot gefüllt. D1 nutzt den Material-Kalender mit gesperrten vergangenen Tagen |
| Aktionsleiste | `ui/ActionBar.kt` (`ActionBar`, mit zweiter Aktion und Textaktion) | umgesetzt (#296) | Seiten mit fester Aktionsleiste haben kein Dock |
| Zeitleiste, Raster, Kanban, Konflikt, Fortschritt | `ui/Timeline.kt`, `ui/Patterns.kt` (`ScheduleSlot`, `KanbanSection`, `ConflictCompare`, `ConflictActions`, `CeviProgress`) | umgesetzt (#296) | |
| Chat (Blase, Eingabezeile) | `ui/Chat.kt` (`ChatBubble`, `BubbleState`, `bubbleMeta`), `chat/ChatScreens.kt` (`MessageInput`) | umgesetzt (#39, #296, #302) | |
| Avatar, Stufenlogo | `ui/Avatar.kt` (`Avatar`), `ui/StageLogo.kt` | umgesetzt (#49, #94, #104, #296) | Avatar 32 dp bei fremden Blasen, 40 dp im Profil-Knopf, 72 dp im Profil; Profilbild (`imageUrl`) über `images/ProfileImages.kt`, nur im Arbeitsspeicher; der Kreis wächst mit der Schrift. Stufenlogo aus `GET /stufen`, ohne Logo die Initiale auf `stufe-container` (nie das Cevi-Logo als Ersatz). Beide dekorativ, der Name steht daneben |
| Katalog der Bausteine (Nacht, Tag, 200 %) | `app/src/debug/…/catalog/CatalogActivity` (nicht im Release) | umgesetzt (#296) | Start: `adb shell am start -n io.github.sorry4nothing.cevios/.catalog.CatalogActivity` |

### Navigation (Board N0)

Zwei Bereiche mit eigener unterer Leiste, gewechselt über die Pille links im Kopf (nur wer ein Lager hat). Das Profil ist der Avatar rechts im Kopf, in beiden Bereichen derselbe Ort.

| Design | Compose | Stand | Bemerkung |
| --- | --- | --- | --- |
| N0: beide Docks, Pille, Avatar, Menü «Bereich wechseln», Rückwege, Bereich merken, Einstiege von aussen, Übergänge | `ui/Navigation.kt` (`Area`, `Docks`, `NavMemory`, `NavStore`, `reselect`, `ReselectHost`, `backOnTab`), `ui/Dock.kt`, `ui/Header.kt`, `ui/Motion.kt`, `lager/CampPlacement.kt` (`placementOf`), `lager/CampScreens.kt` (`ModeMenu`, `MoreSheet`), `MainActivity.kt` | umgesetzt (#298) | siehe unten |

- **Docks:** Programme: Programme, Anlässe, Chat, Lädeli. Lager: Start, Aufgaben, Einteilung, Mehr. Kind: Programme, Anlässe, Chat. «Lädeli» fehlt, wenn `GET /laden` keine Artikel liefert (ist es unbekannt oder ein Fehler, steht der Reiter; ein Merkmal «Lädeli aktiv» fehlt, BE-10). «Einteilung» fehlt ohne Recht auf eine ihrer Seiten (`PlanOverviewRules`). Pinnwand und Chat sind im Lager Seiten mit Zurück (Einträge oben im Blatt «Mehr»). Eine Seite aus «Mehr» macht «Mehr» aktiv; «Mehr» öffnet ein Blatt (`ModalBottomSheet`).
- **Kopf:** Die Pille nennt nur das Wort («Programme» oder «Lager»), der Lagername steht als Untertitel. Der Punkt an der Pille heisst Neues im anderen Bereich; er kommt aus `GET /lager/neuigkeiten` (ein Aufruf, ohne Inhalte), abgefragt beim Öffnen, beim Wechsel und im 30-Sekunden-Takt der Chatliste. TalkBack: «Neues im Bereich Lager». Der Avatar öffnet das Profil über dem Bereich (Seite mit Zurück zum Ort davor); sein Punkt zeigt offene Raumanfragen zum Entscheiden. Der Avatar steht auch im Kopf der Seiten im Lager (nicht bei Konflikt, Höck-Modus und «Schnell erfassen»).
- **Bereiche behalten Stapel und Reiter.** Kaltstart: zuletzt benutzter Bereich und Reiter (`NavStore`: zwei Namen und die Kennung des Lagers, gelöscht beim Abmelden); ist das Lager nicht mehr aktiv, öffnet Programme. Die Pille steht im Lager auch ohne Lager in der Liste, sonst gäbe es keinen Weg zurück.
- **Erneutes Tippen** auf das aktive Ziel springt nach oben, ein zweites Mal zur Wurzel (Seiten ohne Liste: gleich zur Wurzel). **Zurück** auf einem Reiter führt zum ersten Reiter des Bereichs, dann verlässt die App den Bildschirm. Seiten aus «Mehr» heissen «Zurück zu Mehr» und öffnen das Blatt wieder, sonst «Zurück zum Lager».
- **Dock auf Details und Unterseiten**, nicht bei Formularen mit Aktionsleiste, Gespräch, Konflikt, Warteschlange, Höck-Modus, Foto, Rechtsseiten, Telefonnummer und Passwort.
- **Übergänge** (`ui/Motion.kt`): Reiter überblenden (200 ms), Bereiche (Inhalt und Dock) und Anmeldestufen 260 ms; tiefer schiebt ein Sechstel der Breite von rechts herein, zurück von links, 260 ms. Ohne Animationen im System (`rememberMotionEnabled`) gibt es keinen Übergang. Beim Abmelden wechselt der Bildschirm ohne Übergang.
- **Einstiege von aussen:** Push und Widget öffnen das Ziel aus `typ` und `id` (auch beim Kaltstart) über dieselbe Weiche (`PushTarget.from`, `placementOf`); Ziele im Lager wechseln das Lager. Ein Chat-Push im Lager öffnet das Gespräch über der Chatliste des Lagers. Ist das Ziel weg oder das Recht fehlt, steht ein eigener Satz mit Weg zum Reiter.
- **Abweichungen vom Entwurf:** «Antwort neu» an «Meine Anfragen» fehlt (BE-05); Push «Bestellung bereit» fehlt (BE-19); der Punkt am Avatar zählt nur Raumanfragen zum Entscheiden.

### Bildschirme

Spalten: Board (Kennung nach dem Canvas), Compose, Stand (**umgesetzt**, **teilweise**, **fehlt**), Abweichung vom Entwurf. «Route fehlt» heisst: Der Entwurf zeigt etwas, das die API nicht liefert (Liste weiter unten).

#### Programme und Anlässe (Paket 4a, #300)

| Board | Compose | Stand | Abweichung |
| --- | --- | --- | --- |
| P1 Programmliste | `programs/ProgramsScreens.kt` (`ProgramListScreen`, `EventCard`), `programs/ProgramsLogic.kt` (`cardChips`, `programAnswer`, `showsFilter`), `programs/ProgramsApi.kt` | teilweise | Liest `GET /termine/mein` (alle Seiten à 100). Karte mit Zeit («14:00 bis 17:00»), Titel, Ort, höchstens zwei Etiketten; Filter nach Gruppe nur bei mehr als einer Gruppe (F-18); nach einer Zusage liest die Liste still neu (F-22); ohne Netz bleibt der letzte Stand der Sitzung (nur Arbeitsspeicher) mit Stand-Leiste. Ein Termin ohne Kategorie ist für alle unsichtbar. Treffpunkt und «Du kommst» auf der Karte brauchen BE-09 (heute der Ort des Kalenders) |
| P2 Programmdetail (mit P3) | `ProgramDetailScreen`, `ui/Rsvp.kt` (`RsvpCard`), `programs/AddToCalendar.kt` | umgesetzt | Zusagen zuoberst; der angesagte Name beginnt mit dem sichtbaren Wort («Ja, Lia»): Checkliste Barrierefreiheit 1.3 geht dem Entwurf vor. Ein offenes Programm liest Stand und Kontakte alle 15 s still neu (#130). «Zum Kalender hinzufügen» holt `GET /termine/{id}.ics` (gleiche `UID` wie im Kalenderabo, kein Doppel) und öffnet es in der Kalender-App (`ACTION_VIEW`, FileProvider); sonst `ACTION_INSERT`. Abgesagt: Etikett und Satz, keine Zusage. Ohne «Chat öffnen» bei geschlossener Anmeldung (Route fehlt) |
| P4 Wer kommt? | `programs/Registrations.kt`, `RegistrationsScreen.kt`, `ProgramsLogic.kt` (`sectionsByAnswer`) | umgesetzt | Nur ansehen: Leitende ändern keine Antworten. Der Knopf steht nur mit `darfAnmeldungenSehen` (BE-08), solange es fehlt, nach der Regel der App |
| T1 Anlässe | `termine/EventsScreen.kt`, `EventsLogic.kt` (`eventSections`, `eventChip`), `ui/Dock.kt` (`DockMark`) | teilweise | Abschnitte «Anmeldung offen», «Angemeldet», «Anmeldung noch nicht offen», «Anmeldung geschlossen». `anmeldungStatus`, `anmeldungAb`, `anmeldungen`, `teilnehmendeZahl` liest die App, sobald das Backend sie liefert (BE-07); bis dahin nur offen und geschlossen. Der Stand je Kind im Etikett braucht dazu eine Liste je Kind |
| T2 Anlass-Anmeldung | `termine/EventScreen.kt`, `TermineViewModels.kt` (`EventViewModel`), `TermineLogic.kt` | umgesetzt | Je Person ein Abschnitt, Angemeldete zusammengeklappt; Pflicht trägt das Wort, Fehler am Feld, Fokus aufs erste; «Rückgängig» nach Anmelden und Abmelden; jeder Fehlergrund mit eigenem Satz. Wer sich anmelden darf, sagt `teilnehmende` (G1). Bei mehreren offenen Personen steht der Knopf am Abschnitt statt in der Leiste. Die «Bestätigung per E-Mail» des Entwurfs fehlt (die API schickt keine) |
| T3 Termin vorschlagen | `termine/ProposalScreen.kt`, `TermineLogic.kt` (`proposalProblems`, `proposalRequest`, `proposalVisibility`) | umgesetzt | Zeiten als Text «14:00» (kein Zeitwähler im Projekt); das Feld «Beschreibung» bleibt (die API nimmt es an). «Rückgängig» zieht den Vorschlag zurück; ohne Netz bleibt die Eingabe, «Nochmals versuchen» sendet auf Tipp |
| T4 Meine Anfragen | `termine/RequestsScreen.kt`, `RequestsLogic.kt` | teilweise | Reiter «Terminvorschläge» und «Raumanfragen»; «Antwort neu» fehlt (BE-05). «Buchung absagen» fragt nach (D2) |
| T5 Raum anfragen | `termine/RoomScreens.kt` (`RoomRequestScreen`), `RoomViewModels.kt`, `RoomLogic.kt` | teilweise | Zeit als Text; «Belegt» am Zeitfeld mit der eingegebenen Zeit (der Server nennt die belegte Zeit nicht). Ohne «Belegung ansehen» (BE-16). «Im Kalender eingetragen» fehlt: Das Backend trägt die Buchung nicht ein (#447) |
| T6 Raumanfragen entscheiden, D1 bis D4 | `termine/RoomDecisionScreen.kt`, `ui/Dialog.kt`, `ui/DateDialog.kt`, `lager/TaskDialogs.kt` | umgesetzt | Einstieg im Profil nur mit `raumAnfragenEntscheiden`. D3 fragt zuerst, D4 verlangt eine Begründung (bis 500 Zeichen, der Entwurf zeigt 300), bei «belegt» nur «Ablehnen». **Nie still wiederholen:** Der Entscheid ist nicht idempotent; nach einem Netzfehler steht «Es ist offen, ob dein Entscheid angekommen ist» mit «Liste prüfen». 403 mit zweitem Faktor heisst «nur am Computer». Nur die erste Seite (50) |

#### Chat und Lädeli (Paket 4b, #302)

| Board | Compose | Stand | Abweichung |
| --- | --- | --- | --- |
| CH1 Chatliste | `chat/ChatScreens.kt` (`ChatListScreen`, `ChatRow`), `chat/ChatPresentation.kt` (`chatListSections`, `directRole`) | teilweise | Abschnitte «Gruppen», «Mit der Stufenleitung», «Mit Eltern»; Stufenlogo 56 dp, Zähler `CountBadge` (stumm für Screenreader, die Zeile ist ein Satz). «Elternteil von Lia» (F-50) nur, wenn `GET /chats` die Vornamen in `kinder[]` liefert, sonst «Elternteil, Wölfe» (BE-20). Das Profilbild des Elternteils nur mit `eltern.bildUrl` (BE-12). Ohne Netz bleibt die Liste mit Stand-Leiste; ein stiller Fehler ersetzt sie nie. Zähler im Dock: `GET /chats/ungelesen` (`ChatViewModel.unread`) |
| CH2 Gespräch | `chat/ChatScreens.kt` (`ChatConversationScreen`, `MessageBubble`, `MessageInput`), `ui/Chat.kt` | teilweise | Info-Banner «Deine Antwort sieht die ganze Stufenleitung …» fest über dem Verlauf; fremde Blasen ohne Avatar mit Name und Rolle ausgeschrieben. **Eigene Nachricht ist sofort eine Blase** («Wird gesendet …»); ohne Antwort bleibt sie «Nicht gesendet» mit «Nochmals senden» (`Outbox`, nur Arbeitsspeicher), nie von selbst. Zähler ab 1800 Zeichen, über 2000 nimmt das Feld nichts an. Untertitel des Gruppenchats ohne Zahl der Familien (Route fehlt). `Idempotency-Key` für `POST …/nachrichten` fehlt (BE-01): Die Person prüft nach einem Netzfehler den Verlauf («Verlauf neu laden») |
| CH3 Aktionen zu einer Nachricht | `chat/ChatScreens.kt` (`MessageSheet`) | umgesetzt | Blatt per Tipp und langem Drücken: «Text kopieren», «Einzelchat mit <Name>» (nur Stufenleitung), «Nachricht verwerfen» bei nicht gesendeten (nicht im Entwurf: sonst bliebe sie stehen). Keine Antworten, Reaktionen, Melden (F-27) |
| LA1 Lädeli (mit LA2, LA6, LA7) | `laden/ShopScreens.kt` (`ShopScreen`), `ShopViewModel.kt`, `ShopLogic.kt`, `ShopApi.kt`, `ItemImage.kt` | umgesetzt | Artikelkarten mit Bild (`?breite=512`), Grösse als Auswahlgruppe; feste Leiste «Warenkorb ansehen (2 Stück, CHF 51.50)» statt roter Marke. Ist das Lädeli zu, fehlt der Knopf; ein Artikel, der nicht zu haben ist, hat nur das Etikett. **Nie `/admin/…`**. Keine Zahlung (der Vertrag kennt keine) |
| LA3 Warenkorb | `ShopScreens.kt` (`CartScreen`), `ShopLogic.kt` (`Cart`, `OrderAttempt`, `orderProblems`) | teilweise | Der Warenkorb liegt nur im Arbeitsspeicher. **Bestellung nie doppelt:** `Idempotency-Key` (UUID je Anfrage) bleibt nach einem Netzfehler für dieselbe Anfrage stehen, die Person wiederholt von Hand, nachdem sie in «Meine Bestellungen» nachgesehen hat; `erwarteteSummeRappen` schützt vor einer neuen Summe. Zwölf Meldungen mit eigenem Satz. «Bemerkung» und Ort und Zeit der Übergabe fehlen (Route fehlt) |
| LA4 Bestellung gesendet | `ShopScreens.kt` (`SentScreen`) | teilweise | Mit Dock; verspricht keine Mitteilung (Push fehlt, BE-19) |
| LA5 Meine Bestellungen | `ShopScreens.kt` (`OrdersScreen`) | umgesetzt | «Stornieren» nur bei «Offen», mit Rückfrage («Behalten», «Stornieren»); «Weitere laden» (`nach`, `weitere`, `naechste`); Tag mit Uhrzeit bei jeder Bestellung |

#### Profil und Mitteilungen (Paket 4c, #304)

| Board | Compose | Stand | Abweichung |
| --- | --- | --- | --- |
| PR1 Profil (PR1a, PR1b, PR1g, T8) | `auth/ProfileScreen.kt` (`ProfileScreen`, `ProfileLinks`), `auth/ProfileLogic.kt`, `termine/ProfileSections.kt` (`GroupsSection`) | teilweise | Eine Seite: Person (Bild 72 dp, Name, «Cevi-Name …», bei Eltern «Elternteil von Lia und Noe»), Meine Gruppen (Typ als Wort; Team und Lager aus `tags[]`, #275), Kontakt, Anfragen, Einstellungen, Konto und Rechtliches. **Der Benutzername steht nicht mehr da.** «Bild entfernen» geht sofort mit «Rückgängig» (F-15; die App holt das Bild vorher und sendet es auf Tipp wieder, nur Arbeitsspeicher). **Abmelden ohne Rückfrage**, zuletzt, mit der Version als Zweittext. «Antwort neu» fehlt (BE-05). Kein «Konto löschen» in der App: «Konto löschen lassen» öffnet den Rechtstext |
| PR9 Darstellung | `auth/ProfileSubScreens.kt` (`AppearanceScreen`), `ui/theme/Appearance.kt` | umgesetzt | Radio-Liste; die Wahl gilt sofort (Activity wird neu aufgebaut, Seite und Eingaben bleiben). Widgets folgen immer dem Telefon |
| PR1c Entsperren und Kalender-Link (T7) | `auth/ProfileSubScreens.kt` (`LockCalendarScreen`), `termine/ProfileSections.kt` (`CalendarLinkSection`), `CalendarLinkViewModel` | umgesetzt | «Link neu erzeugen» und «Link widerrufen» fragen vorher (F-15, Widerruf als «Gefahr»). «Link kopieren» steht nur direkt nach dem Erzeugen (die API nennt den Token einmal); er liegt nur im Arbeitsspeicher, geht mit dem Vermerk «vertraulich» in die Zwischenablage. Der Schalter «Mit Fingerabdruck oder Gesicht entsperren» nur mit starker Biometrie |
| PR4 Mitteilungen | `push/NotificationsScreen.kt`, `push/NotificationLogic.kt` (`LAGER_GROUPS`, `answerRequests`), `push/PushViewModel.kt` | teilweise | Gruppen «Abteilung», «Für dein Team», «Lager» (fünf Zeilen statt zehn Schalter, gelten für alle Lager, F-34). «Antwort auf meine Anfragen» setzt `pushRaumEntscheid` und `pushTerminEntscheid` (F-17). Fehlt: Schalter «Bestellung bereit» (BE-19) und «Neue Raumanfragen» (BE-17) |
| PR5 Mitteilungen erlauben | `push/PermissionExplainScreen.kt`, `push/Notifications.kt` (`shouldExplain`, `markAsked`) | umgesetzt | Ab Android 13 einmal nach dem ersten Anmelden; erst «Weiter» löst die Frage des Systems aus (F-14) |
| PR6 Meine Telefonnummer (PR7 Kontakt) | `contacts/PhoneScreen.kt`, `contacts/ContactViews.kt`, `contacts/Contacts.kt` (`PhoneRules`) | umgesetzt | Im Profil unter «Kontakt», nur Stufenleitung (F-07); der Satz nennt ehrlich, wer die Nummer sieht (F-51). Mindestens 7 Ziffern (enger als der Server, das Board zeigt «079 00» als zu kurz). Die Kontaktkarte nennt Cevi-Name, Funktion, die antippbare Nummer (`ACTION_DIAL`) und «Anrufen» |
| PR3 Ausschnitt wählen | `auth/CropImageScreen.kt` | umgesetzt | Zoom als Knöpfe; **zusätzlich vier Pfeil-Knöpfe zum Verschieben** (WCAG 2.5.7). 413 «Das Bild ist zu gross», 415 «Dieses Bildformat geht nicht» |

#### Kinder (Paket 5, #306)

| Board | Compose | Stand | Abweichung |
| --- | --- | --- | --- |
| K0 Oberfläche für Konten von Kindern | `child/ChildAccount.kt` (`ChildAccount`, `ChildChat`, `ChildRules`), `MainActivity.kt` (`allowedForChild`) | umgesetzt | Weiche ist das Feld `teilnehmer` in `GET /ich` (`Profile.child`); ohne das Feld gilt die Oberfläche der Erwachsenen. Dock Programme, Anlässe und, bei Chat «lesen» oder «schreiben», Chat; ein unbekannter Wert gilt als «aus». Kein Lädeli, Lager, keine Pille, Anfragen, Einzelchat, kein Bild, keine Nummer, kein Kalender-Link. Pushes, Widget-Ziele und Seiten, die dem Kind nicht gehören, öffnen nichts. Die Chat-Einstellung gilt ab der Anmeldung |
| P1-K, P2-K | `ProgramListScreen(child)`, `ProgramDetailScreen(child)` | umgesetzt | Nur lesen; Chip «Du kommst» aus `kinder[0].status`. Die Sätze «Du kommst nicht» und «noch offen» sind nach dem Muster des Boards gebildet; «Gleicher Ort», wenn der Schluss eine Zeit, aber keinen Ort hat. Wer die Zusage gesetzt hat, kennt die API nicht |
| T1-K | `termine/EventsScreen.kt` (`ChildEventList`) | umgesetzt | Ein Tipp öffnet das Programm (P2-K), nicht die Anmeldung; alles ohne Anmeldung des Kindes steht unter «Bald» |
| CH1-K, CH6 | `chat/ChatScreens.kt` (`ReadOnlyNote`), `ChatViewModel` | umgesetzt | Nur Gruppenchat; bei «lesen» statt des Feldes ein Satz (`KIND_CHAT_NUR_LESEN` hat denselben Text) |
| PR1-K | `auth/ChildProfileScreen.kt` | umgesetzt | Ohne «Passwort ändern» und ohne «Mitteilungen» (das Board zeigt sie nicht); ein inaktives Kind sieht einen Hinweis statt der Listen |

#### Lager, Arbeit (Pakete 6a und 6b, #308, #310)

Rechte: Alle Knöpfe im Lager folgen der Liste `rechte` aus `GET /lager/{id}` (`CampPermissions.may`, `TaskRights.of` und die übrigen `…Rights.of`); die Rolle ist nur Beschriftung. Zwei Stellen bleiben nach Rolle, weil der Katalog kein Recht hat: der Start der Lagerleitung und «sieht alles» in der Einteilung. Nach dem Ende des Ereignisstroms liest die App die Rechte neu.

| Board | Compose | Stand | Abweichung |
| --- | --- | --- | --- |
| L1 Lagerwahl | `lager/CampScreens.kt` (`CampListScreen`) | umgesetzt | **Übungslager** (`uebung`): eigener Abschnitt mit Etikett «Übung» und Zelt-Icon (der Entwurf zeigt nur das Wort), Hinweis oben im Start; im Menü mit gedämpftem Icon. Ein abgeschlossenes Lager nennt das im Kopf jeder Seite, der ganze Satz steht im Start |
| L2 Start der Lagerleitung, L3 Start des Teams | `lager/StartScreens.kt` (`LeadershipStart`, `TeamStart`, `StartFab`) | teilweise | Fortschritt, Lager-Check-Karte (nur mit `check.lesen`), «Für dich» (Überfällig, Bald, Wartet), Pinnwand (nur mit `pinnwand.lesen`), «Kommt als Nächstes». Team: «Dein Platz», «Meine Aufgaben», Pinnwand, Notfall; keine Schnelleingabe (F-48). Fehlt: Zimmer, Fahrt und Gruppe im Start des Teams (BE-03), «8 von 14 haben abgestimmt» |
| L4 Heute, L27 Tagesseite | `lager/TodayScreens.kt` (`TodayScreen`, `DayScreen`), `LiveUi.kt`, `LiveLogic.kt` | umgesetzt | Rolle bestimmt den Inhalt; das Wetter steht als Zeile («Heute» zeigt im Entwurf keines). L27: «Bearbeiten» im Kopf, «Aufgaben mit Frist heute» mit «Offene in den nächsten Tag schieben». **Der Entwurf zeigt ein «Tagesprogramm» mit Uhrzeiten:** Die API kennt es nicht, die Blöcke sind freie Texte. Fotos nur als Verknüpfung, kein Upload |
| L5 Aufgaben (mit L9) | `lager/TaskScreens.kt`, `TaskUi.kt` (`TaskListRow`, `TaskListGroup`), `TaskLogic.kt` (`TaskRules`), `TasksViewModel.kt`, `TaskChanges.kt` | umgesetzt | Kein Haken und kein Menü je Zeile: Erledigen im Detail, im Kanban oder in der Auswahl. Filter und Auswahl als Blatt. «Nach oben» und «Nach unten» nur bei «Meine» in eigener Reihenfolge. «Aufgabe «…» gelöscht» im Rückgängig-Hinweis fehlt (nur die Zahl) |
| T6 Kanban | `TaskScreens.kt`, `ui/Patterns.kt` (`KanbanSection`), `KanbanMoveButton` | umgesetzt | **Eine Spalte** mit Abschnitten und dem sichtbaren Knopf «Verschieben nach …» (Blatt), nie nur Ziehen (F-41); alle Abschnitte ausser «Erledigt» sind offen |
| L7 Aufgabe, L8 Schnell erfassen (mit L10) | `lager/TaskDetailScreen.kt`, `QuickCaptureSheet.kt` (`QuickCapturePage`), `TaskDialogs.kt` | teilweise | «Schnell erfassen» ist eine ganze Seite mit Aktionsleiste. Fehlt: «Frühere Fassungen» (der Server speichert keine früheren Stände), «Link kopieren» (keine Adresse einer Aufgabe). Das Team sieht keine Checkliste (die Route liefert 404) |
| L35 Ressort-Seite, N4 Ressorts | `lager/RessortScreens.kt` | umgesetzt | Stand je Ressort («5 von 8 erledigt») aus der Aufgabenliste. Die API kennt einen Schalter «Ruhig», keine Wochen: Die Liste zeigt das Wort, der Zeitplan nennt die Namen (BE-25). Dokumente im Ressort fehlen |
| L16 Pinnwand, L17 Mitteilung schreiben | `lager/PinboardScreens.kt` (`PinboardScreen`, `PostEditorScreen`), `CommsViewModel.kt`, `CommsApi.kt` | teilweise | Zwei Reaktionen zur Wahl, die fünf Schlüssel des Servers als Wörter, nie ein Emoji. L17 ist eine Seite mit fester Aktionsleiste; Pflicht und Fehler am Feld; Empfänger Alle, Rollen, Ressorts, Gruppen; **Personen als Empfänger setzt die App nicht**. Dateien sind Verknüpfungen (https), nichts wird hochgeladen. «N haben es gesehen» nur, wer die Pinnwand bearbeitet |
| L11 Höcks, L12 Traktanden (mit L13 Protokoll), L14 Höck-Modus | `lager/MeetingScreens.kt`, `SessionScreens.kt` (`MeetingModeScreen`, `MinutesScreen`), `MeetingsViewModel.kt`, `MeetingLogic.kt` | umgesetzt | **Der Server nimmt Höcks, Traktanden, Protokolle und Beschlüsse nicht über die Warteschlange an:** Sie gehen direkt hinaus, ohne Netz scheitert die Aktion. L13: Das Board zeigt nur die Zeile; die Seite dahinter bleibt (Datei am Ablageort, Anwesende, Traktanden mit Entscheiden, Beschlüsse); Cevi OS speichert keinen Protokolltext, «schreibt gerade hier» und «Als Word» fehlen. Traktanden mit Dauer (`dauerMinuten`). Reihenfolge nur mit «Nach oben» und «Nach unten». L14 ohne Dock und Avatar; die Ressort-Runde nennt Aufgaben mit Status, «Erledigt», «+1 Woche» und «Verantwortliche ändern» stehen in der Aufgabe selbst (BE-13). Anwesend-Haken werden alle 15 s still gelesen |
| L15 Erwähnungen | `lager/SessionScreens.kt` (`MentionsScreen`), `MeetingLogic.kt` (`renderMentions`) | teilweise | Marken `@{person:ID}` als «@Name». Der Name der Person, die erwähnt hat, und die Zahl offener Erwähnungen in «Mehr» fehlen (Route fehlt) |
| L18 Eingang | `lager/InboxScreens.kt` (`InboxScreen`) | umgesetzt | Anonym heisst: kein Name bei der Meldung; der Rückfragecode steht genau einmal in einem Dialog |
| L19 Neuigkeiten | `lager/InboxScreens.kt` (`LagerNotificationsScreen`, `campTargetFor`) | teilweise | Gruppen «Heute» und «Früher»; keine Wischgeste. Die Zweitzeile mit dem Titel der Sache fehlt, es steht die Zeit (BE-06) |
| T31 Zeitplan | `lager/TimelineScreens.kt`, `ArchiveLogic.kt` (`TimelineRules`) | umgesetzt | Reiter «Liste» und «Kalender» in einer Spalte (kein Tablet-Raster). Meilensteine nur lesen (F-37); Pflege von Lagertagen und Meilensteinen nur im Web. Die Etiketten tragen kein Symbol |
| N3 Lager-Check | `lager/CheckScreens.kt`, `CheckLogic.kt` | umgesetzt | Je Prüfer der Weg zur Ursache. Die Prüfer «Einteilung» und «Schichtplan» des Boards kennt der Vertrag nicht. Direkt, nicht über die Warteschlange |
| L37 Blatt «Mehr» | `lager/CampScreens.kt` (`MoreSheet`) | teilweise | Suchfeld oben; Einträge nur mit Leserecht. Zusätzlich «Warteschlange» (sonst bliebe abgelehnten Änderungen der Weg dorthin versperrt) |
| U6 Warteschlange | `lager/QueueScreens.kt` (`QueueScreen`), `OfflineQueue.kt`, `CampQueueStore.kt` | umgesetzt | Stand-Leiste statt Banner; «Jetzt senden» fehlt, wenn nichts wartet. Die Warteschlange liegt verschlüsselt auf dem Gerät (F-45, siehe «Zuletzt geladener Stand») |
| U7 Konflikt | `lager/QueueScreens.kt` (`ConflictScreen`), `DirectWriter.kt` (`parked`) | teilweise | Werte untereinander, drei Wege: «Meine behalten», «Aktuelle übernehmen» (im Entwurf «Meine übernehmen», «Aktuelle behalten») und «Später entscheiden» als Zurück-Knopf. «Zusammenführen» und «Beide ansehen» entfallen. Der Name der ändernden Person und die Zeit fehlen (BE-15). Bei **direkten** Änderungen bleibt der zurückgestellte Konflikt nur im Arbeitsspeicher («1 Änderung braucht dich») und überlebt das Beenden der App nicht. Ändert sich unterdessen nichts, was die Person geändert hat, sendet die App still noch einmal mit der neuen Version |

#### Lager, Betrieb (Paket 6c, #312)

Die Einteilung schreibt direkt (kein Offline-Pfad; der Server kennt dafür keine Warteschlangen-Operationen): Ohne Netz steht «Geht ohne Netz nicht» (F-46; Namen von Kindern liegen nie auf dem Telefon). Konflikte laufen über den Konfliktbildschirm. **Die Anlegen-Routen kennen keinen `Idempotency-Key`** (BE-01): Nach einem unklaren Netzfehler steht «Prüfen» (Liste neu laden) statt «Nochmals versuchen», nie ein blindes oder stilles Wiederholen. Kein Ziehen: pro Person ein Knopf «Aktionen für …», «Verschieben nach …» als Blatt mit Suche, «Aus dem Zimmer nehmen», «Aus der Fahrt nehmen» und «Nicht dabei» mit «Rückgängig».

| Board | Compose | Stand | Abweichung |
| --- | --- | --- | --- |
| E0 Einteilung | `lager/PlanOverview.kt` (`PlanOverviewScreen`, `PlanOverviewRules`), `PlanParts.kt` | umgesetzt | Eine Zeile je Teil mit offenen Punkten; das Team sieht «Dein Platz» und «Meine Dienste» und zusätzlich eine Zeile «Diensttausch» (sonst gäbe es keinen Weg zu «Zurückziehen») |
| B6-01 Teilnehmende | `lager/ParticipantScreens.kt` | umgesetzt | Der Import-Hinweis nennt die Spalten, die der Server liest (Tab oder Semikolon); Stufe als Pillen plus Feld für eine neue |
| B6-02 Zimmer und Zelte, B6-03 Fahrten | `RoomScreens.kt`, `TripScreens.kt` (`TripRoute`) | umgesetzt | Fahrt mit Ziel und «Route öffnen» (F-42) über die Karten-App; das Team sieht nur das Eigene. Verschieben bleibt zwei Schritte (BE-14, BE-24) |
| B6-04 Programmgruppen | `GroupScreens.kt` | umgesetzt | «Mischen» nimmt die Zahl der bestehenden Gruppen (mindestens 2); «Geschwister getrennt» fehlt (der Server sichert es nicht zu); «Gruppe ändern» bleibt an der Karte |
| B6-05 Schichtplan | `ShiftScreens.kt` | umgesetzt | Eine Spalte mit Zeit; jede Zelle ein ganzer Satz für TalkBack, eigene Dienste mit dem Wort «du». «Leere Dienste füllen» zeigt zuerst die Vorschau. Der Satz «Ohne Namen sehen alle im Team die Anfrage» fehlt: Die Anfrage sehen nur Lagerleitung und die Person |
| B6-06 Diensttausch | `SwapScreens.kt` | umgesetzt | Dienst und Tag aus `schicht`. **«Rückgängig»** nach «Annehmen» oder «Ablehnen» (`…/entscheid/zuruecknehmen`, direkt, nur mit `diensttausch.entscheiden`); 409 mit eigenem Satz je Grund |
| B6-07 Abzählen | `CountScreens.kt`, `CountLogic.kt` (`CountStore`) | umgesetzt | **Nur lokal (G6, #268):** Die Haken gelten auf dem eigenen Gerät (Entscheid des Nutzers), verschlüsselt (AES-GCM, `net/Sealer.kt`), nur als IDs; weg mit dem Lager. Auswahl als Mehrfachwahl (das Board zeigt eine Gruppe) |
| B6-08 Anwesenheit | `AttendanceScreens.kt`, `LiveLogic.kt` | umgesetzt | «Da» und «Frei» als Auswahl, «Offen» als Wort; Speichern und Anfrage bleiben (bestätigte Felder brauchen eine Anfrage). «Team» mit Namen aus der Matrix (nur Konten, nie Kinder, F-40). «Für andere eintragen» zeigt das Board nicht |
| B6-09 Einkaufsliste, B6-10 Packliste | `ShoppingScreens.kt`, `PackingScreens.kt` | umgesetzt | Der Haken springt ohne Netz zurück; «aus 3 Einträgen» statt «aus 3 Menüs»; die Vorlage der Packliste bearbeitet die App nicht |
| B6-11 Notfall | `EmergencyScreens.kt`, `LiveLogic.kt` (`routeUri`) | umgesetzt | Jede Zeile ein Anruf (`ACTION_DIAL`); 144 und 1414 stehen immer da (feste Nummern, nicht aus der API). Lageradresse mit «Route öffnen» und die Notfall-Liste bleiben (das Board zeigt sie nicht). Stand ohne Netz verschlüsselt auf dem Gerät |
| B6-12 Infos, B6-13 Dokumente, B6-14 Adressbuch | `InfoScreens.kt`, `ArchiveScreens.kt` | umgesetzt | Dokumente nur als Link (https, kein Upload, kein Viewer); «neu» fehlt. Adressbuch nur Lagerleitung; «Adressbuch aufräumen» öffnet das Adressbuch. Kontakt und Dokument ändern fehlen (kein Weg im Board) |
| B6-15 Suche, B6-16 Ausdrucke | `ArchiveScreens.kt` (`SearchScreen`, `PrintoutsScreen`), `CalendarShare.kt` | umgesetzt | Ohne «Zuletzt angesehen» und «Meintest du …» (BE-26). Aushänge: Der Server erzeugt das PDF, die App teilt es über die Systemauswahl; die Datei liegt kurz im Cache |
| B6-17 Heruntergeladene Dateien | `downloads/Downloads.kt`, `LinkDownloader.kt`, `DownloadsViewModel.kt`, `lager/DownloadScreens.kt` | umgesetzt | Nur auf Tipp, kein Auto-Download, keine Rechtstexte. `LinkDownloader` lädt direkt vom Link der API (https, höchstens 25 MB): **ohne Cookie und ohne Kopf der App**. Ort: `files/downloads/<Lager>/<Kennung>/<Name>` (app-intern, kein Backup), geöffnet über den FileProvider; Endungen wie `html`, `apk`, `sh` werden zu `.txt`. Fortschritt mit «Abbrechen» (F-31), «Entfernen» mit «Rückgängig». Weg mit Abmelden, Sitzungsende und dem Lager |

#### System und Anmeldung (Paket 7, #314)

| Board | Compose | Stand | Abweichung |
| --- | --- | --- | --- |
| SYS1 Start, AU2 | `auth/AuthScreens.kt` (`StartScreen`, `StartFailedScreen`) | umgesetzt | Logo fest, nichts gleitet herein. «Lager ohne Netz öffnen» als Knopf statt automatisch |
| AU4 Anmelden, AU5 Eigenes Passwort, AU9 Passwort ändern | `LoginScreen`, `PasswordScreen`, `auth/AuthViewModel.kt`, `auth/Auth.kt` | umgesetzt | Ohne Support und Datenschutz (F-10). Nach 429 läuft die Wartezeit sichtbar ab, der Knopf bleibt bis 0 gesperrt. **Mindestlänge 12** (Server) statt 10; **kein Feld «Passwort wiederholen»** (Checkliste 9.7, das Auge ersetzt es); die Regel «nicht aus einem Datenleck» steht auf «wird beim Speichern geprüft», bis der Server antwortet. «Passwort vergessen?» ist ein Hinweis, kein Link. App-Nachweis (Play Integrity, `auth/AppProof.kt`) unverändert |
| AU6 Willkommen | `WelcomeScreen` | umgesetzt | Satz nach Rolle; «Kenntnis genommen» (nicht vorangekreuzt), Fehler am Kästchen; Entsperren als Angebot. Das Board zeigt nur den Satz für Eltern: Die für Leitung, Abteilung und Kind sind eigene Entwürfe |
| AU7 Gesperrt (mit AU8) | `LockedScreen`, `BiometricChangedScreen`, `security/AppLock.kt`, `BiometricPrompter.kt` | umgesetzt | «Mit Passwort anmelden» fragt zurück (F-15); geänderte Biometrie führt zu «Bitte neu anmelden». Siehe «Sperre und angefangene Eingaben» |
| SYS5 (SYS3, SYS4, SYS6, SYS10, AU10, NE1) und U1 bis U5, U8 | `ui/States.kt`, `ui/MaintenanceText.kt`, `ui/Countdown.kt`, `ui/StateContext.kt`, `net/ApiError.kt` (`Maintenance`, `MaintenanceArea`) | teilweise | Je Art ein eigener Satz mit Weg. **Wartung** nennt Bereich (aus der gescheiterten Route), Text und Ende; **Sperre** (423) ohne Knopf; **App zu alt** mit «Im Play Store öffnen» (Paket der App); **zu viele Anfragen** mit ablaufender Zeit; jeder unbekannte 409 hat einen neutralen Satz. U2 gilt für 404 am Lager, U1 für 403. Fehlt: Mindestversion und Store-Adresse im 426 (BE-11), `bereich` im 503 (BE-04) und der zweite Satz «Programme und Lädeli gehen normal» |
| IN1 Rechtstexte | `info/InfoScreen.kt`, `InfoViewModel.kt`, `HtmlBlocks.kt`, `InfoModel.kt` (`tableOfContents`) | umgesetzt | **Kein Browser, keine WebView:** Die App holt `GET /datenschutz`, `/datenschutz-cevi-os`, `/support`, `/konto-loeschen` ohne Sitzung vom eigenen Host (Weiterleitungen nur auf denselben Host, höchstens 3; höchstens 512 KiB, nur HTML) und setzt `<main>` selbst um (F-60). Links: https im Browser, `mailto:`, `tel:`, Seiten der App in der App; alles andere bleibt Text. Ab drei Abschnitten oben «Inhalt». Der zuletzt geladene Text bleibt nur im Arbeitsspeicher. Erreichbar nur im Profil und im Willkommen |
| PU1 Mitteilungen auf dem Telefon | `push/PushTarget.kt` (`PushType`), `push/PushService.kt` | umgesetzt | Alle 14 Typen mit Kanal und Ziel; `mitteilung`, `plattform`, `termin_vorschlag` öffnen bewusst nichts. Bei offener App zeigt die App den Push selbst (#142), ausser der betroffene Chat ist offen. Das kleine Symbol ist die weisse Silhouette des Cevi-Logos |

#### Widgets (Paket 8, #316)

| Board | Compose | Stand | Abweichung |
| --- | --- | --- | --- |
| W1 Nächstes Programm, W2 Mein Kalender, W3 Lager heute, W6 Meine Aufgaben, W7 Notfall, W8 Chat | `widget/WidgetModel.kt`, `WidgetLogic.kt` (`resolveScreen`, `layoutPlan`, `redact`), `WidgetLoader.kt`, `WidgetRenderer.kt`, `WidgetProvider.kt` (sechs Empfänger), `WidgetMemory.kt`, `lager/CampWidget.kt`; Layouts `res/layout/widget_*.xml`, Texte `strings_widget.xml` | teilweise | **RemoteViews statt Glance** (siehe unten). Drei Grössen (S 2×2, M 4×2, L 4×4); ab Schrift 1,5 («bei 200 %») nur Hauptzeile und Stand. Die Zelle 4×3 kann die App nur empfehlen (`targetCellHeight` ist fest 2). W3: «Küche, ab 07:00» statt «07:00 bis 10:00» (Route fehlt); W6: Zahlen und ein Datum statt der drei Titel (F-53) |
| W4 Einrichtung, W5 Galerie | `widget/WidgetConfigActivity.kt`, `WidgetPreviews.kt`, `res/xml/*_widget_info.xml` | umgesetzt | Die Einrichtung fragt nur bei mehr als einer Möglichkeit (Stufe mit «Alle meine Gruppen»; Lager für W3, W6, W7); sonst schliesst sie sich selbst. Vorschau ab Android 15 selbst gezeichnet (erfundene Beispiele); von Android 12 bis 14 eine feste Ansicht (`previewLayout`, mehr als das Board verlangt) |

#### Ohne Board

| Was | Compose | Stand | Bemerkung |
| --- | --- | --- | --- |
| Zuletzt geladener Stand ohne Netz | `net/ResponseCache.kt`, `net/Sealer.kt`, `net/ApiClient.kt` (`getDecoded`, `staleSince`), `lager/CampCache.kt`, `LocalData.kt`, `CampQueueStore.kt`, `OfflineStart.kt`, `CampViewModel.kt` (`forget`) | umgesetzt (#244, #310) | siehe «Zuletzt geladener Stand» |
| Wetter ohne Ort | `lager/WeatherNotice.kt` | umgesetzt (G2, #260) | Ein `NoticeBanner` mit einem Satz je Grund (`kein_ort`, `nicht_gefunden`, `mehrdeutig`, `nicht_erreichbar`, `offen`); keine Eingabe des Ortes (Route entfallen) |
| Splash | `res/drawable/ic_splash_logo.xml`, `ic_splash_animated.xml`, `splash_window.xml`, Theme `Theme.CeviOS.Starting`, `ui/Motion.kt` | umgesetzt (#70) | siehe «Splash» |
| Papierkorb (L38), Verlauf des Lagers, frühere Fassungen, Wissen früherer Lager (#398) | | fehlt | nicht gebaut: Entscheid #427 beziehungsweise Route fehlt |

## Verhalten, das kein Board zeigt

- **Warteschlange und direkte Änderungen:** Aufgaben, der Haken «anwesend» im Höck-Modus (`hoeck.anwesend`) und «Ruhiges Ressort» (`ressort.ruhig`) gehen durch die Warteschlange (`lager/OfflineQueue.kt`, `TaskChanges.kt`), sind sofort sichtbar und tragen eine `clientOpId`. Alles Übrige (Einteilung, Anwesenheit, Einkauf, Packliste, Infos, Tagesseiten, Dokumente, Höcks, Traktanden, Pinnwand, Check) geht direkt (`DirectWriter`): Ohne Netz scheitert die Aktion. Für Höcks, Traktanden, Beschlüsse, Pinnwand und Ressort-Notizen gäbe es Operationen, die App nutzt sie nicht (Umbau).
- **Idempotenz:** Beim Anlegen von To-do, Check-Punkt, Höck und Mitteilung sendet die App einen `Idempotency-Key` (`lager/CreateKeys.kt`): derselbe Körper, derselbe Schlüssel; nach dem Erfolg ist er verbraucht. Bei Bestellungen `OrderAttempt` (12 Stunden). Die App wiederholt nie still.
- **Zuletzt geladener Stand (#244, F-45):** Der Client speichert die Antwort jedes erlaubten Lager-GET verschlüsselt (AES-GCM, Schlüssel im Android Keystore, Ordner je Lager, ohne Geräte-Backup; SR-41, SR-42, SR-43). Fehlt das Netz, kommt die letzte gespeicherte Antwort, sonst bleibt es ein Fehler (404 und 403 nie). Gespeichert werden Arbeitsinhalte (Aufgaben, Ressorts, Höcks, Protokolle, Beschlüsse, Pinnwand, Erwähnungen, Zeitplan, Tagesseiten, Packliste, Infos, Einkauf, Dokumente, Start, Heute, Wetter, Rolle) und seit Paket 6b die Warteschlange (wartende, im Konflikt und abgelehnte Änderungen, nie gesendete), der **Notfall** und die Person für den Start ohne Netz (nur Kennung, Name, Cevi-Name). Nie: Personenlisten der Kinder, Adressbuch, Eingang, Suche, Rechtetabelle. Löschen: Lager nicht mehr in der Liste, abgeschlossen oder archiviert, 404 oder 403, Abmelden, Sitzungsende, nach 30 Tagen. **Kaltstart ohne Netz** mit gespeicherter Sitzung öffnet das zuletzt benutzte Lager (`AuthState.Offline`: Start, Aufgaben, Mehr; ohne Programme, Profil, Einteilung) und fragt alle 15 s still nach dem Netz; sonst bleibt die Fehlerseite. Programme, Chat und Lädeli halten nur den letzten Stand der Sitzung im Arbeitsspeicher.
- **Rechte der Rolle:** `abteilungsleitung` und `entwickler` aus `GET /ich` (`Profile.departmentLead`, `Profile.developer`); «Admin» ist keine Rolle. Anmeldung immer mit Benutzername und Passwort, ohne zweiten Faktor. `ZWEITER_FAKTOR_FEHLT` und `ZWEITER_FAKTOR_SITZUNG` zeigen «Nur am Computer». `GET /lager/{id}/mitglieder` speist die Personenauswahlen; ohne das Recht `einteilung.lesen` gelten die Personen aus den geladenen Listen.
- **Feed:** `geloescht` streicht Zeilen sofort, `geaendert` lädt die betroffenen Listen; bei 403 und 404 ersetzt eine stille Aktualisierung den alten Stand. 409 `IN_VERWENDUNG` sagt «Dieser Eintrag wird noch verwendet.»
- **Sicherheit:** Passwort nur im Arbeitsspeicher, Sitzung im Keystore, `FLAG_SECURE` bei eingeschaltetem Entsperren, keine Daten in Logs (SR-02, SR-04, SR-05, SR-06, SR-43, SR-50, SR-54).

### Sperre und angefangene Eingaben (F-62)

Nach 30 Sekunden im Hintergrund zeigt die App mit eingeschaltetem Entsperren den Sperrbildschirm. Der Speicher der Sitzung (`SessionScopes`: Chat-Entwürfe und Formulare der ViewModels) und der Zustand der Seiten (`SaveableStateHolder` in `Root`) bleiben dabei stehen; nach dem Entsperren fragt die App den Server (`GET /ich`) und die Seiten laden neu. Er endet mit «Abmelden», «Mit Passwort anmelden» (mit Rückfrage), Sitzungsende (401) und geänderter Biometrie. **Abweichung von SE1/Bereich 2:** Früher verliessen die Daten der Sitzung beim Sperren den Arbeitsspeicher; jetzt bleiben sie im Prozess, solange die Sitzung gilt (nichts davon auf dem Gerät gespeichert). Der Bildschirm ist gesperrt (`FLAG_SECURE`, keine Komposition).

### Splash

Das Logo steht auf dem Startbildschirm fest (SYS1). `ic_splash_animated.xml` mit `res/animator/splash_fade_*` blendet das System-Splash Band für Band ein (ab Android 12), `splash_window.xml` gilt für Android 8 bis 11; die Animation hält das Laden nicht auf, und ohne System-Animationen steht das Logo ohne Bewegung da. **Aufblitzen bei abweichender Darstellung (nicht behebbar):** Das System zeichnet das Splash ab Android 12 vor der Activity mit der Nacht-Einstellung des Telefons; `applyOverrideConfiguration` in `attachBaseContext` greift erst danach. `Theme.SplashScreen` mit `postSplashScreenTheme` ändert das nicht (es setzt nur das Theme nach dem Splash). Wer «Dunkel» oder «Hell» gegen das Telefon wählt, kann beim Start einen Wechsel der Hintergrundfarbe sehen; bei «Wie das Telefon» nie. Nicht auf dem Gerät geprüft. Das App-Symbol ist ein eigenes, vom Auftraggeber geliefertes Symbol (`res/mipmap-*`, #100).

## Abweichungen vom Entwurf (Überblick)

Die Einzelheiten stehen in den Tabellen oben. Wo der Entwurf etwas zeigt, das die API, ein Entscheid oder die Barrierefreiheit nicht trägt, fehlt es oder ist anders.

**Wegen der Barrierefreiheit** (Checkliste und Handbuch gehen dem Entwurf vor):
- Zusage: «Ja, Lia» statt «Lia, Ja» als angesagter Name (1.3).
- Kein Feld «Passwort wiederholen» (9.7); dafür jedes Passwortfeld mit Auge und Ansage.
- Bildausschnitt mit vier Pfeil-Knöpfen zusätzlich zum Zoom (WCAG 2.5.7); Verschieben nie nur durch Ziehen (Kanban, Zimmer, Fahrten, Reihenfolgen).
- Kein Wischen als einziger Weg (Neuigkeiten «Gelesen»).
- Mindestlänge des Passworts 12 statt 10 (Server); Telefonnummer mindestens 7 Ziffern.

**Wegen der API (Route fehlt oder anders):**
- Programme und Anlässe: Stand je Kind, «noch nicht offen», «n von m angemeldet», Treffpunkt und «Du kommst» auf der Karte (BE-07, BE-08, BE-09); «Belegung ansehen» (BE-16); «Antwort neu» (BE-05); «Im Kalender eingetragen» (#447); Bestätigung per E-Mail.
- Chat und Lädeli: Vorname des Kindes (BE-20), `Idempotency-Key` an Nachrichten und Anlegen-Routen (BE-01), Zahl der Familien im Untertitel, «Bemerkung» und Ort und Zeit der Übergabe, Push «Bestellung bereit» (BE-19).
- Lager: Zimmer, Fahrt, Gruppe im Start des Teams (BE-03), Titel in den Neuigkeiten (BE-06), Namen und Zeit im Konflikt (BE-15), Verfasser der Erwähnung, Frühere Fassungen, Papierkorb, Protokolltext und Word, Upload (Dateien sind Links), «Tagesprogramm» mit Uhrzeiten, «Zuletzt angesehen» und «Meintest du …» (BE-26), «Ruhige Ressorts» als Wochenzahl (BE-25), Ressort-Runde mit Frist und Version (BE-13).
- System: Mindestversion und Store-Adresse (BE-11), Bereich im Wartungs-503 (BE-04), Schalter «Neue Raumanfragen» (BE-17).
- Widgets: Ende des Tagesabschnitts in `eigeneDienste` (W3).

**Wegen eines Entscheids oder der Technik:**
- **Nur Hochformat, keine Tablet-Layouts** (Entscheid 2026-10-30; Abweichung von Checkliste 5.8). Zeitplan und Schichtplan sind eine Spalte.
- **Kein Zeitwähler:** Zeiten bei Terminvorschlag und Raumanfrage als Text «14:00»; Datum mit dem Material-Kalender statt eines eigenen Rasters.
- **Konflikt:** «Meine behalten» und «Aktuelle übernehmen»; «Zusammenführen» und «Beide ansehen» entfallen; «Später entscheiden» bei direkten Änderungen nur im Arbeitsspeicher.
- **Protokoll als Datei am Ablageort** statt Text in Abschnitten; Dokumente nur als Link, kein Upload, kein Viewer.
- **Speicher auf dem Gerät** nur wie oben beschrieben (Entscheid: lokal nur, solange das Lager existiert). «Zuletzt angesehen» und «neu» an Dokumenten gibt es darum nicht; die Abzählliste und die Warteschlange liegen verschlüsselt auf dem Gerät.
- **Widgets:** RemoteViews statt Glance, Systemschrift, Client ohne Speicher, Vorschau der Galerie ab Android 15 gezeichnet, folgen immer dem Telefon (nicht der Einstellung «Darstellung»), Konfiguration auch für W6 und W7.
- **Kinder-Oberfläche:** Tipp auf einen Anlass öffnet das Programm; inaktives Kind sieht einen Hinweis.
- **Zusätze ohne Board:** Lager-Check-Kacheln, Wetter-Hinweis, «Warteschlange» in «Mehr», «Nachricht verwerfen», Zeile «Diensttausch» in E0 für das Team, «Link widerrufen».

**Handbuch:** Das Handbuch (`.claude/skills/ux-handbuch/SKILL.md`, in drei Repos identisch) bleibt unverändert. Teil 9 beschreibt noch den Stil «Nachthimmel» (blau getöntes Dunkel, `accent` für Links und Überzeilen), «Tag nach Systemeinstellung», ein Footer-Dock «Programme, Chat, Profil», senkrecht links im Querformat und ab 600 dp, und den Stand der Repos vom 8. November 2026. Das gilt nicht mehr: Nacht ist neutral dunkel und Hauptrichtung, die App hat einen eigenen Umschalter, das Dock hat je Bereich vier Ziele und bleibt unten, das Profil ist der Avatar im Kopf, es gibt keine Überzeile. Ausserdem nennen Teil 3.3, 3.4 und 3.5 Navigation Rail, adaptive Layouts und «Snackbar + Rückgängig»; die App hat Hochformat, eine Spalte und Banner mit «Rückgängig». Es gilt dieses Dokument (Rangfolge in `AGENTS.md`). Teil 9 ist in allen drei Repos gleich nachzuführen.

## Was der Entwurf zeigt, die API aber (noch) nicht liefert

Die API wird entsprechend erweitert. Bis dahin nichts erfinden: Der Baustein bleibt weg, die Stelle ist mit dem Backend-Bedarf verknüpft. Die App liest optionale Felder schon, sobald sie da sind.

- **Idempotenz** (BE-01): `Idempotency-Key` an `POST /chats/{id}/nachrichten` und an die Anlegen-Routen der Einteilung, des Einkaufs, der Packliste, des Adressbuchs und der Dokumente.
- **Anlässe** (BE-07, BE-08, BE-09): `anmeldungStatus`, `anmeldungAb`, `anmeldungen`, `teilnehmendeZahl`, `darfAnmeldungenSehen`, `treffpunkt`, `eigeneAnmeldung`.
- **Hinweise** (BE-05, BE-06, BE-10, BE-17, BE-19): «Antwort noch nicht gesehen», Titel in Lager-Benachrichtigungen, Merkmal «Lädeli aktiv», Schalter und Push «Neue Raumanfragen» und «Bestellung bereit».
- **Chat** (BE-12, BE-20): `kinder[]{vorname}` am Einzelchat, `bildUrl` in der Chatliste.
- **Lager** (BE-03, BE-13, BE-14, BE-15, BE-24, BE-25): Sammelaufruf «Mein Bereich», Frist und Version in der Ressort-Runde, Verschieben in einem Aufruf, Name und Zeit der ändernden Person im Konflikt, Ruhige Ressorts als Wochenzahl.
- **System** (BE-04, BE-11, BE-16): `bereich` im 503, Mindestversion und Store-Adresse im 426, Belegung der Räume für alle.
- **Ohne Nummer im Backend-Bedarf:** `bemerkung` an `POST /laden/bestellungen`; Ort und Zeit der Übergabe je Art; Zahl der Familien und Leitenden im Untertitel des Gruppenchats; Verfasser und Zahl offener Erwähnungen; Zahl der Abstimmenden in der Umfrage; Ende des Tagesabschnitts in `eigeneDienste`; `ort` am Anlass; Raum des Leitungs-Chats für «Chat öffnen»; `Idempotency-Key` für `…/entscheid` der Raumanfragen.
- **Cevi-Name (#120):** Im Chat steht überall der Cevi-Name (`ChatPerson.displayName`), ohne ihn der volle Name; die Kontaktkarte zeigt beides («Mara Lehner (Funke)»). Kinder haben keinen Cevi-Namen.
- **Profilbild (#80):** Bilder erscheinen im Chat bei Autoren, bei Kontakten, im Profil und in den Lager-Bildschirmen, die schon einen Avatar zeigen (`bildUrl` der Antwort, #230). Die App baut keine Adressen selbst, sie nimmt nur die `bildUrl` der API. Teilnehmende haben nie eins.
- **Biometrisches Login:** nicht Teil der API-Beschreibung (Keystore-Schlüssel, `security/AppLock.kt`, nur nach starker Biometrie, bei jeder Benutzung neu, ungültig bei neuer Biometrie).

## Widgets: Entscheide

- **RemoteViews statt Jetpack Glance.** Glance übersetzt seinen Baum in RemoteViews, kann also nichts, was RemoteViews nicht kann, und bringt neue Abhängigkeiten (Glance, DataStore, WorkManager; plattformabhängige Artefakte in `verification-metadata.xml`); DataStore legt den Zustand je Widget auf dem Gerät ab, was dem Entscheid «kein dauerhafter Speicher mit Daten» widerspricht. Die Boards brauchen Grössen, ein Layout bei grosser Schrift, Zustände, Tag und Nacht, Chips, Zeilen von mindestens 48 dp und eigene Klickziele: Das leistet RemoteViews mit `res/layout` und den Farben aus `values` und `values-notnight`. Keine Schatten, Verläufe oder Animation.
- **Aufbau:** Karte mit Rand und Radius 24, Kopf mit Logo (16 dp) und Name, Hauptzeile 28 sp fett (S 22, bei grosser Schrift höchstens 34), Chips mit Symbol und Wort, Fusszeile mit Stand. Schrift: RemoteViews lädt Archivo nicht sicher, die Widgets nutzen die Systemschrift in `sp`.
- **Aktualisierung ohne WorkManager:** `updatePeriodMillis` (30 Minuten) plus Wechsel der App in den Vordergrund und zurück; kein Dauer-Polling. Ein Push frischt nur bei Datenpushes oder offener App auf. W3 und W6 lesen `GET /lager/{id}/widget` (ein Aufruf; W3 dazu das Wetter für den Chip), W1 holt ein Programm statt zwei.
- **Client ohne Speicher:** Der Stand im Arbeitsspeicher liefert nur die Zeit für «Stand von 09:12». Nach dem Prozess-Ende steht «Ohne Netz.» ohne Zeit. Stand und Wahl fallen bei Abmeldung und Sitzungsende. **Einzige Ausnahme W7:** Ohne Netz liest der Notfall die verschlüsselte Notfall-Kopie der App, damit «Lagerleitung» und «Lagerarzt» wählbar bleiben.
- **Ohne Netz und Veraltet:** nur der Satz und die Zeit, nie der alte Inhalt. «Veraltet» («Neu laden ging nicht.») ab 2 Stunden und nach jedem Fehler mit gemerktem Stand, «Ohne Netz.» nur bei einem Netzfehler darunter. Die Fusszeile steht auch auf S.
- **Datenschutz:** keine Kindernamen (die Zusagen sind eine Zahl: «Zusage für 1 Kind offen»), keine Chat-Inhalte, keine Nummern, keine Namen anderer Personen, keine Freitexte aus dem Lager (F-53: «Wichtig heute: 2», «3 offen», «Nächste Frist: Mo 15.3.»). `CampWidgetState` hat keine Felder für Titel; `WidgetRedactionTest` prüft das. Der Treffpunkt steht nur in W1 gross auf dem Homescreen, nie auf dem Sperrbildschirm.
- **Sperrbildschirm und App-Sperre:** `widgetCategory="home_screen|keyguard"`. Auf dem Sperrbildschirm nur Zahlen und Zeiten. Bei aktiver App-Sperre nur «Zum Anzeigen die App öffnen.» und «Gesperrt», kein Stand gemerkt (das Board zeigt weniger als der Auftrag, es gilt das Board).
- **Kinder-Konto (F-47):** W1 ohne Stand der Zusagen, W3 und W6 «Du bist in keinem aktiven Lager.», W8 nur bei Chat «lesen» oder «schreiben», sonst «Dieses Widget gibt es für dein Konto nicht.».
- **Notfall (W7):** Jede Zeile ist ein Anruf (`ACTION_DIAL`, die Person wählt selbst). 144 und 1414 sind fest (`SwissEmergency`); gross kommen «Lagerleitung» und «Lagerarzt» dazu (beschriftet mit der Funktion, nie dem Namen; die Nummer wird gewählt, nie gezeigt). Bedienbar in jedem Zustand. **Abweichung:** Bei «Kein Lager» zeigt das Board nur einen Satz; die App zeigt zusätzlich die zwei Zeilen zum Anrufen.
- **Ziele:** Die Fläche öffnet das Ziel (W1 das Programm, W2 die Liste und jede Zeile ihr Programm, W3 «Heute», W6 «Meine» Aufgaben, W8 den Chat), über dieselbe Weiche wie ein Push (Kinder-Schutz `ChildRules.allows`). «Fehler» lädt das Widget neu (Board). Abgemeldet, Gesperrt und Kein Lager öffnen die App dort, wo die Person zuletzt war.
- **Texte der Boards:** Die Abgemeldet-Sätze von W2, W3, W6 und W8 sind im Board von W1 kopiert; die App nennt je Widget das Richtige. Vor und nach dem Lager zeigt W3 einen Satz («Das Lager beginnt in 3 Tagen.»), weil das Board den Fall nicht nennt. Die Vorschau trägt ein festes Datum (12. Dezember 2026) wie das Board.

## Namen: Deutsch → Englisch

Bezeichner im Code sind Englisch, Texte (`strings.xml`) und Kommentare Deutsch; Feldnamen der API bleiben über `@SerialName` erhalten.

| Design-Baustein (Deutsch) | Compose-Name |
| --- | --- |
| Programm, Programme | `Program`, `ProgramList`, Paket `programs`, `ProgramsApi`, `ProgramsViewModel` |
| Anlass, Termin | `Event` (Paket `termine`, `EventsScreen`, `EventViewModel`) |
| Stufe | `AgeGroup` (`ChatAgeGroup`, `ProgramAgeGroup`, `ProfileAgeGroup`) |
| Stufenleitung (SL) | `GroupLeader` (`groupLeaders`, `isGroupLeader`) |
| Leitung, Leitende | `Leader` |
| Kind, Eltern | `Child`, `Parent` (Konto eines Kindes: `ChildAccount`) |
| Anmeldung | `Registration` (`RegistrationSection`, `ownRegistration`) |
| Zusage, Antwort (Ja/Nein) | `Rsvp` (`RsvpCard`, `RsvpState`); Server-Antworten heissen `Response` |
| Pille | `Pill` (Form `Pill`, Baustein `PickPill`) |
| Nachricht, Verlauf | `Message`, `Conversation` (`ChatConversationScreen`) |
| Chatliste, Einzelchat, Gruppenchat | `ChatList`, `ChatListScreen`, `openDirectChat`, `isGroup` |
| Mitlesen | `chat_read_along` (Text) |
| Sitzung, Speicher, Herkunft | `Session`, `Storage`, `Origin` (`SessionStorage`, `SessionInterceptor`) |
| Fehler, Laden, Leer, Zustand | `Error` (`ApiError`, `ErrorPage`, `ApiResult.Failure`), `Loading`, `Empty`, `State` |
| Lager, Lagerwahl, Änderung in der Warteschlange | `Camp` (`CampApi`, `CampViewModel`, `CampRole`), Paket `lager`, `QueuedChange` (`OfflineQueue`, `QueueState`) |
| Teilnehmende, Zimmer, Fahrt, Gruppe, Dienst, Schicht, Diensttausch, Abzählen | `Participant`, `Room`, `Trip`, `Group`, `Duty`, `Shift`, `Swap`, `CountEntry` (`PlanningApi`, `PlanningViewModel`) |
| Lädeli, Warenkorb, Bestellung | `Shop` (`ShopScreen`, `ShopViewModel`), `Cart`, `OrderAttempt` (Paket `laden`) |
| Kopf, Dock, Bereichspille | `Header`, `Dock`, `ModeSwitch` |
| Knöpfe | `PrimaryButton`, `OutlinedPillButton`, `TextActionButton`, `DashedButton`, `RoundButton`, `HeaderButton` |
| Hinweis, Stand-Leiste, Sperrschicht | `Notice` (`NoticeBanner`), `StandBar`, `BusyOverlay` |
| Fokus, Fokusring | `Focus`, `focusRing` |
| Abstände, Grössen, Formen | `Spacing`, `Sizes`, `Radius`, `CeviShapes` |
| Farben, Nacht, Tag | `CeviColors`, `CeviNight`, `CeviDay` |
| Schrift | `CeviTypography`, `CeviType` |
| Zeitleiste, Kachel, Fakten | `Timeline`, `Tile`, `Facts` |
| Aktion | `Action` (`ActionState`, `ActionMessage`) |

## Grössen und Werte: das Design System gilt, nicht die Mockups

Zwischen dem Design System (`tokens.json`, Brandbook) und einzelnen Boards kann es kleine Abweichungen geben. **Es gelten immer die Werte des Design Systems**, die Boards zeigen nur Aufbau und Anordnung (Entscheid 2026-10-30). Aus dem Design-Neustart sind keine solchen Abweichungen bekannt: Tokens (Version 3) und Boards stammen aus einer Quelle. Wo eine auftaucht, hier eintragen.

## Ausrichtung

Die App läuft nur im Hochformat (`screenOrientation="portrait"`, Entscheid 2026-10-30), eine Spalte, Textbreite höchstens 640 dp (`Sizes.contentMaxWidth`). Das weicht von der Checkliste Barrierefreiheit 5.8 ab (Querformat bedienbar). Auf grossen Bildschirmen (ab 600 dp, Tablet, Faltgerät) ignoriert Android die Sperre; die App hat dort kein eigenes Layout (kein senkrechtes Dock, keine Raster), die Spalte bleibt schmal. Wer das Telefon nur quer halten kann, kann die App nicht bedienen: Das ist als offener Punkt im PR von #17 genannt.

## Prüfen

`ContrastTest` rechnet die Textpaare beider Themen nach (Text 4.5:1, `outline` und `focus` 3:1), `WidgetContrastTest` die der Widgets, `TokensTest` vergleicht Farben, Schrift, Abstände, Grössen und Ecken mit der Kopie von `tokens.json`. Ändert sich ein Wert, laufen die Tests mit; bei jeder neuen Version von `tokens.json` die Kopie in `app/src/test/resources/design/` ersetzen. Der Katalog (`CatalogActivity`, nur Debug) zeigt alle Bausteine in Nacht, Tag und 200 %. **Offen für den Gerätedurchgang:** Nacht, Tag, 200 % (nicht lineare Schrift gegen die Soll-Werte), TalkBack (Karten als Satz, Live-Regionen, Dock, Pille, Blätter), Switch Access, Start mit abweichender Darstellung, Widgets in beiden Themen und auf dem Sperrbildschirm, Kaltstart ohne Netz, Downloads, Sperre nach 30 Sekunden.
