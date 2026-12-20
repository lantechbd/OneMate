# OneMate STATUS v0.1.330 (2026-12-19)
Item 48: PCB export sheet.
- New `ui/PcbExport.kt` (`PcbExportSheet`): opened by the new "Export" button in the PCB panel (`ui/PcbView.kt`; the old "Save SVG" and "Gerber" buttons stay). Full-screen dialog: format chips (SVG vector, PNG HD, JPG HD, PDF), "All" row, numbered section rows with a small picture and a round tick, bottom panel with Save (n) and Share (n).
- Sections (one file each): 1 Board outline, 2 Top copper (only on 2+ layer boards), 3 Bottom copper, 4 Silkscreen, 5 Drill holes, 6 Full board picture. Default pick: Full board picture.
- SVG: `PcbSvg.build(..., section)` got a `section` parameter (default FULL, so the old call is unchanged); sections draw the board plus one kind of item; units stay mm; lines have round caps (true vectors).
- PNG (transparent corners) and JPG (white corners) are drawn with the same colours at up to 40 px per mm, longest side capped at 4096 px; PDF is one page at the real board size (picture inside).
- Save writes into Downloads/OneMate (Android 10+; on older phones it says to use Share); Share opens one share sheet with all picked files. Work runs off the main thread.
- Checked: the whole engine folder compiles (kotlinc 2.2.20). UI files NOT compiled, nothing run on a phone. Bracket balance of PcbExport.kt checked.
- Version 0.1.330 (versionCode 487).
