package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * v0.1.381 (sample E85): the tint and ink of the tiles of a catalog page in the simple light look; null keeps the usual tile.
 * The tiles then have no frame of their own (the page draws one light block behind them) and a tinted icon box.
 */
internal val LocalLightTile = androidx.compose.runtime.compositionLocalOf<Pair<Color, Color>?> { null }

/**
 * The icon tile that every page of tiles shares (the look of the Application manual): a bluish-black tile with a thin edge
 * in the dark theme, a 30 dp amber icon and a centred 13 sp name. It is only as tall as its content, so the tiles of a row
 * stay level when the row gives them the same height.
 */
@Composable
internal fun PageTile(modifier: Modifier, onClick: () -> Unit, selected: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    if (LocalLightTile.current != null) {
        Column(
            modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) accentTint(0.14f) else Color.Transparent).clickable(onClick = onClick).padding(vertical = 4.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally, content = content,
        )
        return
    }
    val dark = GColors.Surface.luminance() < 0.5f
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.clip(shape).background(if (selected) accentTint(0.18f) else if (dark) Color(0xFF0F131B) else GColors.Surface)
            .border(1.dp, if (selected && !WhiteLook.on) GColors.Amber else if (dark) Color.Transparent else Color.Transparent, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center, content = content)
    }
}

/** The icon of a [PageTile]; a dimmed one marks something that is not ready. */
@Composable
internal fun PageTileIcon(paths: List<String>, dim: Boolean = false, ink: Color? = null, stroke: Float? = null) {
    val light = LocalLightTile.current
    if (light != null) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(light.first).then(if (dim) Modifier.alpha(0.6f) else Modifier), contentAlignment = Alignment.Center) {
            SvgIcon(paths, 24.dp, light.second, 1.8f)
        }
        return
    }
    // v0.1.431: [ink] and [stroke] let a page change the colour and line of its icons (the Manual, sample MN-2)
    SvgIcon(paths, 30.dp, ink ?: GColors.AmberText, stroke ?: 1.7f, if (dim) Modifier.alpha(0.6f) else Modifier)
}

/** The name of a [PageTile], centred, on one to [maxLines] lines. */
@Composable
internal fun PageTileName(name: String, maxLines: Int = 2) {
    BasicText(
        name, maxLines = maxLines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        style = (if (LocalLightTile.current != null) label(12, GColors.TextPrimary, FontWeight.Medium) else label(13, GColors.TextPrimary, FontWeight.SemiBold)).copy(textAlign = TextAlign.Center),
        modifier = Modifier.fillMaxWidth().padding(top = if (LocalLightTile.current != null) 6.dp else 4.dp),
    )
}

/** Icon names (see [CatalogIcons]) for the words that appear in calculator titles; the first word that matches decides. */
private val KIND_ICON_WORDS = listOf(
    "op-amp" to "chip", "555" to "clock", "lm317" to "chip", "zener" to "transistor", "transistor" to "transistor", "mosfet" to "transistor",
    "ohm" to "resistor", "resistor" to "resistor", "divider" to "resistor", "e-series" to "resistor", "smd" to "resistor", "led" to "bulb",
    "rc" to "capacitor", "capacitor" to "capacitor", "capacitance" to "capacitor", "pf" to "capacitor", "xl" to "coil", "xc" to "capacitor",
    "inductor" to "coil", "inductance" to "coil", "transformer" to "transformer", "battery" to "battery", "ips" to "battery", "ups" to "battery",
    "solar" to "sun", "motor" to "motor", "generator" to "bolt", "power" to "bolt", "kw" to "bolt", "ac" to "wave", "phase" to "wave", "wave" to "wave",
    "filter" to "wave", "signal" to "wave", "cable" to "cable", "awg" to "cable", "swg" to "cable", "wire" to "cable", "volt" to "meter", "mcb" to "breaker",
    "breaker" to "breaker", "house" to "house", "bill" to "money", "cost" to "money", "price" to "money", "loan" to "bank", "interest" to "bank",
    "tax" to "money", "colour" to "palette", "color" to "palette", "pinout" to "chip", "chip" to "chip", "beam" to "beam", "shaft" to "gear",
    "gears" to "gears", "gear" to "gears", "stress" to "truss", "truss" to "truss", "concrete" to "concrete", "rebar" to "brick", "column" to "column",
    "slope" to "mountain", "manning" to "drop", "flow" to "drop", "water" to "drop", "irrigation" to "drop", "gas" to "flame", "weld" to "flame",
    "heat" to "thermo", "temperature" to "thermo", "pipe" to "pipe", "pump" to "pump", "fan" to "fan", "speed" to "speed", "spring" to "spring",
    "thread" to "thread", "bolt" to "bolt", "screw" to "screw", "belt" to "belt", "bearing" to "gear", "time" to "clock", "date" to "calendar",
    "area" to "area", "triangle" to "area", "length" to "ruler", "distance" to "ruler", "force" to "scale", "mass" to "scale", "weight" to "scale",
    "light" to "bulb", "lamp" to "bulb", "wind" to "wind", "sound" to "speaker", "antenna" to "antenna", "code" to "code", "hash" to "hash",
    "bit" to "bits", "network" to "network", "subnet" to "network", "qr" to "qr", "file" to "file", "lock" to "lock", "heart" to "pulse",
    "pulse" to "pulse", "dose" to "pill", "pill" to "pill", "bmi" to "body", "body" to "body", "soil" to "soil", "seed" to "sprout", "crop" to "sprout",
    "plant" to "sprout", "fertilizer" to "flower", "cow" to "cow", "milk" to "cow", "fish" to "fish", "tractor" to "tractor", "rain" to "rain",
    "pressure" to "gauge", "gauge" to "gauge", "fuel" to "fuel", "radiation" to "radiation", "bridge" to "bridge", "road" to "road", "brick" to "brick",
)

/** An icon for a calculator, chosen by the words of its title; a general calculator icon when no word is known. */
internal fun kindIcon(title: String): List<String> {
    val words = title.lowercase().split(Regex("[^a-z0-9-]+")).filter { it.isNotEmpty() }
    for ((token, icon) in KIND_ICON_WORDS) {
        if (words.any { if (token.length <= 3) it == token else it.startsWith(token) }) return CatalogIcons.of(icon)
    }
    return CatalogIcons.of("calc")
}
