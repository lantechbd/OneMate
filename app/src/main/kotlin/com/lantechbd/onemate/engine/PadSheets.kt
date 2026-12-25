package com.lantechbd.onemate.engine

import kotlin.math.hypot

/** Every shape the mouse pad can take. The first six are the floating designs the user chooses from. */
enum class PadForm {
    CLASSIC, BIG, OUTSIDE, WIDE, WINGS, DRAWER,
    /** The plain pad: left and right buttons, the wheel and the arrow area, with no key rows. */
    PLAIN,
    /** Wide and low, above the phone keyboard. */
    LOW,
    /** A slim bar above the phone keyboard. */
    MINI,
    /** Takes the place of the phone keyboard. */
    DOCK;

    val floating: Boolean get() = ordinal <= PLAIN.ordinal
}

/** Everything that can sit on a pad. */
enum class PadKind(val arrow: PadArrow? = null, val mod: ModKey? = null) {
    GRIP, CLOSE, FOLD, SWAP, EXPAND, DRAWER, RESIZE, LEFT, RIGHT, WHEEL, DOTS,
    SHIFT(mod = ModKey.SHIFT), CTRL(mod = ModKey.CTRL), ALT(mod = ModKey.ALT),
    UP(PadArrow.UP), DOWN(PadArrow.DOWN), BACK(PadArrow.LEFT), FORWARD(PadArrow.RIGHT),
    ENTER, TAB, ESC, HOME, END, DEL, BACKSPACE, CUT, COPY, PASTE, UNDO, REDO, ALL,
}

/** A place on a pad, in dp from the pad's top-left corner. */
data class PadRect(val x: Float, val y: Float, val w: Float, val h: Float) {
    fun contains(px: Float, py: Float, slack: Float = 0f): Boolean =
        px >= x - slack && px <= x + w + slack && py >= y - slack && py <= y + h + slack

    /** Distance from a point to this place (0 inside it). */
    fun distance(px: Float, py: Float): Float =
        hypot(maxOf(x - px, 0f, px - (x + w)), maxOf(y - py, 0f, py - (y + h)))

    fun overlaps(o: PadRect): Boolean = x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h
    fun moved(dy: Float) = PadRect(x, y + dy, w, h)
}

data class PadKeyAt(val kind: PadKind, val rect: PadRect)

/** The extra keys a pad carries. */
data class PadOptions(
    /** A key that folds the pad into a bubble. */
    val fold: Boolean = false,
    /** A key that swaps the phone keyboard and the pad. */
    val swap: Boolean = false,
    /** Esc, Tab, Home, End, Del and Backspace. */
    val keyRow: Boolean = false,
    /** Cut, Copy, Paste, Undo, Redo and Select all. */
    val editRow: Boolean = false,
    /** The drawer of the drawer design is open. */
    val drawerOpen: Boolean = false,
    /** A key at the top left that is dragged to change the size of a floating pad. */
    val resize: Boolean = false,
)

/** One drawn pad: its size, its background panels and its keys. Drawing and touching both read this list. */
class PadSheet(val form: PadForm, val width: Float, val height: Float, val panels: List<PadRect>, val keys: List<PadKeyAt>) {
    private val dots: PadRect? = keys.firstOrNull { it.kind == PadKind.DOTS }?.rect

    fun find(kind: PadKind): PadRect? = keys.firstOrNull { it.kind == kind }?.rect

    /** True when a key lies on the dotted area, so that a finger sliding off it still moves the pointer there. */
    fun onDots(kind: PadKind): Boolean {
        if (kind == PadKind.DOTS) return true
        val d = dots ?: return false
        return kind.arrow != null && find(kind)?.overlaps(d) == true
    }

    /** What a finger at a point is on. Empty places of the pad move it ([PadKind.GRIP]). */
    fun hit(x: Float, y: Float): PadKind {
        val real = keys.filter { it.kind != PadKind.DOTS && it.kind != PadKind.GRIP }
        real.lastOrNull { it.rect.contains(x, y) }?.let { return it.kind }
        // The small arrow keys forgive a near miss
        real.lastOrNull { it.kind.arrow != null && it.rect.contains(x, y, 5f) }?.let { return it.kind }
        if (dots?.contains(x, y) == true) return PadKind.DOTS
        // A narrow gap belongs to the nearest key
        val near = real.minByOrNull { it.rect.distance(x, y) }
        return if (near != null && near.rect.distance(x, y) <= 9f) near.kind else PadKind.GRIP
    }
}

