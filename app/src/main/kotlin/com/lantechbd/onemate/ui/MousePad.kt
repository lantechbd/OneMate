package com.lantechbd.onemate.ui

import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.inputmethod.InputMethodManager
import android.widget.Magnifier
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lantechbd.onemate.calc.NumSpan
import com.lantechbd.onemate.calc.numberSpans
import com.lantechbd.onemate.engine.MenuLayout
import com.lantechbd.onemate.engine.ModKey
import com.lantechbd.onemate.engine.Modifiers
import com.lantechbd.onemate.engine.MouseTuning
import com.lantechbd.onemate.engine.MouseWheel
import com.lantechbd.onemate.engine.PadArrow
import com.lantechbd.onemate.engine.PadDim
import com.lantechbd.onemate.engine.PadForm
import com.lantechbd.onemate.engine.PadKind
import com.lantechbd.onemate.engine.PadOptions
import com.lantechbd.onemate.engine.PadRect
import com.lantechbd.onemate.engine.PadSheet
import com.lantechbd.onemate.engine.PadSheets
import com.lantechbd.onemate.engine.PadSize
import com.lantechbd.onemate.engine.PadSnap
import com.lantechbd.onemate.engine.TextKeys
import com.lantechbd.onemate.engine.WheelSpeed
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sign

// ---------------------------------------------------------------------------------------------
// Shared state: the calculator texts tell the mouse where they are and what can be done with them
// ---------------------------------------------------------------------------------------------

/** One written text of the calculator that the mouse can click, select, copy and edit. */
internal class MouseText {
    var coords: LayoutCoordinates? = null
    var layout: TextLayoutResult? = null
    var text: String = ""
    /** A single left click at a text offset. */
    var click: (Int) -> Unit = {}
    /** True when a single click must wait until it is clear that no double click follows. */
    var slowClick = false
    /** Removes the characters [start, end); null when the text cannot be edited. */
    var cut: ((Int, Int) -> Unit)? = null
    /** Replaces [start, end) (or inserts at start when empty) with the pasted text; null when pasting does not apply. */
    var paste: ((Int, Int, String) -> Unit)? = null
    var rename: (() -> Unit)? = null
    var tag: ((NumSpan) -> Unit)? = null
    /** The caret the pad's arrow keys move; null when this text has none. */
    var keys: TextCursor? = null
    /** Set for the calculation of a finished line: the arrow keys can choose it and [enter] loads it. */
    var lineId: Long? = null
    var enter: (() -> Unit)? = null
    /** True when a local point lies on a small icon drawn over the text (the icon then gets a normal tap). */
    var onIcon: (Offset) -> Boolean = { false }

    /** Called after every composition with the text now shown; an old selection is dropped when the text changed. */
    fun shows(value: String) {
        if (value != text) forget()
        text = value
    }

    /** Drops what is selected or picked on this text. */
    fun forget() {
        if (MouseUi.selection?.target === this) MouseUi.selection = null
        if (MouseUi.picked.any { it.target === this }) MouseUi.picked.removeAll { it.target === this }
    }

    fun hit(root: Offset): Boolean {
        val c = coords ?: return false
        if (!c.isAttached || layout == null || text.isEmpty()) return false
        if (!c.boundsInRoot().contains(root)) return false
        return !onIcon(root - c.positionInRoot())
    }

    fun offsetAt(root: Offset): Int {
        val c = coords ?: return 0
        val l = layout ?: return 0
        if (!c.isAttached) return 0
        return l.getOffsetForPosition(root - c.positionInRoot()).coerceIn(0, text.length)
    }
}

internal data class MouseSel(val target: MouseText, val start: Int, val end: Int)

/** What the calculator page lends to the keys and the menu of the mouse. */
internal class MouseCalc(
    val equals: () -> Unit,
    val undo: () -> Unit,
    val redo: () -> Unit,
    val clearAll: () -> Unit,
    /** The big result now shown, or null when there is nothing worth copying. */
    val result: String?,
    /** Carries a finished line (the given one, or the newest) to the Khata; null when there is none. */
    val toKhata: ((Long?) -> Unit)?,
)

/** A page the right-click menu can open. */
internal class MouseShortcut(val label: String, val icon: List<String>, val open: () -> Unit)

/**
 * v0.1.413.1: a page that scrolls, as the wheel sees it: its scroll state, the view it is drawn in and its place in the
 * window. The wheel scrolls it directly, so a slider, a graph or a block under the pointer can no longer stop the scroll.
 */
internal class WheelScroller(val state: androidx.compose.foundation.ScrollState, val view: android.view.View) {
    var rect: androidx.compose.ui.geometry.Rect = androidx.compose.ui.geometry.Rect.Zero
}

internal object MouseUi {
    /** v0.1.413.1: the scrolling pages on the screen now (see [WheelScroller]). */
    val scrollers = mutableListOf<WheelScroller>()
    private var wanted by mutableStateOf(false)
    /** True while the mouse is wanted on the screen. A mouse taken out again stands at the bottom, in the middle. */
    var on: Boolean
        get() = wanted
        set(value) {
            if (value && !wanted) { UiSettings.padX = 50f; UiSettings.padY = 100f }
            wanted = value
        }
    /** Calculator texts that are composed now. */
    val texts = mutableListOf<MouseText>()
    var selection by mutableStateOf<MouseSel?>(null)
    /** Where a Shift selection started (a text offset of the selected text). */
    var anchor = 0
    /** Numbers picked one by one with Ctrl + click. */
    val picked = mutableStateListOf<MouseSel>()
    /** Shift, Ctrl and Alt of the pad; [modTick] counts their changes so the pad is drawn again. */
    val mods = Modifiers()
    var modTick by mutableStateOf(0)
    /** Pages that take the pad's keys themselves, see [MouseKeyHandler]. */
    val keyTargets = mutableListOf<MouseKeyTarget>()
    var calc: MouseCalc? = null
    var shortcuts: List<MouseShortcut> = emptyList()
    var openMouseSettings: (() -> Unit)? = null
    /** Asks the account page to open Settings, and Settings to show the Mouse card. */
    var settingsAsked by mutableStateOf(false)
    var mouseCardAsked by mutableStateOf(false)
    /** Scrolls the calculator's finished lines so that the given top and bottom (root pixels) are in view. */
    var reveal: ((Float, Float) -> Unit)? = null
    /** The grabbable place found by the last click, see [mouseGrab]. */
    var grabProbed: GrabArea? = null
    /** True while the calculator page is the visible page. */
    var calcPage = true
    /** True while no sheet, dialog or tool covers the calculator display. */
    var contentFree = true
    /** Types a pasted text into the calculator. */
    var paste: ((String) -> Unit)? = null

    /** One mouse layer for the app and one inside every open dialog; only the newest one draws the mouse. */
    val layers = mutableStateListOf<Any>()
    /** Place of the pointer (pixels), shared by all layers so the mouse stays put when a dialog opens. */
    var tip by mutableStateOf(Offset.Unspecified)
    /** Screen width the pointer's place belongs to: it starts again after the phone is turned. */
    var width = 0
    /** The pad is folded into a bubble. */
    var folded by mutableStateOf(false)
    /** The pad hides at an edge: -1 left, 1 right, 0 not hidden. */
    var tucked by mutableStateOf(0)
    /** A large pad stands where the phone keyboard was. */
    var dock by mutableStateOf(false)
    /** While typing, the slim bar or the bubble has been opened into a fuller pad. */
    var typingOpen by mutableStateOf(false)
    var drawerOpen by mutableStateOf(false)
    /** Height (dp) of the phone keyboard when it was last seen. */
    var keyboardDp = 0f
    /** Free room (dp) a text box must leave under itself so the pad does not cover it, see [mouseRoom]. */
    var room by mutableStateOf(0f)

    /** The pad comes out in its ordinary state the next time. */
    fun resetPad() {
        folded = false
        tucked = 0
        dock = false
        typingOpen = false
        drawerOpen = false
        room = 0f
    }
    /** True while the wheel (or two fingers) scrolls: pull-to-refresh then stays still, as with a computer mouse. */
    var wheeling = false
    /** Set while the wheel's first touch is sent, so the place under the pointer can report itself in [probed]. */
    var probing = false
    var probed: WheelArea? = null
    /** Small floating boxes (their own windows) that the pointer can click. */
    val popups = mutableListOf<MousePopup>()
}

/** A place where the wheel does something special: scroll sideways, or call [onWheel] (zoom a graph, turn a key page). */
internal class WheelArea {
    var sideways = false
    var onWheel: ((Float, Offset) -> Unit)? = null
    /** Where the pointer was when the wheel started, as a share (0..1) of the place's width and height. */
    var at = Offset(0.5f, 0.5f)
}

/** A floating box with its own window: its view receives the click, a click elsewhere calls [dismiss]. */
internal class MousePopup(val view: View, val dismiss: () -> Unit)

/** A handle for one calculator text; it is listed while the text is composed. */
@Composable
internal fun rememberMouseText(): MouseText {
    val handle = remember { MouseText() }
    DisposableEffect(handle) {
        MouseUi.texts.add(handle)
        onDispose {
            MouseUi.texts.remove(handle)
            handle.forget()
        }
    }
    return handle
}

/** Put on the text itself (after its padding): remembers the place and paints the mouse selection. */
internal fun Modifier.mouseText(handle: MouseText): Modifier = this
    .onGloballyPositioned { handle.coords = it }
    .drawWithContent {
        drawContent()
        val l = handle.layout ?: return@drawWithContent
        fun paint(s: MouseSel) {
            if (s.target === handle && s.start >= 0 && s.end > s.start && s.end <= l.layoutInput.text.length) {
                drawPath(l.getPathForRange(s.start, s.end), Color(0xFFFFB020).copy(alpha = 0.38f))
            }
        }
        MouseUi.selection?.let { paint(it) }
        MouseUi.picked.forEach { paint(it) }
    }

// ---------------------------------------------------------------------------------------------
// Synthetic touches sent to the screen under the pointer
// ---------------------------------------------------------------------------------------------

/** One finger made by the app: the mouse pad lives in its own window, so these never mix with the real fingers on it. */
private class PointerTouch(private val view: View) {
    var id = 0L
        private set
    private var active = false
    private var last = Offset.Zero

    private fun send(action: Int, p: Offset) {
        val e = MotionEvent.obtain(id, maxOf(id, SystemClock.uptimeMillis()), action, p.x, p.y, 0)
        e.source = InputDevice.SOURCE_TOUCHSCREEN
        view.dispatchTouchEvent(e)
        e.recycle()
    }

    fun down(p: Offset) {
        cancel()
        id = maxOf(id + 1, SystemClock.uptimeMillis())
        active = true
        last = p
        send(MotionEvent.ACTION_DOWN, p)
    }

    fun move(p: Offset) { if (active) { last = p; send(MotionEvent.ACTION_MOVE, p) } }
    fun stay() { move(last) }
    fun up() { if (active) { active = false; send(MotionEvent.ACTION_UP, last) } }
    fun cancel() { if (active) { active = false; send(MotionEvent.ACTION_CANCEL, last) } }
}

