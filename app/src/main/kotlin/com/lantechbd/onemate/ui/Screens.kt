package com.lantechbd.onemate.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lantechbd.onemate.data.AccountViewModel
import com.lantechbd.onemate.data.HistoryEntry
import com.lantechbd.onemate.data.TrashRepository
import com.lantechbd.onemate.data.SignInResult
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.combinedClickable
import java.util.Locale

// ---- Small helpers ----

internal fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

internal fun Context.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (ex: Exception) {
        Toast.makeText(this, t("No app can open this link", "এই লিংক খোলার অ্যাপ নেই"), Toast.LENGTH_SHORT).show()
    }
}

internal fun label(size: Int, color: Color = GColors.TextSecondary, weight: FontWeight = FontWeight.Normal) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily)

/** Full-screen page with a back arrow and title. */
@Composable
internal fun Page(
    title: String, onBack: () -> Unit, action: (@Composable () -> Unit)? = null, gap: androidx.compose.ui.unit.Dp = 8.dp,
    // v0.1.377: plain = a bare back arrow, a lighter title and narrower side margins (the light Khata page)
    plain: Boolean = false,
    // v0.1.394: a small line under the title and a close mark in place of the back arrow (Khata mark mode)
    subtitle: String? = null,
    close: Boolean = false,
    // v0.1.424: false hides the title row (the light Khata page outside mark mode)
    showHead: Boolean = true,
    // v0.1.455 (the owner's rule: every page with something to keep can be saved): a download that takes what the page shows
    download: Boolean = false,
    content: @Composable () -> Unit,
) {
    BackHandler(onBack = onBack)
    val ownPage = remember { ChromePage() }
    val headTop = remember { FloatArray(1) }
    if (download) ScreenExport(ownPage, title) { headTop[0] }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GColors.Background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = if (plain) 8.dp else 16.dp),
    ) {
        if (showHead) Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).placedInWindow { pos, _, _ -> headTop[0] = pos.y },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(if (plain) Color.Transparent else GColors.Surface).clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                if (close) SvgIcon(listOf("M6 6l12 12", "M18 6L6 18"), 20.dp, GColors.TextPrimary, 2f)
                else SvgIcon(Icons.Back, 22.dp, GColors.TextPrimary, if (plain) 1.8f else 2f)
            }
            Spacer(Modifier.size(if (plain) 4.dp else 14.dp))
            if (subtitle == null) {
                BasicText(
                    title, modifier = Modifier.weight(1f), maxLines = if (download) 1 else Int.MAX_VALUE, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    style = label(if (download) 17 else 20, GColors.TextPrimary, if (plain) FontWeight.Medium else FontWeight.SemiBold),
                )
            } else {
                Column(Modifier.weight(1f)) {
                    BasicText(title, maxLines = 1, style = label(19, GColors.TextPrimary, FontWeight.SemiBold))
                    BasicText(subtitle, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = label(12, GColors.TextSecondary))
                }
            }
            action?.invoke()
            if (download) Box(Modifier.size(width = 36.dp, height = 44.dp).clip(RoundedCornerShape(12.dp)).clickable { ownPage.exportOpen = true }, contentAlignment = Alignment.Center) {
                SvgIcon(listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14"), 21.dp, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.AmberText, 1.8f)
            }
        }
        Spacer(Modifier.height(gap))
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

// ---- History ----

/** Lists shorter than this need neither the fast-scroll bar nor the back-to-top button. */
private const val FAST_SCROLL_MIN_ITEMS = 14

/**
 * Fast-scroll bar on the right edge of a long list: drag the thumb to jump through the list. After scrolling down a
 * small round button appears at the bottom to go back to the top in one tap. Nothing is drawn for a short list.
 */
@Composable
private fun HistoryFastScroll(state: androidx.compose.foundation.lazy.LazyListState, count: Int, modifier: Modifier = Modifier) {
    if (count < FAST_SCROLL_MIN_ITEMS) return
    val scope = rememberCoroutineScope()
    var heightPx by remember { mutableStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val thumbPx = with(density) { 56.dp.toPx() }
    val first = state.firstVisibleItemIndex
    val progress = if (count <= 1) 0f else (first.toFloat() / (count - 1)).coerceIn(0f, 1f)
    val trackPx = (heightPx - thumbPx).coerceAtLeast(1f)
    // v0.1.396 (samples E130.1, E131-B): light look: a thin grey bar right at the screen edge, outside the cards; while the list
    // moves (finger on the list or on the bar) it turns thicker and blue and floats over the cards without moving them
    val light = WhiteLook.on
    val moving = state.isScrollInProgress || dragging
    var active by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(moving) {
        if (moving) active = true else { kotlinx.coroutines.delay(700); active = false }
    }
    val barW = if (light) 14.dp else 20.dp
    Box(modifier.fillMaxHeight().then(if (light) Modifier.offset(x = 7.dp) else Modifier).width(barW).onSizeChanged { heightPx = it.height }) {
        if (light) Box(
            Modifier.offset { androidx.compose.ui.unit.IntOffset(0, (progress * trackPx).toInt()) }
                .align(Alignment.TopEnd).padding(end = 1.dp).width(if (active) 6.dp else 2.5.dp).height(56.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (active) WhiteLook.Blue else Color(0xFFB0B4BC)),
        ) else Box(
            Modifier.offset { androidx.compose.ui.unit.IntOffset(0, (progress * trackPx).toInt()) }
                .align(Alignment.TopEnd).width(if (dragging) 20.dp else 8.dp).height(56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (dragging) GColors.Amber else GColors.TextSecondary.copy(alpha = 0.55f)),
        )
        // The touch area is wider than the thumb so it is easy to grab
        Box(
            Modifier.fillMaxHeight().width(barW).align(Alignment.TopEnd).mouseGrab().pointerInput(count, heightPx) {
                detectVerticalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    val f = ((change.position.y - thumbPx / 2f) / trackPx).coerceIn(0f, 1f)
                    val target = (f * (count - 1)).toInt().coerceIn(0, count - 1)
                    scope.launch { state.scrollToItem(target) }
                }
            },
        )
    }
    if (first > 3) {
        Box(Modifier.fillMaxSize()) {
            Box(
                // v0.1.388 (sample E110): at the bottom right corner; in the light look soft blue with a blue arrow (the Next key colours)
                Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 14.dp).size(44.dp)
                    .then(if (WhiteLook.on) Modifier.whiteSoft(CircleShape) else Modifier).clip(CircleShape)
                    .background(if (WhiteLook.on) WhiteLook.EqSoft else GColors.Amber).clickable { scope.launch { state.animateScrollToItem(0) } },
                contentAlignment = Alignment.Center,
            ) { SvgIcon(Icons.ChevronUp, 22.dp, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Ink, 2.4f) }
        }
    }
}