/** A width and a height in dp. */
data class PadDim(val w: Float, val h: Float)

object PadSheets {
    const val ROW = 32f
    const val DRAWER_HEIGHT = 120f
    const val DOCK_HEIGHT = 284f

    /** The smallest size of a design (the 0 % end of the size bars). */
    fun minimum(form: PadForm): PadDim = when (form) {
        PadForm.CLASSIC -> PadDim(128f, 188f)
        PadForm.BIG -> PadDim(140f, 200f)
        PadForm.OUTSIDE -> PadDim(160f, 230f)
        PadForm.WIDE -> PadDim(290f, 186f)
        PadForm.WINGS -> PadDim(310f, 150f)
        PadForm.DRAWER -> PadDim(128f, 150f)
        PadForm.PLAIN -> PadDim(140f, 167f)
        PadForm.LOW -> PadDim(376f, 136f)
        PadForm.MINI -> PadDim(376f, 96f)
        PadForm.DOCK -> PadDim(393f, DOCK_HEIGHT)
    }

    /** The standard size of a design (the 50 % place of the size bars). */
    fun standard(form: PadForm): PadDim = when (form) {
        PadForm.CLASSIC -> PadDim(140f, 200f)
        PadForm.BIG -> PadDim(188f, 248f)
        PadForm.OUTSIDE -> PadDim(196f, 264f)
        PadForm.WIDE -> PadDim(320f, 200f)
        PadForm.WINGS -> PadDim(330f, 164f)
        PadForm.DRAWER -> PadDim(140f, 166f)
        PadForm.PLAIN -> PadDim(188f, 215f)
        else -> minimum(form)
    }

    /** How much the extra rows and the open drawer add to the height of a design. */
    fun extraHeight(form: PadForm, options: PadOptions, width: Float): Float {
        if (form == PadForm.DOCK) return 0f
        val rows = editLines(form, options, width) + keyLines(options, width)
        val drawer = if (form == PadForm.DRAWER && options.drawerOpen) DRAWER_HEIGHT else 0f
        return rows * ROW + drawer
    }

    /** The two side wings of the wings design take this much of its width; the body in the middle has the rest. */
    private const val WINGS_SIDES = 182f

    /** Lines of the edit row, which stands under the top bar. A narrow body shows it on two lines of three keys. */
    private fun editLines(form: PadForm, o: PadOptions, width: Float): Int {
        if (!o.editRow || form == PadForm.MINI) return 0
        val body = if (form == PadForm.WINGS) width - WINGS_SIDES else width
        return if (body < 170f) 2 else 1
    }

    /** Lines of the computer keys row, which stands at the bottom. */
    private fun keyLines(o: PadOptions, width: Float): Int = if (!o.keyRow) 0 else if (width < 170f) 2 else 1

    private class Builder {
        val panels = ArrayList<PadRect>()
        val keys = ArrayList<PadKeyAt>()
        fun add(kind: PadKind, x: Float, y: Float, w: Float, h: Float) { keys.add(PadKeyAt(kind, PadRect(x, y, w, h))) }
        fun panel(x: Float, y: Float, w: Float, h: Float) { panels.add(PadRect(x, y, w, h)) }
    }

    /** The move bar and the cross on top of a floating pad, with the fold and swap keys when wanted. */
    private fun Builder.top(
        left: Float, width: Float, o: PadOptions, swapAt: Float = 8f,
        leftEnd: Float = if (o.swap) swapAt + 26f else if (o.resize) swapAt + 20f else 0f,
    ) {
        // The move bar gets narrower when the keys beside it need the room
        val half = minOf(28f, width / 2f - (if (o.fold) 48f else 26f), width / 2f - leftEnd - 2f)
        add(PadKind.GRIP, left + width / 2f - half, 1f, 2f * half, 21f)
        add(PadKind.CLOSE, left + width - 24f, 3f, 18f, 18f)
        if (o.fold) add(PadKind.FOLD, left + width - 46f, 3f, 18f, 18f)
        if (o.swap) add(PadKind.SWAP, left + swapAt, 3f, 26f, 18f)
        else if (o.resize) add(PadKind.RESIZE, left + swapAt - 2f, 3f, 22f, 18f)
    }

