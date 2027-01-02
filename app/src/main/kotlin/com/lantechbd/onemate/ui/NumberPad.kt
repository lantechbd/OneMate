package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/*
 * v0.1.333 (item 51): the number keypad of the tools opens in every box that takes a number, in place of the phone keyboard.
 * A box uses it with three lines: rememberNumberPad(), readOnly + Modifier.numberPadFocus() on its BasicTextField (so the
 * phone keyboard stays shut) and NumberPadHost() beside the field (the keypad itself, in a window at the bottom of the
 * screen, so it also works inside dialogs).
 */

/** True for the keyboard types that take a number only. */
internal fun isNumberKeyboard(keyboard: KeyboardType): Boolean = keyboard == KeyboardType.Number || keyboard == KeyboardType.Decimal

/** Whether one number box is the one being typed in. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal class NumberPadState {
    /** v0.1.457: moves the page, so the box is not covered by the keypad. */
    internal val near = BringIntoViewRequester()
    internal var tall = 0
    var focused by mutableStateOf(false)
    /** Where the box stands on the screen; tells which of several boxes is the last one. */
    internal var at = Offset.Zero
}

@Composable
internal fun rememberNumberPad(): NumberPadState = remember { NumberPadState() }

/** Follows the focus of a number box; the keypad is shown while it has focus. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal fun Modifier.numberPadFocus(state: NumberPadState, enabled: Boolean): Modifier =
    if (!enabled) this else this.onFocusChanged { state.focused = it.isFocused }
        .onGloballyPositioned { state.at = it.positionInRoot(); state.tall = it.size.height }
        .bringIntoViewRequester(state.near)
        // v0.1.354.3: a touch on a number box is noted (without taking it), so the root does not close the keypad for it
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                KeypadGuard.touched()
            }
        }

/**
 * v0.1.354.2: a tap on an empty place anywhere in the app closes the open number keypad. The root of the app calls [closeAll];
 * a keypad that is not focus-based (the Lab keypad, the tools page keypad) adds its own closer while it is open.
 */
internal object KeypadGuard {
    private val closers = ArrayList<() -> Unit>()
    fun add(closer: () -> Unit) { closers.add(closer) }
    fun remove(closer: () -> Unit) { closers.remove(closer) }
    fun closeAll() { closers.toList().forEach { it() } }

    /** Counts the touches that belong to a number box: the root closes the keypad only for a tap that did not touch one. */
    var stamp = 0
        private set
    fun touched() { stamp++ }

    /**
     * v0.1.396.1: the number boxes on the screen. The root drops the focus only while one of them is being typed in; before,
     * it dropped it after every tap, so a text box (every search box, names, notes) lost the cursor and the keyboard the
     * moment it was tapped.
     */
    private val pads = HashSet<NumberPadState>()
    fun addPad(state: NumberPadState) { pads.add(state) }
    fun removePad(state: NumberPadState) { pads.remove(state) }
    fun anyPadFocused(): Boolean = pads.any { it.focused }

    /** v0.1.457: true while the keypad of a number box is shown; a page then has as much empty room at its end, so its last box can be moved up. */
    var shown by mutableStateOf(false)

    /** v0.1.457: true when no other number box stands below [state] or to the right of it; its keypad then has "Done" in place of "Next". */
    fun isLast(state: NumberPadState): Boolean = pads.none { it !== state && (it.at.y > state.at.y + 8f || (Math.abs(it.at.y - state.at.y) <= 8f && it.at.x > state.at.x)) }
}

/**
 * v0.1.446.1: a touch on the keys of a keypad is noted like a touch on a number box. The root closes the keypad for every
 * tap that touched no number box, and the keys were not counted, so the keypad closed after every digit that was typed.
 */
internal fun Modifier.keypadTouch(): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        KeypadGuard.touched()
    }
}

/** The keypad sits on the bottom edge of the window, as wide as the window. */
internal object BottomEdgePosition : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset =
        IntOffset(0, windowSize.height - popupContentSize.height)
}

/**
 * v0.1.457 (samples OneMate-Keypad-1 and 2): the keypad of a page whose boxes are no text fields (Currency, Convert, Equation, Matrix and so
 * on). The page opens without it; a tap on a box ([padBox]) brings it from the bottom edge. It goes away with the arrow at its top right, with
 * the key Done, with Back and with a tap beside it.
 */
internal class PadSwitch {
    var open by mutableStateOf(false)
}

@Composable
internal fun rememberPadSwitch(): PadSwitch = remember { PadSwitch() }

