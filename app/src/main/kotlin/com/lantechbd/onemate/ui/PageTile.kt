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
    // v0.1.444: more words, used only when none of the words above fits (first match wins)
    "3-phase" to "wave", "circle" to "circle", "sector" to "circle", "mohr" to "circle", "sphere" to "sphere", "cylinder" to "cylinder",
    "cone" to "cone", "polygon" to "polygon", "point" to "vector", "points" to "vector", "box" to "box", "arrows" to "vector",
    "gradient" to "vector", "simplify" to "fx", "factor" to "fx", "solve" to "fx", "limit" to "fx", "sequence" to "sigma",
    "partial" to "fx", "volume" to "cylinder", "between" to "area", "system" to "matrix", "double" to "fx", "sym" to "matrix",
    "ode" to "fx", "fourier" to "wave", "z-trans" to "wave", "unknowns" to "matrix", "1-var" to "bars", "convert" to "swap",
    "sum" to "sigma", "factorial" to "sigma", "fibonacci" to "sigma", "collatz" to "loop", "goto" to "loop", "procedure" to "code",
    "even" to "dice", "input" to "terminal", "shift" to "bits", "mask" to "bits", "ieee" to "bits", "fixed" to "bits",
    "uart" to "signal", "i2c" to "chip", "spi" to "chip", "cache" to "server", "sine" to "wave", "screen" to "screen",
    "port" to "network", "type" to "braces", "encode" to "lock", "decode" to "key", "expression" to "fx", "jwt" to "key",
    "uuid" to "key", "password" to "key", "truth" to "bits", "big" to "sigma", "crc" to "hash", "modbus" to "network",
    "base32" to "code", "csv" to "file", "register" to "chip", "assembly" to "terminal", "cpu" to "chip", "logic" to "gate",
    "diff" to "file", "gzip" to "file", "meta" to "code", "mesh" to "circuit", "thevenin" to "circuit", "rl" to "coil",
    "transient" to "wave", "unbalance" to "wave", "starter" to "motor", "oc" to "transformer", "tx" to "transformer", "rewinding" to "coil",
    "short" to "warning", "earth" to "ground", "arc" to "flame", "conduit" to "pipe", "busbar" to "cable", "demand" to "chart",
    "sag" to "cable", "energy" to "bolt", "pv" to "sun", "ev" to "car", "checklist" to "checklist", "test" to "checklist",
    "unit" to "calc", "substation" to "transformer", "grid" to "ground", "metering" to "meter", "audit" to "checklist", "bjt" to "transistor",
    "schmitt" to "gate", "ina" to "chip", "oscillator" to "wave", "rectifier" to "circuit", "buck" to "coil", "boost" to "coil",
    "flyback" to "transformer", "fuse" to "breaker", "dropper" to "capacitor", "trace" to "pcb", "via" to "pcb", "impedance" to "resistor",
    "pair" to "pcb", "clearance" to "pcb", "coil" to "coil", "band" to "signal", "attenuator" to "resistor", "link" to "antenna",
    "7-segment" to "segment", "segment" to "segment", "thermocouple" to "thermo", "ldr" to "eye", "opto" to "eye", "servo" to "motor",
    "stepper" to "motor", "amp" to "speaker", "crossover" to "speaker", "resistivity" to "resistor", "stability" to "wave", "pll" to "wave",
    "noise" to "wave", "tolerance" to "resistor", "ferrite" to "coil", "gate" to "gate", "snubber" to "capacitor", "decoupling" to "capacitor",
    "protection" to "shield", "thermal" to "thermo", "stencil" to "pcb", "fibre" to "cable", "calibration" to "gauge", "led" to "led",
    "leds" to "led", "flip-flop" to "flipflop", "flip-flops" to "flipflop", "counter" to "flipflop", "divide" to "flipflop", "diodes" to "circuit",
    "integrated" to "chip", "relays" to "breaker", "switches" to "plug", "connectors" to "plug", "timing" to "clock", "sensors" to "probe",
    "decision" to "checklist", "learning" to "trend", "team" to "people", "section" to "beam", "torsion" to "screw", "buckling" to "column",
    "fatigue" to "wave", "expansion" to "thermo", "rivet" to "screw", "key" to "screw", "clutch" to "gears", "brake" to "gears",
    "flywheel" to "gear", "vibration" to "wave", "cam" to "gear", "linkage" to "arm", "o-ring" to "circle", "taper" to "ruler",
    "finish" to "scale", "hardness" to "scale", "sheet" to "layout", "laser" to "bolt", "router" to "tool", "casting" to "flame",
    "steps" to "motor", "reynolds" to "drop", "bernoulli" to "drop", "orifice" to "drop", "hydraulic" to "pump", "compressor" to "pump",
    "cycles" to "loop", "steam" to "cloud", "psychrometry" to "thermo", "cooling" to "snow", "duct" to "fan", "refrigeration" to "snow",
    "boiler" to "flame", "chimney" to "flame", "motion" to "speed", "engine" to "motor", "crane" to "lift", "sling" to "lift",
    "conveyor" to "belt", "takt" to "clock", "oee" to "chart", "maintenance" to "tool", "materials" to "box", "symbols" to "blueprint",
    "revision" to "quiz", "air" to "wind", "inertia" to "gear", "drag" to "plane", "turbine" to "fan", "board" to "tree",
    "cut" to "scissors", "viscosity" to "drop", "vernier" to "ruler", "micrometer" to "ruler", "robot" to "arm", "chain" to "gears",
    "fit" to "ruler", "irregular" to "map", "feet" to "ruler", "plaster" to "wall", "members" to "truss", "tiles" to "tiles",
    "paint" to "paint", "fill" to "mountain", "stairs" to "stairs", "stair" to "stairs", "bar" to "scissors", "shuttering" to "wall",
    "bending" to "beam", "boq" to "checklist", "boundary" to "wall", "mix" to "concrete", "cube" to "box", "slab" to "concrete",
    "footing" to "pile", "retaining" to "wall", "lap" to "ruler", "cover" to "ruler", "loads" to "scale", "steel" to "beam",
    "timber" to "log", "compaction" to "soil", "settlement" to "soil", "pile" to "pile", "levelling" to "level", "traverse" to "compass",
    "curves" to "road", "pavement" to "road", "traffic" to "car", "channel" to "drop", "septic" to "tank", "far" to "house",
    "setback" to "house", "ventilation" to "fan", "cpm" to "chart", "pert" to "chart", "site" to "checklist", "drawing" to "blueprint",
    "density" to "scale", "quiz" to "quiz", "lintel" to "beam", "sunshade" to "sun", "grill" to "fence", "railing" to "fence",
    "trench" to "soil", "manhole" to "pipe", "demolition" to "warning", "rubble" to "brick", "sand" to "soil", "sieve" to "soil",
    "curing" to "drop", "formwork" to "wall", "equipment" to "tractor", "report" to "file", "attendance" to "people", "property" to "house",
    "land" to "map", "mouza" to "map", "gps" to "compass", "utm" to "compass", "tacheometry" to "compass", "rcc" to "concrete",
    "tank" to "tank", "mat" to "pile", "flat" to "concrete", "shear" to "wall", "masonry" to "brick", "deflection" to "beam",
    "cracks" to "warning", "prestressed" to "beam", "base" to "beam", "purlin" to "beam", "culvert" to "bridge", "scour" to "drop",
    "afflux" to "drop", "river" to "drop", "hydrology" to "rain", "tube" to "drop", "groundwater" to "drop", "seepage" to "drop",
    "ground" to "soil", "railway" to "rail", "runway" to "plane", "waste" to "recycle", "biogas" to "flame", "plumbing" to "pipe",
    "fire" to "flame", "lift" to "lift", "parking" to "car", "bmr" to "body", "calories" to "body", "normal" to "checklist",
    "lab" to "flask", "growth" to "baby", "dengue" to "bug", "height-for-age" to "baby", "anion" to "flask", "wells" to "heart",
    "anc" to "drip", "reticulocyte" to "drip", "accuracy" to "checklist", "chance" to "dice", "nnt" to "chart", "odds" to "dice",
    "sample" to "people", "drip" to "drip", "dilution" to "flask", "anaesthetic" to "syringe", "asa" to "steth", "mallampati" to "steth",
    "caprini" to "checklist", "cardiac" to "heart", "svr" to "heart", "ventilator" to "lungs", "ecg" to "ecg", "child" to "baby",
    "ottawa" to "body", "snellen" to "eye", "tooth" to "tooth", "newborn" to "baby", "bilirubin" to "drip", "glucose" to "drip",
    "iv" to "drip", "local" to "map", "germination" to "sprout", "n-p-k" to "sprout", "label" to "file", "spray" to "spray",
    "sprayer" to "spray", "feed" to "grain", "goat" to "paw", "sheep" to "paw", "grass" to "leaf", "grazing" to "cow",
    "fodder" to "grain", "hay" to "grain", "mortality" to "warning", "brooding" to "egg", "pond" to "fish", "stocking" to "fish",
    "hour" to "clock", "buy" to "money", "sell" to "money", "cold" to "snow", "fat" to "drop", "mulch" to "layout",
    "standing" to "tree", "bees" to "bee", "vermicompost" to "soil", "sugarcane" to "sprout", "jute" to "sprout", "potato" to "sprout",
    "tea" to "leaf", "carbon" to "cloud", "season" to "calendar", "yield" to "grain", "potential" to "trend", "degree" to "thermo",
    "nutrients" to "sprout", "nutrient" to "sprout", "liquid" to "drop", "fertigation" to "drop", "manure" to "soil", "green" to "leaf",
    "cec" to "soil", "spreader" to "tractor", "bulk" to "soil", "liming" to "soil", "leaching" to "drop", "et" to "drop",
    "farm" to "house", "damage" to "bug", "drone" to "plane", "pest" to "bug", "disease" to "bug", "trap" to "bug",
    "dew" to "drop", "chill" to "snow", "field" to "map", "split" to "map", "dry" to "grain", "ration" to "grain",
    "protein" to "grain", "conception" to "cow", "herd" to "cow", "dung" to "soil", "livestock" to "cow", "rotational" to "cow",
    "silage" to "grain", "least-cost" to "grain", "azolla" to "leaf", "hydroponic" to "drop", "egg" to "egg", "batch" to "money",
    "efficiency" to "chart", "fans" to "fan", "litter" to "soil", "oxygen" to "drop", "alkalinity" to "flask", "biofilter" to "drop",
    "cage" to "fish", "hatchery" to "fish", "fry" to "fish", "aquaponics" to "fish", "wheel" to "tractor", "service" to "tool",
    "grain" to "grain", "grading" to "box", "oil" to "drop", "curd" to "cow", "brix" to "fruit", "dried" to "sun",
    "orchard" to "tree", "tree" to "tree", "trellis" to "fence", "roof" to "house", "lawn" to "leaf", "log" to "log",
    "forest" to "tree", "thinning" to "tree", "agroforestry" to "tree", "sawmill" to "log", "polyhouse" to "house", "co" to "cloud",
    "shade" to "sun", "spirulina" to "drop", "methane" to "cloud", "biochar" to "flame", "fleece" to "paw", "animal" to "paw",
    "rabbit" to "paw", "compare" to "bars", "organic" to "leaf", "own" to "map", "flood" to "rain", "drought" to "sun",
    "mushroom" to "mushroom", "pea" to "sprout", "simple" to "percent", "compound" to "trend", "straight" to "trend", "declining" to "trend",
    "margin" to "percent", "budget" to "money", "income" to "money", "expense" to "money", "wage" to "money", "labour" to "people",
    "lease" to "money", "sharecropping" to "people", "dues" to "money", "instalment" to "money", "shopping" to "cart", "valuation" to "money",
    "earned" to "trend", "profit" to "money"
)

/** An icon for a calculator, chosen by the words of its title; a general calculator icon when no word is known. */
internal fun kindIcon(title: String): List<String> {
    val words = title.lowercase().split(Regex("[^a-z0-9-]+")).filter { it.isNotEmpty() }
    for ((token, icon) in KIND_ICON_WORDS) {
        if (words.any { if (token.length <= 3) it == token else it.startsWith(token) }) return CatalogIcons.of(icon)
    }
    return CatalogIcons.of("calc")
}
