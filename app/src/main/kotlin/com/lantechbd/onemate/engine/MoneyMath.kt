package com.lantechbd.onemate.engine

import java.time.LocalDate

/** v0.1.454 (samples E3 to E6): the sums of the Currency page: what reaches the hand, and the history of a rate. */
object MoneyMath {
    /** Sent money: [amount] at the bank's [rate], with the government's bonus of [bonus] percent on top. Gives the base, the bonus and both together. */
    fun sent(amount: Double, rate: Double, bonus: Double): Triple<Double, Double, Double> { val b = amount * rate; val x = b * bonus / 100.0; return Triple(b, x, b + x) }

    /** A job of [price]: [fee] percent goes to the marketplace, [out] is the cost of taking the money out. Gives the fee, what is left, and that at [rate]. */
    fun job(price: Double, fee: Double, out: Double, rate: Double): Triple<Double, Double, Double> { val f = price * fee / 100.0; val left = price - f - out; return Triple(f, left, left * rate) }

    /** The price a job needs so that [want] reaches the hand, or null when no price can do it. */
    fun priceFor(want: Double, fee: Double, out: Double, rate: Double): Double? = if (rate <= 0.0 || fee >= 100.0) null else (want / rate + out) / (1.0 - fee / 100.0)

    /** The days whose rates are drawn for a range of [days]: at most 31, evenly spread, the last one today. */
    fun points(today: LocalDate, days: Int): List<LocalDate> {
        val step = if (days <= 31) 1 else if (days <= 93) 3 else 12
        return generateSequence(0) { it + step }.takeWhile { it <= days }.map { today.minusDays(it.toLong()) }.toList().reversed()
    }

    /** Lines of a chart at round numbers between [low] and [high]: three to five of them. */
    fun ruler(low: Double, high: Double): List<Double> {
        val span = (high - low).takeIf { it > 0.0 } ?: return listOf(low)
        val raw = span / 4.6
        val ten = Math.pow(10.0, Math.floor(Math.log10(raw)))
        val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).map { it * ten }.first { it >= raw * 0.999 }
        val from = Math.ceil(low / step - 1e-9) * step
        return generateSequence(0) { it + 1 }.map { from + it * step }.takeWhile { it <= high + step * 1e-6 }.toList()
    }

    /** Reads one day of the history service: {"date":…,"usd":{"bdt":125.24,…}}. Gives the rates against one US dollar with the codes in capitals. */
    fun parseDay(json: String): Map<String, Double>? {
        val root = Json.parse(json) as? Map<*, *> ?: return null
        val rates = root["usd"] as? Map<*, *> ?: return null
        val out = LinkedHashMap<String, Double>()
        for ((k, v) in rates) if (k is String && v is Double && v > 0.0 && Coins.has(k.uppercase())) out[k.uppercase()] = v
        return out.takeIf { it.size > 20 }
    }

    /** The two addresses of a day of the history service. */
    fun dayUrls(d: LocalDate): List<String> = listOf(
        "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@${d.year}.${d.monthValue}.${d.dayOfMonth}/v1/currencies/usd.min.json",
        "https://$d.currency-api.pages.dev/v1/currencies/usd.min.json",
    )
}
