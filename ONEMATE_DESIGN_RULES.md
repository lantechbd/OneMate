# OneMate design rules (pinned)

## 📌 PIN 1 — Floating / action buttons in the light look (decided 2026-12-22, v0.1.388 to v0.1.392)
Every small floating or action button that used the old amber colour gets the same look as the back-to-top button and the Next key:

| Part | Value |
|---|---|
| Background | soft blue `#E3ECFD` (`WhiteLook.EqSoft`) |
| Icon and words | blue `#2F6FDB` (`WhiteLook.BlueDeep`) |
| Edge | no border, no stroke |
| Shadow | the light soft shadow of the white keys only (`Modifier.whiteSoft(shape)`, 3 dp) |

- Already done: back-to-top button (History, tool pages), equals key (Basic, Scientific, Expand), Next key of the value keypad, Expand SHIFT (off) / switched-on keys / backspace, the moving part of the Scientific side marks (twice as strong: `#C7D9FB`).
- To follow (asked): the zoom badge ("167% ↻", sample E119).
- Rule for new work: wherever an amber button of this kind is still in the light look, replace it with this look without asking again. Show a sample only when the button's shape or place changes.
- Dark look, themes and skins keep their own colours.

## 📌 PIN 2 — Search boxes
A tap anywhere on a search box (not only on the words) puts the cursor in the field and opens the keyboard (`Modifier.focusOnTap(req)` on the box, `.focusRequester(req)` on the field).
