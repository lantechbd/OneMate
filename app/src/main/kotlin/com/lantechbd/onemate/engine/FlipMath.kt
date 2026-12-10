package com.lantechbd.onemate.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Geometry of the extra keypad-change animations (the page turn itself is in [PageTurn]). Every animation is described for
 * a forward change (a swipe to the left); a backward change is the mirror picture. All places are in pixels of the part of
 * the screen that changes ([w] x [h]) and [p] runs from 0 (old keypad) to 1 (new keypad).
 */
object FlipMath {
    const val PAGE = 0
    const val SWEEP = 1
    const val WAVE = 2
    const val TILES = 3
    const val CUBE = 4
    const val CARDS = 5
    const val DUST = 6
    const val MAX = DUST

    /** True for the animations that draw the new keypad themselves, so a picture of it is needed. */
    fun needsNewPicture(style: Int): Boolean = style == TILES || style == CUBE || style == CARDS

    /** The size unit of the drawings: 1 on a keypad 720 pixels wide held upright. */
    fun unit(w: Float, h: Float): Float = min(w, h * 0.72f) / 720f

    fun smooth(t: Float): Float {
        val k = t.coerceIn(0f, 1f)
        return k * k * (3f - 2f * k)
    }

    /** Zero at both ends, one in the middle. */
    fun arch(p: Float): Float = if (p <= 0f || p >= 1f) 0f else sin(PI.toFloat() * p)

    fun mirror(x: Float, w: Float, forward: Boolean): Float = if (forward) x else w - x

    // ---------------------------------------------------------------- T1 light sweep
    const val SWEEP_SLANT = 0.16f

    fun sweepLift(p: Float): Float = arch(p).pow(0.45f)

    /** Where the line of light crosses the height [y] (forward). It starts beyond the right side and ends beyond the left. */
    fun sweepEdge(p: Float, y: Float, w: Float, h: Float): Float {
        val spare = max(110f * unit(w, h), SWEEP_SLANT * h / 2f + 4f)
        return w + spare - p * (w + 2f * spare) + SWEEP_SLANT * (y - h / 2f)
    }

    // ---------------------------------------------------------------- T2 liquid wave
    /** The front of the wave at height [y]; it bulges where the finger is ([fingerY]). */
    fun waveEdge(p: Float, y: Float, w: Float, h: Float, fingerY: Float): Float {
        val s = arch(p)
        val u = unit(w, h)
        val d = (y - fingerY) / (215f * u)
        return w * (1f - p) - 210f * u * s * exp(-d * d) + 17f * u * s * sin(y / (66f * u) + 13f * p)
    }

    /** The width of the coloured body behind the front. */
    fun waveBand(p: Float, y: Float, w: Float, h: Float): Float {
        val u = unit(w, h)
        return 62f * u * arch(p) * (0.75f + 0.25f * sin(y / (95f * u) - 9f * p))
    }

    /** The front of the thin see-through wave that runs ahead. */
    fun waveAhead(p: Float, y: Float, w: Float, h: Float, fingerY: Float): Float {
        val u = unit(w, h)
        val s = arch(p)
        return waveEdge(p, y, w, h, fingerY) - 40f * u * s - 22f * u * s * sin(y / (48f * u) - 20f * p)
    }

    // ---------------------------------------------------------------- T3 key tiles
    fun tileColumns(w: Float, h: Float): Int = if (w > h) 7 else 4
    fun tileRows(w: Float, h: Float): Int = if (w > h) 4 else 7

    private const val TILE_ACROSS = 0.345f
    private const val TILE_DOWN = 0.216f

    fun tileDelay(column: Int, row: Int, columns: Int, rows: Int, forward: Boolean): Float {
        val c = if (forward) columns - 1 - column else column
        return TILE_ACROSS * c / (columns - 1) + TILE_DOWN * row / (rows - 1)
    }

    /** How far (0..1) the tile with this delay has turned. */
    fun tileTime(p: Float, delay: Float): Float = ((p - delay) / (1f - TILE_ACROSS - TILE_DOWN)).coerceIn(0f, 1f)

    /** The turned shape of a tile: the four corners TL, TR, BR, BL (x, y pairs) of a tile of [bw] x [bh] centred on (cx, cy). */
    fun tileQuad(t: Float, cx: Float, cy: Float, bw: Float, bh: Float, forward: Boolean): FloatArray {
        val angle = PI.toFloat() * smooth(t)
        val lift = sin(angle)
        val half = max(1.2f, bw / 2f * abs(cos(angle)))
        val near = bh / 2f * (1f + 0.2f * lift)
        val far = bh / 2f * (1f - 0.14f * lift)
        val first = angle < PI.toFloat() / 2f
        var left = if (first) far else near
        var right = if (first) near else far
        if (!forward) left = right.also { right = left }
        return floatArrayOf(cx - half, cy - left, cx + half, cy - right, cx + half, cy + right, cx - half, cy + left)
    }

