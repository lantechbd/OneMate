# OneMate STATUS v0.1.300.1 (2026-12-19)
Correction on top of v0.1.300, asked by the owner: the Share/Download of v0.1.299 was a plain text pair of buttons that the owner had not asked for; he wanted the same system as the home pages (the header download icon, the page export sheet).

- The text buttons (`PageShareRow`) are gone from the Electrical, Electronics and CNC pages. Each of the three pages now has the header download icon next to the warning (NB) icon, as on the Engineering page: it opens the same page export sheet (picture or PDF, Share or Save to Downloads/OneMate) through the pieces of `ChromePageHost`.
- New helpers in `ui/ChromePage.kt`: `exportPageRect`, `exportScrollBody`, `PageExportLayer`. Electrical and CNC export the whole scrolling page; the Electronics board (no scroll) exports the screen as it stands.
- Not compiled, not tested on a phone. The Convert page has no export yet (K-29, owner has not decided).
- Version 0.1.300.1 (versionCode 449). Two zips (Full and Lite), different only in `gradle.properties`.
