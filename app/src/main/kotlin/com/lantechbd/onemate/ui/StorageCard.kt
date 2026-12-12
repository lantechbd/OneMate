package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.AccountViewModel
import com.lantechbd.onemate.data.Profile
import com.lantechbd.onemate.data.StorageMath

// v0.1.232: the "Cloud storage" card of the Account page, under the details card of a signed-in user. It shows how much
// room the saved records take (in bytes, KB and MB, counted by the app) and lets the history or the khata be deleted for good.

/** What the person asked to delete: [STORAGE_HISTORY] or [STORAGE_KHATA]. */
internal const val STORAGE_HISTORY = 1
internal const val STORAGE_KHATA = 2

@Composable
internal fun StorageCard(vm: AccountViewModel, profile: Profile, hasPin: Boolean, onAskDelete: (Int) -> Unit) {
    val use by vm.storage.collectAsState()
    val settingsBytes = StorageMath.map(UiSettings.toMap())
    val profileBytes = 60L + StorageMath.text(profile.name) + StorageMath.text(profile.phone) + StorageMath.text(profile.email) +
        StorageMath.text(profile.photo) + if (hasPin) 150L else 0L
    val total = use.historyBytes + use.khataBytes + settingsBytes + profileBytes
    val amber = GColors.Amber
    val blue = Color(0xFF6FB7FF)
    val violet = Color(0xFFB58CFF)
    val grey = GColors.TextSecondary.copy(alpha = 0.6f)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(t("CLOUD STORAGE USED", "ক্লাউডে ব্যবহৃত জায়গা"), style = label(11, GColors.TextSecondary, FontWeight.Bold))
        BasicText(StorageMath.words(total), style = label(30, GColors.TextPrimary, FontWeight.SemiBold))
        BasicText(StorageMath.allUnits(total), style = label(12, GColors.TextSecondary, FontWeight.Medium))
        // One bar, a part for each kind of record
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp).height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            val all = total.coerceAtLeast(1L).toFloat()
            for ((bytes, color) in listOf(use.historyBytes to amber, use.khataBytes to blue, settingsBytes to violet, profileBytes to grey)) {
                // A very small part still gets a sliver, so its colour can be seen
                Box(Modifier.weight((bytes / all).coerceAtLeast(0.02f)).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(color))
            }
        }
        StorageRow(amber, t("History", "হিস্টোরি"), t("${use.historyLines} lines", "${use.historyLines} লাইন"), use.historyBytes, if (use.historyLines > 0) ({ onAskDelete(STORAGE_HISTORY) }) else null)
        StorageRow(
            blue, t("Khata", "খাতা"),
            t("${use.customers} customers · ${use.khataEntries} entries", "${use.customers} গ্রাহক · ${use.khataEntries} এন্ট্রি"),
            use.khataBytes, if (use.customers > 0) ({ onAskDelete(STORAGE_KHATA) }) else null,
        )
        StorageRow(violet, t("Settings", "সেটিংস"), t("Themes, keys, options", "থিম, বাটন, অপশন"), settingsBytes, null)
        StorageRow(grey, t("Details, photo and PIN", "তথ্য, ছবি ও পিন"), t("Name, phone, photo, PIN check", "নাম, ফোন, ছবি, পিন"), profileBytes, null)
        BasicText(
            t("Sizes are counted by the app and are approximate.", "মাপ অ্যাপ নিজে গুনে দেখায়, তাই আনুমানিক।"),
            modifier = Modifier.padding(top = 4.dp), style = label(11, GColors.TextSecondary),
        )
    }
}

/** One kind of record: a colour dot, its name and count, its size, and "Delete" when it can be deleted here. */
@Composable
private fun StorageRow(dot: Color, name: String, detail: String, bytes: Long, onDelete: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().height(50.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            BasicText(name, maxLines = 1, style = label(15, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(detail, maxLines = 1, style = label(12, GColors.TextSecondary))
        }
        BasicText(StorageMath.words(bytes), maxLines = 1, style = label(14, GColors.TextPrimary, FontWeight.SemiBold))
        if (onDelete != null) {
            Box(
                Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDelete).padding(horizontal = 13.dp),
                contentAlignment = Alignment.Center,
            ) { BasicText(t("Delete", "ডিলিট"), maxLines = 1, style = label(13, Color(0xFFFF8A7A), FontWeight.SemiBold)) }
        }
    }
}
