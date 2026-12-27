package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.Note
import com.lantechbd.onemate.engine.NotebookStore
import java.text.DateFormat
import java.util.Date

private const val NOTEBOOK_FILE = "onemate_notebook"

private fun loadNotes(context: android.content.Context): List<Note> {
    val text = try { context.getSharedPreferences(NOTEBOOK_FILE, android.content.Context.MODE_PRIVATE).getString("notes", "") } catch (e: Exception) { "" } ?: ""
    return NotebookStore.decode(text)
}

private fun saveNotes(context: android.content.Context, notes: List<Note>) {
    try { context.getSharedPreferences(NOTEBOOK_FILE, android.content.Context.MODE_PRIVATE).edit().putString("notes", NotebookStore.encode(notes)).apply() } catch (e: Exception) { /* storage problem: the notes stay in this visit */ }
}

/**
 * The Notebook: short notes kept on the phone. [insertText] is the calculation now on the calculator (it can be added
 * to a note with one tap); [onBack] closes the tool.
 */
@Composable
internal fun NotebookScreen(insertText: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val notes = remember { mutableStateListOf<Note>().apply { addAll(loadNotes(context)) } }
    var query by remember { mutableStateOf("") }
    // The note being written: its number (0 = a new one), title and text; null shows the list
    var editing by remember { mutableStateOf<Long?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    fun startEdit(n: Note?) {
        editing = n?.id ?: 0L
        title = n?.title.orEmpty()
        body = n?.body.orEmpty()
        confirmDelete = false
    }

    /** Keeps the written note (an empty one is dropped) and goes back to the list. */
    fun finish() {
        val id = editing ?: return
        val realId = if (id == 0L) System.currentTimeMillis() else id
        notes.removeAll { it.id == realId }
        if (title.isNotBlank() || body.isNotBlank()) notes.add(Note(realId, title.trim(), body, System.currentTimeMillis()))
        saveNotes(context, notes.toList())
        editing = null
    }

    fun delete() {
        val id = editing ?: return
        notes.removeAll { it.id == id }
        saveNotes(context, notes.toList())
        editing = null
    }

    BackHandler(enabled = editing != null) { finish() }
    // v0.1.263: the page exports like every standard page
    val page = rememberChromePage()
    ChromePageHost(page, t("Notebook", "নোটবুক"), header = { onExport -> ToolHeader(t("Notebook", "নোটবুক"), { if (editing != null) finish() else onBack() }, toolHelp("notebook"), onExport = onExport, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on) }) {
        if (editing == null) {
            // v0.1.437 (sample NOTES-NEW): a white round search box and a soft blue New note button with a plus
            CatalogSearch(query, { query = it.take(40) }, Modifier.fillMaxWidth(), t("Search the notes", "নোটে খুঁজুন"), lightPill = WhiteLook.on)
            if (WhiteLook.on) {
                Row(
                    Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(WhiteLook.EqSoft).clickable { startEdit(null) },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                ) {
                    SvgIcon(listOf("M12 5v14", "M5 12h14"), 18.dp, WhiteLook.BlueDeep, 1.6f)
                    Spacer(Modifier.width(8.dp))
                    BasicText(t("New note", "নতুন নোট"), style = label(15, WhiteLook.BlueDeep, FontWeight.SemiBold))
                }
            } else RefButton(t("New note", "নতুন নোট"), { startEdit(null) })
            val shown = NotebookStore.visible(notes, query)
            Column(Modifier.weight(1f).fillMaxWidth().chromeScroll(page), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (shown.isEmpty() && notes.isEmpty() && WhiteLook.on) {
                    // v0.1.437: an empty notebook shows a blue page icon with a short hint
                    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SvgIcon(listOf("M7 3h7l5 5v13H7z", "M14 3v5h5", "M10 13h6", "M10 17h4"), 44.dp, WhiteLook.BlueDeep, 1.4f)
                        BasicText(t("No notes yet.", "এখনো কোনো নোট নেই।"), style = label(15, GColors.TextSecondary))
                        BasicText(t("Tap New note to write your first one", "প্রথম নোট লিখতে New note-এ চাপুন"), style = label(13, Color(0xFF9AA0A8)))
                    }
                } else if (shown.isEmpty()) BasicText(if (notes.isEmpty()) t("No notes yet.", "এখনো কোনো নোট নেই।") else t("Nothing found", "কিছু পাওয়া যায়নি"), modifier = Modifier.padding(8.dp), style = label(14, GColors.TextSecondary))
                shown.forEach { n ->
                    Column(
                        Modifier.fillMaxWidth().then(if (WhiteLook.on) Modifier.whiteSoft(RoundedCornerShape(14.dp)) else Modifier).clip(RoundedCornerShape(14.dp)).background(if (WhiteLook.on) Color.White else GColors.Surface).clickable { startEdit(n) }.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        BasicText(n.title.ifBlank { n.body.lineSequence().firstOrNull().orEmpty() }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = label(16, GColors.TextPrimary, FontWeight.SemiBold))
                        if (n.title.isNotBlank() && n.body.isNotBlank()) BasicText(n.body, maxLines = 2, overflow = TextOverflow.Ellipsis, style = label(13, GColors.TextSecondary))
                        BasicText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(n.time)), style = label(11, GColors.TextSecondary))
                    }
                }
            }
        } else {
            RefField(title, { title = it.take(80) }, t("Title", "শিরোনাম"))
            RefField(body, { body = it.take(20000) }, t("Write here…", "এখানে লিখুন…"), modifier = Modifier.weight(1f), singleLine = false, tall = true)
            if (insertText.isNotBlank()) {
                RefButton(t("Add the calculation: ", "হিসাবটি যোগ করুন: ") + insertText, { body = if (body.isEmpty()) insertText else body.trimEnd() + "\n" + insertText }, filled = false)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RefButton(if (confirmDelete) t("Tap again to delete", "মুছতে আবার ট্যাপ করুন") else t("Delete", "মুছুন"), { if (confirmDelete) delete() else confirmDelete = true }, Modifier.weight(1f), filled = false)
                RefButton(t("Done", "সম্পন্ন"), { finish() }, Modifier.weight(1f))
            }
        }
    }
}
