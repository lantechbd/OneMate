# OneMate STATUS v0.1.317 (2026-12-19)
On top of v0.1.316.1: item 26, the four-square page menu on the Electrical, Electronics and CNC pages (sample `OneMate-page-menu-round2.png`, owner said "perfect").
- The row of page words (`PageWords`) is gone from the three pages (the composable stays in `ElectricalHome.kt`, unused).
- `ToolHeader` has `onPages`; `PagesButton` (`ui/PageExport.kt`) stands right of the download icon. A tap opens `PageChooserSheet`, which now takes `current` (the open full page, amber) and hangs under the icon at the top right; Back or a tap outside closes it. `CalcScreen` passes `current` from `nav.tool`.
- Not compiled, not tested on a phone. Version 0.1.317 (versionCode 470).
