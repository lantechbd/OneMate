package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.Element
import com.lantechbd.onemate.engine.Elements
import com.lantechbd.onemate.engine.ToolFmt
import java.math.BigDecimal

/** One colour for each family of elements, in the order of [Elements.CATEGORIES]. */
private val FAMILY_COLORS = listOf(
    Color(0xFFFF8A80), Color(0xFFFFB74D), Color(0xFF81D4FA), Color(0xFFA5D6A7), Color(0xFFD4E157),
    Color(0xFF80DEEA), Color(0xFFF48FB1), Color(0xFFCE93D8), Color(0xFFFFF176), Color(0xFFBCAAA4),
)

private val TILE_TEXT = Color(0xFF111111)

/** Where an element sits in the drawn table: row 1 to 7 are the periods, 8 and 9 the lanthanides and actinides. */
private fun rowOf(e: Element): Int = if (e.group > 0) e.period else if (e.category == 8) 8 else 9

private fun colOf(e: Element): Int = when {
    e.group > 0 -> e.group
    e.category == 8 -> 3 + (e.z - 57)
    else -> 3 + (e.z - 89)
}

/**
 * The periodic table: a table that scrolls in both directions, a search box, and a card with the facts of the element
 * that is tapped. [onUse] sends the atomic mass to the calculator; [onBack] closes the tool.
 */
@Composable
internal fun PeriodicScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Element?>(null) }
    val zoom = rememberZoomState()
    val byPosition = remember { Elements.ALL.associateBy { rowOf(it) * 100 + colOf(it) } }
    val search = query.trim().lowercase()
    val found = if (search.isEmpty()) emptyList() else Elements.ALL.filter {
        it.name.lowercase().contains(search) || it.symbol.lowercase() == search || it.z.toString() == search
    }

    BackHandler(enabled = selected != null) { selected = null }
    Box(Modifier.fillMaxSize().background(GColors.Background).pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }) {
        Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolHeader(t("Periodic table", "পর্যায় সারণি"), onBack, toolHelp("periodic"), onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
            CatalogSearch(query, { query = it.take(30) }, Modifier.fillMaxWidth(), t("Search by name, symbol or number", "নাম, প্রতীক বা নম্বর দিয়ে খুঁজুন"))
            if (search.isNotEmpty()) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (found.isEmpty()) BasicText(t("Nothing found", "কিছু পাওয়া যায়নি"), modifier = Modifier.padding(8.dp), style = label(14, GColors.TextSecondary))
                    found.forEach { e ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.Surface).clickable { selected = e }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Tile(e, 44)
                            Column(Modifier.weight(1f)) {
                                BasicText(e.name, style = label(16, GColors.TextPrimary, FontWeight.SemiBold))
                                BasicText(massText(e), style = label(12, GColors.TextSecondary))
                            }
                        }
                    }
                }
            } else {
                // Family colours: a row that slides sideways
                Row(Modifier.wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Elements.CATEGORIES.forEachIndexed { i, name ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(FAMILY_COLORS[i]))
                            BasicText(t(name, Elements.CATEGORIES_BN[i]), maxLines = 1, style = label(11, GColors.TextSecondary))
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                Box(Modifier.fillMaxSize().pinchZoom(zoom).verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())) {
                    Column(Modifier.zoomScale(zoom.scale), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (row in 1..9) {
                            if (row == 8) Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                for (col in 1..18) {
                                    val e = byPosition[row * 100 + col]
                                    if (e != null) Tile(e, 40, Modifier.clickable { selected = e }) else Spacer(Modifier.width(40.dp).height(46.dp))
                                }
                            }
                        }
                    }
                }
                ZoomBar(zoom, Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 2.dp))
                }
            }
        }

        val e = selected
        if (e != null) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { selected = null })
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(GColors.Surface)
                    .clickable(enabled = false) {}.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Tile(e, 64)
                    Column(Modifier.weight(1f)) {
                        BasicText(e.name, style = label(22, GColors.TextPrimary, FontWeight.Bold))
                        BasicText(t(Elements.CATEGORIES[e.category], Elements.CATEGORIES_BN[e.category]), style = label(13, GColors.TextSecondary))
                    }
                }
                Fact(t("Atomic number", "পারমাণবিক সংখ্যা"), e.z.toString())
                Fact(t("Atomic mass", "পারমাণবিক ভর"), massText(e))
                Fact(t("Period", "পর্যায়"), e.period.toString())
                Fact(t("Group", "শ্রেণি"), if (e.group > 0) e.group.toString() else t("f-block", "f-ব্লক"))
                Fact(t("Electron configuration", "ইলেকট্রন বিন্যাস"), Elements.configuration(e.z))
                if (e.unstable) BasicText(t("The mass is the mass number of the longest-lived isotope.", "ভরটি সবচেয়ে দীর্ঘস্থায়ী আইসোটোপের ভর সংখ্যা।"), style = label(11, GColors.TextSecondary))
                RefButton(t("Use the mass in the calculator", "ভরটি ক্যালকুলেটরে বসান"), { onUse(massNumber(e)); selected = null })
                RefButton(t("Close", "বন্ধ করুন"), { selected = null }, filled = false)
            }
        }
    }
}

private fun massNumber(e: Element): String = ToolFmt.clean(BigDecimal(e.mass.toString())).toPlainString()

private fun massText(e: Element): String = massNumber(e) + (if (e.unstable) " *" else "") + " g/mol"

@Composable
private fun Fact(name: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        BasicText(name, style = label(14, GColors.TextSecondary))
        BasicText(value, modifier = Modifier.padding(start = 12.dp), style = label(14, GColors.TextPrimary, FontWeight.SemiBold))
    }
}

/** A square for one element: the number small in the corner, the symbol large. */
@Composable
private fun Tile(e: Element, size: Int, modifier: Modifier = Modifier) {
    Box(
        modifier.width(size.dp).height((size * 1.15f).dp).clip(RoundedCornerShape(6.dp)).background(FAMILY_COLORS[e.category]),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(e.z.toString(), modifier = Modifier.align(Alignment.TopStart).padding(start = 3.dp, top = 2.dp), style = label(if (size >= 60) 11 else 8, TILE_TEXT))
        BasicText(e.symbol, style = label(if (size >= 60) 26 else if (size >= 44) 18 else 15, TILE_TEXT, FontWeight.Bold))
    }
}
