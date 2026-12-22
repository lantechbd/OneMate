# OneMate STATUS v0.1.376 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.375.md` still stands.

## What changed
- **Convert page small keys, simple light look** (sample E52; `ConvKeyBox` in `KeyPages.kt`): words in Medium weight (were SemiBold), icons (four squares, swap arrows, backspace) with a 1.4 line (was 2), and a small arrow after the unit names (in ▾, mm ▾).
- **Top row icons on every page**: checked, nothing more to build. Since v0.1.375 the thin 18 dp icons (sample E50 A) are drawn by the one `TopRow` that stands on Basic, Scientific, Expand, Convert, Electrical, Electronics and CNC (simple light look). Screens with their own header (Khata, History, Settings, the mode pages) keep their own icons.
- Version 0.1.376 (versionCode 546). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Outlines (strokes) of the mouse pad and its wheel: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D, three-dot menu), simple light look (`Features.expandWordRow = false`, v0.1.369).

## Not done / to check
- Not compiled, not tested on a phone. Check the Convert keys and the top row on each page.
- Open: thin lines also for the small Scientific keys or not; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
