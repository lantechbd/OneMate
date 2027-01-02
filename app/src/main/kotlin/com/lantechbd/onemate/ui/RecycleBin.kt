package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lantechbd.onemate.data.TrashItem
import com.lantechbd.onemate.data.TrashKind
import com.lantechbd.onemate.data.TrashRepository
import com.lantechbd.onemate.data.TrashViewModel

private val DangerRed = Color(0xFFFF6B5E)

/**
 * The Recycle Bin: everything that was deleted waits here for 90 days. Restore puts it back exactly where it was;
 * "Delete forever" (PIN needed) removes it for good. Tabs filter by kind; [initialFilter] picks the first tab
 * (0 = all, 1 = calculations, 2 = khata, 3 = accounts).
 */
@Composable
fun RecycleBinScreen(onBack: () -> Unit, initialFilter: Int = 0, vm: TrashViewModel = viewModel()) {
    val context = LocalContext.current
    // v0.1.455 (sample E4): deleted scans and codes wait in a page of their own; it opens from here too
    var scans by remember { mutableStateOf(false) }
    remember { com.lantechbd.onemate.data.ScanStore.ensure(context); com.lantechbd.onemate.data.CodeStore.ensure(context, UiSettings.qrStyle); true }
    if (scans) {
        Box(Modifier.fillMaxSize().background(GColors.Background).windowInsetsPadding(WindowInsets.navigationBars)) { ScanBinPage { scans = false } }
        return
    }
    val all by vm.items.collectAsState()
    var filter by remember { mutableStateOf(initialFilter) }
    var forever by remember { mutableStateOf<List<TrashItem>?>(null) }
    // A customer or an account is restored only after the picture code is typed (as many times as the user likes)
    var restoreAsk by remember { mutableStateOf<List<TrashItem>?>(null) }
    // Select mode: tick items, then restore or delete them together (v0.1.329). Keys are kind + id.
    var selecting by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    val gate = rememberPinGate()
    LaunchedEffect(Unit) { vm.purgeExpired() }
    // Leave select mode when the list becomes empty
    LaunchedEffect(all.isEmpty()) { if (all.isEmpty()) { selecting = false; picked = emptySet() } }

    fun doRestore(item: TrashItem) {
        vm.restore(item)
        Toast.makeText(
            context,
            if (item.kind == TrashKind.ACCOUNT) t("Restored. Sign in with the same Google account to sync it again.", "ফিরিয়ে আনা হয়েছে। আবার সিঙ্ক করতে একই Google অ্যাকাউন্টে লগইন করুন।")
            else t("Restored", "ফিরিয়ে আনা হয়েছে"),
            Toast.LENGTH_SHORT,
        ).show()
    }

    val shown = all.filter {
        when (filter) {
            1 -> it.kind == TrashKind.CALC
            2 -> it.kind == TrashKind.CUSTOMER || it.kind == TrashKind.ENTRY || it.kind == TrashKind.PHOTO
            3 -> it.kind == TrashKind.ACCOUNT
            else -> true
        }
    }
    fun keyOf(i: TrashItem) = i.kind.name + i.id
    // Only the items of the open tab are acted on, even if another tab still holds ticks
    val pickedShown = shown.filter { keyOf(it) in picked }
    fun doRestoreMany(list: List<TrashItem>) {
        list.forEach { vm.restore(it) }
        picked = picked - list.map { keyOf(it) }.toSet()
        Toast.makeText(context, t("Restored ${list.size} items", "${list.size}টি ফিরিয়ে আনা হয়েছে"), Toast.LENGTH_SHORT).show()
    }
    val tabs = listOf(
        t("All", "সব") to all.size,
        t("Calculations", "হিসাব") to all.count { it.kind == TrashKind.CALC },
        t("Khata", "খাতা") to all.count { it.kind == TrashKind.CUSTOMER || it.kind == TrashKind.ENTRY || it.kind == TrashKind.PHOTO },
        t("Account", "অ্যাকাউন্ট") to all.count { it.kind == TrashKind.ACCOUNT },
    )

    Page(
        title = t("Recycle Bin", "রিসাইকেল বিন"), onBack = onBack,
        action = {
            if (shown.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    if (selecting) t("Done", "শেষ") else t("Select", "বাছুন"),
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(GColors.Surface)
                        .clickable { selecting = !selecting; picked = emptySet() }.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = label(14, GColors.Amber, FontWeight.SemiBold),
                )
                if (!selecting) BasicText(
                    t("Empty", "খালি করুন"),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { forever = shown }.padding(10.dp),
                    style = label(14, DangerRed, FontWeight.SemiBold),
                )
            }
        },
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BasicText(
                t("Deleted items stay here for ${TrashRepository.KEEP_DAYS} days. After that the oldest ones are removed for good.", "মুছে ফেলা জিনিস এখানে ${TrashRepository.KEEP_DAYS} দিন থাকে। তারপর সবচেয়ে পুরনোগুলো স্থায়ীভাবে মুছে যায়।"),
                style = label(13, GColors.TabText),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { i, (name, count) ->
                    val on = filter == i
                    Box(
                        Modifier.clip(RoundedCornerShape(18.dp)).background(if (on) AccentFill else GColors.Surface)
                            .clickable { filter = i }.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) { BasicText("$name · $count", maxLines = 1, style = label(12, if (on) AccentInk else GColors.TextPrimary, FontWeight.SemiBold)) }
                }
                Box(Modifier.clip(RoundedCornerShape(18.dp)).background(GColors.Surface).clickable { scans = true }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    BasicText(t("Scans", "স্ক্যান") + " · " + (com.lantechbd.onemate.data.ScanStore.bin.size + com.lantechbd.onemate.data.CodeStore.bin.size), maxLines = 1, style = label(12, GColors.TextPrimary, FontWeight.SemiBold))
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
            if (shown.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BasicText(t("The Recycle Bin is empty.", "রিসাইকেল বিন খালি।"), style = label(15), modifier = Modifier.padding(32.dp))
                }
            } else {
                PullToRefresh(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
                    items(shown, key = { it.kind.name + it.id }) { item ->
                        BinRow(
                            item,
                            selecting = selecting, on = keyOf(item) in picked,
                            onToggle = { val k = keyOf(item); picked = if (k in picked) picked - k else picked + k },
                            onRestore = {
                                if (item.kind == TrashKind.CUSTOMER || item.kind == TrashKind.ACCOUNT) restoreAsk = listOf(item)
                                else doRestore(item)
                            },
                            onForever = { forever = listOf(item) },
                        )
                    }
                }
                }
            }
            }
            if (selecting && shown.isNotEmpty()) {
                val allOn = pickedShown.size == shown.size
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(GColors.Surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                            picked = if (allOn) picked - shown.map { keyOf(it) }.toSet() else picked + shown.map { keyOf(it) }.toSet()
                        }.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            if (allOn) t("Clear all in this list", "এই তালিকার সব বাদ দিন") else t("Select all in this list", "এই তালিকার সব বাছুন"),
                            modifier = Modifier.weight(1f), style = label(14, GColors.TextPrimary, FontWeight.SemiBold),
                        )
                        BasicText(t("${pickedShown.size} of ${shown.size}", "${shown.size}-এর মধ্যে ${pickedShown.size}"), style = label(13, GColors.Amber, FontWeight.Bold))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val ready = pickedShown.isNotEmpty()
                        Box(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(if (ready) AccentFill else GColors.Background)
                                .clickable(enabled = ready) {
                                    if (pickedShown.any { it.kind == TrashKind.CUSTOMER || it.kind == TrashKind.ACCOUNT }) restoreAsk = pickedShown
                                    else doRestoreMany(pickedShown)
                                },
                            contentAlignment = Alignment.Center,
                        ) { BasicText(t("Restore (${pickedShown.size})", "ফিরিয়ে আনুন (${pickedShown.size})"), style = label(14, if (ready) AccentInk else GColors.TextSecondary, FontWeight.Bold)) }
                        Box(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(if (ready) Color(0xFF3A1D1B) else GColors.Background)
                                .clickable(enabled = ready) { forever = pickedShown },
                            contentAlignment = Alignment.Center,
                        ) { BasicText(t("Delete forever (${pickedShown.size})", "স্থায়ীভাবে মুছুন (${pickedShown.size})"), style = label(14, if (ready) DangerRed else GColors.TextSecondary, FontWeight.Bold)) }
                    }
                }
            }
        }
    }

    forever?.let { list ->
        ConfirmDialog(
            title = if (list.size == 1) t("Delete forever?", "স্থায়ীভাবে মুছবেন?") else t("Delete ${list.size} items forever?", "${list.size}টি জিনিস স্থায়ীভাবে মুছবেন?"),
            message = t("This cannot be undone. Your app PIN is needed.", "এটি আর ফেরানো যাবে না। অ্যাপ পিন লাগবে।"),
            confirmLabel = t("Delete forever", "স্থায়ীভাবে মুছুন"), danger = true,
            onConfirm = { gate.require(hard = true) { vm.purge(list); picked = picked - list.map { keyOf(it) }.toSet(); forever = null } },
            onDismiss = { forever = null },
        )
    }
    restoreAsk?.let { list ->
        val item = list.first()
        CaptchaDialog(
            title = if (list.size > 1) t("Restore ${list.size} items?", "${list.size}টি জিনিস ফিরিয়ে আনবেন?")
            else if (item.kind == TrashKind.ACCOUNT) t("Restore this account?", "এই অ্যাকাউন্ট ফিরিয়ে আনবেন?") else t("Restore this customer?", "এই কাস্টমার ফিরিয়ে আনবেন?"),
            message = t("Type the picture code to restore it. You can delete and restore as many times as you like, and the code is asked every time.", "ফিরিয়ে আনতে ছবির কোডটি লিখুন। যতবার ইচ্ছা মুছতে ও ফিরিয়ে আনতে পারবেন, প্রতিবারই কোড লিখতে হবে।"),
            confirmLabel = t("Restore", "ফিরিয়ে আনুন"),
            onConfirm = { restoreAsk = null; if (list.size == 1) doRestore(item) else doRestoreMany(list) },
            onDismiss = { restoreAsk = null },
        )
    }
    PinGateDialogs(gate)
}