/** A box that is typed in with the keypad of [pad]; [onTap] tells the page which box it is. The one being typed in ([on]) is scrolled into view. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.padBox(pad: PadSwitch, on: Boolean = true, onTap: () -> Unit): Modifier {
    val near = remember { BringIntoViewRequester() }
    val now = on && pad.open
    LaunchedEffect(now) { if (now) { kotlinx.coroutines.delay(90L); near.bringIntoView() } }
    return this.bringIntoViewRequester(near).keypadTouch().clickable { onTap(); pad.open = true }
}

/** Back and a tap beside the keypad close it. */
@Composable
private fun PadCloser(pad: PadSwitch) {
    BackHandler(true) { pad.open = false }
    androidx.compose.runtime.DisposableEffect(pad) {
        val closer: () -> Unit = { pad.open = false }
        KeypadGuard.add(closer)
        onDispose { KeypadGuard.remove(closer) }
    }
}

/** The keypad as the last part of a page that is as tall as the screen: the room above it gets smaller, so nothing lies hidden under it. */
@Composable
internal fun PadDock(pad: PadSwitch, content: @Composable () -> Unit) {
    if (!pad.open) return
    PadCloser(pad)
    Box(Modifier.fillMaxWidth().keypadTouch()) { NumPadLook.Sheet(bleed = 16.dp, inner = 16.dp, bottom = 0.dp, onClose = { pad.open = false }, content = content) }
}

/** The keypad over the foot of a page that scrolls as a whole; the page gets as much empty room at its end, so all of it can be scrolled up. */
@Composable
internal fun PadPopup(pad: PadSwitch, content: @Composable () -> Unit) {
    if (!pad.open) return
    PadCloser(pad)
    AppPopup(popupPositionProvider = BottomEdgePosition, properties = PopupProperties(focusable = false, clippingEnabled = false)) {
        Box((if (WhiteLook.on) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().background(GColors.Background).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp)).keypadTouch()) {
            NumPadLook.Sheet(bleed = 0.dp, inner = 16.dp, bottom = 22.dp, onClose = { pad.open = false }, content = content)
        }
    }
    Spacer(Modifier.height(250.dp))
}

/** The keypad of the app for a page that keeps its numbers as plain texts: [onKey] gets "0".."9", ".", "<", "CE" or "AC" (see [typed]). */
@Composable
internal fun PlainKeys(last: Boolean, onNext: () -> Unit, onKey: (String) -> Unit) {
    ToolKeypadCompact(
        onDigit = onKey, onDot = { onKey(".") }, onBack = { onKey("<") }, onNext = onNext, onClearAll = { onKey("AC") }, onClearField = { onKey("CE") }, last = last,
    )
}

/**
 * The keypad of one number box. [value] and [onChange] are the text of the box; [allowDot] is false for whole-number boxes.
 * Next moves to the next box, or closes the keypad when there is none; back also closes it.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun NumberPadHost(state: NumberPadState, enabled: Boolean, value: String, onChange: (String) -> Unit, allowDot: Boolean, signed: Boolean = false) {
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(state.focused) { if (state.focused) keyboard?.hide() }
    androidx.compose.runtime.DisposableEffect(state) {
        KeypadGuard.addPad(state)
        onDispose { KeypadGuard.removePad(state) }
    }
    if (!enabled || !state.focused) return
    val focus = LocalFocusManager.current
    val text = rememberUpdatedState(value)
    val change = rememberUpdatedState(onChange)
    BackHandler(true) { focus.clearFocus() }
    // v0.1.457: with no number box after this one the large key says Done and closes the keypad
    val last = KeypadGuard.isLast(state)
    androidx.compose.runtime.DisposableEffect(state) { KeypadGuard.shown = true; onDispose { KeypadGuard.shown = false } }
    // The box and the height of the keypad under it are brought into view together
    val room = with(LocalDensity.current) { 275.dp.toPx() }
    LaunchedEffect(state) { kotlinx.coroutines.delay(60L); state.near.bringIntoView(Rect(0f, 0f, 1f, state.tall + room)) }
    AppPopup(popupPositionProvider = BottomEdgePosition, properties = PopupProperties(focusable = false, clippingEnabled = false)) {
        // v0.1.384: the light look draws its own sheet (rounded top, grip line) around the keypad
        Box(if (WhiteLook.on) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().background(GColors.Background).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp)) {
            NumPadLook.Sheet(bleed = 0.dp, inner = 16.dp, bottom = 22.dp, onClose = { focus.clearFocus() }) { ToolKeypadCompact(
                onDigit = { d -> change.value(ToolEdit.digit(text.value, d)) },
                // A box for whole numbers has the key 00 where the point stands in the others
                onDot = { change.value(if (allowDot) ToolEdit.dot(text.value) else ToolEdit.digit(ToolEdit.digit(text.value, "0"), "0")) },
                dotLabel = if (allowDot) "." else "00", last = last,
                onBack = { change.value(ToolEdit.back(text.value)) },
                onNext = { if (last || !focus.moveFocus(FocusDirection.Next)) focus.clearFocus() },
                onClearAll = { change.value("") },
                onClearField = { change.value("") },
                onSign = if (signed) ({ change.value(ToolEdit.sign(text.value)) }) else null,
            ) }
        }
    }
}
