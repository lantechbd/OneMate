package com.lantechbd.onemate.ui

import androidx.compose.foundation.layout.fillMaxHeight
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.text.input.KeyboardType
import com.lantechbd.onemate.data.Profile
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lantechbd.onemate.Links
import com.lantechbd.onemate.data.AccountViewModel
import com.lantechbd.onemate.data.AuthUser
import com.lantechbd.onemate.data.TrashRepository
import com.lantechbd.onemate.data.FailKind
import com.lantechbd.onemate.data.SignInResult
import kotlinx.coroutines.launch
import java.util.Date

// The Settings / Account page with its cards and dialogs.

// ---- Account ----

@Composable
fun AccountScreen(onBack: () -> Unit, vm: AccountViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user by vm.user.collectAsState()
    val busy by vm.busy.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var confirmLocalLogout by remember { mutableStateOf(false) }
    // "Clear everything on this phone": three steps, then the app PIN (when one is set), then the app data is wiped
    var confirmClearAll by remember { mutableStateOf(false) }
    // v0.1.232: which kind of record the person asked to delete on the Cloud storage card (0 = none)
    var storageAsk by remember { mutableStateOf(0) }
    val clearGate = rememberPinGate(vm)
    val entries by vm.entries.collectAsState()
    val syncError by vm.syncError.collectAsState()
    var showAbout by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    // This page shows the settings of the whole app, so no single page's own settings are applied to it
    androidx.compose.runtime.DisposableEffect(Unit) {
        UiSettings.allSettingsOpen = true
        onDispose { UiSettings.allSettingsOpen = false }
    }
    var showDeveloper by remember { mutableStateOf(false) }
    var showBin by remember { mutableStateOf(false) }
    var showSaved by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    val binCount by vm.trashCount.collectAsState()
    val hasPin by vm.hasPin.collectAsState()
    // 0 = closed, 1 = ask the current PIN, 2 = ask the new PIN
    var changeStep by remember { mutableStateOf(0) }
    var pinError by remember { mutableStateOf<String?>(null) }
    // "Save place with records": off by default; the disclosure comes first, then the approximate-location permission
    var placeOn by remember { mutableStateOf(com.lantechbd.onemate.data.Geo.enabled) }
    var showPlaceInfo by remember { mutableStateOf(false) }
    // Feedback box at the bottom: the text, and whether the two checks (sum + picture code) are showing
    var feedbackText by remember { mutableStateOf("") }
    var verifyFeedback by remember { mutableStateOf(false) }
    var feedbackBusy by remember { mutableStateOf(false) }
    // The page is a grid of tiles: the open tile (null = the grid), the search words, the open explanation, the place in the list, and whether details are being edited
    var openTile by remember { mutableStateOf<String?>(null) }
    // The list of the 20 Settings looks, opened by the gear of the search bar
    var showThemes by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var openInfo by remember { mutableStateOf<String?>(null) }
    // The fold-open row (Pad design, Wheel look, ...) that is open now inside a tile
    var openPick by remember { mutableStateOf<String?>(null) }
    // The tile whose settings are open under it on the Settings page
    // The tiles whose settings are open; each stays open until it is tapped again
    var expanded by remember { mutableStateOf<Set<String>>(emptySet()) }
    val accountScroll = rememberScrollState()
    var editing by remember { mutableStateOf(false) }
    val placeLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            com.lantechbd.onemate.data.Geo.setEnabled(context, true)
            placeOn = true
            scope.launch {
                com.lantechbd.onemate.data.Geo.refresh(context, force = true)
                UiSettings.applyCountry(context, com.lantechbd.onemate.data.Geo.countryCode(context))
            }
        } else {
            Toast.makeText(context, t("Location permission not given, so no place is saved.", "লোকেশনের অনুমতি দেওয়া হয়নি, তাই জায়গা সেভ হবে না।"), Toast.LENGTH_SHORT).show()
        }
    }

    // The mouse menu asks for the Settings page
    androidx.compose.runtime.LaunchedEffect(MouseUi.settingsAsked) {
        if (MouseUi.settingsAsked) {
            showDeveloper = false; showAbout = false; showSettings = true
            MouseUi.settingsAsked = false
        }
    }

    if (SettingsAsk.reset) {
        ResetScreen(onBack = { SettingsAsk.reset = false })
        return
    }
    if (showDeveloper) {
        DeveloperScreen(onBack = { showDeveloper = false })
        return
    }
    if (showAbout) {
        AboutPage(onBack = { showAbout = false })
        return
    }
    if (showSettings) {
        SettingsScreen(onBack = { showSettings = false })
        return
    }
    if (showLog) {
        ProblemLogPage(onBack = { showLog = false })
        return
    }
    if (showBin) {
        RecycleBinScreen(onBack = { showBin = false })
        return
    }
    if (showSaved) {
        SavedResultsScreen(onBack = { showSaved = false })
        return
    }

    fun report(r: SignInResult, okText: String? = null) {
        val text = when (r) {
            SignInResult.Success -> okText
            SignInResult.Cancelled -> null
            SignInResult.NoAccount -> t("No Google account found on this device. Add one in Android settings and try again.", "এই ডিভাইসে Google অ্যাকাউন্ট পাওয়া যায়নি। Android সেটিংসে যোগ করে আবার চেষ্টা করুন।")
            is SignInResult.Failed -> when (r.kind) {
                FailKind.Network -> t("No internet connection. Please check your connection and try again.", "ইন্টারনেট সংযোগ নেই। সংযোগ দেখে আবার চেষ্টা করুন।")
                FailKind.Config -> t("Google sign-in is not available on this device. Please update Google Play services and try again.", "এই ডিভাইসে Google লগইন চালু নেই। Google Play services আপডেট করে আবার চেষ্টা করুন।")
                FailKind.WrongAccount -> t("Please choose the same Google account you are signed in with.", "যে Google অ্যাকাউন্টে লগইন করা আছে সেটিই বেছে নিন।")
                FailKind.NotConfigured -> t("Sign-in is not available in this build.", "এই বিল্ডে লগইন চালু নেই।")
                FailKind.Other -> t("Something went wrong. Please try again.", "কিছু একটা সমস্যা হয়েছে। আবার চেষ্টা করুন।")
            }
        }
        if (text != null) Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }

    val u = user
    val profile by vm.profile.collectAsState()
    val syncMode by vm.syncMode.collectAsState()
    val lastSync by vm.lastSync.collectAsState()
    val syncBusy by vm.syncBusy.collectAsState()
    val customSeconds by vm.customSeconds.collectAsState()
    val hasProfile = profile.name.isNotBlank() || profile.phone.isNotBlank() || profile.email.isNotBlank()
    // Before an account exists, the Google option comes first; a local account (this phone only) is the alternative
    val doSignIn: () -> Unit = {
        val activity = context.findActivity()
        if (activity != null) scope.launch { report(vm.signIn(activity), t("Signed in", "লগইন হয়েছে")) }
    }
    // Fold-open rows open and close on a tap (the open action was empty before, so they did nothing)
    val look = RowLook(false, openPick, openInfo, { openPick = if (openPick == it) null else it }, { openInfo = if (openInfo == it) null else it })

    // Every settings group of the app (Look, Language, Home style, Keyboard, Keypad, Mouse, Numbers, Stamp, Pages, Backup)
    val settingGroups = settingsGroupsInline(vm)
    // The place stamp (off by default) and the two ways of deleting
    val dataGroup = SetGroup(
        "data", Words("Place and data", "জায়গা ও ডেটা"),
        if (placeOn) t("Save place: on", "জায়গা সেভ: চালু") else t("Save place: off", "জায়গা সেভ: বন্ধ"),
        Icons.Shield, Color(0xFFFF6FA5), null,
        listOf(
            SetSection(
                Words("Place", "জায়গা"),
                listOf(
                    SetRow.Toggle("place", Words("Save place with records", "রেকর্ডের সাথে জায়গা সেভ"), placeOn) { on ->
                        if (!on) {
                            com.lantechbd.onemate.data.Geo.setEnabled(context, false)
                            placeOn = false
                            UiSettings.applyCountry(context, com.lantechbd.onemate.data.Geo.countryCode(context))
                        } else showPlaceInfo = true
                    },
                    SetRow.Info(
                        "placeInfo",
                        if (placeOn) t("On: the approximate place (about 1 km) is saved with new calculations and khata records.", "চালু: নতুন হিসাব ও খাতার রেকর্ডের সাথে আনুমানিক জায়গা (প্রায় ১ কিমি) সেভ হচ্ছে।")
                        else t("Off. Turn on to add the approximate place to new records.", "বন্ধ। নতুন রেকর্ডে আনুমানিক জায়গা যোগ করতে চালু করুন।"),
                    ),
                ),
            ),
            SetSection(
                Words("Delete", "ডিলিট"),
                listOf(
                    SetRow.Action("clearAll", Words("Clear everything on this phone", "এই ফোনের সব মুছুন"), danger = true) { confirmClearAll = true },
                    // While signed out the line stays in place, shown dimmed; it works as soon as the user signs in
                    SetRow.Action("deleteAccount", Words("Delete account", "অ্যাকাউন্ট ডিলিট"), danger = true, enabled = u != null) { if (!busy && u != null) confirmDelete = true },
                ),
            ),
        ),
    )
    // About the app
    val playUrl = "https://play.google.com/store/apps/details?id=" + context.packageName
    val aboutGroup = SetGroup(
        "about", Words("About", "সম্পর্কে"), t("Privacy, terms, data delete", "প্রাইভেসি, শর্তাবলী, ডেটা ডিলিট"),
        Icons.Info, Color(0xFF2FD3C9), null,
        listOf(
            SetSection(
                null,
                listOf(
                    SetRow.Action("privacy", Words("Privacy Policy", "প্রাইভেসি পলিসি")) { InAppWeb.open(t("Privacy Policy", "প্রাইভেসি পলিসি"), Links.PRIVACY) },
                    SetRow.Action("terms", Words("Terms of Service", "ব্যবহারের শর্তাবলী")) { InAppWeb.open(t("Terms of Service", "ব্যবহারের শর্তাবলী"), Links.TERMS) },
                    SetRow.Action("dataDelete", Words("Data delete", "ডেটা ডিলিট")) { InAppWeb.open(t("Delete data", "ডেটা ডিলিট"), Links.DELETE_ACCOUNT) },
                    SetRow.Action("aboutApp", Words("About", "সম্পর্কে")) { showAbout = true },
                ),
            ),
        ),
    )
    // Ways to get support
    val supportGroup = SetGroup(
        "support", Words("Support", "সহায়তা"), t("E-mail, share, rate", "ইমেইল, শেয়ার, রেটিং"),
        Icons.Chat, Color(0xFF3DDC97), null,
        listOf(
            SetSection(
                null,
                listOf(
                    SetRow.Action("mail", Words("Feedback by e-mail", "ইমেইলে ফিডব্যাক")) { context.openUrl("mailto:${Links.SUPPORT_EMAIL}?subject=OneMate%20feedback") },
                    SetRow.Action("share", Words("Share app", "অ্যাপ শেয়ার")) {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "OneMate: " + playUrl)
                        }
                        try { context.startActivity(Intent.createChooser(send, "OneMate")) } catch (ex: Exception) { /* no app can share */ }
                    },
                    SetRow.Action("rate", Words("Rate on Play", "Play-তে রেট দিন")) {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + context.packageName)))
                        } catch (ex: Exception) { context.openUrl(playUrl) }
                    },
                ),
            ),
        ),
    )
    val rowGroups = settingGroups + listOf(dataGroup, aboutGroup, supportGroup)

    // The 20 tiles, one item each. A tile opens what its card opened before; PIN, Saved results, Problem log and Recycle Bin act at once.
    val tiles = listOf(
        AccountTile("account", Words("Account", "অ্যাকাউন্ট"), Icons.User, 0xFFF6A81A, 0xFFD9820A),
        AccountTile("look", Words("Display", "ডিসপ্লে"), Icons.Moon, 0xFFB58CFF, 0xFF7A4FD6),
        AccountTile("theme", Words("Theme", "থিম"), listOf("M12 3a9 9 0 1 0 0 18 3 3 0 0 0 0-6 3 3 0 0 1 0-6h5a9 9 0 0 0-5-6z"), 0xFFFF7A7A, 0xFFD43D5A),
        AccountTile("language", Words("Language", "ভাষা"), Icons.Globe, 0xFF4DA3FF, 0xFF2B6FD6),
        AccountTile("homeStyle", Words("Home style", "হোম স্টাইল"), SettingsIcons.Keypad, 0xFF2FD3C9, 0xFF17968F),
        AccountTile("keyStyle", Words("Keyboard", "কিবোর্ড"), TileIcons.Keyboard, 0xFFF6A81A, 0xFFD9820A),
        AccountTile("keypad", Words("Keypad", "কিপ্যাড"), TileIcons.Dots, 0xFF35C98A, 0xFF1B8F5E),
        AccountTile("mouse", Words("Mouse", "মাউস"), SettingsIcons.Mouse, 0xFFFF6FA5, 0xFFD43D78),
        AccountTile("measure", Words("Measure", "মাপ"), SettingsIcons.Measure, 0xFF4DD0A8, 0xFF1E9C78),
        AccountTile("results", Words("Numbers", "সংখ্যা"), TileIcons.Hash, 0xFF4DA3FF, 0xFF2B6FD6),
        AccountTile("stamp", Words("Stamp", "স্ট্যাম্প"), TileIcons.Picture, 0xFFB58CFF, 0xFF7A4FD6),
        AccountTile("pages", Words("Pages", "পাতা"), TileIcons.Layout, 0xFF35C98A, 0xFF1B8F5E),
        AccountTile("backup", Words("Backup", "ব্যাকআপ"), SettingsIcons.Cloud, 0xFF2FD3C9, 0xFF17968F),
        AccountTile("sync", Words("Sync", "সিঙ্ক"), Icons.Reload, 0xFF4DA3FF, 0xFF2B6FD6),
        AccountTile("pin", Words("PIN", "পিন"), Icons.Lock, 0xFFB58CFF, 0xFF7A4FD6),
        AccountTile("data", Words("Data", "ডেটা"), Icons.Shield, 0xFFFF6FA5, 0xFFD43D78),
        AccountTile("feedback", Words("Feedback", "মতামত"), Icons.Mail, 0xFF3DDC97, 0xFF1B9D68),
        AccountTile("about", Words("About", "সম্পর্কে"), Icons.Info, 0xFF2FD3C9, 0xFF17968F),
        AccountTile("support", Words("Support", "সহায়তা"), TileIcons.Lifebuoy, 0xFFF6A81A, 0xFFD9820A),
        AccountTile("saved", Words("Saved results", "সংরক্ষিত ফলাফল"), TileIcons.Bookmark, 0xFF4DA3FF, 0xFF2B6FD6),
        AccountTile("log", Words("Problem log", "প্রবলেম লগ"), Icons.Warning, 0xFFFF8A4D, 0xFFD4561E),
        AccountTile("bin", Words("Recycle Bin", "রিসাইকেল বিন"), Icons.Trash, 0xFFE8586F, 0xFFB8263F),
        // v0.1.455: the page where home, each page and the whole app can be put back (it was the question "Default all")
        AccountTile("defaultAll", Words("Reset", "রিসেট"), RESET_ICON, 0xFFFF6B5E, 0xFFD43D3D),
        AccountTile("developer", Words("Developer", "ডেভেলপার"), Icons.Code, 0xFFE8873A, 0xFFB85A1A),
    ).filter { Features.measure || it.id != "measure" }
    fun tapTile(id: String) {
        when (id) {
            "pin" -> { pinError = null; changeStep = if (hasPin) 1 else 3 }
            "saved" -> showSaved = true
            "log" -> showLog = true
            "bin" -> showBin = true
            "defaultAll" -> SettingsAsk.reset = true
            "developer" -> showDeveloper = true
            // The settings open right under the tile; a second tap closes them
            else -> { openInfo = null; openPick = null; expanded = if (id in expanded) emptySet() else setOf(id) }
        }
    }

    // The settings of one tile; shown under the tile on the Settings page (and on its own page from older links)
    val tileBody: @Composable (String) -> Unit = { shown ->
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GColors.Surface).padding(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            when (shown) {
                "account" -> {
                    if (u == null && !hasProfile) {
                        SignInCard(configured = vm.configured, busy = busy, onOpenPrivacy = { InAppWeb.open(t("Privacy Policy", "প্রাইভেসি পলিসি"), Links.PRIVACY) }, onOpenTerms = { InAppWeb.open(t("Terms of Service", "ব্যবহারের শর্তাবলী"), Links.TERMS) }, onSignIn = doSignIn)
                        BasicText(
                            t("Or create an account only on this phone (no Google needed). Your data stays on this device.", "অথবা শুধু এই ফোনে অ্যাকাউন্ট খুলুন (Google লাগবে না)। আপনার ডেটা এই ডিভাইসেই থাকবে।"),
                            modifier = Modifier.padding(horizontal = 14.dp), style = label(13, GColors.TabText),
                        )
                    }
                    // My details: a dashboard once they exist, the form to create them before that
                    if (hasProfile && !editing) {
                        ProfileDashboard(profile, signedIn = user != null, savedCount = entries.size, syncError = syncError, onEdit = { editing = true }, onLogout = { if (user != null) confirmSignOut = true else confirmLocalLogout = true })
                        if (u != null) StorageCard(vm, profile, hasPin) { storageAsk = it }
                    } else {
                        ProfileCard(profile, signedIn = user != null, creating = !hasProfile, onCancel = if (hasProfile) ({ editing = false }) else null) { vm.saveProfile(it); editing = false }
                    }
                    if (u != null) {
                        // Normally Sign out sits inside the details card (right of "Edit details and photo"); this row is only the fallback while that card is hidden
                        if (!(hasProfile && !editing)) {
                            SignedInCard(u, savedCount = entries.size, syncError = syncError)
                            ActionRow(t("Sign out", "লগ আউট"), enabled = !busy) { confirmSignOut = true }
                        }
                    } else if (hasProfile) {
                        SignInCard(configured = vm.configured, busy = busy, onOpenPrivacy = { InAppWeb.open(t("Privacy Policy", "প্রাইভেসি পলিসি"), Links.PRIVACY) }, onOpenTerms = { InAppWeb.open(t("Terms of Service", "ব্যবহারের শর্তাবলী"), Links.TERMS) }, onSignIn = doSignIn)
                    }
                }
                "sync" -> if (u != null) {
                    SyncCard(syncMode, customSeconds, lastSync, syncBusy, onMode = { vm.setSyncMode(it) }, onCustom = { vm.setCustomSeconds(it) }) {
                        scope.launch {
                            val ok = vm.syncNow()
                            Toast.makeText(context, if (ok) t("Synced", "সিঙ্ক হয়েছে") else t("Could not reach the server. Check your internet.", "সার্ভারে পৌঁছানো যায়নি। ইন্টারনেট দেখুন।"), Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    // Sync needs a Google account (the card was hidden without one)
                    BasicText(
                        t("Sync works with a Google account. Sign in from Account.", "সিঙ্ক Google অ্যাকাউন্টে চলে। অ্যাকাউন্ট থেকে লগইন করুন।"),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), style = label(13, GColors.TextSecondary),
                    )
                }
                "feedback" -> FeedbackCard(feedbackText, { feedbackText = it }, busy = feedbackBusy) { verifyFeedback = true }
                else -> {
                    val g = rowGroups.firstOrNull { it.id == shown }
                    if (g != null) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) { PreviousLine(g) }
                        Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SettingSections(g, look, boxed = false)
                        }
                        val reset = g.reset
                        if (reset != null) {
                            RowDivider()
                            SettingRow(SetRow.Action("resetGroup", Words("Reset this group", "এই ভাগ রিসেট"), run = reset), look)
                        }
                    }
                }
            }
        }
    }

    val shown = openTile
    if (shown != null) {
        // One tile open: its own page with the same content its card had
        val tile = tiles.firstOrNull { it.id == shown }
        Page(title = tile?.name?.text.orEmpty(), onBack = { openTile = null; openInfo = null }) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tileBody(shown)
                Spacer(Modifier.height(10.dp))
            }
        }
    } else Column(Modifier.fillMaxSize().background(GColors.Background).windowInsetsPadding(WindowInsets.systemBars).padding(horizontal = 16.dp)) {
        // No title row and no back arrow: the phone's back button (and the OneMate name above) leave the page
        BackHandler { if (query.isNotEmpty()) query = "" else if (expanded.isNotEmpty()) expanded = emptySet() else onBack() }
        if (WhiteLook.on) {
            // v0.1.380 (sample E81): a back arrow and the page name, as on the other light pages
            Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                    SvgIcon(listOf("M15 5l-7 7 7 7"), 22.dp, GColors.TextPrimary, 1.8f)
                }
                Spacer(Modifier.width(6.dp))
                BasicText(t("Settings", "সেটিংস"), style = label(21, GColors.TextPrimary, FontWeight.Medium))
            }
        } else Spacer(Modifier.height(4.dp))
        AccountSearchBar(query, onGear = { showThemes = true }) { query = it }
        Spacer(Modifier.height(10.dp))
        PullToRefresh(Modifier.weight(1f).fillMaxWidth()) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewHeight = if (constraints.hasBoundedHeight) maxHeight else 0.dp
        Column(modifier = Modifier.fillMaxSize().verticalScroll(accountScroll)) {
        // At least as tall as the screen, so the footer sits at the bottom when the look is short
        Column(modifier = Modifier.fillMaxWidth().heightIn(min = viewHeight), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (query.isNotBlank()) {
                // The settings search: the rows that fit, in place of the tiles; a tap opens the tile that holds the row
                // Tiles that have no rows of their own (PIN, Saved results, Problem log, Recycle Bin, Default all, Developer, ...) are found by their name
                val tileHits = tiles.filter { tl -> rowGroups.none { it.id == tl.id } && com.lantechbd.onemate.engine.SettingsLayout.matches(query, tl.name.en, tl.name.bn, tl.id) }
                if (tileHits.isNotEmpty()) SettingsCard {
                    tileHits.forEachIndexed { i, tl ->
                        if (i > 0) RowDivider()
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { query = ""; tapTile(tl.id) }.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(tl.from), Color(tl.to)))),
                                contentAlignment = Alignment.Center,
                            ) { SvgIcon(tl.icon, 18.dp, Color.White, 1.9f) }
                            BasicText(tl.name.text, modifier = Modifier.weight(1f), style = label(14, GColors.TextPrimary, FontWeight.Medium))
                            SvgIcon(SettingsIcons.Next, 16.dp, GColors.TextSecondary, 2f)
                        }
                    }
                }
                SettingsSearchList(query, rowGroups, showEmpty = tileHits.isEmpty()) { g, _ -> query = ""; openInfo = null; openPick = null; expanded = setOf(g.id) }
            } else {
                // The chosen Settings look (2. Grouped list unless the user chose another one)
                val themeState = SetThemeState(
                    values = mapOf(
                        "look" to if (!Features.darkMode) (SKINS.getOrNull(UiSettings.shownSkin)?.let { t(it.name, it.bn) } ?: t("Standard", "স্ট্যান্ডার্ড")) else if (UiSettings.shownDark) t("Dark", "ডার্ক") else t("Light", "লাইট"),
                        "theme" to AppThemes.nameOf(UiSettings.appTheme),
                        "language" to if (UiSettings.shownBangla) "বাংলা" else "English",
                        "homeStyle" to t(HomeStyles.current.en, HomeStyles.current.bn),
                        "pin" to if (hasPin) t("On", "চালু") else t("Off", "বন্ধ"),
                    ),
                    signedIn = u != null, hasPin = hasPin, hasProfile = hasProfile,
                    name = profile.name.ifBlank { u?.name.orEmpty() },
                    photo = profile.photo,
                    status = when {
                        u != null && !syncError -> t("Synced with Google", "Google-এ সিঙ্ক হয়েছে")
                        u != null -> t("Not synced", "সিঙ্ক হয়নি")
                        hasProfile -> t("On this phone only", "শুধু এই ফোনে")
                        else -> t("Sign in to sync", "সিঙ্কের জন্য লগইন")
                    },
                )
                SettingsThemeBody(
                    theme = UiSettings.setTheme,
                    tiles = tiles.map { SetTileInfo(it.id, it.name.text, it.icon, it.from, it.to) },
                    state = themeState,
                    minHeight = (viewHeight - 86.dp).coerceAtLeast(0.dp),
                    openIds = expanded,
                    panel = { id -> tileBody(id) },
                    onTap = { tapTile(it) },
                )
            }

            Spacer(Modifier.weight(1f))
            // Footer
            val footShape = RoundedCornerShape(18.dp)
            Row(
                Modifier.fillMaxWidth().height(56.dp).clip(footShape).background(SetColors.card),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.Image(
                    androidx.compose.ui.res.painterResource(com.lantechbd.onemate.R.drawable.ic_flag_bd), contentDescription = null,
                    modifier = Modifier.size(width = 30.dp, height = 18.dp).clip(RoundedCornerShape(3.dp)),
                )
                Spacer(Modifier.width(10.dp))
                BasicText(t("Made with ", "তৈরি হয়েছে "), style = label(15, SetColors.sub))
                BasicText("❤️", style = label(15, Color(0xFFE5484D)))
                BasicText(t(" in Bangladesh", " ভালোবাসায়, বাংলাদেশে"), style = label(15, SetColors.sub))
            }
            Spacer(Modifier.height(10.dp))
        }
        }
        }
        }
    }

    if (showThemes) {
        AppDialog(onDismissRequest = { showThemes = false }) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 560.dp).clip(RoundedCornerShape(22.dp)).background(GColors.Surface).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BasicText(t("Settings theme", "সেটিংস থিম"), style = label(18, GColors.TextPrimary, FontWeight.SemiBold))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { SettingsThemeList { showThemes = false } }
            }
        }
    }

    if (changeStep == 1) {
        PinDialog(
            title = t("Enter your current PIN", "বর্তমান পিন দিন"),
            message = t("Enter your current app PIN.", "আপনার বর্তমান অ্যাপ পিন দিন।"),
            submitLabel = t("Next", "পরেরটি"),
            confirmField = false,
            error = pinError,
            onSubmit = { pin, _ -> scope.launch { if (vm.verifyPin(pin)) { pinError = null; changeStep = 2 } else pinError = t("Wrong PIN.", "ভুল পিন।") } },
            onDismiss = { changeStep = 0; pinError = null },
        )
    }
    if (changeStep == 2 || changeStep == 3) {
        PinDialog(
            title = if (changeStep == 3) t("Set a PIN", "পিন সেট করুন") else t("Set a new PIN", "নতুন পিন দিন"),
            message = t("Choose a $PIN_MIN-$PIN_MAX digit PIN.", "$PIN_MIN-$PIN_MAX সংখ্যার নতুন পিন দিন।"),
            submitLabel = t("Save PIN", "পিন সেভ করুন"),
            confirmField = true,
            error = pinError,
            onSubmit = { pin, confirm ->
                val bad = newPinError(pin, confirm)
                when {
                    bad != null -> pinError = bad
                    else -> scope.launch {
                        vm.setPin(pin)
                        Toast.makeText(context, if (changeStep == 3) t("PIN saved", "পিন সেভ হয়েছে") else t("PIN changed", "পিন বদলানো হয়েছে"), Toast.LENGTH_SHORT).show()
                        changeStep = 0; pinError = null
                    }
                }
            },
            onDismiss = { changeStep = 0; pinError = null },
        )
    }

    if (verifyFeedback) {
        VerifyDialog(
            title = t("Check before sending", "পাঠানোর আগে যাচাই"),
            message = t("This keeps fake and automatic messages away. Solve the sum and copy the code.", "ভুয়া ও অটোমেটিক মেসেজ ঠেকাতে এটা দরকার। যোগ-বিয়োগটি করুন ও কোডটি লিখুন।"),
            confirmLabel = t("Send", "পাঠান"),
            onConfirm = {
                verifyFeedback = false
                val version = try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "" } catch (ex: Exception) { "" }
                if (com.lantechbd.onemate.data.FeedbackSender.configured) {
                    // Sent from inside the app (no mail app); the sign-in proof lets the receiver confirm the e-mail
                    val text = feedbackText
                    feedbackBusy = true
                    scope.launch {
                        val auth = (context.applicationContext as com.lantechbd.onemate.OneMateApp).auth
                        val ok = com.lantechbd.onemate.data.FeedbackSender.send(text, version, auth.idToken(), user?.email.orEmpty())
                        feedbackBusy = false
                        if (ok) {
                            feedbackText = ""
                            Toast.makeText(context, t("Sent. Thank you!", "পাঠানো হয়েছে। ধন্যবাদ!"), Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, t("Could not send. Check your internet and try again; your text is kept.", "পাঠানো যায়নি। ইন্টারনেট দেখে আবার চেষ্টা করুন; লেখাটি রাখা আছে।"), Toast.LENGTH_LONG).show()
                        }
                    }
                    return@VerifyDialog
                }
                val body = feedbackText.trim().take(3000) + "\n\n--\nOneMate " + version + " | Android " + android.os.Build.VERSION.RELEASE
                val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(Links.SUPPORT_EMAIL))
                    putExtra(Intent.EXTRA_SUBJECT, "OneMate feedback $version")
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                try {
                    context.startActivity(mail)
                    feedbackText = ""
                } catch (ex: Exception) {
                    Toast.makeText(context, t("No email app found on this phone.", "এই ফোনে কোনো ইমেইল অ্যাপ নেই।"), Toast.LENGTH_LONG).show()
                }
            },
            onDismiss = { verifyFeedback = false },
        )
    }

    if (showPlaceInfo) {
        ConfirmDialog(
            title = t("Save place with records?", "রেকর্ডের সাথে জায়গা সেভ করবেন?"),
            message = t(
                "OneMate will read your approximate location (about 1 km) only while the app is open. It saves the place name (such as district and country) and a rounded map point with each new calculation and khata record, and when a khata record is edited. This is kept on this phone, and in your own account if you sign in. To find the place name, your phone's Google location service receives the rounded position. It is never sold, shared with others or used for ads. You can switch this off here at any time; places already saved stay with their records until you delete them.",
                "অ্যাপ খোলা থাকার সময়েই শুধু আপনার আনুমানিক লোকেশন (প্রায় ১ কিমি) নেওয়া হবে। প্রতিটি নতুন হিসাব ও খাতার রেকর্ডের সাথে, আর খাতার রেকর্ড এডিট করলে, জায়গার নাম (যেমন জেলা ও দেশ) এবং একটি গোল করা ম্যাপ পয়েন্ট সেভ হবে। এটা এই ফোনে থাকে, আর লগইন করা থাকলে আপনার নিজের অ্যাকাউন্টেও। জায়গার নাম বের করতে আপনার ফোনের Google লোকেশন সার্ভিস গোল করা অবস্থানটি পায়। এটা কখনো বিক্রি, অন্যকে শেয়ার বা বিজ্ঞাপনে ব্যবহার হয় না। যেকোনো সময় এখানেই বন্ধ করতে পারবেন; আগে সেভ হওয়া জায়গা রেকর্ডের সাথেই থাকবে, রেকর্ড মুছলে মুছে যাবে।",
            ),
            confirmLabel = t("Continue", "এগিয়ে যান"),
            onConfirm = {
                showPlaceInfo = false
                if (com.lantechbd.onemate.data.Geo.hasPermission(context)) {
                    com.lantechbd.onemate.data.Geo.setEnabled(context, true)
                    placeOn = true
                    scope.launch {
                        com.lantechbd.onemate.data.Geo.refresh(context, force = true)
                        UiSettings.applyCountry(context, com.lantechbd.onemate.data.Geo.countryCode(context))
                    }
                } else placeLauncher.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
            },
            onDismiss = { showPlaceInfo = false },
        )
    }

    if (confirmLocalLogout) {
        ConfirmDialog(
            title = t("Remove your details?", "তথ্য মুছবেন?"),
            message = t("Your name, phone, email and photo are removed from this phone. Calculations and khata stay. You can enter your details again any time.", "আপনার নাম, ফোন, ইমেইল ও ছবি এই ফোন থেকে সরে যাবে। হিসাব ও খাতা থাকবে। যেকোনো সময় আবার তথ্য দিতে পারবেন।"),
            confirmLabel = t("Remove", "মুছুন"),
            onConfirm = { confirmLocalLogout = false; vm.clearProfile(); Toast.makeText(context, t("Details removed", "তথ্য মুছে গেছে"), Toast.LENGTH_SHORT).show() },
            onDismiss = { confirmLocalLogout = false },
        )
    }

    if (storageAsk != 0) {
        val what = storageAsk
        ConfirmDialog(
            title = if (what == STORAGE_HISTORY) t("Delete all history?", "সব হিস্টোরি ডিলিট করবেন?") else t("Delete the whole khata?", "পুরো খাতা ডিলিট করবেন?"),
            message = if (what == STORAGE_HISTORY) t(
                "Every calculation line, and the ones in the Recycle Bin, is deleted from this phone and from your Google account for good. Locked lines stay. This cannot be undone.",
                "সব হিসাবের লাইন, রিসাইকেল বিনেরগুলোসহ, এই ফোন ও আপনার Google অ্যাকাউন্ট থেকে স্থায়ীভাবে মুছে যাবে। লক করা লাইন থাকবে। এটা আর ফেরানো যাবে না।",
            ) else t(
                "Every customer and every entry, and the ones in the Recycle Bin, is deleted from this phone and from your Google account for good. This cannot be undone.",
                "সব গ্রাহক ও সব এন্ট্রি, রিসাইকেল বিনেরগুলোসহ, এই ফোন ও আপনার Google অ্যাকাউন্ট থেকে স্থায়ীভাবে মুছে যাবে। এটা আর ফেরানো যাবে না।",
            ),
            confirmLabel = t("Delete for good", "স্থায়ীভাবে ডিলিট"),
            danger = true,
            onConfirm = {
                storageAsk = 0
                val n = if (what == STORAGE_HISTORY) vm.purgeHistory() else vm.purgeKhata()
                Toast.makeText(context, t("Deleted: $n", "ডিলিট হয়েছে: $n"), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { storageAsk = 0 },
        )
    }
    if (confirmClearAll) {
        ThreeStepDialog(
            title1 = t("Clear everything on this phone?", "এই ফোনের সব মুছবেন?"),
            body1 = t(
                "This removes all OneMate data stored on this phone: calculation history, khata, your details and photo, PIN, settings and the Recycle Bin. The app then starts like new.",
                "এই ফোনে জমা OneMate-এর সব ডেটা মুছে যাবে: হিসাবের ইতিহাস, খাতা, আপনার তথ্য ও ছবি, পিন, সেটিংস এবং রিসাইকেল বিন। এরপর অ্যাপ নতুনের মতো শুরু হবে।",
            ),
            title2 = t("Please read this carefully", "ভালো করে পড়ুন"),
            body2 = t(
                "This cannot be undone, and the Recycle Bin copies go too, so nothing can be restored. If you are signed in with Google, your data in the cloud is NOT deleted (use Delete account for that); signing in again brings it back. Export what you need first. Your app PIN is asked at the end if you have one.",
                "এটা আর ফেরানো যাবে না, রিসাইকেল বিনের কপিও যাবে, তাই কিছুই রেস্টোর হবে না। Google লগইন থাকলে ক্লাউডের ডেটা মুছবে না (সেটার জন্য অ্যাকাউন্ট ডিলিট ব্যবহার করুন); আবার লগইন করলে তা ফিরে আসবে। যা লাগবে আগে এক্সপোর্ট করে নিন। পিন থাকলে শেষে অ্যাপ পিন চাইবে।",
            ),
            confirmLabel = t("Clear everything", "সব মুছুন"),
            onConfirm = {
                confirmClearAll = false
                val wipe = {
                    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                    // Same as Settings > Storage > Clear data: removes every file and setting of the app and closes it
                    if (!am.clearApplicationUserData()) {
                        Toast.makeText(context, t("Could not clear. Use Settings > Apps > OneMate > Storage > Clear data.", "মুছতে পারেনি। Settings > Apps > OneMate > Storage > Clear data ব্যবহার করুন।"), Toast.LENGTH_LONG).show()
                    }
                }
                if (hasPin) clearGate.require(hard = true) { wipe() } else wipe()
            },
            onDismiss = { confirmClearAll = false },
        )
    }
    PinGateDialogs(clearGate)

    // Drawn after the page, so the question stands over it
    SettingsAskDialogs()
    if (confirmSignOut) {
        ConfirmDialog(
            title = t("Sign out?", "লগ আউট করবেন?"),
            message = t("Your history stays in your Google account. This device will keep only new calculations until you sign in again.", "আপনার হিস্টোরি Google অ্যাকাউন্টেই থাকবে। আবার লগইন না করা পর্যন্ত এই ডিভাইসে শুধু নতুন হিসাব জমা হবে।"),
            confirmLabel = t("Sign out", "লগ আউট"),
            onConfirm = {
                confirmSignOut = false
                scope.launch { vm.signOut(); Toast.makeText(context, t("Signed out", "লগ আউট হয়েছে"), Toast.LENGTH_SHORT).show() }
            },
            onDismiss = { confirmSignOut = false },
        )
    }

    if (confirmDelete) {
        DeleteAccountFlow(
            onConfirm = {
                confirmDelete = false
                val activity = context.findActivity()
                if (activity != null) scope.launch { report(vm.deleteAccount(activity), t("Account and data deleted", "অ্যাকাউন্ট ও ডেটা ডিলিট হয়েছে")) }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** One tile of the Settings page: its id, name, line icon and the two colours of its icon box (top left to bottom right). */
private class AccountTile(val id: String, val name: Words, val icon: List<String>, val from: Long, val to: Long)

/** Line icons of the Settings tiles that the app had no icon for (24 x 24 grid). */
private object TileIcons {
    val Keyboard = listOf("M5 6h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z", "M7 10h.01", "M10 10h.01", "M13 10h.01", "M16 10h.01", "M8 14h8")
    val Dots = listOf("M6 6h.01", "M12 6h.01", "M18 6h.01", "M6 12h.01", "M12 12h.01", "M18 12h.01", "M6 18h.01", "M12 18h.01", "M18 18h.01")
    val Hash = listOf("M10 3L8 21", "M16 3l-2 18", "M4 9h17", "M3 15h17")
    val Picture = listOf("M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M8.5 8.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z", "M21 15l-5-5L5 20")
    val Layout = listOf("M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M3 9h18", "M9 9v11")
    val Lifebuoy = listOf("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z", "M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0-8z", "M5.6 5.6l3.6 3.6", "M14.8 14.8l3.6 3.6", "M14.8 9.2l3.6-3.6", "M5.6 18.4l3.6-3.6")
    val Bookmark = listOf("M7 3h10a1 1 0 0 1 1 1v17l-6-4-6 4V4a1 1 0 0 1 1-1z")
}

/** The sliders icon of the Settings search bar, as drawn in the design sheet (24 x 24 grid). */
private val SettingsSliders = listOf(
    "M4 7h10", "M18 7h2", "M4 17h2", "M10 17h10",
    "M14 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M6 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
)

/** The search bar of the Settings page (design sheet size): the amber gear after a thin line at the right end opens the Settings themes. */
@Composable
private fun AccountSearchBar(value: String, onGear: () -> Unit, onChange: (String) -> Unit) {
    // v0.1.380 (sample E81): a round grey field in the simple light look
    val light = WhiteLook.on
    val shape = RoundedCornerShape(if (light) 22.dp else 28.dp)
    // v0.1.396: the text field is the whole bar (SearchBoxField), so any tap on it opens the keyboard; the sliders mark at the
    // right end keeps its own tap (it opens the Settings themes)
    SearchBoxField(
        value, onChange, t("Search settings", "সেটিং খুঁজুন"),
        // v0.1.419 (sample ST2): white with a light shadow in the light look, no grey
        Modifier.fillMaxWidth().height(if (light) 44.dp else 56.dp).then(if (light) Modifier.whiteSoft(shape) else Modifier).clip(shape).background(if (light) Color(0xFFFFFFFE) else SetColors.card),
        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
        hintStyle = label(if (light) 14 else 16, SetColors.sub), iconTint = SetColors.sub, iconSize = 22.dp,
        startPad = if (light) 16.dp else 18.dp, endPad = if (light) 10.dp else 18.dp, gap = 12.dp,
    ) {
        // The sliders mark of the design sheet: a thin line, 14 dp, then the icon in the soft text colour; opens the Settings themes
        Row(Modifier.clickable(onClick = onGear), verticalAlignment = Alignment.CenterVertically) {
            if (!light) {
                Box(Modifier.width(1.dp).height(24.dp).background(SetColors.line))
                Spacer(Modifier.width(14.dp))
            }
            SvgIcon(SettingsSliders, if (light) 20.dp else 24.dp, if (light) WhiteLook.BlueDeep else SetColors.sub, if (light) 1.8f else 2f)
        }
    }
}

private const val CAPTCHA_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

/** Five random capital letters and numbers (no look-alike characters such as O/0 or I/1). */
internal fun newCaptcha(): String = (1..5).map { CAPTCHA_CHARS[java.security.SecureRandom().nextInt(CAPTCHA_CHARS.length)] }.joinToString("")

/** The code drawn as a distorted picture (tilted letters, lines and dots) that a person can read at a glance. */
@Composable
internal fun CaptchaImage(code: String) {
    val rnd = remember(code) { java.util.Random(code.hashCode().toLong() * 31L + 7L) }
    val tilt = remember(code) { List(code.length) { floatArrayOf(rnd.nextFloat() * 28f - 14f, rnd.nextFloat() * 0.12f - 0.06f, rnd.nextInt(5).toFloat()) } }
    val lines = remember(code) { List(6) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat()) } }
    val dots = remember(code) { List(60) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat()) } }
    val inks = remember { listOf("#1B2A41", "#7A1F1F", "#1F5F3A", "#5A2A82", "#222222").map { android.graphics.Color.parseColor(it) } }
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(14.dp))) {
        drawRect(Color(0xFFEFEFEA))
        val w = size.width
        val h = size.height
        lines.forEach { l -> drawLine(Color(0xFF9A9A94), androidx.compose.ui.geometry.Offset(l[0] * w, l[1] * h), androidx.compose.ui.geometry.Offset(l[2] * w, l[3] * h), strokeWidth = 2.5f) }
        dots.forEach { d -> drawCircle(Color(0xFFB8B8B2), 2.5f, androidx.compose.ui.geometry.Offset(d[0] * w, d[1] * h)) }
        drawIntoCanvas { c ->
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textSize = h * 0.6f
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val slot = w / code.length
            code.forEachIndexed { i, ch ->
                paint.color = inks[tilt[i][2].toInt()]
                val cx = slot * (i + 0.5f)
                c.nativeCanvas.save()
                c.nativeCanvas.rotate(tilt[i][0], cx, h / 2f)
                c.nativeCanvas.drawText(ch.toString(), cx, h * (0.68f + tilt[i][1]), paint)
                c.nativeCanvas.restore()
            }
        }
    }
}

