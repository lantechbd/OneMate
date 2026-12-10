package com.lantechbd.onemate.ui

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.positionInRoot
import com.lantechbd.onemate.engine.PadArrow
import com.lantechbd.onemate.engine.TextKeys

// ---------------------------------------------------------------------------------------------
// The arrow keys, Shift, Ctrl, Alt and Enter of the mouse pad
// ---------------------------------------------------------------------------------------------

/** One key press of the mouse pad: an arrow, or Enter when [arrow] is null, with the keys held along. */
internal data class MouseKeyPress(val arrow: PadArrow?, val shift: Boolean, val ctrl: Boolean, val alt: Boolean)

/**
 * Something that takes the pad's keys itself. Ordinary text boxes need nothing: they receive real keyboard events, as from a
 * computer keyboard. A page that is not a text box (a future table of cells, for example) registers here with [MouseKeyHandler].
 */
internal fun interface MouseKeyTarget {
    /** True when the key was used. */
    fun onKey(key: MouseKeyPress): Boolean
}

/** Registers [onKey] while this is composed; the newest registration is asked first. */
@Composable
internal fun MouseKeyHandler(onKey: (MouseKeyPress) -> Boolean) {
    val latest by rememberUpdatedState(onKey)
    DisposableEffect(Unit) {
        val target = MouseKeyTarget { latest(it) }
        MouseUi.keyTargets.add(target)
        onDispose { MouseUi.keyTargets.remove(target) }
    }
}

/** The caret of an editable calculator text: [raw] is the text it moves in, [shown] turns a raw place into a place on screen. */
internal class TextCursor(val raw: String, val at: Int, val move: (Int) -> Unit, val shown: (Int) -> Int)

internal object PadKeyboard {
    /** True while a text box is being typed in. */
    fun typing(view: View): Boolean = view.rootView.findFocus()?.onCheckIsTextEditor() == true

    fun code(arrow: PadArrow?): Int = when (arrow) {
        PadArrow.UP -> KeyEvent.KEYCODE_DPAD_UP
        PadArrow.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
        PadArrow.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
        PadArrow.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
        null -> KeyEvent.KEYCODE_ENTER
    }

    /** Sends one key, down and up, to the window the mouse is in. */
    fun send(view: View, code: Int, shift: Boolean = false, ctrl: Boolean = false, alt: Boolean = false) {
        var meta = 0
        if (shift) meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        if (ctrl) meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        if (alt) meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        val now = SystemClock.uptimeMillis()
        for (action in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
            view.rootView.dispatchKeyEvent(
                KeyEvent(now, now, action, code, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD),
            )
        }
    }

    fun share(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        runCatching { context.startActivity(Intent.createChooser(send, null)) }
    }
}

/** The finished lines now on the calculator, top to bottom. */
private fun historyTexts(): List<MouseText> = MouseUi.texts
    .filter { it.enter != null && it.coords?.isAttached == true }
    .sortedBy { it.coords?.positionInRoot()?.y ?: 0f }

/**
 * The pad's keys on the calculator display: left and right move the caret (Ctrl: a whole number, Shift: select), up and
 * down go through the finished lines, Enter loads the chosen line or works like "=".
 */
internal fun calculatorKey(key: MouseKeyPress): Boolean {
    val chosen = MouseUi.selection?.target
    when (key.arrow) {
        null -> {
            val load = chosen?.enter
            if (load != null) {
                MouseUi.selection = null
                load()
            } else {
                MouseUi.calc?.equals?.invoke()
            }
        }
        PadArrow.LEFT, PadArrow.RIGHT -> {
            val target = MouseUi.texts.lastOrNull { it.keys != null } ?: return true
            val caret = target.keys ?: return true
            val next = TextKeys.move(caret.raw, caret.at, key.arrow == PadArrow.RIGHT, key.ctrl)
            if (key.shift) {
                val old = MouseUi.selection?.takeIf { it.target === target }
                val anchor = if (old != null) MouseUi.anchor.takeIf { it == old.start || it == old.end } ?: old.start
                else caret.shown(caret.at)
                val here = caret.shown(next).coerceIn(0, target.text.length)
                MouseUi.anchor = anchor
                MouseUi.selection = if (here == anchor) null else MouseSel(target, minOf(anchor, here), maxOf(anchor, here))
            } else {
                MouseUi.selection = null
            }
            caret.move(next)
        }
        PadArrow.UP, PadArrow.DOWN -> {
            val lines = historyTexts()
            if (lines.isEmpty()) return true
            val now = lines.indexOfFirst { it === chosen }
            val next = if (key.arrow == PadArrow.UP) {
                if (now < 0) lines.lastIndex else (now - 1).coerceAtLeast(0)
            } else {
                if (now < 0) return true else now + 1
            }
            val line = lines.getOrNull(next)
            if (line == null) {
                MouseUi.selection = null
            } else {
                MouseUi.selection = MouseSel(line, 0, line.text.length)
                val c = line.coords ?: return true
                val top = c.positionInRoot().y
                MouseUi.reveal?.invoke(top, top + c.size.height)
            }
        }
    }
    return true
}
