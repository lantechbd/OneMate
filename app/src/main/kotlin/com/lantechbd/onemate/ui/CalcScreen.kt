package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.imePadding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.tween
import androidx.compose.runtime.collectAsState
import com.lantechbd.onemate.data.ReviewPrompt
import com.lantechbd.onemate.engine.UsageRank
import com.lantechbd.onemate.data.AccountViewModel
import com.lantechbd.onemate.data.AuthUser
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.gestures.draggable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcReducer
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.calc.CalcViewModel
import com.lantechbd.onemate.calc.CheckEntry
import com.lantechbd.onemate.calc.HistoryLine
import com.lantechbd.onemate.calc.CheckState
import java.math.BigDecimal

@Composable
fun CalcScreen(viewModel: CalcViewModel = viewModel(), account: AccountViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val labels by viewModel.labels.collectAsStateWithLifecycle()
    val lineLabels by viewModel.lineLabels.collectAsStateWithLifecycle()
    val lineNames by viewModel.lineNames.collectAsStateWithLifecycle()
    val numberHint by viewModel.hint.collectAsStateWithLifecycle()
    val user by account.user.collectAsState()
    val ownerProfile by account.profile.collectAsState()
    val appContextForNav = LocalContext.current
    // One place that knows where the user is (page, More sheet, tool) and the path that led there, so Back returns step by step
    val nav = remember { AppNav() }
    // At the end of the path a Scientific keypad goes back to the Basic one first
    nav.baseHook = { if (UiSettings.sci) { UiSettings.setSci(appContextForNav, false); true } else false }
    // Phone Back: one step along the path; later handlers (tools, pages, sheets) take it first when they have something to close
    BackHandler(enabled = nav.canBack || UiSettings.sci) { nav.back() }
    // The Basic and Scientific calculators (and the More sheet over them) may turn sideways; every other page and tool stays upright.
    // SENSOR follows the phone even when the phone's own auto-rotate is off; the top-bar rotate icon (or the Settings) switches it off.
    val orientationActivity = LocalContext.current as? android.app.Activity
    // The final Back (nothing left to close): Play may show its rating card first, then the app is minimised
    BackHandler(enabled = ReviewPrompt.ready && !nav.canBack && !UiSettings.sci && orientationActivity != null) {
        orientationActivity?.let { a -> ReviewPrompt.show(a) { a.moveTaskToBack(true) } }
    }
    val mayTurn = nav.screen == Screen.Calc && nav.tool == null && UiSettings.autoRotate
    LaunchedEffect(mayTurn) {
        orientationActivity?.requestedOrientation =
            if (mayTurn) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
    // Opening the More sheet counts: the attention animation of the top-bar More button calms down after a few uses
    LaunchedEffect(nav.modes) { if (nav.modes) UiSettings.noteMoreOpened(orientationActivity ?: return@LaunchedEffect) }
    val appContext = LocalContext.current
    // The fixed header of History / Khata / Account opens the More sheet or a tool on top of the calculator
    fun askCalc(what: String) { if (what == "modes") nav.go(screen = Screen.Calc, modes = true) else nav.go(screen = Screen.Calc, tool = what) }
    // Amount and note carried from the calculator into the khata ("add to khata" by long-press)
    var khataPrefill by remember { mutableStateOf<KhataPrefill?>(null) }
    // v0.1.430: opened from a khata notification
    LaunchedEffect(com.lantechbd.onemate.data.KhataAlerts.openAsked) {
        if (com.lantechbd.onemate.data.KhataAlerts.openAsked) {
            com.lantechbd.onemate.data.KhataAlerts.openAsked = false
            khataPrefill = null
            nav.go(screen = Screen.Khata)
        }
    }
    // v0.1.451: opened from a calendar reminder
    LaunchedEffect(com.lantechbd.onemate.data.CalendarAlerts.openAsked) {
        if (com.lantechbd.onemate.data.CalendarAlerts.openAsked) {
            com.lantechbd.onemate.data.CalendarAlerts.openAsked = false
            nav.go(screen = Screen.Calc, tool = "ev_calendar")
        }
    }
    // v0.1.452: opened from a prayer, sehri or iftar reminder
    LaunchedEffect(com.lantechbd.onemate.data.PrayerAlerts.openAsked) {
        if (com.lantechbd.onemate.data.PrayerAlerts.openAsked) {
            com.lantechbd.onemate.data.PrayerAlerts.openAsked = false
            nav.go(screen = Screen.Calc, tool = "ev_religion")
        }
    }
    // v0.1.453: opened from a reminder of the cashbook
    LaunchedEffect(com.lantechbd.onemate.data.CashAlerts.openAsked) {
        if (com.lantechbd.onemate.data.CashAlerts.openAsked) {
            com.lantechbd.onemate.data.CashAlerts.openAsked = false
            nav.go(screen = Screen.Calc, tool = "ev_cashbook")
        }
    }
    // v0.1.454: opened from a notification of the clock, the currency page, the weather or a note
    LaunchedEffect(com.lantechbd.onemate.data.ClockAlerts.openAsked) {
        val page = com.lantechbd.onemate.data.ClockAlerts.openAsked
        if (page.isNotEmpty()) { com.lantechbd.onemate.data.ClockAlerts.openAsked = ""; nav.go(screen = Screen.Calc, tool = page) }
    }
    LaunchedEffect(com.lantechbd.onemate.data.MoneyStore.openAsked) {
        if (com.lantechbd.onemate.data.MoneyStore.openAsked) { com.lantechbd.onemate.data.MoneyStore.openAsked = false; nav.go(screen = Screen.Calc, tool = "currency") }
    }
    LaunchedEffect(com.lantechbd.onemate.data.WeatherAlerts.openAsked) {
        if (com.lantechbd.onemate.data.WeatherAlerts.openAsked) { com.lantechbd.onemate.data.WeatherAlerts.openAsked = false; nav.go(screen = Screen.Calc, tool = "ev_weather") }
    }
    // The note itself is opened by the Notes page, which also clears the mark
    LaunchedEffect(com.lantechbd.onemate.data.NoteStore.openAsked) { if (com.lantechbd.onemate.data.NoteStore.openAsked != 0L) nav.go(screen = Screen.Calc, tool = "notebook") }
    // Pages the right-click menu of the mouse can open
    SideEffect {
        MouseUi.shortcuts = listOf(
            MouseShortcut(t("History", "হিস্ট্রি"), MenuIcons.History) { nav.go(screen = Screen.History) },
            MouseShortcut(t("Khata", "খাতা"), MenuIcons.Khata) { khataPrefill = null; nav.go(screen = Screen.Khata) },
            MouseShortcut(t("Settings", "সেটিংস"), MenuIcons.Settings) { MouseUi.settingsAsked = true; nav.go(screen = Screen.Account) },
            MouseShortcut(t("Scan", "স্ক্যান"), MenuIcons.Camera) { askCalc("scan") },
            MouseShortcut(t("Measure", "মাপা"), MenuIcons.Measure) { askCalc("measure") },
            MouseShortcut(if (UiSettings.sci) t("Basic", "বেসিক") else t("Scientific", "সায়েন্টিফিক"), MenuIcons.Keypad) {
                UiSettings.setSci(appContext, !UiSettings.sci); nav.home()
            },
            MouseShortcut(t("More", "মোর"), MenuIcons.More) { askCalc("modes") },
            MouseShortcut(t("Home", "হোম"), MenuIcons.Home) { UiSettings.setSci(appContext, false); nav.home() },
        ).filter { Features.measure || it.label != t("Measure", "মাপা") }
        MouseUi.openMouseSettings = { MouseUi.mouseCardAsked = true; MouseUi.settingsAsked = true; nav.go(screen = Screen.Account) }
    }
    // The page names and their own settings follow the place the user is in
    SideEffect { UiSettings.nav = nav }
    val rootView = androidx.compose.ui.platform.LocalView.current
    val awake = UiSettings.here.awake
    androidx.compose.runtime.DisposableEffect(awake) {
        if (awake) rootView.keepScreenOn = true
        onDispose { if (awake) rootView.keepScreenOn = false }
    }
    val usualDensity = LocalDensity.current
    Box(Modifier.fillMaxSize()) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalDensity provides androidx.compose.ui.unit.Density(usualDensity.density, usualDensity.fontScale * UiSettings.textFactor),
    ) {
    Box(
        modifier = Modifier.fillMaxSize().onGloballyPositioned { PasteUi.rootY = it.positionInWindow().y }
            // Remembers where the finger touched (without taking the touch) so the paste chip can sit above the cursor
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null && PasteUi.stage == 0) { PasteUi.touchX = change.position.x; PasteUi.touchY = change.position.y }
                    }
                }
            },
    ) {
        androidx.compose.runtime.CompositionLocalProvider(LocalNumberHint provides numberHint) {
            // A keypad change takes its picture of the new keypad from this box
            Box(Modifier.fillMaxSize().flipRecorder()) {
            CalcContent(
                onLeaveMode = { viewModel.saveLive() },
                state = state, onAction = viewModel::onAction, user = user, photo = ownerProfile.photo,
                nav = nav,
                onHistory = { nav.go(screen = Screen.History) }, onAccount = { nav.go(screen = Screen.Account) },
                onKhata = { khataPrefill = null; nav.go(screen = Screen.Khata) },
                labels = labels, onLabel = viewModel::setLabel,
                lineLabels = lineLabels, onLineLabel = viewModel::setLineLabel, lineNames = lineNames,
                onNameLine = viewModel::nameLine,
                onLineToKhata = { line ->
                    khataPrefill = KhataPrefill(khataAmountFrom(line.result), "", khataDetailLine(System.currentTimeMillis(), line.expression, line.result))
                    nav.go(screen = Screen.Khata)
                },
            )
            }
        }
        // History, Khata and Account keep the same fixed header (OneMate name, More, Khata, camera/ruler, History, Account) on top
        if (nav.screen != Screen.Calc) Column(Modifier.fillMaxSize().background(GColors.Background)) {
            Box(Modifier.fillMaxWidth().zIndex(1f).windowInsetsPadding(WindowInsets.statusBars).padding(start = 16.dp, end = 16.dp)) {
                TopRow(
                    user = user, photo = ownerProfile.photo,
                    onModes = { askCalc("modes") },
                    onKhata = { khataPrefill = null; nav.go(screen = Screen.Khata) },
                    onHistory = { nav.go(screen = Screen.History) },
                    // v0.1.279.8: Account again closes it and shows the page that was under it
                    onAccount = { if (nav.screen == Screen.Account) nav.back() else nav.go(screen = Screen.Account) },
                    onScan = { askCalc("scan") },
                    onMeasure = { askCalc("measure") },
                    onHome = { UiSettings.setSci(appContext, false); nav.home() },
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(WindowInsets.statusBars)) {
        when (nav.screen) {
            Screen.History -> HistoryScreen(
                onBack = { nav.back() },
                onUse = { text -> viewModel.onAction(CalcAction.LoadExpression(text)); nav.home() },
                onAdd = { text -> viewModel.onAction(CalcAction.AddValue(text)); nav.home() },
                onOpenAccount = { nav.go(screen = Screen.Account) },
                onToKhata = { prefill ->
                    khataPrefill = prefill
                    nav.go(screen = Screen.Khata)
                },
                vm = account,
            )
            Screen.Khata -> KhataScreen(onBack = { khataPrefill = null; nav.back() }, prefill = khataPrefill)
            Screen.Account -> AccountScreen(onBack = { nav.back() }, vm = account)
            Screen.Calc -> Unit
        }
            }
        }
        // The turning page of a keypad swipe
        if (nav.screen == Screen.Calc) PageTurnOverlay()
        PasteOverlay()
        InstantToastHost()
        // v0.1.455: the shortcut folder, a sheet from the bottom, and the line that brings a deleted thing back, above every page
        ShortcutHost()
        BottomSheetHost()
        UndoHost()
        val onCalculator = nav.screen == Screen.Calc && PasteUi.stage == 0 && UiSettings.pageSheet == null
        SideEffect { MouseUi.calcPage = onCalculator }
    }
    }
    // The box of the gear: above the page, in the usual text size
    PageSettingsSheet(onAllSettings = { MouseUi.settingsAsked = true; nav.go(screen = Screen.Account) })
    }
    // v0.1.279.9: a page that is opened (Account, History, Khata, a tool, the More sheet) starts at normal size; zoom works on it from there
    LaunchedEffect(nav.screen, nav.tool, nav.modes) { AppZoom.reset() }
    // v0.1.454.1: a fault in the problem log tells on which page it happened (the page's fixed name only)
    val openPage = nav.screen.name + (if (nav.modes) " more" else "") + (nav.tool?.let { " " + it.take(60) } ?: "") + (if (nav.keypadNow().isEmpty()) "" else " " + nav.keypadNow())
    SideEffect { com.lantechbd.onemate.data.ProblemLog.page = openPage }
    // The copy message belongs to the History page: it goes away when that page is left
    LaunchedEffect(nav.screen) { if (nav.screen != Screen.History) InstantToast.clear() }
}

