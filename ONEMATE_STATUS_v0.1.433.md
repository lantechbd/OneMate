# OneMate STATUS v0.1.433 (2026-12-27) — calculator pages (Finance and the others on GenericToolScreen): new header, white boxes, Electrical keypad
Everything in `notes/ONEMATE_STATUS_v0.1.432.3.md` and earlier notes still stands.

## Khata plan (renumbered)
- Step 2 = v0.1.434: 3 cashbook, 5 auto backup, 8 monthly chart, 9 several khatas, 13 one-by-one reminders, 14 memo / invoice.
- Step 3 = v0.1.435: 15 staff khata, 16 voice entry, 17 stock list.

## Changed (owner: "Final", sample FINANCE-NEW)
Light look only. Applies to every calculator page drawn by GenericToolScreen (Finance, Ohm, the engineering and the other generic tools).
- Header: `ToolHeader(menu = true)`.
  - Top right: search, language, three dots.
  - Menu: Page list, Download, Notes and warnings, How-to video, Mouse, Help.
  - The box next to the tool chip (warning, download, four squares) is gone (`ToolChips(hideBox = true)`, new param). The tool chip (FV …) still opens the tool list.
- Number boxes: white with a soft shadow; the box being typed in has a 2 dp Mate blue ring (was grey with an amber ring). "tap a box to edit" is Mate blue.
- Keypad (`ToolKeypadCompact`): the light look always draws the one CE key, as on the Electrical page.
  - Where negative numbers are allowed (Finance and other signed tools), a long press on CE changes the sign. The separate ± key is no longer drawn in the light look; the dark look is unchanged.
  - This also applies to the other screens that use this keypad with a sign.
- Version 0.1.433 (versionCode 624).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