    /** Left button, wheel and right button across a width. */
    private fun Builder.buttons(left: Float, width: Float, margin: Float, y: Float = 25f) {
        // v0.1.416: twice the gap on each side of the wheel (8 instead of 4)
        val side = width / 2f - margin - 20f
        add(PadKind.LEFT, left + margin, y, side, 46f)
        add(PadKind.RIGHT, left + width / 2f + 20f, y, side, 46f)
        add(PadKind.WHEEL, left + width / 2f - 12f, y - 3f, 24f, 52f)
    }

    /** One row of added keys across [w] from [left], broken into [lines] lines. */
    private fun Builder.row(kinds: List<PadKind>, left: Float, w: Float, top: Float, lines: Int) {
        var y = top
        val split = if (lines > 1) kinds.chunked(3) else listOf(kinds)
        for (line in split) {
            val each = (w - 16f - (line.size - 1) * 2f) / line.size
            line.forEachIndexed { i, k -> add(k, left + 8f + i * (each + 2f), y, each, 28f) }
            y += ROW
        }
    }

    private val editKinds = listOf(PadKind.CUT, PadKind.COPY, PadKind.PASTE, PadKind.UNDO, PadKind.REDO, PadKind.ALL)

    /** The computer keys row; [skip] names the keys the pad already carries elsewhere. */
    private fun Builder.keyRow(w: Float, top: Float, o: PadOptions, skip: List<PadKind> = emptyList()) {
        val kinds = listOf(PadKind.ESC, PadKind.TAB, PadKind.HOME, PadKind.END, PadKind.DEL, PadKind.BACKSPACE) - skip.toSet()
        row(kinds, 0f, w, top, keyLines(o, w))
    }

    private val barKinds = setOf(PadKind.GRIP, PadKind.CLOSE, PadKind.FOLD, PadKind.SWAP, PadKind.DRAWER, PadKind.RESIZE)

    /**
     * Puts the edit row directly under the top bar of a floating pad and moves the rest of the pad down to make room.
     * An open drawer (above [bodyTop]) stays where it is.
     */
    private fun Builder.editOnTop(form: PadForm, w: Float, bodyTop: Float, lines: Int) {
        val room = lines * ROW
        val wings = form == PadForm.WINGS
        for (i in keys.indices) {
            val k = keys[i]
            if (k.kind !in barKinds && (wings || k.rect.y >= bodyTop + 20f)) keys[i] = PadKeyAt(k.kind, k.rect.moved(room))
        }
        if (wings) {
            // The two wings stay level with the bottom of the body, which grows
            panels[0] = panels[0].moved(room)
            panels[1] = panels[1].let { PadRect(it.x, it.y, it.w, it.h + room) }
            panels[2] = panels[2].moved(room)
        } else if (form == PadForm.DRAWER) {
            val main = panels.removeAt(panels.lastIndex)
            panel(main.x, main.y, main.w, main.h + room)
        }
        row(editKinds, if (wings) 50f else 0f, if (wings) w - WINGS_SIDES else w, bodyTop + 25f, lines)
    }

