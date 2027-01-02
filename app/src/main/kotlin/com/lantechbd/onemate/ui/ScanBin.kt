package com.lantechbd.onemate.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.data.CodeStore
import com.lantechbd.onemate.data.ScanCode
import com.lantechbd.onemate.data.ScanItem
import com.lantechbd.onemate.data.ScanStore
import com.lantechbd.onemate.engine.ScanMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * v0.1.455 (approved samples E1 to E4): what can be done with a scan from a list: the three dots at the end of every line, choosing several
 * at once, and the bin where deleted scans and codes wait for thirty days with their pictures.
 */

/** One line of the lists: a scan, or a code of the other page. */
internal class Seen(val at: Long, val kind: Int, val item: ScanItem?, val code: ScanCode?) {
    /** Scans and codes have numbers of their own, so the letter tells them apart. */
    val key: String get() = if (item != null) "s${item.id}" else "c${code!!.id}"
    val locked: Boolean get() = item?.locked == true
}
internal fun seen(i: ScanItem) = Seen(i.at, i.kind, i, null)
internal fun seen(c: ScanCode) = Seen(c.at, ScanStore.CODE, null, c)
internal fun allSeen(): List<Seen> = (ScanStore.items.map { seen(it) } + CodeStore.scans.map { seen(it) }).sortedByDescending { it.at }

internal fun seenTitle(s: Seen, bn: Boolean): String = s.item?.let { i -> if (i.locked && i.name.isEmpty() && i.kind != ScanStore.CARD) (if (bn) "তালা দেওয়া স্ক্যান" else "Locked scan") else scanTitle(i, bn) } ?: CodeStore.title(s.code!!, bn)

/** Three dots one under the other. */
@Composable
internal fun Dots(onClick: () -> Unit) {
    val ink = Kc.soft
    Box(Modifier.offset(x = 7.dp).size(width = 32.dp, height = 40.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(width = 18.dp, height = 20.dp)) { val k = size.width / 18f; for (y in listOf(4f, 10f, 16f)) drawCircle(ink, 1.8f * k, Offset(9f * k, y * k)) }
    }
}

/** One line of the small menu: an icon and its word, no box. */
@Composable
private fun MenuLine(icon: List<String>, word: String, ink: Color = Kc.blue, text: Color = Kc.ink, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(41.dp).clickable(onClick = onClick).padding(horizontal = 17.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(15.dp)) {
        SvgIcon(icon, 20.dp, ink, 1.8f)
        Tx(word, 14.5, color = text, line = 20.0, lines = 1)
    }
}

/** The three dots of a line with their menu (E1). A locked scan asks for the lock before anything is changed, shared or deleted. */
@Composable
internal fun SeenDots(s: Seen, gate: PinGate) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(false) }
    fun free(run: () -> Unit) { open = false; if (s.locked) gate.require(hard = false, say = t("Unlock the scan", "স্ক্যানের তালা খুলুন")) { run() } else run() }
    Box {
        Dots { open = true }
        KSheet(open, { open = false }, width = 190.dp, pad = 0) {
            Column(Modifier.padding(vertical = 7.dp)) {
                MenuLine(Ki.edit, t("Change the name", "নাম বদলান")) { free { name = true } }
                MenuLine(Ki.share, t("Share", "শেয়ার করুন")) { free { shareSeen(context, scope, listOf(s)) } }
                s.item?.let { i ->
                    MenuLine(Ki.lock, if (i.locked) t("Take the lock off", "তালা খুলে দিন") else t("Lock it", "তালা দিন"), Kc.violet) {
                        open = false
                        gate.require(hard = false, say = if (i.locked) t("Unlock the scan", "স্ক্যানের তালা খুলুন") else t("Lock the scan", "স্ক্যানে তালা দিন")) { ScanStore.item(i.id)?.let { ScanStore.put(context, it.copy(locked = !i.locked)) } }
                    }
                }
                MenuLine(Ki.bin, t("Delete", "মুছুন"), Kc.red, Kc.red) { free { deleteSeen(context, listOf(s)) } }
            }
        }
    }
    if (name) KAskText(t("Name", "নাম"), s.item?.name ?: s.code?.name.orEmpty(), s.item?.let { scanTitle(it, calBn) } ?: CodeStore.title(s.code!!, calBn), onClose = { name = false }) { new ->
        s.item?.let { i -> ScanStore.item(i.id)?.let { ScanStore.put(context, it.copy(name = new)) } }
        s.code?.let { c -> CodeStore.scan(c.id)?.let { CodeStore.put(context, it.copy(name = new)) } }
    }
}

