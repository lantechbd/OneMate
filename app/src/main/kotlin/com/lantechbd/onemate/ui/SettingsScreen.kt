package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lantechbd.onemate.OneMateApp
import com.lantechbd.onemate.data.AccountViewModel
import com.lantechbd.onemate.engine.SettingsLayout
import kotlinx.coroutines.launch

/** Where the Settings page is: the open group, the open row, the open explanation and the search. */
private class SettingsPlace(first: String?) {
    var group by mutableStateOf(first)
    var open by mutableStateOf<String?>(null)
    var info by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    /** The search box of the Tabs look is showing. */
    var searching by mutableStateOf(false)

    fun go(id: String?) {
        group = id; open = null; info = null
    }

    fun endSearch() {
        searching = false; query = ""
    }

    fun look(short: Boolean) = RowLook(short, open, info, { open = if (open == it) null else it }, { info = if (info == it) null else it })

    /** A search result was tapped: its group opens, and the row's choices with it. */
    fun found(groupId: String, row: SetRow) {
        go(groupId)
        endSearch()
        if (row.opensSheet()) open = row.id
    }
}

/**
 * The Settings page (gear icon in Account): every setting of the app in groups, in one of three looks (fold, list, tabs),
 * each group with its own Reset button, and a search.
 */
@Composable
internal fun SettingsScreen(onBack: () -> Unit, vm: AccountViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user by vm.user.collectAsState()
    var confirmAll by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    // Turning developer mode on: first a question, then the picture-code check. Turning it off needs neither.
    var devAsk by remember { mutableStateOf(false) }
    var devCheck by remember { mutableStateOf(false) }
    // This page shows the settings of the whole app, so no single page's own settings are applied to it
    androidx.compose.runtime.DisposableEffect(Unit) {
        UiSettings.allSettingsOpen = true
        onDispose { UiSettings.allSettingsOpen = false }
    }
    // The mouse menu can ask to be brought straight to the mouse settings
    val place = remember { SettingsPlace(if (MouseUi.mouseCardAsked) "mouse" else null) }
    LaunchedEffect(MouseUi.mouseCardAsked) {
        if (MouseUi.mouseCardAsked) {
            place.endSearch()
            place.go("mouse")
            MouseUi.mouseCardAsked = false
        }
    }
    val actions = SettingsActions(
        signedIn = user != null,
        restoreSaved = {
            if (!busy) {
                busy = true
                scope.launch {
                    val ok = (context.applicationContext as OneMateApp).settingsSync.restoreNow(context)
                    busy = false
                    Toast.makeText(
                        context,
                        if (ok) t("Your saved settings are back.", "জমা সেটিং ফিরে এসেছে।") else t("No saved settings found, or no connection.", "জমা সেটিং পাওয়া যায়নি, অথবা সংযোগ নেই।"),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        },
        defaultAll = { confirmAll = true },
        askDevMode = { if (!UiSettings.devMode) devAsk = true },
    )
    val groups = settingsGroups(actions)
    val style = UiSettings.settingsStyle
    when (style) {
        SettingsLayout.TABS -> TabsLayout(place, groups, onBack)
        SettingsLayout.FOLD -> FoldLayout(place, groups, onBack)
        else -> ListLayout(place, groups, onBack)
    }
    if (devAsk) {
        ConfirmDialog(
            title = t("Turn on developer mode?", "ডেভেলপার মোড চালু করবেন?"),
            message = t("This lets you change the colours of the app's design parts by tapping them.", "এতে অ্যাপের ডিজাইনের অংশে ট্যাপ করে তার রং বদলানো যাবে।"),
            confirmLabel = t("Yes, continue", "হ্যাঁ, এগিয়ে যান"),
            onConfirm = { devAsk = false; devCheck = true },
            onDismiss = { devAsk = false },
        )
    }
    if (devCheck) {
        CaptchaDialog(
            title = t("Type the code", "কোডটি লিখুন"),
            message = t("Type the letters and numbers you see to turn developer mode on.", "ডেভেলপার মোড চালু করতে ছবির অক্ষর ও সংখ্যাগুলো লিখুন।"),
            confirmLabel = t("Turn on", "চালু করুন"),
            onConfirm = { UiSettings.saveDevMode(context, true); devCheck = false },
            onDismiss = { devCheck = false },
        )
    }
    if (confirmAll) {
        ConfirmDialog(
            title = t("Set every setting back to default?", "সব সেটিং ডিফল্টে ফেরাবেন?"),
            message = t("Look, language, keypad, sound, result and single-page settings go back to the defaults. Your history, Khata and notes stay as they are.", "চেহারা, ভাষা, কিপ্যাড, শব্দ, ফলাফল ও আলাদা পাতার সেটিং ডিফল্টে ফিরবে। আপনার হিস্টোরি, খাতা ও নোট যেমন আছে তেমনই থাকবে।"),
            confirmLabel = t("Default All", "সব ডিফল্ট"),
            danger = true,
            onConfirm = { UiSettings.resetAllSettings(context); confirmAll = false },
            onDismiss = { confirmAll = false },
        )
    }
}


/** What the groups of the settings can ask for: the developer-mode steps and the question before every setting goes back to default. */
internal object SettingsAsk {
    var devAsk by mutableStateOf(false)
    var devCheck by mutableStateOf(false)
    var confirmAll by mutableStateOf(false)
}

/** All groups of the settings, for the Account page that now carries them (the same groups as on the Settings page). */
@Composable
internal fun settingsGroupsInline(vm: AccountViewModel): List<SetGroup> {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user by vm.user.collectAsState()
    var busy by remember { mutableStateOf(false) }
    val actions = SettingsActions(
        signedIn = user != null,
        restoreSaved = {
            if (!busy) {
                busy = true
                scope.launch {
                    val ok = (context.applicationContext as OneMateApp).settingsSync.restoreNow(context)
                    busy = false
                    Toast.makeText(
                        context,
                        if (ok) t("Your saved settings are back.", "জমা সেটিং ফিরে এসেছে।") else t("No saved settings found, or no connection.", "জমা সেটিং পাওয়া যায়নি, অথবা সংযোগ নেই।"),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        },
        defaultAll = { SettingsAsk.confirmAll = true },
        askDevMode = { if (!UiSettings.devMode) SettingsAsk.devAsk = true },
    )
    return settingsGroups(actions)
}

/** The questions the settings groups can bring up; put it once on the page that shows them. */
@Composable
internal fun SettingsAskDialogs() {
    val context = LocalContext.current
    if (SettingsAsk.devAsk) {
        ConfirmDialog(
            title = t("Turn on developer mode?", "ডেভেলপার মোড চালু করবেন?"),
            message = t("This lets you change the colours of the app's design parts by tapping them.", "এতে অ্যাপের ডিজাইনের অংশে ট্যাপ করে তার রং বদলানো যাবে।"),
            confirmLabel = t("Yes, continue", "হ্যাঁ, এগিয়ে যান"),
            onConfirm = { SettingsAsk.devAsk = false; SettingsAsk.devCheck = true },
            onDismiss = { SettingsAsk.devAsk = false },
        )
    }
    if (SettingsAsk.devCheck) {
        CaptchaDialog(
            title = t("Type the code", "কোডটি লিখুন"),
            message = t("Type the letters and numbers you see to turn developer mode on.", "ডেভেলপার মোড চালু করতে ছবির অক্ষর ও সংখ্যাগুলো লিখুন।"),
            confirmLabel = t("Turn on", "চালু করুন"),
            onConfirm = { UiSettings.saveDevMode(context, true); SettingsAsk.devCheck = false },
            onDismiss = { SettingsAsk.devCheck = false },
        )
    }
    if (SettingsAsk.confirmAll) {
        ConfirmDialog(
            title = t("Set every setting back to default?", "সব সেটিং ডিফল্টে ফেরাবেন?"),
            message = t("Look, language, keypad, sound, result and single-page settings go back to the defaults. Your history, Khata and notes stay as they are.", "চেহারা, ভাষা, কিপ্যাড, শব্দ, ফলাফল ও আলাদা পাতার সেটিং ডিফল্টে ফিরবে। আপনার হিস্টোরি, খাতা ও নোট যেমন আছে তেমনই থাকবে।"),
            confirmLabel = t("Default All", "সব ডিফল্ট"),
            danger = true,
            onConfirm = { UiSettings.resetAllSettings(context); SettingsAsk.confirmAll = false },
            onDismiss = { SettingsAsk.confirmAll = false },
        )
    }
}

// ---- Parts shared by the three looks ----

/** The "Reset" word at the top of a group. */
@Composable
private fun ResetWord(onClick: () -> Unit) {
    Box(
        Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(t("Reset", "রিসেট"), maxLines = 1, style = label(14, SetAmberText, FontWeight.SemiBold)) }
}

/** After a Reset of [group]: a line with the button that brings the earlier settings back. */
@Composable
internal fun PreviousLine(group: SetGroup) {
    if (UiSettings.previousScope != group.id) return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicText(t("Reset to the standard settings.", "ডিফল্ট সেটিংয়ে ফেরানো হয়েছে।"), modifier = Modifier.weight(1f).padding(start = 6.dp), style = label(12, GColors.TextSecondary))
        PreviousPill()
    }
}

/** The card at the end of the page that changes the look of the Settings page. */
@Composable
private fun StyleCard(place: SettingsPlace) {
    SectionCaption(t("This page", "এই পাতা"))
    SettingsCard { SettingRow(settingsStyleRow { place.go(null) }, place.look(false)) }
}

/** The rows that fit what is typed in the search box. */
@Composable
private fun SearchResults(place: SettingsPlace, groups: List<SetGroup>) {
    SettingsSearchList(place.query, groups) { g, row -> place.found(g.id, row) }
}

/** The rows of [groups] that fit [query]; a tap hands the group and the row to [onFound]. Also used by the tile page of Account. */
@Composable
internal fun SettingsSearchList(query: String, groups: List<SetGroup>, showEmpty: Boolean = true, onFound: (SetGroup, SetRow) -> Unit) {
    val found = groups.flatMap { g ->
        g.sections.flatMap { section ->
            section.rows.filter { row ->
                val name = row.name
                name != null && SettingsLayout.matches(query, name.en, name.bn, g.title.en, g.title.bn, section.title?.en.orEmpty(), section.title?.bn.orEmpty())
            }.map { g to it }
        }
    }
    if (found.isEmpty()) {
        if (!showEmpty) return
        BasicText(t("No setting with that name.", "এই নামে কোনো সেটিং নেই।"), modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp), style = label(14, GColors.TextSecondary))
        return
    }
    SettingsCard {
        found.take(40).forEachIndexed { i, (g, row) ->
            if (i > 0) RowDivider()
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onFound(g, row) }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GroupTile(g, 32)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BasicText(row.name?.text.orEmpty(), style = label(14, GColors.TextPrimary, FontWeight.Medium))
                    BasicText(g.title.text, style = label(12, GColors.TextSecondary))
                }
                SvgIcon(SettingsIcons.Next, 16.dp, GColors.TextSecondary, 2f)
            }
        }
    }
}

/** Picture, name and current values of a group; [arrow] shows what a tap does. [picture] replaces the group's own picture. */
@Composable
internal fun GroupLine(group: SetGroup, summary: String, arrow: List<String>, arrowColor: Color, picture: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (picture != null) picture() else GroupTile(group)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(group.title.text, style = label(15, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(summary, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(12, GColors.TextSecondary))
        }
        SvgIcon(arrow, 18.dp, arrowColor, 2f)
    }
}

// ---- Look A: a list of groups, each group on its own page ----

@Composable
private fun ListLayout(place: SettingsPlace, groups: List<SetGroup>, onBack: () -> Unit) {
    val group = groups.firstOrNull { it.id == place.group }
    val reset = group?.reset
    val action: (@Composable () -> Unit)? = if (reset != null) {
        { ResetWord(reset) }
    } else {
        null
    }
    Page(
        title = group?.title?.text ?: t("Settings", "সেটিংস"),
        onBack = {
            if (group != null) place.go(null) else if (place.query.isNotEmpty()) place.query = "" else onBack()
        },
        action = action,
    ) {
        // Every group (and the list itself) starts at its top
        val scroll = remember(place.group) { ScrollState(0) }
        Column(Modifier.fillMaxSize().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (group != null) {
                PreviousLine(group)
                SettingSections(group, place.look(false), boxed = true)
            } else {
                SettingsSearchBox(place.query) { place.query = it }
                if (place.query.isNotBlank()) {
                    SearchResults(place, groups)
                } else {
                    val parts = listOf(t("The calculator", "ক্যালকুলেটর") to groups.take(4), t("Pictures, pages and account", "ছবি, পাতা ও অ্যাকাউন্ট") to groups.drop(4))
                    parts.forEach { (caption, list) ->
                        SectionCaption(caption)
                        SettingsCard {
                            list.forEachIndexed { i, g ->
                                if (i > 0) RowDivider()
                                GroupLine(g, g.summary, SettingsIcons.Next, GColors.TextSecondary) { place.go(g.id) }
                            }
                        }
                    }
                    StyleCard(place)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---- Look B: tabs on top, one short line for each setting, choices in a sheet ----

@Composable
private fun TabsLayout(place: SettingsPlace, groups: List<SetGroup>, onBack: () -> Unit) {
    val group = groups.firstOrNull { it.id == place.group } ?: groups.first()
    val search: @Composable () -> Unit = {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(if (place.searching) AccentFill else GColors.Surface)
                .clickable { if (place.searching) place.endSearch() else { place.searching = true; place.open = null } },
            contentAlignment = Alignment.Center,
        ) { SvgIcon(Icons.Search, 20.dp, if (place.searching) AccentInk else GColors.TextPrimary, 1.8f) }
    }
    Page(title = t("Settings", "সেটিংস"), onBack = { if (place.searching) place.endSearch() else onBack() }, action = search) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (place.searching) {
                SettingsSearchBox(place.query) { place.query = it }
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) { SearchResults(place, groups) }
            } else {
                TabChips(groups, group.id) { place.go(it) }
                val scroll = remember(group.id) { ScrollState(0) }
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreviousLine(group)
                    if (group.id == "look") SettingsCard { SettingRow(settingsStyleRow { place.go(null) }, place.look(false)) }
                    SettingSections(group, place.look(true), boxed = true)
                    val reset = group.reset
                    if (reset != null) {
                        SettingsCard { SettingRow(SetRow.Action("resetTab", Words("Reset this tab", "এই ট্যাব রিসেট"), run = reset), place.look(true)) }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
    val row = group.rows.firstOrNull { it.id == place.open && it.opensSheet() }
    if (!place.searching && row != null) SettingSheet(row) { place.open = null }
}

/** The tabs of the Tabs look in one line that can be pushed sideways; the chosen one is brought into view. */
@Composable
private fun TabChips(groups: List<SetGroup>, chosen: String, onChoose: (String) -> Unit) {
    val scroll = rememberScrollState()
    val places = remember { HashMap<String, Float>() }
    LaunchedEffect(chosen) {
        withFrameNanos { }
        withFrameNanos { }
        val x = places[chosen]
        if (x != null) scroll.animateScrollTo((x - 80f).toInt().coerceAtLeast(0))
    }
    Row(Modifier.fillMaxWidth().wheelArea(sideways = true).horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        groups.forEach { g ->
            val here = g.id == chosen
            Box(Modifier.onGloballyPositioned { places[g.id] = it.positionInParent().x }) {
                Row(
                    Modifier.height(38.dp).clip(RoundedCornerShape(19.dp)).background(if (here) AccentFill else GColors.Surface)
                        .clickable { onChoose(g.id) }.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    SvgIcon(g.icon, 15.dp, if (here) AccentInk else g.color, 1.9f)
                    BasicText(tabName(g), maxLines = 1, style = label(13, if (here) AccentInk else GColors.TextPrimary, FontWeight.SemiBold))
                }
            }
        }
    }
}

/** The short name of a group on its tab. */
private fun tabName(group: SetGroup): String = when (group.id) {
    "look" -> t("Display", "ডিসপ্লে")
    "theme" -> t("Theme", "থিম")
    "results" -> t("Results", "ফলাফল")
    "stamp" -> t("Stamp", "স্ট্যাম্প")
    "pages" -> t("Pages", "পাতা")
    "backup" -> t("Backup", "ব্যাকআপ")
    else -> group.title.text
}

/** The box that comes up from the bottom with the choices of one row. */
@Composable
private fun SettingSheet(row: SetRow, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val quiet = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(interactionSource = quiet, indication = null, onClick = onClose),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 620.dp).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(GColors.Surface)
                .blockTaps().windowInsetsPadding(WindowInsets.systemBars).imePadding().mouseRoom().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).clip(CircleShape).background(GColors.TextSecondary.copy(alpha = 0.5f)))
            BasicText(row.name?.text.orEmpty(), style = label(17, GColors.TextPrimary, FontWeight.SemiBold))
            Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val note = when (row) {
                    is SetRow.Options -> {
                        ChoiceList(row.options, row.chosen) { row.select(it); onClose() }
                        row.note
                    }
                    is SetRow.Bar -> {
                        PercentRow("", row.percent, row.change, row.save)
                        row.note
                    }
                    is SetRow.Pick -> {
                        row.content()
                        row.note
                    }
                    is SetRow.Block -> {
                        row.content()
                        row.note
                    }
                    else -> null
                }
                if (note != null) BasicText(note, style = label(12, GColors.TextSecondary))
            }
            RefButton(t("Done", "হয়েছে"), onClose, filled = false)
        }
    }
}

