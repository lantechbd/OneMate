package com.lantechbd.onemate.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * Stand-in for the ARCore camera measuring, compiled when the Gradle property onemate.measure is false.
 * The real screen is in src/measureOn. It never shows anything and sends the person to the next tab.
 */
internal fun arUnsupported(context: android.content.Context): Boolean = true

@Composable
internal fun ArMeasure(onUse: (String) -> Unit, onUnsupported: () -> Unit) {
    LaunchedEffect(Unit) { onUnsupported() }
}
