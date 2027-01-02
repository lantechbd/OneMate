package com.lantechbd.onemate.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal

/** v0.1.454: the line of a page whose boxes show a sample: the word Demo and what to do. */
@Composable
internal fun DemoLine(
    text: String = t("The faint numbers are a sample. Tap a box and type your own.", "আবছা সংখ্যাগুলো নমুনা। বাক্সে চাপ দিয়ে নিজের সংখ্যা লিখুন।"),
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        DemoTag()
        BasicText(text, modifier = Modifier.weight(1f), style = TextStyle(color = GColors.AmberText, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
    }
}

/**
 * v0.1.454: the first value a box had. It stands there faintly when the box is emptied, so that no box ever looks dead;
 * [other] is shown by a box that started empty.
 */
@Composable
internal fun rememberSample(value: String, other: String = "0"): String {
    val first = androidx.compose.runtime.remember { arrayOf("") }
    if (first[0].isEmpty() && value.isNotEmpty()) first[0] = value
    return first[0].ifEmpty { other }
}

/**
 * v0.1.454: the faint sample that stands in the boxes of a calculator while nothing is typed, so no page looks dead. The numbers are only
 * shown (with the word Demo) and are never used, saved or sent; each one goes away as soon as its box gets a number of its own.
 *
 * One line for each calculator that starts with empty boxes: "tool@place" and a value for every box; "." keeps what the box starts with.
 */
internal object ToolDemo {
    private val TABLE: Map<String, String> = """
complex@0 3 4 1 2
complex@1 3 4 1 2
complex@2 3 4 1 2
complex@3 3 4 1 2
complex@4 1 1 4
complex@5 1 1 3
complex@6 3 4
complex@7 1 2
complex@8 3 4
complex@9 5 30
distribution@0 1.5
distribution@1 -1 1
distribution@2 0.95
distribution@3 3 10 0.5
distribution@4 3 10 0.5
distribution@5 3 4
distribution@6 3 4
number@0 360
number@1 2 3 10
number@2 2 3 15
number@3 47 5
number@4 18 24
number@5 15 200
number@6 30 200
number@7 80 100
number@8 10 500
quartic@0 1 -10 35 -50 24
finance@0 10 8 10000 0
finance@1 10 8 1000 0
finance@2 12 1 50000 0
finance@3 1 50000 -5000 0
finance@4 10 -10000 0 20000
finance@5 10000 8 3
finance@6 10000 8 12 5
finance@7 500000 9 5 12 0
finance@8 10 -10000 4000 4000 5000 0 0
finance@9 -10000 4000 4000 5000 0 0
finance@10 50000 5000 5 2
finance@11 50000 0 5 2 2
finance@12 800 25
statsplus@0 -2 2 10
statsplus@1 0.975 10
statsplus@2 0 11.07 5
statsplus@3 0.95 5
statsplus@4 0 3.5 4 20
statsplus@5 0.95 4 20
statsplus@6 3 0.2
statsplus@7 10 3 0.4
statsplus@8 2 50 10 8
statsplus@9 52 50 5 36
statsplus@10 52 50 5 16
statsplus@11 52 5 30 49 6 28
statsplus@12 18 22 0 0 20 20 0 0
statsplus@13 52 5 36 95 0
statsplus@14 45 100 95
statsplus@15 50 5 10 54 6 10 58 5 10
statsplus@16 45 100 30 100
statsplus@17 20 15 0 0 10 25 0 0 0 0 0 0 0 0 0 0
statsplus@18 20 10 15 25
statsplus@19 8 10
statsplus@20 4 4 12 15 18 20 0 0 10 11 14 16 0 0
statsplus@21 2.5 0.4 20 95
geometry@0 5 6 7
geometry@1 5 7 60
geometry@2 50 60 8
geometry@3 7
geometry@4 7 60
geometry@5 6 5
geometry@6 1 2 4 6
geometry@7 0 0 6 0 2 5
geometry@8 7
geometry@9 3.5 10
geometry@10 3 4
geometry@11 10 6 4
date@0 1 1 2027 21 2 2027
date@1 1 1 2027 100
date@2 16 12 1971
date@3 15 8 2001 1 1 2027
poly@0 1 -5 6
poly@1 1 -6 11 -6
poly@2 1 -10 35 -50 24
poly@3 1 -15 85 -225 274 -120
poly@4 1 -21 175 -735 1624 -1764 720
poly@5 1 -28 322 -1960 6769 -13132 13068 -5040
poly@6 1 -36 546 -4536 22449 -67284 118124 -109584 40320
poly@7 2 1 1 3
numth@0 3 13 7
numth@1 3 11
numth@2 36
numth@3 5 2
numth@4 12 18 0 0
eng@0 12 2
eng@1 230 10 0.8
eng@2 100 220 0 0
eng@3 10000 100
eng@4 50 100 10
eng@5 4700
eng@6 3 5000 200 800
eng@7 1450 50
eng@8 20 60 1450 50
eng@9 50000 500 1000 200
eng@10 5 3 0.15 1 2 4
eng@11 12 12 10
eng@12 1 8
eng@13 400 10 0.8
eng@14 12 10000 5000
eng@15 12 2 20
eng@16 230 1000 100 5
eng@17 5000 250 85
eng@18 101.325 22.4 25
eng@19 1.5 4186 25 100
eng@20 200 500 3 1
eng@21 0.013 0.25 0.002 0.8
eng@22 5 230 0.8 90
eng@23 20 30 230 3
eng@24 20 30 4 230
eng@25 3000 230 0.9
eng@26 400 300 500 1500 70 230
eng@27 100 8 30 10
eng@28 12 150 2 300 85 80
eng@29 10 5 25 550 48 1
eng@30 5 400 0.85 88
eng@31 50 0.7 0.95 400 50
eng@32 3000 2000 0.8 20
eng@33 10
eng@34 472
eng@35 104
eng@36 472
eng@37 4700 24
eng@38 10 47 10
eng@39 100 10 0.5
eng@42 1.5
eng@44 1 1 20 0 6000 1
eng@45 1450 100 250 400
eng@46 17 38 12.7 500 200
eng@50 10 100 4 0.05 5 3
eng@51 100 6 0
eng@54 2 50 30 0.045
eng@55 15 2 300 50 140
eng@58 6 3 240 115 70 10 2 5
eng@59 40 12 4 10
eng@60 6 3 0.3 0.4 1 2 4
eng@61 5 4 600 600 3 10 4
eng@62 60 2 10 4 5
eng@63 20 10 1.5 20 10
eng@64 1 2 1.5 1.5 100 5 135
eng@65 3000 170 250
eng@66 3000 12 0 4 0 2
eng@67 1 3 0.3 0.4 6
eng@68 1200 2 2200 10 5
eng@69 4 1 0 2 10 0
eng@70 1 100 220 330 0
eng@72 3.7 2600 4 2 1000 85
eng@244 12 1000 100 50
eng@245 12 10 100 5
eng@246 230 12 24
eng@247 5 330 0.7
eng@248 5 100 100
eng@249 12 5 22
eng@250 12 5 500
eng@251 5 70 5
eng@252 230 5
eng@253 12 3
eng@254 230 5
eng@256 5 20
elec@0 30 60 90
elec@1 10 15 30
elec@2 12 6 10 20 30
elec@3 12 100 200 100
elec@4 230 50 50 100 100
elec@5 12 1000 100 50
elec@6 12 10 100 5
elec@7 10 2 1.5 1 0.5 0.4 0.3
elec@8 10 11 9.5
elec@10 7.5 400 0.85 88
elec@11 0.75 230 50
elec@12 4 50 400 35 3 7.5
elec@14 100 80 0.8 320 1600 1.5 4
elec@15 100 230 12 0 1.1 50 2.5
elec@16 250 400 4 30 95
elec@19 230 32 10 0.4 30 20
elec@20 200 5 120 0.5 10
elec@21 20 12 15 80
elec@23 6 5 25 20
elec@25 50 70 1 0.85 400 3 12 25
elec@26 6 4 300 900 0.5 0.8 9
elec@27 5 4 3 6
elec@28 5 30 65 88 15
elec@29 50 0.35 200 0
elec@31 50 25 4.5 45 20 550
elec@33 500 6 24 80 90 12 200
elec@34 60 7.4 20 80 90 12 160
elec@38 100 132 50 0 0
elec@39 11 2 1.5 1000 600
elec@41 500 5 5 80 11 400 5
elec@42 100 400 200 5000 0.5 3000
elec@43 3 0.4 50 0 90 0 1
elec@44 12 4 20 0 100 50
elec@46 400 60 200 10 6
elec@48 50 0.8 75 0.27 100 110 400
elec@49 230 222 50 49.9 4 1.5
elcn@0 100 100 5 5 12
elcn@1 24 5 22 50 60 100 30 10
elcn@2 12 10 10 100
elcn@3 10 100 0.5 0.6 49.4 0.5
elcn@5 10 10 10 10 0
elcn@9 12 50 500 2200 2 0
elcn@11 100 12 24 65 45 85 0.5
elcn@12 10 125 40 1.5 0.5 50
elcn@14 230 50 20 12
elcn@15 2 10 1 1
elcn@16 0.3 25 1.6 10
elcn@17 50 0.5 1 1 25
elcn@18 1 0.36 0.2 35 4.5
elcn@19 50 0.2 0.2
elcn@20 325
elcn@25 433 1
elcn@26 6 50
elcn@27 2400 0.6 55
elcn@28 75 0 50 100
elcn@29 20 2 2 2400 1 0 -90
elcn@37 1 4.096 25
elcn@38 12 0 100 24 12 100
elcn@41 20 8 2500
elcn@44 1 1 1000 0.707 2000
elcn@46 100 10 1000000 0 0 1
elcn@48 1.5 20 6 15 0 1000000 50
elcn@49 5 10000 10000 1 2
elcn@50 12 12 1 300 30 0.5 0 0 0
elcn@51 100 10 200 2 50
elcn@54 4 2 2600 2 100
elcn@56 12 3 3 20 0.2
elcn@58 1 4.5 60 1
elcn@60 1 40 4 0.3 25 1.6
elcn@62 1.5 0.6 120
elcn@63 1000000 20 2
elcn@65 7 125 20 1 8 1
elcn@66 8000 1000 8 256
elcn@67 10 2
eng@41 12 5.1 20 5
eng@47 2 16 8 79 0
eng@48 12 1.75 600 75 0.2
eng@49 12 1.75
eng@52 50 0.025 0 50 -0.009 -0.025
eng@53 50 25 100 0 0
eng@56 4 2 0 0 60 0 55 40 5 45 0 0 0 0
eng@71 1000 100 0
inequality@0 1 -5 6
inequality@1 1 -5 6
inequality@2 1 -5 6
inequality@3 1 -5 6
inequality@4 1 -6 11 -6
inequality@5 1 -6 11 -6
inequality@6 1 -6 11 -6
inequality@7 1 -6 11 -6
inequality@8 1 -10 35 -50 24
inequality@9 1 -10 35 -50 24
inequality@10 1 -10 35 -50 24
inequality@11 1 -10 35 -50 24
agri@1 33 1 120 85 98
agri@2 33 1 20 15
agri@3 10 5.2 18 14
agri@4 100 88 98
agri@5 33 1 120 60 60
agri@6 50 50 25 25 0
agri@7 33 1
agri@8 1350 50 46 1050 50 21
agri@10 33 1 50 5 60
agri@11 5 1.5 110 50 33 1
agri@12 30 15 60 50 24 5
agri@14 33 1 400 16 500
agri@16 28 65 8
agri@18 160 140
agri@19 300 3 0 60
agri@20 1 12 70 450 50
agri@22 180 240 90 600
agri@23 1 10 1 2027 8
agri@24 32 75
agri@25 10 20 3.5
agri@26 70 65
agri@27 1 10 1 2027
agri@28 1 3.5 18
agri@29 33 1 2500 50 300 2.5 30
agri@30 5 30 200
agri@31 100 15 5 6 10
agri@32 3200 1000 1.9 35 95
agri@33 1000 25
agri@34 5
agri@35 1000 850 115 55
agri@36 40 25 1.5
agri@37 33 1 40 80
agri@38 1000 150 3 2
agri@39 20 3 1000
agri@40 1000 850 600 33 1
agri@41 1.5 4 80
agri@42 4 110 3 33 1
agri@43 120000 20 10 10 3000 150 600 300
agri@44 25 35 4 0.5 5 12
agri@46 6 3 4.5 100
agri@47 1200 3500 1500 2500 6000 4000 500 800 28
agri@48 20000 30000
agri@49 30 2 3 1 5
agri@50 500 25 80 10 33 1
agri@51 10 1 1 0.5 1.2 25
agri@52 1 30 25 25 1 2 1 1
agri@53 1 48 0 10 1
agri@54 15 40 1.5 120 0.5
agri@55 28 65 -2
agri@56 400 12 0
agri@58 10 80 1 300 500
agri@59 10 15 400 500 0 1
agri@60 3 1 0.5 15
agri@61 1000 20 55 5
agri@62 33 1 40 6
agri@63 33 1 60 25 35 0
agri@66 120 4500 1.3
agri@67 33 1 25 60 260 100 120 27 27 20 15000 120 500 5000 6 28
med@0 65 170 1
med@1 65 170 30 1 2
med@4 120 80 400 72
med@5 1 45 1 65
med@7 1 100 1
med@9 18 120 15
med@10 16 97 0 120 75 0 37
med@11 400 0 200 1 80 0 15 1
med@12 1 10 2026 1 1 2027
med@13 3 50 0 0 0
med@15 5 0 1 170 158
med@17 14 24
med@18 24 1 12
med@19 24 1 87 1
med@20 1 87 12 1
prog@0 202 32
prog@1 202 1 32
prog@2 202 15 3 32
prog@4 1800000000 6
prog@5 2027 1 1 0 0 0 6
prog@6 77 141 247
prog@7 217 91 60
elec@22 0.4 25 0.2 455
elec@30 60 9 5 10 8 200
elec@32 1000 200 49.5 41.5 -0.28 5 70
elec@40 100 500 0.1 1
elcn@10 12 5 2 100 30 0
elcn@45 1000 2000 3 40
elcn@64 0 -28 20 0.35 2 0 3
agri@9 46 60 0 0
agri@13 20 10 0.5 0.3 10 20
agri@15 500 1 0 16
agri@17 25 33 1 0 0
agri@57 1.8 6.2
agri@64 100 22.5 250 1 105 60
agri@65 50 200 0.6 100 4 0.5 100
agri@68 80000 6000 28 4 120000 25000 18 3 60000 1500 90 3.5
med@3 36 30 8 30
med@6 6.5 100 8 190 45 150
elec@13 230 0.5 50 12 10 80
elec@17 5000 0.2 115 76 1 1
elec@24 50 5 1 400 50 95 3 4000 10
elec@45 30 30 60 95 230 630 1 80 45
elec@47 60 6 75 10 150 24 1000 2 0 0 8
elcn@4 1000 100 0
elcn@6 16 18 4 20 0 0
elcn@7 5 100 100 100 110 1 100 1 10
elcn@8 10 10 5 5.1
elcn@13 100 12 0 2
elcn@21 10 20 30 0 0
elcn@23 10 0.5 1
elcn@39 5 10000 5000 5 1.2 470 100
elcn@47 10 1 0.5 5 2 45 100
elcn@52 12 10 30 100 20 470 48
elcn@53 1 10 50 100 1
elcn@55 12 20 18 10 2 0.5 20
elcn@57 12 25 100 8760 0.7 40 125
elcn@59 2 50 200 60
elcn@61 250 200 50 40 2 5 300 80 50 25
elcn@68 0.2 0 99.6 100 50
""".trim().lines().associate { it.substringBefore(' ') to it.substringAfter(' ') }

    private val MINUS = Regex("^-")
    private fun shown(s: String) = s.replace(MINUS, TOOL_MINUS)

    /**
     * [values]: what every box shows while it is empty (an empty list when no sample gives an answer). [whole]: the page starts without an
     * answer, so until the first number is typed all boxes show the sample, also those that start with a 0 that means "leave out".
     */
    class Demo(val values: List<String>, val whole: Boolean)

    /** The sample of calculator [place] of [tool]. */
    fun of(tool: String, place: Int, k: ToolKind): Demo {
        val n = k.labels.size
        val start = List(n) { k.defaults.getOrElse(it) { "" } }
        val whole = (0 until n).any { start[it].isBlank() && k.picks[it] == null } || !works(k, start)
        if (!whole) return Demo(start, false)
        TABLE["$tool@$place"]?.split(' ')?.let { own ->
            val v = List(n) { i -> own.getOrNull(i)?.takeIf { it != "." }?.let { shown(it) } ?: start[i] }
            if (works(k, v)) return Demo(v, true)
        }
        // A calculator without a line above: its own sample, or a number that gives an answer in the empty boxes
        sampleOf(k).let { s -> if (s.size >= n && works(k, s.take(n))) return Demo(s.take(n), true) }
        for (fill in listOf("10", "2", "1", "100", "0.5")) {
            val v = List(n) { i -> start[i].ifBlank { k.picks[i]?.firstOrNull()?.value ?: fill } }
            if (works(k, v)) return Demo(v, true)
        }
        return Demo(emptyList(), true)
    }

    /** True when the page gives a real answer for [v] (for the Ohm page the two numbers are voltage and current). */
    private fun works(k: ToolKind, v: List<String>): Boolean = try {
        val numbers = v.map { parseToolNumber(it) }
        numbers.all { it != null } && k.solve(numbers.map { it ?: BigDecimal.ZERO }).rows.isNotEmpty()
    } catch (ex: Exception) { false }
}
