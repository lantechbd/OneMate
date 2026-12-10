package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** The keyboard keys of the mouse pad that stay "pressed" for another action. */
enum class ModKey { SHIFT, CTRL, ALT }

/** The four arrow keys of the mouse pad. */
enum class PadArrow { UP, DOWN, LEFT, RIGHT }

/**
 * Shift, Ctrl and Alt of the mouse pad. One tap arms a key for the next action only, a second quick tap locks it, one more
 * tap lets it go. A key held with a finger while something else is done works like on a real keyboard.
 */
class Modifiers {
    private val state = IntArray(3)
    private val held = BooleanArray(3)
    private val usedWhileHeld = BooleanArray(3)
    private val tappedAt = LongArray(3)

    /** 0 = off, 1 = for the next action, 2 = locked. */
    fun state(key: ModKey): Int = state[key.ordinal]
    fun held(key: ModKey): Boolean = held[key.ordinal]
    fun active(key: ModKey): Boolean = held[key.ordinal] || state[key.ordinal] > 0

    fun down(key: ModKey) {
        held[key.ordinal] = true
        usedWhileHeld[key.ordinal] = false
    }

    fun up(key: ModKey, now: Long, doubleMs: Long) {
        val i = key.ordinal
        if (!held[i]) return
        held[i] = false
        // Held while something was done: it was a held key, not a tap
        if (usedWhileHeld[i]) { state[i] = 0; return }
        if (state[i] == 0) {
            state[i] = 1
            tappedAt[i] = now
        } else if (state[i] == 1 && now - tappedAt[i] <= doubleMs) {
            state[i] = 2
        } else {
            state[i] = 0
        }
    }

    /** An action (click, arrow, Enter, wheel turn) has just used the keys. */
    fun used() {
        for (i in 0..2) {
            if (held[i]) usedWhileHeld[i] = true
            if (state[i] == 1) state[i] = 0
        }
    }

    /** The fingers left without a proper lift. */
    fun letGo() { held.fill(false) }

    fun clear() {
        state.fill(0)
        held.fill(false)
        usedWhileHeld.fill(false)
    }
}

/** Cursor moves of the arrow keys in a calculation. */
object TextKeys {
    private fun isNumber(c: Char) = c.isDigit() || c == '.' || c == ','

    /** The new cursor place. With [byNumber] (Ctrl) the cursor jumps past a whole number. */
    fun move(text: String, cursor: Int, forward: Boolean, byNumber: Boolean): Int {
        val at = cursor.coerceIn(0, text.length)
        if (!byNumber) return (at + if (forward) 1 else -1).coerceIn(0, text.length)
        var i = at
        if (forward) {
            while (i < text.length && !isNumber(text[i])) i++
            while (i < text.length && isNumber(text[i])) i++
        } else {
            while (i > 0 && !isNumber(text[i - 1])) i--
            while (i > 0 && isNumber(text[i - 1])) i--
        }
        return i
    }

    private val NUMBER = Regex("[−-]?[0-9][0-9,]*(\\.[0-9]+)?")

    /**
     * The sum of picked pieces of text, each holding one number. Commas only group digits and a leading minus sign counts.
     * Null when fewer than two numbers are found.
     */
    fun sum(pieces: List<String>): String? {
        val numbers = pieces.mapNotNull { piece ->
            NUMBER.find(piece.trim())?.value?.replace(",", "")?.replace('−', '-')?.toBigDecimalOrNull()
        }
        if (numbers.size < 2) return null
        val total = numbers.fold(BigDecimal.ZERO) { a, b -> a + b }
        return if (total.signum() == 0) "0" else total.stripTrailingZeros().toPlainString().replace('-', '−')
    }
}

/** Places of the entries of the right-click menu: blocks stacked top to bottom, each a grid of equal cells. */
object MenuLayout {
    /** [count] entries in [columns] columns of cells [cellHeight] high. */
    data class Block(val count: Int, val columns: Int, val cellHeight: Int) {
        val rows: Int get() = (count + columns - 1) / columns
    }

    const val PAD = 6
    const val LINE = 9

    fun height(blocks: List<Block>): Int = PAD * 2 + blocks.sumOf { it.rows * it.cellHeight } + (blocks.size - 1).coerceAtLeast(0) * LINE

    /** The entry (counted through all blocks) under a point of a menu [width] wide, or -1. */
    fun indexAt(blocks: List<Block>, width: Int, x: Float, y: Float): Int {
        val inner = width - PAD * 2
        if (x < PAD || x >= PAD + inner) return -1
        var top = PAD.toFloat()
        var before = 0
        for ((n, block) in blocks.withIndex()) {
            if (n > 0) top += LINE
            val bottom = top + block.rows * block.cellHeight
            if (y >= top && y < bottom) {
                val row = ((y - top) / block.cellHeight).toInt()
                val column = ((x - PAD) / (inner.toFloat() / block.columns)).toInt().coerceIn(0, block.columns - 1)
                val index = row * block.columns + column
                return if (index < block.count) before + index else -1
            }
            top = bottom
            before += block.count
        }
        return -1
    }
}