    // ---------------------------------------------------------------- T4 cube
    /** The corners (TL, TR, BR, BL) of the old and of the new side of the turning cube. */
    fun cubeFaces(p: Float, w: Float, h: Float, forward: Boolean): Pair<FloatArray, FloatArray> {
        val k = p.coerceIn(0f, 1f)
        val a = PI.toFloat() / 2f * k
        val half = w / 2f
        val camera = 2.1f * w
        val zoom = 1f - 0.17f * arch(k)
        fun point(x: Float, y: Float, z: Float): Pair<Float, Float> {
            val s = camera / (z + half + camera) * zoom
            return (w / 2f + x * s) to (h / 2f + y * s)
        }
        fun old(x: Float, y: Float) = point(x * cos(a) - half * sin(a), y, -x * sin(a) - half * cos(a))
        fun new(across: Float, y: Float): Pair<Float, Float> {
            val u = across - half
            return point(half * cos(a) + u * sin(a), y, -half * sin(a) + u * cos(a))
        }
        val top = -h / 2f
        val bottom = h / 2f
        fun quad(c: List<Pair<Float, Float>>): FloatArray {
            // A backward turn mirrors the places but not the picture, so left and right corners change over
            val q = if (forward) c else listOf(c[1], c[0], c[3], c[2]).map { (w - it.first) to it.second }
            return floatArrayOf(q[0].first, q[0].second, q[1].first, q[1].second, q[2].first, q[2].second, q[3].first, q[3].second)
        }
        return quad(listOf(old(-half, top), old(half, top), old(half, bottom), old(-half, bottom))) to
            quad(listOf(new(0f, top), new(w, top), new(w, bottom), new(0f, bottom)))
    }

    // ---------------------------------------------------------------- T5 cards
    /** How one card lies: [shift] sideways, [angle] in degrees (clockwise), [light] 0..1, [radius] of the corners, [rim] 0..1. */
    class Card(val scale: Float, val shift: Float, val angle: Float, val light: Float, val radius: Float, val rim: Float)

    fun newCard(p: Float, w: Float, h: Float, forward: Boolean): Card {
        val e = smooth(p)
        val u = unit(w, h)
        val side = if (forward) 1f else -1f
        return Card(0.80f + 0.20f * e, side * 46f * u * (1f - e), 0f, 0.30f + 0.70f * e, 52f * u * (1f - e), 0.55f * arch(p))
    }

    fun oldCard(p: Float, w: Float, h: Float, forward: Boolean): Card {
        val k = p.coerceIn(0f, 1f)
        val u = unit(w, h)
        val side = if (forward) -1f else 1f
        return Card(
            1f - 0.2f * smooth(k * 1.6f), side * k.pow(1.35f) * w * 1.18f, side * 8f * sin(PI.toFloat() * k / 2f), 1f,
            52f * u * min(1f, k * 4f), min(1f, arch(k) * 1.4f),
        )
    }

    // ---------------------------------------------------------------- T6 light dust
    const val DUST_ACROSS = 48
    private const val DUST_SPREAD = 0.66f
    private const val DUST_JITTER = 0.09f
    const val DUST_LIFE = 0.25f

    /** A repeatable number from 0 up to (not including) 1 for the item [index]; [salt] picks another row of numbers. */
    fun random(index: Int, salt: Int): Float {
        var v = index * 374761393 + salt * 668265263
        v = (v xor (v ushr 13)) * 1274126177
        v = v xor (v ushr 16)
        return ((v ushr 8) and 0xFFFFFF) / 16777216f
    }

    /** The earliest moment a speck at [across] (0 left .. 1 right) can leave. */
    fun dustEarliest(across: Float, forward: Boolean): Float = (if (forward) 1f - across else across) * DUST_SPREAD

    fun dustStart(across: Float, random: Float, forward: Boolean): Float = dustEarliest(across, forward) + random * DUST_JITTER

    fun dustLatest(across: Float, forward: Boolean): Float = dustEarliest(across, forward) + DUST_JITTER

    /** The age of a speck: 0 or less = still part of the old picture, 1 or more = gone. */
    fun dustAge(p: Float, start: Float): Float = if (p >= 1f) 1f else (p - start) / DUST_LIFE
}
