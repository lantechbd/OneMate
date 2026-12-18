# OneMate STATUS v0.1.286 (2026-12-19)
Three changes asked on 18-19 December, on top of v0.1.285. Delivered as two zips (Full and Lite), which differ only in `gradle.properties`.

- K-1 Expand Scientific keyboard: a sideways move of one finger over its number pad (AC 6 7 8 9, % 2 3 4 5, SHIFT 1 0 . =) now turns the page to Basic or Convert, as on the small keyboards (`Modifier.flipZone` in `ui/SciFullKeys.kt`).
- K-2 Convert page small keys (`ConvTop`, `convTone` in `ui/KeyPages.kt`), sample D + D2 chosen by the owner:
  - solid keys with white ink, the same in dark and light: from blue, swap cyan, to green; units blue, teal, green, lime, sand, magenta; "/" deep orange (#E8641B); AC red, abc violet, CE cyan, backspace violet.
  - the two four-square keys keep the earlier look: amber sign on the plain key colour (the right one is amber while the field tiles are on).
  - corner rounding halved: 13 dp to 6.5 dp (top and bottom rows), 9 dp to 4.5 dp (unit row).
- K-3 Page words (`ModeWords` in `ui/KeyPages.kt`, placed in `ui/CalcScreen.kt`), sample T1:
  - the row Basic, Scientific, Convert stands above the answer box now; the box starts 30 dp lower at its top (keys and the "0" stay where they were).
  - two more words, Electrical and Electronics: a tap opens the list of that mode (Back returns). They are not part of the page-turn swipe yet.
  - the row can be moved sideways when the five words are wider than the screen (Bangla names).
- Not in this build (design agreed or under discussion, see the chat of 19 December): new Electrical home page (K-4), Electronics circuit board with drag, drop, wires and live animation (K-5), ICs and controller board (K-6), daily tools (K-7), meter / scope / tips (K-8), drawing tools (K-9), PCB with auto-route and SVG (K-10), Gerber (K-11).
- Play Store work is parked by the owner (PS-6, PS-8 to PS-11).
- Two versions: Full = `onemate.measure=true`, `onemate.draw=true`; Lite = both false. `onemate.fonts=false` in both. The GitHub repo keeps the Full switches.
- Checked: bracket balance before and after, call sites of `ModeWords` and `convTone`. Not compiled, not tested on a phone.
- Version 0.1.286 (versionCode 429).