enum class Screen { Calc, History, Account, Khata }

/** One place the user can be: a page, the More sheet over the calculator (with its open/closed state in [sheet]), or an open tool. */
data class Spot(val screen: Screen, val modes: Boolean, val tool: String?, val sheet: String = "", val keypad: String = "", val part: String = "")

/**
 * Where the user is now plus the exact path that led there. Every move forward remembers the place left and [back] returns to it,
 * so Back replays the way the user came, step by step. At the end of the path the calculator goes to the Basic keypad first
 * (see [baseHook]) and only then does the phone's Back minimise the app.
 */
class AppNav {
    var screen by mutableStateOf(Screen.Calc)
        private set
    var modes by mutableStateOf(false)
        private set
    var tool by mutableStateOf<String?>(null)
        private set
    /** State of the More sheet: "" = not touched yet, "f" = everything open, otherwise "c" + names of the open tiles joined by "|". */
    var sheet by mutableStateOf("")
        private set
    /** v0.1.455: the part of the open tool that was asked for: "3" in "elec@3", "qibla" in "ev_religion@qibla". Back brings that part back too. */
    var part by mutableStateOf("")
        private set
    /** v0.1.455: grows when another part of the tool that is already open is asked for, so its page starts again at that part. */
    var turn by mutableStateOf(0)
        private set
    private val path = androidx.compose.runtime.mutableStateListOf<Spot>()
    private val home = Spot(Screen.Calc, false, null)

    /** Set by the screen: switches a Scientific keypad to the Basic one and tells whether it did. */
    var baseHook: () -> Boolean = { false }

    /** v0.1.316: the keypad page now ("basic", "sci", "conv") and a way to set it, so Back also returns to the keypad page the user came from. */
    var keypadNow: () -> String = { "" }
    var keypadSet: (String) -> Unit = {}

    private fun here() = Spot(screen, modes, tool, sheet, keypadNow(), part)
    private fun show(s: Spot) {
        if (s.tool != tool || s.part != part) {
            // The page that opens takes this once (see ToolPick)
            ToolPick.arg = s.part.ifEmpty { null }
            if (s.tool != null && s.tool == tool) turn += 1
        }
        screen = s.screen; modes = s.modes; tool = s.tool; sheet = s.sheet; part = s.part
        if (s.keypad.isNotEmpty() && s.keypad != keypadNow()) keypadSet(s.keypad)
    }

    /** Remembers the place now as one step of the path (used before the keypad page changes on the home screen). */
    fun remember() {
        path.add(here())
        if (path.size > MAX_STEPS) path.removeAt(0)
    }

    /** True while there is a place to go back to. */
    val canBack: Boolean get() = path.isNotEmpty() || screen != Screen.Calc || modes || tool != null

    /** The More sheet reports its open/closed state here; it is kept with the place so Back brings it back as it was. */
    fun updateSheet(code: String) { sheet = code }

    /** Moves to another place; the place left is remembered. A tool stays open under a page or the More sheet, so its entries are still there on return. */
    fun go(screen: Screen = this.screen, modes: Boolean = false, tool: String? = this.tool, part: String = if (tool == this.tool) this.part else "") {
        // The Measure tool is switched off in this build
        if (tool == "measure" && !Features.measure) return
        val target = Spot(screen, modes, tool, "", part = part)
        val now = here()
        if (target.screen == now.screen && target.modes == now.modes && target.tool == now.tool && target.part == now.part) return
        path.add(now)
        if (path.size > MAX_STEPS) path.removeAt(0)
        show(target)
    }

    /** v0.1.455: opens a tool by its link: "stats", "elec@3" (its fourth calculator) or "ev_religion@qibla" (a page inside it). */
    fun openTool(link: String) {
        val key = link.substringBefore('@')
        val asked = if ('@' in link) link.substringAfter('@') else ""
        // The Measure tool is switched off in this build
        if (key == "measure" && !Features.measure) return
        // The same part once more: the page goes back to it, whatever was opened inside since
        if (screen == Screen.Calc && !modes && tool == key && part == asked) { ToolPick.arg = asked.ifEmpty { null }; turn += 1 }
        else go(screen = Screen.Calc, modes = false, tool = key, part = asked)
    }

    /** One step back; false when nothing is left to do (the calculator is shown on the Basic keypad). */
    fun back(): Boolean {
        if (path.isNotEmpty()) { show(path.removeAt(path.size - 1)); return true }
        if (screen != Screen.Calc || modes || tool != null) { show(home); return true }
        return baseHook()
    }

    /** Shows the plain calculator as one more step, so Back can return to the place left. */
    fun home() = go(screen = Screen.Calc, modes = false, tool = null)

    companion object {
        /** Most places remembered; the oldest is dropped beyond this. */
        const val MAX_STEPS = 300
    }
}

