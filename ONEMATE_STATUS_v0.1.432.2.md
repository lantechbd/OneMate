# OneMate STATUS v0.1.432.2 (2026-12-27) — mode page header: search, language, three dots
Everything in `notes/ONEMATE_STATUS_v0.1.432.1.md` and `notes/ONEMATE_STATUS_v0.1.432.md` still stands. Khata step 2 = v0.1.433, step 3 = v0.1.434.

## Changed (owner: "Final", samples AGRI-2COL, MENU-VIDEO, PROG-2COL)
- `ToolHeader(menu = true)`:
  - Top right, no boxes: search, the language globe (switches this page between English and Bangla), the three dots.
  - Icon widths 30 / 30 / 26 dp, half the earlier gap.
- Three-dot menu order: Page list, Download (picture / PDF), Notes and warnings, How-to video (only when the page has videos), Mouse, Help. Language left the menu.
- Programmer page checked against the sample (it already uses the same catalog code).
- Version 0.1.432.2 (versionCode 622).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
