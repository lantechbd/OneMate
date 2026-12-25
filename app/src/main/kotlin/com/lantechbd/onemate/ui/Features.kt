package com.lantechbd.onemate.ui

import com.lantechbd.onemate.BuildConfig

/**
 * SWITCHED OFF (kept in the source, turn on by changing one value):
 *  1. Measure tools (camera, walk, photo, tilt)  : Lite build only, gradle.properties onemate.measure=false
 *  2. Draw / handwriting pad                      : Lite build only, gradle.properties onemate.draw=false
 *  3. Page-word row under the header (Basic, Scientific, Convert, Electrical, Electronics, CNC) on Basic, Scientific,
 *     Convert and Expand : Features.pageWordsRow = false (v0.1.365)
 *  4. Outlines (strokes) of the mouse pad and its wheel: UiSettings.padStroke = false by default (v0.1.368), switch in the mouse settings
 *  5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D and the three-dot menu), simple light look:
 *     Features.expandWordRow = false (v0.1.369)
 *  6. Four-squares (home / More) key beside the OneMate name in the top row, simple light look:
 *     Features.headerHomeKey = false (v0.1.426); More is still on the blue four-squares key of each keyboard
 * Keep this list up to date whenever something is switched off.
 */

/**
 * Build switches, set in gradle.properties (onemate.measure, onemate.draw, onemate.fonts). A switched-off part stays in
 * the source (src/measureOn, src/drawOn, src/fontsOn) but is not compiled, so it adds nothing to the app size.
 */
internal object Features {
    /** The whole Measure tool (camera, walk, photo, tilt). */
    val measure: Boolean get() = BuildConfig.FEATURE_MEASURE

    /** The handwriting pad of Scan / Draw. */
    val draw: Boolean get() = BuildConfig.FEATURE_DRAW

    /**
     * v0.1.365: the row of page words under the header of Basic, Scientific and Convert (Expand has none). Off: the pages
     * are reached with the four-squares key and the menu. Set to true to bring the row back.
     */
    const val pageWordsRow: Boolean = false

    /**
     * v0.1.369: the word row above the result of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D and the amber
     * three-dot menu) in the simple light look. Off: two dashed lines frame the result instead. The other looks keep the row.
     * Set to true to bring it back.
     */
    const val expandWordRow: Boolean = false

    /**
     * v0.1.426: the four-squares key beside the OneMate name in the top row (simple light look). Off: the name stands
     * alone; More is reached with the blue four-squares key of each keyboard. Set to true to bring it back.
     */
    const val headerHomeKey: Boolean = false
}