    /** The pad of [form] at [w] x [h] dp; extra rows and the drawer are added to the height. */
    fun sheet(form: PadForm, w: Float, h: Float, o: PadOptions = PadOptions()): PadSheet {
        if (form == PadForm.DOCK) return dock(w, h, o)
        val b = Builder()
        when (form) {
            PadForm.CLASSIC, PadForm.BIG, PadForm.PLAIN -> {
                // The plain body has no Shift, Ctrl and Alt row: the area for the arrows runs down to the bottom edge
                val keys = form != PadForm.PLAIN
                val bottom = if (keys) h - 38f else h - 8f
                val big = w >= 160f && h >= (if (keys) 230f else 197f)
                val aw = if (big) 44f else 30f
                val ah = if (big) 22f else 20f
                val sw = if (big) 26f else 22f
                val sh = if (big) 40f else 30f
                val mid = (78f + bottom) / 2f
                b.top(0f, w, o)
                b.buttons(0f, w, 8f)
                b.add(PadKind.DOTS, 8f, 78f, w - 16f, bottom - 78f)
                b.add(PadKind.UP, w / 2f - aw / 2f, 81f, aw, ah)
                b.add(PadKind.DOWN, w / 2f - aw / 2f, bottom - ah - 3f, aw, ah)
                b.add(PadKind.BACK, 11f, mid - sh / 2f, sw, sh)
                b.add(PadKind.FORWARD, w - 11f - sw, mid - sh / 2f, sw, sh)
                if (keys) {
                    val each = (w - 20f) / 3f
                    listOf(PadKind.SHIFT, PadKind.CTRL, PadKind.ALT).forEachIndexed { i, k -> b.add(k, 8f + i * (each + 2f), h - 33f, each, 27f) }
                }
            }
            PadForm.OUTSIDE -> {
                val tall = h - 164f
                b.top(0f, w, o)
                b.buttons(0f, w, 8f)
                b.add(PadKind.UP, 36f, 78f, w - 72f, 22f)
                b.add(PadKind.DOTS, 36f, 104f, w - 72f, tall)
                b.add(PadKind.DOWN, 36f, h - 56f, w - 72f, 22f)
                b.add(PadKind.BACK, 8f, 104f, 24f, tall)
                b.add(PadKind.FORWARD, w - 32f, 104f, 24f, tall)
                val each = (w - 24f) / 3f
                listOf(PadKind.SHIFT, PadKind.CTRL, PadKind.ALT).forEachIndexed { i, k -> b.add(k, 8f + i * (each + 4f), h - 29f, each, 24f) }
            }
            PadForm.WIDE -> {
                // The move bar sits over the middle, between the two key columns
                b.top(0f, w, o, swapAt = 14f)
                val mh = (h - 41f) / 3f
                listOf(PadKind.SHIFT, PadKind.CTRL, PadKind.ALT).forEachIndexed { i, k -> b.add(k, 8f, 25f + i * (mh + 4f), 48f, mh) }
                b.buttons(62f, w - 134f, 0f)
                b.add(PadKind.DOTS, 62f, 78f, w - 134f, h - 86f)
                val u = (h - 33f) / 167f
                val x = w - 66f
                b.add(PadKind.ENTER, x, 25f, 58f, 40f * u)
                b.add(PadKind.UP, x, 25f + 44f * u, 58f, 37f * u)
                b.add(PadKind.BACK, x, 25f + 85f * u, 28f, 41f * u)
                b.add(PadKind.FORWARD, x + 30f, 25f + 85f * u, 28f, 41f * u)
                b.add(PadKind.DOWN, x, 25f + 130f * u, 58f, 37f * u)
            }
            PadForm.WINGS -> {
                val main = w - WINGS_SIDES
                val mh = (h - 24f) / 3f
                b.panel(0f, 0f, 46f, h)
                listOf(PadKind.SHIFT, PadKind.CTRL, PadKind.ALT).forEachIndexed { i, k -> b.add(k, 5f, 7f + i * (mh + 5f), 36f, mh) }
                b.panel(50f, 0f, main, h)
                b.top(50f, main, o)
                b.buttons(50f, main, 9f)
                b.add(PadKind.DOTS, 59f, 79f, main - 18f, h - 86f)
                val x = 54f + main
                b.panel(x, h - 88f, 128f, 88f)
                b.add(PadKind.UP, x + 45f, h - 82f, 38f, 36f)
                b.add(PadKind.BACK, x + 5f, h - 42f, 38f, 36f)
                b.add(PadKind.DOWN, x + 45f, h - 42f, 38f, 36f)
                b.add(PadKind.FORWARD, x + 85f, h - 42f, 38f, 36f)
            }
            PadForm.DRAWER -> {
                val shift = if (o.drawerOpen) DRAWER_HEIGHT else 0f
                if (o.drawerOpen) {
                    b.panel(0f, 0f, w, DRAWER_HEIGHT - 4f)
                    val each = (w - 16f) / 3f
                    listOf(PadKind.SHIFT, PadKind.CTRL, PadKind.ALT).forEachIndexed { i, k -> b.add(k, 6f + i * (each + 2f), 6f, each, 30f) }
                    b.add(PadKind.UP, 8f + each, 42f, each, 33f)
                    listOf(PadKind.BACK, PadKind.DOWN, PadKind.FORWARD).forEachIndexed { i, k -> b.add(k, 6f + i * (each + 2f), 77f, each, 33f) }
                }
                b.panel(0f, shift, w, h)
                val inner = Builder()
                inner.add(PadKind.DRAWER, 7f, 3f, 24f, 18f)
                inner.top(0f, w, o.copy(swap = false, resize = false), leftEnd = if (o.swap || o.resize) 54f else 31f)
                if (o.swap) inner.add(PadKind.SWAP, 34f, 3f, 20f, 18f)
                else if (o.resize) inner.add(PadKind.RESIZE, 34f, 3f, 20f, 18f)
                inner.buttons(0f, w, 9f)
                inner.add(PadKind.DOTS, 9f, 79f, w - 18f, h - 86f)
                inner.keys.forEach { b.keys.add(PadKeyAt(it.kind, it.rect.moved(shift))) }
            }
            PadForm.LOW -> {
                b.add(PadKind.GRIP, w / 2f - 12f, 1f, 56f, 21f)
                b.add(PadKind.CLOSE, w - 24f, 3f, 18f, 18f)
                if (o.fold) b.add(PadKind.FOLD, w - 46f, 3f, 18f, 18f)
                if (o.swap) b.add(PadKind.SWAP, 12f, 3f, 26f, 18f)
                // v0.1.416: twice the gap beside the wheel (4 instead of 2)
                b.add(PadKind.LEFT, 8f, 26f, 42f, 52f)
                b.add(PadKind.WHEEL, 54f, 26f, 24f, 52f)
                b.add(PadKind.RIGHT, 82f, 26f, 42f, 52f)
                listOf(PadKind.SHIFT, PadKind.CTRL, PadKind.ALT).forEachIndexed { i, k -> b.add(k, 8f + i * 39.5f, 84f, 37f, h - 92f) }
                b.add(PadKind.DOTS, 130f, 25f, w - 228f, h - 33f)
                val x = w - 92f
                b.add(PadKind.UP, x + 30f, 36f, 28f, 43f)
                b.add(PadKind.BACK, x, 83f, 28f, 45f)
                b.add(PadKind.DOWN, x + 30f, 83f, 28f, 45f)
                b.add(PadKind.FORWARD, x + 60f, 83f, 28f, 45f)
            }
            PadForm.MINI -> {
                b.add(PadKind.LEFT, 8f, 8f, 48f, 38f)
                b.add(PadKind.RIGHT, 8f, 50f, 48f, 38f)
                b.add(PadKind.DOTS, 62f, 8f, w - 216f, 80f)
                b.add(PadKind.WHEEL, w - 146f, 22f, 24f, 52f)
                val x = w - 114f
                b.add(PadKind.EXPAND, x, 8f, 33f, 38f)
                b.add(PadKind.UP, x + 37f, 8f, 34f, 38f)
                b.add(PadKind.CLOSE, x + 80f, 16f, 22f, 22f)
                b.add(PadKind.BACK, x, 50f, 33f, 38f)
                b.add(PadKind.DOWN, x + 37f, 50f, 34f, 38f)
                b.add(PadKind.FORWARD, x + 75f, 50f, 33f, 38f)
            }
            PadForm.DOCK -> Unit
        }
        val total = h + extraHeight(form, o, w)
        val drawer = if (form == PadForm.DRAWER && o.drawerOpen) DRAWER_HEIGHT else 0f
        val edit = editLines(form, o, w)
        if (edit > 0) b.editOnTop(form, w, drawer, edit)
        val rows = keyLines(o, w)
        if (rows > 0) b.keyRow(w, drawer + h - 2f + edit * ROW, o)
        if (b.panels.isEmpty()) {
            b.panel(0f, 0f, w, total)
        } else if (rows > 0) {
            if (form == PadForm.DRAWER) {
                // The main body grows to hold the extra row
                val main = b.panels.removeAt(b.panels.lastIndex)
                b.panel(main.x, main.y, main.w, main.h + rows * ROW)
            } else {
                val bodyEnd = h + edit * ROW
                b.panel(0f, bodyEnd - 4f, w, total - bodyEnd + 4f)
            }
        }
        return PadSheet(form, w, total, b.panels, b.keys)
    }

