# OneMate STATUS v0.1.380 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.379.md` still stands. All changes are for the simple light look; the dark look keeps the old pages.

## What changed
- **Screen capture (crop) page** (samples E74-A, E75-B, E76, E77; `ScreenSnap.kt`, `SnapLight`):
  - Dark backdrop (1F2125) with the picture inset 20 / 36 dp, so it stands apart from the app.
  - Crop frame blue (4D8DF7), 2 dp, a faint grid of thirds and thick blue corner brackets; the four-corner (perspective) mode keeps its dots, in blue.
  - Right side: a white handle (grey arrow) and a white column with words: Share (blue), Edit, Copy, Close (red); the open one is soft blue.
  - Share panel: white card, "File type" switch PNG / JPG / SVG / PDF in one row, then Save, Share file, Read text, Ask AI, Send to AI as rows with an icon, a small line under the name and an arrow.
  - Edit panel: white card "Edit the picture", eight tiles in two columns with names (Turn left, Turn right, Flip side, Flip up, Perspective, Contrast, Undo, Reset); a tool that is on is soft blue, Undo is faint when there is nothing to undo.
- **History page** (sample E80; `Screens.kt` `LightHistoryRow`, `HistLightMenu`, `historyDayGroups`; `HistoryDates.kt` `HistoryLightTabs`):
  - Bare back arrow and title; search, star and a three-dot menu (Select, Deleted lines, Clear all).
  - Date filters All / 7 / 15 / 30 days / Custom as tabs in a light block (blue with a blue line when chosen); Custom opens the same calendar.
  - Lines grouped under PINNED, TODAY, YESTERDAY or the date; the sync state at the right of the first heading.
  - Each line: a tile for its page (blue sum, green scientific, amber tool), name or "+ name", the sum, the result, the time, star, copy and a three-dot menu (Pin, Lock, Add to Khata, View, Add to the sum, Import, Export, Remove in red). Details / Steps and Split here stay. Long press still marks lines; the marking mode keeps the old cards.
- **Settings page** (sample E81; `SettingsThemes.kt` `LightSettings`, `AccountScreen.kt`):
  - Back arrow and "Settings"; a round grey search field with the sliders icon.
  - Profile card (photo, name, "Synced with Google" or the state, a blue Manage chip) in place of the Account row; it opens Account as before.
  - Grey headings; each group in one block with thin lines; soft-tinted icon tiles; values in grey (the theme name short, e.g. "Clean"). The chosen Settings theme is used only in the dark look.
- Version 0.1.380 (versionCode 551). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Mouse pad outlines: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard, light look (`Features.expandWordRow = false`, v0.1.369).

## Not done / to check
- Not compiled. Check on a phone: page capture (crop corners, Share and Edit panels, Copy, Close, Ask AI); History (tabs, Custom dates, headings, the row menu, rename, star, copy, long press to mark, Select from the menu, Clear all, Deleted lines); Settings (profile card opens Account, each row opens under itself, search).
- The Edit panel covers part of the picture while open (as in E77; dragging it was offered, not asked).
- Open: "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
