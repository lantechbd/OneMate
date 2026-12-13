# OneMate STATUS v0.1.254 (13 Dec 2026)

Base: v0.1.253.1 (commit 60f70e7). versionCode 382. Compose not compiled here; bracket balance and kotlinc syntax grep clean on edited files; call sites grepped.

## Done
- 146: step numbers follow the page language (2 in English, ২ in Bangla) - SectionHead (CircuitLabPanel.kt).
- 151: step badge and title use the Ohm light blue (OhmBlue = 0xFF7CC4FF).
- 149: unit chips of every number box open a drop-down list (UnitMenu.kt, UnitMenuChip, Popup) instead of cycling; chosen unit marked amber. Used in GenericToolScreen, so all pages built on it.
- 147: "Default" button in the INPUTS row of GenericToolScreen: boxes, units, resistor, safe, passive, xf, comp, Circuit Lab, keypad go back to the page start (resetTick keys the state holders).
- 152: tool kinds (box names, tool names, hints) were built once in English; CalcScreen now rebuilds them when the page language changes (remember key UiSettings.shownBangla).
- 154: Circuit Lab block symbols and wires half as thick (symbol stroke h*0.04, wire 1 dp).
- 155: result picture on a page (step 6) has a drag grip under the board: taller up to +200 %, shorter down to -40 %.
- 156: Ohm page step 5 graph on a white board: V-I line and P-I curve switch, numbers on both axes, dot with dashed lines for the user's values (ComponentGraphs.kt, OhmGraph).
- 157: fold buttons in the look of the home chips: pill "Hide all / Show all" with double chevron, round-ended chevron button on each card (FoldMark, FoldBar).

## Not changed / notes
- 153 ("পারবেন।" cut line): not a bug; the page scrolls under the pinned input boxes, so the first line of a hint went out of view.
- 148 (pull down to reset) not built; 150 (phase switch in steps 7 and 10) dropped: phase does not change the Ohm page maths.
- Compose not compiled; unverified on phone.

## Open
- 158: export the whole page (home to end) as PDF / PNG / JPG / SVG / share link: asked, not built (see reply).
- 30, 3, 53 need phone screenshots; 71, 56 need user description; 125 big. Parked: 9, 44, 80. Cancelled: 58, 73.
- Play Store: Data safety must list camera/ARCore; same reference-only note in Terms.
