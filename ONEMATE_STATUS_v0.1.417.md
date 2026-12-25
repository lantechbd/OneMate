# OneMate STATUS v0.1.417 (2026-12-25) — pull down to reload on every page
Everything in `notes/ONEMATE_STATUS_v0.1.416.md` (and the earlier notes) still stands.

## Changed
- **Pull to reload everywhere** (owner: Electrical, Electronics and every other page). `PullToRefresh` now also wraps the whole app in `MainActivity` (around `CalcScreen()`), so any page that scrolls — Electrical, Electronics, CNC, all tool screens, mode pages, settings — reloads when pulled down from its top and let go.
  - Reload = the same as History/Khata: `app.sync.syncNow()` (server when signed in, the phone when signed out), with the spinner. Values typed on a page stay as they are.
  - Lists that already had their own pull (History, Khata, Recycle Bin, Account) keep it; the outer one gets nothing there, so no double spinner.
  - The mouse wheel still never pulls (`MouseUi.wheeling`).
  - New param `belowStatusBar` (default false): at the root the spinner starts under the status bar. All old calls unchanged.
  - Light look: white spinner disc, Mate blue arc; dark keeps amber.
- Pages that do not scroll (the Basic / Scientific / Convert keypad) have nothing to pull, as before.
- Version 0.1.417 (versionCode 599).

## Open
- #49 bar tracks / divider lines / empty tick fill; #33 PIN 4 rule; #44 RCCB/RCBO marks; #16 dark-look doubles; #12 delete branch "discarded-v0.1.403-404".

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
