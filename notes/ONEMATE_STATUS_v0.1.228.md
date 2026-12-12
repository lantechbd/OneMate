# ONEMATE STATUS v0.1.228 (versionCode 349)
Date: 13 Dec 2026. Base: v0.1.227 (GitHub lantechbd/OneMate, commit d42a6a7). Built after the user's "final" for the two-box Convert page.
The pages of v0.1.226/227 ran on the phone; this build is untested on a phone (Compose is not compiled in the workspace).

## Changed
1. Small-key pages are now TWO (was four): page 1 Basic (unchanged), page 2 Convert. Currency and Area pages are gone;
   their conversions live in the Convert page (ui/KeyPages.kt rewritten; BasicPagesUi.COUNT = 2, so the page dots show two).
2. Convert page = two boxes, no calculator number keys, the phone's own keyboard opens by itself when the page is shown:
   - Box 1 (writing): a number or a sum such as "10 ft + 11 in + 10 mm + 10 1/2 in"; grows to 5 lines, then scrolls inside.
     The phone keyboard's Done key works as "=".
   - Box 2 (row): [from unit v] [swap] [to unit v] [=]. A number with no unit counts in the "from" unit; a term with no unit
     takes the unit of the term before it. "10 1/2" (space) = ten and a half; "101/2" (no space) = 50.5.
   - "=" puts the answer in the calculator display and one line in the history; a problem is shown as a short message (Toast).
   - Output unit "ft+in" (Length only): the history line reads "19 ft 2.89 in"; the display gets the feet as a decimal number.
3. Unit list (the dropdown dialog, with a search box): every group of the app's own UnitConvert.GROUPS plus Currency, kinds A to Z.
   Choosing a unit of another kind changes the other box to a unit of that kind. Currency uses the cached rates (open the
   Currency tool once); the codes are the ones of Currency.NAMES (popular first).
4. New engine file engine/UnitExpr.kt (reads and adds the terms; Bangla digits and words work: ফুট, ইঞ্চি, মিলি = mm, যোগ, বিয়োগ).
   Checked with the real Kotlin compiler on the PC: 10 ft + 11 in + 10 mm + 5 in + 7 ft + 10 1/2 in = 19 ft 2.89 in.
5. ui/CalcKeypad.kt: number keys are not drawn while page 2 is shown. ui/CalcScreen.kt: the keypad box is lifted above the keyboard
   (imePadding) only while page 2 is shown.
6. build.gradle.kts: versionCode 349, versionName 0.1.228. STATUS v0.1.227 moved to notes/.

## Not done / notes
- Swiping on the phone's keyboard cannot turn the page to Scientific (the keyboard is a separate system window).
  On page 2 there are no number keys, so the Basic to Scientific flip starts from page 1 only.
- Not asked, so not added: a clear (X) button in box 1, remembering the chosen units, a unit beside the big number.
- Open questions to the user: unit-less sum terms (now: take the previous unit), "মিলি" = mm, light/dark of the new page follows the theme.
- Compose not compiled here. If Android Studio shows an error, send the text; fix goes to 0.1.228.1.
- Parked: - / + buttons on counting boxes; reverse colour-code tab; O codes to P.
- Standing order: after every build push to GitHub lantechbd/OneMate (main) and give the zip; the zip carries app/google-services.json,
  the repository does not. No code/build/zip without "ফাইনাল" or an explicit build order.