@Composable
fun HistoryScreen(
    onBack: () -> Unit, onUse: (String) -> Unit, onAdd: (String) -> Unit, onOpenAccount: () -> Unit,
    onToKhata: (KhataPrefill) -> Unit = {}, vm: AccountViewModel = viewModel(),
) {
    val entries by vm.entries.collectAsState()
    val user by vm.user.collectAsState()
    val syncError by vm.syncError.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }
    val historyListState = androidx.compose.foundation.lazy.rememberLazyListState()
    var showBin by remember { mutableStateOf(false) }
    if (showBin) {
        RecycleBinScreen(onBack = { showBin = false }, initialFilter = 1)
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    // A cloud change the server refused (for example a rule) is shown once instead of failing silently
    val writeError by vm.writeError.collectAsState()
    LaunchedEffect(writeError) {
        writeError?.let {
            Toast.makeText(context, t("Could not save the change: $it", "পরিবর্তন সেভ হয়নি: $it"), Toast.LENGTH_LONG).show()
            vm.clearWriteError()
        }
    }
    // Pin and star marks live on this phone
    com.lantechbd.onemate.data.HistoryFlags.init(context)
    // Star filter: when on, only the starred lines are listed. Pinned lines always come first.
    var showStarred by remember { mutableStateOf(false) }
    val pinnedIds = com.lantechbd.onemate.data.HistoryFlags.pinned
    val starredIds = com.lantechbd.onemate.data.HistoryFlags.starred
    // The filter bar: every line is turned into a search row once; the search itself runs off the main thread
    var filterQuery by remember { mutableStateOf(com.lantechbd.onemate.engine.HistoryFilter.Query()) }
    // The filter bar stays hidden until the search icon is pressed
    var showFilter by remember { mutableStateOf(false) }
    // The sync button: turns while the history is being synced
    val app = context.applicationContext as com.lantechbd.onemate.OneMateApp
    var syncing by remember { mutableStateOf(false) }
    val spinTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "sync")
    val spin by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable<Float>(
            animation = androidx.compose.animation.core.tween<Float>(durationMillis = 900, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "spin",
    )
    val filterRows = remember(entries, starredIds, pinnedIds) {
        entries.map { e ->
            com.lantechbd.onemate.engine.HistoryFilter.makeRow(
                e.id, e.createdAt, e.name, e.notes,
                com.lantechbd.onemate.data.Geo.placeOf(e.geo) + " " + e.geo.split(';').getOrNull(2).orEmpty(),
                e.expression, e.result, e.id in starredIds, e.id in pinnedIds, e.locked,
            )
        }
    }
    val filterOutcome by produceState<com.lantechbd.onemate.engine.HistoryFilter.Outcome?>(null, filterRows, filterQuery) {
        if (!filterQuery.active) {
            value = null
        } else {
            kotlinx.coroutines.delay(180)
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                com.lantechbd.onemate.engine.HistoryFilter.apply(filterRows, filterQuery)
            }
        }
    }
    val byId = remember(entries) { entries.associateBy { it.id } }
    // v0.1.319: the date filter of the Synced row
    val dateRange = remember { HistoryRange() }
    val shownAll = remember(entries, showStarred, pinnedIds, starredIds, filterOutcome, byId) {
        val found = filterOutcome
        if (found != null) {
            found.rows.mapNotNull { byId[it.id] }
        } else {
            val base = if (showStarred) entries.filter { it.id in starredIds } else entries
            base.filter { it.id in pinnedIds } + base.filter { it.id !in pinnedIds }
        }
    }
    val shown = remember(shownAll, dateRange.mode, dateRange.from, dateRange.to) {
        if (dateRange.mode == 0) shownAll else { val now = System.currentTimeMillis(); shownAll.filter { dateRange.keeps(it.createdAt, now) } }
    }
    val hasPin by vm.hasPin.collectAsState()
    var pinStep by remember { mutableStateOf<PinStep?>(null) }
    var pinError by remember { mutableStateOf<String?>(null) }
    var failedTries by remember { mutableStateOf(0) }
    var blockedUntil by remember { mutableStateOf(0L) }
    fun closePin() { pinStep = null; pinError = null }
    // Selection mode: several lines can be marked and saved to the khata as one combined entry.
    var selectMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    fun endSelect() { selectMode = false; selected = emptySet() }
    // Delete of the marked lines asks once, then moves them to the Recycle Bin
    var confirmDeleteMarked by remember { mutableStateOf(false) }
    // Renaming an entry, editing the label of one number, and exporting marked lines as PDF / JPG
    var renameFor by remember { mutableStateOf<HistoryEntry?>(null) }
    var noteEdit by remember { mutableStateOf<Pair<HistoryEntry, String>?>(null) }
    // Export of the marked lines: the dialog asks for the format, then the file is made and shared or saved
    var exportAsk by remember { mutableStateOf(false) }
    // When set, Export from a line's own icon handles only this line instead of the marked lines
    var exportOne by remember { mutableStateOf<HistoryEntry?>(null) }
    // v0.1.455: Download in the three-dot menu takes every line that is on the page
    var exportAll by remember { mutableStateOf<Set<String>?>(null) }
    fun exportIds(): Set<String> = exportOne?.let { setOf(it.id) } ?: exportAll ?: selected
    // Tap on a line: choose View (full-screen details) or Import (send to the calculator)
    var choiceFor by remember { mutableStateOf<HistoryEntry?>(null) }
    var viewFor by remember { mutableStateOf<HistoryEntry?>(null) }
    var saveFile by remember { mutableStateOf<java.io.File?>(null) }
    val saveAs = androidx.activity.compose.rememberLauncherForActivityResult(com.lantechbd.onemate.data.CreateAnyDocument()) { uri ->
        val f = saveFile
        if (uri != null && f != null) {
            val ok = com.lantechbd.onemate.data.KhataReport.save(context, f, uri)
            com.lantechbd.onemate.data.ProblemLog.add(context, "save", "name=${f.name} ok=$ok uri=$uri")
            Toast.makeText(context, if (ok) t("Saved", "সেভ হয়েছে") else t("Could not save the file", "ফাইল সেভ করা যায়নি"), Toast.LENGTH_SHORT).show()
        }
        saveFile = null
    }
    // Several files at once are written into a folder the user picks
    var saveFiles by remember { mutableStateOf<List<Pair<java.io.File, String>>>(emptyList()) }
    val folderPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()) { folder ->
        val list = saveFiles
        saveFiles = emptyList()
        if (folder != null && list.isNotEmpty()) {
            val n = com.lantechbd.onemate.data.HistoryExport.saveMany(context, list, folder)
            if (n < list.size) com.lantechbd.onemate.data.ProblemLog.add(context, "save", "folder: $n of ${list.size} saved")
            Toast.makeText(context, t("$n of ${list.size} files saved.", "${list.size}টির মধ্যে ${n}টি ফাইল সেভ হয়েছে।"), Toast.LENGTH_LONG).show()
        }
    }
    fun export(formats: List<com.lantechbd.onemate.data.ExportFormat>, share: Boolean) {
        val chosen = entries.filter { it.id in exportIds() }.sortedBy { it.createdAt }
        exportOne = null
        exportAll = null
        if (chosen.isEmpty() || formats.isEmpty()) return
        scope.launch {
            try {
                val files = mutableListOf<Pair<java.io.File, String>>()
                for (format in formats) {
                    try {
                        val (file, count) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                            com.lantechbd.onemate.data.HistoryExport.createAny(context, chosen, format, UiSettings.shownBangla)
                        }
                        if (count < chosen.size) Toast.makeText(context, t("The picture holds the first $count lines. Use PDF for more.", "ছবিতে প্রথম $count টি লাইন ধরেছে। বেশি হলে PDF নিন।"), Toast.LENGTH_LONG).show()
                        files += file to format.mime
                    } catch (ex: Exception) {
                        // Keep the other formats; tell the user which one failed and why
                        val why = "${format.label}: ${ex.message ?: ex.javaClass.simpleName}"
                        com.lantechbd.onemate.data.ProblemLog.add(context, "export", why)
                        Toast.makeText(context, why, Toast.LENGTH_LONG).show()
                    }
                }
                if (files.isEmpty()) return@launch
                if (share) {
                    try { com.lantechbd.onemate.data.HistoryExport.shareMany(context, files, "OneMate") } catch (ex: Exception) {
                        com.lantechbd.onemate.data.ProblemLog.add(context, "share", ex.toString())
                        Toast.makeText(context, t("No app to share with", "শেয়ার করার অ্যাপ নেই"), Toast.LENGTH_SHORT).show()
                    }
                } else if (files.size == 1) {
                    saveFile = files[0].first
                    try { saveAs.launch(files[0].first.name to files[0].second) } catch (ex: Exception) { Toast.makeText(context, t("Could not open the save screen", "সেভ স্ক্রিন খোলা যায়নি"), Toast.LENGTH_SHORT).show(); saveFile = null }
                } else {
                    saveFiles = files
                    try { folderPicker.launch(null) } catch (ex: Exception) { Toast.makeText(context, t("Could not open the save screen", "সেভ স্ক্রিন খোলা যায়নি"), Toast.LENGTH_SHORT).show(); saveFiles = emptyList() }
                }
            } catch (ex: Exception) {
                Toast.makeText(context, t("Could not create the file", "ফাইল বানানো যায়নি"), Toast.LENGTH_LONG).show()
            }
        }
    }
    // Locked entries are only shared or saved after the app PIN is entered
    fun exportGuarded(formats: List<com.lantechbd.onemate.data.ExportFormat>, share: Boolean) {
        val hasLocked = entries.any { it.id in exportIds() && it.locked }
        if (hasLocked) { pinError = null; pinStep = PinStep.Export(formats, share) } else export(formats, share)
    }
    var histMenu by remember { mutableStateOf(false) }
    Page(
        title = t("History", "হিস্টোরি"),
        onBack = onBack,
        gap = 0.dp,
        plain = WhiteLook.on,
        action = {
            if (WhiteLook.on && !selectMode) {
                // v0.1.380 (sample E80): search, star and a three-dot menu with Select, Clear all and the deleted lines
                if (entries.isNotEmpty()) Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable {
                        if (showFilter) filterQuery = com.lantechbd.onemate.engine.HistoryFilter.Query()
                        showFilter = !showFilter
                    },
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(listOf("M17 10.5a6.5 6.5 0 1 1-13 0a6.5 6.5 0 1 1 13 0", "M15.5 15.5L20 20"), 20.dp, if (showFilter) HistLight.Blue else HistLight.Ink, 1.7f) }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable { showStarred = !showStarred }, contentAlignment = Alignment.Center) {
                    SvgIcon(Icons.Star, 20.dp, if (showStarred) GColors.Amber else HistLight.Ink, 1.7f)
                }
                Box {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable { histMenu = true }, contentAlignment = Alignment.Center) {
                        SvgIcon(listOf("M12 5h.01", "M12 12h.01", "M12 19h.01"), 20.dp, HistLight.Ink, 2.6f)
                    }
                    if (histMenu) HistLightMenu(
                        buildList<Pair<Triple<List<String>, String, Boolean>, () -> Unit>> {
                            if (entries.isNotEmpty()) add(Triple(listOf("M5 12.5l4.5 4.5L19 7.5"), t("Select", "বাছাই"), false) to { selectMode = true })
                            if (shown.isNotEmpty()) add(Triple(listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14"), t("Download (picture / PDF)", "ডাউনলোড (ছবি / PDF)"), false) to { exportOne = null; exportAll = shown.map { it.id }.toSet(); exportAsk = true })
                            add(Triple(Icons.Trash, t("Deleted lines", "মুছে ফেলা লাইন"), false) to { showBin = true })
                            if (entries.any { !it.locked }) add(Triple(Icons.Close, t("Clear all", "সব মুছুন"), true) to { confirmClear = true })
                        },
                    ) { histMenu = false }
                }
            } else if (selectMode) {
                val allSelected = shown.isNotEmpty() && selected.size == shown.size
                BasicText(
                    if (allSelected) t("Clear all marks", "মার্ক তুলুন") else t("Select all", "সব বাছাই"),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { selected = if (allSelected) emptySet() else shown.map { it.id }.toSet() }.padding(10.dp),
                    style = label(14, GColors.Amber, FontWeight.SemiBold),
                )
                BasicText(
                    t("Cancel", "বাতিল"),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { endSelect() }.padding(10.dp),
                    style = label(14, GColors.Amber, FontWeight.SemiBold),
                )
            } else if (entries.isNotEmpty()) {
                BasicText(
                    t("Select", "বাছাই"),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { selectMode = true }.padding(10.dp),
                    style = label(14, GColors.Amber, FontWeight.SemiBold),
                )
            }
            // v0.1.388: the light look has its own search and star above, so these two are drawn only in the other looks
            if (!selectMode) {
                if (!WhiteLook.on && entries.isNotEmpty()) Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable {
                        if (showFilter) filterQuery = com.lantechbd.onemate.engine.HistoryFilter.Query()
                        showFilter = !showFilter
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    SvgIcon(listOf("M3 10a7 7 0 1 0 14 0a7 7 0 1 0-14 0", "M21 21l-6-6"), 22.dp, if (showFilter) GColors.Amber else GColors.TextSecondary, if (showFilter) 2.4f else 1.8f)
                }
                if (!WhiteLook.on) Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable { showStarred = !showStarred }, contentAlignment = Alignment.Center) {
                    SvgIcon(Icons.Star, 22.dp, if (showStarred) GColors.Amber else GColors.TextSecondary, if (showStarred) 2.4f else 1.8f)
                }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable { showBin = true }, contentAlignment = Alignment.Center) {
                    SvgIcon(Icons.Trash, 20.dp, GColors.TextSecondary, 1.8f)
                }
            }
        },
    ) {
        BackHandler(enabled = selectMode) { endSelect() }
        Box(Modifier.fillMaxSize()) {
        // The sync state (tap to sync now), used by the old row and by the first day line of the light look
        val syncChip: @Composable () -> Unit = {
                    val synced = user != null && !syncError
                    val tint = if (synced) (if (WhiteLook.on) HistLight.Green else GColors.Amber) else GColors.TextSecondary
                    Row(
                        Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                            if (user == null && vm.configured) { onOpenAccount(); return@clickable }
                            if (syncing) return@clickable
                            scope.launch {
                                syncing = true
                                val ok = try { app.sync.syncNow() } catch (ex: Exception) { false }
                                syncing = false
                                Toast.makeText(
                                    context,
                                    if (ok) t("Synced", "সিঙ্ক হয়েছে") else t("Could not reach the server. Check your internet.", "সার্ভারে পৌঁছানো যায়নি। ইন্টারনেট দেখুন।"),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }.padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        SvgIcon(
                            listOf("M7 18a4 4 0 0 1-0.5-7.97 5.5 5.5 0 0 1 10.6 1.47A3.25 3.25 0 0 1 17 18z"), 18.dp, tint, 1.8f,
                            modifier = Modifier.graphicsLayer { rotationZ = if (syncing) spin else 0f },
                        )
                        BasicText(
                            when {
                                syncing -> t("Syncing…", "সিঙ্ক হচ্ছে…")
                                user == null && vm.configured -> t("Sign in to sync", "সিঙ্কের জন্য লগইন")
                                user == null -> t("This device", "এই ডিভাইস")
                                syncError -> t("Not synced", "সিঙ্ক হয়নি")
                                else -> t("Synced", "সিঙ্ক হয়েছে")
                            },
                            style = label(12, tint),
                        )
                    }
        }
        Column {
            if (WhiteLook.on && !selectMode) {
                // v0.1.380 (sample E80): the date filters as tabs in a light block
                // v0.1.388 (sample E111): the sync state sits at the right end of the tabs
                HistoryLightTabs(dateRange, trailing = syncChip)
            } else {
            // One small row under the title: the sync state on the left, "Clear all" on the right (a hint while lines are being marked)
            Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                if (selectMode) {
                    BasicText(t("Tap lines to mark them", "লাইন ট্যাপ করে মার্ক করুন"), style = label(12, GColors.TabText))
                } else {
                    syncChip()
                    Spacer(Modifier.weight(1f))
                    // v0.1.319: All, 7, 15, 30 days and Custom stand in the gap, small words without frames
                    HistoryDateWords(dateRange)
                    Spacer(Modifier.weight(1f))
                    if (entries.any { !it.locked }) BasicText(
                        t("Clear all", "সব মুছুন"),
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { confirmClear = true }.padding(horizontal = 6.dp, vertical = 3.dp),
                        style = label(13, GColors.Amber, FontWeight.SemiBold),
                    )
                }
            }
            }
            // The filter bar is at the top so the keyboard never covers it
            if (!selectMode && entries.isNotEmpty() && showFilter) {
                Spacer(Modifier.height(6.dp))
                HistoryFilterBar(
                    query = filterQuery, onQuery = { filterQuery = it },
                    count = filterOutcome?.count ?: shown.size, total = filterOutcome?.total ?: 0.0, counted = filterOutcome?.counted ?: 0,
                    loading = filterQuery.active && filterOutcome == null,
                )
                Spacer(Modifier.height(8.dp))
            }
            if (shown.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    BasicText(
                        if (dateRange.mode != 0) t("No line in these days.", "এই দিনগুলোতে কোনো লাইন নেই।")
                        else if (filterQuery.active) t("No line matches these filters.", "এই ফিল্টারে কোনো লাইন মেলেনি।")
                        else if (showStarred) t("No starred lines yet. Tap the star icon on a line to add it here.", "এখনও কোনো স্টার দেওয়া লাইন নেই। লাইনের স্টার আইকনে চাপ দিন।")
                        else t("Your finished calculations (press =) appear here.", "আপনার শেষ করা হিসাব (= চাপুন) এখানে দেখা যাবে।"),
                        style = label(15), modifier = Modifier.padding(32.dp),
                    )
                }
            } else {
                val rowFor: @Composable (HistoryEntry, Boolean, Boolean) -> Unit = { e, first, last ->
                        HistoryRow(
                            e, first = first, last = last,
                            selectMode = selectMode,
                            marked = e.id in selected,
                            onUse = {
                                if (selectMode) selected = if (e.id in selected) selected - e.id else selected + e.id
                                else choiceFor = e
                            },
                            onView = { viewFor = e },
                            onImport = {
                                // A tool entry has no expression to type again: its first number is used instead
                                if (e.expression.startsWith(com.lantechbd.onemate.data.TOOL_MARK)) Regex("-?[0-9]+([.][0-9]+)?").find(e.result)?.value?.let { onUse(it) }
                                else onUse(e.expression)
                            },
                            onAdd = {
                                if (e.expression.startsWith(com.lantechbd.onemate.data.TOOL_MARK)) Regex("-?[0-9]+([.][0-9]+)?").find(e.result)?.value?.let { onAdd(it) }
                                else onAdd(e.expression)
                            },
                            onCopyResult = {
                                // Copies only the value after "=": the message comes first so it shows at once, however fast the taps are.
                                // Android 13 and newer shows its own confirmation, so the app's message is for older phones only
                                if (com.lantechbd.onemate.engine.CopyRules.appSaysCopied(android.os.Build.VERSION.SDK_INT)) {
                                    InstantToast.show(context, t("Copied: ${e.result}", "কপি হয়েছে: ${e.result}"))
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("OneMate", e.result)
                                cm.setPrimaryClip(clip)
                                com.lantechbd.onemate.data.PasteHistory.add(context, e.result)
                            },
                            onTogglePin = { com.lantechbd.onemate.data.HistoryFlags.togglePinned(e.id) },
                            onToggleStar = { com.lantechbd.onemate.data.HistoryFlags.toggleStarred(e.id) },
                            onExport = { exportOne = e; exportAsk = true },
                            onLongPress = { selectMode = true; selected = selected + e.id },
                            onRename = { renameFor = e },
                            onEditNote = { token -> noteEdit = e to token },
                            onToKhata = { onToKhata(khataCombine(listOf(e))) },
                            onToggleLock = {
                                when {
                                    e.locked -> { pinError = null; pinStep = PinStep.Unlock(e.id) }
                                    hasPin -> vm.setLocked(e.id, true)
                                    else -> { pinError = null; pinStep = PinStep.Create(e.id) }
                                }
                            },
                            onSplit = { i ->
                                if (e.locked) Toast.makeText(context, t("This entry is locked. Tap the lock and enter your PIN first.", "এই হিসাবটি লক করা। আগে লকে চাপ দিয়ে পিন দিন।"), Toast.LENGTH_SHORT).show()
                                else if (vm.splitEntry(e.id, i)) InstantToast.show(context, t("Split into two cards", "দুটি কার্ডে ভাগ হয়েছে"))
                            },
                            onDelete = {
                                if (e.locked) Toast.makeText(context, t("This entry is locked. Tap the lock and enter your PIN first.", "এই হিসাবটি লক করা। আগে লকে চাপ দিয়ে পিন দিন।"), Toast.LENGTH_SHORT).show()
                                else {
                                    vm.deleteEntry(e.id)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    InstantToast.show(context, t("Moved to the Recycle Bin", "রিসাইকেল বিনে গেছে"))
                                }
                            },
                        )
                }
                // v0.1.380: the light look groups the lines by day (pinned lines first, under their own heading)
                val groups = remember(shown, pinnedIds) { historyDayGroups(shown, pinnedIds) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                PullToRefresh(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), state = historyListState, verticalArrangement = Arrangement.spacedBy(if (WhiteLook.on && !selectMode) 2.dp else 8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = if (selectMode) 90.dp else 0.dp, end = if (shown.size >= FAST_SCROLL_MIN_ITEMS && !WhiteLook.on) 22.dp else 0.dp)) {
                    if (WhiteLook.on && !selectMode) {
                        groups.forEachIndexed { gi, g ->
                            // v0.1.388 (sample E111): no "TODAY" heading (the first lines are today's); the sync state moved to the tabs
                            if (g.first != t("TODAY", "আজ")) item(key = "day_" + gi + "_" + g.first) {
                                Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = if (gi == 0) 10.dp else 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    BasicText(g.first, modifier = Modifier.weight(1f), style = label(11, HistLight.Mute, FontWeight.SemiBold).copy(letterSpacing = 0.3.sp))
                                }
                            } else if (gi == 0) item(key = "day_top") { Spacer(Modifier.height(6.dp)) }
                            items(g.second, key = { it.id }) { e -> rowFor(e, e.id == g.second.first().id, e.id == g.second.last().id) }
                        }
                    } else items(shown, key = { it.id }) { e -> rowFor(e, true, true) }
                }
                }
                // A long list gets a draggable fast-scroll bar and a one-tap "back to the top" button
                HistoryFastScroll(historyListState, shown.size, Modifier.align(Alignment.CenterEnd))
                }
            }
        }
        if (selectMode) {
            val chosen = entries.filter { it.id in selected }
            val combined = khataCombine(chosen)
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier.weight(1.6f).height(58.dp).clip(RoundedCornerShape(18.dp))
                        .background(if (chosen.isEmpty()) GColors.SurfaceHigh else GColors.Amber)
                        .clickable(enabled = chosen.isNotEmpty()) { onToKhata(combined); endSelect() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (chosen.isEmpty()) {
                        BasicText(t("Mark lines", "লাইন মার্ক করুন"), maxLines = 1, style = label(14, GColors.TextSecondary, FontWeight.Bold))
                    } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BasicText(t("Khata (${chosen.size})", "খাতা (${chosen.size})"), maxLines = 1, style = label(14, GColors.Ink, FontWeight.Bold))
                        // A very long total is written short here; the khata page shows all of it
                        BasicText("${UiSettings.currency} ${com.lantechbd.onemate.engine.AmountShort.compact(combined.amount)}", maxLines = 1, style = label(12, GColors.Ink, FontWeight.Medium))
                    }
                }
                Box(
                    Modifier.weight(0.9f).height(58.dp).clip(RoundedCornerShape(18.dp)).background(GColors.SurfaceHigh)
                        .clickable(enabled = chosen.isNotEmpty()) { exportAsk = true },
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Export", "এক্সপোর্ট"), maxLines = 1, style = label(15, if (chosen.isEmpty()) GColors.TextSecondary else GColors.TextPrimary, FontWeight.Bold)) }
                // v0.1.280: lines that continue each other (each starts with the result before it) become one card
                Box(
                    Modifier.weight(0.9f).height(58.dp).clip(RoundedCornerShape(18.dp)).background(GColors.SurfaceHigh)
                        .clickable(enabled = chosen.size >= 2) {
                            if (vm.mergeEntries(selected)) { endSelect(); InstantToast.show(context, t("Joined into one card", "এক কার্ডে জোড়া লেগেছে")) }
                            else InstantToast.show(context, t("These lines are not one chain. Mark lines where each starts with the result before it (and none is locked).", "এগুলো একটানা হিসাব নয়। যেগুলোর প্রতিটি আগের ফলাফল দিয়ে শুরু, সেগুলো মার্ক করুন (লক করা থাকবে না)।"))
                        },
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Merge", "মার্জ"), maxLines = 1, style = label(15, if (chosen.size >= 2) GColors.TextPrimary else GColors.TextSecondary, FontWeight.Bold)) }
                Box(
                    Modifier.weight(0.8f).height(58.dp).clip(RoundedCornerShape(18.dp)).background(GColors.SurfaceHigh)
                        .clickable(enabled = chosen.isNotEmpty()) { confirmDeleteMarked = true },
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Delete", "ডিলিট"), maxLines = 1, style = label(15, if (chosen.isEmpty()) GColors.TextSecondary else GColors.Give, FontWeight.Bold)) }
            }
        }
        }
    }
    choiceFor?.let { e ->
        HistoryChoiceDialog(
            entry = e,
            onView = { viewFor = e; choiceFor = null },
            onImport = { choiceFor = null; onUse(e.expression) },
            onAdd = { choiceFor = null; onAdd(e.expression) },
            onDismiss = { choiceFor = null },
        )
    }
    viewFor?.let { e -> HistoryViewScreen(e, onExport = { exportOne = e; exportAsk = true }, onClose = { viewFor = null }) }
    if (exportAsk) {
        ShareDownloadDialog(
            title = t("Export ${exportIds().size} lines", "${exportIds().size} টি লাইন এক্সপোর্ট"),
            onShare = { f -> exportAsk = false; exportGuarded(f, true) },
            onDownload = { f -> exportAsk = false; exportGuarded(f, false) },
            onDismiss = { exportAsk = false; exportOne = null; exportAll = null },
        )
    }
    renameFor?.let { e ->
        TextPromptDialog(
            title = t("Name of this calculation", "হিসাবটির নাম"), subtitle = "${e.expression} = ${e.result}",
            initial = e.name, hint = t("e.g. whose account", "যেমন কার হিসাব"),
            onSave = { vm.rename(e.id, it); renameFor = null }, onDismiss = { renameFor = null },
        )
    }
    noteEdit?.let { (e, token) ->
        val current = e.notes.lines().firstOrNull { it.substringBefore('\t') == token }?.substringAfter('\t').orEmpty()
        TextPromptDialog(
            title = t("What is this number?", "এই সংখ্যাটি কিসের?"), subtitle = com.lantechbd.onemate.calc.numberKeyTitle(token, e.expression),
            initial = current, hint = t("e.g. banana price", "যেমন কলার দাম"),
            onSave = { text ->
                val clean = text.trim().take(60)
                val kept = e.notes.lines().filter { it.contains('\t') && it.substringBefore('\t') != token }
                val updated = if (clean.isEmpty()) kept else kept + (token + "\t" + clean)
                vm.setNotes(e.id, updated.joinToString("\n")); noteEdit = null
            },
            onDismiss = { noteEdit = null },
        )
    }
    if (confirmDeleteMarked) {
        val lockedMarked = entries.count { it.id in selected && it.locked }
        ConfirmDialog(
            title = t("Delete ${selected.size} lines?", "${selected.size} টি লাইন ডিলিট করবেন?"),
            message = t("The marked lines move to the Recycle Bin. You can restore them there for ${TrashRepository.KEEP_DAYS} days.", "মার্ক করা লাইনগুলো রিসাইকেল বিনে যাবে। ${TrashRepository.KEEP_DAYS} দিন পর্যন্ত সেখান থেকে ফিরিয়ে আনা যাবে।") +
                (if (lockedMarked > 0) t(" Locked lines ($lockedMarked) stay.", " লক করা লাইন ($lockedMarked টি) থেকে যাবে।") else ""),
            confirmLabel = t("Delete", "ডিলিট"),
            onConfirm = {
                val moved = vm.deleteEntries(selected)
                confirmDeleteMarked = false
                endSelect()
                InstantToast.show(context, t("$moved lines moved to the Recycle Bin", "$moved টি লাইন রিসাইকেল বিনে গেছে"))
            },
            onDismiss = { confirmDeleteMarked = false },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = t("Clear all history?", "সব হিস্টোরি মুছবেন?"),
            message = t("All lines move to the Recycle Bin. You can restore them there for ${TrashRepository.KEEP_DAYS} days.", "সব লাইন রিসাইকেল বিনে যাবে। ${TrashRepository.KEEP_DAYS} দিন পর্যন্ত সেখান থেকে ফিরিয়ে আনা যাবে।") +
                (if (entries.any { it.locked }) t(" Locked entries stay.", " লক করা হিসাবগুলো থেকে যাবে।") else ""),
            confirmLabel = t("Clear", "মুছুন"),
            onConfirm = { vm.clearHistory(); confirmClear = false },
            onDismiss = { confirmClear = false },
        )
    }
    // A typed PIN is checked here; five wrong tries in a row block further tries for 30 seconds
    fun checkPin(pin: String, onRight: suspend () -> Unit) {
        if (System.currentTimeMillis() < blockedUntil) {
            pinError = t("Too many wrong attempts. Try again in 30 seconds.", "অনেকবার ভুল হয়েছে। ৩০ সেকেন্ড পরে আবার চেষ্টা করুন।")
        } else scope.launch {
            if (vm.verifyPin(pin)) {
                failedTries = 0
                onRight()
            } else {
                failedTries++
                if (failedTries >= 5) { failedTries = 0; blockedUntil = System.currentTimeMillis() + 30_000L }
                pinError = t("Wrong PIN.", "ভুল পিন।")
            }
        }
    }
    when (val step = pinStep) {
        is PinStep.Create -> PinDialog(
            title = t("Create your PIN", "আপনার পিন তৈরি করুন"),
            message = t("Choose a $PIN_MIN-$PIN_MAX digit PIN. It unlocks protected entries, and the same PIN is used for all of them. If you forget it, you can reset it with your Google account.", "$PIN_MIN-$PIN_MAX সংখ্যার একটি পিন দিন। এই একই পিন দিয়ে সব সুরক্ষিত হিসাব খোলা যাবে। ভুলে গেলে Google অ্যাকাউন্ট দিয়ে রিসেট করা যাবে।"),
            submitLabel = t("Save and lock", "সেভ করে লক করুন"),
            confirmField = true,
            error = pinError,
            onSubmit = { pin, confirm ->
                val bad = newPinError(pin, confirm)
                when {
                    bad != null -> pinError = bad
                    vm.pinSyncing -> pinError = t("Still checking your account. Try again in a moment.", "অ্যাকাউন্ট যাচাই চলছে। একটু পরে আবার চেষ্টা করুন।")
                    else -> scope.launch {
                        vm.setPin(pin)
                        step.entryId?.let { vm.setLocked(it, true) }
                        closePin()
                    }
                }
            },
            onDismiss = ::closePin,
        )
        is PinStep.Unlock -> PinDialog(
            title = t("Enter PIN to unlock", "খুলতে পিন দিন"),
            message = t("This entry is protected. After unlocking you can delete it.", "এই হিসাবটি সুরক্ষিত। খোলার পর এটি মুছতে পারবেন।"),
            submitLabel = t("Unlock", "খুলুন"),
            confirmField = false,
            error = pinError,
            onSubmit = { pin, _ ->
                checkPin(pin) { vm.setLocked(step.entryId, false); closePin() }
            },
            onDismiss = ::closePin,
            extra = {
                BasicText(
                    t("Forgot PIN?", "পিন ভুলে গেছেন?"),
                    modifier = Modifier.clickable {
                        val activity = context.findActivity()
                        if (user == null || activity == null) {
                            Toast.makeText(context, t("Sign in with Google to reset your PIN.", "পিন রিসেট করতে Google দিয়ে লগইন করুন।"), Toast.LENGTH_LONG).show()
                        } else scope.launch {
                            when (val r = vm.reauthenticate(activity)) {
                                SignInResult.Success -> { pinError = null; pinStep = PinStep.Reset }
                                SignInResult.Cancelled -> {}
                                else -> Toast.makeText(context, t("Could not confirm your Google account. Please try again.", "Google অ্যাকাউন্ট নিশ্চিত করা যায়নি। আবার চেষ্টা করুন।"), Toast.LENGTH_LONG).show()
                            }
                        }
                    }.padding(vertical = 4.dp),
                    style = label(14, GColors.Amber, FontWeight.SemiBold),
                )
            },
        )
        is PinStep.Export -> PinDialog(
            title = t("Enter PIN to continue", "চালিয়ে যেতে পিন দিন"),
            message = t("Some marked entries are locked. Enter your PIN to share or save them.", "মার্ক করা কিছু হিসাব লক করা। শেয়ার বা সেভ করতে পিন দিন।"),
            submitLabel = t("Continue", "চালিয়ে যান"),
            confirmField = false,
            error = pinError,
            onSubmit = { pin, _ ->
                checkPin(pin) { closePin(); export(step.formats, step.share) }
            },
            onDismiss = { exportOne = null; exportAll = null; closePin() },
        )
        PinStep.Reset -> PinDialog(
            title = t("Set a new PIN", "নতুন পিন দিন"),
            message = t("Your Google account is confirmed. Your protected entries stay locked with the new PIN.", "আপনার Google অ্যাকাউন্ট নিশ্চিত হয়েছে। সুরক্ষিত হিসাবগুলো নতুন পিনে লক থাকবে।"),
            submitLabel = t("Save PIN", "পিন সেভ করুন"),
            confirmField = true,
            error = pinError,
            onSubmit = { pin, confirm ->
                val bad = newPinError(pin, confirm)
                when {
                    bad != null -> pinError = bad
                    else -> scope.launch {
                        vm.setPin(pin)
                        Toast.makeText(context, t("PIN changed", "পিন বদলানো হয়েছে"), Toast.LENGTH_SHORT).show()
                        closePin()
                    }
                }
            },
            onDismiss = ::closePin,
        )
        null -> {}
    }
}

