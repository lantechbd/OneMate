package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Empty space left of and right of the track, so the round knob is never cut off. */
private const val BAR_EDGE = 12

/**
 * A bar that is tapped or dragged. [fraction] runs from 0 to 1; [onChange] follows the finger and [onDone] is called
 * when the finger is lifted. [tick] draws a small mark, for example at the default place.
 */
@Composable
internal fun DragBar(fraction: Float, onChange: (Float) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier, tick: Float? = null) {
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    val rail = GColors.SurfaceHigh
    val fill = GColors.Amber
    val mark = GColors.TextSecondary
    val knob = GColors.TextPrimary
    Canvas(
        modifier.fillMaxWidth().height(36.dp)
            .mouseGrab()
            .pointerInput(Unit) {
                val edge = BAR_EDGE.dp.toPx()
                detectTapGestures { p ->
                    change(((p.x - edge) / (size.width - edge * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f))
                    done()
                }
            }
            .pointerInput(Unit) {
                val edge = BAR_EDGE.dp.toPx()
                fun at(x: Float) = ((x - edge) / (size.width - edge * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                detectHorizontalDragGestures(
                    onDragStart = { change(at(it.x)) },
                    onDragEnd = { done() },
                    onDragCancel = { done() },
                ) { event, _ -> event.consume(); change(at(event.position.x)) }
            },
    ) {
        val edge = BAR_EDGE.dp.toPx()
        val w = (size.width - edge * 2f).coerceAtLeast(1f)
        val y = size.height / 2f
        val h = 6.dp.toPx()
        val at = edge + w * fraction.coerceIn(0f, 1f)
        val round = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(rail, Offset(edge, y - h / 2f), Size(w, h), round)
        drawRoundRect(fill, Offset(edge, y - h / 2f), Size(at - edge, h), round)
        if (tick != null) {
            val tx = edge + w * tick.coerceIn(0f, 1f)
            drawRoundRect(mark, Offset(tx - 1.dp.toPx(), y + 8.dp.toPx()), Size(2.dp.toPx(), 6.dp.toPx()), CornerRadius(1.dp.toPx(), 1.dp.toPx()))
        }
        drawCircle(fill, radius = 11.dp.toPx(), center = Offset(at, y))
        drawCircle(knob, radius = 4.dp.toPx(), center = Offset(at, y))
    }
}

/** A name, the live percentage and a 0-100 % bar. [onSave] is called when the finger is lifted. */
@Composable
internal fun PercentRow(name: String, percent: Float, onChange: (Float) -> Unit, onSave: () -> Unit, note: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(name, modifier = Modifier.weight(1f), style = label(13, GColors.TextSecondary, FontWeight.Medium))
            BasicText(com.lantechbd.onemate.engine.MouseTuning.percentText(percent), maxLines = 1, style = label(16, GColors.AmberText, FontWeight.SemiBold))
        }
        DragBar(percent / 100f, { onChange(com.lantechbd.onemate.engine.MouseTuning.snap(it * 100f)) }, onSave, tick = com.lantechbd.onemate.engine.MouseTuning.DEFAULT / 100f)
        if (note != null) BasicText(note, style = label(12, GColors.TextSecondary))
    }
}
