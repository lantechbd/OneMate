# OneMate STATUS v0.1.431 (2026-12-26) — Application manual: Mate blue icons (MN-2), Electronics-style icon box
Everything in `notes/ONEMATE_STATUS_v0.1.430.1.md` and `notes/ONEMATE_STATUS_v0.1.430.md` still stands.

## Khata plan (renumbered)
- Step 1 = v0.1.430 (done).
- Step 2 = v0.1.432 (was .431): 3 cashbook, 5 auto backup, 8 monthly chart, 9 several khatas, 13 one-by-one reminders, 14 memo / invoice.
- Step 3 = v0.1.433: 15 staff khata, 16 voice entry, 17 stock list.

## Changed (v0.1.431)
- Application manual, light look (sample MN-2):
  - Topic and tool icons in Mate blue #2F6FDB with a thinner line 1.2 (was amber 1.7), same 30 dp size. `PageTileIcon` gained `ink: Color? = null, stroke: Float? = null` (other pages unchanged).
  - "Tools" heading in Mate blue.
- Application manual header (owner: "the same as Electronics"): `ToolHeader(oneBox = true, onExport, onPages)` → one white box with warning | download | four squares | ? | globe | mouse; back arrow kept; a long title ends with "…".
  - Download opens the usual page export sheet (picture / PDF of the list or the open topic; `rememberChromePage`, `exportPageRect`, `exportScrollBody`, `PageExportLayer(…, "OneMate Manual")`).
  - Four squares open the page list (`PageChooser.show()`).
- Version 0.1.431 (versionCode 619).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
