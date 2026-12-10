package com.lantechbd.onemate.ui

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect

/**
 * Number places for the expression line. The old tag pointer (the arrow dragged onto a number) was removed in v0.1.118; the
 * mouse (MousePad.kt) replaced it. Only this small state class stays because the expression line still reports its number places.
 */
internal class TagPinState {
    var rects: List<Pair<String, Rect>> = emptyList()
    var hover by mutableStateOf<String?>(null)
}

internal val LocalTagPinState = compositionLocalOf<TagPinState?> { null }
