package com.lantechbd.onemate.ui

import com.lantechbd.onemate.BuildConfig

/**
 * Build switches, set in gradle.properties (onemate.measure, onemate.draw, onemate.fonts). A switched-off part stays in
 * the source (src/measureOn, src/drawOn, src/fontsOn) but is not compiled, so it adds nothing to the app size.
 */
internal object Features {
    /** The whole Measure tool (camera, walk, photo, tilt). */
    val measure: Boolean get() = BuildConfig.FEATURE_MEASURE

    /** The handwriting pad of Scan / Draw. */
    val draw: Boolean get() = BuildConfig.FEATURE_DRAW
}