/** Three steps: what is lost, what recovery means, then copying the code from a picture. Only the last step can delete. */
@Composable
private fun DeleteAccountFlow(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val noRipple = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    var step by remember { mutableStateOf(1) }
    var typed by remember { mutableStateOf("") }
    var code by remember { mutableStateOf(newCaptcha()) }
    BackHandler { if (step > 1) step-- else onDismiss() }
    Box(
        Modifier.fillMaxSize().imePadding().background(Color.Black.copy(alpha = 0.7f)).clickable(interactionSource = noRipple, indication = null, onClick = {}).mouseRoom(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(t("Step $step of 3", "ধাপ $step / 3"), style = label(12, GColors.Amber, FontWeight.Bold))
            when (step) {
                1 -> {
                    BasicText(t("Delete your account?", "অ্যাকাউন্ট ডিলিট করবেন?"), style = label(20, GColors.TextPrimary, FontWeight.SemiBold))
                    BasicText(
                        t("This removes your OneMate account and everything saved in the cloud: calculation history, khata (customers and entries), your details and PIN. You will be signed out on every device.",
                            "এতে আপনার OneMate অ্যাকাউন্ট এবং ক্লাউডে জমা সব মুছে যাবে: হিসাবের হিস্টোরি, খাতা (কাস্টমার ও লেনদেন), আপনার তথ্য ও পিন। সব ডিভাইস থেকে লগ আউট হয়ে যাবে।"),
                        style = label(14, GColors.TabText),
                    )
                }
                2 -> {
                    BasicText(t("Please read this carefully", "ভালো করে পড়ুন"), style = label(20, Color(0xFFFF6B5E), FontWeight.SemiBold))
                    BasicText(
                        t("Your account and cloud data are removed from our servers for good; we cannot bring them back. A copy stays only on this phone, in the Recycle Bin, for up to 90 days, and you can restore it there for free. If you uninstall the app or clear its data, that copy is gone too. Export what you need before you continue.",
                            "আপনার অ্যাকাউন্ট ও ক্লাউডের ডেটা আমাদের সার্ভার থেকে চিরতরে মুছে যাবে; আমরা তা ফেরত আনতে পারব না। শুধু এই ফোনের Recycle Bin-এ একটি কপি সর্বোচ্চ ৯০ দিন থাকবে, সেখান থেকে বিনামূল্যে রেস্টোর করা যাবে। অ্যাপ আনইনস্টল করলে বা ডেটা মুছলে সেই কপিও চলে যাবে। যা লাগবে আগে এক্সপোর্ট করে নিন।"),
                        style = label(14, GColors.TabText),
                    )
                }
                else -> {
                    BasicText(t("Confirm it is you", "নিশ্চিত করুন যে এটা আপনি"), style = label(20, Color(0xFFFF6B5E), FontWeight.SemiBold))
                    BasicText(t("Type the letters and numbers you see in the picture:", "ছবিতে যে অক্ষর ও সংখ্যা দেখছেন সেগুলো নিচে লিখুন:"), style = label(14, GColors.TabText))
                    CaptchaImage(code)
                    Row(
                        Modifier.clip(RoundedCornerShape(10.dp)).clickable { code = newCaptcha(); typed = "" }.padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SvgIcon(Icons.Reload, 18.dp, GColors.Amber, 2f)
                        BasicText(t("Show another picture", "অন্য ছবি দেখান"), style = label(13, GColors.Amber, FontWeight.SemiBold))
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        value = typed, onValueChange = { typed = it.take(8) }, singleLine = true,
                        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, letterSpacing = 4.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(GColors.Amber),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(autoCorrectEnabled = false, capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(horizontal = 16.dp),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                if (typed.isEmpty()) BasicText(t("Type the code here", "কোডটি এখানে লিখুন"), modifier = Modifier.faint(true), maxLines = 1, style = label(16, GColors.TextPrimary))
                                inner()
                            }
                        },
                    )
                    BasicText(t("Then you will be asked to confirm with Google.", "এরপর Google দিয়ে নিশ্চিত করতে বলা হবে।"), style = label(13))
                }
            }
            val ready = step < 3 || typed.trim().equals(code, ignoreCase = true)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    BasicText(t("Cancel", "বাতিল"), style = label(15, GColors.TextPrimary, FontWeight.Medium))
                }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (!ready) GColors.SurfaceHigh else if (step == 3) Color(0xFFFF6B5E) else GColors.Amber)
                        .clickable(enabled = ready) { if (step < 3) step++ else onConfirm() },
                    contentAlignment = Alignment.Center,
                ) { BasicText(if (step < 3) t("Continue", "চালিয়ে যান") else t("Delete forever", "চিরতরে ডিলিট"), style = label(15, if (ready) GColors.Ink else GColors.TextSecondary, FontWeight.SemiBold)) }
            }
        }
    }
}

