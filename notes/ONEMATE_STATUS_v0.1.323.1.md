# OneMate STATUS v0.1.323.1 (2026-12-19)
On top of v0.1.322: the owner chose the styles of the samples OneMate-UI-pagechooser/electronics-header/examples-round1 (A with icons and names centred, B, C) and asked for the zoom and pan fixes.
- Page chooser (`PageChooserSheet`, ui/ElectricalHome.kt): 2 x 3 tiles, icon over name, both centred; open page in amber fill; fills only.
- Electronics header (`ToolHeader`, new params oneBox and warnLit, ui/ToolParts.kt; `RefNoteIcon` got tint and cell): the warning, download and four-square icons now sit in the one box with the ? and globe, all white; the warning turns amber only when the board has a fault (`boardTips` fault flag). Other pages keep their old header.
- Examples list (ui/ElectronicsBoard.kt): four groups (Basics 0-2, Sensors 4-5, Logic 3,7,8, Timing and control 6,9; anything else under More), one full-width row each.
- Zoom (fixed in 0.1.323.1): only the board grid keeps its own zoom and two-finger move, even while the whole page is zoomed (AppZoom.always, ownsPinch(always = true)); the rest of the page (header, lists) takes the full-page zoom as before. A double tap on the grid does not reset the page zoom. The first 0.1.323 wrongly switched the page zoom off for the whole page.
- Pan: a quick tap and then a second touch that is dragged moves the board, with any tool (a double tap without a drag still acts as two taps). The Pan tool and two-finger pan stay.
- NOT in this build: the mouse everywhere (item 40), waiting for the owner's choice of one or two steps.
- Not compiled, not tested on a phone. versionCode 479.