/** Which PIN dialog is open on the history screen. */
private sealed interface PinStep {
    data class Create(val entryId: String?) : PinStep
    data class Unlock(val entryId: String) : PinStep
    data object Reset : PinStep
    data class Export(val formats: List<com.lantechbd.onemate.data.ExportFormat>, val share: Boolean) : PinStep
}

@Composable
private fun HistoryRow(
    e: HistoryEntry, selectMode: Boolean, marked: Boolean,
    onUse: () -> Unit, onView: () -> Unit, onImport: () -> Unit, onAdd: () -> Unit, onCopyResult: () -> Unit, onTogglePin: () -> Unit, onToggleStar: () -> Unit, onExport: () -> Unit, onLongPress: () -> Unit, onRename: () -> Unit, onEditNote: (String) -> Unit, onToKhata: () -> Unit, onToggleLock: () -> Unit, onDelete: () -> Unit,
    onSplit: (Int) -> Unit = {},
    first: Boolean = true, last: Boolean = true,
) {
    if (WhiteLook.on && !selectMode) {
        LightHistoryRow(e, first, last, onUse, onView, onImport, onAdd, onCopyResult, onTogglePin, onToggleStar, onExport, onLongPress, onRename, onEditNote, onToKhata, onToggleLock, onDelete, onSplit)
        return
    }
    val time = remember(e.createdAt) { SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(e.createdAt)) }
    // The list of number labels is folded by default; tap the "Details" line to open or close it
    var expanded by remember(e.id) { mutableStateOf(false) }
    val noteLines = remember(e.notes) { e.notes.lines().filter { it.contains('\t') } }
    // v0.1.280: the steps of a chained calculation (208 + 55 = 263, then + 10 = 273, ...)
    val stepList = remember(e.steps, e.expression, e.result) { com.lantechbd.onemate.data.HistoryChain.steps(e) }
    val chained = stepList.size > 1
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (marked) GColors.SurfaceHigh else GColors.Surface)
            .chosen(marked)
            .clickable(onClick = onUse)
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            // Name of the calculation (tap to rename); a small "+ name" link while it has none
            if (e.name.isNotBlank()) BasicText(e.name, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.then(if (selectMode) Modifier else Modifier.clickable(onClick = onRename)), style = label(16, GColors.TextPrimary, FontWeight.SemiBold))
            else if (!selectMode) BasicText(t("+ name", "+ নাম"), modifier = Modifier.clickable(onClick = onRename).padding(vertical = 2.dp), style = label(12, GColors.Amber, FontWeight.SemiBold))
            // A long calculation or result stays on one line (cut with "...") until "Details" is tapped.
            // Only the tap on "Details" opens it: the full calculation, the full result and the number labels.
            val longContent = e.expression.length > 26 || e.result.length > 14 || shortDecimals(e.result) != e.result
            val folded = longContent && !expanded
            BasicText(e.expression, maxLines = if (folded) 1 else Int.MAX_VALUE, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = label(15, GColors.TextSecondary))
            // Tap the result to copy only its value (a small copy icon shows that it can be copied)
            Row(
                // The copy area reaches to the right edge of the text column and 10 dp below the result, so a tap near the result copies it
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).then(if (selectMode) Modifier else Modifier.clickable(onClick = onCopyResult)).padding(end = 8.dp, top = 2.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    "= ${if (folded) shortDecimals(e.result) else e.result}",
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = if (folded) 1 else Int.MAX_VALUE, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    style = label(22, GColors.Amber, FontWeight.SemiBold),
                )
                if (!selectMode) {
                    Spacer(Modifier.width(6.dp))
                    SvgIcon(Icons.Copy, 16.dp, GColors.TextSecondary, 2f)
                }
            }
            // Details: labels the user gave to single numbers ("5 = banana price") and the full text of a long line, folded until tapped
            if (noteLines.isNotEmpty() || longContent || chained) {
                BasicText(
                    (if (expanded) "\u25BE " else "\u25B8 ") + if (chained) t("Steps (${stepList.size})", "ধাপ (${stepList.size})") else if (noteLines.isNotEmpty()) t("Details (${noteLines.size})", "বিস্তারিত (${noteLines.size})") else t("Details", "বিস্তারিত"),
                    modifier = Modifier.then(if (selectMode) Modifier else Modifier.clickable { expanded = !expanded }).padding(vertical = 4.dp),
                    style = label(13, GColors.Amber, FontWeight.SemiBold),
                )
                if (expanded && chained) stepList.forEachIndexed { i, st ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(st.text + "  =  " + st.result, modifier = Modifier.weight(1f), style = label(13, GColors.TabText))
                        // A card can be cut after any step but the last; the rest becomes a card of its own
                        if (!selectMode && i < stepList.size - 1) BasicText(
                            t("\u2702 Split here", "\u2702 এখানে আলাদা"),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onSplit(i) }.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1, style = label(12, GColors.Amber, FontWeight.SemiBold),
                        )
                    }
                }
                if (expanded) noteLines.forEach { n ->
                    val token = n.substringBefore('\t')
                    BasicText(
                        com.lantechbd.onemate.calc.numberKeyTitle(token, e.expression) + "  \u2192  " + n.substringAfter('\t'),
                        modifier = Modifier.then(if (selectMode) Modifier else Modifier.clickable { onEditNote(token) }).padding(vertical = 2.dp),
                        style = label(13, GColors.TabText),
                    )
                }
            }
            BasicText(time, style = label(11))
            PlaceNote("", e.geo, singleLine = true)
        }
        if (selectMode) {
            // Round tick box instead of the action icons while marking
            Box(
                modifier = Modifier.padding(end = 12.dp).size(26.dp).clip(CircleShape)
                    .background(if (marked) GColors.Amber else RestFill),
                contentAlignment = Alignment.Center,
            ) { if (marked) SvgIcon(listOf("M5 12.5l4.5 4.5L19 7.5"), 16.dp, GColors.Ink, 3f) }
        } else {
            // Right block, three rows of three icons, each with a tiny name below:
            // Pin | Lock | Remove, Star | Khata | View, Add | Import | Export.
            // Add puts the result of this line into the calculator after what is typed; Import brings the whole line back.
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row {
                    RowIcon(Icons.Pin, if (e.id in com.lantechbd.onemate.data.HistoryFlags.pinned) GColors.Amber else GColors.TextSecondary, if (e.id in com.lantechbd.onemate.data.HistoryFlags.pinned) 2.3f else 1.8f, t("Pin", "পিন"), onTogglePin)
                    RowIcon(if (e.locked) Icons.Lock else Icons.LockOpen, if (e.locked) GColors.Amber else GColors.TextSecondary, 2f, t("Lock", "লক"), onToggleLock)
                    RowIcon(Icons.Close, if (e.locked) GColors.SurfaceHigh else GColors.TextSecondary, 2.2f, t("Remove", "রিমুভ"), onDelete, size = 16.dp)
                }
                Row {
                    RowIcon(Icons.Star, if (e.id in com.lantechbd.onemate.data.HistoryFlags.starred) GColors.Amber else GColors.TextSecondary, if (e.id in com.lantechbd.onemate.data.HistoryFlags.starred) 2.4f else 1.8f, t("Star", "স্টার"), onToggleStar)
                    RowIcon(Icons.Notebook, GColors.Receive, 1.9f, t("Khata", "হিসাব"), onToKhata)
                    RowIcon(Icons.Eye, GColors.TextPrimary, 1.8f, t("View", "ভিউ"), onView)
                }
                Row {
                    RowIcon(Icons.Add, GColors.TextPrimary, 2.2f, t("Add", "অ্যাড"), onAdd)
                    RowIcon(Icons.Import, GColors.TextPrimary, 1.8f, t("Import", "ইম্পোর্ট"), onImport)
                    RowIcon(Icons.Export, GColors.TextPrimary, 1.8f, t("Export", "এক্সপোর্ট"), onExport)
                }
            }
        }
    }
}