// ---- Look C: one page whose groups fold open and closed (standard); the Account page looks the same ----

/** The cards report into the returned map where they start; when [open] changes, that card is brought to the top of [scroll]. */
@Composable
internal fun rememberFoldStarts(open: String?, scroll: ScrollState): HashMap<String, Float> {
    val starts = remember { HashMap<String, Float>() }
    LaunchedEffect(open) {
        val id = open ?: return@LaunchedEffect
        // Two frames: the card that was open before has to fold away first
        withFrameNanos { }
        withFrameNanos { }
        val y = starts[id]
        if (y != null) scroll.animateScrollTo(y.toInt())
    }
    return starts
}

/** One card of the fold look: the line of the group and, while it is [open], [content] under it. */
@Composable
internal fun FoldCard(
    group: SetGroup, open: Boolean, starts: HashMap<String, Float>, onToggle: () -> Unit,
    picture: (@Composable () -> Unit)? = null, content: @Composable () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().onGloballyPositioned { starts[group.id] = it.positionInParent().y }
            .clip(RoundedCornerShape(18.dp)).background(GColors.Surface)
            .border(1.dp, setEdge(if (open) SetAmber.copy(alpha = 0.55f) else Color.Transparent), RoundedCornerShape(18.dp)),
    ) {
        GroupLine(
            group, if (open) t("Tap again to close", "বন্ধ করতে আবার চাপুন") else group.summary,
            if (open) SettingsIcons.Up else SettingsIcons.Down, if (open) SetAmberText else GColors.TextSecondary,
            picture, onToggle,
        )
        if (open) {
            Column(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
        }
    }
}

