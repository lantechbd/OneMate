package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/** v0.1.254: puts a menu just under its anchor, right edges together; flips above it when there is no room below. */
private class BelowAnchor(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        var x = anchorBounds.right - popupContentSize.width
        if (x + popupContentSize.width > windowSize.width) x = windowSize.width - popupContentSize.width
        if (x < 0) x = 0
        var y = anchorBounds.bottom + gap
        if (y + popupContentSize.height > windowSize.height) y = anchorBounds.top - gap - popupContentSize.height
        return IntOffset(x, if (y < 0) 0 else y)
    }
}

/**
 * The unit chip of a number box (V, mA ...): a tap opens a drop-down list of the units and the chosen one is marked.
 * [names] are the unit names, [at] the chosen index; [onPick] gets the index the user taps.
 */
@Composable
internal fun UnitMenuChip(names: List<String>, at: Int, textColor: Color, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).background(GColors.Background).clickable { open = true }.padding(horizontal = 7.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(names.getOrElse(at) { "" }, maxLines = 1, style = TextStyle(color = textColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            SvgIcon(listOf("M8 10l4-4 4 4", "M8 14l4 4 4-4"), 10.dp, GColors.TextSecondary, 2.4f)
        }
        if (open) {
            val gap = with(androidx.compose.ui.platform.LocalDensity.current) { 6.dp.roundToPx() }
            Popup(popupPositionProvider = BelowAnchor(gap), onDismissRequest = { open = false }, properties = PopupProperties(focusable = true)) {
                Column(
                    Modifier.widthIn(min = 96.dp).heightIn(max = 280.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh)
                        .verticalScroll(rememberScrollState()).padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    names.forEachIndexed { i, name ->
                        val on = i == at
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp)).background(if (on) AccentFill else Color.Transparent)
                                .clickable { open = false; onPick(i) }.padding(horizontal = 14.dp, vertical = 9.dp),
                        ) {
                            BasicText(name, maxLines = 1, style = TextStyle(color = if (on) AccentInk else GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        }
                    }
                }
            }
        }
    }
}

/**
 * v0.1.259: the name of a number box (for example "Voltage ▾") that opens a list of other names to put in its place.
 * [shown] is the chosen name, [names] the list, [at] the chosen index; [onPick] gets the index the user taps.
 */
@Composable
internal fun NameMenu(shown: String, names: List<String>, at: Int, textColor: Color, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(6.dp)).clickable { open = true }.padding(end = 6.dp, top = 2.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            BasicText(shown, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = TextStyle(color = textColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            SvgIcon(listOf("M7 10l5 5 5-5"), 10.dp, textColor, 2.6f)
        }
        if (open) {
            val gap = with(androidx.compose.ui.platform.LocalDensity.current) { 6.dp.roundToPx() }
            Popup(popupPositionProvider = BelowAnchor(gap), onDismissRequest = { open = false }, properties = PopupProperties(focusable = true)) {
                Column(
                    Modifier.widthIn(min = 150.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    names.forEachIndexed { i, name ->
                        val on = i == at
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (on) AccentFill else Color.Transparent)
                                .clickable { open = false; onPick(i) }.padding(horizontal = 14.dp, vertical = 9.dp),
                        ) {
                            BasicText(name, maxLines = 1, style = TextStyle(color = if (on) AccentInk else GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        }
                    }
                }
            }
        }
    }
}

/** v0.1.447: a list choice shown as a big blue word with a chevron (sex: Male / Female in a value box). */
@Composable
internal fun ChoiceMenu(names: List<String>, at: Int, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val ink = if (WhiteLook.on) WhiteLook.BlueDeep else AccentInk
    Box {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { open = true }.padding(end = 4.dp, top = 1.dp, bottom = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // v0.1.448: a long name wraps to a second line instead of being cut
            BasicText(names.getOrElse(at) { "" }, modifier = Modifier.weight(1f), maxLines = 2, style = TextStyle(color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            SvgIcon(listOf("M7 10l5 5 5-5"), 14.dp, ink, 2.4f)
        }
        if (open) {
            val gap = with(androidx.compose.ui.platform.LocalDensity.current) { 6.dp.roundToPx() }
            Popup(popupPositionProvider = BelowAnchor(gap), onDismissRequest = { open = false }, properties = PopupProperties(focusable = true)) {
                // v0.1.448: a long list (crops, materials, units) scrolls inside the menu
                Column(
                    Modifier.widthIn(min = 150.dp, max = 320.dp).heightIn(max = 420.dp).clip(RoundedCornerShape(14.dp)).background(if (WhiteLook.on) Color.White else GColors.SurfaceHigh)
                        .verticalScroll(rememberScrollState()).padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    names.forEachIndexed { i, name ->
                        val on = i == at
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (on) (if (WhiteLook.on) WhiteLook.EqSoft else AccentFill) else Color.Transparent)
                                .clickable { open = false; onPick(i) }.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            BasicText(name, style = TextStyle(color = if (on) ink else GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                        }
                    }
                }
            }
        }
    }
}
