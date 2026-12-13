# OneMate STATUS v0.1.256 (13 Dec 2026)

Base: v0.1.255 (commit bca8898). versionCode 384. Compose not compiled here; bracket balance and kotlinc syntax grep clean on edited files. v0.1.255 was not yet reported built/tested by the user when this was made.

## Done
- 158 and 159 on the six screens that have their own layout: Base-N, Algebra (Cas), Statistics, Equation, Function tools, Text tools. Same behaviour as the box tools: Export button (download icon in the header) with the sheet (PDF Picture, PDF Editable text, PNG, JPG, optional 4K, Save/Share), and the header block (OneMate row, tool header, chips) slides away on scroll and floats back on a short drag down.
- New ChromePage.kt: ChromePage state holder, ChromePageHost (replaces the root Column; header drawn on top with a Spacer for its room), Modifier.chromeScroll(page) (replaces verticalScroll(rememberScrollState())) and Modifier.chromeBody(page, state) for a scroll state the screen already owns (Statistics table).
- PageExport.kt: capturePage / runPageExport accept a null scroll state (page body does not scroll: one screen picture).
- ToolHeader: the export icon shows whenever onExport is given (box tools with a More row keep it in the chips row, not in the header).

## Not changed / notes
- 71 and 56 need the user's description; 125 has no concrete list: not built.
- Export button does not exist on pages outside these (Convert, Currency, Graph, Matrix, Chemistry, Periodic, Notebook, QR, Measure and so on).
- On these six screens the header block is the header and the chips row only; the Base-N chips row that sits inside the Result tab and the tab bars stay in the page body.
- Compose not compiled; unverified on phone.

## Open
- 30, 3, 53 need phone screenshots; 71, 56 need user description; 125 big. Parked: 9, 44, 80, 148. Cancelled: 58, 73, 150, 153.
- Play Store: Data safety must list camera/ARCore; same reference-only note in Terms; have a lawyer read it.
