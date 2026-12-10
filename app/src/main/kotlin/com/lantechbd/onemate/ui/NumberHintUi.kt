package com.lantechbd.onemate.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.calc.NumberHint
import com.lantechbd.onemate.calc.NumberHints

/** The number that should blink now (given by the calculator page to the expression and history lines). */
internal val LocalNumberHint = compositionLocalOf<NumberHint?> { null }

/** A soft pulse (0..1) while [hint] is fresh; null when nothing blinks. */
@Composable
internal fun rememberHintPulse(hint: NumberHint?): Float? {
    val pulse = remember { Animatable(0f) }
    var running by remember { mutableStateOf(0) }
    LaunchedEffect(hint?.serial) {
        running = 0
        if (hint == null) return@LaunchedEffect
        pulse.snapTo(0f)
        // Counted from the key press, so coming back to the page later does not start it again
        while (SystemClock.uptimeMillis() - hint.at < NumberHints.SHOW_MS) {
            running = hint.serial
            pulse.animateTo(1f, tween(420))
            pulse.animateTo(0f, tween(420))
        }
        running = 0
    }
    return if (hint != null && running == hint.serial) pulse.value else null
}

/** The amber "#" above the blinking number: tap it to write a note for that number. */
@Composable
internal fun HashBubble(pulse: Float, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(22.dp).clip(CircleShape).background(GColors.Amber.copy(alpha = 0.35f + 0.65f * pulse)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText("#", style = TextStyle(color = GColors.Ink, fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
    }
}
