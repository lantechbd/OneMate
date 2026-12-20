# OneMate STATUS v0.1.361 (2026-12-20)
The white light look is the standard look of the app (owner's order, from the approved sample pictures).

## What changed
- **Light is the default.** A fresh install starts in the light theme; "Default all" also goes to light (`SettingsSpec` "dark" default is now `false`). Keyboard 1 is off by default, so the light theme is drawn by Keyboard 2 (the same layout as the dark theme). Keyboard 1 and the dark theme are still in Settings.
- **One-time move on an existing phone** (`UiSettings.load`, flag `whiteLook361`): light theme, standard look (no skin, no app theme), Keyboard 2, standard key styles and the standard answer box for light. After that the user's own choice is kept.
- **New file `ui/WhiteLook.kt`**: all colours of the look and `WhiteLook.on` (light + Keyboard 2 + no skin + no app theme).
- **Calculator page**: plain white (#FFFFFF). Answer box: LCD green #D9E2D3 with a soft shade under its upper edge, text #18251B (Basic 14 dp corners, Scientific 12 dp).
- **Basic and Convert**: number keys charcoal #25272C with white signs and no edge line; operator keys the bright amber #FFB020 gradient; "=" stays white with the amber ring. The twelve small keys and the Convert colour keys are unchanged (they were already the same in light and dark). The two Convert corner keys are charcoal with the amber four squares.
- **Scientific (upright)**: no card behind the function keys and no side padding, so the keys line up with the keys below. Function keys are solid with white signs: trig #2F6FD6, hyperbolic #1F9460, log #5A4FCF, roots and powers #12877B, counting #C2504A, constants #C47F08, others #3A3F49; corner labels #FFE3A8. Strip boxes #ECEEF1, DEG on = #FFB020. Editing keys: teal #2E7D73, AC #DA423F, % #B87A10, backspace #6D45D1, white signs, four squares #FFC552. Number keys #2B3A6B with white signs; operators and "=" #FFB020.
- **Expand keyboard**: no panel and no side padding; group colours b #2F6FD6, g #1F9460, t #12877B, v #5A4FCF, r #C2504A, o #9A8510, m #B0489A, s #A8692A, c #1483A8, other #3A3F49, all with white signs and #FFE3A8 corner labels; editing keys, number keys and operators as on the upright Scientific keypad.
- The solid function-key colours of Scientific and Expand apply in every light look (also with a light skin); the white page, LCD box and charcoal number keys only while `WhiteLook.on`.

## Not done / to check
- Not compiled here, not tested on a phone.
- Colours follow the sample pictures; the header (logo, icon box, page words) keeps the existing light colours of the app, which are close to the samples but were not re-tuned.
- The sideways (landscape) screens were not sampled: they get the same key colours through the shared code but were not checked.
- Electrical, Electronics and CNC pages have no white sample yet and keep their existing light look.
- If the account sync brings back "dark = true" from the signed-in account, switch to Light once in Settings (Brightness).
- google-services.json is not in the zips (not in GitHub either): copy it into `app/` before building.

## Switches
- Full zip: `onemate.measure=true`, `onemate.draw=true`. Lite zip: both `false`. `onemate.fonts=false` in both.
- Version 0.1.361 (versionCode 528).
