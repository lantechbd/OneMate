package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
    val all by vm.items.collectAsState()
    var filter by remember { mutableStateOf(initialFilter) }
    var forever by remember { mutableStateOf<List<TrashItem>?>(null) }
    // A customer or an account is restored only after the picture code is typed (as many times as the user likes)
    var restoreAsk by remember { mutableStateOf<TrashItem?>(null) }
    val gate = rememberPinGate()
    LaunchedEffect(Unit) { vm.purgeExpired() }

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
    val tabs = listOf(
        t("All", "সব") to all.size,
        t("Calculations", "হিসাব") to all.count { it.kind == TrashKind.CALC },
        t("Khata", "খাতা") to all.count { it.kind == TrashKind.CUSTOMER || it.kind == TrashKind.ENTRY || it.kind == TrashKind.PHOTO },
        t("Account", "অ্যাকাউন্ট") to all.count { it.kind == TrashKind.ACCOUNT },
    )

    Page(
        title = t("Recycle Bin", "রিসাইকেল বিন"), onBack = onBack,
        action = {
            if (shown.isNotEmpty()) BasicText(
                t("Empty", "খালি করুন"),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { forever = shown }.padding(10.dp),
                style = label(14, DangerRed, FontWeight.SemiBold),
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BasicText(
                t("Deleted items stay here for ${TrashRepository.KEEP_DAYS} days. After that the oldest ones are removed for good.", "মুছে ফেলা জিনিস এখানে ${TrashRepository.KEEP_DAYS} দিন থাকে। তারপর সবচেয়ে পুরনোগুলো স্থায়ীভাবে মুছে যায়।"),
                style = label(13, GColors.TabText),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { i, (name, count) ->
                    val on = filter == i
                    Box(
                        Modifier.clip(RoundedCornerShape(18.dp)).background(if (on) GColors.Amber else GColors.Surface)
                            .clickable { filter = i }.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) { BasicText("$name · $count", maxLines = 1, style = label(12, if (on) GColors.Ink else GColors.TextPrimary, FontWeight.SemiBold)) }
                }
            }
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
                            onRestore = {
                                if (item.kind == TrashKind.CUSTOMER || item.kind == TrashKind.ACCOUNT) restoreAsk = item
                                else doRestore(item)
                            },
                            onForever = { forever = listOf(item) },
                        )
                    }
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
            onConfirm = { gate.require(hard = true) { vm.purge(list); forever = null } },
            onDismiss = { forever = null },
        )
    }
    restoreAsk?.let { item ->
        CaptchaDialog(
            title = if (item.kind == TrashKind.ACCOUNT) t("Restore this account?", "এই অ্যাকাউন্ট ফিরিয়ে আনবেন?") else t("Restore this customer?", "এই কাস্টমার ফিরিয়ে আনবেন?"),
            message = t("Type the picture code to restore it. You can delete and restore as many times as you like, and the code is asked every time.", "ফিরিয়ে আনতে ছবির কোডটি লিখুন। যতবার ইচ্ছা মুছতে ও ফিরিয়ে আনতে পারবেন, প্রতিবারই কোড লিখতে হবে।"),
            confirmLabel = t("Restore", "ফিরিয়ে আনুন"),
            onConfirm = { restoreAsk = null; doRestore(item) },
            onDismiss = { restoreAsk = null },
        )
    }
    PinGateDialogs(gate)
}

@Composable
private fun BinRow(item: TrashItem, onRestore: () -> Unit, onForever: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val daysLeft = ((item.deletedAt + TrashRepository.KEEP_DAYS * TrashRepository.DAY_MS - System.currentTimeMillis()) / TrashRepository.DAY_MS).toInt().coerceAtLeast(0)
    val kindText = when (item.kind) {
        TrashKind.CALC -> t("Calculation", "হিসাব")
        TrashKind.CUSTOMER -> t("Customer", "কাস্টমার")
        TrashKind.ENTRY -> t("Khata entry", "খাতার লেনদেন")
        TrashKind.PHOTO -> t("Photo", "ছবি")
        TrashKind.ACCOUNT -> t("Account", "অ্যাকাউন্ট")
    }
    Column(Modifier.fillMaxWidth().clip(shape).background(GColors.Surface).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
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
                Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(12.dp)).background(GColors.Amber).clickable(onClick = onRestore),
                contentAlignment = Alignment.Center,
            ) { BasicText(t("Restore", "ফিরিয়ে আনুন"), style = label(14, GColors.Ink, FontWeight.SemiBold)) }
            Box(
                Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, DangerRed, RoundedCornerShape(12.dp)).clickable(onClick = onForever),
                contentAlignment = Alignment.Center,
            ) { BasicText(t("Delete forever", "স্থায়ীভাবে মুছুন"), style = label(14, DangerRed, FontWeight.SemiBold)) }
        }
    }
}
