package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.ExportIndex

/**
 * Account > Saved results: everything made or exported from the tools, newest first, with when it was made and what was
 * done with it. A tap opens an item so it can be exported again in any format.
 */
@Composable
internal fun SavedResultsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(ExportStore.list(context)) }
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<String?>(null) }
    var format by remember { mutableStateOf(ExportFormat.PNG) }
    BackHandler { onBack() }
    val shown = ExportIndex.filter(items, query)
    val dateFormat = remember { java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.getDefault()) }

    Column(
        Modifier.fillMaxSize().background(GColors.Background).pointerInput(Unit) { /* the page covers what is below */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(t("Saved results", "সংরক্ষিত ফলাফল"), onBack, toolHelp("saved"), onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
        CatalogSearch(query, { query = it }, Modifier.fillMaxWidth(), t("Search by name, format or what was done", "নাম, ফরম্যাট বা কী করা হয়েছিল দিয়ে খুঁজুন"))
        if (shown.isEmpty()) {
            BasicText(
                if (items.isEmpty()) t("Nothing yet. Open a result picture in any tool (drag up from the bottom) and export, share or copy it; it is listed here.", "এখনও কিছু নেই। যেকোনো টুলে ফলাফলের ছবি (নিচ থেকে ওপরে টেনে) খুলে এক্সপোর্ট, শেয়ার বা কপি করলে এখানে জমা হবে।")
                else t("No match.", "মেলেনি।"),
                style = label(14, GColors.TextSecondary),
            )
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shown.forEach { item ->
                val isOpen = open == item.id
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).clickable { open = if (isOpen) null else item.id }.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BasicText(item.title, style = label(16, GColors.TextPrimary, FontWeight.SemiBold))
                    BasicText(dateFormat.format(java.util.Date(item.time)) + "  ·  " + item.kind + "  ·  " + item.how, style = label(12, GColors.TextSecondary))
                    if (isOpen) {
                        Row(Modifier.fillMaxWidth().wheelArea(sideways = true).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExportFormat.values().forEach { f -> RefChip(f.label, format == f) { format = f } }
                        }
                        val parts = remember(item.id) { ExportStore.load(context, item.id) }
                        if (parts == null) {
                            BasicText(t("The saved picture is gone.", "সংরক্ষিত ছবিটি আর নেই।"), style = label(13, GColors.TextSecondary))
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RefButton(t("Export", "এক্সপোর্ট"), {
                                    val ok = ExportKit.saveToDownloads(context, item.title, format, ExportKit.bytes(format, parts.first, parts.second, parts.third))
                                    if (ok) Toast.makeText(context, t("Saved in Downloads/OneMate", "Downloads/OneMate-এ রাখা হয়েছে"), Toast.LENGTH_SHORT).show()
                                }, modifier = Modifier.weight(1f))
                                RefButton(t("Share", "শেয়ার"), { ExportKit.share(context, item.title, format, ExportKit.bytes(format, parts.first, parts.second, parts.third)) }, modifier = Modifier.weight(1f), filled = false)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RefButton(t("Copy text", "লেখা কপি"), {
                                    ExportKit.copyText(context, parts.third)
                                    ExportKit.saidCopied(context)
                                }, modifier = Modifier.weight(1f), filled = false)
                                RefButton(t("Delete", "ডিলিট"), {
                                    ExportStore.delete(context, item.id)
                                    items = ExportStore.list(context)
                                    open = null
                                }, modifier = Modifier.weight(1f), filled = false)
                            }
                        }
                    }
                }
            }
        }
    }
}
