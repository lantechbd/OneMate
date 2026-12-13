# OneMate STATUS v0.1.255 (13 Dec 2026)

Base: v0.1.254 (commit 050e0aa). versionCode 383. Compose not compiled here; bracket balance and kotlinc syntax grep clean on edited files (CalcScreen, GenericToolScreen, ToolParts, PageExport, ToolChrome, ReferenceNote). Never run on a phone.

## Done
- 158 (box-tool pages, GenericToolScreen): header Export button (download icon) beside the warning icon; both icons sit in a small rounded box (GColors.Surface), no outline. Bottom sheet "Export whole page": PDF Picture, PDF Editable text, PNG, JPG; ticks "Open the folded cards first" (Ohm page) and "4K size" (PNG/JPG); buttons Save (Downloads/OneMate) and Share.
  - PageExport.kt: capturePage scrolls the body in steps (80 % step), PixelCopy of the window each step, joins the pictures with the header/inputs part above and the part below. Memory cap 24 million pixels: a very long page is shrunk. 4K = enlarged to 3840 px wide (no new detail; may stay smaller on a long page).
  - PDF Picture: A4 pages, each a slice of the picture. PDF Editable text: texts read from the Compose semantics tree (RootForTest, InternalComposeUiApi opt-in) while scrolling, grouped into lines, drawn with StaticLayout as real text (pictures, graphs and the resistor are not in it; copying Bangla conjuncts may break).
  - The "preparing" box is a Dialog window, so it is not in the picture.
  - Narrow screens: below 350 dp the icon inside More is dropped; below 310 dp the export button moves into the More list; the name box shrinks with an ellipsis.
- 159 (box-tool pages): ToolChrome.kt. A scroll of 56 dp (finger up) slides away the OneMate row, tool header and chips (inputs stay pinned at the top); a drag of 28 dp down shows them as a floating bar with a shadow over the page (page does not move); finger up hides it again; a drag down at the page top puts them back in place. The header block is one composable drawn on top; a Spacer keeps its room (animated 200 ms). Variant "ক": the floating bar covers the top of the inputs while it is shown.
- Files: new ToolChrome.kt, PageExport.kt; changed CalcScreen.kt (tool container Box, OneMate row overlay), GenericToolScreen.kt, ToolParts.kt (ToolChips onExport, ToolHeader onExport), ReferenceNote.kt (RefNoteIcon boxed), ScreenSnap.kt (activityOf, captureScreen now internal).

## Not done / notes
- Export button only on GenericToolScreen pages (Ohm and the other box tools). Pages with their own screens (Base-N, Algebra, Statistics, Text tool, Equation, Function) have no Export or sliding header yet.
- SVG and share-link of the whole page: not built (SVG impossible for a Compose page; link needs a server).
- Compose not compiled; first build may show errors (likely spots: RootForTest opt-in, SemanticsNode.boundsInWindow, nestedScroll connection).

## Open
- 30, 3, 53 need phone screenshots; 71, 56 need user description; 125 big. Parked: 9, 44, 80, 148. Cancelled: 58, 73, 150, 153.
- Play Store: Data safety must list camera/ARCore; same reference-only note in Terms; have a lawyer read it.
