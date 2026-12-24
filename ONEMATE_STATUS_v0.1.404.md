# OneMate STATUS v0.1.404 (2026-12-24)
Everything in `notes/ONEMATE_STATUS_v0.1.403.md` (and the earlier notes) still stands.

## What changed: the light pages built new, after samples E161 and E161-S
New file `ui/FluxPages.kt` (shared parts `Flux`, `FluxCard`, `FluxTopBar`, `FluxTitle`, `FluxTabs`, `FluxKey`, `FluxBigCard`, `FluxBackLine`, `FluxSection`, `FluxPageHead`). Shown only when `WhiteLook.on` and the phone is upright; the dark look, app themes and landscape keep the old pages.
- **Basic page** (`FluxCalcPage`, sci=false): top bar ONEMATE + white pill (More grid, History, Khata, Camera) + round account button; title "Calculator"; Basic | Scientific choice; the display is a white card (typed line grey, result big in Barlow, chips M+ · MR · Memory); keys: numbers white with shadow, operators in the #EDF2F9 well with blue signs, "=" soft blue with a thin edge, 0 two wide; long press on ⌫ clears.
- **Scientific page** (`FluxCalcPage`, sci=true): the same plus two rows sin cos tan ln log / x² √ π ( ); they use the keys of the Scientific keypad (`keysByLabel`), a long press gives the second function (sin⁻¹, ∛ …). Chips DEG/RAD/GRAD · M+ · Full.
- **Full Scientific page** (`FluxSciFullPage`): top bar with "Normal" button; small display card; row SHIFT · DEG · Norm · S⇔D · undo · redo; all keys of `buildFullRows()` as small white keys with the blue second label in the corner (run through `pressFull`, SHIFT runs the second label); number pad under them; no menu bar. `buildFullRows` and `pressFull` became internal.
- **Convert page** (`FluxConvertPage`): kinds as chips; From card (white, shadow) and To card (well) with the round swap button; tap the unit to pick from a list; "Same … in" card with five other units (tap one to make it the To unit); number keys, "=" runs `convertNow`.
- **Electrical page**: big title with help and save-page buttons (`FluxPageHead`); three big cards Live circuit · House load · Circuit Lab, each opens its own section with "‹ Electrical" back line (and the phone back key); then "Everything electrical" tiles and the reference note.
- **Electronics page / CNC page**: the big title with help and save-page buttons in place of the old header; the content keeps its structure with the new cards.
- **Khata home (light)**: colours of the new look; the totals are one white card with a line between You will get / You will give, amounts in Barlow; filters in a grey well; each customer is its own white card with shadow.
- The top bar of the light look is also on the Electrical, Electronics and CNC pages.
- Version 0.1.404 (versionCode 583).

## Not done / to check
- Not compiled here. Check the build first.
- Not built new yet: Electronics and CNC pages inside (only their title), the More sheet, the tools opened from tiles, a customer's ledger.
- The old page is used when WhiteLook is off (dark mode, an app theme, a skin or K1 on). If the phone still shows the old page, check that none of these is on.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