/** The feedback box: what went wrong, what to add, what would be better. Send opens the two checks, then the user's mail app with the message ready. */
@Composable
private fun FeedbackCard(text: String, onText: (String) -> Unit, busy: Boolean, onSend: () -> Unit) {
    val ok = text.trim().length >= 10 && !busy
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicText(
            t("Problems you faced, updates you want, anything that would make OneMate better.", "যে সমস্যা হয়েছে, যে আপডেট চান, আরও কী হলে ভালো হতো, লিখুন।"),
            style = label(13, GColors.TextSecondary),
        )
        androidx.compose.foundation.text.BasicTextField(
            value = text, onValueChange = { onText(it.take(3000)) },
            textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(GColors.Amber),
            modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(14.dp),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize()) {
                    if (text.isEmpty()) BasicText(t("Write here\u2026", "এখানে লিখুন\u2026"), style = label(15, GColors.TextSecondary))
                    inner()
                }
            },
        )
        Box(
            Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(if (ok) AccentFill else GColors.SurfaceHigh).clickable(enabled = ok, onClick = onSend),
            contentAlignment = Alignment.Center,
        ) { BasicText(if (busy) t("Sending\u2026", "পাঠানো হচ্ছে\u2026") else t("Send to the developer", "ডেভেলপারকে পাঠান"), style = label(15, if (ok) AccentInk else GColors.TextSecondary, FontWeight.SemiBold)) }
        BasicText(
            if (com.lantechbd.onemate.data.FeedbackSender.configured)
                t("After two quick checks, the message is sent from the app. The app version is added, and your account e-mail if you are signed in, so the developer can reply.", "দুটি ছোট যাচাইয়ের পর মেসেজ অ্যাপ থেকেই চলে যাবে। অ্যাপের ভার্সন যোগ হবে, আর লগইন থাকলে আপনার অ্যাকাউন্টের ইমেইলও, যাতে ডেভেলপার উত্তর দিতে পারে।")
            else t("After two quick checks, your email app opens with the message ready; press send there. The app version is added.", "দুটি ছোট যাচাইয়ের পর আপনার ইমেইল অ্যাপে মেসেজ তৈরি হয়ে খুলবে; সেখানে সেন্ড চাপুন। অ্যাপের ভার্সন যোগ হবে।"),
            style = label(11, GColors.TextSecondary),
        )
    }
}

