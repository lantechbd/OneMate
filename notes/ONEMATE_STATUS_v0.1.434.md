# OneMate STATUS v0.1.434 (2026-12-27) — Convert and Currency pages in the new light style
Everything in `notes/ONEMATE_STATUS_v0.1.433.md` and earlier notes still stands.

## Khata plan (renumbered)
- Step 2 = v0.1.435: 3 cashbook, 5 auto backup, 8 monthly chart, 9 several khatas, 13 one-by-one reminders, 14 memo / invoice.
- Step 3 = v0.1.436: 15 staff khata, 16 voice entry, 17 stock list.

## Changed (owner: "Final", sample CONVERT-NEW) — light look only
- Convert (ConvertScreen.kt):
  - Header: `ToolHeader(menu = true)`. The search icon puts the cursor in the search field.
  - Search field: round, white, soft shadow, search sign.
  - Categories and groups: two white cards per row (equal height per row), each with a thin Mate blue icon (22 dp, 1.3), the name, and a small grey line; favourite stars are kept.
  - "1 groups" → "1 group".
- Currency (CurrencyScreen.kt):
  - Header: menu style; the search icon opens the currency list.
  - From / swap / To boxes: white with a soft shadow; the swap sign is a Mate blue arrow icon.
  - "Refresh rates" is a soft blue button with a turning-arrow icon.
  - Keypad unchanged (same as the Electrical page).
- Version 0.1.434 (versionCode 625).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
