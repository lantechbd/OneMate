package com.lantechbd.onemate.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * v0.1.256: the whole-page export for the tool screens that have their own layout (Base-N, Algebra, Statistics, Equation,
 * Function, Text tools). v0.1.258: the tool header row stays on top; the chips and everything under them move up as one page.
 */
internal class ChromePage {
    val probe = PageProbe()
    val collapse = PageCollapse()
    /** The scroll state of the body that is on screen now; null when the page body does not scroll. */
    var scroll: ScrollState?
        get() = collapse.scroll
        set(v) { collapse.scroll = v }
    var exportOpen by mutableStateOf(false)
    var exporting by mutableStateOf(false)
}

@Composable
internal fun rememberChromePage(): ChromePage = remember { ChromePage() }

/** A scrolling body that reports itself to [page] (for the one-page scroll, the scrollbar and the export). Use it in place of verticalScroll(rememberScrollState()). */
@Composable
internal fun Modifier.chromeScroll(page: ChromePage): Modifier {
    val st = rememberScrollState()
    return chromeBody(page, st).verticalScroll(st)
}

/** The same for a scroll state the screen already owns; put it before verticalScroll(state). */
@Composable
internal fun Modifier.chromeBody(page: ChromePage, st: ScrollState): Modifier {
    DisposableEffect(st) { onDispose { if (page.collapse.scroll === st) { page.collapse.scroll = null; page.collapse.reset() } } }
    val wheelPage = wheelScroller(st)
    return this.placedInWindow { pos, w, h ->
        wheelPage.rect = Rect(Offset(pos.x, pos.y), Size(w, h))
        page.probe.body = Rect(Offset(pos.x, pos.y), Size(w, h))
        page.collapse.bodyPlaced(st, pos.y, h)
    }.nestedScroll(page.collapse.nested)
}

/**
 * The page of a tool screen: [header] is the fixed tool header row, [content] is the rest of the page (chips first); it moves up
 * as one page together with the scrolling body. [rootModifier] is applied to the page column before its padding.
 */
@Composable
internal fun ChromePageHost(
    page: ChromePage, title: String, rootModifier: Modifier = Modifier,
    header: @Composable (onExport: () -> Unit) -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val workScope = rememberCoroutineScope()
    val c = page.collapse
    Box(
        Modifier.fillMaxSize().background(GColors.Background)
            .placedInWindow { pos, _, _ -> c.rootTop = pos.y }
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
            header { page.exportOpen = true }
            Column(
                Modifier.weight(1f).fillMaxWidth().collapseHost(c).placedInWindow { pos, _, _ -> c.contentTop = pos.y; page.probe.lead = pos.y },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { content() }
        }
        PageScrollBar(c)
    }
    if (page.exportOpen) {
        PageExportSheet(canExpand = false, onDismiss = { page.exportOpen = false }) { kind0, _, big, share ->
            page.exportOpen = false
            page.exporting = true
            workScope.launch {
                runPageExport(context, page.scroll, page.probe, title, kind0, big, share, prepare = { c.reset() }, restore = { })
                page.exporting = false
            }
        }
    }
    if (page.exporting) PageExportBusy()
}

/**
 * v0.1.300.1: the page export of [ChromePageHost] for a full page that keeps its own layout (Electrical, Electronics, CNC).
 * The page puts [exportPageRect] on its column, [exportScrollBody] on its scrolling body (if it has one), gives the header
 * onExport = { page.exportOpen = true } and calls [PageExportLayer] once.
 */
internal fun Modifier.exportPageRect(page: ChromePage): Modifier = placedInWindow { pos, w, h ->
    page.probe.page = Rect(Offset(pos.x, Math.max(0f, pos.y - ToolChrome.topPx)), Size(w, h + Math.min(pos.y, ToolChrome.topPx.toFloat())))
}

