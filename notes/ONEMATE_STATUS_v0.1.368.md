# OneMate STATUS v0.1.368 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.367.md` still stands.

## What changed (on-screen mouse, all themes)
- **Pointer (the amber arrow)**: the dark outline is gone, only the fill stays (`drawPointer` in `MousePad.kt`; the soft shadow under it stays).
- **Pad without strokes**: no outline on the L and R buttons, the wheel, the touch pad (the dotted area), the four arrow keys and the panel. Outlines are one switch (`UiSettings.padStroke`, `padPalette()` in `PadBody.kt`); its default is now **off** (`Theme.kt`, `SettingsSpec.kt`). The wheel's grey outline and the amber frame that lit the touch pad while touched were hard-coded and now follow the same switch (the amber glow while the wheel turns stays).
- **Default look**: the graphite black pad (look 1) without outlines is the standard, and it is the same in the light and the dark theme (the pad colours never depended on the theme). A phone that had saved other values is switched to it once (`padLookSeen368`), then the choice in the mouse settings is the user's again.
- **Double tap on the touch pad = L**: two quick taps on the dotted pad now do what the L button does (`primaryClick()`: open / press whatever is under the pointer). It was the Enter key. With "tap to click" on, the first tap waits for the double-tap window as before.
- Version 0.1.368 (versionCode 538). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Outlines (strokes) of the mouse pad and its wheel: default off (`UiSettings.padStroke = false`, v0.1.368); can be switched on in the mouse settings.

## Not done / to check
- Not compiled, not tested on a phone. Check: pointer without outline; pad, L, R, wheel and arrows without frames; double tap on the pad opens/presses like L.
- Open: SHIFT, Norm, backspace and `=` in one blue (E11 shown, not built); Scientific and Expand keys round or square; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