@Composable
fun CalcContent(
    state: CalcState,
    onAction: (CalcAction) -> Unit,
    user: AuthUser? = null,
    photo: String = "",
    onHistory: () -> Unit = {},
    onAccount: () -> Unit = {},
    onKhata: () -> Unit = {},
    labels: Map<String, String> = emptyMap(),
    onLabel: (String, String) -> Unit = { _, _ -> },
    lineLabels: Map<Long, Map<String, String>> = emptyMap(),
    onLineLabel: (Long, String, String) -> Unit = { _, _, _ -> },
    lineNames: Map<Long, String> = emptyMap(),
    onNameLine: (Long, String) -> Unit = { _, _ -> },
    onLineToKhata: (HistoryLine) -> Unit = {},
    nav: AppNav = remember { AppNav() },
    onLeaveMode: () -> Unit = {},
) {
    val context = LocalContext.current
    // Where the user is: the More sheet and the open tool live in the shared navigation state
    val showModes = nav.modes
    val toolOpen = nav.tool
    var lineMenu by remember { mutableStateOf<HistoryLine?>(null) }
    var labelFor by remember { mutableStateOf<String?>(null) }
    var labelForLine by remember { mutableStateOf<Pair<Long, String>?>(null) }
    var removeAsk by remember { mutableStateOf<Long?>(null) }
    // v0.1.454: an expense that a note or a receipt hands to the cashbook, and the signal the torch begins with
    var cashStart by remember { mutableStateOf<CashStart?>(null) }
    var torchStart by remember { mutableStateOf("") }
    // False while the keypad is folded away to read the history
    var keypadShown by rememberSaveable { mutableStateOf(true) }
    // v0.1.394.1: a double tap brings everything back to the standard layout: keys shown again (folded away by the dot right of
    // the 0), standard key size, no one-hand keyboard
    val resetLayout: () -> Unit = { keypadShown = true; ConvUi.resetKeys(context) }
    var showMemory by remember { mutableStateOf(false) }
    // Scientific mode: the function panel can be folded; its arrow is drawn outside the block, so the screen needs the block's place
    var sciPanelShown by rememberSaveable { mutableStateOf(true) }
    var sciPanelBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    // Scientific keypad: shown page and page count, for the page marks beside the block
    var sciPage by remember { mutableStateOf(0) }
    var sciPageCount by remember { mutableStateOf(1) }
    var rootOrigin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val density = LocalDensity.current.density
    var displayH by remember { mutableStateOf(0f) }
    // Sideways Scientific screen: function keys on one half, display and number keys on the other
    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    fun toggleHand(target: HandSide) {
        // v0.1.241: the one-hand keyboard keeps the page that is open (Convert stays Convert), and so does the way back
        if (UiSettings.handSide == target) {
            if (ConvUi.oneHand) ConvUi.wantConvert = true
            ConvUi.oneHand = false
        } else {
            ConvUi.oneHand = ConvUi.active
        }
        UiSettings.handSide = if (UiSettings.handSide == target) HandSide.OFF else target
        UiSettings.saveHand(context)
    }
    // The menu key of the Convert page opens the list of modes
    SideEffect { ConvUi.openModes = { nav.go(modes = true) } }
    // v0.1.294: the ring of pages is Basic - Scientific - Convert - Electrical - Electronics - Basic. This opens a page of
    // the ring by its word: the two full pages as tools, the three keypads by going home with that keypad set.
    val goPage: (String) -> Unit = { page ->
        when (page) {
            "elec", "elechome" -> { onLeaveMode(); nav.openTool("elechome") }
            "elcn", "elcnboard" -> { onLeaveMode(); nav.openTool("elcnboard") }
            "cnc", "cnchome" -> { onLeaveMode(); nav.openTool("cnchome") }
            // v0.1.370: the two extra tiles of the page list: the Khata, and the switch between the light and the dark theme
            "khata" -> onKhata()
            "theme" -> if (Features.darkMode) UiSettings.setDark(context, !UiSettings.dark)
            else -> {
                val wantSci = page == "sci"
                val atHome = nav.screen == Screen.Calc && !nav.modes && nav.tool == null
                val samePage = (if (UiSettings.sci) "sci" else if (ConvUi.active) "conv" else "basic") == page
                // v0.1.316: leaving a keypad page for another one is a step of the Back path too
                if (atHome && !samePage) nav.remember()
                if (UiSettings.sci != wantSci) UiSettings.setSci(context, wantSci)
                if (!wantSci) {
                    ConvUi.snap = true
                    ConvUi.active = page == "conv"
                    if (page == "conv") ConvUi.convertAsks += 1 else ConvUi.basicAsks += 1
                }
                nav.home()
            }
        }
    }
    SideEffect { FlipUi.openPage = goPage }
    SideEffect {
        nav.keypadNow = { if (UiSettings.sci) "sci" else if (ConvUi.active) "conv" else "basic" }
        nav.keypadSet = { k ->
            val wantSci = k == "sci"
            if (UiSettings.sci != wantSci) UiSettings.setSci(context, wantSci)
            if (!wantSci) {
                ConvUi.snap = true
                ConvUi.active = k == "conv"
                if (k == "conv") ConvUi.convertAsks += 1 else ConvUi.basicAsks += 1
            }
        }
    }
    // v0.1.288.2: the field tiles open the lists of the modes again (as the home menu does); only the two words over
    // the answer box open the new Electrical and Electronics pages
    SideEffect { ConvUi.openMode = { key -> CatalogMemory.fresh(key); nav.go(tool = CATALOG_TOOL + key) } }
    // The Scientific page has no one-hand keyboard: the Convert wish of that keyboard ends there
    LaunchedEffect(UiSettings.sci) { if (UiSettings.sci) ConvUi.oneHand = false }
    // Keep the saved key size inside the limit when the screen is smaller than before
    LaunchedEffect(displayH, keypadShown) {
        if (keypadShown && displayH > 0f) UiSettings.keyScale = UiSettings.keyScale.coerceIn(UiSettings.DEFAULT_KEY_SCALE, maxKeyScale(displayH, UiSettings.keyScale))
    }
    // The reducer writes very large and very small results in E notation earlier in the Scientific mode
    LaunchedEffect(UiSettings.sci) { onAction(CalcAction.SetSci(UiSettings.sci)) }
    // Start-up values of the Scientific mode from the settings: angle unit, result style and SI letters
    LaunchedEffect(UiSettings.angle, UiSettings.resultStyle, UiSettings.si) {
        onAction(CalcAction.SetAngle(UiSettings.angle))
        onAction(CalcAction.SetNorm)
        when (UiSettings.resultStyle) {
            1 -> onAction(CalcAction.CycleFix)
            2 -> onAction(CalcAction.CycleSci)
        }
        if (state.fmt.si != UiSettings.si) onAction(CalcAction.ToggleSi)
    }
    // Name tap: close every sheet and tool and go to the Basic calculator
    val goHome = { nav.home(); UiSettings.setSci(context, false) }
    // Any key press hides the floating menu row of the full-screen Scientific keyboard
    val keyAction: (CalcAction) -> Unit = { a -> SciUi.menu = false; onAction(a) }
    // Mouse key: takes the mouse out, or puts it away again
    val keyTools = KeyTools(MouseUi.on, onMore = { nav.go(modes = true) }) {
        if (!MouseUi.on) UiSettings.noteMouseOpened(context)
        MouseUi.on = !MouseUi.on
    }
    // The mouse may work on the display texts only while nothing covers them, and may paste into the calculator
    val displayFree = !showModes && toolOpen == null && lineMenu == null && labelFor == null && labelForLine == null && ConvUi.noteFor == null && removeAsk == null && !showMemory
    SideEffect {
        MouseUi.contentFree = displayFree
        MouseUi.paste = { text -> onAction(CalcAction.Paste(text)) }
        // What the mouse keys and its right-click menu can do with the calculator
        val shown = if (state.showExpression) state.result else state.bigText
        MouseUi.calc = MouseCalc(
            equals = { onAction(CalcAction.Equals) },
            undo = { onAction(CalcAction.Undo) },
            redo = { onAction(CalcAction.Redo) },
            clearAll = { onAction(CalcAction.AllClear) },
            result = shown.takeIf { state.expression.isNotEmpty() && it.any { c -> c.isDigit() } },
            toKhata = if (state.lines.isEmpty()) null else { id ->
                (state.lines.firstOrNull { it.id == id } ?: state.lines.lastOrNull())?.let { onLineToKhata(it) }
                Unit
            },
        )
    }
    // Tool keys of the Scientific keyboard; CALC and SOLVE first need something in the expression
    val openTool: (String) -> Unit = { name ->
        when {
            name == "calc" && com.lantechbd.onemate.engine.Sci.variablesIn(com.lantechbd.onemate.calc.CalcReducer.autoClose(state.expression)).isEmpty() ->
                Toast.makeText(context, t("Write a letter such as A or X in the expression first, then press CALC", "আগে রাশিতে A বা X-এর মতো একটা অক্ষর লিখুন, তারপর CALC চাপুন"), Toast.LENGTH_LONG).show()
            name == "solvex" && state.expression.isEmpty() ->
                Toast.makeText(context, t("Type an equation such as X²−4=0 first, then press SOLVE", "আগে X²−4=0-এর মতো সমীকরণ লিখুন, তারপর SOLVE চাপুন"), Toast.LENGTH_LONG).show()
            else -> { ModeUse.note(context, "t:$name"); nav.go(tool = name) }
        }
    }
    val comingSoon = { Toast.makeText(context, t("Coming soon. This feature is being worked on.", "শীঘ্রই আসছে। এই ফিচারের কাজ চলছে।"), Toast.LENGTH_SHORT).show() }
    /**
     * Opens what a tile of the home page, a shortcut or a search result stands for: "Medical", "tool:eng@3" (Engineering on its fourth
     * kind), "tool:formulas@Algebra" (a group of formulas), "tool:ev_religion@qibla" (an inner page) or "page:elec" (a page of the folder).
     */
    val openPick: (String) -> Unit = { name ->
        // A result that is only shown live is kept in the history before the user leaves for another mode
        onLeaveMode()
        // Counted for the "Most used" buttons of the More sheet (the two calculators are always at hand)
        if (name.startsWith("tool:")) ModeUse.note(context, "t:" + UsageRank.toolKey(name.removePrefix("tool:")))
        else if (!name.startsWith("page:") && name != "Basic" && name != "Scientific") ModeUse.note(context, "m:$name")
        val catalogMode = CATALOG_MODES.firstOrNull { it.en == name }
        when {
            name.startsWith("page:") -> goPage(name.removePrefix("page:"))
            catalogMode != null -> {
                CatalogMemory.fresh(catalogMode.key)
                nav.openTool(CATALOG_TOOL + catalogMode.key)
            }
            name.startsWith("tool:") -> {
                // A tool opened from here starts at its first page
                CalendarReturn.sub = ""
                nav.openTool(name.removePrefix("tool:"))
            }
            else -> when (name) {
                "Khata" -> onKhata()
                "Measure" -> nav.openTool("measure")
                "Finance" -> nav.openTool("finance")
                "Convert" -> nav.openTool("convert")
                "Math formulas" -> nav.openTool("formulas")
                "Physics formulas" -> nav.openTool("physics")
                "Manual" -> nav.openTool("manual")
                else -> { nav.home(); UiSettings.setSci(context, name == "Scientific") }
            }
        }
    }
    // v0.1.455: a shortcut on the home screen of the phone asks for its page here; an unknown one is not opened
    LaunchedEffect(PlaceAsk.id) {
        val asked = PlaceAsk.id
        if (asked.isNotEmpty()) {
            PlaceAsk.id = ""
            if (Places.opens(context, asked)) openPick(asked)
            else Toast.makeText(context, t("This page is not in OneMate any more", "এই পেজটি OneMate-এ আর নেই"), Toast.LENGTH_LONG).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (K1.active) Modifier.background(K1.design.pageBrush()) else Modifier.background(if (WhiteLook.on) WhiteLook.Page else GColors.Background))
            .windowInsetsPadding(WindowInsets.systemBars)
            .onGloballyPositioned { rootOrigin = it.positionInRoot() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = if (landscape) 8.dp else 16.dp),
        ) {
            // v0.1.366: the OneMate menu row now stands on every page, the expanded Scientific keyboard included (it was hidden there);
            // the row stays still and at its own size while the app is zoomed (fixedInZoom inside TopRow)
            TopRow(
                user = user, photo = photo, onModes = { nav.go(modes = true) }, onKhata = onKhata, onHistory = onHistory, onAccount = onAccount, onScan = { nav.go(tool = "scan") }, onMeasure = { nav.go(tool = "measure") }, onHome = goHome,
                showSwap = landscape,
                onSwap = { if (UiSettings.sci) UiSettings.setLandSwap(context, !UiSettings.landSwap) else UiSettings.setLandSwapBasic(context, !UiSettings.landSwapBasic) },
                // The More box starts where the right-hand column of the keyboard starts
                rightColumn = { width ->
                    if (UiSettings.sci) landSciRightWidth(width, panelAtStart = !UiSettings.landSwap)
                    else landBasicRightWidth(width, keysAtStart = UiSettings.landSwapBasic)
                },
            )
            if (landscape) {
                // Sideways layout: the display side can move to the other side (swipe over the display, or the swap button in the top row)
                val displaySlot = @Composable { m: Modifier ->
                  androidx.compose.runtime.CompositionLocalProvider(LocalBigFontScale provides 0.5f) {
                    androidx.compose.runtime.CompositionLocalProvider(LocalTagPick provides false) {
                        DisplayArea(
                            state = state, onAction = onAction, labels = labels,
                            onLabelNumber = { labelFor = it }, lineLabels = lineLabels, lineNames = lineNames,
                            onLineNumber = { id, token -> labelForLine = id to token },
                            onAskRemove = { removeAsk = it }, onLineMenu = { lineMenu = it },
                            modifier = m,
                        )
                    }
                  }
                }
                // Gap under the top row equals the gap between the blocks beside it: 8 dp in Scientific (sideGap), 10 dp in Basic (key gap)
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = if (UiSettings.sci) 8.dp else 10.dp)) {
                    if (UiSettings.sci) {
                        LandSciScreen(
                            state = state, onAction = keyAction, onMemory = { showMemory = true }, tools = keyTools, onMore = { nav.go(modes = true) }, onTool = openTool,
                            displayRight = !UiSettings.landSwap, onSwipe = { right -> UiSettings.setLandSwap(context, !right) }, display = displaySlot,
                        )
                    } else {
                        LandBasicScreen(
                            onAction = keyAction, onMemory = { showMemory = true }, tools = keyTools,
                            displayRight = UiSettings.landSwapBasic, onSwipe = { right -> UiSettings.setLandSwapBasic(context, right) }, display = displaySlot,
                        )
                    }
                }
            } else {
            Box(
                Modifier.weight(1f).fillMaxWidth().onSizeChanged { displayH = it.height / density }
                    // Double tap on any empty place of the display: back to the standard key size
                    .pointerInput(Unit) { detectTapGestures(onDoubleTap = { resetLayout() }) },
            ) {
            // Full-screen Scientific: a smaller big number and a thin gap above the box, so the typed line stays visible
            androidx.compose.runtime.CompositionLocalProvider(LocalTagPick provides false, LocalBigFontScale provides (if (UiSettings.sci && SciUi.full) 0.72f else 1f)) {
                DisplayArea(
                    state = state,
                    onAction = onAction,
                    labels = labels,
                    onLabelNumber = { labelFor = it },
                    lineLabels = lineLabels,
                    lineNames = lineNames,
                    onLineNumber = { id, token -> labelForLine = id to token },
                    onAskRemove = { removeAsk = it },
                    onLineMenu = { lineMenu = it },
                    modifier = Modifier.fillMaxSize(),
                    // The gap above and below the answer box equals the gap at its sides (the 16 dp screen margin)
                    // v0.1.286: the page words stand above the box, so the box starts under their row (30 dp)
                    // v0.1.355: in full screen the word row (INV, DEG, ...) stands above the box, as the page words do elsewhere
                    cardGap = if (UiSettings.sci && SciUi.full) 28.dp else 30.dp,
                    // Scientific: the gap under the box is half of the one above
                    cardGapBottom = if (UiSettings.sci) 8.dp else 16.dp,
                )
            }
            // v0.1.230: on the Convert page its own box (typed line, result) covers the answer box.
            if (ConvUi.active && !UiSettings.sci) ConvertDisplay(modifier = Modifier.fillMaxSize().padding(top = 30.dp, bottom = if (WhiteLook.on) 0.dp else 16.dp), lines = state.lines, lineNames = lineNames, onAction = onAction, onSaveLine = { lineMenu = it })
            // v0.1.248: the words stand 9 dp higher (half the distance from the box edge, was 19 dp top padding)
            // v0.1.235: the words Basic, Convert, Scientific float over the top left of the answer box on all three pages
            // (not over the expanded Scientific keyboard, whose own word row is there). The turn to the other keypad is
            // started from here, because this place stays while the keypad changes.
            val convScope = androidx.compose.runtime.rememberCoroutineScope()
            // v0.1.365: the page-word row is switched off (Features.pageWordsRow); the gap above the box stays as it was
            if (Features.pageWordsRow && !(UiSettings.sci && SciUi.full)) {
                ModeWords(
                    Modifier.align(Alignment.TopStart).padding(start = 1.dp),
                    // v0.1.287 / v0.1.288: Electrical and Electronics have pages of their own
                    onMode = { key -> goPage(key) },
                ) { FlipUi.turnNow(context, convScope) }
            }
            // Full-screen Scientific keyboard: INV, DEG, RAD, GRAD, S-D and Menu stand in the row above the result box
            // v0.1.369: switched off in the simple light look (Features.expandWordRow); a dashed line stands at the top instead
            if (UiSettings.sci && SciUi.full && !landscape && (Features.expandWordRow || !WhiteLook.on)) Box(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(start = 0.dp, end = 0.dp, top = 0.dp)) {
                SciFullBar(
                    state, onAction, onMenu = { SciUi.menu = !SciUi.menu },
                    menuSlot = if (WhiteLook.on) ({
                        // v0.1.364: the simple light look has a small amber three-dot button instead of the word Menu
                        HeaderMenuButton(
                            Modifier, 30.dp, user, photo, onModes = { nav.go(modes = true) }, onKhata = { onKhata() }, onScan = { nav.go(tool = "scan") },
                            onMeasure = { nav.go(tool = "measure") }, onHistory = { onHistory() }, onAccount = { onAccount() }, dots = true,
                        )
                    }) else null,
                )
            }
            // Full-screen Scientific keyboard: the way back to the small keyboard, at the lower left of the result
            // v0.1.369: simple light look: the top dashed line, 6 dp under the menu row
            // v0.1.371: the same two lines on Basic, Convert and the small Scientific keypad (sample E35)
            // v0.1.377: only on the pages with a result box (Basic, Scientific, Convert), never under a tool page
            if (WhiteLook.on && !landscape && toolOpen == null && (!(UiSettings.sci && SciUi.full) || !Features.expandWordRow)) {
                ExpandDashLine(Modifier.align(Alignment.TopStart))
                // The lower line: 6 dp above the keys, the foot of the big number 6 dp above it. (The line of v0.1.364 stood in a
                // box without height and was never drawn; this one is drawn inside the display box.)
                // Basic and Convert: their keys start 2 dp under this box (the Scientific keypads 8 dp), so the line stands 4 dp inside it
                // v0.1.373: on Basic, Convert and the small Scientific keypad the gap between the 0 and the keys is shared 3 : 2 (three parts above
                // the line, two under it; sample E37): 8 dp above the keys of Basic and Convert, 9.5 dp above the Scientific strip
                if (keypadShown) ExpandDashLine(Modifier.align(Alignment.BottomStart).offset(y = if (UiSettings.sci && SciUi.full) 2.dp else if (UiSettings.sci) (-0.5).dp else (-6).dp))
            }
            // v0.1.369: simple light look: the sign stands lower, its foot level with the foot of the big number
            val lowSign = WhiteLook.on && !Features.expandWordRow
            if (UiSettings.sci && SciUi.full) Box(
                Modifier.align(Alignment.BottomStart).padding(start = 0.dp, bottom = if (lowSign) 3.6.dp else 4.dp).size(44.dp, if (lowSign) 30.dp else 44.dp).clip(RoundedCornerShape(12.dp)).clickable { SciUi.full = false; SciUi.menu = false; SciUi.inv = false },
                contentAlignment = if (lowSign) Alignment.BottomStart else Alignment.CenterStart,
            ) { Box(Modifier.padding(start = 4.dp)) { SvgIcon(CollapsePaths, 22.dp, WhiteLook.Accent, 1.4f) } }
            // v0.1.371: simple light look: the amber edge dots are not drawn (they stood on the lower line); their touch areas still work
            // v0.1.375: the edge dots are shown again on Basic and Convert (they were hidden in v0.1.371 by mistake)
            val edgeInk = WhiteLook.Accent
            // Arrow button (original size and place): tap folds the keys away, so the history gets the whole screen.
            // v0.1.364: the compact Scientific keyboard has no such dot any more (it folded the whole keypad away)
            // v0.1.369: nor has the expanded keyboard of the simple light look (the amber dot right of the 0)
            if (!(UiSettings.sci && !SciUi.full) && !(WhiteLook.on && UiSettings.sci && SciUi.full)) Box(
                Modifier.align(Alignment.BottomEnd).offset(x = 25.dp, y = (-24).dp).size(width = 40.dp, height = 40.dp)
                    .clip(RoundedCornerShape(12.dp)).clickable { keypadShown = !keypadShown },
                contentAlignment = Alignment.Center,
            ) {
                EdgeDot(edgeInk)
            }
            // Pointing hand above the arrow: drag it up to enlarge the keys (never below the standard size). Dragging up in
            // one-hand mode first goes back to the full keyboard. Double tap resets everything.
            if (keypadShown && !UiSettings.sci) Box(
                Modifier.align(Alignment.BottomEnd).offset(x = 24.dp, y = (-54).dp).size(width = 40.dp, height = 36.dp)
                    .mouseGrab()
                    .draggable(
                        orientation = androidx.compose.foundation.gestures.Orientation.Vertical,
                        state = androidx.compose.foundation.gestures.rememberDraggableState { px ->
                            val dy = px / density
                            if (UiSettings.handSide != HandSide.OFF) {
                                if (dy < 0f) { UiSettings.handSide = HandSide.OFF; UiSettings.saveHand(context) }
                            } else {
                                UiSettings.keyScale = (UiSettings.keyScale - dy / KeypadRowsDp).coerceIn(UiSettings.DEFAULT_KEY_SCALE, maxKeyScale(displayH, UiSettings.keyScale))
                            }
                        },
                        onDragStopped = { UiSettings.saveKeyScale(context) },
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { Toast.makeText(context, t("Drag this hand up to make the keys bigger. Double tap: standard size.", "কিবোর্ড বড় করতে হাতটি উপরে টানুন। দুইবার চাপ দিলে আগের মাপ।"), Toast.LENGTH_SHORT).show() },
                            onDoubleTap = { resetLayout() },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(width = 40.dp, height = 34.dp),
                    contentAlignment = Alignment.Center,
                ) { EdgeDot(edgeInk) }
            }
            // Right-hand key: the keyboard moves to the right side (thumb side) and gets smaller; tap again to go back.
            if (keypadShown && !UiSettings.sci) {
                val on = UiSettings.handSide == HandSide.RIGHT
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(x = 24.dp, y = 18.dp).size(width = 40.dp, height = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { toggleHand(HandSide.RIGHT) },
                    contentAlignment = Alignment.Center,
                ) { EdgeDot(if (on) WhiteLook.Accent else WhiteLook.Accent.copy(alpha = 0.7f)) }
            }
            // Left-hand key (left side, same size): the keyboard moves to the left side; tap again to go back.
            if (keypadShown && !UiSettings.sci) {
                val on = UiSettings.handSide == HandSide.LEFT
                Box(
                    Modifier.align(Alignment.BottomStart).offset(x = (-24).dp, y = 18.dp).size(width = 40.dp, height = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { toggleHand(HandSide.LEFT) },
                    contentAlignment = Alignment.Center,
                ) { EdgeDot(if (on) WhiteLook.Accent else WhiteLook.Accent.copy(alpha = 0.7f)) }
            }
            }
            // Gap between the big result and the keys
            Spacer(Modifier.height(2.dp))
            androidx.compose.animation.AnimatedVisibility(
                visible = keypadShown,
                enter = androidx.compose.animation.expandVertically(),
                exit = androidx.compose.animation.shrinkVertically(),
            ) {
                // This box stays while the keypad inside changes, so it can follow a page-turn swipe to the end
                Box(Modifier.fillMaxWidth().pageFlip()) {
                    val side = if (UiSettings.sci) HandSide.OFF else UiSettings.handSide
                    if (side != HandSide.OFF) {
                        // The one-hand keyboard sits 8 dp lower, in the bottom padding
                        Box(Modifier.offset(y = 8.dp).keyPage()) {
                            OneHandKeypad(side = side, onAction = keyAction, onMemory = { showMemory = true }, tools = keyTools, convert = ConvUi.oneHand || ConvUi.wantConvert, state = state)
                        }
                    } else {
                        Box(
                            Modifier.fillMaxWidth()
                                // Empty space around the keys takes a double tap: back to the standard layout and size.
                                .pointerInput(Unit) { detectTapGestures(onDoubleTap = { resetLayout() }) }
                        ) {
                            Box(Modifier.align(Alignment.BottomEnd).fillMaxWidth().wrapContentHeight(unbounded = true).keyPage()) {
                                if (UiSettings.sci) SciKeypad(
                                    state = state, onAction = keyAction, onMemory = { showMemory = true }, tools = keyTools,
                                    panelShown = sciPanelShown, onPanelBounds = { sciPanelBounds = it },
                                    onPageState = { page, count -> sciPage = page; sciPageCount = count },
                                    onMore = { nav.go(modes = true) }, onTool = openTool,
                                    onExpand = { SciUi.full = true }, full = SciUi.full,
                                )
                                else Keypad(onAction = keyAction, onMemory = { showMemory = true }, tools = keyTools, state = state)
                            }
                        }
                    }
                }
            }
            }
        }

        // v0.1.297: the chooser of pages (the shortcut key of a keyboard) lies over everything of the calculator. Since v0.1.455 it is the shortcut
        // folder; it stands above every page (ShortcutHost in CalcScreen) and opens what is chosen in it from here
        SideEffect { ShortcutUi.pick = openPick }

        // Full-screen Scientific keyboard: the OneMate menu row floats over the top while Menu is on. A key press, a tap outside the row
        // hides it again (no arrow tab since v0.1.355.2).
        if (UiSettings.sci && SciUi.full && SciUi.menu && !landscape) {
            // Catches a tap anywhere outside the menu row
            Box(
                Modifier.fillMaxSize().zIndex(0.5f)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { SciUi.menu = false },
            )
            Column(
                Modifier.align(Alignment.TopStart).fillMaxWidth().zIndex(1f).padding(start = 16.dp, end = 16.dp, top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GColors.Background)) {
                    TopRow(
                        user = user, photo = photo, onModes = { SciUi.menu = false; nav.go(modes = true) }, onKhata = { SciUi.menu = false; onKhata() },
                        onHistory = { SciUi.menu = false; onHistory() }, onAccount = { SciUi.menu = false; onAccount() },
                        onScan = { SciUi.menu = false; nav.go(tool = "scan") }, onMeasure = { SciUi.menu = false; nav.go(tool = "measure") }, onHome = { SciUi.menu = false; goHome() },
                    )
                }
                // v0.1.355.2: no close tab; a tap anywhere outside the row (the catcher above) hides it
            }
        }

        labelFor?.let { token ->
            LabelDialog(
                token = token, expression = state.expression, existing = labels[token].orEmpty(),
                onSave = { text -> onLabel(token, text); labelFor = null },
                onDismiss = { labelFor = null },
            )
        }

        removeAsk?.let { id ->
            ConfirmDialog(
                title = t("Not saved yet", "এখনো সেভ করা হয়নি"),
                message = t("You have not saved the main name of this calculation (the save icon at the end of the line). Remove it from the screen anyway? It stays in History.", "এই হিসাবের মূল নাম (লাইনের শেষের সেভ আইকন) এখনো সেভ করা হয়নি। তবুও স্ক্রিন থেকে সরাবেন? এটি হিস্টোরিতে থেকে যাবে।"),
                confirmLabel = t("Remove", "সরান"),
                danger = true,
                onConfirm = { onAction(CalcAction.RemoveLine(id)); removeAsk = null },
                onDismiss = { removeAsk = null },
            )
        }

        labelForLine?.let { (id, token) ->
            LabelDialog(
                token = token, expression = state.lines.firstOrNull { it.id == id }?.expression.orEmpty(), existing = lineLabels[id]?.get(token).orEmpty(),
                onSave = { text -> onLineLabel(id, token, text); labelForLine = null },
                onDismiss = { labelForLine = null },
            )
        }

        // v0.1.240: the note box of a number of the Convert line
        ConvUi.noteFor?.let { i ->
            LabelDialog(
                token = ConvUi.terms().getOrNull(i).orEmpty().trim(), expression = "", existing = ConvUi.notes[i].orEmpty(),
                onSave = { text -> ConvUi.saveNote(i, text) },
                onDismiss = { ConvUi.noteFor = null },
            )
        }

        lineMenu?.let { line ->
            LineMenu(
                line = line, initial = lineNames[line.id].orEmpty(),
                onSaveName = { name -> onNameLine(line.id, name); lineMenu = null; Toast.makeText(context, t("Saved", "সেভ হয়েছে"), Toast.LENGTH_SHORT).show() },
                onKhata = { lineMenu = null; onLineToKhata(line) },
                onDismiss = { lineMenu = null },
            )
        }

        // Fold arrow of the Scientific function panel: outside the block, on the right, in line with the arrow beside the result
        val panelBounds = sciPanelBounds
        // v0.1.364: the fold arrow of the compact Scientific function panel is taken away (it was pressed by mistake)
        if (false && UiSettings.sci && keypadShown && panelBounds != null && !landscape && !SciUi.full) {
            val arrowX = (panelBounds.right - rootOrigin.x).roundToInt() - with(LocalDensity.current) { 15.dp.roundToPx() }
            val arrowY = (panelBounds.top - rootOrigin.y).roundToInt() - with(LocalDensity.current) { 2.dp.roundToPx() }
            Box(
                Modifier.offset { IntOffset(arrowX, arrowY) }.size(width = 40.dp, height = 40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { sciPanelShown = !sciPanelShown },
                contentAlignment = Alignment.Center,
            ) {
                // Panel open: the arrow points down (a press folds it away); folded: it points up
                EdgeDot(WhiteLook.Accent)
            }
        }

        // Page marks of the compact Scientific keypad: a column of dots in the free room right of the block, level with the key rows
        // v0.1.319.1: the expanded keyboard is one page, so it shows no page marks (the count of the small keypad stayed behind)
        if (UiSettings.sci && !SciUi.full && keypadShown && sciPanelShown && panelBounds != null && !landscape && UiSettings.keypadStyle == 0 && sciPageCount > 1) {
            val marksDensity = LocalDensity.current
            val marksX = (panelBounds.right - rootOrigin.x).roundToInt() + with(marksDensity) { 5.dp.roundToPx() }
            val keysMid = with(marksDensity) { (44.5.dp.toPx() + (panelBounds.height - 8.dp.toPx())) / 2f }
            val marksH = with(marksDensity) { (14.dp + 11.dp * (sciPageCount - 1)).toPx() }
            val marksY = (panelBounds.top - rootOrigin.y + keysMid - marksH / 2f).roundToInt()
            // v0.1.387 (sample E109-B2): the light look shows a thin track with a moving part in the soft blue of the equals key
            // v0.1.391: the moving part twice as strong (C7D9FB); v0.1.391.1: the track back to ECEEF1 (only the moving part was asked)
            val marksTotal = 14.dp + 11.dp * (sciPageCount - 1)
            if (WhiteLook.on) Box(
                Modifier.offset { IntOffset(marksX, marksY) }.size(width = 6.dp, height = marksTotal).clip(CircleShape).background(Color(0xFFECEEF1)),
            ) {
                val seg = marksTotal / sciPageCount
                Box(Modifier.offset(y = seg * sciPage.coerceIn(0, sciPageCount - 1)).size(width = 6.dp, height = seg).clip(CircleShape).background(Color(0xFFC7D9FB)))
            } else
            Column(Modifier.offset { IntOffset(marksX, marksY) }, verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                for (i in 0 until sciPageCount) {
                    Box(
                        Modifier.size(width = 6.dp, height = if (i == sciPage) 14.dp else 6.dp).clip(CircleShape)
                            .background(if (i == sciPage) WhiteLook.Accent else GColors.TextSecondary.copy(alpha = 0.5f)),
                    )
                }
            }
        }

        // v0.1.236: the page marks of the twelve small Basic keys are gone (Basic and Convert no longer slide)

        // Tool screens keep the OneMate menu row (More, Khata, history, account) on top; the tool fills the rest
        // v0.1.258: the OneMate menu row and the tool header row stay; the rest of the page moves up as one page
        if (toolOpen != null) Box(Modifier.fillMaxSize().background(GColors.Background)) {
        Column(Modifier.fillMaxSize()) {
            // The camera in full screen hides this row (the way back is on the camera itself)
            // v0.1.279.8.1: zIndex keeps the row above the zoomed page that is drawn after it
            if (!(toolOpen == "measure" && ArFull.on) && !BoardFull.on) Box(Modifier.zIndex(1f).padding(start = 16.dp, end = 16.dp).onSizeChanged { ToolChrome.topPx = it.height }) {
                TopRow(user = user, photo = photo, onModes = { nav.go(modes = true) }, onKhata = { onKhata() }, onHistory = { onHistory() }, onAccount = { onAccount() }, onScan = { nav.go(tool = "scan") }, onMeasure = { nav.go(tool = "measure") }, onHome = goHome)
            }
            PictureHost(Modifier.weight(1f).fillMaxWidth(), toolOpen) {
            // One Back step and one "use this answer" action for every tool page (an answer is typed into the calculator like a number)
            BackHandler { nav.back() }
            val toolId = toolOpen ?: ""
            SideEffect { PageNow.tool = toolId }
            androidx.compose.runtime.DisposableEffect(Unit) { onDispose { PageNow.tool = "" } }
            // v0.1.455: another part of the same tool (a shortcut) starts the page again
            androidx.compose.runtime.key(nav.turn) {
            val useAnswer: (String) -> Unit = { text -> onAction(CalcAction.LogLine(toolId, text)); onAction(CalcAction.Const(text)); nav.home() }

            // Every tool made only of number boxes shares this route; a catalog link such as "agri@5" opens the sixth calculator
            androidx.compose.runtime.key(toolId) {
                val kinds: List<ToolKind>? = remember(if (toolId == "complex") state.angle else 0, UiSettings.shownBangla) { boxKinds(toolId, state.angle) }
                if (kinds != null) {
                    GenericToolScreen(
                        title = boxTitle(toolId), kinds = kinds,
                        initialKind = remember { if (toolId in BOX_PICK) ToolPick.take()?.toIntOrNull() ?: 0 else 0 },
                        help = toolHelp(toolId), onBack = { nav.back() }, onUse = useAnswer, medical = toolId == "med", demoKey = toolId,
                    )
                }
            }

            if (toolOpen == "equation") {
                EquationScreen(
                    onBack = { nav.back() },
                    // An answer is typed into the calculator like a number
                    onUse = useAnswer,
                )
            }

            if (toolOpen == "stats") {
                StatisticsScreen(
                    onBack = { nav.back() },
                    angle = state.angle,
                    onGraph = { nav.go(tool = "graph") },
                    onUse = useAnswer,
                )
            }

            if (toolOpen == "matrix" || toolOpen == "vector") {
                MatrixScreen(
                    vector = toolOpen == "vector", angle = state.angle,
                    onBack = { nav.back() },
                    onUse = useAnswer,
                )
            }

            if (toolOpen == "calculus" || toolOpen == "solve" || toolOpen == "table" || toolOpen == "verify") {
                FunctionScreen(
                    startKind = functionKindOf(toolOpen ?: ""), angle = state.angle, ans = state.ans, memory = state.vars,
                    onBack = { nav.back() },
                    onUse = useAnswer,
                )
            }

            if (toolOpen == "basen") {
                BaseNScreen(
                    onBack = { nav.back() },
                    onUse = useAnswer,
                )
            }

            if (toolOpen == "sheet") {
                SheetScreen(
                    angle = state.angle, ans = state.ans, memory = state.vars,
                    onBack = { nav.back() },
                    onUse = useAnswer,
                )
            }

            if (toolOpen == "qr") {
                QrCodeScreen(
                    answer = state.ans?.let { com.lantechbd.onemate.engine.ToolFmt.clean(it).toPlainString() },
                    onBack = { nav.back() },
                )
            }

            if (toolOpen == "convert") {
                ConvertScreen(
                    onBack = { nav.back() },
                    onUse = useAnswer,
                )
            }

            if (toolOpen == "periodic") {
                PeriodicScreen(onBack = { nav.back() }, onUse = useAnswer)
            }

            if (toolOpen == "formulas" || toolOpen == "physics") {
                FormulaScreen(physics = toolOpen == "physics", initialGroup = remember { ToolPick.take() }, onBack = { nav.back() }, onUse = { text -> onAction(CalcAction.LogLine("formulas", text)); onAction(CalcAction.Const(text)); nav.home() })
            }

            if (toolOpen == "chem") {
                ChemScreen(onBack = { nav.back() }, onUse = useAnswer)
            }

            if (toolOpen == "currency") {
                CurrencyScreen(onBack = { nav.back() }, onUse = useAnswer)
            }

            if (toolOpen == "notebook") {
                NotesScreen(
                    insertText = if (state.expression.isNotBlank() && !state.result.isNullOrBlank()) state.expression + " = " + state.result else state.expression,
                    onCash = { amount, name -> cashStart = CashStart(amount, name); nav.go(tool = "ev_cashbook") },
                    onBack = { nav.back() },
                )
            }

            if (toolOpen == "scan" || toolOpen == "ev_pdf") {
                // v0.1.454: "PDF Maker" opens the paper part of the Scan page
                androidx.compose.runtime.key(toolOpen) {
                    ScanScreen(
                        start = if (toolOpen == "ev_pdf") 0 else -1,
                        onUse = { text ->
                            onAction(CalcAction.LogLine("scan", text))
                            onAction(CalcAction.Const(text))
                            nav.home()
                        },
                        onCash = { c -> cashStart = CashStart(c.amount, c.note, c.day, c.cat, c.picture); nav.go(tool = "ev_cashbook") },
                        onMake = { nav.go(tool = "qr") },
                        onBack = { nav.back() },
                    )
                }
            }

            if (toolOpen == "measure") {
                MeasureScreen(
                    onBack = { nav.back() },
                    onUse = { text ->
                        onAction(CalcAction.LogLine("measure", text))
                        onAction(CalcAction.Const(text))
                        nav.home()
                    },
                )
            }

            if (toolOpen == "manual") {
                ManualScreen(onBack = { nav.back() })
            }

            if (toolOpen == "graph") {
                GraphScreen(
                    angle = state.angle, ans = state.ans, memory = state.vars,
                    onBack = { nav.back() },
                    onUse = useAnswer,
                )
            }

            if (toolOpen == "cas") {
                CasScreen(
                    angle = state.angle, ans = state.ans, memory = state.vars,
                    onBack = { nav.back() },
                    onUse = useAnswer,
                )
            }

            if (toolOpen == "program") {
                ProgramScreen(angle = state.angle, ans = state.ans, onBack = { nav.back() })
            }

            if (toolOpen == "funcs") {
                FunctionsScreen(angle = state.angle, ans = state.ans, memory = state.vars, onBack = { nav.back() })
            }

            if (toolOpen == "oled") {
                OledScreen(onBack = { nav.back() }, help = toolHelp("oled"))
            }
            if (toolOpen == "algoanim") {
                AlgoScreen(onBack = { nav.back() }, help = toolHelp("algoanim"))
            }
            if (toolOpen == "cnchome") {
                // v0.1.298: the CNC page (a place holder until its content is made)
                CncHomeScreen(onBack = { nav.back() }, onPage = goPage)
            }
            if (toolOpen == "elechome") {
                // v0.1.287: the Electrical page (live circuit, house load); its tiles open calculators by their catalog link
                ElectricalHomeScreen(
                    onBack = { nav.back() },
                    onTool = { target ->
                        ModeUse.note(context, "t:" + UsageRank.toolKey(target))
                        nav.openTool(target)
                    },
                    onAll = { CatalogMemory.fresh("elec"); nav.go(tool = CATALOG_TOOL + "elec") },
                    onPage = goPage,
                )
            }
            if (toolOpen == "elcnboard") {
                // v0.1.288: the Electronics board (parts, wires, live state)
                ElectronicsBoardScreen(
                    onBack = { nav.back() },
                    onTool = { target ->
                        ModeUse.note(context, "t:" + UsageRank.toolKey(target))
                        nav.openTool(target)
                    },
                    onAll = { CatalogMemory.fresh("elcn"); nav.go(tool = CATALOG_TOOL + "elcn") },
                    onPage = goPage,
                )
            }
            if (toolOpen == "netlab") {
                NetLabScreen(onBack = { nav.back() }, help = toolHelp("netlab"))
            }
            if (toolOpen == "devinfo") {
                DeviceInfoScreen(onBack = { nav.back() }, help = toolHelp("devinfo"))
            }
            if (toolOpen == "flashquiz") {
                FlashQuizScreen(onBack = { nav.back() }, help = toolHelp("flashquiz"))
            }
            if (toolOpen == "tapcount") {
                TapCountScreen(onBack = { nav.back() }, help = toolHelp("tapcount"))
            }

            // v0.1.450: the pages of the new Everyday tools
            if (toolOpen?.startsWith("ev_") == true) {
                // v0.1.451: Calendar, Bangla, Hijri and Holidays are one page with its own tools
                if (toolOpen in CALENDAR_KEYS) CalendarScreen(
                    start = toolOpen, onBack = { nav.back() },
                    onTool = { target ->
                        ModeUse.note(context, "t:" + UsageRank.toolKey(target))
                        nav.openTool(target)
                    },
                ) else if (toolOpen in ISLAM_KEYS) androidx.compose.runtime.key(toolOpen) { IslamScreen(start = toolOpen, onBack = { nav.back() }) }
                else if (toolOpen == "ev_cashbook") CashScreen(start = cashStart, onStarted = { cashStart = null }, onBack = { cashStart = null; nav.back() })
                // v0.1.454: Clock holds Alarm, Timer and Stopwatch; Weather, Emergency, Torch and QR scan have their own pages
                else if (toolOpen in CLOCK_KEYS) androidx.compose.runtime.key(toolOpen) { ClockScreen(start = toolOpen, onBack = { nav.back() }) }
                else if (toolOpen == "ev_weather") WeatherScreen(onBack = { nav.back() })
                else if (toolOpen == "ev_emergency") EmergencyScreen(onTorch = { torchStart = "sos"; nav.go(tool = "ev_torch") }, onBack = { nav.back() })
                else if (toolOpen == "ev_torch") TorchScreen(start = torchStart, onBack = { torchStart = ""; nav.back() })
                else if (toolOpen == "ev_qrscan") QrScanScreen(onMake = { nav.go(tool = "qr") }, onBack = { nav.back() })
                else if (toolOpen == "ev_donate") DonateScreen(onBack = { nav.back() })
                else if (toolOpen != "ev_pdf") EverydayToolScreen(key = toolOpen, onBack = { nav.back() })
            }

            if (toolOpen == "progtext") {
                TextToolScreen(
                    title = toolPageName("progtext"), kinds = remember { programmerTextKinds() },
                    initialKind = remember { ToolPick.take()?.toIntOrNull() ?: 0 },
                    help = toolHelp("progtext"), onBack = { nav.back() },
                )
            }

            if (toolOpen?.startsWith(CATALOG_TOOL) == true) {
                val page = toolOpen.removePrefix(CATALOG_TOOL)
                // Every catalog page keeps its own tab, search and place in the list
                androidx.compose.runtime.key(page) {
                    CatalogScreen(
                        path = page, onBack = { nav.back() }, onPage = { next -> nav.go(tool = CATALOG_TOOL + next) },
                        onTool = { target ->
                            // "eng@3" opens a tool on its fourth kind
                            ModeUse.note(context, "t:" + UsageRank.toolKey(target))
                            nav.openTool(target)
                        },
                        onSoon = comingSoon,
                    )
                }
            }

            if (toolOpen == "calc" || toolOpen == "solvex") {
                MainToolScreen(solve = toolOpen == "solvex", state = state, onAction = onAction, onBack = { nav.back() })
            }

            }
            }
                }
        }

        // The More sheet is drawn over a tool that stays open under it, so the tool is still there when Back returns to it
        if (showModes) {
            BackHandler { nav.back() }
            ModeSheet(
                // Close button: one step back; after a choice the sheet is already closed, so nothing more happens
                onDismiss = { if (nav.modes) nav.back() }, onUnavailable = comingSoon,
                initialState = nav.sheet, onState = { nav.updateSheet(it) },
                // The same menu row as on the other pages; More leads back to where the sheet was opened from
                topBar = { part ->
                    TopRow(
                        part = part,
                        user = user, photo = photo, onModes = { nav.back() }, onKhata = { onKhata() }, onHistory = { onHistory() }, onAccount = { onAccount() },
                        onScan = { onLeaveMode(); nav.go(tool = "scan") }, onMeasure = { onLeaveMode(); nav.go(tool = "measure") }, onHome = goHome,
                    )
                },
                onSelect = openPick,
            )
        }

        if (showMemory) {
            BackHandler { showMemory = false }
            MemorySheet(
                state = state,
                onAction = onAction,
                onDismiss = { showMemory = false },
            )
        }
    }
}

