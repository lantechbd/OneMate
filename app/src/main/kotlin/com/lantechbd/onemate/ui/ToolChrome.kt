package com.lantechbd.onemate.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * v0.1.255: the header block of a tool page (tool header and tool chips; v0.1.257: the OneMate menu row always stays) can slide away while the page is
 * scrolled, and slide back as a floating bar over the page on a short drag down.
 * [collapsed] releases the room the chrome takes; [floating] shows it over the page without moving the page.
 */
internal object ToolChrome {
    /** True while a page that supports the sliding chrome is open. */
    var enabled by mutableStateOf(false)
    var collapsed by mutableStateOf(false)
    var floating by mutableStateOf(false)
    /** Height in pixels of the OneMate row and of the tool header block (measured by their owners). */
    var topPx by mutableStateOf(0)
    var headPx by mutableStateOf(0)

    fun reset() {
        collapsed = false
        floating = false
    }
}

/** Two animated numbers: the share of room the chrome takes (0..1) and the share of it that is visible (0..1). */
internal class ChromeAnim(val space: Float, val visible: Float)

@Composable
internal fun rememberChromeAnim(): ChromeAnim {
    val on = ToolChrome.enabled
    val collapsed = on && ToolChrome.collapsed
    val shown = !collapsed || ToolChrome.floating
    val space by animateFloatAsState(if (collapsed) 0f else 1f, tween(200), label = "chromeSpace")
    val visible by animateFloatAsState(if (shown) 1f else 0f, tween(200), label = "chromeVisible")
    return ChromeAnim(space, visible)
}