@Composable
private fun FoldLayout(place: SettingsPlace, groups: List<SetGroup>, onBack: () -> Unit) {
    Page(title = t("Settings", "সেটিংস"), onBack = { if (place.query.isNotEmpty()) place.query = "" else onBack() }) {
        val scroll = rememberScrollState()
        val starts = rememberFoldStarts(place.group, scroll)
        Column(Modifier.fillMaxSize().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSearchBox(place.query) { place.query = it }
            if (place.query.isNotBlank()) {
                SearchResults(place, groups)
            } else {
                groups.forEach { g ->
                    val open = place.group == g.id
                    FoldCard(g, open, starts, onToggle = { place.go(if (open) null else g.id) }) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) { PreviousLine(g) }
                        Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SettingSections(g, place.look(false), boxed = false)
                        }
                        val reset = g.reset
                        if (reset != null) {
                            RowDivider()
                            SettingRow(SetRow.Action("resetGroup", Words("Reset this group", "এই ভাগ রিসেট"), run = reset), place.look(false))
                        }
                    }
                }
                StyleCard(place)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** The small "Previous" button: brings back the settings from before the last Default press. */
@Composable
internal fun PreviousPill() {
    val context = LocalContext.current
    Box(
        Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(GColors.SurfaceHigh).clickable { UiSettings.restorePrevious(context) }.padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(t("Previous", "আগেরটা"), maxLines = 1, style = label(13, GColors.TextPrimary, FontWeight.SemiBold)) }
}

/** A thin line that fades out at both ends; it separates one setting row from the next. */
@Composable
internal fun SettingLine(modifier: Modifier = Modifier) {
    val c = GColors.TextSecondary
    Box(
        modifier.fillMaxWidth().height(1.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, c.copy(alpha = 0.40f), c.copy(alpha = 0.40f), Color.Transparent))),
    )
}

