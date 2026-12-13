# OneMate STATUS v0.1.248 (13 Dec 2026)

Base: v0.1.247 (commit 50d61c7). versionCode 374. Compose is never compiled here: v0.1.236-248 are unverified on a phone.

## Done in v0.1.248
- 123: Basic / Scientific / Convert words moved 9 dp up (CalcScreen, ModeWords top 10 dp).
- 124: Result picture is now embedded step 6 on the 15 component pages (ResultPanel embedded=true: no Close, no header, board sized by scene aspect; PicturePeek hidden on those pages).
- 126: Circuit Lab blocks have no outline; two wires (L amber / N blue, DC+ / DC-) with terminal dots and flowing dots; legend; two-wire drop to the second row.
- 127: Circuit Lab values are typed: tap a block -> editor strip + page keypad (LabEdit holder), preset chips, live recompute. The page's own part (cap, inductor, transformer, diode) links to the page's number box (LabOwn.box). Resistor / LED-R own values are computed, not editable.
- 128: ToolChips compact=true: selected-tool name box (soft grey, white text) + white "More" button when a selector has more than 4 options (8 call sites).
- 129: "tap a box to edit" grey; Use in calculator / Copy / Share white (panel pages).
- 130: panel pages: all input boxes same grey, amber cursor in the active box.

## Caveats
- Compose not compiled; kotlinc syntax check only (no syntax/redeclaration errors).
- Compact tab style only for selectors with more than 4 options.
- Step 6 shows only after a result exists.
- Lab ripple / bridge drop / transformer current are approximate.

## Open
- 30, 3, 53 need phone screenshots; 71, 56 need user description; 125 (apply 5-6 section style to remaining engineering pages) big, later.
- Parked: 9, 44, 80. Cancelled: 58, 73.
- Waiting on user: phone result of v0.1.247/248, a screenshot of a component page scrolled to the very top.
- Play Store: Data safety must list camera/ARCore.
