package com.lantechbd.onemate.ui

import androidx.compose.runtime.Composable

/** Stand-in for the handwriting pad, compiled when the Gradle property onemate.draw is false. The real pad is in src/drawOn. */
@Composable
internal fun DrawPart(choice: Int, onFound: (List<String>) -> Unit, onStatus: (String) -> Unit) {
    // The Draw tab is hidden when this build has no handwriting recognition
}