@Composable
private fun SignInCard(configured: Boolean, busy: Boolean, onOpenPrivacy: () -> Unit, onOpenTerms: () -> Unit, onSignIn: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(GColors.Surface).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BasicText(t("Keep your history safe", "হিস্টোরি নিরাপদে রাখুন"), style = label(20, GColors.TextPrimary, FontWeight.SemiBold))
        BasicText(
            t("Sign in with Google (optional) to save your calculation history in your own account and see it on all your devices. The calculator works fully without signing in.", "Google দিয়ে লগইন (ঐচ্ছিক) করলে হিসাবের হিস্টোরি আপনার অ্যাকাউন্টে জমা থাকবে এবং সব ডিভাইসে দেখা যাবে। লগইন ছাড়াও ক্যালকুলেটর পুরো চলবে।"),
            style = label(14, GColors.TabText),
        )
        if (configured) {
            // Disclosure shown before any personal data is collected
            BasicText(
                t("If you sign in, we store your name, email address and your calculation history (expression, result, time) in your account. We do not use it for ads and do not share it. You can delete everything at any time.", "লগইন করলে আপনার নাম, ইমেইল ও হিসাবের হিস্টোরি (এক্সপ্রেশন, ফলাফল, সময়) আপনার অ্যাকাউন্টে জমা থাকবে। এটি বিজ্ঞাপনে ব্যবহার বা কারো সাথে শেয়ার করা হয় না। যেকোনো সময় সব ডিলিট করতে পারবেন।"),
                style = label(13),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BasicText(t("Privacy Policy", "প্রাইভেসি পলিসি"), modifier = Modifier.clickable(onClick = onOpenPrivacy), style = label(13, GColors.Amber, FontWeight.SemiBold))
                BasicText(t("Terms of Service", "ব্যবহারের শর্তাবলী"), modifier = Modifier.clickable(onClick = onOpenTerms), style = label(13, GColors.Amber, FontWeight.SemiBold))
            }
            GoogleSignInButton(busy = busy, onClick = onSignIn)
        } else {
            BasicText(t("Sign-in is not available in this build.", "এই বিল্ডে লগইন চালু নেই।"), style = label(13, GColors.Amber))
        }
    }
}

