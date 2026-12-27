# OneMate STATUS v0.1.432 (2026-12-27) — mode pages: two columns of white cards, search + three-dot menu
Everything in `notes/ONEMATE_STATUS_v0.1.431.md` (and earlier notes) still stands.

## Khata plan (renumbered again)
- Step 1 = v0.1.430 (done).
- Step 2 = v0.1.433: 3 cashbook, 5 auto backup, 8 monthly chart, 9 several khatas, 13 one-by-one reminders, 14 memo / invoice.
- Step 3 = v0.1.434: 15 staff khata, 16 voice entry, 17 stock list.

## Changed (v0.1.432) — light look, every catalog / mode page
Applies to Agriculture, Medical, Electrical, Electronics, Mechanical, Civil, Programmer, the Engineering page and its divisions and departments (CatalogScreen.kt). The dark look is unchanged.

Samples: AGRI / MED / ELEC / ELCN / MECH / CIVIL / ENG-2COL, MENU-2COL.

- Header (`ToolHeader(menu = true)`, new param, default false): back arrow, title, then a search icon and a three-dot icon, both without a box.
  - The search icon opens the search field, as before.
  - The three-dot icon opens a white menu sized to its words. Order: Page list, Download (picture / PDF), Notes and warnings, Language, Mouse, Help.
  - The reference note dialog was split out as `RefNoteDialog(onClose)`, so the menu can open it.
- Basic / Advanced: one white block with a soft shadow; the chosen tab is soft blue (EqSoft) with blue words and count.
- List: the big light block is gone.
  - Each calculator is a white card with a soft shadow (`LightCard`): a Mate blue icon (22 dp, line 1.3), the name, and under it the list number and tag (Partial amber, Soon grey).
  - Two cards per row upright, four sideways. Cards in one row share the tallest height.
  - Names are always 13 sp, never made smaller. They wrap; at most 3 lines, so "Due date, pregnancy age, Bishop" and "Slab, beam, column, footing quantity" show whole.
- Engineering: "Calculators that work now" heading in Mate blue with a grey count and a thin line; its tools and the division / department tiles use the same cards.
- Medical: the not-a-medical-device note is its own white card above the list (kept for Google Play).
- Download on these pages saves what the page export can see (the list scrolls as a lazy list, so a very long list may not be captured whole).
- Version 0.1.432 (versionCode 620).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