/** Height of the four main key rows at the standard size (4 x 64dp); the keys grow from this. */
private const val KeypadRowsDp = 256f

/**
 * Largest key scale: the keys may take 3/4 of the empty space above the result at the standard size
 * (1/4 stays free so the history above remains visible).
 */
private fun maxKeyScale(displayHDp: Float, scale: Float): Float {
    val spaceAtDefault = displayHDp + KeypadRowsDp * (scale - UiSettings.DEFAULT_KEY_SCALE)
    return (UiSettings.DEFAULT_KEY_SCALE + spaceAtDefault * 0.75f / KeypadRowsDp).coerceIn(UiSettings.DEFAULT_KEY_SCALE, 2.4f)
}

/** Label size factor: labels grow with the keys but stop growing at 1.5 so they stay inside the key. */
internal fun labelScale(): Float = UiSettings.keyScale.coerceAtMost(1.5f)

/**
 * v0.1.369: thin dashed grey line of the expanded Scientific keyboard (simple light look). It runs from the left edge of the first
 * key to the right edge of the last key of a row, a little outside the display column.
 */
@Composable
private fun ExpandDashLine(modifier: Modifier) {
    // The line is drawn on the top edge of this box, so it also shows inside a parent that has no height
    androidx.compose.foundation.Canvas(modifier.fillMaxWidth().height(0.6.dp)) {
        val y = 0.3.dp.toPx()
        drawLine(
            WhiteLook.ExpandLine, Offset(-1.5.dp.toPx(), y), Offset(size.width + 0.5.dp.toPx(), y), strokeWidth = 0.6.dp.toPx(),
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.5.dp.toPx(), 4.5.dp.toPx())),
        )
    }
}

