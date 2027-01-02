package com.lantechbd.onemate.engine

/** v0.1.457: the sums and addresses behind the donation page. */
object DonateMath {
    /** The amounts of the page in taka and in dollars: tea, snacks, dinner, a trip. */
    val TAKA = listOf(50L, 100L, 250L, 500L)
    val DOLLAR = listOf(1L, 3L, 5L, 10L)

    /** The least amount that can be given. */
    const val LEAST = 1L

    /** What the user types: only digits, no zeros in front, never longer than seven digits. */
    fun typed(now: String, key: String): String = when (key) {
        "<" -> now.dropLast(1)
        "AC", "CE" -> ""
        else -> (now + key).filter { it in '0'..'9' }.trimStart('0').take(7)
    }

    fun amount(text: String): Long? = text.toLongOrNull()?.takeIf { it >= LEAST }

    /** A phone number of Bangladesh as it is typed into a wallet: 11 digits, or null when it is none. */
    fun number(text: String): String? {
        val d = text.filter { it in '0'..'9' }.let { if (it.length == 13 && it.startsWith("880")) it.drop(2) else it }
        // Rocket writes one more digit at the end
        return d.takeIf { it.startsWith("01") && it.length in 11..12 }
    }

    /** The number with small gaps, easier to read: "01712-345678". */
    fun shown(number: String): String = if (number.length > 5) number.take(5) + "-" + number.drop(5) else number

    /** The address of the donation page of the website with the amount in it, or null when [template] is not a safe https address. */
    fun address(template: String, amount: Long, method: String): String? {
        val t = template.trim()
        if (!t.startsWith("https://") || t.any { it.isWhitespace() } || t.length < 12) return null
        val clean = method.filter { it in 'a'..'z' }
        if ("{amount}" in t) return t.replace("{amount}", amount.toString()).replace("{method}", clean)
        return t.replace("{method}", clean) + (if ('?' in t) "&" else "?") + "amount=" + amount
    }
}