/** The neutral "Sign in with Google" button of Google's own rules (light grey, no outline, colour G); v0.1.455, it was the one with a grey outline. */
@Composable
private fun GoogleSignInButton(busy: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth().height(52.dp).clip(shape).background(Color(0xFFF2F2F2))
            .clickable(enabled = !busy, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        GoogleG(20.dp)
        Spacer(Modifier.size(12.dp))
        BasicText(
            if (busy) t("Please wait\u2026", "অপেক্ষা করুন\u2026") else t("Sign in with Google", "Google দিয়ে লগইন"),
            style = label(16, Color(0xFF1F1F1F), FontWeight.Medium),
        )
    }
}

/** One small number box with its caption below (days, hours, minutes or seconds). */
@Composable
private fun TimeField(value: String, onChange: (String) -> Unit, caption: String, maxDigits: Int, modifier: Modifier = Modifier) {
    // v0.1.333: the digits come from the tools' keypad
    val pad = rememberNumberPad()
    val clean: (String) -> Unit = { onChange(it.filter { c -> c.isDigit() }.take(maxDigits)) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        NumberPadHost(pad, true, value, clean, allowDot = false)
        androidx.compose.foundation.text.BasicTextField(
            value = value, onValueChange = clean, singleLine = true, readOnly = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 17.sp, fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(GColors.Amber),
            modifier = Modifier.numberPadFocus(pad, true).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).padding(vertical = 12.dp),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) BasicText("0", modifier = Modifier.faint(true), style = label(17, GColors.TextPrimary, FontWeight.SemiBold))
                    inner()
                }
            },
        )
        BasicText(caption, maxLines = 1, style = label(12, GColors.TextSecondary))
    }
}

