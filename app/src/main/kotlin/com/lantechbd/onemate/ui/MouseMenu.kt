package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.MenuLayout

// ---------------------------------------------------------------------------------------------
// The right-click menu: a bar of editing signs, lines of commands, shortcuts to pages
// ---------------------------------------------------------------------------------------------

internal class MenuItem(val label: String, val icon: List<String>, val enabled: Boolean = true, val action: () -> Unit)

/** A group of entries drawn as a grid; [stacked] puts the sign above a small name. */
internal class MenuBlock(val items: List<MenuItem>, val columns: Int, val cellHeight: Int, val stacked: Boolean)

internal class MenuState(val at: Offset, val scale: Float, val blocks: List<MenuBlock>) {
    val items: List<MenuItem> = blocks.flatMap { it.items }
    val layout: List<MenuLayout.Block> = blocks.map { MenuLayout.Block(it.items.size, it.columns, it.cellHeight) }
    /** The entry chosen with the arrow keys, or -1. */
    var key by mutableStateOf(-1)

    /** The entry under a point given in dp from the top-left corner of the menu, or -1. */
    fun indexAt(x: Float, y: Float): Int = MenuLayout.indexAt(layout, MENU_W, x, y)

    /** Moves the key choice to the next (or earlier) entry that can be used. */
    fun step(forward: Boolean) {
        if (items.none { it.enabled }) return
        var i = key
        do {
            i = if (forward) (i + 1) % items.size else if (i <= 0) items.lastIndex else i - 1
        } while (!items[i].enabled)
        key = i
    }
}

internal const val MENU_W = 232

internal object MenuIcons {
    val Cut = listOf("M6 9a3 3 0 1 0 0-6a3 3 0 0 0 0 6z", "M6 21a3 3 0 1 0 0-6a3 3 0 0 0 0 6z", "M8.5 8L20 18", "M8.5 16L20 6")
    val Copy = listOf("M9 9h11v11H9z", "M5 15H4V4h11v1")
    val Paste = listOf("M9 3h6v4H9z", "M9 5H5v16h14V5h-4")
    val Delete = listOf("M4 7h16", "M9 7V4h6v3", "M6 7l1 14h10l1-14", "M10 11v6M14 11v6")
    val Share = listOf("M12 15V3", "M7 8l5-5 5 5", "M5 13v8h14v-8")
    val SelectAll = listOf("M4 8V4h4M16 4h4v4M20 16v4h-4M8 20H4v-4", "M8 9h8M8 12h8M8 15h8")
    val Undo = listOf("M9 14L4 9l5-5", "M4 9h10.5a5.5 5.5 0 0 1 0 11H11")
    val Redo = listOf("M15 14l5-5-5-5", "M20 9H9.5a5.5 5.5 0 0 0 0 11H13")
    val Tag = listOf("M3 12V3h9l9 9l-9 9z", "M7.5 7.5h1")
    val Rename = listOf("M4 20h4L19 9l-4-4L4 16z", "M13.5 6.5l4 4")
    val Result = listOf("M5 9h14M5 15h14")
    val Khata = listOf("M5 3h14v18H5z", "M9 8h6M9 12h6M9 16h3")
    val Sum = listOf("M18 5H6l7 7-7 7h12")
    val Clear = listOf("M4 15l9-9 7 7-7 7H9z", "M9 10l7 7", "M4 21h16")
    val History = listOf("M3 12a9 9 0 1 0 3-6.7L3 8", "M3 3v5h5", "M12 7v5l3 2")
    val Settings = listOf("M4 7h10M18 7h2M4 17h2M10 17h10", "M16 9.500a2.500 2.500 0 1 0 0-5a2.500 2.500 0 0 0 0 5z", "M8 19.500a2.500 2.500 0 1 0 0-5a2.500 2.500 0 0 0 0 5z")
    val Camera = listOf("M4 8h4l2-3h4l2 3h4v11H4z", "M12 16.500a3.500 3.500 0 1 0 0-7a3.500 3.500 0 0 0 0 7z")
    val Measure = listOf("M3 17L17 3l4 4L7 21z", "M8 12l2 2M11 9l2 2M14 6l2 2")
    val More = listOf("M6 5l6 6 6-6", "M6 13l6 6 6-6")
    val Keypad = listOf("M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h6v6h-6z")
    val Home = listOf("M3 11l9-8 9 8", "M5 9.500V21h14V9.500")
    val Hold = listOf("M12 12a1 1 0 1 0 0-0.100", "M12 18a6 6 0 1 0 0-12a6 6 0 0 0 0 12z", "M12 22a10 10 0 1 0 0-20a10 10 0 0 0 0 20z")
    val Back = listOf("M19 12H5", "M12 19l-7-7 7-7")
    val Close = listOf("M6 6l12 12M18 6L6 18")
    val PageUp = listOf("M6 11l6-6 6 6", "M6 18l6-6 6 6")
    val PageDown = listOf("M6 6l6 6 6-6", "M6 13l6 6 6-6")
}

/** Draws the menu; [hover] is the entry under the pointer. A finger may use the entries too. */
@Composable
internal fun MouseMenu(menu: MenuState, hover: Int, onPick: (MenuItem) -> Unit) {
    val card = RoundedCornerShape(14.dp)
    val line = Color(0xFF4A4A52)
    val chosen = if (menu.key >= 0) menu.key else hover
    Column(
        Modifier.width(MENU_W.dp).clip(card)
            .background(Color(0xFF242424)).padding(vertical = MenuLayout.PAD.dp),
    ) {
        var first = 0
        menu.blocks.forEachIndexed { b, block ->
            if (b > 0) Box(Modifier.fillMaxWidth().height(MenuLayout.LINE.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(1.dp).background(line))
            }
            val start = first
            for (r in 0 until menu.layout[b].rows) {
                Row(Modifier.fillMaxWidth().padding(horizontal = MenuLayout.PAD.dp).height(block.cellHeight.dp)) {
                    for (c in 0 until block.columns) {
                        val i = r * block.columns + c
                        val item = block.items.getOrNull(i)
                        if (item == null) Box(Modifier.weight(1f)) else {
                            val lit = item.enabled && start + i == chosen
                            val ink = when {
                                lit -> Color(0xFF0A0A0A)
                                item.enabled -> Color(0xFFF2F2EE)
                                else -> Color(0xFF68686E)
                            }
                            val cell = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(9.dp))
                                .background(if (lit) Color(0xFFFFB020) else Color.Transparent)
                                .pointerInput(item) { detectTapGestures { onPick(item) } }
                            if (block.stacked) Column(cell, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                SvgIcon(item.icon, 17.dp, ink, 1.9f)
                                BasicText(
                                    item.label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp),
                                    style = TextStyle(color = ink, fontSize = 9.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
                                )
                            } else Row(cell.padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                SvgIcon(item.icon, 15.dp, ink, 1.9f)
                                BasicText(
                                    item.label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 7.dp),
                                    style = TextStyle(color = ink, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
                                )
                            }
                        }
                    }
                }
            }
            first += block.items.size
        }
    }
}
