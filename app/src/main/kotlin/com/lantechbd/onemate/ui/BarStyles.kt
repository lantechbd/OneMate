package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------------------------
// Row and answer styles: how the two rows of small editing keys (grid, undo, redo, mouse, brackets / AC, M, sign, percent, CE,
// backspace) and the box around the answer are drawn. The keys keep their places; only the face changes. Style 0 is the
// earlier look, where the keyboard style decides.
// ---------------------------------------------------------------------------------------------

/** The colours a style is drawn with. [live] reads the theme that is on; [of] gives the plain light or dark colours (used by the preview that shows both). */
class BarPal(
    val dark: Boolean, val bg: Color, val card: Color, val high: Color, val ink: Color, val sub: Color,
    val amber: Color, val amberText: Color, val keyDigit: Color, val onAccent: Color,
) {
    companion object {
        fun live(): BarPal {
            // v0.1.362: the simple light look has white number keys (a unique white so the key styles can tell this look)
            val white = WhiteLook.on
            return BarPal(
                UiSettings.shownDark, GColors.Background, GColors.Surface, GColors.SurfaceHigh, GColors.TextPrimary, GColors.TextSecondary,
                if (white) WhiteLook.Amber else GColors.Amber, GColors.AmberText, if (white) WhiteLook.Num else GColors.KeyDigit, GColors.Ink,
            )
        }

        /** The plain light or dark colours, or the colours of [skin] when one is given (its own brightness wins). */
        fun of(dark: Boolean, skin: Skin? = null): BarPal = if (skin != null) BarPal(
            skin.dark, skin.background, skin.surface, skin.surfaceHigh, skin.textPrimary, skin.textSecondary,
            Color(0xFFFFB020), if (skin.dark) Color(0xFFFFB020) else Color(0xFFB36B00), skin.keyDigit, Color(0xFF0A0A0A),
        ) else if (dark) BarPal(
            true, Color(0xFF0A0A0A), Color(0xFF1A1A1A), Color(0xFF242424), Color(0xFFF2F2EE), Color(0xFF8E8E8A),
            Color(0xFFFFB020), Color(0xFFFFB020), Color(0xFFF2F2EE), Color(0xFF0A0A0A),
        ) else BarPal(
            false, Color(0xFFF3F4F6), Color(0xFFFFFFFF), Color(0xFFE7E9ED), Color(0xFF101114), Color(0xFF6B7280),
            Color(0xFFFFB020), Color(0xFFB36B00), Color(0xFFFFFFFF), Color(0xFF0A0A0A),
        )
    }

    /** The fill of a small key in a tile style: a card in the light theme, a raised grey in the dark one. */
    val tile: Color get() = if (dark) high else card
}

/** The fill of a small key: NONE nothing, TILE a tile colour, GLASS see-through, TINT a light amber, FIRST the top row amber-tinted and the bottom row a tile. */
enum class BarFill { NONE, TILE, GLASS, TINT, FIRST }

/** The box around the answer: NONE none, SOFT a card, GRADIENT a shaded card, LINE only a fading line below, SIDE a card with an amber side, LCD a sunk window, GLASS see-through, UNDER an amber line below, GLOW a card with an amber glow, CORNER a card with one tight corner, PAPER a lined card with an amber ribbon. */
enum class AnswerCard { NONE, SOFT, GRADIENT, LINE, SIDE, LCD, GLASS, UNDER, GLOW, CORNER, PAPER, GREY }

/**
 * One look of the rows and the answer. [gap] is the space between keys; [radius] the corner of a key (-1 a full pill); [group] puts the keys of a row in
 * one box with [groupRadius] corners and [groupPad] padding; [underline] draws a line below every key; [raised] a hard lower edge.
 */
class BarStyle(
    val code: String, val en: String, val bn: String,
    val gap: Int, val radius: Int, val fill: BarFill,
    val group: Boolean = false, val groupFill: BarFill = BarFill.NONE, val groupRadius: Int = 0, val groupPad: Int = 0,
    val underline: Boolean = false, val raised: Boolean = false,
    val earlier: Boolean = false,
)

/** One look of the box around the answer; [card] is how it is drawn. Style 0 has no box. */
class CardLook(val code: String, val en: String, val bn: String, val card: AnswerCard)

