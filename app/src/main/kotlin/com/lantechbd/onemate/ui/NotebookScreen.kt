package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
    Column(
        Modifier.fillMaxSize().background(GColors.Background).pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(t("Notebook", "নোটবুক"), { if (editing != null) finish() else onBack() }, toolHelp("notebook"))
        if (editing == null) {
            CatalogSearch(query, { query = it.take(40) }, Modifier.fillMaxWidth(), t("Search the notes", "নোটে খুঁজুন"))
            RefButton(t("New note", "নতুন নোট"), { startEdit(null) })
            val shown = NotebookStore.visible(notes, query)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (shown.isEmpty()) BasicText(if (notes.isEmpty()) t("No notes yet.", "এখনো কোনো নোট নেই।") else t("Nothing found", "কিছু পাওয়া যায়নি"), modifier = Modifier.padding(8.dp), style = label(14, GColors.TextSecondary))
                shown.forEach { n ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GColors.Surface).clickable { startEdit(n) }.padding(14.dp),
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