/** Deletes without asking: for some seconds a line brings it back at once, and for thirty days the bin does (E2). */
internal fun deleteSeen(context: Context, list: List<Seen>) {
    if (list.isEmpty()) return
    val scans = list.mapNotNullTo(HashSet()) { it.item?.id }
    val codes = list.mapNotNullTo(HashSet()) { it.code?.id }
    val bn = calBn
    val said = if (list.size == 1) seenTitle(list[0], bn).let { t("“$it” was deleted", "“$it” মুছে গেছে") } else if (bn) "${dg(list.size, true)}টি স্ক্যান মুছে গেছে" else "${list.size} scans were deleted"
    ScanStore.remove(context, scans)
    CodeStore.remove(context, codes)
    Undo.say(said) { ScanStore.bring(context, scans); CodeStore.bring(context, codes) }
}

/** What is shared of a scan that is text: its sums with their answers, the words, or the receipt line by line. */
private fun textOf(s: Seen, bn: Boolean): String {
    val i = s.item ?: return s.code?.raw.orEmpty()
    return when (i.kind) {
        ScanStore.SUM -> ScanMath.sums(i.text).joinToString("\n") { it.text + " = " + it.value.stripTrailingZeros().toPlainString() }.ifEmpty { i.text }
        ScanStore.RECEIPT -> buildString {
            append(scanTitle(i, bn))
            i["day"].toLongOrNull()?.let { append("\n" + CalText.dateOnly(java.time.LocalDate.ofEpochDay(it), bn)) }
            i["items"].split('\n').filter { it.isNotEmpty() }.forEach { l -> val c = com.lantechbd.onemate.engine.SavedCells(l); append("\n" + c.text(0) + ": " + c.text(1)) }
            if (i["total"].isNotEmpty()) append("\n" + (if (bn) "মোট: " else "Total: ") + i["total"])
        }
        else -> i.text
    }
}

/** Papers and cards go out as PDF files, everything else as text. */
internal fun shareSeen(context: Context, scope: CoroutineScope, list: List<Seen>) {
    val bn = calBn
    scope.launch {
        val files = list.filter { it.item != null && (it.kind == ScanStore.PAPER || it.kind == ScanStore.CARD) }
        val text = list.filter { it !in files }.joinToString("\n\n") { textOf(it, bn) }.trim()
        if (files.isEmpty()) { if (text.isNotEmpty()) shareText(context, text); return@launch }
        val made = withContext(Dispatchers.IO) { files.mapNotNull { s -> try { scanTitle(s.item!!, bn) to ScanStore.pdf(context, s.item) } catch (ex: Exception) { null } catch (ex: OutOfMemoryError) { null } } }
        if (made.isEmpty()) islamToast(context, t("Could not share the file.", "ফাইল শেয়ার করা যায়নি।"))
        else ExportKit.shareMany(context, made, ExportFormat.PDF, text)
    }
}

/** The round tick before a line while several are chosen (E3). */
@Composable
internal fun RoundTick(on: Boolean) {
    Box(Modifier.size(23.dp).clip(CircleShape).background(if (on) (if (WhiteLook.on) WhiteLook.BlueDeep else GColors.Amber) else RestFill), contentAlignment = Alignment.Center) { if (on) SvgIcon(listOf("M6 12.5l4 4 8-9"), 14.dp, if (WhiteLook.on) Color.White else GColors.Ink, 3f) }
}