    private fun dock(w: Float, height: Float, o: PadOptions): PadSheet {
        val b = Builder()
        val edit = editLines(PadForm.DOCK, o, w)
        val rows = edit + keyLines(o, w)
        val h = maxOf(height, 126f + 70f + rows * ROW)
        b.panel(0f, 0f, w, h)
        b.add(PadKind.SWAP, 13f, 4f, 26f, 18f)
        b.add(PadKind.CLOSE, w - 26f, 4f, 18f, 18f)
        if (edit > 0) b.row(editKinds, 0f, w, 25f, edit)
        val below = edit * ROW
        b.buttons(0f, w, 8f, 28f + below)
        val dotsHeight = h - 126f - rows * ROW
        val top = 80f + below
        b.add(PadKind.DOTS, 8f, top, w - 99f, dotsHeight)
        val x = w - 85f
        val each = (dotsHeight - 8f) / 3f
        b.add(PadKind.UP, x, top, 77f, each)
        b.add(PadKind.BACK, x, top + 4f + each, 36.5f, each)
        b.add(PadKind.FORWARD, x + 40.5f, top + 4f + each, 36.5f, each)
        b.add(PadKind.DOWN, x, top + 8f + each * 2f, 77f, each)
        if (keyLines(o, w) > 0) b.keyRow(w, top + 4f + dotsHeight, o, listOf(PadKind.TAB, PadKind.DEL))
        val key = (w - 16f - 5f * 4f) / 6f
        listOf(PadKind.SHIFT, PadKind.CTRL, PadKind.ALT, PadKind.TAB, PadKind.DEL, PadKind.ENTER)
            .forEachIndexed { i, k -> b.add(k, 8f + i * (key + 4f), h - 40f, key, 34f) }
        return PadSheet(PadForm.DOCK, w, h, b.panels, b.keys)
    }
}

