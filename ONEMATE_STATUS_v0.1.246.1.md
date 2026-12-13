# OneMate STATUS v0.1.246.1 (error-fix build)

Base: v0.1.246 (commit 50b087b). versionCode 372, versionName 0.1.246.1.

## Changed (only ui/GenericToolScreen.kt + build.gradle.kts)
- Panel pages (Ohm, LED, Capacitor, Inductor, Transformer, all comp:* pages): the keypad is hidden by default, even when no result exists yet.
- The keypad opens only after a tap on a number box.
- It closes by: the new "Done" button above the keypad, the "close keypad" label, Next on the last box, a tap on the empty page area or answer card, or the start of a scroll.
- Switching the tool chip closes the keypad.
- Empty-state text on panel pages: "Tap a box and type the numbers".
- Non-panel tools keep the old always-visible keypad.

## Checks
- Bracket balance of GenericToolScreen.kt equal. Compose not compiled here: phone test pending.
- New imports: LaunchedEffect, detectTapGestures.

## Open
30, 3, 53 (need screenshots), 71, 56 (need description). Parked 9, 44, 80. Cancelled 58, 73.
Play Store: Data safety must list camera/ARCore.
