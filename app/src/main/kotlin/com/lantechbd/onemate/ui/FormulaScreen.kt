package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.Formula
import com.lantechbd.onemate.engine.FormulaGroup
import com.lantechbd.onemate.engine.Formulas

/**
 * The Formulas tool: headings that open and close, a search box over every formula, and the physical constants.
 * A tap on a formula copies it; a tap on a constant sends its value to the calculator through [onUse].
 */
@Composable
internal fun FormulaScreen(physics: Boolean, onBack: () -> Unit, onUse: (String) -> Unit, initialGroup: String? = null) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showConstants by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf<String?>(initialGroup) }
    PagePart(chosen.orEmpty())
    val groups: List<FormulaGroup> = if (physics && showConstants) Formulas.CONSTANTS else if (physics) Formulas.PHYSICS else Formulas.MATH
    val everything = if (physics) Formulas.PHYSICS + Formulas.CONSTANTS else Formulas.MATH
    val hits = Formulas.search(everything, query)

    fun pick(f: Formula) {
        val v = f.value
        if (v != null) onUse(v)
        else {
            clipboard.setText(AnnotatedString(f.name + ": " + f.text))
            ExportKit.saidCopied(context)
        }
    }

    @Composable
    fun Item(f: Formula) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.Surface).clickable { pick(f) }.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            BasicText(f.name, style = label(13, GColors.TextSecondary, FontWeight.SemiBold))
            BasicText(f.text, style = label(16, GColors.TextPrimary))
            if (f.value != null) BasicText(t("Tap to use the value", "মান ব্যবহার করতে ট্যাপ করুন"), style = label(11, GColors.AmberText))
        }
    }

    val shownGroup = groups.firstOrNull { it.title == chosen }
    androidx.activity.compose.BackHandler(enabled = shownGroup != null) { chosen = null }
    // v0.1.263: the page exports like every standard page
    val page = rememberChromePage()
    ChromePageHost(page, if (physics) "Physics formulas" else "Math formulas", header = { onExport ->
        ToolHeader(
            if (shownGroup != null) t(shownGroup.title, shownGroup.bn) else if (physics) t("Physics formulas", "পদার্থবিজ্ঞানের সূত্র") else t("Math formulas", "গণিতের সূত্র"),
            { if (shownGroup != null) chosen = null else onBack() }, toolHelp("formulas"),
            onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
    }) {
        CatalogSearch(query, { query = it.take(40) }, Modifier.fillMaxWidth(), t("Search a formula", "সূত্র খুঁজুন"))
        if (physics && query.isBlank() && shownGroup == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RefChip(t("Formulas", "সূত্র"), !showConstants) { showConstants = false }
                RefChip(t("Constants", "ধ্রুবক"), showConstants) { showConstants = true }
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (query.isNotBlank()) {
                if (hits.isEmpty()) BasicText(t("Nothing found", "কিছু পাওয়া যায়নি"), modifier = Modifier.padding(8.dp), style = label(14, GColors.TextSecondary))
                hits.forEach { (g, f) ->
                    BasicText(t(g.title, g.bn), modifier = Modifier.padding(start = 4.dp, top = 6.dp), style = label(12, GColors.AmberText, FontWeight.SemiBold))
                    Item(f)
                }
            } else if (shownGroup != null) {
                shownGroup.items.forEach { Item(it) }
            } else if (showConstants) {
                groups.forEach { g -> g.items.forEach { Item(it) } }
            } else {
                // The headings as tiles, three to a row, each with an icon
                groups.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { g ->
                            PageTile(Modifier.weight(1f).fillMaxHeight(), { chosen = g.title }) {
                                PageTileIcon(formulaGroupIcon(g.title))
                                PageTileName(t(g.title, g.bn))
                                BasicText(g.items.size.toString(), style = label(11, GColors.TextSecondary))
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** An outline icon for a formula heading, chosen by a word in its title. */
internal fun formulaGroupIcon(title: String): List<String> {
    val k = title.lowercase()
    fun has(vararg w: String) = w.any { k.contains(it) }
    return when {
        has("kinematic") -> listOf("M4 20L20 4", "M12 4h8v8")
        has("dynamic") -> listOf("M3 12h14M13 7l5 5-5 5")
        has("work", "energy") -> listOf("M13 2L4 14h7l-1 8 9-12h-7z")
        has("gravit") -> listOf("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M12 7v8M9 12l3 3 3-3")
        has("rotation") -> listOf("M20 12a8 8 0 1 1-2.4-5.7", "M20 4v5h-5")
        has("matter") -> listOf("M4 4h7v7H4z", "M13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z")
        has("heat", "thermo") -> listOf("M10 4a2 2 0 0 1 4 0v9a4 4 0 1 1-4 0z", "M12 9v7")
        has("wave", "sound") -> listOf("M2 12c2-6 4-6 6 0s4 6 6 0 4-6 6 0")
        has("optic") -> listOf("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z", "M12 2v3M12 19v3M2 12h3M19 12h3")
        has("magnet") -> listOf("M6 3v8a6 6 0 0 0 12 0V3", "M6 7h3M15 7h3")
        has("ac circuit") -> listOf("M2 12h4l2-5 4 10 4-10 2 5h4")
        has("electric") -> listOf("M13 2L4 14h7l-1 8 9-12h-7z")
        has("modern", "atom", "nuclear") -> listOf("M12 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4z", "M7 7a7 7 0 0 0 0 10M17 7a7 7 0 0 1 0 10")
        has("algebra") -> listOf("M5 9h14M5 15h14", "M10 4L8 20")
        has("coordinate") -> listOf("M4 20h16M4 20V4", "M7 16l5-6 4 3 4-7")
        has("geometry") -> listOf("M12 4l9 16H3z")
        has("trigonom") -> listOf("M4 19h16M4 19L16 7", "M9 19a5 5 0 0 0-1.5-3.5")
        has("calculus") -> listOf("M9 4c-2 0-3 1-3 3v10c0 2-1 3-3 3M5 11h5")
        has("statistic", "probab") -> listOf("M4 20h16M7 20v-7M12 20V6M17 20v-10")
        has("vector", "matri") -> listOf("M8 4H5v16h3M16 4h3v16h-3")
        has("series", "complex") -> listOf("M4 20h16M12 4v16", "M12 12l5-5")
        else -> listOf("M6 3h9l4 4v14H6z", "M14 3v5h5M9 13h7M9 17h7")
    }
}
