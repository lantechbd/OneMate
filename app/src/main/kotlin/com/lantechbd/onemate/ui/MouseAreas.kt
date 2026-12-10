package com.lantechbd.onemate.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Marks a place where the mouse wheel does something other than scrolling up and down: with [sideways] it scrolls the row
 * left and right, with [onWheel] it gets the wheel steps itself (positive = rolled down, plus where the pointer is inside
 * the place). Only the place really under the pointer reports itself, because it must receive the wheel's first touch.
 */
internal fun Modifier.wheelArea(sideways: Boolean = false, onWheel: ((Float, Offset) -> Unit)? = null): Modifier = composed {
    val area = remember { WheelArea() }
    area.sideways = sideways
    area.onWheel = onWheel
    pointerInput(area) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (MouseUi.probing) {
                if (size.width > 0 && size.height > 0) area.at = Offset(down.position.x / size.width, down.position.y / size.height)
                MouseUi.probed = area
            }
        }
    }
}

/** A place that a double click of the mouse can take hold of, such as a bar or a handle. */
internal class GrabArea {
    var clickWaits = false
    var near: ((Offset, IntSize) -> Boolean)? = null
}

/**
 * Marks something that can be pulled: after a double click the mouse holds it, the pointer drags it, and the next click
 * drops it. With [clickWaits] a single click is sent only after the double-click time, for places where one click already
 * opens something. [near] limits the place to part of the element (local pixels and the element's size).
 * Put it on the same element that handles the drag (or one around it).
 */
internal fun Modifier.mouseGrab(clickWaits: Boolean = false, near: ((Offset, IntSize) -> Boolean)? = null): Modifier = composed {
    val area = remember { GrabArea() }
    area.clickWaits = clickWaits
    area.near = near
    pointerInput(area) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (MouseUi.probing && area.near?.invoke(down.position, size) != false) MouseUi.grabProbed = area
        }
    }
}

/** Put inside a floating box (a popup): the mouse pointer can then click it, and a click elsewhere calls [onDismiss]. */
@Composable
internal fun MousePopupTarget(onDismiss: () -> Unit) {
    val view = LocalView.current
    val dismiss by rememberUpdatedState(onDismiss)
    DisposableEffect(view) {
        val popup = MousePopup(view) { dismiss() }
        MouseUi.popups.add(popup)
        onDispose { MouseUi.popups.remove(popup) }
    }
}

/** The wheel over a block of key pages turns the page: down = next ([onStep] +1), up = previous. One page per push. */
internal fun Modifier.wheelPages(onStep: (Int) -> Unit): Modifier = composed {
    val held = remember { floatArrayOf(0f) }
    val lastTurn = remember { longArrayOf(0L) }
    wheelArea(onWheel = { dp, _ ->
        held[0] += dp
        if (kotlin.math.abs(held[0]) >= 20f) {
            val now = android.os.SystemClock.uptimeMillis()
            if (now - lastTurn[0] > 350L) {
                lastTurn[0] = now
                onStep(if (held[0] > 0f) 1 else -1)
            }
            held[0] = 0f
        }
    })
}

/**
 * A question box in its own window that the mouse can still reach: the window covers the whole screen, the box stands in the
 * middle, a tap beside it closes it, and the pointer is drawn on top.
 */
@Composable
internal fun MouseDialog(onDismiss: () -> Unit, sidePadding: Dp = 24.dp, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize()) {
            val outside = remember { MutableInteractionSource() }
            Box(Modifier.fillMaxSize().clickable(interactionSource = outside, indication = null, onClick = onDismiss))
            Box(Modifier.fillMaxSize().mouseRoom(), contentAlignment = Alignment.Center) {
                Box(Modifier.padding(horizontal = sidePadding).widthIn(max = 560.dp)) { content() }
            }
            MouseHost()
        }
    }
}

/** Keeps a tap on the box itself from reaching the closing area behind it. */
@Composable
internal fun Modifier.blockTaps(): Modifier {
    val source = remember { MutableInteractionSource() }
    return clickable(interactionSource = source, indication = null) { }
}
