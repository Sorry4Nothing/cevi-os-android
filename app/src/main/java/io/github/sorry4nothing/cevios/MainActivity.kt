package io.github.sorry4nothing.cevios

import io.github.sorry4nothing.cevios.ui.screenTransition
import io.github.sorry4nothing.cevios.lager.AgendaScreen
import io.github.sorry4nothing.cevios.lager.ArchiveApi
import io.github.sorry4nothing.cevios.lager.ArchiveRights
import io.github.sorry4nothing.cevios.lager.ArchiveViewModel
import io.github.sorry4nothing.cevios.lager.SearchDestination
import io.github.sorry4nothing.cevios.lager.sharePdf
import io.github.sorry4nothing.cevios.push.OpenCampObject
import io.github.sorry4nothing.cevios.lager.AndroidCommsTexts
import io.github.sorry4nothing.cevios.lager.AndroidTaskTexts
import io.github.sorry4nothing.cevios.lager.CampTarget
import io.github.sorry4nothing.cevios.lager.CommsApi
import io.github.sorry4nothing.cevios.lager.CommsViewModel
import io.github.sorry4nothing.cevios.lager.InboxScreen
import io.github.sorry4nothing.cevios.lager.LagerNotificationsScreen
import io.github.sorry4nothing.cevios.lager.MeetingListScreen
import io.github.sorry4nothing.cevios.lager.MeetingModeScreen
import io.github.sorry4nothing.cevios.lager.MeetingRights
import io.github.sorry4nothing.cevios.lager.MeetingRules
import io.github.sorry4nothing.cevios.lager.MeetingsApi
import io.github.sorry4nothing.cevios.lager.LiveApi
import io.github.sorry4nothing.cevios.lager.LiveArea
import io.github.sorry4nothing.cevios.lager.LiveFrame
import io.github.sorry4nothing.cevios.lager.LiveNav
import io.github.sorry4nothing.cevios.lager.LiveRights
import io.github.sorry4nothing.cevios.lager.LiveScreen
import io.github.sorry4nothing.cevios.lager.LiveViewModel
import io.github.sorry4nothing.cevios.lager.PlanArea
import io.github.sorry4nothing.cevios.lager.PlanRights
import io.github.sorry4nothing.cevios.lager.PlanScreen
import io.github.sorry4nothing.cevios.lager.PlanningApi
import io.github.sorry4nothing.cevios.lager.PlanningViewModel
import io.github.sorry4nothing.cevios.lager.RessortPerson
import io.github.sorry4nothing.cevios.lager.MeetingsViewModel
import io.github.sorry4nothing.cevios.lager.MentionsScreen
import io.github.sorry4nothing.cevios.lager.MinutesScreen
import io.github.sorry4nothing.cevios.lager.PinboardScreen
import io.github.sorry4nothing.cevios.lager.PostEditorScreen
import io.github.sorry4nothing.cevios.lager.RecipientChoices
import io.github.sorry4nothing.cevios.lager.TaskRules
import io.github.sorry4nothing.cevios.lager.campTargetFor
import io.github.sorry4nothing.cevios.lager.todayInCamp
import io.github.sorry4nothing.cevios.lager.clearSharedFiles
import io.github.sorry4nothing.cevios.lager.shareCalendarFile
import io.github.sorry4nothing.cevios.lager.CampApi
import io.github.sorry4nothing.cevios.lager.NO_PERMISSIONS
import io.github.sorry4nothing.cevios.lager.permissions
import io.github.sorry4nothing.cevios.lager.LeadershipStart
import io.github.sorry4nothing.cevios.lager.RessortListScreen
import io.github.sorry4nothing.cevios.lager.RessortScreen
import io.github.sorry4nothing.cevios.lager.QuickCapturePage
import io.github.sorry4nothing.cevios.lager.StartFab
import io.github.sorry4nothing.cevios.lager.TaskDetailScreen
import io.github.sorry4nothing.cevios.lager.TaskPerson
import io.github.sorry4nothing.cevios.lager.TaskRights
import io.github.sorry4nothing.cevios.lager.TaskView
import io.github.sorry4nothing.cevios.lager.TasksApi
import io.github.sorry4nothing.cevios.lager.TasksScreen
import io.github.sorry4nothing.cevios.lager.TasksViewModel
import io.github.sorry4nothing.cevios.lager.TeamStart
import io.github.sorry4nothing.cevios.lager.CampInfo
import io.github.sorry4nothing.cevios.lager.CampListScreen
import io.github.sorry4nothing.cevios.lager.CampStartScreen
import io.github.sorry4nothing.cevios.lager.CampCache
import io.github.sorry4nothing.cevios.lager.CampQueueStore
import io.github.sorry4nothing.cevios.lager.CampViewModel
import io.github.sorry4nothing.cevios.lager.LocalDownloads
import io.github.sorry4nothing.cevios.downloads.Downloads
import io.github.sorry4nothing.cevios.downloads.DownloadsViewModel
import io.github.sorry4nothing.cevios.downloads.LinkDownloader
import io.github.sorry4nothing.cevios.lager.LocalMoreBack
import io.github.sorry4nothing.cevios.lager.LocalStaleSince
import io.github.sorry4nothing.cevios.lager.OfflineStart
import io.github.sorry4nothing.cevios.lager.ChangeState
import io.github.sorry4nothing.cevios.lager.CheckApi
import io.github.sorry4nothing.cevios.lager.CheckRights
import io.github.sorry4nothing.cevios.lager.CheckViewModel
import io.github.sorry4nothing.cevios.lager.ConflictScreen
import io.github.sorry4nothing.cevios.lager.ModeMenu
import io.github.sorry4nothing.cevios.lager.MoreEntry
import io.github.sorry4nothing.cevios.lager.MoreSheet
import io.github.sorry4nothing.cevios.lager.QueueScreen
import io.github.sorry4nothing.cevios.lager.QueueState
import io.github.sorry4nothing.cevios.ui.LocalModeSwitch
import io.github.sorry4nothing.cevios.ui.Area
import io.github.sorry4nothing.cevios.ui.Docks
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.AreaErrorTexts
import io.github.sorry4nothing.cevios.ui.LocalAreaErrorTexts
import io.github.sorry4nothing.cevios.ui.LocalMaintenance
import io.github.sorry4nothing.cevios.ui.LocalOpenQueue
import io.github.sorry4nothing.cevios.ui.LocalOpenStore
import io.github.sorry4nothing.cevios.ui.openPlayStore
import io.github.sorry4nothing.cevios.ui.LocalAreaSubtitle
import io.github.sorry4nothing.cevios.ui.LocalProfileEntry
import io.github.sorry4nothing.cevios.ui.LocalReselect
import io.github.sorry4nothing.cevios.ui.NavStore
import io.github.sorry4nothing.cevios.ui.NavMemory
import io.github.sorry4nothing.cevios.ui.ProfileEntry
import io.github.sorry4nothing.cevios.ui.ReselectHost
import io.github.sorry4nothing.cevios.ui.areaTransition
import io.github.sorry4nothing.cevios.ui.backOnTab
import io.github.sorry4nothing.cevios.ui.reselect
import io.github.sorry4nothing.cevios.lager.placementOf
import io.github.sorry4nothing.cevios.lager.PlanOverviewRules
import io.github.sorry4nothing.cevios.lager.PlanOverviewScreen
import io.github.sorry4nothing.cevios.ui.ModeSwitch
import io.github.sorry4nothing.cevios.ui.rememberMotionEnabled
import io.github.sorry4nothing.cevios.ui.loginTransition
import io.github.sorry4nothing.cevios.ui.tabTransition
import io.github.sorry4nothing.cevios.security.LockOutcome
import io.github.sorry4nothing.cevios.security.BiometricPrompter
import io.github.sorry4nothing.cevios.security.AppLock
import io.github.sorry4nothing.cevios.widget.WidgetPreviews
import io.github.sorry4nothing.cevios.widget.WidgetProvider
import io.github.sorry4nothing.cevios.widget.forgetWidgets
import io.github.sorry4nothing.cevios.auth.LockedScreen
import io.github.sorry4nothing.cevios.auth.SessionScope
import io.github.sorry4nothing.cevios.security.shouldRelock
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.mutableLongStateOf
import android.os.SystemClock
import androidx.compose.runtime.SideEffect
import android.view.WindowManager
import android.app.Activity
import androidx.compose.animation.AnimatedContent
import android.Manifest
import android.app.LocaleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.sorry4nothing.cevios.info.InfoApi
import io.github.sorry4nothing.cevios.info.InfoHost
import io.github.sorry4nothing.cevios.info.InfoPage
import io.github.sorry4nothing.cevios.info.InfoViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import io.github.sorry4nothing.cevios.auth.AuthApi
import io.github.sorry4nothing.cevios.auth.ChildProfileLinks
import io.github.sorry4nothing.cevios.auth.ChildProfileScreen
import io.github.sorry4nothing.cevios.child.ChildChat
import io.github.sorry4nothing.cevios.child.ChildInactiveScreen
import io.github.sorry4nothing.cevios.child.ChildRules
import io.github.sorry4nothing.cevios.auth.PlayIntegrity
import io.github.sorry4nothing.cevios.auth.AuthState
import io.github.sorry4nothing.cevios.auth.AuthViewModel
import io.github.sorry4nothing.cevios.auth.FormState
import io.github.sorry4nothing.cevios.auth.CropImageScreen
import io.github.sorry4nothing.cevios.auth.BiometricChangedScreen
import io.github.sorry4nothing.cevios.auth.StartFailedScreen
import io.github.sorry4nothing.cevios.auth.LoginScreen
import io.github.sorry4nothing.cevios.auth.PasswordScreen
import io.github.sorry4nothing.cevios.auth.AppearanceScreen
import io.github.sorry4nothing.cevios.auth.LockCalendarScreen
import io.github.sorry4nothing.cevios.auth.ProfileLinks
import io.github.sorry4nothing.cevios.auth.ProfileScreen
import io.github.sorry4nothing.cevios.auth.formErrorText
import io.github.sorry4nothing.cevios.auth.StartScreen
import io.github.sorry4nothing.cevios.auth.WelcomeScreen
import io.github.sorry4nothing.cevios.chat.ChatApi
import io.github.sorry4nothing.cevios.chat.ChatListScreen
import io.github.sorry4nothing.cevios.chat.ChatConversationScreen
import io.github.sorry4nothing.cevios.chat.ChatViewModel
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.chat.Outbox
import io.github.sorry4nothing.cevios.contacts.PhoneRules
import io.github.sorry4nothing.cevios.images.LocalProfileImages
import io.github.sorry4nothing.cevios.images.ProfileImageApi
import io.github.sorry4nothing.cevios.images.ProfileImageEncoder
import io.github.sorry4nothing.cevios.images.ProfileImages
import io.github.sorry4nothing.cevios.images.LocalStageLogos
import io.github.sorry4nothing.cevios.images.LocalStageNames
import io.github.sorry4nothing.cevios.images.StageLogos
import io.github.sorry4nothing.cevios.contacts.PhoneScreen
import io.github.sorry4nothing.cevios.net.ApiClient
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.push.Notifications
import io.github.sorry4nothing.cevios.push.OpenChat
import io.github.sorry4nothing.cevios.push.NotificationsScreen
import io.github.sorry4nothing.cevios.push.PermissionExplainScreen
import io.github.sorry4nothing.cevios.push.PushApi
import io.github.sorry4nothing.cevios.push.PushTarget
import io.github.sorry4nothing.cevios.push.WidgetArea
import io.github.sorry4nothing.cevios.push.PushToken
import io.github.sorry4nothing.cevios.push.PushViewModel
import io.github.sorry4nothing.cevios.lager.WriteErrorBanner
import io.github.sorry4nothing.cevios.termine.CalendarLinkSection
import io.github.sorry4nothing.cevios.termine.CalendarLinkViewModel
import io.github.sorry4nothing.cevios.termine.EventScreen
import io.github.sorry4nothing.cevios.termine.EventViewModel
import io.github.sorry4nothing.cevios.termine.ProposalScreen
import io.github.sorry4nothing.cevios.termine.ProposalsViewModel
import io.github.sorry4nothing.cevios.termine.RoomDecisionScreen
import io.github.sorry4nothing.cevios.termine.RoomDecisionsViewModel
import io.github.sorry4nothing.cevios.termine.decisionRowCount
import io.github.sorry4nothing.cevios.termine.RequestTab
import io.github.sorry4nothing.cevios.termine.RequestsScreen
import io.github.sorry4nothing.cevios.termine.openRequestCount
import io.github.sorry4nothing.cevios.termine.RoomRequestScreen
import io.github.sorry4nothing.cevios.termine.RoomsViewModel
import io.github.sorry4nothing.cevios.laden.CartScreen
import io.github.sorry4nothing.cevios.laden.OrdersScreen
import io.github.sorry4nothing.cevios.laden.SentScreen
import io.github.sorry4nothing.cevios.laden.ShopApi
import io.github.sorry4nothing.cevios.laden.ShopScreen
import io.github.sorry4nothing.cevios.laden.ShopViewModel
import io.github.sorry4nothing.cevios.termine.TermineApi
import io.github.sorry4nothing.cevios.programs.ProgramDetailScreen
import io.github.sorry4nothing.cevios.programs.ProgramsApi
import io.github.sorry4nothing.cevios.programs.ProgramListScreen
import io.github.sorry4nothing.cevios.programs.RegistrationsRules
import io.github.sorry4nothing.cevios.programs.childSummary
import io.github.sorry4nothing.cevios.programs.shortDay
import io.github.sorry4nothing.cevios.programs.startDay
import io.github.sorry4nothing.cevios.programs.RegistrationsScreen
import io.github.sorry4nothing.cevios.programs.weekdayShort
import io.github.sorry4nothing.cevios.programs.ProgramsViewModel
import io.github.sorry4nothing.cevios.ui.MainScaffold
import io.github.sorry4nothing.cevios.ui.Destination
import io.github.sorry4nothing.cevios.ui.DockMark
import io.github.sorry4nothing.cevios.ui.LocalDockMarks
import androidx.compose.ui.res.pluralStringResource
import io.github.sorry4nothing.cevios.termine.EventsScreen
import io.github.sorry4nothing.cevios.termine.openEventCount
import io.github.sorry4nothing.cevios.ui.BusyOverlay
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.theme.CeviTheme
import io.github.sorry4nothing.cevios.ui.theme.AppearanceStore
import io.github.sorry4nothing.cevios.ui.theme.applyAppearance
import io.github.sorry4nothing.cevios.ui.theme.changeAppearance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** So oft fragt ein offener Chat den Server nach neuen Nachrichten, solange die App im Vordergrund ist (Takt laut API). */
private const val CHAT_POLL_INTERVAL_MS = 5_000L

