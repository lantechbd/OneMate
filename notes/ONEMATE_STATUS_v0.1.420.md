# OneMate STATUS v0.1.420 (2026-12-26) — no "#" over the blinking number
Everything in `notes/ONEMATE_STATUS_v0.1.419.1.md` (and the earlier notes) still stands.

## Changed
- Owner: while a number blinks after + − × ÷ (the save hint), only the number blinks; the amber "#" bubble is gone on every page.
  - `HashBubble` (NumberHintUi.kt) now draws nothing: an invisible 22 dp tap spot over the number keeps the note on a tap (Basic, Scientific, history lines in CalcDisplay).
  - Convert page (KeyPages.kt): the "#" beside the line is removed; a tap on the blinking number itself still opens its note.
- Version 0.1.420 (versionCode 604).

## Waiting
- 64 Khata compact design: owner to pick K7-1 / K7-2 / K7-3, then "ফাইনাল".

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
