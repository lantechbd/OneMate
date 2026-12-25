# OneMate STATUS v0.1.419 (2026-12-25) — Khata, Scan, Midnight blue pad, Settings in Mate blue (samples K1, S1, M1, ST1/ST2)
Everything in `notes/ONEMATE_STATUS_v0.1.418.md` (and the earlier notes) still stands.

## 57 Khata home (light look) — sample K1
- One scrolling list: **1 Balance** (white card: You will get / You will give white tiles with the number of customers, the net, and Report · Mark · Deleted pills) and **2 Customers** (demo note, due strip, white search, All / Get / Give / Settled tabs, sort), then every customer on its own white card with a light shadow (initials in a soft circle of a colour taken from the name, phone · last day, amount and tag in green / blue).
- Header: one white icon box: warning, report chart, ?, globe (page language), mouse, ⋮ (help, video, deleted customers). Mark moved into section 1; mark mode unchanged.
- New customer: Mate blue with white words.
- **10 demo customers** (`khataDemo()`, ids `demo_0..9`, Bangla names in Bangla): shown only while the khata has no customer and the flag `demoGone` (prefs `onemate_khata_ui`) is not set. Never saved, never uploaded, not in reports or backups (they live only on this screen). A tap shows a short note instead of opening. As soon as a real customer exists the flag is set and the demos never return.
- Not done from the sample: the "Reminder" and "Backup" buttons (no such khata features yet) — the pills are Report, Mark, Deleted; no download icon in the header (khata export is in mark mode).

## 58 Scan (light look) — sample S1
- Header: the warning icon is inside the icon box (`oneBox`).
- Numbered white sections (`ProFold`): 1 Scan (white viewfinder with shadow, Take a photo soft blue, Gallery white with shadow), 2 For a good scan (three white tip tiles), 3 Sum and answer (Expression and Answer headings, answer in Mate blue, Use in the calculator soft blue, faded until there is a sum).
- `RefField` (all pages) in the light look: white with a light shadow instead of the grey box.

## 59 Mouse pad — sample M1
- Light look default pad: **Midnight blue** (index 4) until the user picks one (`padIndex()`); Midnight blue and Paper use the Mate blue (#5E8FE6) for the resize mark, move marks, wheel light, pressed keys and the pointer (`padBlue()`, `withAccent`). A pad the user picked stays.

## 60 Settings (light look) — samples ST1, ST2
- `SetAmber` / `SetAmberText` (WhiteLook.kt): every amber of SettingsKit, SettingsScreen, SettingsGroups, SettingsThemes, MouseSettings, PageSettingsUi is the Mate blue in the light look; `setEdge()` removes the amber outlines there.
- Switches: Mate blue with a white knob when on, white with a light shadow when off. "i" dots soft blue. Segmented bars and choice lists white with shadow, chosen soft blue. Chosen pictures (animation, skin, pad tiles) on a soft blue fill instead of a frame; colour circles show a white tick instead of a ring.
- Main page: profile card and group blocks white with a light shadow; amber icon tiles (Account, Keyboard, Support) in Mate blue; letter avatar Mate blue with a white letter; search bar white with shadow, sliders icon blue.
- Groups still start closed (question #61 open).

- Dark look unchanged everywhere.
- Version 0.1.419 (versionCode 602).

## Open
- #61 settings groups open at the start? #49 bar tracks / divider lines / empty tick fill; #33 PIN 4 rule; #44 RCCB/RCBO marks; #16 dark-look doubles; #12 delete branch "discarded-v0.1.403-404".

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
