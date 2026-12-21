# OneMate STATUS v0.1.363 (2026-12-21)
Simple light look ("M" look), second step. Everything in `notes/ONEMATE_STATUS_v0.1.362.md` and `notes/ONEMATE_STATUS_v0.1.362.1.md` still stands. All changes below apply only to the simple light look (`WhiteLook.on`); dark theme, skins, app themes and Keyboard 1 are untouched.

## What changed (all from samples H4, G1, C2/C3, S1, Q1 that the owner approved)
1. **Three-dot header menu.** The top row now shows only the OneMate name and a three-dot button. The menu (white card) holds: Menu (the four squares, orange, first), Khata, Camera, Ruler (Full only), Auto-rotate (the old turning-phone icon; the sample called it "Sync"), Screen capture, Page settings (only when the owner added that gear), History, Account (with the owner's photo). New file `HeaderMenu.kt`; `TopRow` in `CalcScreen.kt` (portrait and landscape); `rememberSnapAction()` in `ScreenSnap.kt`.
2. **Menu key in place of the mouse key** on Basic and Scientific (small-key row: menu, undo, redo, menu). The mouse (tag) function is not reachable on those two pages in the light look. Helper `mouseOrMenuKey()` in `KeyRows.kt`. One-hand keyboards and Expand keep their own rows.
3. **Convert** looks like Basic: a big 44 sp "0" at the right, no "Write a number" hint, no caret while empty (`KeyPages.kt`). The grey save icon stays.
4. **Square keys with slightly rounded corners (Q1):** Basic and Convert number keys and `=` 9 dp (`CircleKey` in `Components.kt`); small keys 6 dp; Scientific function keys 6 dp, number and operator keys 7 dp, strip (DEG/RAD/GRAD, INV, S-D, Expand) 6 dp; Expand keys 6 dp with the second-function label 5 dp from the edge.
5. Version 0.1.363 (versionCode 531). `google-services.json` is inside both zips (`app/`), not in GitHub.

## Not done / to check
- Not compiled here, not tested on a phone (Compose cannot compile in this workspace). Please check on the phone: the three-dot menu opens under the button and closes on an outside tap; Screen capture; Auto-rotate; the menu key in Basic and Scientific; Convert "0"; the corners on all four pages.
- The two Scientific samples the owner mentioned on 2026-12-21 did not reach the session; nothing from them is in this build.
- Known: `CalcDisplay.kt` has a brace imbalance that was already in 0.1.362 (not caused by this build).
- Electrical, Electronics and CNC pages have no sample of the new look. Landscape and one-hand keyboards were not sampled.

## Switches
- Full zip: `onemate.measure=true`, `onemate.draw=true`. Lite zip: both `false`. `onemate.fonts=false` in both.