/** So oft fragt die sichtbare Chatliste nach: So kommen die Zähler «ungelesen» an (Takt laut API). */
private const val LIST_POLL_INTERVAL_MS = 30_000L

/** So oft liest das offene Programm Stand und Kontakte still neu. */
private const val DETAIL_POLL_INTERVAL_MS = 15_000L

class MainActivity : FragmentActivity() {
    /** Wohin das Tippen auf einen Push führt; bleibt stehen, bis die Person angemeldet ist und der Bildschirm es aufgreift. */
    private var pushTarget by mutableStateOf<PushTarget?>(null)

    private fun targetOf(intent: Intent?) = PushTarget.from(intent?.getStringExtra("typ"), intent?.getStringExtra("id"))

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        targetOf(intent)?.let { pushTarget = it }
    }

    /** Das Widget lädt, solange die App im Vordergrund ist: Im Energiesparmodus hat nur sie dann Netz. */
    override fun onStart() {
        super.onStart()
        WidgetProvider.refreshAll(applicationContext)
    }

    /** Anmelden und Abmelden betreffen das Widget; es braucht dafür kein Netz. */
    override fun onStop() {
        super.onStop()
        WidgetProvider.refreshAll(applicationContext)
    }

    /** Die gewählte Darstellung gilt von der ersten Zeichnung an (Einstellung «Darstellung»). */
    override fun attachBaseContext(newBase: Context) {
        applyAppearance(newBase)
        super.attachBaseContext(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Der Start lief mit dem Theme des Splash (Manifest); ab jetzt gilt das Theme der App.
        setTheme(R.style.Theme_CeviOS)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Auch auf einem englisch gestellten Gerät liest der Screenreader die App mit deutscher Aussprache vor (ab Android 13).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags("de")
        }
        Notifications.createChannels(applicationContext)
        WidgetPreviews.publish(applicationContext)
        // Nach Drehen oder Prozess-Ende gilt der Push nicht noch einmal: Das Intent ist dann dasselbe wie beim ersten Start.
        if (savedInstanceState == null) pushTarget = targetOf(intent)
        val client = ApiClient.create(applicationContext, CampCache.create(applicationContext))
        val lock = AppLock(applicationContext)
        val prompter = BiometricPrompter(this, lock)
        setContent { CeviTheme { Root(client, lock, prompter, pushTarget) { pushTarget = null } } }
    }
}