/** Sync schedule: Instant, a custom time (seconds, minutes, hours or days) or Manual, plus a "Sync now" button. */
@Composable
private fun SyncCard(
    mode: com.lantechbd.onemate.data.SyncMode, customSeconds: Long, last: Long, busy: Boolean,
    onMode: (com.lantechbd.onemate.data.SyncMode) -> Unit, onCustom: (Long) -> Unit, onNow: () -> Unit,
) {
    val modes = com.lantechbd.onemate.data.SyncMode.values()
    fun name(m: com.lantechbd.onemate.data.SyncMode) = when (m) {
        com.lantechbd.onemate.data.SyncMode.INSTANT -> t("Instant", "সাথে সাথে")
        com.lantechbd.onemate.data.SyncMode.CUSTOM -> t("Custom", "কাস্টম")
        com.lantechbd.onemate.data.SyncMode.MANUAL -> t("Manual", "ম্যানুয়াল")
    }
    // Custom time = days + hours + minutes + seconds, all together
    var dd by remember { mutableStateOf((customSeconds / 86400).toString()) }
    var hh by remember { mutableStateOf((customSeconds % 86400 / 3600).toString()) }
    var mm by remember { mutableStateOf((customSeconds % 3600 / 60).toString()) }
    var ss by remember { mutableStateOf((customSeconds % 60).toString()) }
    fun totalSeconds() = (dd.toLongOrNull() ?: 0L) * 86400 + (hh.toLongOrNull() ?: 0L) * 3600 + (mm.toLongOrNull() ?: 0L) * 60 + (ss.toLongOrNull() ?: 0L)
    fun apply() = onCustom(totalSeconds())
    // Reset: back to the default way of syncing (instant; custom time 15 minutes)
    fun resetSync() {
        onMode(com.lantechbd.onemate.data.SyncMode.INSTANT)
        onCustom(900L)
        dd = "0"; hh = "0"; mm = "15"; ss = "0"
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicText(
            if (last == 0L) t("Not synced yet", "এখনো সিঙ্ক হয়নি")
            else t("Last synced: ", "শেষ সিঙ্ক: ") + java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(last)),
            style = label(13, GColors.TextSecondary),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            modes.forEach { m ->
                val on = m == mode
                Box(
                    Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(19.dp)).background(if (on) AccentFill else GColors.SurfaceHigh)
                        .clickable { onMode(m) }.padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) { BasicText(name(m), maxLines = 1, style = label(13, if (on) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
            }
            // Reset: puts the sync settings back to the default
            Box(
                Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(19.dp)).background(AccentFill)
                    .clickable { resetSync() }.padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) { BasicText(t("Reset", "রিসেট"), maxLines = 1, style = label(13, AccentInk, FontWeight.SemiBold)) }
        }
        if (mode == com.lantechbd.onemate.data.SyncMode.CUSTOM) {
            BasicText(t("Sync every", "সিঙ্ক হবে প্রতি"), style = label(14, GColors.TextPrimary))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeField(dd, { dd = it; apply() }, t("Days", "দিন"), 3, Modifier.weight(1f))
                TimeField(hh, { hh = it; apply() }, t("Hours", "ঘণ্টা"), 3, Modifier.weight(1f))
                TimeField(mm, { mm = it; apply() }, t("Min", "মিনিট"), 3, Modifier.weight(1f))
                TimeField(ss, { ss = it; apply() }, t("Sec", "সেকেন্ড"), 3, Modifier.weight(1f))
            }
            // What will really be used (30 seconds to 365 days)
            val eff = totalSeconds().coerceIn(30L, 365L * 86400)
            val parts = listOf(eff / 86400 to t("d", "দিন"), eff % 86400 / 3600 to t("h", "ঘণ্টা"), eff % 3600 / 60 to t("min", "মিনিট"), eff % 60 to t("s", "সেকেন্ড"))
                .filter { it.first > 0 }.joinToString(" ") { "${it.first} ${it.second}" }
            BasicText(t("Syncs every ", "সিঙ্ক হবে প্রতি ") + parts, style = label(13, GColors.Amber, FontWeight.Medium))
        }
        if (mode != com.lantechbd.onemate.data.SyncMode.INSTANT) {
            BasicText(
                t("Changes are saved on this phone at once and sent at the next sync: when the app opens, on this schedule while the app is open, or with Sync now. The shortest custom time is 30 seconds, and short times use more data and battery.",
                    "পরিবর্তন সাথে সাথে এই ফোনে সেভ হয় এবং পরের সিঙ্কে যায়: অ্যাপ খুললে, অ্যাপ খোলা থাকলে এই সময় অনুযায়ী, অথবা এখনই সিঙ্ক চাপলে। কাস্টম সময় সবচেয়ে কম ৩০ সেকেন্ড, আর কম সময়ে বেশি ডেটা ও ব্যাটারি খরচ হয়।"),
                style = label(12, GColors.TextSecondary),
            )
        }
        Box(
            Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(if (busy) GColors.SurfaceHigh else GColors.Amber).clickable(enabled = !busy, onClick = onNow),
            contentAlignment = Alignment.Center,
        ) { BasicText(if (busy) t("Syncing\u2026", "সিঙ্ক হচ্ছে\u2026") else t("Sync now", "এখনই সিঙ্ক করুন"), style = label(15, if (busy) GColors.TextSecondary else GColors.Ink, FontWeight.SemiBold)) }
    }
}

