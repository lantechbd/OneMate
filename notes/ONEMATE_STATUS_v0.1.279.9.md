# OneMate STATUS v0.1.279.9 (2026-12-14)
- Zoom is per page now: when the place changes (Account/History/Khata page, a tool, the More sheet, back to the calculator) the app zoom goes back to 100 %, so the new page opens at normal size; pinch zoom works on it from there. Code: `AppZoom.reset()` in ui/AppZoom.kt, called by a LaunchedEffect on `nav.screen / nav.tool / nav.modes` in ui/CalcScreen.kt.
- Side effect (by design): going back to a page does not bring back its old zoom.
- Not compiled or tested on a phone here. Version 0.1.279.9 (versionCode 421).
