# ONEMATE STATUS v0.1.225 (versionCode 346)
Date: 11 Dec 2026. Base: v0.1.224 (GitHub lantechbd/OneMate, commit 2cf8fb0). Built after the user's explicit order:
new look of the twelve small Basic keys from his picture, the open answer-box item, and both as the default.

## Changed
1. Basic keyboard, twelve small keys (ui/CalcKeypad.kt, FnGrid): the first row (modes, undo, redo, mouse) is one capsule
   with a thin edge; its first key is a filled amber pill with the four-squares icon in dark ink. The other eight keys
   are pills of their own: ± ( ) % in amber, AC in red on a dark red ground, M / CE / delete in the text colour.
   This is the look of the default row style (number 0), so "Default all" gives it. Size (54 dp) and gaps unchanged.
2. Answer box default (ui/Theme.kt, ui/SettingsGroups.kt): "Default all" and the default of the Keyboard style group
   now set the standard box; before they set "No box", which is why the box vanished.
3. Answer box list (ui/BarStyles.kt): the standard box is number 1 and is named "Black box (standard)"; the other
   looks moved one place down (2-11). DEFAULT_CARD = 1. Saved choices are converted once (preference "cardOrder225").
4. Basic, dark theme (ui/CalcDisplay.kt): the black box has its thin light edge again (14 dp corners), as in the
   user's earlier screenshot. Scientific keeps the plain black box with 12 dp corners.

## Not done / notes
- Compose not compiled here. v0.1.222 to v0.1.225 have not been built or tested on a phone yet.
- Why choosing the box in "Live keyboard change" seemed to do nothing was not found in the code; with the new default
  the box is there without choosing it.
- Light theme with Keyboard 1 on draws the Keyboard 1 keys, not this look (Keyboard 1 draws only in the light theme).
- The small picture inside "Live keyboard change" still shows the old small keys for row style 0.
- The mode key of the Basic keyboard no longer blinks (it is a filled amber key now).
- A settings backup made before this version holds the old box numbers.
- Parked: − / + buttons on counting boxes; reverse colour-code tab; O codes to P.
- Standing order: after every build, push to GitHub lantechbd/OneMate (main) and give the zip; the zip carries
  app/google-services.json, the repository does not.
- PIN: no code/build/zip without "ফাইনাল" or an explicit build order.