/** A scrolling body that reports itself for the export (the place under the fixed rows and the scroll state). */
@Composable
internal fun Modifier.exportScrollBody(page: ChromePage): Modifier {
    val st = rememberScrollState()
    DisposableEffect(st) {
        page.scroll = st
        onDispose { if (page.scroll === st) page.scroll = null }
    }
    val wheelPage = wheelScroller(st)
    return this.placedInWindow { pos, w, h ->
        wheelPage.rect = Rect(Offset(pos.x, pos.y), Size(w, h))
        page.probe.body = Rect(Offset(pos.x, pos.y), Size(w, h))
        page.probe.lead = pos.y
    }.verticalScroll(st)
}

/** v0.1.413.1: puts the scroll state [st] on the wheel's list while it is on the screen (see [WheelScroller]). */
@Composable
internal fun wheelScroller(st: ScrollState): WheelScroller {
    val view = androidx.compose.ui.platform.LocalView.current
    val item = remember(st, view) { WheelScroller(st, view) }
    DisposableEffect(item) {
        MouseUi.scrollers.add(item)
        onDispose { MouseUi.scrollers.remove(item) }
    }
    return item
}

/** The sheet with the export choices and the busy cover, the same as at the end of [ChromePageHost]. */
@Composable
internal fun PageExportLayer(page: ChromePage, title: String, sink: SectionSink? = null) {
    val context = LocalContext.current
    val workScope = rememberCoroutineScope()
    if (page.exportOpen) {
        // v0.1.411: a page that numbers its sections passes [sink], so the sheet can save the chosen sections only
        PageExportSheet(canExpand = false, onDismiss = { page.exportOpen = false }, sink = sink) { kind0, _, big, share ->
            page.exportOpen = false
            page.exporting = true
            workScope.launch {
                runPageExport(context, page.scroll, page.probe, title, kind0, big, share, prepare = { }, restore = { }, sink = sink)
                page.exporting = false
            }
        }
    }
    if (page.exporting) PageExportBusy()
}

/**
 * v0.1.455 (the owner's rule: every page can be saved as PDF). The scrolling body of a page that has no download of its own, as
 * [pageScroll] tells it; null while the page does not scroll, or scrolls in a way of its own.
 */
internal object ScreenBody {
    var scroll: ScrollState? = null
    var rect: Rect = Rect.Zero
}

/** Use it in place of verticalScroll(rememberScrollState()) for the body of such a page: the download then takes all of it. */
@Composable
internal fun Modifier.pageScroll(): Modifier {
    val st = rememberScrollState()
    DisposableEffect(st) {
        ScreenBody.scroll = st
        onDispose { if (ScreenBody.scroll === st) ScreenBody.scroll = null }
    }
    val wheel = wheelScroller(st)
    return this.placedInWindow { pos, w, h ->
        val r = Rect(Offset(pos.x, pos.y), Size(w, h))
        wheel.rect = r
        if (ScreenBody.scroll === st) ScreenBody.rect = r
    }.verticalScroll(st)
}

/**
 * v0.1.455: the download of a page that has none of its own. What is seen from its header down to the foot of the screen becomes the
 * picture or PDF; where the page uses [pageScroll] the whole body is taken. [top] is the place of the header in the window.
 */
@Composable
internal fun ScreenExport(page: ChromePage, title: String, top: () -> Float) {
    val context = LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    val scope = rememberCoroutineScope()
    val edge = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.toPx() }
    if (page.exportOpen) PageExportSheet(canExpand = false, onDismiss = { page.exportOpen = false }) { kind, _, big, share ->
        page.exportOpen = false
        page.exporting = true
        val root = view.rootView
        // The bar of the phone at the foot is not part of the page
        @Suppress("DEPRECATION")
        val foot = view.rootWindowInsets?.systemWindowInsetBottom ?: 0
        page.probe.page = Rect(0f, (top() - edge).coerceAtLeast(0f), root.width.toFloat(), (root.height - foot).toFloat())
        val body = ScreenBody.scroll
        if (body != null) page.probe.body = ScreenBody.rect
        scope.launch {
            runPageExport(context, body, page.probe, title, kind, big, share, prepare = { }, restore = { })
            page.exporting = false
        }
    }
    if (page.exporting) PageExportBusy()
}