@Composable
private fun BinRow(item: TrashItem, selecting: Boolean, on: Boolean, onToggle: () -> Unit, onRestore: () -> Unit, onForever: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val daysLeft = ((item.deletedAt + TrashRepository.KEEP_DAYS * TrashRepository.DAY_MS - System.currentTimeMillis()) / TrashRepository.DAY_MS).toInt().coerceAtLeast(0)
    val kindText = when (item.kind) {
        TrashKind.CALC -> t("Calculation", "হিসাব")
        TrashKind.CUSTOMER -> t("Customer", "কাস্টমার")
        TrashKind.ENTRY -> t("Khata entry", "খাতার লেনদেন")
        TrashKind.PHOTO -> t("Photo", "ছবি")
        TrashKind.ACCOUNT -> t("Account", "অ্যাকাউন্ট")
    }
    Column(
        Modifier.fillMaxWidth().clip(shape).background(if (on) Color(0xFF2A2418) else GColors.Surface)
            .clickable(enabled = selecting, onClick = onToggle).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selecting) {
                // Round tick: amber with a check when picked, grey when not
                Box(Modifier.padding(end = 10.dp).size(24.dp).clip(CircleShape).background(if (on) GColors.Amber else GColors.Background), contentAlignment = Alignment.Center) {
                    if (on) SvgIcon(listOf("M5 12l4 4 10-10"), 16.dp, GColors.Ink, 2.6f)
                }
            }
            BasicText(item.title, maxLines = 1, modifier = Modifier.weight(1f), style = label(16, GColors.TextPrimary, FontWeight.SemiBold))
            if (item.kind != TrashKind.ACCOUNT) BasicText(
                if (daysLeft <= 0) t("Today", "আজ") else t("$daysLeft days left", "আর $daysLeft দিন"),
                style = label(12, if (daysLeft <= 7) DangerRed else GColors.TextSecondary, FontWeight.Medium),
            )
        }
        BasicText(kindText, style = label(12, GColors.Amber, FontWeight.SemiBold))
        if (item.detail.isNotBlank()) BasicText(item.detail, maxLines = 2, style = label(13, GColors.TabText))
        val context = androidx.compose.ui.platform.LocalContext.current
        if (item.kind == TrashKind.ACCOUNT) {
            BasicText(
                t("This copy is only on this phone (it was removed from our servers). It is lost if you uninstall the app or clear its data. Restore is free.", "এই কপি শুধু এই ফোনে আছে (আমাদের সার্ভার থেকে মুছে গেছে)। অ্যাপ আনইনস্টল বা ডেটা মুছলে এটা হারিয়ে যাবে। রেস্টোর ফ্রি।"),
                style = label(12, GColors.TextSecondary),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
            Box(
                Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(12.dp)).background(AccentFill).clickable(onClick = onRestore),
                contentAlignment = Alignment.Center,
            ) { BasicText(t("Restore", "ফিরিয়ে আনুন"), style = label(14, AccentInk, FontWeight.SemiBold)) }
            Box(
                Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(12.dp)).background(Kc.redBg).clickable(onClick = onForever),
                contentAlignment = Alignment.Center,
            ) { BasicText(t("Delete forever", "স্থায়ীভাবে মুছুন"), style = label(14, DangerRed, FontWeight.SemiBold)) }
        }
    }
}
