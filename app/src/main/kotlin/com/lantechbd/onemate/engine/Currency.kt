package com.lantechbd.onemate.engine

/** Exchange rates against one base currency, and the time they were published (seconds since 1970). */
class CurrencyRates(val base: String, val rates: Map<String, Double>, val updated: Long)

/** Reads the answer of the open exchange-rate service and converts money with it. */
object Currency {
    /** Address of the free rate list (one request gives every currency, against USD). */
    const val URL = "https://open.er-api.com/v6/latest/USD"

    /** Reads the answer; gives null when it is not a successful rate list. */
    fun parse(json: String): CurrencyRates? {
        val root = Json.parse(json) as? Map<*, *> ?: return null
        if (root["result"] != "success") return null
        val raw = root["rates"] as? Map<*, *> ?: return null
        val rates = LinkedHashMap<String, Double>()
        for ((k, v) in raw) if (k is String && v is Double && v > 0.0) rates[k] = v
        if (rates.isEmpty()) return null
        val base = (root["base_code"] as? String) ?: "USD"
        val time = (root["time_last_update_unix"] as? Double)?.toLong() ?: 0L
        return CurrencyRates(base, rates, time)
    }

    /** Amount in [from] shown in [to], or null when a code is unknown. */
    fun convert(rates: CurrencyRates, amount: Double, from: String, to: String): Double? {
        val a = rates.rates[from] ?: return null
        val b = rates.rates[to] ?: return null
        return amount / a * b
    }

    /** Amount converted with a rate typed by the person: 1 [from] = [rate] [to]. */
    fun convertManual(amount: Double, rate: Double): Double = amount * rate

    /** Names of the common currencies; the others are shown by their code. */
    val NAMES: Map<String, String> = mapOf(
        "USD" to "US Dollar", "EUR" to "Euro", "GBP" to "British Pound", "JPY" to "Japanese Yen", "CNY" to "Chinese Yuan",
        "INR" to "Indian Rupee", "BDT" to "Bangladeshi Taka", "PKR" to "Pakistani Rupee", "LKR" to "Sri Lankan Rupee", "NPR" to "Nepalese Rupee",
        "AED" to "UAE Dirham", "SAR" to "Saudi Riyal", "QAR" to "Qatari Riyal", "KWD" to "Kuwaiti Dinar", "OMR" to "Omani Rial", "BHD" to "Bahraini Dinar",
        "MYR" to "Malaysian Ringgit", "SGD" to "Singapore Dollar", "THB" to "Thai Baht", "IDR" to "Indonesian Rupiah", "PHP" to "Philippine Peso", "VND" to "Vietnamese Dong",
        "KRW" to "South Korean Won", "HKD" to "Hong Kong Dollar", "TWD" to "New Taiwan Dollar", "AUD" to "Australian Dollar", "NZD" to "New Zealand Dollar",
        "CAD" to "Canadian Dollar", "CHF" to "Swiss Franc", "SEK" to "Swedish Krona", "NOK" to "Norwegian Krone", "DKK" to "Danish Krone", "PLN" to "Polish Zloty",
        "CZK" to "Czech Koruna", "HUF" to "Hungarian Forint", "RON" to "Romanian Leu", "TRY" to "Turkish Lira", "RUB" to "Russian Ruble", "UAH" to "Ukrainian Hryvnia",
        "ILS" to "Israeli Shekel", "EGP" to "Egyptian Pound", "ZAR" to "South African Rand", "NGN" to "Nigerian Naira", "KES" to "Kenyan Shilling", "MAD" to "Moroccan Dirham",
        "BRL" to "Brazilian Real", "MXN" to "Mexican Peso", "ARS" to "Argentine Peso", "CLP" to "Chilean Peso", "COP" to "Colombian Peso", "PEN" to "Peruvian Sol",
        "AFN" to "Afghan Afghani", "IRR" to "Iranian Rial", "IQD" to "Iraqi Dinar", "JOD" to "Jordanian Dinar", "MMK" to "Myanmar Kyat", "KHR" to "Cambodian Riel",
    )

    /** The codes worth showing first. */
    val POPULAR = listOf("USD", "EUR", "GBP", "BDT", "INR", "AED", "SAR", "JPY", "CNY", "AUD", "CAD", "MYR", "SGD")
}