// ---------------------------------------------------------------------------------------------
// Drawing: pointer, touch pad and right-click menu
// ---------------------------------------------------------------------------------------------

/** Draws the amber pointer with its tip at [tip] (pixels in the current drawing area). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPointer(tip: Offset, boxPx: Float) {
    val k = boxPx / 24f
    val x = tip.x - 4f * k
    val y = tip.y - 3f * k
    val arrow = Path().apply {
        moveTo(x + 4f * k, y + 3f * k); lineTo(x + 19f * k, y + 10.5f * k); lineTo(x + 12.5f * k, y + 12.3f * k)
        lineTo(x + 10f * k, y + 19.5f * k); close()
    }
    // v0.1.413 (sample E184-A): with the Paper pad in the light look the pointer is solid soft blue, without a shadow
    if (!padBlue()) {
        val shadow = Path().apply { addPath(arrow, Offset(0f, 2.dp.toPx())) }
        drawPath(shadow, Color.Black.copy(alpha = 0.55f))
    }
    // v0.1.368: fill only, no outline round the pointer
    drawPath(arrow, if (padBlue()) PadBlue else Color(0xFFFFB020))
}

private fun selectedText(s: MouseSel): String =
    s.target.text.substring(s.start.coerceIn(0, s.target.text.length), s.end.coerceIn(0, s.target.text.length))

private fun clipboardHasText(context: Context): Boolean {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    return cm.hasPrimaryClip() && cm.primaryClipDescription?.hasMimeType("text/*") == true
}

private fun clipboardText(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
    return cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
}

// ---------------------------------------------------------------------------------------------
// The mouse
// ---------------------------------------------------------------------------------------------

/**
 * Keeps the mouse composed while it slides in or out. Placed last in the app's full-screen root, above every page, and once
 * more inside every full-screen dialog (a dialog is a window of its own, so the mouse has to be drawn inside it).
 */
@Composable
internal fun MouseHost() {
    val layer = remember { Any() }
    DisposableEffect(layer) {
        MouseUi.layers.add(layer)
        onDispose { MouseUi.layers.remove(layer) }
    }
    val newest = MouseUi.layers.lastOrNull() === layer
    var shown by remember { mutableStateOf(MouseUi.on) }
    val slide = remember { Animatable(if (MouseUi.on) 1f else 0f) }
    val wanted = MouseUi.on
    LaunchedEffect(wanted) {
        if (wanted) {
            shown = true
            slide.animateTo(1f, tween(240))
        } else if (shown) {
            slide.animateTo(0f, tween(180))
            shown = false
            MouseUi.selection = null
            MouseUi.picked.clear()
            MouseUi.mods.clear()
            MouseUi.modTick++
        }
    }
    // The calculator's own texts belong to the first layer (the app's own page), not to a dialog
    if (shown && newest) MouseLayer(slide.value, MouseUi.layers.firstOrNull() === layer)
}

/**
 * Leaves free room under a text box for the pad that stands above (or in place of) the phone keyboard. Put it after
 * imePadding() on boxes that hold a text field; it does nothing while the mouse needs no room.
 */
internal fun Modifier.mouseRoom(): Modifier {
    val room = MouseUi.room
    return if (room > 0f) this.navigationBarsPadding().padding(bottom = room.dp) else this
}

/** What the mouse remembers between touch events. */
private class MouseMemory {
    var dragging = false
    /** True while a double click holds something: it stays held until the next click. */
    var grabbed = false
    var textDrag: MouseText? = null
    var anchor = 0
    var scrolling = false
    var scrollStarted = false
    var scrollAt = Offset.Zero
    var lastClick = 0L
    var lastClickAt = Offset.Zero
    var clicks = 0
    var pending: Job? = null
    /** The last short tap on the dotted pad, for the double tap that works as Enter. */
    var lastTap = 0L
    var lastTapAt = Offset.Zero
    var tapClick: Job? = null
    var repeat: Job? = null
    var note: Job? = null
    /** Long press: on the move bar it starts resizing, on the dots the fine pointer. */
    var hold: Job? = null
    /** Where the pad would be if the screen edges did not stop it (pixels), to notice a push over an edge. */
    var pushed = 0f
    /** Two fingers came down on the dots and have not moved yet. */
    var twoTap = false
    var twoSince = 0L
    var ring: Job? = null
}

/** The room left under a floating pad that stands at the very bottom (dp). */
private const val PAD_FLOOR = 1f

/** What a finger that resizes the pad remembers. Sides: 1 left, 2 right, 4 top. */
private class ResizeMemory {
    /** True while the resize key itself is dragged: the frame then leaves with the finger. */
    var direct = false
    var sides = 0
    var from = Offset.Zero
    var width = 0f
    var height = 0f
    var center = 0f
    var bottom = 0f
}

private enum class PadShown { PAD, BUBBLE, TAB }

/** The pad as it is shown now: what kind of thing, its keys, and its place (pixels). */
private class PadPlace(val shown: PadShown, val sheet: PadSheet, val at: Offset, val width: Float, val height: Float)

/** The magnifier of the fine pointer (Android 9 and newer). */
private class Loupe(private val view: View) {
    private var glass: Magnifier? = null

    fun show(at: Offset, side: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        runCatching {
            val g = glass ?: (
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Magnifier.Builder(view).setSize(side, side).setInitialZoom(2.2f).setCornerRadius(side / 2f).build()
                } else {
                    @Suppress("DEPRECATION") Magnifier(view)
                }
                ).also { glass = it }
            g.show(at.x, at.y)
        }
    }

    fun hide() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) runCatching { glass?.dismiss() }
        glass = null
    }
}

/** What the wheel remembers while it scrolls something. */
private class WheelMemory {
    var open = false
    var area: WheelArea? = null
    /** True while the app's own finger holds the content under the pointer. */
    var gripped = false
    var since = 0L
    var primed = false
    var start = Offset.Zero
    var at = Offset.Zero
    var travel = 0f
    /** Ctrl or Shift were down when this wheel gesture began. */
    var ctrl = false
    var shift = false
    /** Roll collected for the next zoom step of Ctrl + wheel. */
    var zoom = 0f
    var zoomed = false
    var spin: Job? = null
    var idle: Job? = null
    val speed = WheelSpeed()
}

/** State of one finger on the touch pad window. [dots] = it counts as a finger on the dotted pad. */
private class Finger(val kind: PadKind, val dots: Boolean, var last: Offset, val since: Long) {
    var travel = 0f
    /** Pad movement collected while the main button is held, before a drag starts. */
    var held = Offset.Zero
    /** True when the finger took part in a scroll or a drag, so lifting it is not a click. */
    var used = false
    /** The arrow key this finger rests on; null once it slides away and moves the pointer instead. */
    var arrow: PadArrow? = kind.arrow
    var repeated = false
    val start = last
}

/** The app's finger lets go this often while the wheel rolls, so nothing under the pointer sees a long press. */
private const val REGRIP_MS = 300L
/** And this soon after the wheel stops moving. */
private const val RELEASE_MS = 150L