/**
 * A label with choices (the chosen one is filled with the accent colour). Choices that do not fit on one line wrap
 * onto the next line, so nothing needs a sideways scroll; a thin line sits under each line of choices when there are several.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChoiceRow(name: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(name, style = label(13, GColors.TextSecondary, FontWeight.Medium))
        if (options.size <= 6) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { i, text -> RefChip(text, i == selected) { onSelect(i) } }
            }
        } else {
            // Many choices: fixed groups of chips per line, each line closed by a thin line so the lines read as separate rows
            val perLine = 4
            options.chunked(perLine).forEachIndexed { line, group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.forEachIndexed { k, text -> RefChip(text, line * perLine + k == selected) { onSelect(line * perLine + k) } }
                }
                if ((line + 1) * perLine < options.size) SettingLine(Modifier.padding(vertical = 2.dp))
            }
        }
    }
}

/** Ready-made skins in a sideways row with a small preview of each; a tap applies it at once. */
@Composable
internal fun SkinPicker(chosenIndex: Int = UiSettings.skin, onPick: ((Int) -> Unit)? = null) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SKINS.forEachIndexed { i, sk ->
            val chosen = chosenIndex == i
            val name = if (sk == null) t("Standard", "স্ট্যান্ডার্ড") else t(sk.name, sk.bn)
            Column(
                Modifier.clip(RoundedCornerShape(14.dp)).background(if (chosen && WhiteLook.on) WhiteLook.EqSoft else Color.Transparent).clickable { if (onPick != null) onPick(i) else UiSettings.setSkin(context, i) }.padding(if (WhiteLook.on) 4.dp else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier.width(64.dp).height(44.dp).clip(RoundedCornerShape(10.dp))
                        .background(sk?.background ?: if (UiSettings.shownDark) Color(0xFF0A0A0A) else Color(0xFFF3F4F6))
                        .border(if (chosen) 2.5.dp else 1.dp, setEdge(if (chosen) SetAmber else Color.Transparent), RoundedCornerShape(10.dp)),
                ) {
                    Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(sk?.surface ?: if (UiSettings.shownDark) Color(0xFF1A1A1A) else Color(0xFFFFFFFF)))
                        Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(sk?.keyDigit ?: if (UiSettings.shownDark) Color(0xFFF2F2EE) else Color(0xFFFFFFFF)))
                        Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(SetAmber))
                    }
                }
                BasicText(name, maxLines = 1, style = label(11, if (chosen) GColors.TextPrimary else GColors.TextSecondary, FontWeight.Medium))
            }
        }
    }
}

