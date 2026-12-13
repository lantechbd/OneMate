package com.lantechbd.onemate.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * v0.1.256: the sliding header and the whole-page export for the tool screens that have their own layout
 * (Base-N, Algebra, Statistics, Equation, Function, Text tools). The box tools use the same idea in GenericToolScreen.
 */
internal class ChromePage {
    val probe = PageProbe()
    /** The scroll state of the body that is on screen now; null when the page body does not scroll. */
    var scroll: ScrollState? = null
    var exportOpen by mutableStateOf(false)
    var exporting by mutableStateOf(false)
    var density = 1f

    val nested = object : NestedScrollConnection {
        var acc = 0f
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val dy = available.y
            val sc = scroll
            if (dy == 0f || sc == null) return Offset.Zero
            if (dy * acc < 0f) acc = 0f
            acc += dy
            val d = density
            if (!ToolChrome.collapsed) {
                if (acc < -56f * d && sc.maxValue > (ToolChrome.topPx + ToolChrome.headPx) * 1.2f) {
                    ToolChrome.collapsed = true; ToolChrome.floating = false; acc = 0f
                }
            } else if (acc > 28f * d) {
                if (sc.value <= 0) { ToolChrome.collapsed = false; ToolChrome.floating = false } else ToolChrome.floating = true
                acc = 0f
            } else if (acc < -28f * d) {
                ToolChrome.floating = false; acc = 0f
            }
            return Offset.Zero
        }
    }
}

@Composable
internal fun rememberChromePage(): ChromePage = remember { ChromePage() }

/** A scrolling body that reports itself to [page] (for the sliding header and the export). Use it in place of verticalScroll(rememberScrollState()). */
@Composable
internal fun Modifier.chromeScroll(page: ChromePage): Modifier {
    val st = rememberScrollState()
    return chromeBody(page, st).verticalScroll(st)
}

/** The same for a scroll state the screen already owns; put it before verticalScroll(state). */
internal fun Modifier.chromeBody(page: ChromePage, st: ScrollState): Modifier =
    this.placedInWindow { pos, w, h ->
        page.probe.body = Rect(Offset(pos.x, pos.y), Size(w, h))
        page.scroll = st
    }.nestedScroll(page.nested)

/**
 * The page of a tool screen: [header] is drawn on top of the page (it slides away on scroll and floats back on a short drag
 * down), [content] is the rest of the page. [rootModifier] is applied to the page column before its padding.
 */
@Composable
internal fun ChromePageHost(
    page: ChromePage, title: String, rootModifier: Modifier = Modifier,
    header: @Composable (onExport: () -> Unit) -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val dens = LocalDensity.current
    val chrome = rememberChromeAnim()
    val workScope = rememberCoroutineScope()
    page.density = dens.density
    DisposableEffect(Unit) {
        ToolChrome.reset()
        ToolChrome.enabled = true
        onDispose { ToolChrome.enabled = false; ToolChrome.reset() }
    }
    Box(
        Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ },
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
                .placedInWindow { pos, w, h ->
                    page.probe.page = Rect(Offset(pos.x, Math.max(0f, pos.y - ToolChrome.topPx)), Size(w, h + Math.min(pos.y, ToolChrome.topPx.toFloat())))
                }
                .then(rootModifier)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Spacer(Modifier.height(with(dens) { (chrome.space * ToolChrome.headPx).toDp() }))
            content()
        }
        val extra16 = with(dens) { 16.dp.toPx() }
        Column(
            Modifier.align(Alignment.TopStart).fillMaxWidth()
                .graphicsLayer {
                    val shift = (1f - chrome.visible) * (ToolChrome.topPx + ToolChrome.headPx + extra16)
                    translationY = (1f - chrome.space) * ToolChrome.topPx - shift
                }
                .then(if (chrome.space < 0.99f) Modifier.shadow(10.dp) else Modifier)
                .background(GColors.Background)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                .onSizeChanged { ToolChrome.headPx = it.height },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            header { page.exportOpen = true }
        }
    }
    if (page.exportOpen) {
        PageExportSheet(canExpand = false, onDismiss = { page.exportOpen = false }) { kind0, _, big, share ->
            page.exportOpen = false
            page.exporting = true
            workScope.launch {
                runPageExport(context, page.scroll, page.probe, title, kind0, big, share, prepare = { ToolChrome.reset() }, restore = { })
                page.exporting = false
            }
        }
    }
    if (page.exporting) PageExportBusy()
}