/** The header while several are chosen: a cross, how many, and the word that chooses all. */
@Composable
internal fun ChosenHead(n: Int, all: Boolean, onEnd: () -> Unit, onAll: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        ToolArrowButton("M7 7l10 10M17 7L7 17", GColors.TextPrimary, Color.Transparent, true, onEnd)
        Tx(if (calBn) "${dg(n, true)}টি বেছেছেন" else "$n chosen", 19.0, 600, modifier = Modifier.weight(1f), line = 28.0, lines = 1)
        Tx(if (all) t("None", "একটিও না") else t("Choose all", "সব বাছুন"), 13.5, 600, Kc.blue, Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAll).padding(horizontal = 6.dp, vertical = 8.dp), line = 20.0, lines = 1)
    }
}

/** What is done with the chosen ones: three icons with their words on one white card. */
@Composable
internal fun ChosenBar(list: List<Seen>, gate: PinGate, onEnd: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun free(run: () -> Unit) { if (list.isEmpty()) islamToast(context, t("Choose something first.", "আগে কিছু বাছুন।")) else if (list.any { it.locked }) gate.require(hard = false, say = t("Some of them are locked", "কয়েকটিতে তালা দেওয়া আছে")) { run() } else run() }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp).kBox(22).padding(horizontal = 8.dp, vertical = 6.dp)) {
        @Composable
        fun act(icon: List<String>, word: String, ink: Color, onClick: () -> Unit) = Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            SvgIcon(icon, 22.dp, ink, 1.9f)
            Tx(word, 12.0, 500, ink, line = 17.0, lines = 1)
        }
        act(Ki.share, t("Share", "শেয়ার"), Kc.ink) { free { shareSeen(context, scope, list); onEnd() } }
        act(Ki.lock, t("Lock", "তালা দিন"), Kc.ink) {
            val scans = list.mapNotNull { it.item }.filter { !it.locked }
            if (scans.isEmpty()) islamToast(context, if (list.isEmpty()) t("Choose something first.", "আগে কিছু বাছুন।") else if (list.all { it.code != null }) t("Codes are locked together, in the settings of QR Scan.", "কোডের তালা একসাথে, QR স্ক্যানের সেটিংসে।") else t("They are locked already.", "এগুলোতে আগে থেকেই তালা দেওয়া।"))
            else gate.require(hard = false, say = t("Lock the scans", "স্ক্যানে তালা দিন")) { scans.forEach { i -> ScanStore.item(i.id)?.let { ScanStore.put(context, it.copy(locked = true)) } }; onEnd() }
        }
        act(Ki.bin, t("Delete", "মুছুন"), Kc.red) { free { deleteSeen(context, list); onEnd() } }
    }
}

/** Something that waits in the bin. */
private class Gone(val s: Seen, val gone: Long, val locked: Boolean)