/** Touch icon of a history line with a tiny name below it (42dp wide so the longest names fit on one line). */
@Composable
private fun RowIcon(icon: List<String>, color: Color, stroke: Float, name: String, onClick: () -> Unit, size: androidx.compose.ui.unit.Dp = 20.dp) {
    Column(
        Modifier.width(42.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(top = 3.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { SvgIcon(icon, size, color, stroke) }
        BasicText(name, maxLines = 1, softWrap = false, style = label(9, GColors.TextSecondary, FontWeight.Medium))
    }
}

/** Two choices after tapping a history line. */
@Composable
private fun HistoryChoiceDialog(entry: HistoryEntry, onView: () -> Unit, onImport: () -> Unit, onAdd: () -> Unit, onDismiss: () -> Unit) {
    val noRipple = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (entry.name.isNotBlank()) BasicText(entry.name, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = label(17, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(entry.expression, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = label(14, GColors.TextSecondary))
            BasicText("= " + shortDecimals(entry.result), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = label(22, GColors.Amber, FontWeight.SemiBold))
            Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onView), contentAlignment = Alignment.Center) {
                BasicText(t("View", "দেখুন"), style = label(16, GColors.TextPrimary, FontWeight.SemiBold))
            }
            Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp)).background(AccentFill).clickable(onClick = onImport), contentAlignment = Alignment.Center) {
                BasicText(t("Import to calculator", "ক্যালকুলেটরে নিন"), style = label(16, AccentInk, FontWeight.Bold))
            }
            Box(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onAdd), contentAlignment = Alignment.Center) {
                BasicText(t("Add result to calculator", "ফলাফল যোগ করুন"), style = label(16, GColors.TextPrimary, FontWeight.SemiBold))
            }
            BasicText(t("Cancel", "বাতিল"), modifier = Modifier.fillMaxWidth().clickable(onClick = onDismiss).padding(8.dp), style = label(14, GColors.TextSecondary, FontWeight.Medium).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center))
        }
    }
}

