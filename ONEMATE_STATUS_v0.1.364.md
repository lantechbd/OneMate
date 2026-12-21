# OneMate STATUS v0.1.364 (2026-12-21)
Built after the owner's "amber dots are final" (E9 size, E10 amber). Samples E1, E3b, E4, E6, E9, E10 approved.

## What changed (simple light look only; dark, skins and Keyboard 1 untouched)
1. **Old header is back** on every keyboard (OneMate name + menu grid, Khata, camera, auto-rotate, crop, history, photo). The three-dot header branches in `TopRow` are removed.
2. **Mouse key is back** as the 4th small key (Basic and Scientific); the left four-squares key is unchanged. `mouseOrMenuKey()` removed.
3. **Expand**: corner labels smaller and lighter (7.8 sp, Medium); thin grey line (#9AA0AA, 1.2 dp) under the INV/DEG/RAD/GRAD/S⇔D bar; a second line 11 dp above the keys (half-way in the gap under the 0); the word Menu is gone and a small **amber three-dot button** (r 1.2 dp, 3.9 dp apart) sits at the right end. Its menu: Menu (opens the full menu page), Khata, Camera, Auto-rotate, Screen capture, History, Account. `HeaderMenuButton(dots = true)` in `HeaderMenu.kt`, `SciFullBar(menuSlot)` in `SciFull.kt`.
4. **Compact Scientific**: the upper dot (folded the whole keypad) and the lower fold arrow (folded the function panel) are removed. Other pages keep their dots; Expand keeps its dot.
5. **Convert mark under the 0 fixed**: the Basic 0 behind the Convert box peeked out under it (box was 16 dp short at the bottom). The box now reaches the bottom; the typed 0 stays at the same height (the owner called that height perfect).
6. **Paste**: a plain tap on the empty 0 no longer opens Paste; hold it for 1 second (`holdOneSecond` in `CalcDisplay.kt`). A tap on a typed number still moves the cursor and still offers Paste (not changed).
- Version 0.1.364 (versionCode 533). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled, not tested on a phone. Check: Expand bar and 3-dot menu, the half-gap line position, Convert 0 (no mark, same height), 1 s hold paste, Scientific without the two dots.
- Open: Scientific and Expand keys round or square (now 6/7 dp); the two Scientific files never arrived; Electrical, Electronics, CNC M-look samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
