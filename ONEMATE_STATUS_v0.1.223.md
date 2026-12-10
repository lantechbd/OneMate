# ONEMATE STATUS v0.1.223 (versionCode 344)
Date: 11 Dec 2026. Base: v0.1.222 (GitHub lantechbd/OneMate, commit 4470695). Built after the user's explicit order
(items 37, 31 and 32 of the chat list in one build). v0.1.222 had not been compiled or tested on a phone yet.

## Changed
1. Scientific key pages go round (ui/SciKeypad.kt): after the last page comes the first and before the first the last,
   by swipe and by mouse wheel, in the normal, full-screen and sideways keyboards. The page dots are unchanged.
2. Input units in the number boxes (ui/GenericToolScreen.kt): ToolKind got `units` and `unitStart`; a box with units
   shows a small unit chip, a tap moves to the next unit, and the number goes to the formula in the base unit.
   The chosen units are saved with the typed values (ToolMemory key + "#units").
   Ohm: Voltage mV / V / kV (starts at V), Current µA / mA / A (starts at A); the box names are now Voltage and Current.
3. Ohm, power rating: the list became a grid of four columns (ui/ResistorPanel.kt, WattDialog); too-small ratings are
   dimmed and marked, the drawing grows with the rating.
4. Ohm, more resistor types (19 in all, grouped FIXED / VARIABLE / SPECIAL in the list, each with its own drawing):
   added MELF (colour bands), metal foil, resistor network, current sense (printed value), potentiometer, trimmer,
   rheostat (advice: set to the value, track of 1-2-5 value or larger), thermistor NTC and PTC, LDR, varistor
   (a short note instead of a code; no watt, band or tolerance choice).
5. Ohm, less height: drawing 40 dp (was 46), smaller gaps in the card and the panel.

## Not done / notes
- Compose not compiled here (bracket counts checked only). Sizes are estimates; adjust after a phone screenshot.
- The Ohm card can still be taller than the free room on small phones; then the answer area scrolls.
- The unit chip changes by tap (next unit), it does not open a list.
- Units exist only on the Ohm page so far; other tools can get them by filling `units` in their ToolKind.
- Parked: − / + buttons on counting boxes; reverse colour-code tab (colours to value).
- google-services.json and the feedback Code.gs are not in the repository; copy them from the local project.
- Standing order: after every build, push to GitHub lantechbd/OneMate (main) and give the zip.
- PIN: no code/build/zip without "ফাইনাল" or an explicit build order.