/** Je nach Anmeldestand: Start, Fehler, Anmelden, Passwort wählen, Willkommen oder die App selbst. */
@Composable
private fun Root(client: ApiClient, lock: AppLock, prompter: BiometricPrompter, pushTarget: PushTarget?, onPushTargetHandled: () -> Unit) {
    val widgetContext = LocalContext.current.applicationContext
    val authApi = remember(client) { AuthApi(client, PlayIntegrity.forBuild(widgetContext)) }
    // Abmelden und Sitzungsende: Auch Stand und Wahl der Widgets und geteilte Dateien im Cache verschwinden.
    // Ohne Netz öffnet die App das zuletzt benutzte Lager aus dem verschlüsselten Zwischenspeicher (F-45), statt eine Fehlerseite zu zeigen.
    val offlineStart = remember(client) { OfflineStart(client.cache) }
    val auth = viewModel {
        AuthViewModel(
            authApi, client.unauthorized, client.forbidden,
            { client.forgetSession(); forgetWidgets(widgetContext); clearSharedFiles(widgetContext); Downloads.clear(widgetContext); NavStore.clear(widgetContext) },
            lock, client::hasSession,
            offlineEntry = { offlineStart.entry(NavStore(widgetContext).read()) },
        )
    }
    val state by auth.state.collectAsState()
    val form by auth.form.collectAsState()
    val passwordSaved by auth.passwordSaved.collectAsState()
    val imageForm by auth.imageForm.collectAsState()
    val pending by client.pending.collectAsState()
    val context = LocalContext.current
    val lockEnabled by auth.lockEnabled.collectAsState()
    var stoppedAt by remember { mutableLongStateOf(0L) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stoppedAt = SystemClock.elapsedRealtime() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (shouldRelock(if (stoppedAt == 0L) null else SystemClock.elapsedRealtime() - stoppedAt)) auth.relock()
        stoppedAt = 0L
    }
    val lockAvailable = remember { lock.isAvailable() }
    val onLockChange: (Boolean) -> Unit = { on ->
        if (on) {
            prompter.enable { if (it == LockOutcome.Success) auth.lockTurnedOn() else if (it == LockOutcome.Failed) auth.unlockFailed() }
        } else {
            auth.turnLockOff()
        }
    }
    // Ist das Entsperren an, zeigen weder Bildschirmfotos noch «Zuletzt benutzt» etwas von der App.
    SideEffect {
        val window = (context as? Activity)?.window
        if (lockEnabled) window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    // Datenschutz, Support und «Konto löschen lassen» zeigt die App selbst, auch vor der Anmeldung (die Seiten sind öffentlich).
    val info = viewModel { InfoViewModel(InfoApi(client)) }
    val infoStack by info.stack.collectAsState()
    // Ein anderer Anmeldestand schliesst die Seite: Sie gehörte zum Bildschirm davor.
    LaunchedEffect(state::class) { info.close() }
    val motion = rememberMotionEnabled()
    // Nach dem Entsperren bleiben Eingaben und der Ort in der App erhalten (F-62): Der Zustand der Seiten liegt hier, solange die
    // Person angemeldet bleibt; mit dem Ende der Sitzung erbt die nächste Person nichts davon.
    val saveable = rememberSaveableStateHolder()
    LaunchedEffect(state) {
        if (state is AuthState.SignedOut) {
            saveable.removeState(SESSION_STATE_KEY)
            saveable.removeState(OFFLINE_STATE_KEY)
        }
    }
    val maintenance by client.maintenance.collectAsState()
    val openStore = remember(context) { { openPlayStore(context) } }
    CompositionLocalProvider(LocalMaintenance provides maintenance, LocalOpenStore provides openStore) {
    Surface(Modifier.fillMaxSize()) {
        // Über dem Start gibt es keinen zweiten Ladekreis; Anmelden und Passwort zeigen den Lauf im Knopf (Boards AU4, AU5).
        BusyOverlay(busy = pending > 0 && state !is AuthState.Loading && state !is AuthState.SignedOut && state !is AuthState.MustChangePassword) {
            AnimatedContent(
                state,
                transitionSpec = { loginTransition(initialState, motion) },
                contentKey = { it::class },
                label = "anmeldung",
            ) { current ->
                when (current) {
                    AuthState.Loading -> StartScreen()
                    AuthState.Locked -> LockedScreen(
                        form,
                        onUnlock = {
                            prompter.unlock {
                                when (it) {
                                    LockOutcome.Success -> auth.unlock()
                                    LockOutcome.Invalidated -> auth.lockInvalidated()
                                    LockOutcome.Failed -> auth.unlockFailed()
                                    LockOutcome.Declined -> Unit
                                }
                            }
                        },
                        onUsePassword = auth::signOut,
                    )
                    is AuthState.Failed -> StartFailedScreen(current, onRetry = auth::start, onOpenCamp = auth::openOfflineCamp)
                    is AuthState.SignedOut -> {
                        var loginRequested by rememberSaveable { mutableStateOf(false) }
                        when {
                            current.biometricChanged && !loginRequested -> BiometricChangedScreen(onSignIn = { loginRequested = true })
                            current.expired && !loginRequested -> Box(Modifier.safeDrawingPadding()) {
                                ErrorState(ApiError.NOT_SIGNED_IN, onRetry = {}, onSignIn = { loginRequested = true })
                            }
                            else -> LoginScreen(form, onSignIn = auth::signIn)
                        }
                    }
                    AuthState.MustChangePassword -> PasswordScreen(
                        first = true, form, onSave = auth::changePassword, startPasswordKnown = auth.startPasswordKnown.collectAsState().value,
                        onSignOut = auth::signOut,
                    )
                    is AuthState.Welcome -> if (infoStack.isNotEmpty()) {
                        InfoHost(info, stringResource(R.string.back_to_welcome))
                    } else {
                        WelcomeScreen(
                            profile = current.profile,
                            passwordSaved = passwordSaved,
                            form = form,
                            onReadPrivacy = { info.open(InfoPage.PRIVACY) },
                            onAccept = auth::acceptPrivacy,
                            lockAvailable = lockAvailable,
                            lockEnabled = lockEnabled,
                            onLockChange = onLockChange,
                        )
                    }
                    is AuthState.SignedIn -> saveable.SaveableStateProvider(SESSION_STATE_KEY) {
                        SessionContent(
                            client, current.profile, current.scope, offlineCamp = null, offlineStart,
                            passwordSaved, form, imageForm, auth, pushTarget, onPushTargetHandled, info, lockAvailable, lockEnabled, onLockChange, resumed = current.resumed,
                        )
                    }
                    // Ohne Netz: nur das gespeicherte Lager, bis das Netz zurück ist (die App fragt im Hintergrund).
                    is AuthState.Offline -> saveable.SaveableStateProvider(OFFLINE_STATE_KEY) {
                        SessionContent(
                            client, current.profile, current.scope, offlineCamp = current.campId, offlineStart,
                            passwordSaved, form, imageForm, auth, null, {}, info, lockAvailable, lockEnabled, onLockChange,
                        )
                    }
                }
            }
        }
    }
    }
}

private const val SESSION_STATE_KEY = "sitzung"
private const val OFFLINE_STATE_KEY = "ohne-netz"

/**
 * Die App einer angemeldeten Person. `offlineCamp` ist gesetzt, wenn die App ohne Netz gestartet ist (F-45): Dann zeigt sie nur
 * dieses Lager aus dem verschlüsselten Zwischenspeicher.
 */
@Composable
private fun SessionContent(
    client: ApiClient,
    profile: Profile,
    scope: SessionScope,
    offlineCamp: String?,
    offlineStart: OfflineStart,
    passwordSaved: Boolean,
    form: FormState,
    imageForm: FormState,
    auth: AuthViewModel,
    pushTarget: PushTarget?,
    onPushTargetHandled: () -> Unit,
    info: InfoViewModel,
    lockAvailable: Boolean,
    lockEnabled: Boolean,
    onLockChange: (Boolean) -> Unit,
    resumed: Boolean = false,
) {
    CompositionLocalProvider(LocalViewModelStoreOwner provides scope) {
        // Die Bilder der Sitzung liegen im Speicher der Sitzung und verschwinden mit ihr.
        val images = viewModel { ProfileImages(ProfileImageApi(client)) }
        val stageModel = viewModel { StageLogos(ProgramsApi(client)) }
        val stageLogos by stageModel.paths.collectAsState()
        val stageNamesById by stageModel.names.collectAsState()
        val staleSince by client.staleSince.collectAsState()
        CompositionLocalProvider(LocalProfileImages provides images, LocalStageLogos provides stageLogos, LocalStageNames provides stageNamesById, LocalStaleSince provides staleSince) {
            MainContent(
                ProgramsApi(client), ChatApi(client), PushApi(client), CampApi(client), TasksApi(client), MeetingsApi(client), CommsApi(client), PlanningApi(client), LiveApi(client), ArchiveApi(client), CheckApi(client), TermineApi(client), profile,
                passwordSaved, form, imageForm, auth,
                pushTarget, onPushTargetHandled,
                info = info,
                lockAvailable = lockAvailable,
                lockEnabled = lockEnabled,
                onLockChange = onLockChange,
                shopApi = ShopApi(client),
                offlineCamp = offlineCamp,
                offlineStart = offlineStart,
                resumed = resumed,
            )
        }
    }
}

/** Der Bildschirm, den `MainContent` zeigt; `depth` bestimmt die Richtung des Übergangs (tiefer: von rechts herein). */
private val CampErrorTexts = AreaErrorTexts(R.string.state_camp_404_text, R.string.state_camp_forbidden_text)

internal sealed interface Screen {
    val depth: Int

    data object Home : Screen { override val depth = 0 }
    data object Phone : Screen { override val depth = 1 }
    data object Notifications : Screen { override val depth = 1 }
    data object Password : Screen { override val depth = 1 }
    data class CropImage(val uri: Uri) : Screen { override val depth = 1 }
    data class Info(val page: InfoPage) : Screen { override val depth = 1 }
    data class Program(val programId: String) : Screen { override val depth = 1 }
    data class Chat(val chatId: String) : Screen { override val depth = 1 }
    data object Queue : Screen { override val depth = 1 }

    /** L8: «Schnell erfassen» als ganze Seite. */
    data object QuickCapture : Screen { override val depth = 2 }
    data class Task(val taskId: String) : Screen { override val depth = 1 }
    data object Ressorts : Screen { override val depth = 1 }
    data object Meetings : Screen { override val depth = 1 }
    data class Agenda(val meetingId: String) : Screen { override val depth = 2 }
    data class Minutes(val meetingId: String) : Screen { override val depth = 3 }
    data class MeetingMode(val meetingId: String) : Screen { override val depth = 3 }
    data object Mentions : Screen { override val depth = 1 }
    data class Plan(val area: PlanArea) : Screen { override val depth = 1 }
    data class Live(val area: LiveArea) : Screen { override val depth = if (area == LiveArea.DAY) 2 else 1 }
    data object Inbox : Screen { override val depth = 1 }
    data object LagerNotifications : Screen { override val depth = 1 }
    data class PostEditor(val postId: String?) : Screen { override val depth = 2 }
    data object DirectConflict : Screen { override val depth = 4 }
    data class RessortPage(val ressortId: String) : Screen { override val depth = 2 }
    data class Conflict(val changeId: String) : Screen { override val depth = 2 }
    data class Registrations(val programId: String) : Screen { override val depth = 2 }
    data class Event(val eventId: String) : Screen { override val depth = 2 }
    data object Proposal : Screen { override val depth = 2 }
    data object Requests : Screen { override val depth = 1 }
    data object RoomRequest : Screen { override val depth = 2 }
    data object ShopCart : Screen { override val depth = 2 }

    /** LA4: Die Bestellung ist gesendet; hier steht das Dock (Board), im Warenkorb davor nicht. */
    data object ShopSent : Screen { override val depth = 2 }
    data object ShopOrders : Screen { override val depth = 2 }
    data object RoomDecisions : Screen { override val depth = 1 }
    data object Profile : Screen { override val depth = 1 }
    data object Appearance : Screen { override val depth = 2 }
    data object LockCalendar : Screen { override val depth = 2 }

    /** PR5: die Erklärung vor der Frage des Systems nach Mitteilungen; ohne Dock, einmal nach dem ersten Anmelden. */
    data object PermissionExplain : Screen { override val depth = 1 }
    data object Pinboard : Screen { override val depth = 1 }
    data object CampChat : Screen { override val depth = 1 }
}

/** Die Seiten im Lager, in deren Kopf der Avatar steht; Konflikt, Höck-Modus und «Schnell erfassen» zeigen keinen (Boards U7, L14). */
internal fun Screen.showsProfile(): Boolean = when (this) {
    Screen.Queue, is Screen.Task, Screen.Ressorts, Screen.Meetings, is Screen.Agenda, is Screen.Minutes, Screen.Mentions, is Screen.Plan, is Screen.Live,
    Screen.Inbox, Screen.LagerNotifications, is Screen.PostEditor, is Screen.RessortPage, Screen.Pinboard,
    -> true
    else -> false
}

/**
 * Die Seiten, die das Konto eines Kindes öffnen darf (K0): die Reiter, ein Programm, der Gruppenchat (nur wenn er an ist), das Profil
 * mit Darstellung und die Rechtsseiten. Alles andere gehört dem Kind nicht: Anfragen, Räume, Mitteilungen, Telefon, Lädeli, Lager.
 */
internal fun Screen.allowedForChild(chat: ChildChat): Boolean = when (this) {
    Screen.Home, is Screen.Program, Screen.Profile, Screen.Appearance, is Screen.Info -> true
    is Screen.Chat -> ChildRules.hasChat(chat)
    // Die Erklärung vor der Frage des Systems nach Mitteilungen steht nur mit Chat (siehe `LaunchedEffect(account.id)`).
    Screen.PermissionExplain -> ChildRules.hasChat(chat)
    else -> false
}

/**
 * Ob unter dem Bildschirm das Dock steht (Board N0): auf allen Ebenen eines Reiters, auch in Details und Unterseiten. Nicht auf
 * Formularen mit fester Aktionsleiste, im Gespräch, bei Konflikt und Warteschlange, im Höck-Modus, bei Foto, Rechtsseiten und Sperre.
 */
private fun Screen.hasDock(): Boolean = when (this) {
    Screen.Home, is Screen.CropImage, is Screen.Info, Screen.DirectConflict, Screen.QuickCapture, is Screen.Conflict, Screen.Queue, is Screen.Event,
    Screen.Proposal, Screen.RoomRequest, Screen.ShopCart, is Screen.PostEditor, is Screen.Chat, is Screen.MeetingMode,
    Screen.Password, Screen.Phone, Screen.PermissionExplain,
    -> false
    else -> true
}

/**
 * Seiten der Einteilung und der Ablage mit fester Aktionsleiste unten (Boards B6-01 bis B6-14): Dort steht statt des Docks die Leiste.
 * Wer die Aktion nicht darf (Recht fehlt, Lager geschlossen), sieht die Seite mit Dock.
 */
private fun Screen.hasActionBar(plan: PlanRights, live: LiveRights, archive: ArchiveRights, writable: Boolean): Boolean = when (this) {
    is Screen.Plan -> when (area) {
        PlanArea.PARTICIPANTS -> plan.editParticipants
        PlanArea.ROOMS, PlanArea.TRIPS, PlanArea.GROUPS -> plan.edit
        PlanArea.COUNT -> writable
        PlanArea.SHIFTS, PlanArea.SWAPS -> false
    }
    is Screen.Live -> when (area) {
        LiveArea.SHOPPING -> live.readShopping && live.editShopping
        LiveArea.INFOS -> live.editInfos
        LiveArea.DOCUMENTS -> archive.editDocuments
        LiveArea.ADDRESSBOOK -> archive.readAddressBook && archive.editAddressBook
        else -> false
    }
    else -> false
}

@Composable
private fun MainContent(
    programsApi: ProgramsApi,
    chatApi: ChatApi,
    pushApi: PushApi,
    campApi: CampApi,
    tasksApi: TasksApi,
    meetingsApi: MeetingsApi,
    commsApi: CommsApi,
    planningApi: PlanningApi,
    liveApi: LiveApi,
    archiveApi: ArchiveApi,
    checkApi: CheckApi,
    termineApi: TermineApi,
    account: Profile,
    passwordSaved: Boolean,
    form: FormState,
    imageForm: FormState,
    auth: AuthViewModel,
    pushTarget: PushTarget?,
    onPushTargetHandled: () -> Unit,
    info: InfoViewModel,
    lockAvailable: Boolean,
    lockEnabled: Boolean,
    onLockChange: (Boolean) -> Unit,
    shopApi: ShopApi,
    /** Ohne Netz gestartet (F-45): Die App zeigt nur dieses Lager aus dem Zwischenspeicher, ohne Programme, Profil und Einteilung. */
    offlineCamp: String? = null,
    offlineStart: OfflineStart? = null,
    resumed: Boolean = false,
) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val appContext = context.applicationContext
    // Das Konto eines Kindes (`teilnehmer` in `GET /ich`) bekommt die eigene Oberfläche (K0): Programme, Anlässe und je nach Einstellung der Chat.
    val kid = account.child
    val childChat = kid?.chat ?: ChildChat.OFF
    val programs = viewModel { ProgramsViewModel(programsApi, child = kid != null) { WidgetProvider.refreshAll(appContext) } }
    val chat = viewModel { ChatViewModel(chatApi, enabled = kid == null || ChildRules.hasChat(childChat)) }
    val push = viewModel { PushViewModel(pushApi, account) }
    val camp = viewModel { CampViewModel(campApi, CampQueueStore(campApi.cache), autoLoad = kid == null) }
    val downloads = viewModel { DownloadsViewModel(Downloads.create(appContext), LinkDownloader(Downloads.create(appContext))) }
    val tasks = viewModel { TasksViewModel(tasksApi, camp, TaskPerson(account.id, account.name, account.ceviName), AndroidTaskTexts(appContext)) }
    val meetings = viewModel { MeetingsViewModel(meetingsApi, camp, AndroidCommsTexts(appContext)) }
    val comms = viewModel { CommsViewModel(commsApi, camp, AndroidCommsTexts(appContext)) }
    val planning = viewModel { PlanningViewModel(planningApi, camp, AndroidCommsTexts(appContext), account.id) }
    val live = viewModel { LiveViewModel(liveApi, camp, AndroidCommsTexts(appContext), account.id) }
    val archive = viewModel { ArchiveViewModel(archiveApi, meetingsApi, tasksApi, camp, AndroidCommsTexts(appContext)) }
    val check = viewModel { CheckViewModel(checkApi, camp) { AndroidCommsTexts(appContext).fieldLabels() + ("erledigt" to appContext.getString(R.string.field_done)) } }
    val calendarLink = viewModel { CalendarLinkViewModel(termineApi) }
    val proposals = viewModel { ProposalsViewModel(termineApi) }
    val rooms = viewModel { RoomsViewModel(termineApi) }
    val shop = viewModel { ShopViewModel(shopApi) }
    val roomDecisions = viewModel { RoomDecisionsViewModel(termineApi) }
    val eventForm = viewModel { EventViewModel(termineApi) }
    var notificationsOpen by rememberSaveable { mutableStateOf(false) }
    var changingPassword by rememberSaveable { mutableStateOf(false) }
    // Unterseiten des Profils: Darstellung (PR9), Entsperren und Kalender-Link (PR1c).
    var appearanceOpen by rememberSaveable { mutableStateOf(false) }
    var lockCalendarOpen by rememberSaveable { mutableStateOf(false) }
    // Die Erklärung vor der Frage des Systems nach Mitteilungen (PR5); sie steht, bis die Person «Weiter» oder «Später» wählt.
    var permissionExplainOpen by rememberSaveable { mutableStateOf(false) }
    // Bereich und Reiter des letzten Mals gelten nur beim Kaltstart; nach Drehen oder Prozess-Ende kommt der gespeicherte Zustand der Oberfläche.
    val navStore = remember { NavStore(appContext) }
    val remembered = remember { navStore.read() }
    // Bereich Lager: `campArea` schaltet das Dock um, `campId` ist das offene Lager (ohne eins zeigt Start die Lagerwahl). Jeder Bereich
    // behält seinen Reiter und seinen Stapel (Board N0): Beim Wechsel zu Programme bleibt `campId` stehen.
    var campArea by rememberSaveable { mutableStateOf(kid == null && (offlineCamp != null || remembered.area == Area.CAMP)) }
    var campId by rememberSaveable { mutableStateOf((offlineCamp ?: remembered.campId).takeIf { kid == null }) }
    var programsTab by rememberSaveable {
        val tab = remembered.tab.takeIf { remembered.area == Area.PROGRAMS } ?: Destination.PROGRAMS
        mutableStateOf(if (kid != null) Docks.keep(tab, ChildRules.dock(childChat)) else tab)
    }
    var campTab by rememberSaveable { mutableStateOf(remembered.tab.takeIf { remembered.area == Area.CAMP } ?: Destination.START) }
    val destination = if (campArea) campTab else programsTab
    fun go(to: Destination) { if (campArea) campTab = to else programsTab = to }
    // Das Profil liegt über dem Bereich (Avatar im Kopf); Zurück führt dorthin, wo man war.
    var profileOpen by rememberSaveable { mutableStateOf(false) }
    // Pinnwand und Chat sind im Lager Seiten (Start und «Mehr»), keine Reiter; `moreActive`: eine Seite aus «Mehr» ist offen.
    var pinboardOpen by rememberSaveable { mutableStateOf(false) }
    var campChatOpen by rememberSaveable { mutableStateOf(false) }
    var moreActive by rememberSaveable { mutableStateOf(false) }
    var modeMenuOpen by rememberSaveable { mutableStateOf(false) }
    var moreOpen by rememberSaveable { mutableStateOf(false) }
    var queueOpen by rememberSaveable { mutableStateOf(false) }
    var conflictId by rememberSaveable { mutableStateOf<String?>(null) }
    var openedTask by rememberSaveable { mutableStateOf<String?>(null) }
    var ressortsOpen by rememberSaveable { mutableStateOf(false) }
    var openedRessort by rememberSaveable { mutableStateOf<String?>(null) }
    // Sitzungen und Kommunikation: je ein Bildschirm, der offene Höck und der bearbeitete Beitrag.
    var meetingsOpen by rememberSaveable { mutableStateOf(false) }
    var openedMeeting by rememberSaveable { mutableStateOf<String?>(null) }
    var minutesFor by rememberSaveable { mutableStateOf<String?>(null) }
    var modeFor by rememberSaveable { mutableStateOf<String?>(null) }
    var mentionsOpen by rememberSaveable { mutableStateOf(false) }
    // Einteilung: ein Bildschirm je Bereich (Teilnehmende, Zimmer, Fahrten, Gruppen, Schichtplan, Diensttausch, Abzählen).
    var planArea by rememberSaveable { mutableStateOf<PlanArea?>(null) }
    // Im Lager: ein Bildschirm je Bereich (Heute, Tagesseite, Anwesenheit, Einkauf, Packliste, Notfall, Infos).
    var liveArea by rememberSaveable { mutableStateOf<LiveArea?>(null) }
    var liveDay by rememberSaveable { mutableStateOf<String?>(null) }
    var inboxOpen by rememberSaveable { mutableStateOf(false) }
    var lagerNotificationsOpen by rememberSaveable { mutableStateOf(false) }
    var postEditorOpen by rememberSaveable { mutableStateOf(false) }
    var editedPost by rememberSaveable { mutableStateOf<String?>(null) }
    var openedProgram by rememberSaveable { mutableStateOf<String?>(null) }
    // Termine: die Anmeldung zu einem Anlass (ID des Anlasses) und «Termin vorschlagen».
    var openedEvent by rememberSaveable { mutableStateOf<String?>(null) }
    // Woher die Anmeldung geöffnet wurde: aus dem Programm (Zurück zum Programm) oder aus der Liste der Anlässe.
    var eventFromProgram by rememberSaveable { mutableStateOf(false) }
    var proposalOpen by rememberSaveable { mutableStateOf(false) }
    // Räume: «Meine Raumanfragen» (K3) und davon aus «Raum anfragen» (K2).
    var requestsOpen by rememberSaveable { mutableStateOf(false) }
    var requestTab by rememberSaveable { mutableStateOf(RequestTab.PROPOSALS) }
    var roomRequestOpen by rememberSaveable { mutableStateOf(false) }
    // Lädeli: Artikel, Warenkorb und «Meine Bestellungen».
    var shopCartOpen by rememberSaveable { mutableStateOf(false) }
    var shopOrdersOpen by rememberSaveable { mutableStateOf(false) }
    var roomDecideOpen by rememberSaveable { mutableStateOf(false) }
    var openedChat by rememberSaveable { mutableStateOf<String?>(null) }
    var phoneOpen by rememberSaveable { mutableStateOf(false) }
    var viewingRegistrations by rememberSaveable { mutableStateOf(false) }
    // Das gewählte Profilfoto, solange die Person den Ausschnitt wählt.
    var croppingImage by rememberSaveable { mutableStateOf<Uri?>(null) }

    /** Schliesst alle Seiten des Lagers über den Reitern. */
    fun closeCampPages() {
        queueOpen = false; conflictId = null
        openedTask = null; ressortsOpen = false; openedRessort = null
        meetingsOpen = false; openedMeeting = null; minutesFor = null; modeFor = null
        mentionsOpen = false; inboxOpen = false; lagerNotificationsOpen = false; postEditorOpen = false; editedPost = null
        planArea = null; liveArea = null; liveDay = null
        pinboardOpen = false; campChatOpen = false; moreActive = false
    }
    /** Zurück zur Wurzel des Reiters: schliesst Profil und alle Seiten des aktuellen Bereichs. */
    fun closePages() {
        profileOpen = false; notificationsOpen = false; changingPassword = false; appearanceOpen = false; lockCalendarOpen = false; phoneOpen = false
        requestsOpen = false; proposalOpen = false; roomRequestOpen = false; roomDecideOpen = false
        if (campArea) {
            closeCampPages()
        } else {
            openedProgram = null; viewingRegistrations = false; openedEvent = null; shopOrdersOpen = false; shopCartOpen = false
        }
        moreActive = false
    }

    // Ein gespeichertes Passwort schliesst den Wechsel; der Hinweis erscheint im Profil.
    LaunchedEffect(passwordSaved) { if (passwordSaved) changingPassword = false }
    // Pushes brauchen das Token dieses Geräts beim Server und, ab Android 13, die Erlaubnis (einmal fragen, danach im Profil).
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(account.id) {
        push.registerDevice { PushToken.fetch(context) }
        // Erst erklärt die App, wofür sie Mitteilungen braucht; danach fragt das System (Board PR5, F-14).
        // Ein Kind braucht Mitteilungen nur für den Chat.
        if (Notifications.shouldExplain(context) && (kid == null || ChildRules.hasChat(childChat))) permissionExplainOpen = true
    }
    // Ein Ziel im Lager, das erst gilt, wenn das Lager offen ist: Wechselt es, setzt der Effekt für `campId` zuerst alles zurück.
    var pendingCamp by remember { mutableStateOf<(() -> Unit)?>(null) }
    // Widget-Ziele im Lager: «Heute», «Meine Aufgaben» (Ansicht «Meine») und «Notfall»; der Reiter steht in `placementOf`.
    val applyCampArea: (WidgetArea) -> Unit = { area ->
        go(placementOf(area).tab)
        when (area) {
            WidgetArea.CAMP_TODAY -> liveArea = LiveArea.TODAY
            WidgetArea.CAMP_EMERGENCY -> liveArea = LiveArea.EMERGENCY
            WidgetArea.CAMP_TASKS -> tasks.setView(TaskView.MINE)
            else -> Unit
        }
    }
    // Das Ziel eines Pushes im Lager liegt auf dem Reiter, zu dem es gehört (Aufgaben, Start, Einteilung), sonst unter «Mehr».
    val applyGoal: (CampTarget) -> Unit = { goal ->
        val place = placementOf(goal)
        go(place.tab)
        if (place.fromMore) moreActive = true
        when (goal) {
            is CampTarget.Task -> openedTask = goal.id
            CampTarget.Mentions -> mentionsOpen = true
            CampTarget.Pinboard -> pinboardOpen = true
            CampTarget.Inbox -> inboxOpen = true
            CampTarget.Notifications -> lagerNotificationsOpen = true
            CampTarget.Swaps -> planArea = PlanArea.SWAPS
            CampTarget.Attendance -> liveArea = LiveArea.ATTENDANCE
            CampTarget.AddressBook -> liveArea = LiveArea.ADDRESSBOOK
            CampTarget.Start -> Unit
        }
    }
    // Das Tippen auf einen Push oder ein Widget öffnet das Ziel und schliesst, was davor offen war (Board N0, «Einstiege von aussen»).
    LaunchedEffect(pushTarget) {
        val target = pushTarget ?: return@LaunchedEffect
        // Ein Kind landet nie in einem Bereich, der ihm nicht gehört (K0): Was nicht erlaubt ist, öffnet nichts.
        if (kid != null && !ChildRules.allows(target, childChat)) { onPushTargetHandled(); return@LaunchedEffect }
        profileOpen = false; notificationsOpen = false; changingPassword = false; phoneOpen = false; viewingRegistrations = false; openedEvent = null
        appearanceOpen = false; lockCalendarOpen = false
        proposalOpen = false; requestsOpen = false; roomRequestOpen = false; shopCartOpen = false; shopOrdersOpen = false; roomDecideOpen = false
        info.close()
        when (target) {
            // Beide Entscheide führen in «Meine Anfragen», in den Reiter der passenden Art; Zurück führt in den Bereich, in dem die Person war.
            is PushTarget.Proposal -> {
                openedChat = null; openedProgram = null; requestTab = RequestTab.PROPOSALS; requestsOpen = true
                proposals.loadOptions(); proposals.loadMine(); rooms.refreshMine()
            }
            is PushTarget.RoomDecision -> {
                openedChat = null; openedProgram = null; requestTab = RequestTab.ROOMS; requestsOpen = true
                proposals.loadOptions(); proposals.loadMine(); rooms.refreshMine()
            }
            is PushTarget.RoomToDecide -> { openedChat = null; openedProgram = null; roomDecideOpen = true }
            // Im Lager öffnet der Chat über der Chatliste des Lagers (Zurück bleibt im Lager), sonst auf dem Reiter «Chat».
            is PushTarget.Chat -> {
                openedProgram = null
                if (campArea && campId != null) { closeCampPages(); campChatOpen = true } else { campArea = false; go(Destination.CHAT) }
                openedChat = target.id
            }
            is PushTarget.Program -> { campArea = false; go(Destination.PROGRAMS); openedChat = null; openedProgram = target.id }
            // Widgets: die Liste der Programme, die Chatliste oder eine Lager-Seite (das Lager kennt das Widget, sonst zeigt die Lagerwahl).
            is PushTarget.Area -> {
                openedChat = null; openedProgram = null
                val place = placementOf(target.area)
                when (place.area) {
                    Area.PROGRAMS -> { campArea = false; go(place.tab) }
                    Area.CAMP -> {
                        campArea = true
                        target.campId?.let { campId = it }
                        closeCampPages()
                        go(Destination.START)
                        pendingCamp = { applyCampArea(target.area) }
                    }
                }
            }
            // Das Lager des Objekts löst der Server auf; das Ziel baut die App aus `typ` und `id` (auch beim Kaltstart).
            is PushTarget.Camp -> {
                openedChat = null; openedProgram = null
                camp.resolvePush(target.type, target.id) { found ->
                    val goal = campTargetFor(target.type, found.objectType, found.objectId)
                    campArea = true; campId = found.campId
                    closeCampPages()
                    go(Destination.START)
                    pendingCamp = { applyGoal(goal) }
                }
            }
        }
        onPushTargetHandled()
    }
    LaunchedEffect(openedTask) { openedTask?.let(tasks::openTask) ?: tasks.closeTask() }
    // Der Kalendereintrag eines Höcks, den der Server erzeugt hat, geht über die Systemauswahl weiter.
    val calendarFile by meetings.calendar.collectAsState()
    LaunchedEffect(calendarFile) {
        calendarFile?.let { file ->
            if (file.download) downloads.saveBytes("hoeck.ics", file.bytes) else shareCalendarFile(context, file.bytes)
            meetings.calendarShared()
        }
    }
    // Der Aushang, den der Server als PDF erzeugt hat, geht über die Systemauswahl weiter.
    val sharedPdf by archive.pdf.collectAsState()
    LaunchedEffect(sharedPdf) {
        sharedPdf?.let { pdf ->
            if (pdf.download) downloads.saveBytes(pdf.name + ".pdf", pdf.bytes) else sharePdf(context, pdf.bytes, pdf.name)
            archive.pdfShared()
        }
    }
    LaunchedEffect(openedRessort) { openedRessort?.let(tasks::openRessort) ?: tasks.closeRessort() }
    // Auch nach Drehen oder Prozess-Ende lädt das Offene neu: Daten bleiben nur im Arbeitsspeicher.
    // Nach dem Entsperren sind die Listen die von vorher (F-62: Eingaben bleiben, Daten vom Server laden neu).
    LaunchedEffect(resumed) {
        if (resumed) {
            programs.refreshList()
            if (kid == null || ChildRules.hasChat(childChat)) chat.loadList(silent = true)
        }
    }
    LaunchedEffect(openedProgram) { openedProgram?.let(programs::loadDetail) }
    LaunchedEffect(openedEvent) { openedEvent?.let(eventForm::load) }
    LaunchedEffect(notificationsOpen) { if (notificationsOpen) comms.loadSettings() }
    LaunchedEffect(proposalOpen) { if (proposalOpen) proposals.reloadOptions() }
    // «Meine Anfragen» liest, was das Profil geladen hat (dort steht der Zähler; auch nach Prozess-Ende läuft dieser Effekt zuerst). Nichts lädt doppelt.
    LaunchedEffect(roomRequestOpen) { if (roomRequestOpen) rooms.reloadRooms() }
    // Das Lädeli und die Bestellungen laden beim Öffnen neu; der Warenkorb bleibt im Arbeitsspeicher.
    // Das Lädeli lädt beim ersten Öffnen des Reiters mit Skelett, danach still (der Warenkorb bleibt im Arbeitsspeicher).
    LaunchedEffect(destination) {
        if (destination == Destination.SHOP) { if (shop.view.value == null) shop.reload() else shop.refresh() }
    }
    LaunchedEffect(shopOrdersOpen) { if (shopOrdersOpen) shop.reloadOrders() }
    // Eine Bestätigung («Bestellung gesendet») steht nur, solange der Warenkorb offen ist: Über das Dock verlassen, ist sie weg.
    LaunchedEffect(shopCartOpen) { if (!shopCartOpen) shop.leaveCart() }
    LaunchedEffect(roomDecideOpen) { if (roomDecideOpen) roomDecisions.reload() }
    // Der Kalender-Link lädt erst auf seiner Seite.
    LaunchedEffect(lockCalendarOpen) { if (lockCalendarOpen) calendarLink.load() }
    // Im Profil: ob die Person Termine vorschlagen darf, und die eigenen Anfragen (für den Zähler und «Meine Anfragen»).
    LaunchedEffect(profileOpen) {
        if (profileOpen && kid == null) {
            proposals.loadOptions()
            proposals.loadMine()
            rooms.refreshMine()
            roomDecisions.check()
        }
    }
    // Der Punkt am Avatar: offene Raumanfragen, über die diese Person entscheidet (nur wer zuständig ist, fragt).
    LaunchedEffect(account.decidesRoomRequests, campArea) { if (account.decidesRoomRequests) roomDecisions.check() }
    // Das Dock braucht früh zu wissen, ob es Artikel im Lädeli gibt (`GET /laden`): Der Reiter fehlt ohne Artikel.
    LaunchedEffect(Unit) { if (kid == null) shop.refresh() }
    // «Wer kommt?»: Die Seite lädt mit Skelett; im Detail lesen die Zahlen unter dem Knopf still, nur wenn die Person die Anmeldungen sehen darf.
    val openedProgramDetail = (programs.detail.collectAsState().value as? ApiResult.Ok)?.value?.takeIf { it.id == openedProgram }
    val mayOpenRegistrations = openedProgramDetail?.let { RegistrationsRules.maySee(it, (programs.profile.collectAsState().value as? ApiResult.Ok)?.value) } == true
    LaunchedEffect(viewingRegistrations, openedProgram, mayOpenRegistrations) {
        val id = openedProgram
        if (id != null) {
            if (viewingRegistrations) programs.loadRegistrations(id) else if (mayOpenRegistrations) programs.refreshRegistrations(id)
        }
    }
    LaunchedEffect(openedChat) {
        val id = openedChat
        if (id == null) chat.closeChat() else chat.openChat(id)
    }
    // Ein Push zum offenen Chat zeigt nichts (siehe PushService).
    DisposableEffect(openedChat) {
        OpenChat.id = openedChat
        onDispose { OpenChat.id = null }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // Das offene Lager lädt sein Detail und bleibt im Vordergrund aktuell (Ereignisstrom, Feed, Warteschlange).
    LaunchedEffect(campId) {
        val id = campId
        closeCampPages()
        if (id == null) {
            camp.close()
            tasks.close()
            meetings.close()
            comms.close()
            planning.close()
            live.close()
            archive.close()
            check.close()
        } else {
            camp.open(id)
            tasks.open(id)
            meetings.open(id)
            comms.open(id)
            planning.open(id)
            live.open(id)
            archive.open(id)
            check.open(id)
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { camp.follow(id) }
        }
    }
    // Die Lagerliste und die Zähler lesen still neu, wenn der Bereich wechselt.
    LaunchedEffect(campArea) { if (kid == null) camp.refreshCamps() }
    // Ein Ziel von aussen gilt erst, wenn das Lager offen ist und seine Seiten zurückgesetzt sind (der Effekt für `campId` steht davor).
    LaunchedEffect(pendingCamp, campId) { pendingCamp?.let { it(); pendingCamp = null } }
    // Die Liste der heruntergeladenen Dateien gehört zum offenen Lager. Gibt es ein Lager nicht mehr offen (aus der Liste verschwunden,
    // abgeschlossen, archiviert, Zugriff entzogen), gehen seine Downloads weg.
    LaunchedEffect(campId) { downloads.open(campId) }
    // Die Person bleibt beim Lager gespeichert (verschlüsselt, mit dem Lager gelöscht), damit die App ohne Netz starten kann (F-45).
    LaunchedEffect(campId, account.id) { if (offlineCamp == null && kid == null) campId?.let { offlineStart?.remember(it, account) } }
    val campList by camp.camps.collectAsState()
    LaunchedEffect(campList) { (campList as? ApiResult.Ok)?.let { list -> downloads.retainOnly(list.value.filterNot { it.readOnly }.map { it.id }.toSet()) } }
    // Kaltstart im Lager (Board N0): Gibt es das Lager nicht mehr oder ist es nicht mehr aktiv, geht die App zu Programme.
    var verifyRestore by remember { mutableStateOf(kid == null && remembered.area == Area.CAMP) }
    LaunchedEffect(campList, verifyRestore) {
        val list = (campList as? ApiResult.Ok)?.value ?: return@LaunchedEffect
        if (!verifyRestore) return@LaunchedEffect
        verifyRestore = false
        val kept = NavMemory(Area.CAMP, campTab, campId).resolve(list.filter { it.active }.map { it.id }.toSet())
        if (campArea && kept.area == Area.PROGRAMS) { campArea = false; campId = null; campTab = Destination.START }
    }
    // Bereich und Reiter für den nächsten Start (nur zwei Namen und die Kennung des offenen Lagers).
    LaunchedEffect(campArea, campId, campTab, programsTab) {
        navStore.write(if (campArea && campId != null) NavMemory(Area.CAMP, campTab, campId) else NavMemory(Area.PROGRAMS, programsTab, null))
    }
    val lostCamp by camp.lostAccess.collectAsState()
    LaunchedEffect(lostCamp) { lostCamp?.let(downloads::deleteCamp) }
    // Der Zähler im Dock liest einmal neu, wenn der Reiter wechselt oder ein Chat zugeht: auf den anderen Reitern nur die Zahl
    // (`GET /chats/ungelesen`, kein Inhalt), auf dem Chat-Reiter die Liste, die dort ohnehin steht. Im Takt fragt nur die sichtbare Liste.
    LaunchedEffect(destination, openedChat, phoneOpen, campChatOpen) {
        // Der Punkt an der Pille veraltet sonst auf den anderen Reitern: einmal still neu bei jedem Wechsel, ohne eigenen Takt.
        if (kid == null) launch { camp.refreshNews() }
        if (openedChat == null && !phoneOpen && (kid == null || ChildRules.hasChat(childChat))) {
            val listOpen = destination == Destination.CHAT || campChatOpen
            if (!listOpen) chat.refreshUnread() else chat.loadList(silent = true)
            if (listOpen) {
                lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        delay(LIST_POLL_INTERVAL_MS)
                        chat.loadList(silent = true)
                        camp.refreshNews()
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalDownloads provides downloads) {
    Surface(Modifier.fillMaxSize()) {
        val programId = openedProgram
        val chatId = openedChat
        val shopSent = shop.send.collectAsState().value.sent
        val detail by programs.detail.collectAsState()
        val programProfile = (programs.profile.collectAsState().value as? ApiResult.Ok)?.value
        val assignedProgram = (detail as? ApiResult.Ok)?.value?.takeIf { it.id == programId }
        val chatUnread = chat.unread.collectAsState().value ?: (chat.list.collectAsState().value as? ApiResult.Ok)?.value?.chats?.sumOf { it.unread } ?: 0
        val tabState = rememberSaveableStateHolder()
        val cropping = croppingImage
        val camps = (camp.camps.collectAsState().value as? ApiResult.Ok)?.value.orEmpty()
        val campUnread by camp.unread.collectAsState()
        val campNews by camp.news.collectAsState()
        val queueState = campId?.let { camp.queueFor(it).state.collectAsState().value } ?: QueueState()
        val online by camp.online.collectAsState()
        val lostAccess by camp.lostAccess.collectAsState()
        val campDetail = camp.detail.collectAsState().value.let { if (lostAccess != null && lostAccess == campId) ApiResult.Failure(ApiError.FORBIDDEN) else it }
        val conflict = conflictId?.let { id -> queueState.changes.firstOrNull { it.clientOpId == id && it.state == ChangeState.CONFLICT } }
        val openedCamp = (campDetail as? ApiResult.Ok)?.value?.takeIf { it.id == campId }
        val campPermissions = openedCamp?.permissions() ?: NO_PERMISSIONS
        val rights = TaskRights.of(campPermissions)
        val meetingRights = MeetingRights.of(campPermissions)
        val planRights = PlanRights.of(campPermissions)
        val liveRights = LiveRights.of(campPermissions)
        val archiveRights = ArchiveRights.of(campPermissions)
        val checkRights = CheckRights.of(campPermissions)
        SideEffect { check.rights = checkRights; tasks.rights = rights; comms.rights = meetingRights; meetings.rights = meetingRights; planning.rights = planRights; live.rights = liveRights; archive.rights = archiveRights }
        // Wer Mitteilungen schreibt, wählt auch Ressorts und Gruppen als Empfänger; ohne Recht bleiben die Listen leer.
        val recipientRessorts = (tasks.ressorts.collectAsState().value as? ApiResult.Ok)?.value
        val recipientGroups = (planning.groups.collectAsState().value as? ApiResult.Ok)?.value?.groups
        LaunchedEffect(campId, meetingRights.editPinboard, liveArea) {
            if (campId != null && rights.readRessorts && (meetingRights.editPinboard || liveArea == LiveArea.TIMELINE)) tasks.loadRessortsIfNeeded()
        }
        LaunchedEffect(campId, meetingRights.editPinboard) {
            if (campId != null && meetingRights.editPinboard) planning.loadGroups(silent = true)
        }
        LaunchedEffect(recipientRessorts, recipientGroups) {
            comms.setChoices(RecipientChoices(recipientRessorts.orEmpty().map { it.id to it.name }, recipientGroups.orEmpty().map { it.id to it.name }))
        }
        // Wer die Konfliktlösung offen hat: ein Konflikt aus den Sitzungen oder der Kommunikation (ohne Warteschlange).
        val meetingConflict by meetings.writer.conflict.collectAsState()
        val commsConflict by comms.writer.conflict.collectAsState()
        val planConflict by planning.writer.conflict.collectAsState()
        val liveConflict by live.writer.conflict.collectAsState()
        val archiveConflict by archive.writer.conflict.collectAsState()
        val planPeople by planning.people.collectAsState()
        val checkConflict by check.writer.conflict.collectAsState()
        val directConflict = meetingConflict ?: commsConflict ?: planConflict ?: liveConflict ?: archiveConflict ?: checkConflict
        val taskList = (tasks.tasks.collectAsState().value as? ApiResult.Ok)?.value.orEmpty()
        val memberList by meetings.members.collectAsState()
        // Namen für die Marken @{person:…} in Titeln und Texten: bekannte Personen aus Aufgaben und Mitgliedern.
        val personNames = remember(taskList, memberList) {
            buildMap {
                TaskRules.people(taskList, tasks.self).forEach { put(it.id, it.display) }
                memberList.forEach { put(it.id, it.display) }
            }
        }
        // Die Mitglieder des Lagers für die Personenauswahl; ohne das Recht `einteilung.lesen` fragt die App nicht.
        val mayListMembers = campPermissions.may("einteilung.lesen")
        LaunchedEffect(openedCamp?.id, mayListMembers) { if (mayListMembers) planning.loadMembers() }
        val campMembers by planning.members.collectAsState()
        LaunchedEffect(campMembers) { tasks.setMembers(campMembers?.map { TaskPerson(it.id, it.name) }) }
        // Konten, die andere Module schon kennen, ergänzen die Auswahl in der Einteilung (es gibt keine Route mit allen Mitgliedern).
        LaunchedEffect(taskList, memberList) {
            planning.setExtraPeople(
                TaskRules.people(taskList, tasks.self).map { RessortPerson(it.id, it.name, it.ceviName) } +
                    memberList.map { RessortPerson(it.id, it.name, it.ceviName) },
            )
        }
        // Die Pille nennt nur den Bereich; der Name des Lagers steht als Untertitel (`areaSubtitle`). Der Punkt: Neues im anderen Bereich.
        // Im Bereich Lager steht die Pille auch ohne Lager in der Liste (Zugriff verloren): Sonst gäbe es keinen Weg zurück zu Programme.
        val modeSwitch = if (kid != null || offlineCamp != null || (camps.isEmpty() && !campArea)) null else {
            val programsWord = stringResource(R.string.mode_area_programs)
            val campWord = stringResource(R.string.mode_area_camp)
            if (campArea) {
                ModeSwitch(campWord, programsWord, news = campNews?.programs?.fresh == true || chatUnread > 0, icon = R.drawable.ic_tent) { modeMenuOpen = true }
            } else {
                ModeSwitch(programsWord, campWord, news = campNews?.anyCamp ?: campUnread.values.any { it > 0 }, icon = R.drawable.ic_calendar) { modeMenuOpen = true }
            }
        }
        val areaSubtitle = if (campArea) openedCamp?.title else null
        val toDecide = (roomDecisions.open.collectAsState().value as? ApiResult.Ok)?.value?.requests?.size ?: 0
        // Der Punkt am Avatar: Neues bei «Raumanfragen entscheiden». «Antwort neu» bei «Meine Anfragen» kennt die API nicht (kein «gesehen»).
        // Ein Kind hat kein Profilbild und keine Anfragen: Der Avatar zeigt den Anfangsbuchstaben, ohne Punkt.
        val profileEntry = if (offlineCamp != null) null else ProfileEntry(account.name, account.imageUrl.takeIf { kid == null }, news = toDecide > 0 && kid == null) { profileOpen = true }
        // Ein Ziel aus einer Benachrichtigung, «Neu für dich» oder einem Push: derselbe Weg überall.
        val openTarget: (CampTarget) -> Unit = { goal ->
            when (goal) {
                is CampTarget.Task -> openedTask = goal.id
                CampTarget.Mentions -> mentionsOpen = true
                CampTarget.Pinboard -> { lagerNotificationsOpen = false; pinboardOpen = true }
                CampTarget.Inbox -> inboxOpen = true
                CampTarget.Notifications -> lagerNotificationsOpen = true
                CampTarget.Swaps -> { lagerNotificationsOpen = false; planArea = PlanArea.SWAPS }
                CampTarget.Attendance -> { lagerNotificationsOpen = false; liveArea = LiveArea.ATTENDANCE }
                CampTarget.AddressBook -> { lagerNotificationsOpen = false; liveArea = LiveArea.ADDRESSBOOK }
                CampTarget.Start -> { lagerNotificationsOpen = false; moreActive = false; go(Destination.START) }
            }
        }
        val infoPage = info.stack.collectAsState().value.lastOrNull()
        val inCampArea = campArea && campId != null
        val quickOpen by tasks.quickOpen.collectAsState()
        val wanted = when {
            permissionExplainOpen -> Screen.PermissionExplain
            cropping != null -> Screen.CropImage(cropping)
            infoPage != null -> Screen.Info(infoPage)
            inCampArea && directConflict != null -> Screen.DirectConflict
            conflict != null -> Screen.Conflict(conflict.clientOpId)
            inCampArea && quickOpen && rights.edit -> Screen.QuickCapture
            // Das Profil und seine Unterseiten liegen über jeder Seite, auch über denen im Lager (Avatar im Kopf, Boards L11 bis U6);
            // Zurück führt dorthin, wo man war.
            roomRequestOpen -> Screen.RoomRequest
            proposalOpen -> Screen.Proposal
            requestsOpen -> Screen.Requests
            roomDecideOpen -> Screen.RoomDecisions
            phoneOpen -> Screen.Phone
            notificationsOpen -> Screen.Notifications
            appearanceOpen -> Screen.Appearance
            lockCalendarOpen -> Screen.LockCalendar
            changingPassword -> Screen.Password
            profileOpen -> Screen.Profile
            queueOpen && inCampArea -> Screen.Queue
            inCampArea && planArea != null -> Screen.Plan(planArea!!)
            inCampArea && openedRessort != null -> Screen.RessortPage(openedRessort!!)
            inCampArea && openedTask != null -> Screen.Task(openedTask!!)
            inCampArea && liveArea != null -> Screen.Live(liveArea!!)
            inCampArea && ressortsOpen -> Screen.Ressorts
            inCampArea && postEditorOpen -> Screen.PostEditor(editedPost)
            inCampArea && modeFor != null -> Screen.MeetingMode(modeFor!!)
            inCampArea && minutesFor != null -> Screen.Minutes(minutesFor!!)
            inCampArea && openedMeeting != null -> Screen.Agenda(openedMeeting!!)
            inCampArea && meetingsOpen -> Screen.Meetings
            inCampArea && mentionsOpen -> Screen.Mentions
            inCampArea && inboxOpen -> Screen.Inbox
            inCampArea && lagerNotificationsOpen -> Screen.LagerNotifications
            inCampArea && pinboardOpen -> Screen.Pinboard
            !campArea && openedEvent != null -> Screen.Event(openedEvent!!)
            !campArea && shopOrdersOpen -> Screen.ShopOrders
            !campArea && shopCartOpen && shopSent != null -> Screen.ShopSent
            !campArea && shopCartOpen -> Screen.ShopCart
            !campArea && programId != null && viewingRegistrations -> Screen.Registrations(programId)
            !campArea && programId != null -> Screen.Program(programId)
            chatId != null -> Screen.Chat(chatId)
            campArea && campChatOpen -> Screen.CampChat
            else -> Screen.Home
        }
        // Ein Kind sieht nur die Seiten, die ihm gehören (K0); alles andere führt zurück auf den Reiter.
        val target = if (kid != null && !wanted.allowedForChild(childChat)) Screen.Home else wanted
        // Wer vom Reiter zurückkommt, hat keine Seite aus «Mehr» mehr offen.
        val atHome = target == Screen.Home
        LaunchedEffect(atHome) { if (atHome) moreActive = false }
        // Eine offene Liste braucht keinen Push zu ihrer eigenen Art (Pinnwand, Erwähnungen, Eingang).
        val openPushTypes = when {
            target == Screen.Mentions -> setOf("lager_erwaehnung")
            target == Screen.Inbox -> setOf("lager_eingang")
            // Nur die Leitung sieht Entscheide im Feed; wer nur die eigenen Anfragen sieht, bekommt den Push weiterhin.
            target == Screen.Plan(PlanArea.SWAPS) && planRights.decideSwap -> setOf("lager_einteilung")
            target == Screen.Live(LiveArea.ATTENDANCE) -> setOf("lager_anwesenheit")
            target == Screen.Pinboard -> setOf("lager_pinnwand")
            else -> emptySet()
        }
        DisposableEffect(openPushTypes) {
            OpenCampObject.types = openPushTypes
            onDispose { OpenCampObject.types = emptySet() }
        }
        val motion = rememberMotionEnabled()
        // Der Punkt am Reiter «Anlässe»: Er liest die Liste der Programme mit, es gibt keine eigene Anfrage.
        val eventsOpen = openEventCount(programs.list.collectAsState().value)
        val eventsMark = if (kid == null && eventsOpen > 0) DockMark(null, pluralStringResource(R.plurals.events_open_mark, eventsOpen, eventsOpen)) else null
        // Der Punkt an «Mehr»: Es gibt Neues im Lager (ungelesene Benachrichtigungen). Am Reiter «Lädeli» steht keine Marke: Die Zahl im
        // Warenkorb steht als Wort im Knopf (Board LA1), die rote Zahl bedeutet nur «ungelesen».
        val moreNews = if (campArea && campId != null && (campUnread[campId] ?: 0) > 0) DockMark(null, stringResource(R.string.dock_more_news)) else null
        val dockMarks = remember(eventsMark, moreNews) {
            listOfNotNull(eventsMark?.let { Destination.EVENTS to it }, moreNews?.let { Destination.MORE to it }).toMap()
        }
        // Das Dock: «Lädeli» fehlt ohne Artikel (`GET /laden`), «Einteilung» ohne Recht darauf. Unbekannt (lädt, Fehler) heisst: der Reiter steht.
        val shopView = (shop.view.collectAsState().value as? ApiResult.Ok)?.value
        val hasShop = shopView?.items?.isNotEmpty() ?: true
        val hasPlan = offlineCamp == null && PlanOverviewRules.showTab(openedCamp != null, campPermissions)
        val dockList = if (kid != null) ChildRules.dock(childChat) else Docks.of(if (campArea) Area.CAMP else Area.PROGRAMS, hasShop, hasPlan)
        LaunchedEffect(dockList) { if (destination !in dockList) go(Docks.keep(destination, dockList)) }
        // Aktiv ist der Reiter; mit einer Seite aus «Mehr» ist es «Mehr»; in der Lagerwahl wirkt nichts ausser «Mehr», darum ist nichts aktiv.
        val dockActive = when {
            moreActive -> Destination.MORE
            campArea && campId == null && destination == Destination.START -> null
            else -> destination
        }
        val reselectHost = remember { ReselectHost() }
        val onDock: (Destination) -> Unit = { picked ->
            when {
                picked == Destination.MORE -> moreOpen = true
                // Erneutes Tippen: springt nach oben, ein zweites Mal zur Wurzel des Reiters.
                picked == dockActive -> reselect(atRoot = target == Screen.Home, scrollToTop = reselectHost::scrollUp, toRoot = { closePages() })
                (picked == Destination.START || picked == Destination.TASKS || picked == Destination.PLAN) && campId == null -> Unit
                else -> { closePages(); go(picked) }
            }
        }
        val backHome = stringResource(if (moreActive) R.string.back_to_more else R.string.back_to_start)
        val moreBack = stringResource(R.string.back_to_more)
        // Eine Seite, die aus «Mehr» kam, heisst «Zurück zu Mehr» und öffnet das Blatt wieder, damit das Wort stimmt.
        val reopenMore = { if (moreActive) moreOpen = true }
        val campChoice: @Composable () -> Unit = {
            CampListScreen(
                camp.camps.collectAsState().value,
                camp.pushMissing.collectAsState().value,
                onDismissPushMissing = camp::dismissPushMissing,
                onOpen = { campId = it },
                onRetry = camp::loadCamps,
            )
        }
        val campStart: @Composable () -> Unit = {
            val id = campId
            if (id == null) {
                campChoice()
            } else {
                CampStartScreen(
                    campDetail, queueState, online,
                    onRetry = { camp.open(id) },
                    onToCamps = { campId = null },
                    onOpenQueue = { queueOpen = true },
                    fab = { StartFab(tasks, rights) },
                    body = { c ->
                        if (rights.seeLeadershipStart) {
                            LeadershipStart(
                                tasks, c, check, comms,
                                readCheck = checkRights.read, readPinboard = campPermissions.may("pinnwand.lesen"),
                                onOpenTask = { openedTask = it }, onOpenTasks = { go(Destination.TASKS) },
                                onOpenCheck = { liveArea = LiveArea.CHECK }, onOpenPinboard = { pinboardOpen = true },
                                onOpenMeeting = { openedMeeting = it },
                                onOpenTimeline = if (campPermissions.may("zeitplan.lesen")) ({ liveArea = LiveArea.TIMELINE }) else null,
                            )
                        } else {
                            TeamStart(
                                tasks, c, comms,
                                readPinboard = campPermissions.may("pinnwand.lesen"),
                                readPacking = campPermissions.may("packliste.lesen"),
                                readEmergency = campPermissions.may("notfall.lesen"),
                                onOpenTask = { openedTask = it }, onOpenTasks = { go(Destination.TASKS) },
                                live = live, onOpenToday = { liveArea = LiveArea.TODAY }, onOpenShifts = { planArea = PlanArea.SHIFTS },
                                onOpenPacking = { liveArea = LiveArea.PACKING }, onOpenPinboard = { pinboardOpen = true },
                                onOpenEmergency = { liveArea = LiveArea.EMERGENCY },
                            )
                        }
                    },
                )
            }
        }
        // Die Chatliste ist im Programme-Dock ein Reiter, im Lager eine Seite mit Zurück.
        val chatList: @Composable (HeaderButton?) -> Unit = { back ->
            ChatListScreen(
                chat.list.collectAsState().value,
                // Das Profil der Anmeldung gilt, bis das des Chats da ist: Die Abschnitte stehen von Anfang an richtig.
                (chat.profile.collectAsState().value as? ApiResult.Ok)?.value ?: account,
                chat.listStale.collectAsState().value,
                chat.action.collectAsState().value,
                onOpen = { openedChat = it },
                onDirectChat = { ageGroupId -> chat.openDirectChat(ageGroupId, null) { openedChat = it } },
                onDismissAction = chat::dismissAction,
                onRetry = { chat.loadList() },
                back = back,
            )
        }
        val screenContent: @Composable (Screen) -> Unit = screenContent@{ screen ->
            when (screen) {
                is Screen.Info -> InfoHost(info, stringResource(R.string.back_to_profile))
                is Screen.Event -> {
                    // Die Anmeldung kann sich geändert haben: Die Liste der Anlässe liest still neu.
                    val leave = { openedEvent = null; programs.refreshList() }
                    BackHandler(onBack = leave)
                    // Der Ort steht nicht am Anlass, wohl aber am Termin in der Liste der Programme.
                    val eventPlace = (programs.list.collectAsState().value as? ApiResult.Ok)?.value?.programs?.firstOrNull { it.event?.id == screen.eventId }?.location
                    EventScreen(
                        form = eventForm.form.collectAsState().value,
                        states = eventForm.states.collectAsState().value,
                        place = eventPlace,
                        backLabel = stringResource(if (eventFromProgram) R.string.back_to_program else R.string.back_to_events),
                        onAnswer = eventForm::setAnswer,
                        onText = eventForm::setText,
                        onSubmit = eventForm::submit,
                        onUnregister = eventForm::unregister,
                        onDismiss = eventForm::dismiss,
                        onBack = leave,
                        onRetry = { eventForm.load(screen.eventId) },
                    )
                }
                Screen.RoomRequest -> {
                    val leave = { roomRequestOpen = false; rooms.dismissNotice() }
                    BackHandler(onBack = leave)
                    RoomRequestScreen(
                        rooms = rooms.rooms.collectAsState().value,
                        draft = rooms.draft.collectAsState().value,
                        send = rooms.send.collectAsState().value,
                        onEdit = rooms::edit,
                        onSubmit = rooms::submit,
                        onUndo = rooms::undo,
                        onDismiss = rooms::dismissNotice,
                        onBack = leave,
                        onRetry = rooms::reloadRooms,
                    )
                }
                Screen.Requests -> {
                    val leave = { requestsOpen = false; rooms.dismissNotice(); proposals.dismissNotice() }
                    BackHandler(onBack = leave)
                    RequestsScreen(
                        wantedTab = requestTab,
                        mayPropose = (proposals.options.collectAsState().value as? ApiResult.Ok)?.value?.mayPropose,
                        onTab = { requestTab = it },
                        proposals = proposals.mine.collectAsState().value,
                        proposalSend = proposals.send.collectAsState().value,
                        rooms = rooms.mine.collectAsState().value,
                        roomList = rooms.list.collectAsState().value,
                        onNewProposal = { proposals.dismissNotice(); proposalOpen = true },
                        onWithdraw = proposals::withdraw,
                        onDismissProposal = proposals::dismissNotice,
                        onAskRoom = { rooms.dismissNotice(); roomRequestOpen = true },
                        onCancelRoom = { rooms.cancel(it.id, confirmed = it.status == "bestaetigt") },
                        onDismissRoom = rooms::dismissNotice,
                        onRetryProposals = proposals::loadMine,
                        onRetryRooms = rooms::reloadMine,
                        onBack = leave,
                    )
                }
                Screen.ShopCart -> {
                    val leave = { shopCartOpen = false; shop.leaveCart(); shop.dismissCartNotice() }
                    BackHandler(onBack = leave)
                    CartScreen(
                        view = shop.view.collectAsState().value,
                        cart = shop.cart.collectAsState().value,
                        handover = shop.handover.collectAsState().value,
                        send = shop.send.collectAsState().value,
                        cartNotice = shop.cartNotice.collectAsState().value,
                        onChange = shop::change,
                        onHandover = shop::chooseHandover,
                        onSubmit = shop::submit,
                        onDismissNotice = shop::dismissCartNotice,
                        onDismissSend = shop::dismissSendNotice,
                        onOrders = { shopCartOpen = false; shop.leaveCart(); shopOrdersOpen = true },
                        onBack = leave,
                        onRetry = shop::reload,
                    )
                }
                Screen.ShopSent -> {
                    val leave = { shopCartOpen = false; shop.leaveCart(); shop.dismissCartNotice() }
                    BackHandler(onBack = leave)
                    shopSent?.let { order ->
                        SentScreen(
                            order = order,
                            settings = (shop.view.collectAsState().value as? ApiResult.Ok)?.value?.settings,
                            onOrders = { shopCartOpen = false; shop.leaveCart(); shopOrdersOpen = true },
                            onBack = leave,
                        )
                    }
                }
                Screen.ShopOrders -> {
                    val leave = { shopOrdersOpen = false; shop.dismissListNotice() }
                    BackHandler(onBack = leave)
                    OrdersScreen(
                        orders = shop.orders.collectAsState().value,
                        stale = shop.ordersStale.collectAsState().value,
                        list = shop.list.collectAsState().value,
                        onCancel = { shop.cancel(it.id) },
                        onMore = shop::loadMoreOrders,
                        onDismiss = shop::dismissListNotice,
                        onBack = leave,
                        onRetry = shop::retryOrders,
                    )
                }
                Screen.RoomDecisions -> {
                    val leave = { roomDecideOpen = false; roomDecisions.dismissNotice() }
                    BackHandler(onBack = leave)
                    RoomDecisionScreen(
                        open = roomDecisions.open.collectAsState().value,
                        state = roomDecisions.state.collectAsState().value,
                        blocked = roomDecisions.blocked.collectAsState().value,
                        onDecide = { request, approve, reason -> roomDecisions.decide(request, approve, reason) },
                        onDismiss = roomDecisions::dismissNotice,
                        onCheck = roomDecisions::refresh,
                        onBack = leave,
                        onRetry = roomDecisions::reload,
                    )
                }
                Screen.Proposal -> {
                    val leave = { proposalOpen = false; proposals.dismissNotice() }
                    BackHandler(onBack = leave)
                    ProposalScreen(
                        options = proposals.options.collectAsState().value,
                        draft = proposals.draft.collectAsState().value,
                        send = proposals.send.collectAsState().value,
                        onEdit = proposals::edit,
                        onSubmit = proposals::submit,
                        onUndo = proposals::undo,
                        onDismiss = proposals::dismissNotice,
                        onBack = leave,
                        onRetry = proposals::reloadOptions,
                    )
                }
                is Screen.Registrations -> {
                    val programId = screen.programId
                    BackHandler { viewingRegistrations = false }
                    // Programmdetail und «Wer kommt?» zeigen den Avatar im Kopf (Board P2, P4).
                    CompositionLocalProvider(LocalProfileEntry provides profileEntry) {
                        RegistrationsScreen(
                            subtitle = assignedProgram?.let { listOfNotNull(it.title, it.startDay()?.let(::shortDay)).joinToString(", ") },
                            state = programs.registrations.collectAsState().value,
                            onBack = { viewingRegistrations = false },
                            onRetry = { programs.loadRegistrations(programId) },
                        )
                    }
                }
                is Screen.Program -> {
                    val programId = screen.programId
                    BackHandler { openedProgram = null }
                    LaunchedEffect(programId) {
                        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                            while (true) {
                                delay(DETAIL_POLL_INTERVAL_MS)
                                programs.refreshDetail()
                            }
                        }
                    }
                    CompositionLocalProvider(LocalProfileEntry provides profileEntry) {
                        ProgramDetailScreen(
                            detail,
                            programs.rsvp.collectAsState().value,
                            canSeeRegistrations = assignedProgram?.let { RegistrationsRules.maySee(it, programProfile) } == true,
                            summary = childSummary((programs.registrations.collectAsState().value as? ApiResult.Ok)?.value),
                            onDismissRsvpError = programs::dismissRsvpError,
                            contacts = programs.contacts.collectAsState().value,
                            account = account,
                            onChild = { childId, attending -> programs.rsvpChild(programId, childId, attending) },
                            onLeader = { attending -> programs.rsvpLeader(programId, attending) },
                            onRegistrations = { viewingRegistrations = true },
                            onEvent = { openedEvent = it; eventFromProgram = true },
                            onBack = { openedProgram = null },
                            onRetry = { programs.loadDetail(programId) },
                            calendarFile = programs::calendarFile,
                            child = kid != null,
                            backLabel = if (destination == Destination.EVENTS) stringResource(R.string.back_to_place, stringResource(R.string.tab_events)) else null,
                        )
                    }
                }
                is Screen.Chat -> {
                    val chatId = screen.chatId
                    BackHandler { openedChat = null }
                    LaunchedEffect(chatId) {
                        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                            while (true) {
                                delay(CHAT_POLL_INTERVAL_MS)
                                chat.refresh()
                            }
                        }
                    }
                    val list by chat.list.collectAsState()
                    val profile by chat.profile.collectAsState()
                    val chatEntry = (list as? ApiResult.Ok)?.value?.chats?.firstOrNull { it.id == chatId }
                    ChatConversationScreen(
                        chat = chatEntry,
                        profile = (profile as? ApiResult.Ok)?.value ?: account,
                        state = chat.conversation.collectAsState().value,
                        stale = chat.conversationStale.collectAsState().value,
                        outbox = chat.outbox.collectAsState().value[chatId] ?: Outbox(),
                        loadingOlder = chat.loadingOlder.collectAsState().value,
                        olderError = chat.olderError.collectAsState().value,
                        send = chat.send.collectAsState().value,
                        action = chat.action.collectAsState().value,
                        draft = remember(chatId) { chat.draft(chatId) },
                        onDraft = { chat.setDraft(chatId, it) },
                        onSend = chat::send,
                        onRetryMessage = chat::retry,
                        onDiscard = chat::discard,
                        onOlder = chat::loadOlder,
                        onDismissOlder = chat::dismissOlderError,
                        onDirectChat = { ageGroupId, parentId -> chat.openDirectChat(ageGroupId, parentId) { openedChat = it } },
                        onReloadHistory = chat::reloadHistory,
                        onDismissSend = chat::dismissSendNotice,
                        onDismissAction = chat::dismissAction,
                        onBack = { openedChat = null },
                        onRetry = { chat.openChat(chatId) },
                    )
                }
                Screen.Phone -> {
                    val leave = { phoneOpen = false; chat.resetPhone() }
                    BackHandler(onBack = leave)
                    // Das Profil des Chats ist neuer, sobald die Nummer gespeichert ist; bis dahin gilt das der Anmeldung.
                    val phoneProfile = (chat.profile.collectAsState().value as? ApiResult.Ok)?.value ?: account
                    PhoneScreen(
                        phone = phoneProfile.phone,
                        canSet = PhoneRules.maySet(phoneProfile),
                        state = chat.phone.collectAsState().value,
                        stageNames = PhoneRules.visibleStageNames(phoneProfile),
                        onSave = { chat.savePhone(it, leave) },
                        onBack = leave,
                    )
                }
                Screen.DirectConflict -> {
                    val pending = directConflict ?: return@screenContent
                    // «Später entscheiden» ist auch hier der Weg zurück (Board U7): Der Konflikt bleibt als Hinweis auf der Seite, bis er entschieden ist.
                    BackHandler(onBack = pending.later)
                    ConflictScreen(pending.change, onKeepMine = pending.keepMine, onTakeCurrent = pending.takeCurrent, onBack = pending.later)
                }
                Screen.Meetings -> {
                    val leave = { meetingsOpen = false; reopenMore() }
                    BackHandler(onBack = leave)
                    MeetingListScreen(
                        meetings, openedCamp, meetingRights, queueState, online,
                        onOpenQueue = { queueOpen = true },
                        onOpen = { openedMeeting = it },
                        onBack = leave,
                    )
                }
                is Screen.Agenda -> {
                    val leave = { openedMeeting = null; meetings.closeMeeting() }
                    BackHandler(onBack = leave)
                    AgendaScreen(
                        meetings, screen.meetingId, openedCamp, meetingRights, queueState, online, taskList, personNames,
                        onOpenQueue = { queueOpen = true },
                        onStartMode = { modeFor = screen.meetingId },
                        onOpenMinutes = { minutesFor = screen.meetingId },
                        onShareCalendar = { meetings.loadCalendar(screen.meetingId) },
                        onBack = leave,
                        onDownloadCalendar = { meetings.loadCalendar(screen.meetingId, download = true) },
                    )
                }
                is Screen.Minutes -> {
                    val leave = { minutesFor = null }
                    BackHandler(onBack = leave)
                    MinutesScreen(
                        meetings, screen.meetingId, openedCamp, meetingRights, queueState, online, personNames,
                        onOpenQueue = { queueOpen = true },
                        onShareCalendar = { meetings.loadCalendar(screen.meetingId) },
                        onBack = leave,
                        onDownloadCalendar = { meetings.loadCalendar(screen.meetingId, download = true) },
                    )
                }
                is Screen.MeetingMode -> {
                    val leave = { modeFor = null; meetings.closeMode() }
                    BackHandler(onBack = leave)
                    MeetingModeScreen(
                        meetings, screen.meetingId, openedCamp, meetingRights, queueState, online, personNames,
                        onOpenQueue = { queueOpen = true },
                        onOpenRessort = { openedRessort = it },
                        onOpenTask = { openedTask = it },
                        onEnd = leave,
                    )
                }
                is Screen.Live -> {
                    val leave = if (screen.area == LiveArea.DAY) ({ liveArea = LiveArea.TODAY; liveDay = null; live.closeDay() }) else ({ liveArea = null; live.dismissNotice(); archive.dismissNotice(); archive.clearSearch(); check.dismissNotice(); reopenMore() })
                    BackHandler(onBack = leave)
                    LiveScreen(
                        screen.area, liveDay,
                        LiveFrame(live, openedCamp, liveRights, queueState, online, { queueOpen = true }, planPeople, tasks.self, leave),
                        LiveNav(
                            onOpenArea = { liveArea = it },
                            onOpenDay = { liveDay = it; liveArea = LiveArea.DAY },
                            onOpenTask = { openedTask = it },
                            onOpenShifts = { liveArea = null; planArea = PlanArea.SHIFTS },
                            onOpenTasks = { liveArea = null; moreActive = false; go(Destination.TASKS) },
                            onOpenMeeting = if (campPermissions.may("hoecks.lesen_alle")) ({ liveArea = null; openedMeeting = it }) else null,
                            quietRessorts = if (rights.readRessorts) recipientRessorts.orEmpty().filter { it.quiet }.map { it.name } else emptyList(),
                            onOpenRessorts = if (rights.readRessorts) ({ liveArea = null; ressortsOpen = true }) else null,
                            onOpenSearchHit = { hit ->
                                archive.clearSearch()
                                when (hit) {
                                    is SearchDestination.Task -> openedTask = hit.id
                                    is SearchDestination.Live -> liveArea = hit.area
                                    is SearchDestination.Plan -> { liveArea = null; planArea = hit.area }
                                    SearchDestination.Meetings -> { liveArea = null; meetingsOpen = true }
                                    SearchDestination.Pinboard -> { liveArea = null; pinboardOpen = true }
                                    SearchDestination.Inbox -> { liveArea = null; inboxOpen = true }
                                    SearchDestination.Ressorts -> { liveArea = null; ressortsOpen = true }
                                }
                            },
                        ),
                        tasks, taskList, archive, archiveRights, check, checkRights,
                    )
                }
                is Screen.Plan -> {
                    val leave = { planArea = null; planning.dismissNotice() }
                    BackHandler(onBack = leave)
                    PlanScreen(
                        screen.area, planning, openedCamp, planRights, queueState, online,
                        onOpenQueue = { queueOpen = true },
                        onOpenArea = { planArea = it },
                        onBack = leave,
                    )
                }
                Screen.Mentions -> {
                    val leave = { mentionsOpen = false; meetings.dismissNotice(); reopenMore() }
                    BackHandler(onBack = leave)
                    MentionsScreen(
                        meetings, openedCamp, meetingRights, queueState, online, personNames,
                        onOpenQueue = { queueOpen = true },
                        onOpenTask = { openedTask = it },
                        onBack = leave,
                    )
                }
                Screen.Inbox -> {
                    val leave = { inboxOpen = false; comms.dismissNotice(); reopenMore() }
                    BackHandler(onBack = leave)
                    LaunchedEffect(Unit) {
                        if (meetingRights.answerInbox) tasks.loadRessortsIfNeeded()
                        if (meetingRights.editMeetings) meetings.loadMeetings(silent = true)
                    }
                    val meetingList = (meetings.meetings.collectAsState().value as? ApiResult.Ok)?.value.orEmpty()
                    InboxScreen(
                        comms, openedCamp, meetingRights, queueState, online,
                        ressorts = (tasks.ressorts.collectAsState().value as? ApiResult.Ok)?.value.orEmpty(),
                        upcoming = MeetingRules.upcoming(meetingList, todayInCamp()),
                        onOpenQueue = { queueOpen = true },
                        onBack = leave,
                    )
                }
                Screen.LagerNotifications -> {
                    val leave = { lagerNotificationsOpen = false }
                    BackHandler(onBack = leave)
                    LagerNotificationsScreen(
                        comms, openedCamp, queueState, online, taskList,
                        onOpenQueue = { queueOpen = true },
                        onOpenTarget = openTarget,
                        onBack = leave,
                    )
                }
                is Screen.PostEditor -> {
                    val leave = { postEditorOpen = false; editedPost = null }
                    BackHandler(onBack = leave)
                    val existing = screen.postId?.let { id -> (comms.posts.collectAsState().value as? ApiResult.Ok)?.value?.firstOrNull { it.id == id } }
                    if (screen.postId != null && existing == null) {
                        SideEffect { leave() }
                    } else {
                        PostEditorScreen(comms, existing, openedCamp, queueState, online, onOpenQueue = { queueOpen = true }, onBack = leave)
                    }
                }
                is Screen.Conflict -> {
                    val change = conflict ?: return@screenContent
                    val leave = { conflictId = null }
                    BackHandler(onBack = leave)
                    val queue = camp.queueFor(campId ?: return@screenContent)
                    ConflictScreen(
                        change,
                        onKeepMine = { queue.keepMine(change.clientOpId); conflictId = null; campId?.let(camp::sendNow) },
                        onTakeCurrent = { queue.discard(change.clientOpId); conflictId = null },
                        onBack = leave,
                    )
                }
                Screen.Queue -> {
                    val id = campId ?: return@screenContent
                    val queue = camp.queueFor(id)
                    val leave = { queue.clearSent(); queueOpen = false; reopenMore() }
                    BackHandler(onBack = leave)
                    QueueScreen(
                        queueState, online,
                        onSendNow = { camp.sendNow(id) },
                        onDecide = { conflictId = it.clientOpId },
                        onDiscard = { queue.discard(it.clientOpId) },
                        onBack = leave,
                    )
                }
                Screen.QuickCapture -> {
                    BackHandler(onBack = tasks::closeQuick)
                    QuickCapturePage(tasks)
                }
                is Screen.Task -> {
                    val leave = { openedTask = null }
                    BackHandler(onBack = leave)
                    TaskDetailScreen(
                        tasks, screen.taskId, openedCamp, rights, queueState, online,
                        onBack = leave,
                        onOpenQueue = { openedTask = null; queueOpen = true },
                        onOpenRessort = { openedRessort = it },
                    )
                }
                Screen.Ressorts -> {
                    val leave = { ressortsOpen = false; reopenMore() }
                    BackHandler(onBack = leave)
                    RessortListScreen(tasks, onBack = leave, onOpen = { openedRessort = it })
                }
                is Screen.RessortPage -> {
                    val leave = { openedRessort = null }
                    BackHandler(onBack = leave)
                    LaunchedEffect(screen.ressortId) { if (meetingRights.readInbox) comms.loadInbox(silent = true) }
                    val feedback = if (meetingRights.readInbox) {
                        (comms.inbox.collectAsState().value as? ApiResult.Ok)?.value?.filter { it.ressortId == screen.ressortId }
                    } else {
                        null
                    }
                    RessortScreen(tasks, screen.ressortId, rights, onBack = leave, onOpenTask = { openedTask = it; openedRessort = null }, feedback = feedback)
                }
                Screen.Notifications -> {
                    val leave = { notificationsOpen = false; push.clearError() }
                    BackHandler(onBack = leave)
                    val mayPropose = (proposals.options.collectAsState().value as? ApiResult.Ok)?.value?.mayPropose == true
                    NotificationsScreen(
                        switches = push.switches.collectAsState().value,
                        form = push.form.collectAsState().value,
                        onChat = push::setChat,
                        onPrograms = push::setPrograms,
                        onRegistrations = push::setRegistrations,
                        onAnswers = { on -> push.setAnswers(on, withProposals = mayPropose) },
                        onBack = leave,
                        mayPropose = mayPropose,
                        hasCamp = account.tags.any { it.kind == "lager" } || camps.isNotEmpty(),
                        lager = comms.settings.collectAsState().value,
                        onLager = comms::setSetting,
                        onLagerRetry = comms::loadSettings,
                        lagerBanner = { WriteErrorBanner(comms.writer) },
                    )
                }
                is Screen.CropImage -> {
                    BackHandler { croppingImage = null }
                    CropImageScreen(
                        screen.uri,
                        onCancel = { croppingImage = null },
                        onConfirm = { crop ->
                            croppingImage = null
                            auth.uploadImage { withContext(Dispatchers.Default) { ProfileImageEncoder.encode(resolver, screen.uri, crop) } }
                        },
                    )
                }
                Screen.Password -> {
                    val leave = { changingPassword = false; auth.clearError() }
                    BackHandler(onBack = leave)
                    PasswordScreen(first = false, form, onSave = auth::changePassword, onBack = leave)
                }
                Screen.Home -> CompositionLocalProvider(
                    LocalModeSwitch provides modeSwitch,
                    LocalProfileEntry provides profileEntry,
                    LocalAreaSubtitle provides areaSubtitle,
                ) {
                    // Zurück auf einem Reiter führt zuerst zum ersten Reiter des Bereichs, dann verlässt die App den Bildschirm.
                    val toFirst = backOnTab(destination, dockList)
                    BackHandler(enabled = toFirst != null) { toFirst?.let { go(it) } }
                    MainScaffold(active = dockActive, onDestination = onDock, unread = chatUnread, destinations = dockList) {
                        AnimatedContent(
                            destination,
                            modifier = Modifier.fillMaxSize(),
                            transitionSpec = { if (initialState.area != targetState.area) areaTransition(motion) else tabTransition(motion) },
                            label = "bereich",
                        ) { tab ->
                            // Der Reiter behält seine Scroll-Position, auch wenn er zwischendurch aus der Komposition fällt.
                            tabState.SaveableStateProvider(tab.name) {
                                if (kid != null && !kid.active) { ChildInactiveScreen(stringResource(tab.text)); return@SaveableStateProvider }
                                when (tab) {
                                    Destination.PROGRAMS -> ProgramListScreen(
                                        programs.list.collectAsState().value,
                                        programs.refreshing.collectAsState().value,
                                        programs.staleSince.collectAsState().value,
                                        onOpen = { openedProgram = it },
                                        onRetry = programs::loadList,
                                        onRefresh = programs::refreshList,
                                        child = kid != null,
                                    )
                                    // Die Anlässe lesen die Liste der Programme (eine Anfrage für beide Reiter).
                                    Destination.EVENTS -> EventsScreen(
                                        programs.list.collectAsState().value,
                                        programs.refreshing.collectAsState().value,
                                        programs.staleSince.collectAsState().value,
                                        // Im Konto eines Kindes öffnet die Karte das Programm (`it` ist dessen ID), nie die Anmeldung.
                                        onOpen = { if (kid != null) openedProgram = it else { openedEvent = it; eventFromProgram = false } },
                                        onRetry = programs::loadList,
                                        onRefresh = programs::refreshList,
                                        child = kid != null,
                                    )
                                    // Das Lädeli darf jede angemeldete Person lesen und bestellen (Vertrag `holeLaden`, `bestelleImLaden`).
                                    Destination.SHOP -> ShopScreen(
                                        view = shop.view.collectAsState().value,
                                        stale = shop.viewStale.collectAsState().value,
                                        cart = shop.cart.collectAsState().value,
                                        picked = shop.picked.collectAsState().value,
                                        sizeMissing = shop.sizeMissing.collectAsState().value,
                                        cartNotice = shop.cartNotice.collectAsState().value,
                                        onPick = shop::pick,
                                        onAdd = shop::add,
                                        onDismissNotice = shop::dismissCartNotice,
                                        onOpenCart = { shop.dismissCartNotice(); shopCartOpen = true },
                                        onOrders = { shopOrdersOpen = true },
                                        onRetry = shop::reload,
                                    )
                                    Destination.CHAT -> chatList(null)
                                    Destination.TASKS -> if (campId != null) {
                                        TasksScreen(
                                            tasks, openedCamp, rights, queueState, online,
                                            onOpenQueue = { queueOpen = true },
                                            onOpenTask = { openedTask = it },
                                        )
                                    } else {
                                        campChoice()
                                    }
                                    Destination.PLAN -> if (campId != null) {
                                        PlanOverviewScreen(planning, openedCamp, campPermissions, planRights, queueState, online, onOpenQueue = { queueOpen = true }, onOpen = { planArea = it })
                                    } else {
                                        campChoice()
                                    }
                                    Destination.START, Destination.MORE -> campStart()
                                }
                            }
                        }
                    }
                }
                Screen.Profile -> if (kid != null) {
                    val leave = { profileOpen = false }
                    BackHandler(onBack = leave)
                    ChildProfileScreen(
                        profile = account,
                        back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_place, stringResource(destination.text)), leave),
                        form = form,
                        links = ChildProfileLinks(
                            appearance = AppearanceStore(appContext).read(),
                            onOpenAppearance = { appearanceOpen = true },
                            onOpenPrivacy = { info.open(InfoPage.PRIVACY) },
                            onOpenSupport = { info.open(InfoPage.SUPPORT) },
                            onSignOut = auth::signOut,
                            version = BuildConfig.VERSION_NAME,
                        ),
                    )
                } else {
                    val leave = { profileOpen = false }
                    BackHandler(onBack = leave)
                    // Das Profil des Chats ist neuer, sobald die Nummer gespeichert ist; bis dahin gilt das der Anmeldung.
                    val phoneProfile = (chat.profile.collectAsState().value as? ApiResult.Ok)?.value ?: account
                    // Räume anfragen darf jede angemeldete Person der Abteilung (Vertrag `frageRaumAn`): Die Zeile ist für alle da.
                    val openRequests = openRequestCount(
                        (proposals.options.collectAsState().value as? ApiResult.Ok)?.value?.mayPropose,
                        proposals.mine.collectAsState().value,
                        rooms.mine.collectAsState().value,
                    )
                    ProfileScreen(
                        profile = account,
                        phoneProfile = phoneProfile,
                        back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_place, stringResource(destination.text)), leave),
                        passwordSaved = passwordSaved,
                        form = form,
                        imageForm = imageForm,
                        imageRemoved = auth.imageRemoved.collectAsState().value,
                        onUndoImage = auth::undoRemoveImage,
                        onCloseImageNotice = auth::closeImageNotice,
                        onPickImage = { uri -> croppingImage = uri },
                        onRemoveImage = auth::removeImage,
                        links = ProfileLinks(
                            // Die Telefonnummer gehört ins Profil (F-07): nur für die Stufenleitung und für wen noch eine hinterlegt hat.
                            onOpenPhone = if (PhoneRules.mayEdit(phoneProfile)) ({ phoneOpen = true }) else null,
                            requestsOpen = openRequests,
                            onOpenRequests = { requestsOpen = true },
                            // Zuständig ist, wem `GET /ich` es sagt (auch bei leerer Liste); sonst fehlt die Zeile.
                            decisionsOpen = decisionRowCount(account.decidesRoomRequests, toDecide),
                            onOpenDecisions = { roomDecideOpen = true },
                            appearance = AppearanceStore(appContext).read(),
                            onOpenAppearance = { appearanceOpen = true },
                            hasCamp = account.tags.any { it.kind == "lager" } || camps.isNotEmpty(),
                            onOpenNotifications = { notificationsOpen = true },
                            lockAvailable = lockAvailable,
                            lockEnabled = lockEnabled,
                            onOpenLockCalendar = { lockCalendarOpen = true },
                            onChangePassword = { changingPassword = true },
                            onOpenPrivacy = { info.open(InfoPage.PRIVACY) },
                            onOpenSupport = { info.open(InfoPage.SUPPORT) },
                            onOpenDeleteAccount = { info.open(InfoPage.DELETE_ACCOUNT) },
                            onSignOut = auth::signOut,
                            version = BuildConfig.VERSION_NAME,
                        ),
                        onLeave = { auth.clearPasswordSaved(); auth.clearImageError(); auth.closeImageNotice() },
                    )
                }
                Screen.Appearance -> {
                    val leave = { appearanceOpen = false }
                    BackHandler(onBack = leave)
                    val activity = context as? Activity
                    AppearanceScreen(
                        current = remember { AppearanceStore(appContext).read() },
                        // Der Wechsel gilt sofort: Die Activity baut sich neu auf, offene Seiten und Eingaben bleiben (rememberSaveable).
                        onChoose = { activity?.changeAppearance(it) },
                        back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_profile), leave),
                    )
                }
                Screen.LockCalendar -> {
                    val leave = { lockCalendarOpen = false }
                    BackHandler(onBack = leave)
                    LockCalendarScreen(
                        back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_profile), leave),
                        lockAvailable = lockAvailable,
                        lockEnabled = lockEnabled,
                        lockBusy = form.running,
                        onLockChange = onLockChange,
                        lockError = formErrorText(form),
                        onLeave = { calendarLink.forget(); auth.clearError() },
                    ) {
                        CalendarLinkSection(
                            status = calendarLink.status.collectAsState().value,
                            hasFresh = calendarLink.fresh.collectAsState().value != null,
                            busy = calendarLink.busy.collectAsState().value,
                            url = calendarLink::url,
                            onCreate = calendarLink::create,
                            onRevoke = calendarLink::revoke,
                            onReload = calendarLink::reload,
                            onDismissError = calendarLink::dismissError,
                        )
                    }
                }
                Screen.PermissionExplain -> {
                    // Zurück ist «Später»: Wer die Seite wegwischt, wird nicht noch einmal gefragt.
                    val answered = { Notifications.markAsked(context); permissionExplainOpen = false }
                    BackHandler(onBack = answered)
                    PermissionExplainScreen(
                        onContinue = { answered(); if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        onLater = answered,
                    )
                }
                Screen.Pinboard -> {
                    val leave = { pinboardOpen = false; reopenMore() }
                    BackHandler(onBack = leave)
                    PinboardScreen(
                        comms, openedCamp, meetingRights, queueState, online,
                        onOpenQueue = { queueOpen = true },
                        onNewPost = { editedPost = null; postEditorOpen = true },
                        onEditPost = { editedPost = it.id; postEditorOpen = true },
                        back = HeaderButton(R.drawable.ic_back, backHome, leave),
                    )
                }
                Screen.CampChat -> {
                    val leave = { campChatOpen = false; reopenMore() }
                    BackHandler(onBack = leave)
                    chatList(HeaderButton(R.drawable.ic_back, backHome, leave))
                }
            }
        }
        // Details und Unterseiten tragen das Dock des Bereichs (Board N0); Formulare, Gespräche und Konflikte nicht.
        CompositionLocalProvider(LocalDockMarks provides dockMarks, LocalReselect provides reselectHost) {
            AnimatedContent(
                target,
                transitionSpec = { screenTransition(initialState.depth, targetState.depth, motion) },
                label = "bildschirm",
            ) { screen ->
                CompositionLocalProvider(
                    LocalAreaErrorTexts provides (if (inCampArea) CampErrorTexts else null),
                    LocalOpenQueue provides (if (inCampArea) ({ queueOpen = true }) else null),
                    // Der Avatar steht im Kopf der Seiten im Lager (Boards L11 bis U6); er öffnet das Profil über der Seite.
                    LocalProfileEntry provides (if (inCampArea && screen.showsProfile()) profileEntry else null),
                    LocalMoreBack provides (if (inCampArea && moreActive) moreBack else null),
                ) {
                    if (screen.hasDock() && !screen.hasActionBar(planRights, liveRights, archiveRights, openedCamp?.readOnly == false)) {
                        MainScaffold(active = dockActive, onDestination = onDock, unread = chatUnread, destinations = dockList) { screenContent(screen) }
                    } else {
                        screenContent(screen)
                    }
                }
            }
        }
        if (modeMenuOpen) {
            ModeMenu(
                inCamp = if (campArea) campId ?: "" else null,
                camps = camps,
                unread = campUnread,
                // Jeder Bereich behält Reiter und Stapel: Programme lässt das offene Lager stehen, das Lager kehrt dorthin zurück.
                onDepartment = { campArea = false; modeMenuOpen = false },
                onCamp = { id -> if (id != campId) { campId = id; campTab = Destination.START }; campArea = true; modeMenuOpen = false },
                onAllCamps = { campArea = true; campId = null; campTab = Destination.START; modeMenuOpen = false },
                onDismiss = { modeMenuOpen = false },
            )
        }
        if (moreOpen) {
            // Eine Seite aus «Mehr» macht «Mehr» im Dock aktiv.
            val chosen: (() -> Unit) -> () -> Unit = { open -> { moreOpen = false; moreActive = true; open() } }
            val exchange = listOfNotNull(
                if (campId != null) MoreEntry(R.string.pinboard_title, R.drawable.ic_pin, onClick = chosen { pinboardOpen = true }) else null,
                MoreEntry(R.string.chat_title, R.drawable.ic_chat, count = chatUnread, onClick = chosen { campChatOpen = true }),
                if (campId != null) MoreEntry(R.string.mentions_title, R.drawable.ic_at, onClick = chosen { mentionsOpen = true }) else null,
                if (campId != null) MoreEntry(R.string.notif_title, R.drawable.ic_bell, onClick = chosen { lagerNotificationsOpen = true }) else null,
                if (campId != null && (meetingRights.readInbox || meetingRights.readOwnInbox)) MoreEntry(R.string.inbox_title, R.drawable.ic_send, onClick = chosen { inboxOpen = true }) else null,
            )
            val plan = if (campId != null) {
                listOfNotNull(
                    // Jeder Eintrag steht nur, wenn das Lesen erlaubt ist (Rechte aus dem Lagerdetail); fehlt das Detail, fehlen sie alle.
                    // Die Seiten der Einteilung stehen im Reiter «Einteilung», nicht hier.
                    if (campPermissions.may("zeitplan.lesen")) MoreEntry(R.string.timeline_title, R.drawable.ic_calendar, onClick = chosen { liveArea = LiveArea.TIMELINE }) else null,
                    if (campPermissions.may("hoecks.lesen_alle", "hoecks.team_lesen")) MoreEntry(R.string.meetings_title, R.drawable.ic_calendar, onClick = chosen { meetingsOpen = true }) else null,
                    if (checkRights.read) MoreEntry(R.string.check_title, R.drawable.ic_shield, onClick = chosen { liveArea = LiveArea.CHECK }) else null,
                    if (rights.readRessorts) MoreEntry(R.string.more_ressorts, R.drawable.ic_group, onClick = chosen { ressortsOpen = true }) else null,
                )
            } else {
                emptyList()
            }
            val inCamp = if (campId != null) {
                listOfNotNull(
                    MoreEntry(R.string.today_title, R.drawable.ic_home, onClick = chosen { liveArea = LiveArea.TODAY }),
                    if (liveRights.seesAttendance) MoreEntry(R.string.att_title, R.drawable.ic_check, onClick = chosen { liveArea = LiveArea.ATTENDANCE }) else null,
                    if (liveRights.readShopping) MoreEntry(R.string.shop_title, R.drawable.ic_list_check, onClick = chosen { liveArea = LiveArea.SHOPPING }) else null,
                    if (campPermissions.may("packliste.lesen")) MoreEntry(R.string.pack_title, R.drawable.ic_bring_along, onClick = chosen { liveArea = LiveArea.PACKING }) else null,
                    if (campPermissions.may("notfall.lesen")) MoreEntry(R.string.emerg_title, R.drawable.ic_phone, onClick = chosen { liveArea = LiveArea.EMERGENCY }) else null,
                )
            } else {
                emptyList()
            }
            val files = if (campId != null) {
                listOfNotNull(
                    if (campPermissions.may("infos.lesen")) MoreEntry(R.string.infos_title, R.drawable.ic_info, onClick = chosen { liveArea = LiveArea.INFOS }) else null,
                    if (campPermissions.may("dokumente.lesen_alle", "dokumente.team_lesen")) MoreEntry(R.string.docs_title, R.drawable.ic_file, onClick = chosen { liveArea = LiveArea.DOCUMENTS }) else null,
                    if (archiveRights.readAddressBook) MoreEntry(R.string.ab_title, R.drawable.ic_book, onClick = chosen { liveArea = LiveArea.ADDRESSBOOK }) else null,
                    MoreEntry(R.string.print_title, R.drawable.ic_send, onClick = chosen { liveArea = LiveArea.PRINTOUTS }),
                    MoreEntry(R.string.dl_title, R.drawable.ic_download, onClick = chosen { liveArea = LiveArea.DOWNLOADS }),
                    MoreEntry(R.string.queue_title, R.drawable.ic_clock, onClick = chosen { queueOpen = true }),
                )
            } else {
                emptyList()
            }
            MoreSheet(
                listOfNotNull(
                    if (exchange.isEmpty()) null else R.string.more_section_exchange to exchange,
                    if (inCamp.isEmpty()) null else R.string.more_section_live to inCamp,
                    if (plan.isEmpty()) null else R.string.more_section_plan to plan,
                    if (files.isEmpty()) null else R.string.more_section_files to files,
                ),
                onDismiss = { moreOpen = false },
                onSearch = if (campId != null) chosen { liveArea = LiveArea.SEARCH } else null,
            )
        }
    }
    }
}
