package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

/**
 * v0.1.387 (sample E108-B): the value of a key held for 2 s (a constant, a variable, a statistics note) in a small pill
 * near the bottom of the screen. It stays until its cross is pressed; the copy icon copies the value.
 * It takes the place of the short system message these keys showed before.
 * v0.1.389 (sample E112-A4): no border; one soft spread shadow so the white pill stands off the white keys.
 */
internal object InfoPill {
    var text by mutableStateOf<String?>(null)
        private set

    fun show(value: String) { text = value }
    fun close() { text = null }
}

private val PillCopyIcon = listOf("M9 9h10v11H9z", "M5 15V4h10")
private val PillCloseIcon = listOf("M6 6l12 12", "M18 6L6 18")

/** Draws [InfoPill] while it has a text. Placed once with the Scientific keypads (small and expanded). */
@Composable
internal fun InfoPillHost() {
    val text = InfoPill.text ?: return
    val clip = LocalClipboardManager.current
    val lift = with(LocalDensity.current) { 140.dp.roundToPx() }
    val dark = UiSettings.shownDark
    val bg = if (dark) Color(0xFF3A3D42) else Color(0xFFFFFFFE)
    val ink = if (dark) Color.White else Color(0xFF142033)
    val btnBg = if (dark) Color.White.copy(alpha = 0.14f) else Color(0xFFF1F3F6)
    val shape = RoundedCornerShape(24.dp)
    Popup(alignment = Alignment.BottomCenter, offset = IntOffset(0, -lift), properties = PopupProperties(focusable = false)) {
        Row(
            Modifier.padding(horizontal = 16.dp).widthIn(min = 252.dp, max = 360.dp).height(48.dp)
                .shadow(8.dp, shape, false, Color(0x30000000), Color(0x3D000000)).clip(shape).background(bg)
                .padding(start = 18.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = ink, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily),
            )
            Spacer(Modifier.size(10.dp))
            Box(Modifier.size(width = 1.dp, height = 18.dp).background(if (dark) Color.White.copy(alpha = 0.25f) else Color(0xFFE3E5E9)))
            Spacer(Modifier.size(10.dp))
            // Copy: the value after "=" when the text has one, else the whole text
            Box(
                Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(btnBg).clickable {
                    clip.setText(AnnotatedString(text.substringAfter(" = ", text).trim()))
                },
                contentAlignment = Alignment.Center,
            ) { SvgIcon(PillCopyIcon, 15.dp, if (dark) Color.White else WhiteLook.BlueDeep, 2f) }
            Spacer(Modifier.size(8.dp))
            Box(
                Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(btnBg).clickable { InfoPill.close() },
                contentAlignment = Alignment.Center,
            ) { SvgIcon(PillCloseIcon, 15.dp, if (dark) Color.White else Color(0xFF4A4F59), 2f) }
        }
    }
}
