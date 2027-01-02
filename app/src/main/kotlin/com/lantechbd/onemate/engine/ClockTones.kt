package com.lantechbd.onemate.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * v0.1.454: the alarm melodies of the app. They are worked out from sums when they are needed, so no sound file (and no licence of
 * somebody else) is in the app. Every melody is one loop, 16-bit, one channel, [RATE] samples a second; its ends are silent, so the
 * loop has no click.
 */
object ClockTones {
    const val RATE = 22050

    fun make(tone: String): ShortArray = finish(
        when (tone) {
            "soft" -> soft()
            "bell" -> bell()
            "classic" -> classic()
            "digital" -> digital()
            "birds" -> birds()
            "siren" -> siren()
            else -> morning()
        },
        hard = tone == "siren",
    )

    private fun space(seconds: Double) = DoubleArray((seconds * RATE).toInt())

    /** Pitch of a note counted in half tones from A4 = 440 Hz. */
    private fun hz(half: Int): Double = 440.0 * 2.0.pow(half / 12.0)

    /** Adds one struck note: partials as (times the pitch, loudness, how fast it dies away). */
    private fun strike(out: DoubleArray, at: Double, f: Double, loud: Double, rise: Double, parts: List<Triple<Double, Double, Double>>, length: Double = 2.4) {
        val from = (at * RATE).toInt()
        val n = min((length * RATE).toInt(), out.size - from)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            var v = 0.0
            for ((k, a, d) in parts) v += a * sin(2 * PI * f * k * t) * exp(-d * t)
            out[from + i] += v * loud * (if (t < rise) t / rise else 1.0)
        }
    }

    private val WOOD = listOf(Triple(1.0, 1.0, 3.6), Triple(2.0, 0.30, 6.0), Triple(3.98, 0.16, 11.0))
    private val GLASS = listOf(Triple(1.0, 1.0, 1.5), Triple(2.0, 0.22, 2.4), Triple(3.0, 0.08, 4.0))
    private val METAL = listOf(Triple(0.5, 0.35, 0.9), Triple(1.0, 1.0, 1.3), Triple(1.2, 0.55, 1.7), Triple(1.5, 0.35, 2.1), Triple(2.0, 0.55, 2.4), Triple(2.67, 0.28, 3.4), Triple(4.1, 0.18, 5.0))

    /** A light walk up and down five notes, with a low note at the head of each bar. */
    private fun morning(): DoubleArray {
        val out = space(7.2)
        val step = 0.27
        listOf(5, 10, 12, 14, 17, 14, 12, 10, 7, 10, 12, 14, 12, 10, 7, 5, 5, 10, 14, 17, 19, 17, 14, 10).forEachIndexed { i, n -> strike(out, 0.02 + i * step, hz(n), if (i % 8 == 0) 0.9 else 0.72, 0.005, WOOD, 1.6) }
        listOf(-14, -9, -14).forEachIndexed { i, n -> strike(out, 0.02 + i * 8 * step, hz(n), 0.55, 0.02, GLASS, 2.1) }
        return out
    }

    /** Slow, long notes that swell; high enough for the small speaker of a phone. */
    private fun soft(): DoubleArray {
        val out = space(9.6)
        listOf(listOf(3, 7, 10, 15), listOf(0, 7, 12, 15), listOf(5, 8, 12, 17), listOf(2, 7, 10, 14)).forEachIndexed { bar, chord ->
            chord.forEachIndexed { i, n -> strike(out, 0.03 + bar * 2.3 + i * 0.32, hz(n), 0.6, 0.16, GLASS, 2.3) }
        }
        return out
    }

    private fun bell(): DoubleArray {
        val out = space(5.2)
        strike(out, 0.02, hz(10), 0.9, 0.003, METAL, 2.6)
        strike(out, 1.75, hz(6), 0.9, 0.003, METAL, 3.4)
        return out
    }

    /** The two bells of an old table clock with the hammer between them. */
    private fun classic(): DoubleArray {
        val out = space(2.6)
        val parts = listOf(Triple(1.0, 1.0, 16.0), Triple(1.51, 0.6, 20.0), Triple(2.32, 0.5, 26.0), Triple(3.1, 0.25, 34.0))
        var t = 0.01
        var k = 0
        while (t < 1.75) { strike(out, t, if (k % 2 == 0) 1850.0 else 2140.0, 0.8, 0.0008, parts, 0.3); t += 0.046; k++ }
        return out
    }

    private fun digital(): DoubleArray {
        val out = space(1.5)
        for (k in 0..3) {
            val from = ((0.02 + k * 0.155) * RATE).toInt()
            val n = (0.085 * RATE).toInt()
            for (i in 0 until n) {
                val t = i.toDouble() / RATE
                // The edges are rounded, a hard edge would click
                val edge = min(1.0, min(i, n - i) / (0.004 * RATE))
                out[from + i] += edge * (sin(2 * PI * 2048 * t) + 0.28 * sin(2 * PI * 4096 * t))
            }
        }
        return out
    }

    /** Birds in the morning: short whistles that bend, in small groups, from two birds. */
    private fun birds(): DoubleArray {
        val out = space(8.0)
        fun whistle(at: Double, from: Double, to: Double, length: Double, loud: Double, trill: Double = 0.0) {
            val a = (at * RATE).toInt()
            val n = min((length * RATE).toInt(), out.size - a)
            var phase = 0.0
            for (i in 0 until n) {
                val p = i.toDouble() / n
                val f = from + (to - from) * p + if (trill > 0) trill * sin(2 * PI * 28 * i / RATE) else 0.0
                phase += 2 * PI * f / RATE
                out[a + i] += loud * sin(PI * p).pow(0.7) * (sin(phase) + 0.12 * sin(2 * phase))
            }
        }
        val first = listOf(0.1, 0.34, 0.58, 2.3, 2.54, 4.6, 4.84, 5.08, 5.32)
        first.forEachIndexed { i, t -> whistle(t, 3100.0 + 120 * (i % 3), 4300.0 - 90 * (i % 2), 0.15, 0.75) }
        listOf(1.1 to 0.7, 3.3 to 0.85, 6.1 to 0.7).forEach { (t, l) -> whistle(t, 2650.0, 2900.0, l, 0.55, 260.0) }
        listOf(1.95, 4.3, 6.95, 7.2).forEach { whistle(it, 4700.0, 3300.0, 0.2, 0.5) }
        return out
    }

    /** The siren of the emergency page: a loud tone that climbs and falls, with its overtones, so it is heard far. */
    private fun siren(): DoubleArray {
        val out = space(3.0)
        var phase = 0.0
        for (i in out.indices) {
            val t = i.toDouble() / RATE
            // Up in 0.55 s, down in 0.45 s, three times a loop
            val p = t % 1.0
            val f = 750.0 + 950.0 * if (p < 0.55) p / 0.55 else (1.0 - p) / 0.45
            phase += 2 * PI * f / RATE
            out[i] = sin(phase) + 0.45 * sin(2 * phase) + 0.30 * sin(3 * phase)
        }
        return out
    }

    /** The same loudness for every melody, silent ends, and whole numbers. */
    private fun finish(x: DoubleArray, hard: Boolean = false): ShortArray {
        val top = x.maxOf { abs(it) }.coerceAtLeast(1e-6)
        val edge = (0.012 * RATE).toInt()
        val tail = (0.12 * RATE).toInt()
        return ShortArray(x.size) { i ->
            val fade = min(1.0, min(i.toDouble() / edge, (x.size - 1 - i).toDouble() / (if (hard) edge else tail)))
            (x[i] / top * fade * 0.86 * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