/**
 * v0.1.375 (sample E50 A): the icons of the top row in the simple light look: one size and one thin line for all of them,
 * with rounded corners. The other looks keep their sizes.
 */
internal object HeaderIcons {
    val Camera = listOf("M4 9a2 2 0 0 1 2-2h1.5l1.5-2h6l1.5 2H18a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z", "M12 9.5a3.5 3.5 0 1 0 0.01 0")
    val Crop = listOf("M6 2.5v13.5a2 2 0 0 0 2 2h13.5", "M18 21.5V8a2 2 0 0 0-2-2H2.5")
    val History = listOf("M3.5 12a8.5 8.5 0 1 0 2.5-6", "M3.5 4v4.5H8", "M12 7.5V12l3 2")
}

/** v0.1.375: size and line of a top-row icon: 18 dp and a thin line in the simple light look, the given values elsewhere. */
// v0.1.379: one size bigger in the simple light look (sample E64)
internal fun hdSize(normal: Dp): Dp = if (WhiteLook.on) 21.dp else normal
internal fun hdLine(normal: Float): Float = if (WhiteLook.on) 1.6f else normal

/** Top row of the calculator. It starts at the very top of the content area, right under the status bar. */
@Composable
private fun TopRow(
    user: AuthUser?, photo: String, onModes: () -> Unit, onKhata: () -> Unit, onHistory: () -> Unit, onAccount: () -> Unit, onScan: () -> Unit, onMeasure: () -> Unit, onHome: () -> Unit,
    // 0 = the whole row; 1 = only the name and the Account button, 2 = only the tools (the More page of the new looks draws them apart)
    part: Int = 0,
    showSwap: Boolean = false, onSwap: () -> Unit = {},
    // Sideways screens: width of the right-hand column for a given row width
    rightColumn: (Dp) -> Dp = { it / 2 },
) {
    val rotateContext = LocalContext.current
    // One top row: the OneMate name, More, and one chip (Khata, camera, ruler, rotate, page capture, History, Account, and the page
    // gear when the user added it).
    // The widths of the name and of More are worked out exactly as before the capture part was added (the old layout also had a
    // separate 40 dp Account box), so More stays on the same spot; the chip takes all the room that is left.
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    // The sideways top row is lower than the upright one, so the keys get the room
    val chipH = if (land) 32.dp else ChipHeight
    // v0.1.279.8: while the app is zoomed, this row stays still and at its own size (only the page below zooms)
    BoxWithConstraints(Modifier.fillMaxWidth().zIndex(1f).fixedInZoom()) {
        val gap = 6.25.dp
        val unit = (maxWidth - gap * 3 - chipH) / 5.65f
        val rowW = maxWidth
        val nameLabel: @Composable (Modifier) -> Unit = { m ->
            // Tap on the name: straight to the Basic calculator from any page
            Box(
                m.height(chipH).clip(RoundedCornerShape(10.dp)).clickable(onClick = onHome).padding(start = 2.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicText(
                    androidx.compose.ui.text.buildAnnotatedString {
                        withStyle(androidx.compose.ui.text.SpanStyle(color = GColors.TextPrimary)) { append("One") }
                        withStyle(androidx.compose.ui.text.SpanStyle(color = WhiteLook.Accent)) { append("Mate") }
                    },
                    maxLines = 1,
                    // The name keeps its size when a page has larger or smaller text
                    style = TextStyle(fontSize = ((if (WhiteLook.on) 25.3f else 22f) / UiSettings.textFactor).sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, letterSpacing = (-0.4).sp),
                )
            }
        }
        // The auto-rotate icon with its hint pulse (shared by the old chip and the light pill)
        val rotateFace: @Composable () -> Unit = {
                    val on = UiSettings.autoRotate
                    // Hint: the icon swells once now and then
                    val pulse = remember { androidx.compose.animation.core.Animatable(0f) }
                    LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(6000L)
                        while (true) {
                            // One blink at a time. Never used: again every 3 minutes. Used: it rests, then blinks once every 90 minutes
                            val used = UiSettings.rotateTaps > 0
                            val rest = if (used) UiSettings.rotateLastTap + HINT_REST_MS - System.currentTimeMillis() else 0L
                            if (rest > 0L) { kotlinx.coroutines.delay(rest + 1000L); continue }
                            pulse.animateTo(1f, androidx.compose.animation.core.tween(450))
                            pulse.animateTo(0f, androidx.compose.animation.core.tween(450))
                            kotlinx.coroutines.delay(if (used) HINT_REST_MS else 180_000L)
                        }
                    }
                    Box(Modifier.size(34.dp).drawBehind {
                        if (pulse.value > 0f) drawCircle(WhiteLook.Accent.copy(alpha = 0.35f * (1f - pulse.value * 0.4f)), radius = size.minDimension / 2f * (0.6f + 0.4f * pulse.value))
                    }, contentAlignment = Alignment.Center) {
                        SvgIcon(RotateIconPaths, hdSize(22.dp), if (on) WhiteLook.Accent else GColors.TextSecondary, hdLine(1.8f))
                        if (!on) SvgIcon(listOf("M4 4l16 16"), hdSize(22.dp), GColors.Give, hdLine(2.2f))
                    }
        }
        val iconChip: @Composable (Modifier) -> Unit = { m ->
        // One chip, seven parts (eight with the page gear) with thin lines between them
        TopChip(
            if (part == 2) m else m.height(chipH), null,
            shape = if (part == 2) RoundedCornerShape(26.dp) else RoundedCornerShape(12.dp),
            // v0.1.362: the simple light look has no box behind the icons and no lines between them (sample H1.5)
            bg = if (part == 2) HomeStyles.cardBg() else if (WhiteLook.on) Color.Transparent else GColors.Surface,
            edge = if (part == 2) HomeStyles.edge() else null,
            height = if (part == 2) 52.dp else ChipHeight,
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                val line = if (WhiteLook.on) Color.Transparent else GColors.TextSecondary.copy(alpha = 0.45f)
                Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onKhata), contentAlignment = Alignment.Center) { SvgIcon(Icons.LedgerFlat, hdSize(22.dp), GColors.TextPrimary, hdLine(1.8f)) }
                Box(Modifier.width(1.dp).height(24.dp).background(line))
                Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onScan), contentAlignment = Alignment.Center) { SvgIcon(if (WhiteLook.on) HeaderIcons.Camera else Icons.Camera, hdSize(19.dp), GColors.TextPrimary, hdLine(1.7f)) }
                Box(Modifier.width(1.dp).height(24.dp).background(line))
                if (Features.measure) {
                    Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onMeasure), contentAlignment = Alignment.Center) { SvgIcon(Icons.Ruler, hdSize(19.dp), GColors.TextPrimary, hdLine(1.7f)) }
                    Box(Modifier.width(1.dp).height(24.dp).background(line))
                }
                // Auto-rotate switch (left of the page capture): Amber like "Mate" in the logo while the calculator turns with the phone, grey with a slash when it is switched off
                Box(Modifier.weight(1f).fillMaxHeight().clickable { UiSettings.noteRotateUsed(rotateContext); UiSettings.setAutoRotate(rotateContext, !UiSettings.autoRotate) }, contentAlignment = Alignment.Center) {
                    rotateFace()
                }
                Box(Modifier.width(1.dp).height(24.dp).background(line))
                // Page capture: takes a picture of the screen and opens the crop screen
                SnapSlot(Modifier.weight(1f).fillMaxHeight())
                Box(Modifier.width(1.dp).height(24.dp).background(line))
                // The settings of the page now shown (only when the user added this gear in Settings); Amber while that page
                // has settings of its own
                if (UiSettings.pageGear) {
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clickable {
                            if (UiSettings.allSettingsOpen) {
                                Toast.makeText(rotateContext, t("These are the settings of all pages. Go back to a page to change only that page.", "এগুলো সব পাতার সেটিং। শুধু একটি পাতা বদলাতে সেই পাতায় ফিরে যান।"), Toast.LENGTH_LONG).show()
                            } else UiSettings.pageSheet = UiSettings.pageId
                        },
                        contentAlignment = Alignment.Center,
                    ) { SvgIcon(Icons.Gear, hdSize(19.dp), if (UiSettings.here.isEmpty) GColors.TextPrimary else WhiteLook.Accent, hdLine(1.8f)) }
                    Box(Modifier.width(1.dp).height(24.dp).background(line))
                }
                Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onHistory), contentAlignment = Alignment.Center) { SvgIcon(if (WhiteLook.on) HeaderIcons.History else Icons.History, hdSize(20.dp), GColors.TextPrimary, hdLine(1.8f)) }
                if (part != 2) {
                Box(Modifier.width(1.dp).height(24.dp).background(line))
                // Account: the picture of a signed-in user, or a person icon
                val accountOpen = UiSettings.nav?.screen == Screen.Account
                Box(
                    Modifier.weight(1f).fillMaxHeight().padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (accountOpen) accentTint(0.22f) else Color.Transparent)
                        .clickable(onClick = onAccount),
                    contentAlignment = Alignment.Center,
                ) {
                    if (user != null) {
                        val initial = (user.name.firstOrNull() ?: user.email.firstOrNull() ?: 'G').uppercaseChar().toString()
                        // v0.1.369: simple light look: a smaller picture, as tall as the tallest icon of the row
                        PhotoAvatar(photo, initial, if (WhiteLook.on) 20 else 26)
                    } else SvgIcon(Icons.User, hdSize(19.dp), GColors.TextPrimary, hdLine(1.8f))
                }
                }
            }
        }
        }
        // v0.1.379: simple light look, upright (samples E64, E65, E69, E71): the grid key beside the name, all other icons in one
        // white pill in the order history, Khata, camera, (ruler), rotate, page capture, (page gear), account
        val lightPill: @Composable (Modifier) -> Unit = { m ->
            val split = Color(0xFFD6D9DE)
            val divider: @Composable () -> Unit = { Box(Modifier.width(1.dp).height(14.dp).background(split)) }
            Row(m.height(26.dp).clip(RoundedCornerShape(13.dp)).background(WhiteLook.Num), verticalAlignment = Alignment.CenterVertically) {
                // v0.1.394 (sample E125): History first, then Khata and camera
                Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onHistory), contentAlignment = Alignment.Center) { SvgIcon(HeaderIcons.History, hdSize(20.dp), GColors.TextPrimary, hdLine(1.8f)) }
                divider()
                Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onKhata), contentAlignment = Alignment.Center) { SvgIcon(Icons.LedgerFlat, hdSize(22.dp), GColors.TextPrimary, hdLine(1.8f)) }
                divider()
                Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onScan), contentAlignment = Alignment.Center) { SvgIcon(HeaderIcons.Camera, hdSize(19.dp), GColors.TextPrimary, hdLine(1.7f)) }
                divider()
                if (Features.measure) {
                    Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onMeasure), contentAlignment = Alignment.Center) { SvgIcon(Icons.Ruler, hdSize(19.dp), GColors.TextPrimary, hdLine(1.7f)) }
                    divider()
                }
                Box(Modifier.weight(1f).fillMaxHeight().clickable { UiSettings.noteRotateUsed(rotateContext); UiSettings.setAutoRotate(rotateContext, !UiSettings.autoRotate) }, contentAlignment = Alignment.Center) { rotateFace() }
                divider()
                SnapSlot(Modifier.weight(1f).fillMaxHeight())
                divider()
                if (UiSettings.pageGear) {
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clickable {
                            if (UiSettings.allSettingsOpen) {
                                Toast.makeText(rotateContext, t("These are the settings of all pages. Go back to a page to change only that page.", "এগুলো সব পাতার সেটিং। শুধু একটি পাতা বদলাতে সেই পাতায় ফিরে যান।"), Toast.LENGTH_LONG).show()
                            } else UiSettings.pageSheet = UiSettings.pageId
                        },
                        contentAlignment = Alignment.Center,
                    ) { SvgIcon(Icons.Gear, hdSize(19.dp), if (UiSettings.here.isEmpty) GColors.TextPrimary else WhiteLook.Accent, hdLine(1.8f)) }
                    divider()
                }
                val accountOpen = UiSettings.nav?.screen == Screen.Account
                Box(
                    Modifier.weight(1f).fillMaxHeight().clickable(onClick = onAccount),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(25.dp).clip(CircleShape).background(if (accountOpen) accentTint(0.22f) else Color.Transparent), contentAlignment = Alignment.Center) {
                        if (user != null) {
                            val initial = (user.name.firstOrNull() ?: user.email.firstOrNull() ?: 'G').uppercaseChar().toString()
                            PhotoAvatar(photo, initial, 21)
                        } else SvgIcon(Icons.User, hdSize(19.dp), GColors.TextPrimary, hdLine(1.8f))
                    }
                }
            }
        }
        // Sideways screens: one button swaps the display side and the key side
        val swapButton: @Composable () -> Unit = {
            Box(
                // v0.1.421 (sample L1): soft blue box with blue arrows in the simple light look
                Modifier.size(chipH).softShadow(RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).background(if (WhiteLook.on) WhiteLook.EqSoft else Color(0xFF2C1E3C)).clickable(onClick = onSwap),
                contentAlignment = Alignment.Center,
            ) { SvgIcon(listOf("M5 9h14l-4-4M19 15H5l4 4"), 22.dp, if (WhiteLook.on) WhiteLook.BlueDeep else Color(0xFFD6B4F0), 2f) }
        }
        if (land) {
            // More, the icons and the swap button stand exactly over the right-hand column of the keyboard
            val side = 5.dp
            val column = rightColumn(rowW).coerceAtMost(rowW)
            val swapW = if (showSwap) chipH + side else 0.dp
            val chipW = minOf(rowW * 0.333f, column - swapW - side - 62.dp).coerceAtLeast(if (UiSettings.pageGear) 184.dp else 160.dp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                nameLabel(Modifier.width(120.dp))
                Spacer(Modifier.weight(1f))
                Row(Modifier.width(column), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(side)) {
                    MorePill(Modifier.weight(1f), chipH, onModes, (12f / UiSettings.textFactor).sp, RoundedCornerShape(9.dp))
                    iconChip(Modifier.width(chipW))
                    if (showSwap) swapButton()
                }
            }
        } else {
            if (part == 1) {
                // The name on the left and a round Account button on the right
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    nameLabel(Modifier.weight(1f))
                    // v0.1.381 (sample E84): the light look shows the bare round picture, without the white ring
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(if (WhiteLook.on) Color.Transparent else HomeStyles.cardBg()).clickable(onClick = onAccount),
                        // v0.1.392 (sample E118-A): one size smaller in the light look (36 to 31 dp), kept at the right edge
                        contentAlignment = if (WhiteLook.on) Alignment.CenterEnd else Alignment.Center,
                    ) {
                        if (user != null) {
                            val initial = (user.name.firstOrNull() ?: user.email.firstOrNull() ?: 'G').uppercaseChar().toString()
                            PhotoAvatar(photo, initial, if (WhiteLook.on) 31 else 34)
                        } else SvgIcon(Icons.User, 22.dp, GColors.TextPrimary, 1.8f)
                    }
                }
            } else if (part == 2) {
                iconChip(Modifier.fillMaxWidth())
            } else if (WhiteLook.on) {
                // v0.1.379: name, grid key, free room, the white icon pill (it narrows on small phones)
                val items = 6 + (if (Features.measure) 1 else 0) + (if (UiSettings.pageGear) 1 else 0)
                val pillW = minOf(32.5.dp * items, (rowW - 170.dp).coerceAtLeast(120.dp))
                Row(Modifier.fillMaxWidth().height(chipH), verticalAlignment = Alignment.CenterVertically) {
                    nameLabel(Modifier)
                    // v0.1.426: the menu key beside the name is switched off (Features.headerHomeKey)
                    if (Features.headerHomeKey) {
                        Spacer(Modifier.width(10.dp))
                        MoreSlot(Modifier.size(minOf(36.dp, chipH)), onClick = onModes)
                    }
                    Spacer(Modifier.weight(1f))
                    lightPill(Modifier.width(pillW))
                }
            } else Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                // The name stays on the left; the icon strip keeps the width it had before, and More sits right beside it
                // (6 dp gap), so the free room is left between the name and More
                val nameW = unit * 1.9f + 4.dp
                val stripW = (rowW - nameW - 36.dp - gap * 2).coerceAtLeast(0.dp)
                nameLabel(Modifier.width(nameW))
                Spacer(Modifier.weight(1f))
                MoreSlot(Modifier.align(Alignment.CenterVertically).padding(end = 6.dp).size(minOf(34.dp, chipH)), onClick = onModes)
                iconChip(Modifier.width(stripW))
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CalcPreview() {
    val entries = listOf(CheckEntry("125", "125"), CheckEntry("+ 80", "205"), CheckEntry("+ 45", "250"), CheckEntry("− 30", "220"))
    CalcContent(
        state = CalcState(
            expression = "125+80+45−30", cursor = 12, result = "220", resultValue = BigDecimal(220),
            lines = listOf(com.lantechbd.onemate.calc.HistoryLine(1, "880 − 45", "835")),
            memory = BigDecimal(120), check = CheckState(entries),
        ),
        onAction = {},
    )
}