/** The size bars of the pad: 0 % = the smallest size, 50 % = the standard one, 100 % = the largest the screen allows. */
object PadSize {
    fun dp(percent: Float, min: Float, standard: Float, max: Float): Float {
        val p = percent.coerceIn(0f, 100f)
        val top = maxOf(max, standard)
        return if (p <= 50f) min + (standard - min) * p / 50f else standard + (top - standard) * (p - 50f) / 50f
    }

    fun percent(size: Float, min: Float, standard: Float, max: Float): Float {
        val top = maxOf(max, standard)
        val p = when {
            size >= standard -> if (top - standard < 0.5f) 50f else 50f + (size - standard) / (top - standard) * 50f
            standard - min < 0.5f -> 50f
            else -> (size - min) / (standard - min) * 50f
        }
        return p.coerceIn(0f, 100f)
    }
}

/** The places the pointer can jump to when it rests near a button. */
object PadSnap {
    /**
     * The place the pointer at ([x], [y]) belongs to: the smallest one it is inside, else the nearest within [reach].
     * Places larger than [largest] (a whole page that can be tapped) are not buttons. Null when there is none.
     */
    fun target(x: Float, y: Float, places: List<PadRect>, reach: Float, largest: Float): PadRect? {
        val buttons = places.filter { it.w > 0f && it.h > 0f && it.w * it.h <= largest }
        buttons.filter { it.contains(x, y) }.minByOrNull { it.w * it.h }?.let { return it }
        return buttons.filter { it.distance(x, y) <= reach }.minByOrNull { it.distance(x, y) }
    }
}
