package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.WebFetch
import com.lantechbd.onemate.engine.Chemistry
import com.lantechbd.onemate.engine.Elements
import com.lantechbd.onemate.engine.PubChem
import com.lantechbd.onemate.engine.Substance
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the substance search is doing or found. */
private sealed interface SubstanceState {
    object Idle : SubstanceState
    object Loading : SubstanceState
    object NotFound : SubstanceState
    object Offline : SubstanceState
    class Found(val item: Substance) : SubstanceState
}

private fun grams(x: Double): String = String.format(Locale.US, "%.3f", x)

/**
 * The Chemistry tool: balance an equation, find the molar mass of a formula (both work without internet),
 * and look a substance up in PubChem (needs internet). [onUse] sends a mass to the calculator.
 */
@Composable
internal fun ChemScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var equation by remember { mutableStateOf("") }
    var formula by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var state by remember { mutableStateOf<SubstanceState>(SubstanceState.Idle) }

    fun search() {
        val q = name.trim()
        if (q.isEmpty()) return
        state = SubstanceState.Loading
        scope.launch {
            val answer = withContext(Dispatchers.IO) { WebFetch.get(PubChem.url(q)) }
            val parsed = if (answer != null && answer.code in 200..299) PubChem.parse(answer.body) else null
            state = when {
                answer == null -> SubstanceState.Offline
                parsed != null -> SubstanceState.Found(parsed)
                else -> SubstanceState.NotFound
            }
        }
    }

    // v0.1.263: the page exports like every standard page
    val page = rememberChromePage()
    ChromePageHost(page, t("Chemistry", "রসায়ন"), header = { onExport -> ToolHeader(t("Chemistry", "রসায়ন"), onBack, toolHelp("chem"), onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on) }) {
        Row(Modifier.wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RefChip(t("Balance", "সমীকরণ মেলান"), tab == 0) { tab = 0 }
            RefChip(t("Molar mass", "মোলার ভর"), tab == 1) { tab = 1 }
            RefChip(t("Substance", "পদার্থ"), tab == 2) { tab = 2 }
        }
        Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (tab) {
                0 -> {
                    RefField(equation, { equation = it.take(200) }, "H2 + O2 -> H2O")
                    Row(Modifier.wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Fe + O2 -> Fe2O3", "C3H8 + O2 -> CO2 + H2O", "Al + HCl -> AlCl3 + H2").forEach { ex ->
                            Row(Modifier.background(GColors.Surface, androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).clickable { equation = ex }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                BasicText(ex, maxLines = 1, style = label(13, GColors.TextPrimary))
                            }
                        }
                    }
                    // v0.1.454: the equation of the hint and its answer stand there, faint, until one is typed
                    val demoOn = equation.isBlank()
                    if (demoOn) DemoLine(t("The faint equation is a sample. Type your own.", "আবছা সমীকরণটি নমুনা। নিজেরটা লিখুন।"))
                    Column(Modifier.fillMaxWidth().faint(demoOn), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val r = Chemistry.balance(equation.ifBlank { "H2 + O2 -> H2O" })
                        if (r.problem != null) {
                            RefCard { BasicText(r.problem, style = label(14, GColors.TextSecondary)) }
                        } else {
                            RefCard {
                                BasicText(
                                    r.text.orEmpty(),
                                    modifier = Modifier.clickable(enabled = !demoOn) {
                                        clipboard.setText(AnnotatedString(r.text.orEmpty()))
                                        ExportKit.saidCopied(context)
                                    },
                                    style = label(20, GColors.TextPrimary, FontWeight.Bold),
                                )
                                if (!demoOn) BasicText(t("Tap the equation to copy it", "সমীকরণে ট্যাপ করলে কপি হবে"), style = label(11, GColors.TextSecondary))
                            }
                            var left = 0.0
                            var right = 0.0
                            RefCard {
                                r.species.forEachIndexed { i, s ->
                                    val m = Chemistry.molarMass(Chemistry.parse(s).orEmpty())
                                    if (i < r.reactants) left += m * r.coefficients[i] else right += m * r.coefficients[i]
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        BasicText((if (i < r.reactants) "← " else "→ ") + Chemistry.pretty(s), style = label(14, GColors.TextPrimary))
                                        BasicText(grams(m) + " g/mol", style = label(14, GColors.TextSecondary))
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    BasicText(t("Mass left | right", "ভর বাম | ডান"), style = label(13, GColors.TextSecondary))
                                    BasicText(grams(left) + " | " + grams(right), style = label(13, GColors.TextPrimary, FontWeight.SemiBold))
                                }
                            }
                        }
                    }
                }
                1 -> {
                    RefField(formula, { formula = it.take(60) }, "Ca(OH)2")
                    val demoOn = formula.isBlank()
                    val shownFormula = formula.ifBlank { "Ca(OH)2" }
                    if (demoOn) DemoLine(t("The faint formula is a sample. Type your own, such as CuSO4·5H2O.", "আবছা সংকেতটি নমুনা। নিজেরটা লিখুন, যেমন CuSO4·5H2O।"))
                    val counts = Chemistry.parse(shownFormula)
                    if (formula.isNotBlank() && counts == null) {
                        RefCard { BasicText(t("Cannot read this formula. Use capital letters for elements, as in NaCl.", "ফর্মুলাটি পড়া যায়নি। মৌলের প্রথম অক্ষর বড় হাতের লিখুন, যেমন NaCl।"), style = label(14, GColors.TextSecondary)) }
                    }
                    if (counts != null) Column(Modifier.fillMaxWidth().faint(demoOn), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val total = Chemistry.molarMass(counts)
                        if (!demoOn) RecordHistory(t("Chemistry", "রসায়ন"), t("Molar mass", "মোলার ভর"), formula.trim(), grams(total) + " g/mol")
                        RefCard {
                            BasicText(Chemistry.pretty(shownFormula.trim()), style = label(16, GColors.TextSecondary))
                            BasicText(
                                grams(total) + " g/mol",
                                modifier = Modifier.clickable(enabled = !demoOn) { onUse(String.format(Locale.US, "%.3f", total).trimEnd('0').trimEnd('.')) },
                                style = label(26, GColors.TextPrimary, FontWeight.Bold),
                            )
                            BasicText(t("Tap the number to use it in the calculator", "সংখ্যায় ট্যাপ করলে ক্যালকুলেটরে বসবে"), style = label(11, GColors.TextSecondary))
                        }
                        RefCard {
                            counts.forEach { (symbol, n) ->
                                val el = Elements.bySymbol(symbol)
                                val part = (el?.mass ?: 0.0) * n
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    BasicText(symbol + " × " + n + "  " + (el?.name ?: ""), style = label(14, GColors.TextPrimary))
                                    BasicText(String.format(Locale.US, "%.2f", part / total * 100) + " %", style = label(14, GColors.TextSecondary))
                                }
                            }
                        }
                    }
                }
                else -> {
                    RefField(name, { name = it.take(80) }, t("Name, for example aspirin or acetic acid", "নাম লিখুন, যেমন aspirin বা acetic acid"))
                    RefButton(t("Search PubChem", "PubChem-এ খুঁজুন"), { search() }, enabled = name.isNotBlank() && state != SubstanceState.Loading)
                    when (val s = state) {
                        SubstanceState.Idle -> {
                            BasicText(t("Needs the internet. Data: PubChem (NCBI).", "ইন্টারনেট লাগে। তথ্য: PubChem (NCBI)।"), style = label(12, GColors.TextSecondary))
                            // What an answer looks like, before the first search (aspirin)
                            if (name.isBlank()) {
                                DemoLine(t("A sample answer, for aspirin. Type a name and search.", "নমুনা উত্তর, aspirin-এর। নাম লিখে খুঁজুন।"))
                                RefCard {
                                    Column(Modifier.fillMaxWidth().faint(true)) {
                                        BasicText(Chemistry.pretty("C9H8O4"), style = label(24, GColors.TextPrimary, FontWeight.Bold))
                                        BasicText("2-acetyloxybenzoic acid", style = label(14, GColors.TextSecondary))
                                        BasicText(t("Molecular weight", "আণবিক ভর") + "  180.16 g/mol", style = label(14, GColors.TextPrimary, FontWeight.SemiBold))
                                    }
                                }
                            }
                        }
                        SubstanceState.Loading -> BasicText(t("Searching…", "খোঁজা হচ্ছে…"), style = label(14, GColors.TextSecondary))
                        SubstanceState.NotFound -> RefCard { BasicText(t("Nothing found with this name. Try the common English name.", "এই নামে কিছু পাওয়া যায়নি। ইংরেজি প্রচলিত নাম লিখে দেখুন।"), style = label(14, GColors.TextSecondary)) }
                        SubstanceState.Offline -> RefCard { BasicText(t("Could not reach PubChem. Check the internet and try again. The Balance and Molar mass tabs work without internet.", "PubChem-এ পৌঁছানো যায়নি। ইন্টারনেট দেখে আবার চেষ্টা করুন। সমীকরণ ও মোলার ভর ট্যাব ইন্টারনেট ছাড়াই চলে।"), style = label(14, GColors.TextSecondary)) }
                        is SubstanceState.Found -> {
                            val sub = s.item
                            RefCard {
                                BasicText(Chemistry.pretty(sub.formula), style = label(24, GColors.TextPrimary, FontWeight.Bold))
                                if (sub.iupac.isNotBlank()) BasicText(sub.iupac, style = label(14, GColors.TextSecondary))
                            }
                            RefCard {
                                listOf(
                                    t("Molecular weight", "আণবিক ভর") to sub.weight + " g/mol",
                                    t("Exact mass", "সঠিক ভর") to sub.exactMass,
                                    "XLogP" to sub.xlogp,
                                    "PubChem CID" to sub.cid.toString(),
                                ).filter { row -> row.second.isNotBlank() && row.second != " g/mol" }.forEach { (k, v) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        BasicText(k, style = label(14, GColors.TextSecondary))
                                        BasicText(v, modifier = Modifier.padding(start = 12.dp), style = label(14, GColors.TextPrimary, FontWeight.SemiBold))
                                    }
                                }
                            }
                            if (sub.weight.toDoubleOrNull() != null) RefButton(t("Use the molecular weight", "আণবিক ভর ব্যবহার করুন"), { onUse(sub.weight) })
                            BasicText(t("Data: PubChem (NCBI)", "তথ্য: PubChem (NCBI)"), style = label(11, GColors.TextSecondary))
                        }
                    }
                }
            }
        }
    }
}
