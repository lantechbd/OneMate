package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.RoundingMode

/** v0.1.454 (sample E1): numbers in words: Bangla with lakh and crore, English with thousand and million. */
object NumberWords {
    private val BN = ("শূন্য এক দুই তিন চার পাঁচ ছয় সাত আট নয় দশ এগারো বারো তেরো চৌদ্দ পনেরো ষোলো সতেরো আঠারো উনিশ বিশ " +
        "একুশ বাইশ তেইশ চব্বিশ পঁচিশ ছাব্বিশ সাতাশ আটাশ উনত্রিশ ত্রিশ একত্রিশ বত্রিশ তেত্রিশ চৌত্রিশ পঁয়ত্রিশ ছত্রিশ সাঁইত্রিশ আটত্রিশ উনচল্লিশ চল্লিশ " +
        "একচল্লিশ বিয়াল্লিশ তেতাল্লিশ চুয়াল্লিশ পঁয়তাল্লিশ ছেচল্লিশ সাতচল্লিশ আটচল্লিশ উনপঞ্চাশ পঞ্চাশ একান্ন বায়ান্ন তিপ্পান্ন চুয়ান্ন পঞ্চান্ন ছাপ্পান্ন সাতান্ন আটান্ন উনষাট ষাট " +
        "একষট্টি বাষট্টি তেষট্টি চৌষট্টি পঁয়ষট্টি ছেষট্টি সাতষট্টি আটষট্টি উনসত্তর সত্তর একাত্তর বাহাত্তর তিয়াত্তর চুয়াত্তর পঁচাত্তর ছিয়াত্তর সাতাত্তর আটাত্তর উনআশি আশি " +
        "একাশি বিরাশি তিরাশি চুরাশি পঁচাশি ছিয়াশি সাতাশি আটাশি উননব্বই নব্বই একানব্বই বিরানব্বই তিরানব্বই চুরানব্বই পঁচানব্বই ছিয়ানব্বই সাতানব্বই আটানব্বই নিরানব্বই").split(' ')
    private val EN = "zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen".split(' ')
    private val TENS = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    /** A whole number in Bangla words: ১২৫২৫ = বারো হাজার পাঁচশ পঁচিশ. */
    fun bangla(n: Long): String {
        if (n < 0) return "ঋণাত্মক " + bangla(-n)
        if (n == 0L) return BN[0]
        val out = ArrayList<String>()
        if (n >= 10_000_000L) { out.add(bangla(n / 10_000_000L) + " কোটি") }
        val r = (n % 10_000_000L).toInt()
        if (r / 100_000 > 0) out.add(BN[r / 100_000] + " লাখ")
        if (r % 100_000 / 1000 > 0) out.add(BN[r % 100_000 / 1000] + " হাজার")
        if (r % 1000 / 100 > 0) out.add(BN[r % 1000 / 100] + "শ")
        if (r % 100 > 0) out.add(BN[r % 100])
        return out.joinToString(" ")
    }

    /** A whole number in English words: 12525 = twelve thousand five hundred twenty-five. */
    fun english(n: Long): String {
        if (n < 0) return "minus " + english(-n)
        if (n < 20) return EN[n.toInt()]
        fun small(x: Int): String {
            val parts = ArrayList<String>()
            if (x >= 100) parts.add(EN[x / 100] + " hundred")
            val t = x % 100
            if (t in 1..19) parts.add(EN[t]) else if (t >= 20) parts.add(TENS[t / 10] + if (t % 10 > 0) "-" + EN[t % 10] else "")
            return parts.joinToString(" ")
        }
        val out = ArrayList<String>()
        var rest = n
        for ((size, word) in listOf(1_000_000_000_000_000L to "quadrillion", 1_000_000_000_000L to "trillion", 1_000_000_000L to "billion", 1_000_000L to "million", 1000L to "thousand")) {
            if (rest >= size) { out.add(small((rest / size).toInt()) + " " + word); rest %= size }
        }
        if (rest > 0) out.add(small(rest.toInt()))
        return out.joinToString(" ")
    }

    /** An amount of money in words, or an empty text when it is too large. Small coins are named when [coin] has a name for them, else the digits after the point are read one by one. */
    fun money(value: Double, coin: Coin, bn: Boolean): String {
        if (value.isNaN() || Math.abs(value) >= 1e15) return ""
        val places = if (coin.parts == 1000) 3 else 2
        val v = BigDecimal.valueOf(value).setScale(places, RoundingMode.HALF_UP).abs()
        val whole = v.toBigInteger().toLong()
        val rest = v.subtract(BigDecimal(whole)).movePointRight(places).toInt()
        val name = if (bn) coin.word else unit(coin, whole == 1L && rest == 0)
        val sign = if (value < 0 && (whole > 0 || rest > 0)) (if (bn) "ঋণাত্মক " else "minus ") else ""
        val w: (Long) -> String = { if (bn) bangla(it) else english(it) }
        val text = when {
            rest == 0 -> w(whole) + " " + name
            coin.parts > 0 -> (if (whole > 0) w(whole) + " " + name + " " else "") + w(rest.toLong()) + " " + if (bn) coin.partBn else coin.partEn
            else -> {
                val digits = rest.toString().padStart(places, '0').trimEnd('0')
                w(whole) + (if (bn) " দশমিক " else " point ") + digits.map { if (bn) BN[it - '0'] else EN[it - '0'] }.joinToString(" ") + " " + name
            }
        }
        return (sign + text).let { if (bn) it else it.replaceFirstChar { c -> c.uppercase() } }
    }

    /** The English name inside a sentence: taka, dollars, riyals. */
    fun unit(coin: Coin, one: Boolean): String {
        val last = coin.en.substringAfterLast(' ').lowercase()
        return if (one || last in listOf("taka", "yen", "yuan", "won", "baht", "ringgit", "dong", "rand", "ngultrum", "kyat", "kip", "real", "som", "birr", "sol", "vatu", "tala", "kina", "loti", "lilangeni", "euro")) (if (last == "euro" && !one) "euros" else last) else last + "s"
    }

    /** 1,25,251.90 in Bangla (lakh and crore), 125,251.90 in English. [digits] is the plain number in English digits. */
    fun group(digits: String, bn: Boolean): String {
        val minus = digits.startsWith("-")
        val body = digits.removePrefix("-")
        val whole = body.substringBefore('.')
        val rest = if ('.' in body) "." + body.substringAfter('.') else ""
        val text = if (whole.length <= 3) whole else if (bn) whole.dropLast(3).reversed().chunked(2).joinToString(",").reversed() + "," + whole.takeLast(3) else whole.reversed().chunked(3).joinToString(",").reversed()
        val all = (if (minus) "-" else "") + text + rest
        return if (bn) all.map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("") else all
    }

    /** An amount with its commas: two places, more for very small ones, three for the dinars that have a thousand parts. */
    fun amount(value: Double, bn: Boolean, places: Int = 2): String {
        val a = Math.abs(value)
        val p = if (a == 0.0 || a >= 1.0) places else if (a >= 0.01) maxOf(places, 4) else 6
        var text = BigDecimal.valueOf(value).setScale(p, RoundingMode.HALF_UP).toPlainString()
        // Places that were only added for a small amount go again when they are empty: 0.5000 is 0.50
        while (p > places && text.endsWith("0") && text.length - text.indexOf('.') - 1 > places) text = text.dropLast(1)
        return group(text, bn)
    }
}
