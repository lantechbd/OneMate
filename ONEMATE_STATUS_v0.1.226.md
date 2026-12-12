# ONEMATE STATUS v0.1.226 (versionCode 347)
Date: 13 Dec 2026. Base: v0.1.225 (GitHub lantechbd/OneMate, commit 5d5c671). Built after the user's explicit order
("বিল্ড রেডি করে দেন") following the samples "OneMate key pages circular" (sample pages 1-4 of 13 Dec).

## Changed
1. Basic keyboard, the twelve small keys are now four sideways pages (new file ui/KeyPages.kt, new composable FnGrid;
   the old grid is kept as FnBasicPage in ui/CalcKeypad.kt and is page 1, unchanged):
   1 Basic (as before) | 2 Convert | 3 Currency | 4 Area & Volume.
2. The pages go round: a swipe past page 4 shows page 1, and from page 1 a swipe the other way shows page 4
   (HorizontalPager with a huge page count that starts in the middle).
3. Page marks: the same dots as the Scientific pages (6 dp dots, the active one 14 dp amber, 5 dp apart), in a column
   right of the twelve keys. Drawn by ui/CalcScreen.kt from BasicPagesUi.bounds / BasicPagesUi.page. No page name, no arrows.
4. Page 2 Convert: in-mm, mm-in, ft-m, m-ft, cm-in, in-cm, km-mi, mi-km, kg-lb, lb-kg, C-F, F-C.
   Page 4 Area & Volume: ft2-m2, m2-ft2, acre-ha, ha-acre, in2-cm2, cm2-in2, L-gal(US), gal-L, m3-ft3, ft3-m3, yd2-m2, m2-yd2.
   A conversion key turns the live result (CalcState.resultValue) into the other unit, puts it in the calculator
   (LoadExpression) and writes one history line, for example "Convert  25.4 in = 645.16 mm" (LogLine).
5. Page 3 Currency: USD EUR GBP SAR AED INR MYR SGD JPY CNY KWD to taka, and the key with the two arrows turns the
   direction round (taka to the currency). It uses the rates the Currency tool saved last (readCache in
   ui/CurrencyScreen.kt, now internal). Without saved rates a short message asks the user to open the Currency tool once.
6. Keypad(...) got a last parameter state: CalcState? = null; ui/CalcScreen.kt passes state = state.

## Not done / notes
- Compose not compiled here. v0.1.222 to v0.1.226 have not been built or tested on a phone yet.
- The unit is shown in the history line above the answer, not beside the big number (the sample showed it beside it).
- The pages exist only with the default row style (the one with the twelve small keys, BarStyles earlier + no Keyboard 1);
  the other key styles keep their two pill rows. The one-hand keypad is unchanged.
- No light/dark switch: theme colours come from the Theme page (GColors).
- Rates of page 3 are not live inside the key page; they are the saved rates of the Currency tool.
- Parked: - / + buttons on counting boxes; reverse colour-code tab; O codes to P.
- Standing order: after every build, push to GitHub lantechbd/OneMate (main) and give the zip; the zip carries
  app/google-services.json, the repository does not.
- PIN: no code/build/zip without "ফাইনাল" or an explicit build order.