/** Full-screen details of one history line: the full name, calculation, result, number labels, time and place. Closed by the cross. */
@Composable
private fun HistoryViewScreen(e: HistoryEntry, onExport: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val time = remember(e.createdAt) { SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(e.createdAt)) }
    val notes = remember(e.notes) { e.notes.lines().filter { it.contains('\t') } }
    Box(Modifier.fillMaxSize().background(GColors.Background).windowInsetsPadding(WindowInsets.systemBars)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (e.name.isNotBlank()) BasicText(e.name, style = label(22, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(t("Calculation", "হিসাব"), style = label(12, GColors.TextSecondary, FontWeight.Medium))
            BasicText(e.expression, style = label(20, GColors.TextPrimary))
            BasicText(t("Result", "ফলাফল"), style = label(12, GColors.TextSecondary, FontWeight.Medium))
            BasicText("= " + e.result, style = label(30, GColors.Amber, FontWeight.SemiBold))
            if (notes.isNotEmpty()) {
                BasicText(t("Number labels", "সংখ্যার লেবেল"), style = label(12, GColors.TextSecondary, FontWeight.Medium))
                notes.forEach { n ->
                    BasicText(com.lantechbd.onemate.calc.numberKeyTitle(n.substringBefore('\t'), e.expression) + "  \u2192  " + n.substringAfter('\t'), style = label(16, GColors.TabText))
                }
            }
            BasicText(time, style = label(13))
            PlaceNote("", e.geo)
        }
        // v0.1.455: the download stands beside the cross; no box behind it
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 64.dp).size(44.dp).clip(CircleShape).clickable(onClick = onExport),
            contentAlignment = Alignment.Center,
        ) { SvgIcon(listOf("M12 4v11", "M7 11l5 5 5-5", "M5 20h14"), 21.dp, if (WhiteLook.on) WhiteLook.BlueDeep else GColors.AmberText, 1.8f) }
        // Cross at the top right
        Box(
            Modifier.align(Alignment.TopEnd).padding(12.dp).size(44.dp).clip(CircleShape).background(GColors.Surface).clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) { SvgIcon(Icons.Close, 18.dp, GColors.TextPrimary, 2.4f) }
    }
}