internal object BarStyles {
    val cards: List<CardLook> = listOf(
        CardLook("-", "No box (earlier look)", "বক্স নেই (আগের চেহারা)", AnswerCard.NONE),
        // v0.1.225: the standard box is number 1 of the list (it was number 11); the others moved one place down
        CardLook("1", "Black box (standard)", "কালো বক্স (স্ট্যান্ডার্ড)", AnswerCard.GREY),
        CardLook("2", "Soft card", "নরম কার্ড", AnswerCard.SOFT),
        CardLook("3", "Shaded card", "ছায়াযুক্ত কার্ড", AnswerCard.GRADIENT),
        CardLook("4", "Fading line", "মিলিয়ে যাওয়া দাগ", AnswerCard.LINE),
        CardLook("5", "Amber side", "অ্যাম্বার পাশ", AnswerCard.SIDE),
        CardLook("6", "LCD window", "LCD ঘর", AnswerCard.LCD),
        CardLook("7", "Glass", "কাচ", AnswerCard.GLASS),
        CardLook("8", "Amber underline", "অ্যাম্বার দাগ", AnswerCard.UNDER),
        CardLook("9", "Glow", "আভা", AnswerCard.GLOW),
        CardLook("10", "One tight corner", "এক কোনা টানটান", AnswerCard.CORNER),
        CardLook("11", "Paper", "কাগজ", AnswerCard.PAPER),
    )

    /** The box now chosen for the theme that is on. */
    val currentCard: CardLook get() = cards.getOrElse(if (UiSettings.shownDark) UiSettings.cardDark else UiSettings.cardLight) { cards[0] }

    val all: List<BarStyle> = listOf(
        BarStyle("-", "Keyboard's own (earlier look)", "কিবোর্ডের নিজের (আগের চেহারা)", 0, 0, BarFill.NONE, earlier = true),
        BarStyle("1", "Soft tiles", "নরম টাইল", 7, 14, BarFill.TILE),
        BarStyle("2", "One bar", "এক পিলের বার", 0, 0, BarFill.NONE, group = true, groupFill = BarFill.TILE, groupRadius = 16),
        BarStyle("3", "Icons only", "শুধু আইকন", 0, 12, BarFill.NONE),
        BarStyle("4", "Pill chips", "পিল চিপ", 6, -1, BarFill.FIRST),
        BarStyle("5", "Raised keys", "উঁচু বাটন", 8, 13, BarFill.TILE, raised = true),
        BarStyle("6", "Glass", "কাচের মতো", 8, 16, BarFill.GLASS),
        BarStyle("7", "Underline", "নিচে দাগ", 0, 0, BarFill.NONE, underline = true),
        BarStyle("8", "Amber first row", "অ্যাম্বার প্রথম সারি", 8, 15, BarFill.FIRST),
        BarStyle("9", "Floating dock", "ভাসমান ডক", 2, -1, BarFill.NONE, group = true, groupFill = BarFill.TILE, groupRadius = -1, groupPad = 4),
        BarStyle("10", "Paper strip", "কাগজ-ফিতা", 2, 0, BarFill.TILE, group = true, groupRadius = 12),
    )

    /** Until the user chooses: the earlier look, so nothing changes by itself. */
    const val DEFAULT = 0

    /** The look now chosen for the theme that is on. */
    val current: BarStyle get() = all.getOrElse(if (UiSettings.shownDark) UiSettings.barDark else UiSettings.barLight) { all[DEFAULT] }

    private fun fillOf(f: BarFill, pal: BarPal, first: Boolean): Color = when (f) {
        BarFill.NONE -> Color.Transparent
        BarFill.TILE -> pal.tile
        BarFill.GLASS -> if (pal.dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.75f)
        BarFill.TINT -> pal.amber.copy(alpha = if (pal.dark) 0.18f else 0.24f)
        BarFill.FIRST -> if (first) pal.amber.copy(alpha = if (pal.dark) 0.22f else 0.30f) else pal.tile
    }

    private fun shapeOf(radius: Int) = if (radius < 0) RoundedCornerShape(50) else RoundedCornerShape(radius.dp)