@Composable
private fun SignedInCard(u: AuthUser, savedCount: Int, syncError: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(GColors.Surface).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Avatar(u, 56)
        Column(modifier = Modifier.weight(1f)) {
            BasicText(u.name.ifEmpty { t("Google account", "Google অ্যাকাউন্ট") }, maxLines = 1, style = label(18, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(u.email, maxLines = 1, style = label(14, GColors.TabText))
            Spacer(Modifier.height(4.dp))
            BasicText(
                if (syncError) t("Offline: will sync when connected", "অফলাইন: সংযোগ পেলে সিঙ্ক হবে")
                else t("History is synced", "হিস্টোরি সিঙ্ক হচ্ছে") + " \u00B7 " + savedCount,
                style = label(12, GColors.Amber),
            )
        }
    }
}

/** Round avatar showing the first letter of the name or email. */
@Composable
fun Avatar(u: AuthUser, size: Int) {
    val initial = (u.name.firstOrNull() ?: u.email.firstOrNull() ?: 'G').uppercaseChar().toString()
    Box(
        modifier = Modifier.size(size.dp).clip(CircleShape).background(GColors.Amber),
        contentAlignment = Alignment.Center,
    ) { BasicText(initial, style = label((size * 0.45).toInt(), GColors.Ink, FontWeight.Bold)) }
}

@Composable
private fun ActionRow(text: String, danger: Boolean = false, chevron: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth().height(52.dp).clip(shape).background(if (danger) Kc.redBg else GColors.Surface)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text, modifier = Modifier.weight(1f),
            style = label(15, if (danger) Color(0xFFFF6B5E) else GColors.TextPrimary, FontWeight.Medium),
        )
        if (chevron) SvgIcon(Icons.Chevron, 18.dp, GColors.TextSecondary, 2f)
    }
}

/** Problem log: copy the text and send it for a fix, or clear it. */
@Composable
private fun ProblemLogPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf(com.lantechbd.onemate.data.ProblemLog.read(context)) }
    Page(title = t("Problem log", "প্রবলেম লগ"), onBack = onBack) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(
                t("Copy this text and send it for a fix. It has no calculations or customer data.", "এই লেখাটি কপি করে ঠিক করার জন্য পাঠান। এতে কোনো হিসাব বা কাস্টমারের তথ্য নেই।"),
                style = label(13, GColors.TextSecondary, FontWeight.Medium),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(AccentFill).clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("OneMate problem log", text))
                        ExportKit.saidCopied(context)
                    },
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Copy", "কপি করুন"), style = label(15, AccentInk, FontWeight.Bold)) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable {
                        com.lantechbd.onemate.data.ProblemLog.clear(context)
                        text = com.lantechbd.onemate.data.ProblemLog.read(context)
                    },
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Clear", "মুছুন"), style = label(15, GColors.TextPrimary, FontWeight.SemiBold)) }
            }
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GColors.Surface).padding(12.dp)) {
                BasicText(text, style = label(12, GColors.TextPrimary))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AboutPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember {
        try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "" } catch (ex: Exception) { "" }
    }
    Page(title = t("About", "সম্পর্কে"), onBack = onBack) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(GColors.Surface).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BasicText("OneMate", style = label(24, GColors.TextPrimary, FontWeight.SemiBold))
                BasicText("Universal Calculator", style = label(14, GColors.Amber, FontWeight.Medium))
                BasicText("${t("Version", "ভার্সন")} $version", style = label(14, GColors.TabText))
                Spacer(Modifier.height(6.dp))
                BasicText(t("OneMate is one calculator for everything. Type a calculation, give it a name, and it is saved in your History. Keep customer accounts in the Khata, protect private lines with a PIN, and export your data as PDF, PNG, JPG, SVG, Excel, Word or CSV.", "OneMate সবকিছুর জন্য একটাই ক্যালকুলেটর। হিসাব লিখুন, নাম দিন, আর সেটা আপনার হিস্টোরিতে জমা থাকবে। খাতায় কাস্টমারের হিসাব রাখুন, পিন দিয়ে গোপন লাইন সুরক্ষিত করুন, আর ডেটা PDF, PNG, JPG, SVG, Excel, Word বা CSV হিসেবে এক্সপোর্ট করুন।"), style = label(14, GColors.TabText))
                Spacer(Modifier.height(6.dp))
                BasicText(t("What you get", "যা পাচ্ছেন"), style = label(14, GColors.TextPrimary, FontWeight.SemiBold))
                listOf(
                    t("Fast basic calculator with named, editable lines", "নামসহ, এডিট-করা-যায় এমন লাইনে দ্রুত বেসিক ক্যালকুলেটর"),
                    t("History with View and Import", "ভিউ ও ইম্পোর্টসহ হিস্টোরি"),
                    t("Khata: customers, credit given and money received, statements", "খাতা: কাস্টমার, বাকি ও জমা, বিবরণ"),
                    t("PIN protection that works without an account", "অ্যাকাউন্ট ছাড়াই চলে এমন পিন সুরক্ষা"),
                    t("Optional Google sign-in to sync across your devices", "ঐচ্ছিক Google লগইনে সব ডিভাইসে সিঙ্ক"),
                    t("Recycle Bin: deleted items stay for ${TrashRepository.KEEP_DAYS} days", "রিসাইকেল বিন: মোছা জিনিস ${TrashRepository.KEEP_DAYS} দিন থাকে"),
                    if (Features.darkMode) t("Bangla and English, dark and light theme", "বাংলা ও ইংরেজি, ডার্ক ও লাইট থিম") else t("Bangla and English", "বাংলা ও ইংরেজি"),
                ).forEach { BasicText("\u2022  $it", style = label(13, GColors.TabText)) }
                Spacer(Modifier.height(6.dp))
                BasicText(t("More modes (Scientific, Programmer, Medical, Convert, Electrical, Electronics, Mechanical, Civil) are coming soon.", "আরও মোড (সায়েন্টিফিক, প্রোগ্রামার, মেডিকেল, কনভার্ট, ইলেকট্রিক্যাল, ইলেকট্রনিক্স, মেকানিক্যাল, সিভিল) শীঘ্রই আসছে।"), style = label(13, GColors.Amber))
            }
            ActionRow(t("Contact support", "সাপোর্টে যোগাযোগ"), chevron = true) {
                context.openUrl("mailto:${Links.SUPPORT_EMAIL}?subject=OneMate%20$version")
            }
            ActionRow(t("Privacy Policy", "প্রাইভেসি পলিসি"), chevron = true) { InAppWeb.open(t("Privacy Policy", "প্রাইভেসি পলিসি"), Links.PRIVACY) }
            ActionRow(t("Terms of Service", "ব্যবহারের শর্তাবলী"), chevron = true) { InAppWeb.open(t("Terms of Service", "ব্যবহারের শর্তাবলী"), Links.TERMS) }
            BasicText("Fonts: Inter, Amiri, Amiri Quran, Noto Naskh Arabic, Caveat (SIL Open Font License 1.1).", style = label(12))
            BasicText(
                t("Weather: MET Norway (CC BY 4.0). Exchange rates: open.er-api.com and currency-api (CC0). Flags: circle-flags (MIT). Reading of Bangla: Tesseract4Android and Tesseract (Apache 2.0), Leptonica (BSD).",
                    "আবহাওয়া: MET Norway (CC BY 4.0)। মুদ্রার রেট: open.er-api.com ও currency-api (CC0)। পতাকা: circle-flags (MIT)। বাংলা লেখা পড়া: Tesseract4Android ও Tesseract (Apache 2.0), Leptonica (BSD)।"),
                style = label(12),
            )
            BasicText(t("Islamic page: Quran text and translations (Rowwad Translation Center) from QuranEnc.com, hadith from HadeethEnc.com, prayer times from aladhan.com.", "ইসলামিক পেজ: কুরআনের আরবি ও অনুবাদ (Rowwad Translation Center) QuranEnc.com, হাদিস HadeethEnc.com, নামাজের সময় aladhan.com থেকে।"), style = label(12))
            BasicText(t("Made by LanTechBD, Bangladesh", "তৈরি: LanTechBD, বাংলাদেশ"), style = label(12))
        }
    }
}

