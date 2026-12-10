# ONEMATE STATUS v0.1.222 (versionCode 343)
Date: 11 Dec 2026. Base: v0.1.221 (GitHub lantechbd/OneMate, commit e856778). Built after the user's explicit order
("এখন একটা বিল্ড করেন"). Samples approved in chat: A5 + T2 + W1, Ohm sample 2, type/watt flow.

## Changed
1. Tool header, every tool page (ui/ToolParts.kt, ToolHeader): the title stays on one line (20 / 18 / 16 sp by length,
   then an ellipsis); the back arrow and the box icons use the text colour (white on dark) instead of amber; the search
   icon moved inside the icon box (search | video | ? | language); the page-capture button (FullSnapPart) left the row,
   its code is untouched in ScreenSnap.kt.
2. Option row, every page that uses ToolChips: the options sit in one capsule (40 dp, chosen one amber); "More" is a
   separate square button with a four-squares icon.
3. Typed-number tools (ui/GenericToolScreen.kt, all modes): answers in one card (new ui/ToolResultCard.kt) with a RESULT
   badge, the main answer large in amber, the other answers side by side when short (else one per line as before);
   hours are also shown as days/hours/minutes. Input boxes are lower with the name inside the box and an
   "INPUTS / tap a box to edit" line. New lower keypad (ToolKeypadCompact, 46 dp keys): 7-8-9-⌫ / 4-5-6-AC /
   1-2-3 / 0-.-00 with a tall amber Next; "=" is gone; "±" shares the AC key on tools that take negative numbers.
   ToolKind got three optional fields: mainRow, signed, panel.
4. Battery pack: mainRow = "run time", signed = false. Engine unchanged.
5. Ohm (first part): mainRow = "R", signed = false, panel = "resistor" (new ui/ResistorPanel.kt): drawing of the
   resistor with colour bands, meaning of each band, 3/4/5/6 bands, tolerance ±1/2/5/10 % (3 bands = ±20 %), unit of
   the answer (Auto/Ω/kΩ/MΩ), type list with drawn icons (carbon film, metal film, metal oxide, carbon composition,
   wirewound, fusible, cement, SMD chip), power-rating list (too-small ratings dimmed, recommended = first rating
   at least 1.5 × the power), nearest standard value (E6…E96) and its range. SMD shows the printed code and case size,
   cement shows printed text.

## Not done / notes
- Compose not compiled here (bracket counts checked only). All sizes are estimates; adjust after a phone screenshot.
- Ohm page: the card is taller than the free room, so the answer area scrolls a little on most phones.
- Ohm inputs still take plain volts and amps (no mV / mA unit choice in the boxes yet).
- Resistor types not yet in the list: MELF, metal foil, network, current-sense, potentiometer, trimmer, rheostat,
  thermistor (NTC/PTC), LDR, varistor.
- Power-rating list is a list, not the 4-column grid of the sample.
- Matrix and Statistics pages keep the old keypad (they need "=" and "±").
- "=" used to fill empty boxes with 0; now every box must be typed.
- Parked: − / + buttons on counting boxes (series / parallel); reverse colour-code tab (colours to value).
- google-services.json and the feedback Code.gs are not in the repository; copy them from the local project.
- PIN: no code/build/zip without "ফাইনাল" or an explicit build order.
