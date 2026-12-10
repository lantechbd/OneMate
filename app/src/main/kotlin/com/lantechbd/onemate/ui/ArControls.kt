package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A round glass button with a symbol. */
@Composable
private fun ArRound(symbol: String, size: Dp, glass: Color, ink: Color, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(glass).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        BasicText(symbol, style = label(20, ink, FontWeight.Medium))
    }
}

/** The big round "+" button; its inner dot is green when a pin can be taken. */
@Composable
private fun ArPlus(size: Dp, glass: Color, ink: Color, ready: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(glass).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        BasicText("+", style = label(40, ink, FontWeight.Light))
        if (ready) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(10.dp).clip(CircleShape).background(Color(0xFF4CD964)))
    }
}

@Composable
private fun ArDone(onClick: () -> Unit, compact: Boolean = false) {
    Box(
        Modifier.clip(RoundedCornerShape(27.dp)).background(Color(0xFFFFB300)).clickable(onClick = onClick)
            .padding(horizontal = if (compact) 14.dp else 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(if (compact) "✓" else "✓ " + t("Done", "শেষ"), style = label(16, Color(0xFF2A1D00), FontWeight.Bold)) }
}

@Composable
private fun ArBubble(text: String, glass: Color, ink: Color, warn: Boolean) {
    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(if (warn) Color(0xE6B3261E) else glass).padding(horizontal = 16.dp, vertical = 9.dp)) {
        BasicText(text, style = label(15, if (warn) Color.White else ink, FontWeight.SemiBold))
    }
}

/**
 * The buttons of the camera screen in the chosen look (see ArPrefs.STYLES). The screen stays empty: a one-line bubble,
 * Undo, the round button and Done; the layout of those four things is all that changes between looks.
 * [doneAtTop] moves Done to the top (the caller draws it there), so it is left out here.
 */
@Composable
internal fun BoxScope.ArControls(
    style: Int, doneAtTop: Boolean, canDone: Boolean, ready: Boolean, bubble: String, warn: Boolean, total: String?, live: String?,
    onUndo: () -> Unit, onPin: () -> Unit, onDone: () -> Unit, onClear: () -> Unit,
) {
    val light = style == 1 || style == 6
    val glass = if (light) Color(0xEBF0F0F0) else Color(0xB31E1E1E)
    val ink = if (light) Color(0xFF1A1A1A) else Color.White
    val showDone = canDone && !doneAtTop
    when (style) {
        2, 6 -> Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ArBubble(bubble, glass, ink, warn)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(glass).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    BasicText(total ?: "—", style = label(28, ink, FontWeight.Bold))
                    if (live != null) BasicText(live, style = label(14, if (light) Color(0xFF0277BD) else Color(0xFF9FDCF7), FontWeight.SemiBold))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    ArRound("↶", 52.dp, Color(0x33808080), ink, onUndo)
                    ArPlus(66.dp, Color(0x33808080), ink, ready, onPin)
                    if (showDone) ArDone(onDone) else ArRound("⌫", 52.dp, Color(0x33808080), ink, onClear)
                }
            }
        }
        3 -> Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 68.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ArBubble(bubble, glass, ink, warn)
            Row(
                Modifier.clip(RoundedCornerShape(44.dp)).background(glass).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                ArRound("↶", 50.dp, Color(0x33808080), ink, onUndo)
                ArPlus(68.dp, Color(0x33808080), ink, ready, onPin)
                ArRound("⌫", 50.dp, Color(0x33808080), ink, onClear)
                if (showDone) ArDone(onDone, compact = true)
            }
        }
        4 -> {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 76.dp)) { ArBubble(bubble, glass, ink, warn) }
            Column(
                Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 76.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (showDone) ArDone(onDone, compact = true)
                ArRound("↶", 52.dp, glass, ink, onUndo)
                ArPlus(78.dp, glass, ink, ready, onPin)
            }
        }
        else -> Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 68.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ArBubble(bubble, glass, ink, warn)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                ArRound("↶", 54.dp, glass, ink, onUndo)
                ArPlus(78.dp, glass, ink, ready, onPin)
                // Done sits at the bottom right, under the thumb; with no Done yet the same place holds Clear
                if (showDone) ArDone(onDone) else ArRound("⌫", 54.dp, glass, ink, onClear)
            }
        }
    }
}
