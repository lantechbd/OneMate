# OneMate STATUS v0.1.362 (2026-12-21)
The simple light look ("M" samples) is the standard look. Light stays the default theme (set in 0.1.361: a fresh install and "Default all" start in light; nothing changed there).

## What changed (all only while `WhiteLook.on` = light + Keyboard 2 + no skin + no app theme; dark theme, Keyboard 1, skins and app themes are unchanged)
- **Page and answer**: soft grey page #F5F6F7. No box around the answer on Basic, Scientific and Convert; the number stands on the page (ink #22252B). The Convert page's own grey box (the 0.1.361 bug) is gone with it.
- **Top row (sample H1.5, camera kept)**: no box behind the icons and no lines between them; icons keep their old spacing, at the right beside the account picture. Only the open page word is black (SemiBold), the other page words are grey #8A8F98.
- **Basic**: white round number keys with a soft shadow; light grey #E4E6EA operators with dark signs; blue #4D8DF7 "=" (white sign, soft blue shadow). The twelve small keys are white with a soft shadow: AC and backspace red #E0443F, plus-minus / brackets / percent amber-brown #B86E00, the others dark grey. The grid sign on the small key is dark grey (the top-row grid stays amber).
- **Convert**: same keys as Basic. Unit keys, the two unit boxes and the swap key are white with amber-brown signs; abc and CE dark grey; AC and backspace red; the two corner keys white with grey four squares. Typed line is dark, hint "Write a number" grey, cursor blue.
- **Scientific (upright)**: every function key one soft tint #E6E9F0 with a dark sign, pill shaped, corner labels grey; a switched-on key is #CBD5F3. Number keys white pills, operators grey, "=" blue. Strip: DEG|RAD|GRAD on a #E6E9F0 bar with the chosen one white; INV, S-D and the Expand box white with a soft shadow; switched-on pill blue with a white sign. Editing rows: white pills with a soft shadow, AC and backspace red.
- **Expand keyboard**: same tint and pill shapes; corner labels stand 10 dp from the right edge (inside the rounded end, 1.5 dp from the top). Editing keys, digits and SHIFT white with a soft shadow; AC, CE and backspace red signs on white keys; operators grey, "=" blue; SHIFT on = blue.
- **Expand key changes (as in sample M2.4)**: the left-arrow key now has the corner label **M** (tap while SHIFT is on, or hold 1 s, opens the memory sheet); the plus-minus sign and the mouse sign are no longer on this keyboard (plus-minus is still on the upright Scientific and Basic keypads); CE has no corner label; backspace no longer carries M.
- **Fix (0.1.361 phone screenshot)**: the four corner keys of the Expand keyboard (sin, cot, SHIFT, +) were cut by the rounded panel. The panel is no longer clipped in the light theme.
- **Files**: `WhiteLook.kt` (palette and the two shadow helpers `whiteSoft`, `blueGlow`), `KeyStyles.kt` (central white key face and inks), `BarStyles.kt`, `CalcDisplay.kt`, `CalcScreen.kt`, `CalcKeypad.kt`, `KeyRows.kt`, `KeyPages.kt`, `SciKeypad.kt`, `SciFullKeys.kt`, `build.gradle.kts` (versionCode 529).

## Not done / to check
- Not compiled here (Compose does not build in this environment), not tested on a phone. Brackets of every changed file were checked and all call sites of changed names were grepped. Please run one build and send a screenshot of Basic, Convert, Scientific and Expand.
- Sample colours were copied by hand. Possible small differences: shadow strength, corner-label distance on narrow phones.
- The sideways (landscape) screens, the one-hand keyboard and the letters keyboard of Convert share the key code and get the same colours, but were not sampled or checked.
- Electrical, Electronics and CNC pages have no sample yet and keep their existing light look (their page words are not changed).
- Not decided yet: whether Basic and Convert "=" should be a long pill like the Scientific one (now a rounded rectangle), where the camera function should live if it is ever taken off the top row.

## Switches
- Full zip: `onemate.measure=true`, `onemate.draw=true`. Lite zip: both `false`. `onemate.fonts=false` in both.
- google-services.json is not in the zips (not in GitHub either): copy it into `app/` before building.
- Version 0.1.362 (versionCode 529).
