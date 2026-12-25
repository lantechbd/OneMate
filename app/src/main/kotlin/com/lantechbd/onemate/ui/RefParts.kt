package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lantechbd.onemate.engine.MeasureMath
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A one-line (or tall) text box in the style of the tools, with a hint shown while it is empty. */
@Composable
internal fun RefField(
    value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier,
    singleLine: Boolean = true, tall: Boolean = false, keyboard: KeyboardType = KeyboardType.Text,
) {
    // v0.1.333: a number box takes its digits from the tools' keypad, the phone keyboard stays shut
    val pad = rememberNumberPad()
    val padOn = isNumberKeyboard(keyboard)
    NumberPadHost(pad, padOn, value, onChange, allowDot = keyboard == KeyboardType.Decimal)
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = singleLine, readOnly = padOn,
        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
        cursorBrush = SolidColor(GColors.Amber),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = modifier.numberPadFocus(pad, padOn).fillMaxWidth().then(if (tall) Modifier else Modifier.height(46.dp))
            // v0.1.419: white with a light shadow in the light look (no grey box)
            .then(if (WhiteLook.on) Modifier.whiteBox(RoundedCornerShape(14.dp)) else Modifier.clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh))
            .padding(horizontal = 14.dp, vertical = if (tall) 12.dp else 0.dp),
        decorationBox = { inner ->
            Box(if (tall) Modifier.fillMaxSize() else Modifier.fillMaxSize(), contentAlignment = if (tall) Alignment.TopStart else Alignment.CenterStart) {
                if (value.isEmpty()) BasicText(hint, style = label(15, GColors.TextSecondary))
                inner()
            }
        },
    )
}

/** A small choice chip; the chosen one is filled with the accent colour. */
@Composable
internal fun RefChip(text: String, chosen: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (chosen) AccentFill else GColors.Surface).clickable(onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, maxLines = 1, style = label(14, if (chosen) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
}

/** A wide button: filled with the accent colour, or quiet when [filled] is false or it is not [enabled]. */
@Composable
internal fun RefButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, filled: Boolean = true) {
    Box(
        modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(if (enabled && filled) AccentFill else GColors.SurfaceHigh)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, maxLines = 1, style = label(15, if (enabled && filled) AccentInk else if (enabled) GColors.TextPrimary else GColors.TextSecondary, FontWeight.SemiBold)) }
}

/** A rounded card that holds a block of a result. */
@Composable
internal fun RefCard(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.foundation.layout.Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).padding(14.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        content = content,
    )
}


/**
 * Length unit chips that wrap onto as many lines as they need (no sideways scroll). The common units show first;
 * the last chip opens the whole list, and the chosen unit is always visible.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UnitPicker(chosen: Int, modifier: Modifier = Modifier, onChoose: (Int) -> Unit) {
    var all by remember { mutableStateOf(false) }
    val common = 8
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val shown = if (all) MeasureMath.UNITS.indices.toList() else (0 until common).toList().let { if (chosen >= common) it + chosen else it }
        shown.forEach { i -> RefChip(MeasureMath.UNITS[i].first, chosen == i) { onChoose(i) } }
        RefChip(if (all) t("Less", "কম") else t("More", "আরও"), false) { all = !all }
    }
}
