package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v0.1.280: state of the "new calculation" chip. The calculator keeps the real chain; this only tells the screen what to show.
 * 0 = hidden, 1 = the next "=" continues the same history card, 2 = the next "=" makes a new history card.
 */
internal object HistoryChainUi {
    var mode by mutableStateOf(0)
    /** Set by the calculator view model: switches between mode 1 and mode 2. */
    var toggle: () -> Unit = {}
}

/** The small chip at the bottom left of the answer box that chooses between one card and a new card for the next "=". */
@Composable
internal fun BoxScope.HistoryChainChip() {
    val mode = HistoryChainUi.mode
    if (mode == 0) return
    val fresh = mode == 2
    BasicText(
        if (fresh) t("✓ New card", "✓ নতুন হিসাব") else t("✂ New card", "✂ নতুন হিসাব"),
        modifier = Modifier.align(Alignment.BottomStart).padding(start = 2.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (fresh) GColors.Amber else GColors.SurfaceHigh)
            .clickable { HistoryChainUi.toggle() }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        maxLines = 1,
        style = TextStyle(color = if (fresh) GColors.Ink else GColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
    )
}
