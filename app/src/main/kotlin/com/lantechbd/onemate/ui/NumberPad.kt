package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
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
internal class NumberPadState {
    var focused by mutableStateOf(false)
}

@Composable
internal fun rememberNumberPad(): NumberPadState = remember { NumberPadState() }

/** Follows the focus of a number box; the keypad is shown while it has focus. */
internal fun Modifier.numberPadFocus(state: NumberPadState, enabled: Boolean): Modifier =
    if (!enabled) this else this.onFocusChanged { state.focused = it.isFocused }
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
 * The keypad of one number box. [value] and [onChange] are the text of the box; [allowDot] is false for whole-number boxes.
 * Next moves to the next box, or closes the keypad when there is none; back also closes it.
 */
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
    Popup(popupPositionProvider = BottomEdgePosition, properties = PopupProperties(focusable = false, clippingEnabled = false)) {
        // v0.1.384: the light look draws its own sheet (rounded top, grip line) around the keypad
        Box(if (WhiteLook.on) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().background(GColors.Background).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp)) {
            NumPadLook.Sheet(bleed = 0.dp, inner = 16.dp, bottom = 22.dp) { ToolKeypadCompact(
                onDigit = { d -> change.value(ToolEdit.digit(text.value, d)) },
                onDot = { if (allowDot) change.value(ToolEdit.dot(text.value)) },
                onBack = { change.value(ToolEdit.back(text.value)) },
                onNext = { if (!focus.moveFocus(FocusDirection.Next)) focus.clearFocus() },
                onClearAll = { change.value("") },
                onClearField = { change.value("") },
                onSign = if (signed) ({ change.value(ToolEdit.sign(text.value)) }) else null,
            ) }
        }
    }
}