/**
 * The on-screen mouse: a small touch pad and a computer-style pointer.
 * Slide on the dotted pad to move the pointer; slide two fingers to scroll; tap it twice for Enter. The main button clicks
 * (twice: the number, or holding a bar or handle until the next click; three times: the whole line). Hold it with one finger
 * and slide another finger on the pad to select text or drag. A finger moving on a button does nothing. The other button
 * opens the right-click menu. The wheel between the buttons scrolls what is under the pointer; a quick flick keeps it
 * spinning. The arrow keys, Shift, Ctrl and Alt work as on a computer, inside this app. The bar on top moves the pad itself;
 * pressing it long lets the sides be pulled to resize it. While the phone keyboard is open the pad takes the shape chosen
 * in the settings, and a key swaps the keyboard for a large pad. The cross, the mouse key of the keypad (or Back) puts the
 * mouse away.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun MouseLayer(shownPart: Float, baseLayer: Boolean) {
    val density = LocalDensity.current
    val view = LocalView.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val touch = remember(view) { PointerTouch(view) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var tip by MouseUi::tip
    var pressed by remember { mutableStateOf(emptySet<PadKind>()) }
    var padTouched by remember { mutableStateOf(false) }
    var resizing by remember { mutableStateOf(false) }
    /** Counts finger changes on the pad: the fade and resize clocks start again. */
    var touches by remember { mutableStateOf(0) }
    var idle by remember { mutableStateOf(false) }
    var fine by remember { mutableStateOf(false) }
    /** The button the pointer just jumped to, in the layer's pixels. */
    var ring by remember { mutableStateOf<PadRect?>(null) }
    var menu by remember { mutableStateOf<MenuState?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var wheelTurn by remember { mutableStateOf(11f) }
    var wheelDirection by remember { mutableStateOf(0) }
    val flash = remember { Animatable(1f) }
    // Plain holders: they change inside touch events and are never drawn
    val fingers = remember { HashMap<Int, Finger>() }
    val st = remember { MouseMemory() }
    val wheel = remember { WheelMemory() }
    val sizing = remember { ResizeMemory() }
    val loupe = remember(view) { Loupe(view) }
    val keyboard = LocalSoftwareKeyboardController.current
    val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat() }
    val slop = with(density) { 7.dp.toPx() }
    val gainStep = with(density) { 3.dp.toPx() }
    // A finger on the pad must travel this far, while the main button is held, before it counts as a drag
    val dragStart = with(density) { 8.dp.toPx() }
    val lift = (WindowInsets.ime.getBottom(density) - WindowInsets.navigationBars.getBottom(density)).coerceAtLeast(0)
    val liftNow by rememberUpdatedState(lift)

    LaunchedEffect(size) {
        if (size.width > 0) {
            if (tip == Offset.Unspecified || MouseUi.width != size.width) {
                // The pointer starts over the display
                tip = Offset(size.width * 0.5f, size.height * 0.30f)
                MouseUi.width = size.width
            } else {
                tip = Offset(tip.x.coerceIn(0f, size.width.toFloat()), tip.y.coerceIn(0f, size.height.toFloat()))
            }
            menu = null
        }
    }
    DisposableEffect(touch) {
        onDispose {
            touch.cancel()
            loupe.hide()
            MouseUi.wheeling = false
            MouseUi.probing = false
            MouseUi.mods.letGo()
            MouseUi.modTick++
        }
    }
    // The phone's Back closes the menu first, then the mouse
    val backOwner = LocalOnBackPressedDispatcherOwner.current
    val backOwn = remember {
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    menu != null -> menu = null
                    resizing -> resizing = false
                    MouseUi.dock -> MouseUi.dock = false
                    else -> MouseUi.on = false
                }
            }
        }
    }
    // Tied to the screen's life cycle, so that it keeps its place after the app was in the background
    val life = LocalLifecycleOwner.current
    DisposableEffect(backOwner, life) {
        backOwner?.onBackPressedDispatcher?.addCallback(life, backOwn)
        onDispose { backOwn.remove() }
    }
    SideEffect { backOwn.isEnabled = MouseUi.on }

    fun design(): PadForm = PadForm.values()[UiSettings.padDesign.coerceIn(0, PadForm.PLAIN.ordinal)]

    fun options(form: PadForm, typing: Boolean) = PadOptions(
        fold = UiSettings.padFold && form != PadForm.MINI && form != PadForm.DOCK,
        swap = form == PadForm.DOCK || (typing && UiSettings.padSwap && form != PadForm.MINI),
        keyRow = UiSettings.padKeyRow && form != PadForm.MINI && form != PadForm.PLAIN,
        editRow = UiSettings.padEditRow && form != PadForm.MINI && form != PadForm.PLAIN,
        resize = form.floating && !typing,
        drawerOpen = MouseUi.drawerOpen,
    )

    fun dockHeight(): Float = if (MouseUi.keyboardDp >= 240f) minOf(MouseUi.keyboardDp, 360f) else PadSheets.DOCK_HEIGHT

    /** The width and height (dp) of a floating design from the size bars; [small] = its smallest size. */
    fun floatingSize(form: PadForm, o: PadOptions, small: Boolean): PadDim {
        val low = PadSheets.minimum(form)
        val usual = PadSheets.standard(form)
        val d = density.density
        val screenW = size.width / d
        val screenH = size.height / d
        val w = if (small) low.w else PadSize.dp(UiSettings.padWide, low.w, usual.w, screenW - 4f)
        // Never below the smallest size, even in a very small window: the keys would get impossible sizes
        val wide = maxOf(minOf(w, screenW - 4f), low.w)
        val h = if (small) low.h else PadSize.dp(UiSettings.padTall, low.h, usual.h, screenH * 0.6f)
        val tall = maxOf(minOf(h, screenH - PadSheets.extraHeight(form, o, wide) - 8f), low.h)
        return PadDim(wide, tall)
    }

    /** The pad as it is shown now, with the phone keyboard taken into account. */
    fun place(): PadPlace {
        val d = density.density
        val screenW = size.width.toFloat()
        val screenH = size.height.toFloat()
        fun made(sheet: PadSheet, x: Float, y: Float): PadPlace {
            val w = sheet.width * d
            val h = sheet.height * d
            return PadPlace(
                PadShown.PAD, sheet,
                Offset(x.coerceIn(0f, (screenW - w).coerceAtLeast(0f)), y.coerceIn(0f, (screenH - h).coerceAtLeast(0f))), w, h,
            )
        }
        if (MouseUi.dock) {
            val sheet = PadSheets.sheet(PadForm.DOCK, maxOf(screenW / d, 300f), dockHeight(), options(PadForm.DOCK, true))
            return made(sheet, 0f, screenH - sheet.height * d)
        }
        val typing = lift > 0
        val way = UiSettings.padTyping
        val form = when {
            typing && way == 1 && !MouseUi.typingOpen -> PadForm.MINI
            typing && way <= 1 -> PadForm.LOW
            else -> design()
        }
        val o = options(form, typing)
        val sheet = if (form.floating) {
            val dim = floatingSize(form, o, small = typing)
            PadSheets.sheet(form, dim.w, dim.h, o)
        } else {
            val usual = PadSheets.standard(form)
            PadSheets.sheet(form, maxOf(minOf(usual.w, screenW / d - 4f), 300f), usual.h, o)
        }
        val side = 52f * d
        if (MouseUi.folded || (typing && way == 3 && !MouseUi.typingOpen)) {
            // The bubble moves over the whole screen, wherever the pad itself would stand
            val x = if (typing) screenW - side - 6f * d else UiSettings.padX / 100f * (screenW - side)
            val y = if (typing) (screenH - lift) * 0.3f else UiSettings.padY / 100f * (screenH - side - 6f * d)
            return PadPlace(PadShown.BUBBLE, sheet, Offset(x.coerceAtLeast(0f), y.coerceAtLeast(0f)), side, side)
        }
        val w = sheet.width * d
        val h = sheet.height * d
        if (typing) {
            return if (form.floating) made(sheet, screenW - w - 4f * d, 2f * d)
            else made(sheet, (screenW - w) / 2f, screenH - lift - h - 2f * d)
        }
        val drawer = if (form == PadForm.DRAWER && MouseUi.drawerOpen) PadSheets.DRAWER_HEIGHT * d else 0f
        val x = UiSettings.padX / 100f * (screenW - w).coerceAtLeast(0f)
        // The drawer opens upwards: the body stays where it was
        val y = UiSettings.padY / 100f * (screenH - PAD_FLOOR * d - (h - drawer)).coerceAtLeast(0f) - drawer
        if (MouseUi.tucked != 0) {
            val tabW = 18f * d
            val tabH = 76f * d
            return PadPlace(
                PadShown.TAB, sheet,
                Offset(if (MouseUi.tucked < 0) 0f else screenW - tabW, (y + (h - tabH) / 2f).coerceIn(0f, (screenH - tabH).coerceAtLeast(0f))), tabW, tabH,
            )
        }
        return made(sheet, x, y)
    }

    /** Remembers a new place of the floating pad (its top-left corner in pixels) as a share of the free room. */
    fun keepPlace(x: Float, y: Float, sheet: PadSheet) {
        val d = density.density
        val drawer = if (sheet.form == PadForm.DRAWER && MouseUi.drawerOpen) PadSheets.DRAWER_HEIGHT * d else 0f
        val freeX = size.width - sheet.width * d
        val freeY = size.height - PAD_FLOOR * d - (sheet.height * d - drawer)
        if (freeX > 1f) UiSettings.padX = (x / freeX * 100f).coerceIn(0f, 100f)
        if (freeY > 1f) UiSettings.padY = ((y + drawer) / freeY * 100f).coerceIn(0f, 100f)
    }

    fun onPad(p: Offset): Boolean {
        if (size.width <= 0) return false
        val o = place()
        return p.x >= o.at.x && p.x <= o.at.x + o.width && p.y >= o.at.y && p.y <= o.at.y + o.height
    }

    fun textsLive() = baseLayer && MouseUi.calcPage && MouseUi.contentFree && InAppWeb.page == null

    fun textAt(p: Offset): MouseText? = if (!textsLive()) null else MouseUi.texts.lastOrNull { it.hit(origin + p) }

    fun ripple() { scope.launch { flash.snapTo(0f); flash.animateTo(1f, tween(320)) } }

    /** Shows a short word beside the pointer. */
    fun say(text: String) {
        st.note?.cancel()
        note = text
        st.note = scope.launch { delay(1100L); note = null }
    }

    fun modsChanged() { MouseUi.modTick++ }

    /** An action has used Shift, Ctrl and Alt. */
    fun modsUsed() {
        MouseUi.mods.used()
        modsChanged()
    }

    /** Lifts the app's finger after a tap, or after a press and hold. */
    fun liftLater(long: Boolean) {
        val id = touch.id
        scope.launch {
            delay(if (long) 650L else 50L)
            if (touch.id == id) touch.up()
        }
    }

    /** A tap (or a press and hold) on a place of the screen. */
    fun tapScreen(long: Boolean, at: Offset = tip) {
        touch.down(origin + at)
        liftLater(long)
    }

    /** Ends a drag, whether the main button held it or a double click grabbed it. */
    fun endDrag() {
        if (!st.dragging) return
        st.dragging = false
        if (st.grabbed) {
            st.grabbed = false
            st.note?.cancel()
            note = null
        }
        if (st.textDrag == null) {
            // Rest for a moment before lifting, so a list does not fling away
            val id = touch.id
            scope.launch {
                delay(60)
                if (touch.id == id) { touch.stay(); touch.up() }
            }
        }
        st.textDrag = null
    }

    /** Lets go of something grabbed by a double click, before another action starts. */
    fun releaseGrab() { if (st.grabbed) endDrag() }

    // Closing the mouse also lets go
    LaunchedEffect(MouseUi.on) {
        if (!MouseUi.on) {
            releaseGrab()
            st.tapClick?.cancel()
            st.repeat?.cancel()
            st.hold?.cancel()
            menu = null
            resizing = false
            fine = false
            loupe.hide()
            MouseUi.resetPad()
        }
    }
    // The large pad leaves when the text box goes away or the phone keyboard comes back
    LaunchedEffect(MouseUi.dock) {
        if (!MouseUi.dock) return@LaunchedEffect
        var gone = false
        while (true) {
            delay(250L)
            if (!PadKeyboard.typing(view)) break
            if (liftNow == 0) gone = true else if (gone) break
        }
        MouseUi.dock = false
    }
    val keyboardOpen = lift > 0
    LaunchedEffect(keyboardOpen) {
        if (!keyboardOpen) MouseUi.typingOpen = false
        resizing = false
    }
    // Three quiet seconds: the resize frame leaves
    LaunchedEffect(resizing, touches) {
        if (resizing) {
            delay(3000L)
            if (fingers.isEmpty()) resizing = false
        }
    }
    // F5: the resting pad fades
    LaunchedEffect(touches, UiSettings.padFade) {
        idle = false
        if (UiSettings.padFade) {
            delay(3000L)
            if (fingers.isEmpty()) idle = true
        }
    }


    /** The app's finger lets go; the wheel gesture itself may go on. */
    fun wheelRelease() {
        if (!wheel.gripped) return
        touch.cancel()
        wheel.gripped = false
    }

    fun wheelClose() {
        wheel.idle?.cancel()
        if (!wheel.open) return
        wheelRelease()
        wheel.open = false
        wheel.area = null
        MouseUi.wheeling = false
        if (wheel.zoomed) {
            wheel.zoomed = false
            UiSettings.saveTextSizes(context)
        }
    }

    /** Stops a spinning wheel and lets go of the content. */
    fun stopWheel() {
        wheel.spin?.cancel()
        wheel.spin = null
        wheelDirection = 0
        wheelClose()
    }

    /**
     * Starts one wheel gesture at [at]: the first touch also finds out what kind of place is there. A [plain] gesture (made
     * by the arrow keys or the menu) ignores Ctrl and Shift.
     */
    fun wheelOpen(plain: Boolean = false, at: Offset = tip) {
        if (wheel.open) return
        releaseGrab()
        wheel.open = true
        wheel.ctrl = !plain && MouseUi.mods.active(ModKey.CTRL)
        wheel.shift = !plain && MouseUi.mods.active(ModKey.SHIFT)
        wheel.zoom = 0f
        if (wheel.ctrl || wheel.shift) modsUsed()
        MouseUi.wheeling = true
        menu = null
        st.pending?.cancel()
        wheel.start = origin + at
        MouseUi.probed = null
        MouseUi.probing = true
        touch.down(wheel.start)
        MouseUi.probing = false
        wheel.area = MouseUi.probed
        wheel.gripped = true
        wheel.primed = false
        wheel.since = SystemClock.uptimeMillis()
        wheel.at = wheel.start
        if (wheel.area?.onWheel != null) wheelRelease()
    }

    /** Moves what is under the pointer. [fingerDp] above zero = the wheel is rolled down, so the page goes further down. */
    fun wheelBy(fingerDp: Float) {
        if (tip == Offset.Unspecified || fingerDp == 0f) return
        wheelOpen()
        val special = wheel.area?.onWheel
        if (special != null) { special(fingerDp, wheel.area?.at ?: Offset(0.5f, 0.5f)); return }
        // Ctrl + wheel over the calculator: the big number grows (rolled up) or shrinks
        if (wheel.ctrl) {
            wheelRelease()
            if (!textsLive()) return
            wheel.zoom += fingerDp
            if (abs(wheel.zoom) >= 18f) {
                val next = (UiSettings.resultSize + if (wheel.zoom < 0f) 5f else -5f).coerceIn(0f, 100f)
                wheel.zoom = 0f
                UiSettings.resultSize = next
                wheel.zoomed = true
                say(t("Text size ", "লেখার আকার ") + MouseTuning.percentText(next))
            }
            return
        }
        val move = -MouseWheel.scrollDistance(fingerDp, UiSettings.mouseScroll) * density.density
        // v0.1.413.1: over a page that scrolls, the wheel moves the page itself (not a finger), so it goes from the top to
        // the bottom even when a slider, a graph or a block that takes drags passes under the pointer
        if (!wheel.shift && wheel.area?.sideways != true) {
            val loc = IntArray(2)
            view.getLocationInWindow(loc)
            val point = origin + tip + Offset(loc[0].toFloat(), loc[1].toFloat())
            val page = MouseUi.scrollers.filter { it.view === view && it.rect.contains(point) }.minByOrNull { it.rect.width * it.rect.height }
            if (page != null) {
                wheelRelease()
                page.state.dispatchRawDelta(-move)
                wheel.idle?.cancel()
                return
            }
        }
        val now = SystemClock.uptimeMillis()
        if (wheel.gripped && now - wheel.since > REGRIP_MS) wheelRelease()
        if (!wheel.gripped) {
            touch.down(wheel.start)
            wheel.gripped = true
            wheel.primed = false
            wheel.since = now
            wheel.at = wheel.start
        }
        // The first step also covers the distance a screen ignores before it takes a touch as a drag
        val step = if (wheel.primed) move else move + sign(move) * (touchSlop + 1f)
        wheel.primed = true
        // Shift + wheel scrolls sideways, as on a computer
        wheel.at += if (wheel.shift || wheel.area?.sideways == true) Offset(step, 0f) else Offset(0f, step)
        touch.move(wheel.at)
        wheel.idle?.cancel()
        wheel.idle = scope.launch { delay(RELEASE_MS); wheelRelease() }
    }

    /** One step of the wheel, by the finger or by its own spin: picture, tick and scroll. */
    fun roll(fingerDp: Float) {
        if (fingerDp == 0f) return
        wheelTurn = MouseWheel.turned(wheelTurn, fingerDp)
        wheelDirection = if (fingerDp > 0f) 1 else -1
        val before = MouseWheel.notch(wheel.travel)
        wheel.travel += fingerDp
        if (MouseWheel.notch(wheel.travel) != before) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        wheelBy(fingerDp)
    }

    fun spin(startSpeed: Float) {
        wheel.spin?.cancel()
        wheel.spin = scope.launch {
            var speed = startSpeed
            var last = withFrameMillis { it }
            while (MouseWheel.spinning(speed)) {
                val now = withFrameMillis { it }
                val ms = (now - last).coerceIn(0L, 48L).toFloat()
                last = now
                roll(MouseWheel.spinDistance(speed, ms))
                speed = MouseWheel.spinSpeed(speed, ms)
            }
            wheel.spin = null
            wheelDirection = 0
            wheelClose()
        }
    }

    /** Scrolls by a few even wheel steps (arrow keys, "Page up" and "Page down"). */
    fun scrollSteps(stepDp: Float, steps: Int, sidewaysOnly: Boolean = false, at: Offset = tip) {
        if (tip == Offset.Unspecified || onPad(at)) return
        stopWheel()
        wheelOpen(plain = true, at = at)
        // Left and right only work where something runs sideways, so they never swipe a page away by accident
        if (sidewaysOnly && wheel.area?.sideways != true && wheel.area?.onWheel == null) { wheelClose(); return }
        wheel.spin = scope.launch {
            repeat(steps) {
                roll(stepDp)
                delay(16L)
            }
            wheel.spin = null
            wheelDirection = 0
            wheelClose()
        }
    }

    fun beginDrag() {
        if (st.dragging || tip == Offset.Unspecified) return
        stopWheel()
        st.pending?.cancel()
        menu = null
        st.dragging = true
        val target = if (onPad(tip)) null else textAt(tip)
        st.textDrag = target
        MouseUi.picked.clear()
        MouseUi.selection = null
        if (target != null) {
            st.anchor = target.offsetAt(origin + tip)
            MouseUi.anchor = st.anchor
        } else if (!onPad(tip)) {
            touch.down(origin + tip)
        }
    }

    /** A click on a floating box, or (outside it) closing the box. True when the box took the click. */
    fun popupClick(): Boolean {
        if (MouseUi.popups.isEmpty()) return false
        val base = IntArray(2)
        view.getLocationOnScreen(base)
        val point = origin + tip + Offset(base[0].toFloat(), base[1].toFloat())
        for (popup in MouseUi.popups.asReversed()) {
            val at = IntArray(2)
            popup.view.getLocationOnScreen(at)
            val local = point - Offset(at[0].toFloat(), at[1].toFloat())
            if (local.x >= 0f && local.y >= 0f && local.x <= popup.view.width && local.y <= popup.view.height) {
                val finger = PointerTouch(popup.view)
                finger.down(local)
                scope.launch { delay(50L); finger.up() }
                return true
            }
        }
        MouseUi.popups.toList().forEach { it.dismiss() }
        return false
    }

    /** A click on something that is not a calculator text. The second click of a double click grabs a bar or handle. */
    fun clickScreen(clicks: Int) {
        MouseUi.grabProbed = null
        MouseUi.probing = true
        touch.down(origin + tip)
        MouseUi.probing = false
        val grab = MouseUi.grabProbed
        MouseUi.grabProbed = null
        if (grab != null && clicks == 2) {
            st.dragging = true
            st.textDrag = null
            st.grabbed = true
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            st.note?.cancel()
            note = t("Holding · click to drop", "ধরা আছে · ছাড়তে ক্লিক")
        } else if (grab != null && grab.clickWaits) {
            // This place does something at once when clicked: wait, in case a second click wants to grab it
            touch.cancel()
            val spot = tip
            st.pending = scope.launch {
                delay(MouseTuning.doubleClickMs(UiSettings.mouseDouble).toLong())
                tapScreen(false, spot)
            }
        } else {
            liftLater(false)
        }
    }

    fun primaryClick() {
        if (tip == Offset.Unspecified) return
        stopWheel()
        // A click drops what a double click holds
        if (st.grabbed) {
            endDrag()
            st.clicks = 0
            st.lastClick = 0L
            ripple()
            return
        }
        menu?.let { m ->
            val local = (tip - m.at) / (density.density * m.scale)
            val item = m.items.getOrNull(m.indexAt(local.x, local.y))
            menu = null
            ripple()
            if (item != null && item.enabled) item.action()
            return
        }
        if (onPad(tip)) return
        ripple()
        if (popupClick()) return
        val now = SystemClock.uptimeMillis()
        // As on a computer, clicks add up only when they come quickly and the pointer has stayed where it was
        val near = hypot(tip.x - st.lastClickAt.x, tip.y - st.lastClickAt.y) < with(density) { 6.dp.toPx() }
        st.clicks = if (now - st.lastClick <= MouseTuning.doubleClickMs(UiSettings.mouseDouble) && near) st.clicks % 3 + 1 else 1
        st.lastClick = now
        st.lastClickAt = tip
        st.pending?.cancel()
        val target = textAt(tip)
        if (target == null) {
            MouseUi.selection = null
            MouseUi.picked.clear()
            clickScreen(st.clicks)
            modsUsed()
            return
        }
        val off = target.offsetAt(origin + tip)
        if (MouseUi.mods.active(ModKey.SHIFT)) {
            // Shift + click: select from the caret (or from where the selection started) to here
            val old = MouseUi.selection?.takeIf { it.target === target }
            val from = if (old != null) {
                if (MouseUi.anchor == old.start || MouseUi.anchor == old.end) MouseUi.anchor else old.start
            } else {
                target.keys?.let { it.shown(it.at) } ?: 0
            }.coerceIn(0, target.text.length)
            MouseUi.anchor = from
            MouseUi.picked.clear()
            MouseUi.selection = if (from == off) null else MouseSel(target, minOf(from, off), maxOf(from, off))
            st.clicks = 0
            modsUsed()
            return
        }
        if (MouseUi.mods.active(ModKey.CTRL)) {
            // Ctrl + click: pick (or drop) one more number
            val span = numberSpans(target.text).firstOrNull { off >= it.range.first && off <= it.range.last + 1 }
            if (span != null) {
                val item = MouseSel(target, span.range.first, span.range.last + 1)
                val selected = MouseUi.selection
                if (selected != null && MouseUi.picked.isEmpty() && selected != item) MouseUi.picked.add(selected)
                if (!MouseUi.picked.remove(item)) MouseUi.picked.add(item)
                MouseUi.selection = null
            }
            st.clicks = 0
            modsUsed()
            return
        }
        MouseUi.picked.clear()
        modsUsed()
        when (st.clicks) {
            1 -> {
                MouseUi.selection = null
                MouseUi.anchor = off
                if (target.slowClick) {
                    st.pending = scope.launch { delay(MouseTuning.doubleClickMs(UiSettings.mouseDouble).toLong()); target.click(off) }
                } else {
                    target.click(off)
                }
            }
            2 -> {
                // Double click: the whole number under the pointer (or the one sign there)
                val span = numberSpans(target.text).firstOrNull { off >= it.range.first && off <= it.range.last + 1 }
                val sel = if (span != null) MouseSel(target, span.range.first, span.range.last + 1)
                else off.coerceAtMost(target.text.length - 1).coerceAtLeast(0).let { MouseSel(target, it, it + 1) }
                MouseUi.anchor = sel.start
                MouseUi.selection = sel
            }
            else -> {
                MouseUi.anchor = 0
                MouseUi.selection = MouseSel(target, 0, target.text.length)
            }
        }
    }

    /** One step back, like the phone's Back, but it never leaves the app. */
    fun goBack() {
        val dispatcher = backOwner?.onBackPressedDispatcher ?: return
        backOwn.isEnabled = false
        if (dispatcher.hasEnabledCallbacks()) dispatcher.onBackPressed()
        backOwn.isEnabled = MouseUi.on
    }

    /** The right-click menu for the place under the pointer. */
    fun secondaryClick() {
        if (tip == Offset.Unspecified || onPad(tip)) return
        releaseGrab()
        stopWheel()
        ripple()
        st.pending?.cancel()
        modsUsed()
        val spot = tip
        val calc = if (textsLive()) MouseUi.calc else null
        val target = textAt(spot)
        if (target != null) {
            val off = target.offsetAt(origin + spot)
            fun under(s: MouseSel) = s.target === target && off >= s.start && off <= s.end
            val old = MouseUi.selection
            if (MouseUi.picked.none { under(it) }) {
                MouseUi.picked.clear()
                if (old == null || !under(old)) {
                    val span = numberSpans(target.text).firstOrNull { off >= it.range.first && off <= it.range.last + 1 }
                    MouseUi.selection = if (span != null) MouseSel(target, span.range.first, span.range.last + 1)
                    else MouseSel(target, 0, target.text.length)
                    MouseUi.anchor = MouseUi.selection?.start ?: 0
                }
            }
        } else if (calc != null) {
            MouseUi.selection = null
            MouseUi.picked.clear()
        }
        // A text box being typed in gets the same keys a computer keyboard would send
        val field = target == null && PadKeyboard.typing(view)
        val several = if (field) emptyList() else MouseUi.picked.map { selectedText(it) }.filter { it.isNotEmpty() }
        val sel = if (field) null else MouseUi.selection
        val chosen = if (several.isNotEmpty()) several.joinToString("\n") else sel?.let { selectedText(it) }.orEmpty()
        // The number a tag would go to: the first one inside the selection
        val number = sel?.let { x -> numberSpans(x.target.text).firstOrNull { it.range.first < x.end && it.range.last >= x.start } }
        val clip = clipboardHasText(context)
        val editable = sel != null && target?.cut != null && several.isEmpty() && chosen.isNotEmpty()
        fun key(code: Int, ctrl: Boolean = false, shift: Boolean = false) = PadKeyboard.send(view, code, shift = shift, ctrl = ctrl)
        fun copy(text: String) {
            ExportKit.copyText(context, text)
            ExportKit.saidCopied(context)
        }
        fun remove(s: MouseSel) {
            MouseUi.selection = null
            s.target.cut?.invoke(s.start, s.end)
        }
        /** Runs an action that touches the screen only after the menu has left it. */
        fun afterMenu(action: () -> Unit) {
            scope.launch {
                withFrameMillis { }
                withFrameMillis { }
                action()
            }
        }
        val blocks = ArrayList<MenuBlock>()
        // New menu entries are added to these lists
        blocks.add(
            MenuBlock(
                listOf(
                    MenuItem(t("Cut", "কাট"), MenuIcons.Cut, field || editable) {
                        if (field) key(KeyEvent.KEYCODE_X, ctrl = true) else if (sel != null) { copy(chosen); remove(sel) }
                    },
                    MenuItem(t("Copy", "কপি"), MenuIcons.Copy, field || chosen.isNotEmpty()) {
                        if (field) key(KeyEvent.KEYCODE_C, ctrl = true) else copy(chosen)
                    },
                    MenuItem(t("Paste", "পেস্ট"), MenuIcons.Paste, clip && (field || (target == null && calc != null) || target?.paste != null)) {
                        if (field) key(KeyEvent.KEYCODE_V, ctrl = true) else {
                            val text = clipboardText(context)
                            MouseUi.selection = null
                            val into = target?.paste
                            if (into != null && sel != null) into(sel.start, sel.end, text) else MouseUi.paste?.invoke(text)
                        }
                    },
                    MenuItem(t("Delete", "মুছুন"), MenuIcons.Delete, field || editable) {
                        if (field) key(KeyEvent.KEYCODE_DEL) else if (sel != null) remove(sel)
                    },
                    MenuItem(t("Share", "শেয়ার"), MenuIcons.Share, !field && (chosen.isNotEmpty() || calc?.result != null)) {
                        val text = chosen.ifEmpty { calc?.result.orEmpty() }
                        if (text.isNotEmpty()) PadKeyboard.share(context, text)
                    },
                ),
                columns = 5, cellHeight = 44, stacked = true,
            ),
        )
        if (field || calc != null) {
            val commands = ArrayList<MenuItem>()
            val whole = target ?: MouseUi.texts.lastOrNull { it.keys != null }
            commands.add(
                MenuItem(t("Select all", "সব বাছাই"), MenuIcons.SelectAll, field || whole?.text?.isNotEmpty() == true) {
                    if (field) key(KeyEvent.KEYCODE_A, ctrl = true) else if (whole != null) {
                        MouseUi.picked.clear()
                        MouseUi.anchor = 0
                        MouseUi.selection = MouseSel(whole, 0, whole.text.length)
                    }
                },
            )
            if (!field) {
                commands.add(
                    MenuItem(t("Add tag", "ট্যাগ যোগ"), MenuIcons.Tag, number != null && target?.tag != null) {
                        if (number != null) target?.tag?.invoke(number)
                    },
                )
            }
            commands.add(MenuItem(t("Undo", "আনডু"), MenuIcons.Undo) { if (field) key(KeyEvent.KEYCODE_Z, ctrl = true) else calc?.undo?.invoke() })
            commands.add(MenuItem(t("Redo", "রিডু"), MenuIcons.Redo) { if (field) key(KeyEvent.KEYCODE_Z, ctrl = true, shift = true) else calc?.redo?.invoke() })
            if (!field && calc != null) {
                commands.add(MenuItem(t("Rename", "রিনেম"), MenuIcons.Rename, target?.rename != null) { target?.rename?.invoke() })
                commands.add(MenuItem(t("To Khata", "খাতায় তুলুন"), MenuIcons.Khata, calc.toKhata != null) { calc.toKhata?.invoke(target?.lineId) })
                commands.add(MenuItem(t("Copy result", "ফল কপি"), MenuIcons.Result, calc.result != null) { calc.result?.let { copy(it) } })
            }
            commands.add(
                MenuItem(t("Clear all", "সব মুছুন"), MenuIcons.Clear) {
                    if (field) { key(KeyEvent.KEYCODE_A, ctrl = true); key(KeyEvent.KEYCODE_DEL) } else calc?.clearAll?.invoke()
                },
            )
            val total = TextKeys.sum(several)
            if (total != null) {
                commands.add(
                    MenuItem(t("Sum = ", "যোগফল = ") + total, MenuIcons.Sum) {
                        ExportKit.copyText(context, total)
                        ExportKit.saidCopied(context, t("Sum copied: ", "যোগফল কপি হয়েছে: ") + total)
                    },
                )
            }
            blocks.add(MenuBlock(commands, columns = 2, cellHeight = 32, stacked = false))
        }
        blocks.add(
            MenuBlock(
                listOf(
                    MenuItem(t("Hold", "চেপে ধরুন"), MenuIcons.Hold) { afterMenu { tapScreen(true, spot) } },
                    MenuItem(t("Page up", "উপরে"), MenuIcons.PageUp) { afterMenu { scrollSteps(-24f, 10, at = spot) } },
                    MenuItem(t("Page down", "নিচে"), MenuIcons.PageDown) { afterMenu { scrollSteps(24f, 10, at = spot) } },
                ),
                columns = 3, cellHeight = 44, stacked = true,
            ),
        )
        // Pages can only be opened from the app's own window, not from over a dialog
        if (baseLayer && MouseUi.shortcuts.isNotEmpty()) {
            blocks.add(MenuBlock(MouseUi.shortcuts.map { s -> MenuItem(s.label, s.icon) { s.open() } }, columns = 4, cellHeight = 44, stacked = true))
        }
        val last = ArrayList<MenuItem>()
        last.add(MenuItem(t("Back", "পেছনে"), MenuIcons.Back) { goBack() })
        last.add(MenuItem(t("Close mouse", "মাউস বন্ধ"), MenuIcons.Close) { MouseUi.on = false })
        val toSettings = MouseUi.openMouseSettings
        if (baseLayer && toSettings != null) last.add(MenuItem(t("Mouse setup", "মাউস সেটিং"), MenuIcons.Settings) { toSettings() })
        blocks.add(MenuBlock(last, columns = last.size, cellHeight = 44, stacked = true))

        // Place: beside the pointer, clear of the pad; a screen too low for the menu draws it smaller
        val fullH = with(density) { MenuLayout.height(blocks.map { MenuLayout.Block(it.items.size, it.columns, it.cellHeight) }).dp.toPx() }
        val scale = minOf(1f, size.height / fullH)
        val mw = with(density) { MENU_W.dp.toPx() } * scale
        val mh = fullH * scale
        val gap = with(density) { 6.dp.toPx() }
        var x = (spot.x + gap).coerceAtMost(size.width - mw).coerceAtLeast(0f)
        var y = spot.y + gap
        if (y + mh > size.height) y = spot.y - mh - gap
        y = y.coerceAtMost(size.height - mh).coerceAtLeast(0f)
        val shown = place()
        val o = shown.at
        val padW = shown.width
        val padH = shown.height
        // Only a floating pad can be moved out of the menu's way
        val movable = shown.shown == PadShown.PAD && lift == 0 && !MouseUi.dock
        if (x < o.x + padW && x + mw > o.x && y < o.y + padH && y + mh > o.y) {
            when {
                o.y >= mh -> y = o.y - mh
                o.x >= mw -> x = o.x - mw
                size.width - (o.x + padW) >= mw -> x = o.x + padW
                movable && size.height >= mh + padH -> {
                    // Move the pad to the bottom and put the menu above it
                    keepPlace(o.x, size.height - padH, shown.sheet)
                    y = (size.height - padH - mh).coerceAtMost(y)
                }
                movable && size.width >= mw + padW -> {
                    keepPlace(size.width - padW, o.y, shown.sheet)
                    x = x.coerceAtMost(size.width - padW - mw)
                }
            }
        }
        menu = MenuState(Offset(x, y), scale, blocks)
    }

    /** The keys held now, together with an arrow (or Enter when [arrow] is null). */
    fun heldKey(arrow: PadArrow?) = MouseKeyPress(
        arrow, MouseUi.mods.active(ModKey.SHIFT), MouseUi.mods.active(ModKey.CTRL), MouseUi.mods.active(ModKey.ALT),
    )

    /** One key press of the pad. */
    fun press(key: MouseKeyPress) {
        releaseGrab()
        st.pending?.cancel()
        val m = menu
        if (m != null) {
            stopWheel()
            val arrow = key.arrow
            if (arrow != null) {
                m.step(arrow == PadArrow.DOWN || arrow == PadArrow.RIGHT)
            } else {
                val local = (tip - m.at) / (density.density * m.scale)
                val item = m.items.getOrNull(if (m.key >= 0) m.key else m.indexAt(local.x, local.y))
                menu = null
                if (item != null && item.enabled) item.action()
            }
            return
        }
        if (key.alt && key.arrow == PadArrow.LEFT) { stopWheel(); goBack(); return }
        if (PadKeyboard.typing(view)) {
            stopWheel()
            PadKeyboard.send(view, PadKeyboard.code(key.arrow), key.shift, key.ctrl, key.alt)
            return
        }
        if (MouseUi.keyTargets.asReversed().any { it.onKey(key) }) { stopWheel(); return }
        if (textsLive() && MouseUi.calc != null) {
            stopWheel()
            calculatorKey(key)
            return
        }
        when (key.arrow) {
            PadArrow.UP -> scrollSteps(-12f, 3)
            PadArrow.DOWN -> scrollSteps(12f, 3)
            PadArrow.LEFT -> scrollSteps(-12f, 3, sidewaysOnly = true)
            PadArrow.RIGHT -> scrollSteps(12f, 3, sidewaysOnly = true)
            // Elsewhere Enter is a click on what is under the pointer
            null -> {
                stopWheel()
                if (tip != Offset.Unspecified && !onPad(tip) && !popupClick()) tapScreen(false)
            }
        }
    }

    /** Cut, copy, paste, undo, redo and select all from the keys of the pad. */
    fun editKey(kind: PadKind) {
        releaseGrab()
        st.pending?.cancel()
        menu = null
        if (PadKeyboard.typing(view)) {
            val code = when (kind) {
                PadKind.CUT -> KeyEvent.KEYCODE_X
                PadKind.COPY -> KeyEvent.KEYCODE_C
                PadKind.PASTE -> KeyEvent.KEYCODE_V
                PadKind.ALL -> KeyEvent.KEYCODE_A
                else -> KeyEvent.KEYCODE_Z
            }
            PadKeyboard.send(view, code, shift = kind == PadKind.REDO, ctrl = true)
            return
        }
        val calc = if (textsLive()) MouseUi.calc else null
        val sel = MouseUi.selection
        val several = MouseUi.picked.map { selectedText(it) }.filter { it.isNotEmpty() }
        val chosen = if (several.isNotEmpty()) several.joinToString("\n") else sel?.let { selectedText(it) }.orEmpty()
        fun copy(text: String) {
            ExportKit.copyText(context, text)
            if (com.lantechbd.onemate.engine.CopyRules.appSaysCopied(android.os.Build.VERSION.SDK_INT)) say(t("Copied", "কপি হয়েছে"))
        }
        val first = t("Select first", "আগে বাছাই করুন")
        when (kind) {
            PadKind.CUT -> {
                val cut = sel?.target?.cut
                if (sel != null && cut != null && several.isEmpty() && chosen.isNotEmpty()) {
                    copy(chosen)
                    MouseUi.selection = null
                    cut(sel.start, sel.end)
                } else say(first)
            }
            PadKind.COPY -> {
                val text = chosen.ifEmpty { calc?.result.orEmpty() }
                if (text.isNotEmpty()) copy(text) else say(first)
            }
            PadKind.PASTE -> {
                if (!clipboardHasText(context)) { say(t("Nothing to paste", "পেস্ট করার কিছু নেই")); return }
                val text = clipboardText(context)
                val into = sel?.target?.paste
                MouseUi.selection = null
                if (into != null && sel != null) into(sel.start, sel.end, text) else if (calc != null) MouseUi.paste?.invoke(text)
            }
            PadKind.UNDO -> calc?.undo?.invoke()
            PadKind.REDO -> calc?.redo?.invoke()
            else -> {
                // The text already chosen, else the calculation being typed, else the newest finished line
                val live = if (textsLive()) MouseUi.texts.filter { it.text.isNotEmpty() } else emptyList()
                val whole = sel?.target ?: live.lastOrNull { it.keys != null }
                    ?: live.filter { it.lineId != null }.maxByOrNull { it.lineId ?: 0L }
                if (whole != null && whole.text.isNotEmpty()) {
                    MouseUi.picked.clear()
                    MouseUi.anchor = 0
                    MouseUi.selection = MouseSel(whole, 0, whole.text.length)
                    say(t("All selected. Tap Copy.", "সব বাছাই হলো। কপি চাপুন।"))
                } else say(t("Nothing to select", "বাছাই করার কিছু নেই"))
            }
        }
    }

    /** Esc, Tab, Home, End, Del and Backspace. */
    fun computerKey(kind: PadKind) {
        releaseGrab()
        st.pending?.cancel()
        stopWheel()
        val shift = MouseUi.mods.active(ModKey.SHIFT)
        val ctrl = MouseUi.mods.active(ModKey.CTRL)
        if (kind == PadKind.ESC) {
            when {
                menu != null -> menu = null
                PadKeyboard.typing(view) -> PadKeyboard.send(view, KeyEvent.KEYCODE_ESCAPE)
                MouseUi.selection != null || MouseUi.picked.isNotEmpty() -> { MouseUi.selection = null; MouseUi.picked.clear() }
                else -> goBack()
            }
            return
        }
        menu = null
        if (PadKeyboard.typing(view)) {
            val code = when (kind) {
                PadKind.TAB -> KeyEvent.KEYCODE_TAB
                PadKind.HOME -> KeyEvent.KEYCODE_MOVE_HOME
                PadKind.END -> KeyEvent.KEYCODE_MOVE_END
                PadKind.DEL -> KeyEvent.KEYCODE_FORWARD_DEL
                else -> KeyEvent.KEYCODE_DEL
            }
            PadKeyboard.send(view, code, shift = shift, ctrl = ctrl, alt = MouseUi.mods.active(ModKey.ALT))
            return
        }
        val target = if (textsLive()) MouseUi.texts.lastOrNull { it.keys != null } else null
        val caret = target?.keys
        if (target != null && caret != null && kind != PadKind.TAB) {
            if (kind == PadKind.HOME || kind == PadKind.END) {
                val next = if (kind == PadKind.HOME) 0 else caret.raw.length
                if (shift) {
                    val from = caret.shown(caret.at).coerceIn(0, target.text.length)
                    val to = caret.shown(next).coerceIn(0, target.text.length)
                    MouseUi.anchor = from
                    MouseUi.selection = if (from == to) null else MouseSel(target, minOf(from, to), maxOf(from, to))
                } else MouseUi.selection = null
                caret.move(next)
                return
            }
            val cut = target.cut ?: return
            val sel = MouseUi.selection?.takeIf { it.target === target }
            MouseUi.selection = null
            if (sel != null) { cut(sel.start, sel.end); return }
            var at = caret.shown(caret.at).coerceIn(0, target.text.length)
            if (kind == PadKind.BACKSPACE) {
                // A grouping comma is not a sign of its own
                while (at > 0 && target.text[at - 1] == ',') at--
                if (at > 0) cut(at - 1, at)
            } else {
                while (at < target.text.length && target.text[at] == ',') at++
                if (at < target.text.length) cut(at, at + 1)
            }
            return
        }
        when (kind) {
            PadKind.HOME -> scrollSteps(-40f, 30)
            PadKind.END -> scrollSteps(40f, 30)
            else -> say(t("No text here", "এখানে লেখা নেই"))
        }
    }

    /** Puts the large pad where the phone keyboard is, or brings the keyboard back. */
    fun swapKeyboard() {
        val input = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        if (!MouseUi.dock) {
            if (!PadKeyboard.typing(view)) { say(t("Tap a text box first", "আগে লেখার বক্সে টোকা দিন")); return }
            if (lift > 0) MouseUi.keyboardDp = lift / density.density
            MouseUi.dock = true
            keyboard?.hide()
            input?.hideSoftInputFromWindow(view.windowToken, 0)
        } else {
            MouseUi.dock = false
            keyboard?.show()
            view.rootView.findFocus()?.let { input?.showSoftInput(it, 0) }
        }
    }

    /** F8: a pointer that comes to rest on or beside a button moves to its middle. */
    fun snapPointer() {
        if (tip == Offset.Unspecified || onPad(tip) || textAt(tip) != null) return
        val owner = (view as? RootForTest)?.semanticsOwner ?: return
        val found = ArrayList<PadRect>()
        fun walk(node: SemanticsNode) {
            if (node.config.contains(SemanticsActions.OnClick)) {
                val r = node.boundsInRoot
                found.add(PadRect(r.left, r.top, r.width, r.height))
            }
            node.children.forEach { walk(it) }
        }
        runCatching { walk(owner.rootSemanticsNode) }
        val point = origin + tip
        val reach = with(density) { 18.dp.toPx() }
        val hit = PadSnap.target(point.x, point.y, found, reach, size.width.toFloat() * size.height * 0.1f) ?: return
        val middle = Offset(hit.x + hit.w / 2f, hit.y + hit.h / 2f) - origin
        if (middle.x < 0f || middle.y < 0f || middle.x > size.width || middle.y > size.height || onPad(middle)) return
        tip = middle
        ring = PadRect(hit.x - origin.x, hit.y - origin.y, hit.w, hit.h)
        st.ring?.cancel()
        st.ring = scope.launch { delay(700L); ring = null }
    }

    /** A short tap on the dotted pad: the second quick one does what the L button does (v0.1.368; it was the Enter key). */
    fun dotsTap(at: Offset) {
        val now = SystemClock.uptimeMillis()
        val window = minOf(MouseTuning.doubleClickMs(UiSettings.mouseDouble).toLong(), 400L)
        val near = hypot(at.x - st.lastTapAt.x, at.y - st.lastTapAt.y) < with(density) { 34.dp.toPx() }
        if (now - st.lastTap <= window && near) {
            st.tapClick?.cancel()
            st.lastTap = 0L
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            say("L")
            ripple()
            primaryClick()
            modsUsed()
        } else {
            st.lastTap = now
            st.lastTapAt = at
            // With tap to click, one tap waits a moment so that a double tap does not click as well
            if (UiSettings.mouseTap) st.tapClick = scope.launch { delay(window); primaryClick() }
        }
    }

    fun movePointer(d: Offset) {
        if (tip == Offset.Unspecified) return
        // A moved pointer is over something else: the next roll of the wheel looks again
        wheelClose()
        // Slow = close to the finger, fast = several times the finger (when acceleration is up)
        val gain = MouseTuning.gain(UiSettings.mouseSpeed, UiSettings.mouseAccel, hypot(d.x, d.y) / gainStep)
        tip = Offset(
            (tip.x + d.x * gain).coerceIn(0f, size.width.toFloat()),
            (tip.y + d.y * gain).coerceIn(0f, size.height.toFloat()),
        )
        if (!st.dragging) return
        val target = st.textDrag
        if (target != null) {
            val off = target.offsetAt(origin + tip)
            MouseUi.selection = MouseSel(target, minOf(st.anchor, off), maxOf(st.anchor, off))
        } else {
            touch.move(origin + tip)
        }
    }

    /** Two fingers: the content under the pointer follows the fingers. */
    fun scroll(d: Offset) {
        if (tip == Offset.Unspecified || onPad(tip)) return
        if (!st.scrollStarted) {
            releaseGrab()
            stopWheel()
            st.scrollStarted = true
            MouseUi.wheeling = true
            menu = null
            st.scrollAt = origin + tip
            touch.down(st.scrollAt)
        }
        val speed = MouseTuning.scrollFactor(UiSettings.mouseScroll)
        st.scrollAt += Offset(d.x * speed, d.y * speed)
        touch.move(st.scrollAt)
    }

    fun endScroll() {
        // A cancelled finger never counts as a tap and never flings
        if (st.scrollStarted) { touch.cancel(); MouseUi.wheeling = false }
        st.scrolling = false
        st.scrollStarted = false
    }

    fun showPressed() {
        pressed = fingers.values.filter { !(it.dots && it.arrow == null) }.map { it.kind }.toSet()
        padTouched = fingers.values.any { it.dots && it.arrow == null }
    }

    fun endFine() {
        st.hold?.cancel()
        if (fine) loupe.hide()
        fine = false
    }

    fun showLoupe() { loupe.show(origin + tip, with(density) { 108.dp.roundToPx() }) }

    /** A key that acts when the finger leaves it. */
    fun tapKey(kind: PadKind) {
        when (kind) {
            PadKind.CLOSE -> MouseUi.on = false
            PadKind.FOLD -> { resizing = false; MouseUi.folded = true }
            PadKind.DRAWER -> MouseUi.drawerOpen = !MouseUi.drawerOpen
            PadKind.SWAP -> swapKeyboard()
            PadKind.EXPAND -> MouseUi.typingOpen = true
            PadKind.ENTER -> { press(heldKey(null)); modsUsed() }
            PadKind.ESC, PadKind.TAB, PadKind.HOME, PadKind.END, PadKind.DEL, PadKind.BACKSPACE -> { computerKey(kind); modsUsed() }
            PadKind.CUT, PadKind.COPY, PadKind.PASTE, PadKind.UNDO, PadKind.REDO, PadKind.ALL -> { editKey(kind); modsUsed() }
            else -> Unit
        }
    }

    /** Remembers how the pad stands when a finger at [raw] starts to pull the given [sides]. */
    fun startSizing(now: PadPlace, raw: Offset, sides: Int) {
        sizing.sides = sides
        sizing.from = raw
        sizing.width = now.sheet.width
        sizing.height = now.sheet.height - PadSheets.extraHeight(now.sheet.form, options(now.sheet.form, false), now.sheet.width)
        sizing.center = now.at.x + now.width / 2f
        sizing.bottom = now.at.y + now.height
        fingers[-1] = Finger(PadKind.GRIP, false, raw, SystemClock.uptimeMillis())
    }

    /** A finger on the resize frame: the sides grow from the middle, the top grows upwards, the bottom never moves. */
    fun resizeTouch(e: MotionEvent): Boolean {
        val d = density.density
        val now = place()
        if (!now.sheet.form.floating) { resizing = false; return true }
        val raw = Offset(e.rawX, e.rawY)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touches++
                fingers.clear()
                val grab = 34f * d
                var sides = 0
                if (e.x < grab) sides = sides or 1
                if (e.x > now.width - grab) sides = sides or 2
                if (e.y < grab) sides = sides or 4
                sizing.direct = false
                startSizing(now, raw, sides)
            }
            MotionEvent.ACTION_MOVE -> {
                if (sizing.sides <= 0) return true
                val form = now.sheet.form
                val o = options(form, false)
                val low = PadSheets.minimum(form)
                val usual = PadSheets.standard(form)
                val screenW = size.width / d
                val screenH = size.height / d
                val dx = (raw.x - sizing.from.x) / d
                val dy = (raw.y - sizing.from.y) / d
                var w = sizing.width
                var h = sizing.height
                if (sizing.sides and 1 != 0) w = sizing.width - 2f * dx
                if (sizing.sides and 2 != 0) w = sizing.width + 2f * dx
                if (sizing.sides and 4 != 0) h = sizing.height - dy
                w = w.coerceIn(low.w, maxOf(low.w, screenW - 4f))
                val extra = PadSheets.extraHeight(form, o, w)
                // The top stops at the top of the screen
                val room = minOf(screenH * 0.6f, sizing.bottom / d - extra)
                h = h.coerceIn(low.h, maxOf(low.h, room))
                if (sizing.sides and 3 != 0) UiSettings.padWide = PadSize.percent(w, low.w, usual.w, screenW - 4f)
                if (sizing.sides and 4 != 0) UiSettings.padTall = PadSize.percent(h, low.h, usual.h, screenH * 0.6f)
                val dim = floatingSize(form, o, false)
                val sheet = PadSheets.sheet(form, dim.w, dim.h, o)
                val x = (sizing.center - sheet.width * d / 2f).coerceIn(0f, (size.width - sheet.width * d).coerceAtLeast(0f))
                keepPlace(x, (sizing.bottom - sheet.height * d).coerceAtLeast(0f), sheet)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                touches++
                fingers.clear()
                // A tap on the middle of the frame ends resizing; lifting the finger of the long press does not
                if (sizing.sides == 0) resizing = false else if (sizing.sides > 0) UiSettings.saveMouse(context)
                if (sizing.direct) resizing = false
                sizing.direct = false
                sizing.sides = 0
            }
        }
        return true
    }

    /** The bubble of a folded pad, or the tab of a hidden one: a tap opens the pad; the bubble can also be moved. */
    fun smallTouch(e: MotionEvent): Boolean {
        val now = place()
        val raw = Offset(e.rawX, e.rawY)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touches++
                fingers.clear()
                stopWheel()
                menu = null
                fingers[-1] = Finger(PadKind.GRIP, false, raw, SystemClock.uptimeMillis())
            }
            MotionEvent.ACTION_MOVE -> {
                val f = fingers[-1] ?: return true
                val d = raw - f.last
                f.last = raw
                f.travel += hypot(d.x, d.y)
                if (now.shown == PadShown.BUBBLE && lift == 0 && f.travel > slop) {
                    val freeX = size.width - now.width
                    val freeY = size.height - now.height - 6f * density.density
                    if (freeX > 1f) UiSettings.padX = ((now.at.x + d.x) / freeX * 100f).coerceIn(0f, 100f)
                    if (freeY > 1f) UiSettings.padY = ((now.at.y + d.y) / freeY * 100f).coerceIn(0f, 100f)
                }
            }
            MotionEvent.ACTION_UP -> {
                touches++
                val f = fingers.remove(-1) ?: return true
                if (now.shown == PadShown.TAB) {
                    // The pad returns beside the edge it was hidden at
                    UiSettings.padX = if (MouseUi.tucked < 0) 0f else 100f
                    MouseUi.tucked = 0
                    UiSettings.saveMouse(context)
                } else if (f.travel < slop * 2f) {
                    MouseUi.folded = false
                    if (lift > 0) MouseUi.typingOpen = true
                } else {
                    UiSettings.saveMouse(context)
                }
            }
            MotionEvent.ACTION_CANCEL -> fingers.clear()
        }
        return true
    }

    /** All touches on the pad window. Screen (raw) positions are used because the window itself can move. */
    fun onTouch(e: MotionEvent): Boolean {
        if (resizing) return resizeTouch(e)
        val mainKind = if (UiSettings.mouseRight) PadKind.RIGHT else PadKind.LEFT
        val shift = Offset(e.rawX - e.getX(0), e.rawY - e.getY(0))
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                    fingers.clear()
                    st.twoTap = false
                    MouseUi.mods.letGo()
                    stopWheel()
                    endScroll()
                    // What a double click holds stays held, so that the pad can pull it
                    if (!st.grabbed) endDrag()
                }
                touches++
                val i = e.actionIndex
                val x = e.getX(i)
                val y = e.getY(i)
                val sheet = place().sheet
                val kind = sheet.hit(x / density.density, y / density.density)
                // The resize key is dragged straight away: left or right changes the width, up or down the height
                if (kind == PadKind.RESIZE && e.actionMasked == MotionEvent.ACTION_DOWN) {
                    menu = null
                    st.hold?.cancel()
                    val now = place()
                    startSizing(now, Offset(x, y) + shift, sides = 1 or 4)
                    sizing.direct = true
                    resizing = true
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    showPressed()
                    return true
                }
                val finger = Finger(kind, sheet.onDots(kind), Offset(x, y) + shift, SystemClock.uptimeMillis())
                kind.mod?.let { key ->
                    // The next wheel turn looks at the keys again
                    stopWheel()
                    MouseUi.mods.down(key)
                    modsChanged()
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                fingers[e.getPointerId(i)] = finger
                // Pressing the main button starts a fresh drag measurement for fingers already resting on the pad
                if (kind == mainKind) fingers.values.forEach { it.held = Offset.Zero }
                val onDots = fingers.values.filter { it.dots }
                if (finger.dots && onDots.size >= 2) {
                    endFine()
                    st.scrolling = true
                    st.repeat?.cancel()
                    st.twoTap = UiSettings.padTwoTap && onDots.size == 2 && onDots.all { it.travel < slop }
                    st.twoSince = SystemClock.uptimeMillis()
                    onDots.forEach { it.used = true; it.arrow = null }
                }
                val arrow = finger.arrow
                val repeats = kind == PadKind.DEL || kind == PadKind.BACKSPACE
                if (arrow != null || repeats) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    // Holding an arrow or a delete key repeats it
                    st.repeat?.cancel()
                    st.repeat = scope.launch {
                        delay(450L)
                        val key = arrow?.let { heldKey(it) }
                        finger.repeated = true
                        while (fingers.containsValue(finger) && (key == null || finger.arrow == arrow)) {
                            if (key != null) press(key) else computerKey(kind)
                            modsUsed()
                            delay(90L)
                        }
                    }
                } else if (kind.ordinal >= PadKind.ENTER.ordinal || kind == PadKind.SWAP || kind == PadKind.FOLD) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                if (kind == PadKind.GRIP) {
                    menu = null
                    val now = place()
                    st.pushed = now.at.x
                    // A long press on the move bar starts resizing
                    if (now.sheet.form.floating && lift == 0) {
                        st.hold?.cancel()
                        st.hold = scope.launch {
                            delay(500L)
                            if (fingers.containsValue(finger) && finger.travel < slop * 2f) {
                                fingers.clear()
                                finger.used = true
                                sizing.direct = false
                                sizing.sides = -1
                                resizing = true
                                touches++
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                say(t("Drag a side to resize", "পাশ ধরে টেনে সাইজ বদলান"))
                            }
                        }
                    }
                }
                // F4: resting one finger on the dots starts the fine pointer
                if (kind == PadKind.DOTS && UiSettings.padLoupe && fingers.values.count { it.dots } == 1 && fingers.values.none { it.kind == mainKind }) {
                    st.hold?.cancel()
                    st.hold = scope.launch {
                        delay(450L)
                        if (fingers.containsValue(finger) && finger.travel < slop && !st.scrolling) {
                            fine = true
                            finger.used = true
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            say(t("Fine pointer", "সূক্ষ্ম পয়েন্টার"))
                            showLoupe()
                        }
                    }
                }
                if (kind == PadKind.WHEEL) {
                    // A finger on the wheel stops its spin and starts a new roll
                    releaseGrab()
                    stopWheel()
                    endScroll()
                    menu = null
                    wheel.speed.start(e.eventTime)
                }
                showPressed()
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until e.pointerCount) {
                    val f = fingers[e.getPointerId(i)] ?: continue
                    val now = Offset(e.getX(i), e.getY(i)) + shift
                    val d = now - f.last
                    if (d == Offset.Zero) continue
                    f.last = now
                    f.travel += hypot(d.x, d.y)
                    if (f.dots) {
                        if (st.twoTap) {
                            if (f.travel < slop) continue
                            st.twoTap = false
                        }
                        if (f.arrow != null) {
                            // A small shake is still the key; a slide moves the pointer instead
                            if (f.travel <= slop) continue
                            f.arrow = null
                            f.used = true
                            st.repeat?.cancel()
                            showPressed()
                        }
                        // A tap still waiting to click does so before the pointer leaves
                        if (st.tapClick?.isActive == true) {
                            if (f.travel <= slop) continue
                            st.tapClick?.cancel()
                            primaryClick()
                        }
                        val count = fingers.values.count { it.dots }
                        if (st.scrolling && count >= 2) scroll(Offset(d.x / count, d.y / count))
                        else if (!st.scrolling) {
                            if (fine) {
                                movePointer(d * 0.3f)
                                showLoupe()
                                continue
                            }
                            if (f.travel > slop) st.hold?.cancel()
                            // Computer behaviour: hold the main button and move on the pad to drag or select
                            val holding = fingers.values.any { it.kind == mainKind }
                            if (!holding || st.dragging) movePointer(d)
                            else {
                                f.held += d
                                if (hypot(f.held.x, f.held.y) > dragStart) { beginDrag(); movePointer(d) }
                            }
                        }
                    } else if (f.kind == PadKind.GRIP) {
                        if (f.travel > slop * 2f) st.hold?.cancel()
                        val from = place()
                        // The pads for typing and the large pad stand where the keyboard puts them
                        if (from.sheet.form.floating && lift == 0) {
                            st.pushed += d.x
                            keepPlace(from.at.x + d.x, from.at.y + d.y, from.sheet)
                        }
                    } else if (f.kind == PadKind.WHEEL) {
                        val dp = d.y / density.density
                        wheel.speed.add(e.eventTime, dp)
                        roll(dp)
                    }
                    // A finger moving on a button does nothing: a mouse button never moves the pointer
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                touches++
                val f = fingers.remove(e.getPointerId(e.actionIndex))
                if (f != null) {
                    val short = SystemClock.uptimeMillis() - f.since < 250L
                    val arrow = f.arrow
                    val mod = f.kind.mod
                    when {
                        arrow != null -> {
                            st.repeat?.cancel()
                            f.arrow = null
                            if (!f.repeated && !f.used && f.travel < slop * 3f) {
                                press(heldKey(arrow))
                                modsUsed()
                            }
                        }
                        f.dots -> {
                            val wasFine = fine
                            endFine()
                            val last = fingers.values.none { it.dots }
                            if (st.scrolling) {
                                if (fingers.values.count { it.dots } < 2) endScroll()
                                // The finger that stays does nothing more until it is lifted
                                if (!last) st.scrolling = true
                                // F7: two fingers that tapped together are a right click
                                if (last && st.twoTap) {
                                    st.twoTap = false
                                    if (SystemClock.uptimeMillis() - st.twoSince < 350L) {
                                        st.scrolling = false
                                        secondaryClick()
                                    }
                                }
                            } else if (!f.used && f.travel < slop && short && fingers.values.none { it.kind == mainKind }) {
                                dotsTap(f.start)
                            } else if (UiSettings.padMagnet && !wasFine && !st.dragging && last && f.travel >= slop) {
                                snapPointer()
                            }
                        }
                        mod != null -> {
                            MouseUi.mods.up(mod, SystemClock.uptimeMillis(), MouseTuning.doubleClickMs(UiSettings.mouseDouble).toLong())
                            modsChanged()
                        }
                        f.kind == PadKind.WHEEL -> {
                            val speed = wheel.speed.speed(e.eventTime)
                            if (abs(speed) >= MouseWheel.FLING_START) spin(speed) else stopWheel()
                        }
                        // Released after a drag = the drag ends; otherwise it was one click
                        f.kind == mainKind -> { if (st.dragging && !st.grabbed) endDrag() else primaryClick() }
                        f.kind == PadKind.LEFT || f.kind == PadKind.RIGHT -> secondaryClick()
                        f.kind == PadKind.GRIP -> {
                            st.hold?.cancel()
                            val now = place()
                            if (f.travel >= slop && now.sheet.form.floating && lift == 0) {
                                val over = with(density) { 36.dp.toPx() }
                                // F6: pushed well over a side edge, the pad hides there
                                if (UiSettings.padTuck && st.pushed < -over) MouseUi.tucked = -1
                                else if (UiSettings.padTuck && st.pushed + now.width > size.width + over) MouseUi.tucked = 1
                                UiSettings.saveMouse(context)
                            }
                        }
                        f.kind == PadKind.DEL || f.kind == PadKind.BACKSPACE -> {
                            st.repeat?.cancel()
                            if (!f.repeated && f.travel < slop * 2f) tapKey(f.kind)
                        }
                        else -> if (f.travel < slop * 2f) tapKey(f.kind)
                    }
                }
                if (fingers.values.none { it.dots }) st.scrolling = false
                showPressed()
            }
            MotionEvent.ACTION_CANCEL -> {
                touches++
                fingers.clear()
                st.repeat?.cancel()
                st.twoTap = false
                endFine()
                st.hold?.cancel()
                MouseUi.mods.letGo()
                modsChanged()
                stopWheel()
                endScroll()
                endDrag()
                showPressed()
            }
        }
        return true
    }

    // Read here so that the pad is drawn again whenever Shift, Ctrl or Alt change
    MouseUi.modTick
    val modShown = ModKey.values().map { if (MouseUi.mods.state(it) == 0 && MouseUi.mods.held(it)) 1 else MouseUi.mods.state(it) }

    DisableSelection {
        Box(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)
                .onGloballyPositioned { origin = it.positionInRoot(); size = it.size },
        ) {
            if (size.width > 0 && tip != Offset.Unspecified) {
            // Right-click menu; a finger can use it too
            menu?.let { m ->
                Box(Modifier.fillMaxSize().pointerInput(m) { detectTapGestures { menu = null } })
                val at = (tip - m.at) / (density.density * m.scale)
                Box(
                    Modifier.offset { IntOffset(m.at.x.roundToInt(), m.at.y.roundToInt()) }
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .graphicsLayer { scaleX = m.scale; scaleY = m.scale; transformOrigin = TransformOrigin(0f, 0f) },
                ) { MouseMenu(m, m.indexAt(at.x, at.y)) { item -> menu = null; if (item.enabled) item.action() } }
            }
            // Click ripple and pointer
            val pointerDp = MouseTuning.pointerDp(UiSettings.mouseSize)
            Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = shownPart }) {
                if (flash.value < 1f) {
                    drawCircle(Color(0xFFFFB020).copy(alpha = 0.7f * (1f - flash.value)), radius = (8f + 26f * flash.value).dp.toPx(), center = tip, style = Stroke(width = 2.dp.toPx()))
                }
                // A ring round the pointer shows that something is held
                if (note != null && st.grabbed) drawCircle(Color(0xFFFFB020), radius = 14.dp.toPx(), center = tip, style = Stroke(width = 1.5.dp.toPx()))
                ring?.let { r ->
                    val grow = 3.dp.toPx()
                    drawRoundRect(
                        Color(0xFFFFB020), Offset(r.x - grow, r.y - grow), Size(r.w + grow * 2f, r.h + grow * 2f),
                        CornerRadius(14.dp.toPx()), style = Stroke(width = 2.dp.toPx()),
                    )
                }
                drawPointer(tip, pointerDp.dp.toPx())
            }
            note?.let { words ->
                Box(
                    Modifier.offset {
                        val wide = 170.dp.roundToPx()
                        IntOffset(
                            (tip.x.roundToInt() - wide / 2).coerceIn(0, (size.width - wide).coerceAtLeast(0)),
                            (tip.y.roundToInt() - 46.dp.roundToPx()).coerceAtLeast(0),
                        )
                    }.width(170.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        words, maxLines = 1,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF242424)).padding(horizontal = 10.dp, vertical = 5.dp),
                        style = TextStyle(color = Color(0xFFFFB020), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                    )
                }
            }
            // The pad is its own window, so the screen below can be touched by the pointer while fingers rest on the pad
            val now = place()
            // Text boxes leave room for the pad while the keyboard is open (or while the large pad stands in its place)
            SideEffect {
                val d = density.density
                if (lift > 0 && !MouseUi.dock) MouseUi.keyboardDp = lift / d
                MouseUi.room = when {
                    !MouseUi.on -> 0f
                    MouseUi.dock -> (dockHeight() + 4f - lift / d).coerceAtLeast(0f)
                    lift > 0 && UiSettings.padTyping <= 1 && now.shown == PadShown.PAD -> now.sheet.height + 6f
                    else -> 0f
                }
            }
            val hidden = (1f - shownPart) * (size.height - now.at.y + now.height)
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(now.at.x.roundToInt(), (now.at.y + hidden).roundToInt()),
                onDismissRequest = {
                    if (resizing) {
                        resizing = false
                        UiSettings.saveMouse(context)
                    }
                },
                properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = resizing, clippingEnabled = false),
            ) {
                // A popup window does not inherit the app's scaled screen density on its own
                CompositionLocalProvider(LocalDensity provides density) {
                    DisableSelection {
                        val widthDp = now.width / density.density
                        val heightDp = now.height / density.density
                        Box(
                            Modifier.size(widthDp.dp, heightDp.dp)
                                .pointerInteropFilter { if (now.shown == PadShown.PAD) onTouch(it) else smallTouch(it) },
                        ) {
                            Box(Modifier.graphicsLayer { alpha = if (idle && !resizing) 0.35f else 1f }) {
                                when (now.shown) {
                                    PadShown.PAD -> PadBody(
                                        now.sheet,
                                        PadLook(pressed, padTouched, wheelTurn, wheelDirection, UiSettings.wheelStyle, modShown),
                                    )
                                    PadShown.BUBBLE -> PadBubble()
                                    PadShown.TAB -> PadTab(MouseUi.tucked < 0)
                                }
                            }
                            if (resizing && now.shown == PadShown.PAD) ResizeFrame(widthDp, heightDp)
                            // The pointer stays visible when it passes under the pad
                            Canvas(Modifier.fillMaxSize()) { drawPointer(tip - Offset(now.at.x, now.at.y + hidden), pointerDp.dp.toPx()) }
                        }
                    }
                }
            }
            }
        }
    }
}