    /** The box around the answer in the way [look] (nothing for NONE). */
    fun cardModifier(look: AnswerCard, pal: BarPal): Modifier = when (look) {
        AnswerCard.NONE -> Modifier
        AnswerCard.SOFT -> Modifier.clip(RoundedCornerShape(22.dp)).background(pal.card)
        // Dark theme: deep black box (no stroke) on the matte black page; 12 dp corners like the key panel
        // v0.1.362: the simple light look has no box around the answer
        AnswerCard.GREY -> if (!pal.dark && WhiteLook.on) Modifier else Modifier.clip(RoundedCornerShape(12.dp)).background(if (pal.dark) Color(0xFF000000) else Color(0xFFE9EAEE))
        AnswerCard.GRADIENT -> Modifier.clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(pal.card, if (pal.dark) Color(0xFF101010) else Color(0xFFF1F1EC))))
            .drawBehind { drawRect(Color.White.copy(alpha = if (pal.dark) 0.10f else 0.7f), Offset.Zero, Size(size.width, 1.dp.toPx())) }
        AnswerCard.LINE -> Modifier.drawBehind {
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, pal.sub.copy(alpha = 0.55f), Color.Transparent)), Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx()))
        }
        AnswerCard.SIDE -> Modifier.clip(RoundedCornerShape(26.dp)).background(if (pal.dark) Color(0xFF121212) else pal.card)
            .drawBehind { drawRect(pal.amber, Offset.Zero, Size(4.dp.toPx(), size.height)) }
        AnswerCard.LCD -> Modifier.clip(RoundedCornerShape(18.dp)).background(if (pal.dark) Color(0xFF0C0C0C) else Color(0xFFE7E5DC))
            .drawBehind { drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = if (pal.dark) 0.55f else 0.18f), Color.Transparent), 0f, 12.dp.toPx()), Offset.Zero, Size(size.width, 12.dp.toPx())) }
        AnswerCard.GLASS -> Modifier.clip(RoundedCornerShape(24.dp)).background(if (pal.dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.8f))
            .drawBehind { drawRect(Color.White.copy(alpha = if (pal.dark) 0.12f else 0.9f), Offset.Zero, Size(size.width, 1.dp.toPx())) }
        AnswerCard.UNDER -> Modifier.drawBehind { drawRect(pal.amber, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx())) }
        AnswerCard.GLOW -> Modifier.shadow(14.dp, RoundedCornerShape(22.dp), false, pal.amber.copy(alpha = 0.45f), pal.amber.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(22.dp)).background(pal.card)
        AnswerCard.CORNER -> Modifier.clip(RoundedCornerShape(30.dp, 30.dp, 8.dp, 30.dp)).background(pal.card)
        AnswerCard.PAPER -> Modifier.clip(RoundedCornerShape(10.dp)).background(pal.card).drawBehind {
            val step = 29.dp.toPx()
            var y = step
            while (y < size.height) {
                drawRect(pal.sub.copy(alpha = 0.18f), Offset(0f, y), Size(size.width, 1.dp.toPx()))
                y += step
            }
            drawRect(pal.amber, Offset.Zero, Size(size.width, 3.dp.toPx()))
        }
    }

    /**
     * One row of small keys in the look of [look]; [first] is the upper of the two rows. [cell] draws what is inside key number i.
     * Not used for the earlier look (style 0), which PillRow draws itself.
     */
    @Composable
    fun KeyRow(look: BarStyle, pal: BarPal, first: Boolean, height: Dp, modifier: Modifier, count: Int, cell: @Composable (Int) -> Unit) {
        var outer = modifier.height(height)
        if (look.group) outer = outer.clip(shapeOf(look.groupRadius)).background(fillOf(look.groupFill, pal, first)).padding(look.groupPad.dp)
        val cellShape = shapeOf(look.radius)
        Row(outer, horizontalArrangement = Arrangement.spacedBy(look.gap.dp)) {
            repeat(count) { i ->
                var m = Modifier.weight(1f).fillMaxHeight()
                if (look.raised) m = m.drawBehind {
                    drawRoundRect(if (pal.dark) Color.Black else Color(0xFFCFCDC5), Offset(0f, 3.dp.toPx()), size, CornerRadius(look.radius.dp.toPx()))
                }
                m = m.clip(cellShape).background(fillOf(look.fill, pal, first))
                if (look.underline) m = m.drawBehind {
                    drawRect(if (first) pal.amber.copy(alpha = 0.6f) else pal.sub.copy(alpha = 0.3f), Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx()))
                }
                Box(m, contentAlignment = Alignment.Center) { cell(i) }
            }
        }
    }
}