/** In-app "Copied" message: a new copy replaces the old message at once, and it never outlives the History page. */
object InstantToast {
    var text by androidx.compose.runtime.mutableStateOf<String?>(null)
    var id by androidx.compose.runtime.mutableIntStateOf(0)

    @Suppress("UNUSED_PARAMETER")
    fun show(context: Context, message: String) { text = message; id++ }

    fun clear() { text = null }
}

/** Draws the [InstantToast] message near the bottom of the screen; hides it after a moment. */
@androidx.compose.runtime.Composable
fun InstantToastHost() {
    val message = InstantToast.text
    val id = InstantToast.id
    androidx.compose.runtime.LaunchedEffect(id) {
        if (InstantToast.text != null) { kotlinx.coroutines.delay(900); InstantToast.clear() }
    }
    if (message != null) {
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.BottomCenter,
        ) {
            androidx.compose.foundation.layout.Box(
                androidx.compose.ui.Modifier.padding(bottom = 96.dp, start = 24.dp, end = 24.dp)
                    .clip(RoundedCornerShape(22.dp)).background(AccentFill).padding(horizontal = 20.dp, vertical = 11.dp),
            ) {
                BasicText(message, maxLines = 1, style = label(15, GColors.Ink, FontWeight.SemiBold))
            }
        }
    }
}


