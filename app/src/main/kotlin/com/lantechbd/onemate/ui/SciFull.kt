package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcState

/** State shared by the Scientific keypad and the screen: INV, the full-screen keyboard and its floating menu row. */
object SciUi {
    /** INV is on (the keys show and run their second function). */
    var inv by mutableStateOf(false)
    /** The full-screen Scientific keyboard (Expand) is open. */
    var full by mutableStateOf(false)
    /** In full screen: the OneMate menu row is shown over the top. */
    var menu by mutableStateOf(false)
}

/** Two arrows pointing outwards (Expand) and inwards (back to the small keyboard). */
internal val ExpandPaths: List<String> = listOf("M4 9V4h5M4 4l6 6M20 15v5h-5M20 20l-6-6")
internal val CollapsePaths: List<String> = listOf("M10 4v6H4M10 10L4 4M14 20v-6h6M14 14l6 6")

/**
 * Slim row above the result in the full-screen Scientific keyboard: INV, DEG, RAD, GRAD and S-D as plain words
 * (the one that is on is bright), and "Menu" on the right, which shows the OneMate menu row over the top.
 */
@Composable
internal fun SciFullBar(state: CalcState, onAction: (CalcAction) -> Unit, onMenu: () -> Unit, menuSlot: (@Composable () -> Unit)? = null) {
    // v0.1.358.1: no text selection on these words
    androidx.compose.foundation.text.selection.DisableSelection {
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth()) {
    Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
        FullWord("INV", if (SciUi.inv) GColors.Amber else GColors.TextSecondary) { SciUi.inv = !SciUi.inv }
        FullWord("DEG", if (state.angle == 0) GColors.TextPrimary else GColors.TextSecondary) { onAction(CalcAction.SetAngle(0)) }
        FullWord("RAD", if (state.angle == 1) GColors.TextPrimary else GColors.TextSecondary) { onAction(CalcAction.SetAngle(1)) }
        FullWord("GRAD", if (state.angle == 2) GColors.TextPrimary else GColors.TextSecondary) { onAction(CalcAction.SetAngle(2)) }
        FullWord("S⇔D", if (state.fractionBig) GColors.TextPrimary else GColors.TextSecondary) { onAction(CalcAction.ToggleFraction) }
        // v0.1.328: "Menu" is back, right after S-D (not at the right end, where it covered the answer box save mark).
        // Amber while the menu row is shown; the tap area is at least 48 dp wide.
        if (menuSlot == null) FullWord(t("Menu", "মেনু"), if (SciUi.menu) GColors.Amber else GColors.TextPrimary, minWidth = 48.dp) { onMenu() }
        else {
            // v0.1.364: the simple light look: the word Menu is gone; a small amber three-dot button stands at the right end
            Spacer(Modifier.weight(1f))
            Box(Modifier.padding(end = 8.dp)) { menuSlot() }
        }
    }
    // v0.1.364: thin grey line under the bar (simple light look)
    if (menuSlot != null) Box(Modifier.fillMaxWidth().padding(horizontal = 15.dp).height(1.2.dp).background(WhiteLook.ExpandLine))
    }
    }
}

@Composable
private fun FullWord(text: String, color: Color, minWidth: Dp = 0.dp, onClick: () -> Unit) {
    Box(Modifier.heightIn(min = 30.dp).widthIn(min = minWidth).clickable(onClick = onClick).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
        BasicText(text, maxLines = 1, style = TextStyle(color = color, fontSize = 11.sp, fontWeight = FontWeight.Normal, fontFamily = InterFamily))
    }
}