/** The round background colour choices of the More button of the top row (the chosen one has a ring). */
@Composable
internal fun MoreColorPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Row(modifier.wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        MORE_COLORS.forEachIndexed { i, c ->
            val chosen = UiSettings.moreColor == i
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(c)
                    .border(if (chosen) 2.5.dp else 1.dp, setEdge(if (chosen) GColors.TextPrimary else Color.Transparent), CircleShape)
                    .clickable { UiSettings.setMoreColor(context, i) },
                contentAlignment = Alignment.Center,
            ) { if (chosen && WhiteLook.on) SvgIcon(listOf("M5 12l5 5 9-10"), 16.dp, Color.White, 2.6f) }
        }
    }
}

/** The round colour choices for the blinking of the More button (the chosen one has a ring; a white tick in the light look). */
@Composable
internal fun BlinkColorPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Row(modifier.wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        BLINK_COLORS.forEachIndexed { i, c ->
            val chosen = UiSettings.blinkColor == i
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(c)
                    .border(if (chosen) 2.5.dp else 1.dp, setEdge(if (chosen) GColors.TextPrimary else Color.Transparent), CircleShape)
                    .clickable { UiSettings.setBlinkColor(context, i) },
                contentAlignment = Alignment.Center,
            ) { if (chosen && WhiteLook.on) SvgIcon(listOf("M5 12l5 5 9-10"), 16.dp, Color.White, 2.6f) }
        }
    }
}