/** Colours of the History page in the simple light look (v0.1.380, sample E80). */
internal object HistLight {
    val Block = Color(0xFFFBFBFC)
    val Ink = Color(0xFF22252B)
    val Ink2 = Color(0xFF4A4F59)
    val Soft = Color(0xFF6B7079)
    val Mute = Color(0xFF8A9099)
    val Faint = Color(0xFFA3A8B1)
    val Chevron = Color(0xFFB5BAC2)
    val Blue = Color(0xFF2F6FDB)
    val Line = Color(0xFF4D8DF7)
    val BlueSoft = Color(0xFFE3ECFD)
    val Green = Color(0xFF1E8E3E)
    val Red = Color(0xFFD93025)
    val Divider = Color(0xFFEEF0F3)
}

/**
 * Runs of lines under one heading: the pinned lines first under "PINNED", then one run per day (Today, Yesterday, or the date).
 * The list is already in its shown order, so only neighbours are joined.
 */
internal fun historyDayGroups(shown: List<HistoryEntry>, pinned: Set<String>): List<Pair<String, List<HistoryEntry>>> {
    val cal = Calendar.getInstance()
    fun dayStart(ms: Long): Long = cal.apply {
        timeInMillis = ms; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val today = dayStart(System.currentTimeMillis())
    val yesterday = today - 24L * 3600L * 1000L
    val dateFmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
    fun head(e: HistoryEntry): String {
        if (e.id in pinned) return t("PINNED", "পিন করা")
        val d = dayStart(e.createdAt)
        return when {
            d == today -> t("TODAY", "আজ")
            d == yesterday -> t("YESTERDAY", "গতকাল")
            else -> dateFmt.format(Date(e.createdAt)).uppercase()
        }
    }
    val out = ArrayList<Pair<String, MutableList<HistoryEntry>>>()
    for (e in shown) {
        val h = head(e)
        if (out.isNotEmpty() && out.last().first == h) out.last().second += e else out += h to mutableListOf(e)
    }
    return out
}

/** Small white menu under a three-dot button; each item is (icon, words, red) to its action. */
@Composable
internal fun HistLightMenu(items: List<Pair<Triple<List<String>, String, Boolean>, () -> Unit>>, onDismiss: () -> Unit) {
    AppPopup(
        alignment = Alignment.TopEnd, offset = androidx.compose.ui.unit.IntOffset(0, with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.roundToPx() }),
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true),
    ) {
        val shape = RoundedCornerShape(16.dp)
        Column(Modifier.padding(4.dp).width(196.dp).shadow(12.dp, shape).clip(shape).background(WhiteLook.Num).padding(6.dp)) {
            items.forEachIndexed { k, (spec, act) ->
                val (icon, words, red) = spec
                // The red item (remove) stands apart under a thin line
                if (red && k > 0) Box(Modifier.padding(horizontal = 8.dp, vertical = 3.dp).fillMaxWidth().height(1.dp).background(HistLight.Divider))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onDismiss(); act() }.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SvgIcon(icon, 18.dp, if (red) HistLight.Red else HistLight.Ink, 1.8f)
                    Spacer(Modifier.width(12.dp))
                    BasicText(words, maxLines = 1, style = label(13, if (red) HistLight.Red else HistLight.Ink))
                }
            }
        }
    }
}

