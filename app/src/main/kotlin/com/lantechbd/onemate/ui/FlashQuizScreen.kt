package com.lantechbd.onemate.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.MedCard
import com.lantechbd.onemate.engine.MedicalDeck
import java.util.Random

/**
 * Flashcards and quiz (catalog M38): self-written revision cards for medical formulas, score parts and usual adult
 * reference ranges. Nothing is stored; the score lives only while the page is open.
 */
@Composable
internal fun FlashQuizScreen(onBack: () -> Unit, help: String? = null) {
    var quiz by remember { mutableStateOf(false) }
    var cat by remember { mutableStateOf(0) }
    var seed by remember { mutableStateOf(1L) }
    var index by remember { mutableStateOf(0) }
    var shown by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(-1) }
    var right by remember { mutableStateOf(0) }
    var asked by remember { mutableStateOf(0) }
    val bn = UiSettings.shownBangla
    // The deck of the chosen group in the shuffled order of this round
    val deck = remember(cat, seed) { MedicalDeck.ofCategory(cat).shuffled(Random(seed)) }
    val card: MedCard = deck[index.coerceIn(0, deck.size - 1)]
    val choices = remember(cat, seed, index, bn) { MedicalDeck.options(card, Random(seed * 31L + index), bn) }
    fun restart() { seed += 1L; index = 0; shown = false; picked = -1; right = 0; asked = 0 }
    fun next() { index = if (index + 1 >= deck.size) 0 else index + 1; shown = false; picked = -1 }
    // This page has no picture; an older one from another tool is cleared
    ReportResult(null)
    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(t("Flashcards and quiz", "ফ্ল্যাশকার্ড ও কুইজ"), onBack, help, onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
        ToolChips(listOf(t("Flashcards", "ফ্ল্যাশকার্ড"), t("Quiz", "কুইজ")), if (quiz) 1 else 0) { quiz = it == 1; restart() }
        ToolChips(listOf(t("All", "সব"), t("Formulas", "সূত্র"), t("Scores", "স্কোর"), t("Values", "মান")), cat) { cat = it; restart() }
        BasicText(
            if (quiz) t("Score: ", "স্কোর: ") + right + " / " + asked + "   ·   " + t("Card ", "কার্ড ") + (index + 1) + " / " + deck.size
            else t("Card ", "কার্ড ") + (index + 1) + " / " + deck.size,
            style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GColors.Surface)
                .clickable(enabled = !quiz) { shown = !shown }.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            BasicText(if (bn) card.qBn else card.qEn, style = questionStyle())
            if (!quiz) {
                BasicText(
                    if (shown) (if (bn) card.aBn else card.aEn) else t("Tap the card to see the answer", "উত্তর দেখতে কার্ডে চাপুন"),
                    modifier = Modifier.padding(top = 18.dp),
                    style = TextStyle(
                        color = if (shown) GColors.AmberText else GColors.TextSecondary, fontSize = if (shown) 20.sp else 14.sp,
                        fontWeight = if (shown) FontWeight.Medium else FontWeight.Normal, fontFamily = InterFamily, textAlign = TextAlign.Center,
                    ),
                )
            }
        }
        if (quiz) {
            val correct = choices.second
            for (i in choices.first.indices) {
                val bg = if (picked < 0) GColors.SurfaceHigh else if (i == correct) GColors.Receive else if (i == picked) GColors.Give else GColors.SurfaceHigh
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg)
                        .clickable(enabled = picked < 0) { picked = i; asked += 1; if (i == correct) right += 1 }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText(
                        choices.first[i],
                        style = TextStyle(color = if (picked >= 0 && (i == correct || i == picked)) GColors.Ink else GColors.TextPrimary, fontSize = 15.sp, fontFamily = InterFamily),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(12.dp)).background(GColors.SurfaceHigh).clickable { restart() },
                contentAlignment = Alignment.Center,
            ) { BasicText(t("Shuffle", "নতুন করে সাজান"), style = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily)) }
            Box(
                Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(12.dp)).background(AccentFill).clickable { next() },
                contentAlignment = Alignment.Center,
            ) { BasicText(t("Next", "পরের"), style = TextStyle(color = AccentInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)) }
        }
        BasicText(
            t("Usual adult ranges; laboratories differ. For revision only, not a diagnosis.", "প্রাপ্তবয়স্কের সাধারণ মান; ল্যাবভেদে আলাদা হতে পারে। শুধু রিভিশনের জন্য, রোগ নির্ণয় নয়।"),
            style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The text style of a card's question. */
private fun questionStyle(): TextStyle = TextStyle(color = GColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, textAlign = TextAlign.Center)