// ---- Dialog ----

@Composable
fun ConfirmDialog(
    title: String, message: String, confirmLabel: String,
    danger: Boolean = false, onConfirm: () -> Unit, onDismiss: () -> Unit,
) {
    val noRipple = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(title, style = label(19, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(message, style = label(14, GColors.TabText))
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Cancel", "বাতিল"), style = label(15, GColors.TextPrimary, FontWeight.Medium)) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (danger) Color(0xFFFF6B5E) else GColors.Amber).clickable(onClick = onConfirm),
                    contentAlignment = Alignment.Center,
                ) { BasicText(confirmLabel, style = label(15, GColors.Ink, FontWeight.SemiBold)) }
            }
        }
    }
}


/** Owner details. Works without an account (saved on this phone); after sign-in they are merged into the account. */
@Composable
private fun ProfileCard(profile: Profile, signedIn: Boolean, creating: Boolean, onCancel: (() -> Unit)?, onSave: (Profile) -> Unit) {
    var name by remember(profile) { mutableStateOf(profile.name) }
    var phone by remember(profile) { mutableStateOf(profile.phone.ifBlank { "+" + com.lantechbd.onemate.data.Countries.dialOf(UiSettings.country) + " " }) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var photo by remember(profile) { mutableStateOf(profile.photo) }
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicText(if (creating) t("Create your account", "আপনার অ্যাকাউন্ট তৈরি করুন") else t("Edit my details", "আমার তথ্য বদলান"), style = label(18, GColors.TextPrimary, FontWeight.SemiBold))
        BasicText(
            if (signedIn) t("Saved on this phone and in your account.", "এই ফোনে এবং আপনার অ্যাকাউন্টে সেভ থাকে।")
            else t("Saved on this phone only. When you sign in, they are added to your account automatically.", "শুধু এই ফোনে সেভ থাকে। লগইন করলে নিজে থেকেই অ্যাকাউন্টে যোগ হয়ে যাবে।"),
            style = label(12, GColors.TextSecondary),
        )
        // Owner photo: shown in the account card and synced with the account
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            PhotoAvatar(photo, (name.firstOrNull() ?: email.firstOrNull() ?: 'G').uppercaseChar().toString(), 72)
            PhotoActions(photo) { photo = it }
        }
        ProfileField(name, { name = it }, t("Name", "নাম"), KeyboardType.Text)
        ProfileField(phone, { phone = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(40) }, t("Phone", "ফোন নম্বর"), KeyboardType.Phone)
        ProfileField(email, { email = it }, t("Email", "ইমেইল"), KeyboardType.Email)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onCancel != null) {
                Box(
                    Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onCancel),
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Cancel", "বাতিল"), style = label(15, GColors.TextPrimary, FontWeight.Medium)) }
            }
        Box(
            Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).background(AccentFill).clickable {
                val e = email.trim()
                if (e.isNotEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                    Toast.makeText(context, t("This email address looks wrong.", "ইমেইল ঠিকানাটি ঠিক মনে হচ্ছে না।"), Toast.LENGTH_SHORT).show()
                } else {
                    val digits = phone.filter { it.isDigit() }
                    if (name.isBlank() && digits.length <= 3 && e.isEmpty()) {
                        Toast.makeText(context, t("Enter at least a name, phone or email.", "অন্তত নাম, ফোন বা ইমেইল দিন।"), Toast.LENGTH_SHORT).show()
                        return@clickable
                    }
                    onSave(Profile(name, if (digits.length <= 3) "" else phone, e, photo))
                    Toast.makeText(context, t("Saved", "সেভ হয়েছে"), Toast.LENGTH_SHORT).show()
                }
            },
            contentAlignment = Alignment.Center,
        ) { BasicText(t("Save", "সেভ করুন"), style = label(15, GColors.Ink, FontWeight.SemiBold)) }
        }
    }
}

@Composable
private fun ProfileField(value: String, onChange: (String) -> Unit, hint: String, keyboard: KeyboardType) {
    androidx.compose.foundation.text.BasicTextField(
        value = value, onValueChange = onChange, singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboard),
        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(GColors.Amber),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(horizontal = 14.dp, vertical = 14.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) BasicText(hint, style = label(15, GColors.TextSecondary))
                inner()
            }
        },
    )
}


/** Account dashboard shown once the owner's details exist: who is logged in, where it is saved, edit and log out. */
@Composable
private fun ProfileDashboard(profile: Profile, signedIn: Boolean, savedCount: Int, syncError: Boolean, onEdit: () -> Unit, onLogout: () -> Unit) {
    val initial = (profile.name.firstOrNull() ?: profile.email.firstOrNull() ?: profile.phone.firstOrNull { it.isDigit() } ?: 'G').uppercaseChar().toString()
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.clip(CircleShape).clickable(onClick = onEdit)) { PhotoAvatar(profile.photo, initial, 60) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                BasicText(profile.name.ifBlank { t("My account", "আমার অ্যাকাউন্ট") }, maxLines = 1, style = label(19, GColors.TextPrimary, FontWeight.SemiBold))
                if (profile.phone.isNotBlank()) BasicText(profile.phone, maxLines = 1, style = label(14, GColors.TabText))
                if (profile.email.isNotBlank()) BasicText(profile.email, maxLines = 1, style = label(14, GColors.TabText))
            }
        }
        // Status in two tidy lines: where it is saved, then what is synced
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            when {
                signedIn && syncError -> BasicText(t("Offline: will sync when connected", "অফলাইন: সংযোগ পেলে সিঙ্ক হবে"), style = label(12, GColors.Amber, FontWeight.Medium))
                signedIn -> {
                    BasicText(t("Saved on this phone", "এই ফোনে সেভ আছে"), style = label(13, GColors.Amber, FontWeight.SemiBold))
                    BasicText(t("Synced to your Google account \u00B7 $savedCount", "Google অ্যাকাউন্টে সিঙ্ক আছে \u00B7 $savedCount"), style = label(12, GColors.TextSecondary, FontWeight.Medium))
                }
                else -> {
                    BasicText(t("Saved on this phone", "এই ফোনে সেভ আছে"), style = label(13, GColors.Amber, FontWeight.SemiBold))
                    BasicText(t("Sign in with Google to sync", "সিঙ্ক করতে Google দিয়ে লগইন করুন"), style = label(12, GColors.TextSecondary, FontWeight.Medium))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.weight(3f).height(46.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onEdit),
                contentAlignment = Alignment.Center,
            ) { BasicText(t("Edit details and photo", "তথ্য ও ছবি বদলান"), style = label(14, GColors.TextPrimary, FontWeight.Medium)) }
            // One quarter of the row: Sign out with a Google account, "Remove details" (local profile only) without one
            Box(
                Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFF6B5E)).clickable(onClick = onLogout),
                contentAlignment = Alignment.Center,
            ) {
                if (signedIn) {
                    BasicText(t("Sign out", "লগ আউট"), maxLines = 1, style = label(13, GColors.Ink, FontWeight.SemiBold))
                } else {
                    // Without a Google account: a small bin icon above a one-word label (the confirmation explains what is removed)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        SvgIcon(Icons.Trash, 16.dp, GColors.Ink, 2f)
                        BasicText(t("Remove", "মুছুন"), maxLines = 1, style = label(12, GColors.Ink, FontWeight.SemiBold))
                    }
                }
            }
        }
    }
}


/** Small dialog with one text field (used to rename a history line or a number label). Empty text removes the name. */
@Composable
internal fun TextPromptDialog(title: String, subtitle: String, initial: String, hint: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val noRipple = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    // The whole old name is selected when the box opens, so typing replaces it
    var field by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(initial, androidx.compose.ui.text.TextRange(0, initial.length))) }
    val text = field.text
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().imePadding().background(Color.Black.copy(alpha = 0.62f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss).mouseRoom(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(title, style = label(18, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(subtitle, maxLines = 2, style = label(15, GColors.Amber, FontWeight.SemiBold))
            androidx.compose.foundation.text.BasicTextField(
                value = field, onValueChange = { v -> field = if (v.text.length > com.lantechbd.onemate.data.NAME_MAX) v.copy(text = v.text.take(com.lantechbd.onemate.data.NAME_MAX)) else v }, singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onSave(field.text) }),
                textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontFamily = InterFamily),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(GColors.Amber),
                modifier = Modifier.focusRequester(focus).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(horizontal = 16.dp),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) BasicText(hint, style = label(15, GColors.TextSecondary))
                        inner()
                    }
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    BasicText(t("Cancel", "বাতিল"), style = label(14, GColors.TextPrimary, FontWeight.Medium))
                }
                Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(AccentFill).clickable { onSave(text) }, contentAlignment = Alignment.Center) {
                    BasicText(t("Save", "সেভ"), style = label(15, AccentInk, FontWeight.SemiBold))
                }
            }
        }
    }
}