/** One line of the History page in the simple light look (sample E80): page tile, name, calculation, result, time, star, copy and a three-dot menu. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun LightHistoryRow(
    e: HistoryEntry, first: Boolean, last: Boolean,
    onUse: () -> Unit, onView: () -> Unit, onImport: () -> Unit, onAdd: () -> Unit, onCopyResult: () -> Unit, onTogglePin: () -> Unit, onToggleStar: () -> Unit, onExport: () -> Unit, onLongPress: () -> Unit, onRename: () -> Unit, onEditNote: (String) -> Unit, onToKhata: () -> Unit, onToggleLock: () -> Unit, onDelete: () -> Unit,
    onSplit: (Int) -> Unit,
) {
    // v0.1.422 (sample HS1): the date stands before the time
    val time = remember(e.createdAt) { SimpleDateFormat("d MMM yyyy · h:mm a", Locale.getDefault()).format(Date(e.createdAt)) }
    var expanded by remember(e.id) { mutableStateOf(false) }
    var menu by remember(e.id) { mutableStateOf(false) }
    val noteLines = remember(e.notes) { e.notes.lines().filter { it.contains('\t') } }
    val stepList = remember(e.steps, e.expression, e.result) { com.lantechbd.onemate.data.HistoryChain.steps(e) }
    val chained = stepList.size > 1
    val longContent = e.expression.length > 26 || e.result.length > 14 || shortDecimals(e.result) != e.result
    val pinned = e.id in com.lantechbd.onemate.data.HistoryFlags.pinned
    val starred = e.id in com.lantechbd.onemate.data.HistoryFlags.starred
    // The tile tells which kind of page the line came from: a tool (Convert and the others), a scientific sum, or a plain sum
    val tool = e.expression.startsWith(com.lantechbd.onemate.data.TOOL_MARK)
    val sci = !tool && Regex("sin|cos|tan|log|ln|√|π|\\^|[a-zA-Z]").containsMatchIn(e.expression)
    val (tileBg, tileInk, tileIcon) = when {
        tool -> Triple(Color(0xFFFFF3E0), GColors.Amber, listOf("M4 8h13l-3-3", "M20 16H7l3 3"))
        sci -> Triple(Color(0xFFE9F6EC), HistLight.Green, listOf("M5 19L12 5l7 14", "M8 13h8"))
        else -> Triple(Color(0xFFEAF1FE), HistLight.Blue, listOf("M8 3h8a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H8a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3z", "M8 7h8", "M8.5 12h.01", "M12 12h.01", "M15.5 12h.01", "M8.5 16h.01", "M12 16h.01", "M15.5 16h.01"))
    }
    val big = 16.dp; val small = 4.dp
    val shape = RoundedCornerShape(topStart = if (first) big else small, topEnd = if (first) big else small, bottomStart = if (last) big else small, bottomEnd = if (last) big else small)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(HistLight.Block).combinedClickable(onClick = onUse, onLongClick = onLongPress)
            .padding(start = 12.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(tileBg), contentAlignment = Alignment.Center) { SvgIcon(tileIcon, 19.dp, tileInk, 1.7f) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (e.name.isNotBlank()) BasicText(e.name, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.clickable(onClick = onRename), style = label(11, GColors.Amber, FontWeight.SemiBold))
            else BasicText(t("+ name", "+ নাম"), modifier = Modifier.clickable(onClick = onRename), style = label(11, HistLight.Faint, FontWeight.Medium))
            val folded = longContent && !expanded
            BasicText(e.expression, maxLines = if (folded) 1 else Int.MAX_VALUE, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = label(13, HistLight.Soft))
            BasicText(
                "= ${if (folded) shortDecimals(e.result) else e.result}",
                maxLines = if (folded) 1 else Int.MAX_VALUE, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = label(18, HistLight.Ink, FontWeight.Medium),
            )
            if (noteLines.isNotEmpty() || longContent || chained) {
                BasicText(
                    (if (expanded) "\u25BE " else "\u25B8 ") + if (chained) t("Steps (${stepList.size})", "ধাপ (${stepList.size})") else if (noteLines.isNotEmpty()) t("Details (${noteLines.size})", "বিস্তারিত (${noteLines.size})") else t("Details", "বিস্তারিত"),
                    modifier = Modifier.clickable { expanded = !expanded }.padding(top = 3.dp),
                    style = label(11, HistLight.Blue, FontWeight.Medium),
                )
                if (expanded && chained) stepList.forEachIndexed { i, st ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(st.text + "  =  " + st.result, modifier = Modifier.weight(1f), style = label(12, HistLight.Ink2))
                        if (i < stepList.size - 1) BasicText(
                            t("\u2702 Split here", "\u2702 এখানে আলাদা"),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onSplit(i) }.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1, style = label(11, HistLight.Blue, FontWeight.Medium),
                        )
                    }
                }
                if (expanded) noteLines.forEach { n ->
                    val token = n.substringBefore('\t')
                    BasicText(
                        com.lantechbd.onemate.calc.numberKeyTitle(token, e.expression) + "  \u2192  " + n.substringAfter('\t'),
                        modifier = Modifier.clickable { onEditNote(token) }.padding(vertical = 2.dp),
                        style = label(12, HistLight.Ink2),
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pinned) SvgIcon(Icons.Pin, 12.dp, GColors.Amber, 2f)
                if (e.locked) SvgIcon(Icons.Lock, 12.dp, GColors.Amber, 2f)
                Spacer(Modifier.width(4.dp))
                BasicText(time, maxLines = 1, modifier = Modifier.padding(end = 8.dp), style = label(10, HistLight.Faint))
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggleStar), contentAlignment = Alignment.Center) {
                    SvgIcon(Icons.Star, 17.dp, if (starred) GColors.Amber else HistLight.Chevron, if (starred) 2.2f else 1.7f)
                }
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onCopyResult), contentAlignment = Alignment.Center) {
                    SvgIcon(Icons.Copy, 16.dp, HistLight.Soft, 1.8f)
                }
                Box {
                    Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(if (menu) HistLight.BlueSoft else Color.Transparent).clickable { menu = true }, contentAlignment = Alignment.Center) {
                        SvgIcon(listOf("M12 5h.01", "M12 12h.01", "M12 19h.01"), 18.dp, HistLight.Ink2, 2.6f)
                    }
                    if (menu) HistLightMenu(
                        listOf(
                            Triple(Icons.Pin, if (pinned) t("Unpin", "পিন সরান") else t("Pin", "পিন"), false) to onTogglePin,
                            Triple(if (e.locked) Icons.LockOpen else Icons.Lock, if (e.locked) t("Unlock", "আনলক") else t("Lock", "লক"), false) to onToggleLock,
                            Triple(Icons.Notebook, t("Add to Khata", "খাতায় নিন"), false) to onToKhata,
                            Triple(Icons.Eye, t("View", "ভিউ"), false) to onView,
                            Triple(Icons.Add, t("Add to the sum", "হিসাবে যোগ"), false) to onAdd,
                            Triple(Icons.Import, t("Import", "ইম্পোর্ট"), false) to onImport,
                            Triple(Icons.Export, t("Export", "এক্সপোর্ট"), false) to onExport,
                            Triple(Icons.Close, t("Remove", "রিমুভ"), true) to onDelete,
                        ),
                    ) { menu = false }
                }
            }
        }
    }
}