/** The round accent-colour choices. */
@Composable
internal fun AccentPicker(modifier: Modifier = Modifier, chosenIndex: Int = UiSettings.accent, onPick: ((Int) -> Unit)? = null) {
    val context = LocalContext.current
    Row(modifier.wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        ACCENTS.forEachIndexed { i, accentSet ->
            val chosen = chosenIndex == i
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(if (UiSettings.shownDark) accentSet.dark else accentSet.light)
                    .then(if (chosen && !WhiteLook.on) Modifier.border(2.5.dp, GColors.TextPrimary, CircleShape) else Modifier)
                    .clickable { if (onPick != null) onPick(i) else UiSettings.setAccent(context, i) },
                contentAlignment = Alignment.Center,
            ) { if (chosen && WhiteLook.on) SvgIcon(listOf("M5 12l5 5 9-10"), 16.dp, Color.White, 2.6f) }
        }
    }
}

/**
 * Shown over the app right after a sign-in when the settings saved in the account differ from this phone's:
 * the user restores the saved settings, or goes back to the defaults.
 */
@Composable
internal fun SettingsRestoreHost() {
    val context = LocalContext.current
    val sync = remember { (context.applicationContext as OneMateApp).settingsSync }
    val pending by sync.pending.collectAsState()
    if (pending == null) return
    val noRipple = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).clickable(interactionSource = noRipple, indication = null, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(t("Your saved settings", "আপনার জমা সেটিং"), style = label(19, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(
                t("Your account has settings saved earlier (look, language, keypad, results). Bring them back, or start with the defaults?", "আপনার অ্যাকাউন্টে আগের জমা সেটিং আছে (চেহারা, ভাষা, কিপ্যাড, ফলাফল)। সেগুলো ফিরিয়ে আনবেন, নাকি ডিফল্ট দিয়ে শুরু করবেন?"),
                style = label(14, GColors.TabText),
            )
            RefButton(t("Restore my settings", "আমার সেটিং ফিরিয়ে আনুন"), { sync.restorePending(context) })
            RefButton(t("Use defaults", "ডিফল্ট ব্যবহার করুন"), { sync.useDefaults(context) }, filled = false)
        }
    }
}
