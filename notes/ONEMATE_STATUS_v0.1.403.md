# OneMate STATUS v0.1.403 (2026-12-24)
Everything in `notes/ONEMATE_STATUS_v0.1.402.1.md` (and the earlier notes) still stands.

## What changed: the Flux Studio light style (samples E161 and E161-S, the owner's own design reference)
- **Palette** (`WhiteLook.kt`, `Theme.kt` GColors light branch): page white; cards white (`GColors.Surface` light = #FFFFFF); wells #EDF2F9 (`Op`, `SurfaceHigh`, `KeyOperator`); accent #3F74DE (`BlueDeep`, `SignInk`, `CornerBlue`, `LogoBlue`); soft accent #E8F0FE (`EqSoft`); ink #142033 (`LcdInk`, `NumInk`, `Digit`, `TextPrimary`); second text #52627A (`SoftInk`, `TextSecondary`). Hard-coded light colours of the earlier light cards were moved to the same values (2F6FDB→3F74DE, E3ECFD→E8F0FE, F3F5F8→EDF2F9, 22252B→142033, 6B7079→52627A).
- **Shadow**: `whiteSoft` now 5 dp with the blue-grey colours of the reference; `toolCardShadow` the same in the light look. New `Modifier.lightCard(shape)`; 115 cards that were `.clip(shape).background(GColors.Surface)` now use it, so every card has the soft shadow on the white page (other looks unchanged).
- **Fonts**: IBM Plex Sans (`res/font/plex_*.ttf`) is the text font of the light look (`InterFamily` getter); Barlow Semi Condensed (`res/font/barlow_sc_*.ttf`) is `MonoFamily` in the light look (big numbers of the display). About 1.2 MB of font files. OFL, free Google Fonts. Dark look and app themes keep Inter / their own fonts.
- **Menu bar**: new `FluxBar.kt`. A floating white bar at the bottom with Calc · Convert · Electrical · Electronics · CNC · Khata; it opens the pages through the same `goPage` as the page chooser. Shown in the light look, upright phone, on Basic / Scientific / Convert, on the Electrical, Electronics and CNC pages, and on the Khata customer list (`Khata.kt`). Not on the full Scientific page, not in landscape, not on the More sheet or inside a customer's ledger. The calculator keeps room for it (bottom padding `FluxBar.room`); Electrical and CNC pages got the same room at the end.
- Electrical tool tiles: icons blue in the light look.
- `ONEMATE_DESIGN_RULES.md`: PIN 1 and PIN 3 colours updated; new PIN 4 (the Flux Studio light style).
- Version 0.1.403 (versionCode 582).

## Not done / to check
- Not compiled. Check the build first.
- Layout of the pages was not rebuilt one by one: the pages keep their own structure and take the new colours, shadows, fonts and the bar. The display of Basic / Scientific is not yet a separate white card as in the sample; the Expand keys follow the new colours but may not all carry the shadow. Say which page still looks different from the sample and it is done next.
- Check on the phone: bar position over the keys (one-hand keypad, small phones), Khata list end, Electronics page end.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
