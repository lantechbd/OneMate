package com.lantechbd.onemate.engine

import java.util.Random

/** One picture of a sorting run: the numbers, the two places being looked at, and the counts so far. */
class AlgoStep(val data: IntArray, val a: Int, val b: Int, val note: String, val compares: Int, val moves: Int)

/** Catalog P28: step lists of classic sorting methods, to be shown as moving bars. */
object AlgoSteps {
    val NAMES = listOf("Bubble", "Selection", "Insertion", "Quick", "Merge")
    private const val MAX_STEPS = 4000

    fun random(n: Int, seed: Long): IntArray {
        val r = Random(seed); val v = IntArray(n) { it + 1 }
        for (i in n - 1 downTo 1) { val j = r.nextInt(i + 1); val t = v[i]; v[i] = v[j]; v[j] = t }
        return v
    }

    private class Rec(input: IntArray) {
        val arr = input.copyOf(); val steps = ArrayList<AlgoStep>(); var cmp = 0; var mv = 0
        fun snap(a: Int, b: Int, note: String) { if (steps.size < MAX_STEPS) steps += AlgoStep(arr.copyOf(), a, b, note, cmp, mv) }
        fun less(i: Int, j: Int): Boolean { cmp++; snap(i, j, "compare"); return arr[i] < arr[j] }
        fun swap(i: Int, j: Int) { val t = arr[i]; arr[i] = arr[j]; arr[j] = t; mv++; snap(i, j, "swap") }
    }

    /** All the pictures of sorting [input] with method [kind] (an index of [NAMES]); the last one is the sorted array. */
    fun run(kind: Int, input: IntArray): List<AlgoStep> {
        val r = Rec(input); val n = input.size
        r.snap(-1, -1, "start")
        when (kind) {
            0 -> for (i in 0 until n - 1) { var swapped = false; for (j in 0 until n - 1 - i) if (r.less(j + 1, j)) { r.swap(j, j + 1); swapped = true }; if (!swapped) break }
            1 -> for (i in 0 until n - 1) { var m = i; for (j in i + 1 until n) if (r.less(j, m)) m = j; if (m != i) r.swap(i, m) }
            2 -> for (i in 1 until n) { var j = i; while (j > 0 && r.less(j, j - 1)) { r.swap(j, j - 1); j-- } }
            3 -> {
                fun qs(lo: Int, hi: Int) {
                    if (lo >= hi) return
                    var p = lo
                    for (j in lo until hi) if (r.less(j, hi)) { if (p != j) r.swap(p, j); p++ }
                    if (p != hi) r.swap(p, hi)
                    qs(lo, p - 1); qs(p + 1, hi)
                }
                qs(0, n - 1)
            }
            else -> {
                fun ms(lo: Int, hi: Int) {
                    if (lo >= hi) return
                    val mid = (lo + hi) / 2; ms(lo, mid); ms(mid + 1, hi)
                    val left = r.arr.copyOfRange(lo, mid + 1); val right = r.arr.copyOfRange(mid + 1, hi + 1)
                    var i = 0; var j = 0; var k = lo
                    while (i < left.size && j < right.size) {
                        r.cmp++
                        if (left[i] <= right[j]) { r.arr[k] = left[i]; i++ } else { r.arr[k] = right[j]; j++ }
                        r.mv++; r.snap(k, -1, "write"); k++
                    }
                    while (i < left.size) { r.arr[k] = left[i]; i++; r.mv++; r.snap(k, -1, "write"); k++ }
                    while (j < right.size) { r.arr[k] = right[j]; j++; r.mv++; r.snap(k, -1, "write"); k++ }
                }
                ms(0, n - 1)
            }
        }
        // Whatever the cap cut off, the last picture is the finished result
        val sorted = input.sortedArray()
        if (r.steps.isEmpty() || !r.steps.last().data.contentEquals(sorted)) r.steps += AlgoStep(sorted, -1, -1, "done", r.cmp, r.mv)
        else r.steps += AlgoStep(sorted, -1, -1, "done", r.cmp, r.mv)
        return r.steps
    }
}
