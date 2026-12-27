# OneMate STATUS v0.1.436 (2026-12-27) — Convert and Currency pages in the new light style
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

## v0.1.435 (versionCode 626) — QR code and Date pages, light look (sample QR-DATE-NEW, approved "Final")
- QrScreen: header uses the three-dot menu (search, globe, ⋮; Page list goes to PageChooser), so the full title "QR code" shows.
- QrScreen: new QrLightButton — Last answer / Paste / Clear as white cards with soft shadow; Paste blue with clipboard icon, Clear red with cross, Last answer grey when there is no last answer. Dark look unchanged (RefButton).
- ToolParts ToolChips capsule tab row (used by Date and other 2-4 tab tools): in the light look a white block (whiteSoft, 44dp, 4dp padding), selected tab EqSoft with BlueDeep text.
- Date page header, white input boxes and the Electrical keypad already came with v0.1.433 (GenericToolScreen).

## v0.1.436 (versionCode 627) — Scan page tip label (sample SCAN-TIPS, approved "Final")
- ScanScreen: the third "For a good scan" tip now reads "1 sum" / "১টি অঙ্ক" (was "One sum at a time" / "একবারে একটি অঙ্ক") so it fits on one line and the three tip cards stay the same height. Design unchanged.
- Khata step 2 moves to v0.1.437, step 3 to v0.1.438.
