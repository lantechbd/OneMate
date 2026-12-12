# ONEMATE STATUS v0.1.227 (versionCode 348)
Date: 13 Dec 2026. Base: v0.1.226 (GitHub lantechbd/OneMate, commit c8236b0). Built after the user's order to remove two strokes.
v0.1.226 ran on the phone (page dots and pages seen in his screenshot); build result of the pages themselves is otherwise untested.

## Changed
1. Basic answer box, dark theme (ui/CalcDisplay.kt): the thin light edge line (1 dp, white 9 %) is removed; the black box keeps its 14 dp corners.
2. Basic first key row (modes, undo, redo, mouse) (ui/CalcKeypad.kt, FnBasicPage): the thin edge around the capsule is removed.
3. Housekeeping: all older STATUS files and ONEMATE_PENDING.md moved from the project root to notes/ (nothing in the build reads them);
   only the newest STATUS file stays in the root. The Project (claude.ai) keeps every STATUS doc as before.

## Not done / notes
- Compose not compiled here. The user builds in Android Studio.
- Other strokes of the app were not touched (for example the amber ring of the "=" key, the Mouse popup ring, tool page boxes).
  The rule "no stroke against the background" is kept in the user's preferences; tell Claude where one is still seen.
- Light theme answer box and the other answer-box looks (BarStyles.cardModifier) were not changed in this version.
- Parked: - / + buttons on counting boxes; reverse colour-code tab; O codes to P.
- Standing order: after every build, push to GitHub lantechbd/OneMate (main) and give the zip; the zip carries
  app/google-services.json, the repository does not.
- PIN: no code/build/zip without "ফাইনাল" or an explicit build order.
