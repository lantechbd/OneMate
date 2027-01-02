package com.lantechbd.onemate.ui

import com.lantechbd.onemate.BuildConfig

/**
 * SWITCHED OFF (kept in the source, turn on by changing one value):
 *  1. Measure tools (camera, walk, photo, tilt)  : Lite build only, gradle.properties onemate.measure=false
 *  2. Draw / handwriting pad                      : Lite build only, gradle.properties onemate.draw=false
 *  3. Page-word row under the header (Basic, Scientific, Convert, Electrical, Electronics, CNC) on Basic, Scientific,
 *     Convert and Expand : Features.pageWordsRow = false (v0.1.365)
 *  4. Outlines (strokes) of the mouse pad and its wheel: Features.padOutline = false (v0.1.455); the switch for them in the
 *     mouse settings is gone too, because the app has no outlines anywhere (ONEMATE_DESIGN_RULES.md, PIN 4)
 *  5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D and the three-dot menu), simple light look:
 *     Features.expandWordRow = false (v0.1.369)
 *  6. Four-squares (home / More) key beside the OneMate name in the top row, simple light look:
 *     Features.headerHomeKey = false (v0.1.426); More is still on the blue menu key (three lines) of each keyboard
 *  7. "Lock to this app" and "Unlock" (Settings, Backup & advanced), which pin the app to the screen:
 *     Features.appPinning = false (v0.1.453)
 *  8. The dark look (dark mode, the dark skins and the dark side of the themes): Features.darkMode = false (v0.1.456), until the
 *     owner has a new design for it. Nothing of it can be chosen, and the app stays light whatever is kept on the phone or comes
 *     from a backup, the account or Remote Config
 * Keep this list up to date whenever something is switched off.
 */

/**
 * Build switches, set in gradle.properties (onemate.measure, onemate.draw, onemate.fonts). A switched-off part stays in
 * the source (src/measureOn, src/drawOn, src/fontsOn) but is not compiled, so it adds nothing to the app size.
 */
internal object Features {
    /** The whole Measure tool (camera, walk, photo, tilt). */
    val measure: Boolean get() = BuildConfig.FEATURE_MEASURE

    /**
     * v0.1.457: the donation line in the shortcut folder and its page (bKash, Nagad, Rocket, or the page of the website). On: this app is
     * given outside the Play Store. A build for the Play Store must have false here until Google's own billing is built in.
     */
    const val donate: Boolean = true

    /** v0.1.455: outlines of the mouse pad and the switch for them (off: no outline anywhere in the app). */
    const val padOutline: Boolean = false

    /** The handwriting pad of Scan / Draw. */
    val draw: Boolean get() = BuildConfig.FEATURE_DRAW

    /**
     * v0.1.365: the row of page words under the header of Basic, Scientific and Convert (Expand has none). Off: the pages
     * are reached with the shortcut key and the menu. Set to true to bring the row back.
     */
    const val pageWordsRow: Boolean = false

    /**
     * v0.1.369: the word row above the result of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D and the amber
     * three-dot menu) in the simple light look. Off: two dashed lines frame the result instead. The other looks keep the row.
     * Set to true to bring it back.
     */
    const val expandWordRow: Boolean = false

    /**
     * v0.1.426: the menu key beside the OneMate name in the top row (simple light look). Off: the name stands
     * alone; More is reached with the blue menu key (three lines) of each keyboard. Set to true to bring it back.
     */
    const val headerHomeKey: Boolean = false

    /**
     * v0.1.453: the Lock part of Settings, Backup & advanced ("Lock to this app", "Unlock"). It uses the app pinning of
     * Android, which then shows "To unpin this app, touch and hold ...". Off: the app never pins itself. Set to true to bring it back.
     */
    const val appPinning: Boolean = false

    /**
     * v0.1.456: the dark look. Off: the app is always light and the choices for it are not shown (brightness, dark skins, the Dark tile of
     * the shortcut folder, the dark side of the theme, home style and keyboard choosers). Set to true when its new design is ready.
     */
    const val darkMode: Boolean = false
}
