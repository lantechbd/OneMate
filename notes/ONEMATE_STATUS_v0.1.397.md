# OneMate STATUS v0.1.397 (2026-12-23)
Everything in `notes/ONEMATE_STATUS_v0.1.396.1.md` (and the earlier notes) still stands. Design rules: `ONEMATE_DESIGN_RULES.md` (PIN 1 button style, PIN 3 accent of the calculator pages, new).

## What changed (simple light look only)
- **About OneMate page** (samples E132, E133-A; `Developer.kt`): light page with white cards and soft shadows; header card with a soft blue circle in the corner and the version in a soft blue pill ("Mate" there a deeper amber E58A00, as in the sample); photo with a thin white and soft blue ring; the four roles as white chips with a soft shadow and a small soft blue icon box; Contact buttons and Close in the pinned soft blue style. The dark look keeps the dark window.
- **Scientific function key words** (sample E134-A; `SciKeypad.kt` and `SciFullKeys.kt`): soft ink 4A4F59, normal weight, 92% size, on the normal and the Expand keyboard.
- **Expand corner labels** (sample E135.1): #598CE2 (SHIFT blue 20% lighter), also on the lower keys' corner signs. The normal Scientific corner labels stay grey (no answer yet).
- **No amber on the calculator pages** (samples E137.1, E138, E139, E140, E141): new `WhiteLook.Accent` (= #2F6FDB in the light look, the app accent otherwise) for "Mate", the four-squares key, the auto-rotate mark, the gear, the side dots, the collapse arrows, the page dots (`CalcScreen.kt`), the four squares (`CalcDisplay.kt` `MoreChip`), the expand arrows (`SciKeypad.kt`); `WhiteLook.SignInk` is now #2F6FDB (± ( ) % on Basic, the units and swap sign on Convert).
- **Basic backspace** (`KeyRows.kt` `FnFace`): the light Basic page draws the Convert page's backspace (same shape, size and line 1.4), so both look alike.
- Version 0.1.397 (versionCode 575). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: About page (light), Scientific and Expand key words and corners, the blue on Basic / Convert / Scientific / Expand, the Basic backspace.
- Open: switches and tick boxes; small Scientific switched-on keys; Khata "Net:" grey and no decimals; expression and Sheet keypads; own keypad in text boxes; component page look; two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks; customer Khata light style. Parked: Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.