/** Bottom-centre card for one calculator line: give it a name and save it, or add it to the khata. */
@Composable
private fun LineMenu(line: HistoryLine, initial: String, onSaveName: (String) -> Unit, onKhata: () -> Unit, onDismiss: () -> Unit) {
    val noRipple = remember { MutableInteractionSource() }
    // The whole old text is selected when the box opens, so typing replaces it
    var field by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(initial, androidx.compose.ui.text.TextRange(0, initial.length))) }
    val name = field.text
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier.fillMaxSize().imePadding().background(Color.Black.copy(alpha = 0.62f))
            .clickable(interactionSource = noRipple, indication = null, onClick = onDismiss).mouseRoom(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(if (initial.isNotEmpty()) t("Rename this calculation", "হিসাবটির নাম বদলান") else t("Save this calculation", "এই হিসাবটি সেভ করুন"), style = TextStyle(color = GColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            BasicText("${line.expression} = ${line.result}", maxLines = 2, style = TextStyle(color = GColors.Amber, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = MonoFamily))
            androidx.compose.foundation.text.BasicTextField(
                value = field, onValueChange = { v -> field = if (v.text.length > com.lantechbd.onemate.data.NAME_MAX) v.copy(text = v.text.take(com.lantechbd.onemate.data.NAME_MAX)) else v }, singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onSaveName(field.text) }),
                textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontFamily = InterFamily),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(GColors.Amber),
                modifier = Modifier.focusRequester(focus).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(horizontal = 16.dp),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        if (name.isEmpty()) BasicText(t("Name, e.g. whose account", "নাম, যেমন কার হিসাব"), style = TextStyle(color = GColors.TextSecondary, fontSize = 15.sp, fontFamily = InterFamily))
                        inner()
                    }
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onKhata),
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Add to khata", "খাতায় যোগ"), style = TextStyle(color = GColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily)) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(AccentFill).clickable { onSaveName(name) },
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Save name", "নাম সেভ"), style = TextStyle(color = AccentInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)) }
            }
        }
    }
}

/** Cuts a plain decimal result to at most 3 digits after the point (rounded, trailing zeros dropped). Other texts stay as they are. */
internal fun shortDecimals(s: String): String {
    if (!Regex("^-?[0-9]+\\.[0-9]{4,}$").matches(s)) return s
    return BigDecimal(s).setScale(3, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}
