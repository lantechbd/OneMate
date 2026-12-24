# OneMate design rules (pinned)

## 📌 PIN 1 — THE button style of OneMate (light look) — decided by the owner 2026-12-22, final (v0.1.388 to v0.1.393)
Every small floating or action button that used the old amber colour gets the same look as the back-to-top button and the Next key:

| Part | Value |
|---|---|
| Background | soft blue `#E8F0FE` (`WhiteLook.EqSoft`) |
| Icon and words | blue `#3F74DE` (`WhiteLook.BlueDeep`) |
| Edge | no border, no stroke |
| Shadow | the light soft shadow of the white keys only (`Modifier.whiteSoft(shape)`, 3 dp) |

- **This is the only button style of the app.** No other button style (amber, pale amber, outlined, other colours) may stay in the light look.
- **Every sample, every change and every new design uses this style at once**, without being asked again: when the owner asks for a sample, a change, a new page or a new design, and when a button that was missed is found.
- Code: `AccentFill` / `AccentInk` (filled buttons), `accentTint(alpha)` / `accentTintInk(old)` (chosen tiles and chips), `WhiteLook.EqSoft` / `WhiteLook.BlueDeep`, shadow `Modifier.whiteSoft(shape)` (all in `WhiteLook.kt`).
- A button that is switched on and must stand out from soft-blue neighbours (SHIFT on, the active due bar of the Khata) is deep blue `#3F74DE` with white words.
- Done so far: back-to-top button, equals key, Next key, Expand SHIFT / switched-on keys / backspace, side marks (`#C7D9FB`), 75 amber buttons (v0.1.392), zoom badge, Khata New customer (sample E120), Khata due bar and pick note, Khata Export, 16 chosen tiles and chips that were amber tints (v0.1.393).
- Kept on purpose (owner may ask to change): switches and tick boxes (their white thumb or tick would not show on soft blue), thin bars and dots, colour swatches, category colours of icons (History tiles, mode tiles, tags), the design pickers (themes, home styles, key lab).
- Dark look, themes and skins keep their own colours.

## 📌 PIN 2 — Search boxes
A tap anywhere on a search box (not only on the words) puts the cursor in the field and opens the keyboard (`Modifier.focusOnTap(req)` on the box, `.focusRequester(req)` on the field).

## PIN 3 (v0.1.397): the accent of the calculator pages in the light look
- "Mate" in the logo, the four-squares key, the auto-rotate mark, the side dots, the expand / collapse arrows, the page dots, and the coloured signs on the small white keys (± ( ) %, the Convert units, the swap sign) use the blue of the "=" sign: `WhiteLook.Accent` / `WhiteLook.SignInk` = #3F74DE. No amber on the Basic, Scientific, Expand and Convert pages.
- Second-function labels in the key corners of the Expand keyboard: #598CE2 (`WhiteLook.CornerBlue`). The words of the Scientific function keys: `WhiteLook.SoftInk`, normal weight, 92% size.


## 📌 PIN 4 (v0.1.403, sample E161, owner: "fully same as your sample") — Flux Studio light style
- Page: white `#FFFFFF` (`WhiteLook.Page`, `GColors.Background` in the light look).
- Cards and keys: white with the soft blue-grey shadow `Modifier.whiteSoft` (5 dp, ambient `#1F142033`, spot `#3D142033`); the shortcut `Modifier.lightCard(shape)` = shadow + clip + white.
- Wells (operator keys, icon tiles, search, chips not chosen): `#EDF2F9` (`WhiteLook.Op`, `GColors.SurfaceHigh`).
- Accent `#3F74DE` (`WhiteLook.BlueDeep` / `Accent` / `SignInk`); soft accent `#E8F0FE` (`EqSoft`, PIN 1 buttons).
- Ink `#142033`, second text `#52627A`.
- Fonts: IBM Plex Sans for text (`InterFamily` in the light look), Barlow Semi Condensed for big numbers and headings (`MonoFamily` in the light look). Both free Google Fonts (OFL), files in res/font.
- Menu bar: `FluxBar.Bar` floating at the bottom (Calc, Convert, Electrical, Electronics, CNC, Khata); the open page has a blue icon, dark bold word and a short blue line. Not on the full Scientific (Expand) page or in landscape.
