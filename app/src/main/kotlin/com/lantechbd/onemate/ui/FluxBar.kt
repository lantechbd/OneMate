package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * v0.1.403 (sample E161): the floating menu bar of the light look, after the side rail of the Flux Studio design: a white
 * card with the soft shadow, six pages (Calc, Convert, Electrical, Electronics, CNC, Khata). The open page has a blue icon,
 * dark bold word and a short blue line under it. [active] is "calc", "conv", "elec", "elcn", "cnc" or "khata".
 */
internal object FluxBar {
    /** Height the bar takes at the bottom of a page, its margin included, so the page can keep that room free. */
    val room = 78.dp

    private val items = listOf(
        "calc" to listOf("M5 3h14v18H5z", "M8 7h8", "M8 12h2", "M14 12h2", "M8 16h2", "M14 16h2"),
        "conv" to listOf("M4 8h14", "M14 4l4 4-4 4", "M20 16H6", "M10 12l-4 4 4 4"),
        "elec" to listOf("M13 2L5 14h7l-1 8 8-12h-7z"),
        "elcn" to listOf("M8 8h8v8H8z", "M10 4v4", "M14 4v4", "M10 16v4", "M14 16v4", "M4 10h4", "M4 14h4", "M16 10h4", "M16 14h4"),
        "cnc" to listOf("M12 9a3 3 0 1 0 0.01 0", "M12 3v3", "M12 18v3", "M3 12h3", "M18 12h3", "M5.6 5.6l2.1 2.1", "M16.3 16.3l2.1 2.1", "M5.6 18.4l2.1-2.1", "M16.3 7.7l2.1-2.1"),
        "khata" to listOf("M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3z", "M9 9h6", "M9 13h6"),
    )

    private fun name(key: String): String = when (key) {
        "calc" -> t("Calc", "ক্যালক")
        "conv" -> t("Convert", "কনভার্ট")
        "elec" -> t("Electrical", "ইলেকট্রিক্যাল")
        "elcn" -> t("Electronics", "ইলেকট্রনিক্স")
        "cnc" -> "CNC"
        else -> t("Khata", "খাতা")
    }

    @Composable
    fun Bar(active: String, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
        val shape = RoundedCornerShape(16.dp)
        Row(
            modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp).whiteSoft(shape).clip(shape).background(Color.White)
                // touches on the bar stop here
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            items.forEach { (key, icon) ->
                val on = key == active
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { if (!on || key == "calc") onPick(key) }.padding(top = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SvgIcon(icon, 20.dp, if (on) WhiteLook.BlueDeep else WhiteLook.SoftInk, 1.8f)
                    BasicText(
                        name(key), maxLines = 1, modifier = Modifier.padding(top = 3.dp),
                        style = label(9, if (on) WhiteLook.LcdInk else WhiteLook.SoftInk, if (on) FontWeight.SemiBold else FontWeight.Medium),
                    )
                    Box(Modifier.padding(top = 3.dp).width(18.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp)).background(if (on) WhiteLook.BlueDeep else Color.Transparent))
                }
            }
        }
    }
}
