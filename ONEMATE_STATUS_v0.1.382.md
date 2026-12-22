# OneMate STATUS v0.1.382 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.381.md` and `notes/ONEMATE_STATUS_v0.1.381.1.md` still stands. All changes are for the simple light look; the dark look is unchanged.

## What changed: the standard component page (Ohm and every Electrical / Electronics component page) (samples E87 to E92)
- The Electrical and Electronics home pages stay as they are; this is the page a component opens from them.
- **Step numbers follow the steps shown.** Safe choices, Running cost, Protection devices and UPS / IPS were fixed as 7, 8, 9, 10; now every step after the result picture takes the next number (`stepNo(stepAt++)` in `GenericToolScreen.kt`). A page that skips a step has no gap, and new steps can be added at the end in order.
- Header: a bare back arrow (`ToolHeader(plainBack)`).
- Tool row (`ToolChips`, compact row): the open tool's name (Ω Ohm) in a soft blue chip on the left; on the right one light box with the warning, the export and the four squares of the tool list (no "More" word; squares taller with a thinner line).
- Over-50 V warning: a soft red card with a lightning mark.
- Step headings (`SectionHead`): a soft blue number and a dark title instead of the dark blue bar. Step 2 (Own circuit) has nothing to fold, so it is always open.
- Choice chips (`Chip`): soft blue when chosen, light grey otherwise.
- GOOD / NOT BELOW boxes (`Cell`): white, the value green for GOOD and dark amber for NOT BELOW.
- Cards that fold (`SubCard`): light grey, a small grey chevron instead of the big round button.
- Hide all / Show all (`FoldBar`): two small blue words at the right.
- Protection device tags: soft colours (NEEDED blue, GOOD CHOICE green, OPTION amber, NOT NEEDED grey, OLD · AVOID and MOTORS ONLY red), never broken over two lines.
- "Reference only" (`ReferenceNoteCard`): one short line under each advice step; a tap opens the full text, another tap folds it.
- Version 0.1.382 (versionCode 554). `google-services.json` inside both zips, not in GitHub.

## Not changed in this build (honest list)
- The value boxes, the result card and the resistor picture, the Circuit Lab blocks, the graph and the result picture keep their present drawing; they already show on light cards. Their finer look from E92 (white graph box, soft buttons in the result picture) can follow in a next step.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Mouse pad outlines: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard, light look (`Features.expandWordRow = false`, v0.1.369).

## Not done / to check
- Not compiled. Check on the Ohm page and a few other component pages (a capacitor or transformer page, and a "gen:" page that skips steps): the numbers run 1, 2, 3 … with no gap; the tool row box (warning opens the note, export opens the export, squares open the list); folding of the cards; Hide all / Show all; the Reference only line.
- Open: "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