/** The page "Deleted scans" (E4): each with the days it still has, the word that brings it back, and a long press that deletes it for good. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ScanBinPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val bn = calBn
    remember { ScanStore.ensure(context); CodeStore.ensure(context, UiSettings.qrStyle); true }
    BackHandler(onBack = onBack)
    val gate = rememberPinGate()
    var ask by remember { mutableStateOf<List<Gone>?>(null) }
    // The list of codes has one lock for all of them
    val list = (ScanStore.bin.map { Gone(seen(it.item), it.gone, it.item.locked) } + CodeStore.bin.map { Gone(seen(it.code), it.gone, CodeStore.set.lock) }).sortedByDescending { it.gone }
    fun free(l: List<Gone>, run: () -> Unit) { if (l.any { it.locked }) gate.require(hard = false, say = t("Unlock the scan", "স্ক্যানের তালা খুলুন")) { run() } else run() }
    fun back(l: List<Gone>) { ScanStore.bring(context, l.mapNotNullTo(HashSet()) { it.s.item?.id }); CodeStore.bring(context, l.mapNotNullTo(HashSet()) { it.s.code?.id }); islamToast(context, t("It is back in the list", "আবার তালিকায় এসেছে")) }
    fun wipe(l: List<Gone>) { ScanStore.wipe(context, l.mapNotNullTo(HashSet()) { it.s.item?.id }); CodeStore.wipe(context, l.mapNotNullTo(HashSet()) { it.s.code?.id }) }
    KPage(
        t("Deleted scans", "মুছে ফেলা স্ক্যান"), onBack,
        // As in the sample: only the way back, the name and the word that empties the bin
        header = {
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                ToolArrowButton("M15 6l-6 6 6 6", GColors.TextPrimary, Color.Transparent, true, onBack)
                Tx(t("Deleted scans", "মুছে ফেলা স্ক্যান"), 19.0, 600, modifier = Modifier.weight(1f), line = 28.0, lines = 1)
                if (list.isNotEmpty()) Tx(t("Delete all", "সব মুছুন"), 13.5, 600, Kc.red, Modifier.clip(RoundedCornerShape(8.dp)).clickable { free(list) { ask = list } }.padding(horizontal = 6.dp, vertical = 8.dp), line = 20.0, lines = 1)
            }
        },
    ) {
        KCard(h = 15.0, v = 12.0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SvgIcon(Ki.clock, 22.dp, Kc.blue, 1.9f)
                Tx(t("They stay here for 30 days and then go away by themselves.", "৩০ দিন এখানে থাকবে, তারপর নিজে থেকেই মুছে যাবে।"), 12.5, 500, Kc.soft, Modifier.weight(1f), line = 19.0)
            }
        }
        if (list.isEmpty()) { KNote(t("Nothing is here", "এখানে কিছু নেই"), Ki.bin, Kc.muted, top = 40.0); return@KPage }
        KCard(h = 14.0, v = 3.0) {
            list.forEachIndexed { n, g ->
                val i = g.s.item
                val days = ScanStore.daysLeft(g.gone)
                val left = if (bn) "আর ${dg(days, true)} দিন" else if (days == 1) "1 day left" else "$days days left"
                Box(Modifier.fillMaxWidth().combinedClickable(onLongClick = { free(listOf(g)) { ask = listOf(g) } }, onClick = { islamToast(context, t("Bring it back to open it.", "খুলতে হলে আগে ফিরিয়ে আনুন।")) })) {
                    KRow(
                        if (g.locked && i == null) t("Locked code", "তালা দেওয়া কোড") else seenTitle(g.s, bn), if (g.locked) t("Locked", "তালা দেওয়া") + " · " + left else if (bn) "$left আছে" else left,
                        lead = { if (g.locked) JobTile(g.s.kind, true) else if (i?.kind == ScanStore.PAPER) PageThumb(i.pages.firstOrNull(), i.colour, (i.id % 3).toInt(), 44.dp, 54.dp) else JobTile(g.s.kind) }, line = n > 0, pad = 9.0, weight = 600,
                        right = { Box(Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(Kc.blueBg).clickable { free(listOf(g)) { back(listOf(g)) } }.padding(horizontal = 13.dp), contentAlignment = Alignment.Center) { Tx(t("Bring back", "ফিরিয়ে আনুন"), 12.5, 600, Kc.blueInk, lines = 1) } },
                    )
                }
            }
        }
        Tx(t("Hold one to delete it for good", "চেপে ধরলে একটা একটা করে চিরতরে মোছা যাবে"), 12.0, 500, Kc.muted, Modifier.fillMaxWidth().padding(top = 1.dp), line = 18.0, align = TextAlign.Center)
    }
    PinGateDialogs(gate)
    ask?.let { l ->
        KAsk(
            if (l.size == 1) t("Delete it for good?", "চিরতরে মুছবেন?") else if (bn) "${dg(l.size, true)}টি চিরতরে মুছবেন?" else "Delete ${l.size} for good?",
            t("It cannot be brought back after this.", "এরপর আর ফেরানো যাবে না।"), t("Delete", "মুছুন"), true, { ask = null },
        ) { wipe(l) }
    }
}
