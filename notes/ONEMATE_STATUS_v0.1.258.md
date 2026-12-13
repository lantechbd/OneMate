# OneMate STATUS v0.1.258 (13 Dec 2026)

Base: v0.1.257 (commit fc08a4f). versionCode 386. Compose not compiled here; bracket balance and kotlinc syntax grep clean on edited files. v0.1.257 build result not yet reported by the user.

## Done
- 161 (corrected): only the OneMate menu row and the tool header row (back arrow + title line) stay fixed. The chips row (Ohm / warning / export / More), the input boxes (panel pages) and everything below move up as one normal page. Works by a collapsing block: the leading block moves up first, then the body scrolls (PageCollapse in ToolChrome.kt, Modifier.collapseHost). Pages with a bottom keypad (simple box tools) keep the inputs and keypad at the bottom; only the chips move up with the answer.
- The floating / hiding header (159) is removed: ToolChrome now only keeps the OneMate row height (used by the export picture); ChromeAnim, nested hide/float code gone.
- 162: independent overlay scrollbar (PageScrollBar): thin 8 dp bar at the right screen edge drawn over the page, so the text on its left is not narrowed; it shows the position in the whole page, a held thumb turns wide and amber and can be dragged; a round up button returns to the top after scrolling down. Touch area is only the thumb, so text beside the track stays tappable. Added to box tools (GenericToolScreen) and the six own-layout screens (Base-N, Algebra, Statistics, Equation, Function, Text tools).
- The five own-layout screens now put ToolChips at the start of their content (header lambda only holds ToolHeader).
- Export (v0.1.255) still includes the OneMate row and resets the page to its top before the picture.

## Not changed / notes
- 71, 56 need the user's description; 125 needs a concrete page list.
- Export and the one-page scroll still missing on pages outside the box tools and the six screens (Convert, Currency, Graph, Matrix, Chemistry, Notebook, QR, Measure and so on).
- Compose not compiled; unverified on phone. Things to check on phone: the chips row moves up with the page; the scrollbar thumb follows and drags; the up button; Export still produces the full page.

## Open
- 30, 3, 53 need phone screenshots; 71, 56 need user description; 125 big. Parked: 9, 44, 80, 148. Cancelled: 58, 73, 150, 153, 159.
- Play Store: Data safety must list camera/ARCore; same reference-only note in Terms; have a lawyer read it.
