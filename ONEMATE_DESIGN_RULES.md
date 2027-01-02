# OneMate design rules (pinned)

## 📌 PIN 1 — THE button style of OneMate (light look) — decided by the owner 2026-12-22, final (v0.1.388 to v0.1.393)
Every small floating or action button that used the old amber colour gets the same look as the back-to-top button and the Next key:

| Part | Value |
|---|---|
| Background | soft blue `#E3ECFD` (`WhiteLook.EqSoft`) |
| Icon and words | blue `#2F6FDB` (`WhiteLook.BlueDeep`) |
| Edge | no border, no stroke |
| Shadow | the light soft shadow of the white keys only (`Modifier.whiteSoft(shape)`, 3 dp) |

- **This is the only button style of the app.** No other button style (amber, pale amber, outlined, other colours) may stay in the light look.
- **Every sample, every change and every new design uses this style at once**, without being asked again: when the owner asks for a sample, a change, a new page or a new design, and when a button that was missed is found.
- Code: `AccentFill` / `AccentInk` (filled buttons), `accentTint(alpha)` / `accentTintInk(old)` (chosen tiles and chips), `WhiteLook.EqSoft` / `WhiteLook.BlueDeep`, shadow `Modifier.whiteSoft(shape)` (all in `WhiteLook.kt`).
- A button that is switched on and must stand out from soft-blue neighbours (SHIFT on, the active due bar of the Khata) is deep blue `#2F6FDB` with white words.
- Done so far: back-to-top button, equals key, Next key, Expand SHIFT / switched-on keys / backspace, side marks (`#C7D9FB`), 75 amber buttons (v0.1.392), zoom badge, Khata New customer (sample E120), Khata due bar and pick note, Khata Export, 16 chosen tiles and chips that were amber tints (v0.1.393).
- Kept on purpose (owner may ask to change): switches and tick boxes (their white thumb or tick would not show on soft blue), thin bars and dots, colour swatches, category colours of icons (History tiles, mode tiles, tags), the design pickers (themes, home styles, key lab).
- Dark look, themes and skins keep their own colours.

## 📌 PIN 2 — Search boxes
A tap anywhere on a search box (not only on the words) puts the cursor in the field and opens the keyboard (`Modifier.focusOnTap(req)` on the box, `.focusRequester(req)` on the field).

## PIN 3 (v0.1.397): the accent of the calculator pages in the light look
- "Mate" in the logo, the keys of the shortcuts and the menu (PIN 10), the auto-rotate mark, the side dots, the expand / collapse arrows, the page marks beside the block (the tiny dot under the Scientific function keys is amber in the approved pictures and stays so until the owner asks), and the coloured signs on the small white keys (± ( ) %, the Convert units, the swap sign) use the blue of the "=" sign: `WhiteLook.Accent` / `WhiteLook.SignInk` = #2F6FDB. No amber on the Basic, Scientific, Expand and Convert pages.
- Second-function labels in the key corners of the Expand keyboard: #598CE2 (`WhiteLook.CornerBlue`). The words of the Scientific function keys: `WhiteLook.SoftInk`, normal weight, 92% size.

---
# 📌 Rules of the owner from 2027-01-01 (v0.1.455). They hold for the app AND for every sample picture, in every chat, without being asked again.

## 📌 PIN 4: NEVER a stroke (outline)
- No outline, border or ring round any box, button, chip, tile, picture, field, tick or key. Not in the app, and **never in a sample that is made to be looked at** ("কখনো যেন স্ট্রোক ব্যবহার না করা হয়").
- In place of an outline:

| What has to be seen | How |
|---|---|
| the box that is chosen or typed in | a soft fill: `Modifier.chosen(on)` (soft blue in the light look, faint amber in the dark ones); also where the word "On" stands in the box |
| a chosen picture or colour | a small tick: `Modifier.chosenTick(on, middle)` |
| a tick place that is empty (round or square) | a soft fill: `RestFill` |
| a white box on a white page | a soft shadow: `Modifier.whiteSoft(shape)`, `whiteLift(shape)`, `whiteTile(shape)` |
| danger (delete for ever) | a soft red fill `Kc.redBg` with red words |

- Lines of an icon, of a technical drawing, of a graph or a clock face, and the thin line between two rows of a list are not outlines; they may stay.
- The test `StrokeTest` fails as soon as `.border(` or `BorderStroke(` comes back into the code.
- The outlines of the mouse pad are in the source but switched off, and the switch for them is hidden: `Features.padOutline = false`.

## 📌 PIN 5: no box lightly
- Show an icon and its word **without a box behind them** ("সহজে বক্সে যাওয়া হবে না, বক্স ছাড়া আইকন এবং টেক্সট দিয়ে দেখানো হবে"). Favorite, Pin and Shortcut in the three-dot menu are the pattern: an empty place, an icon, a word, nothing behind.
- A box only where it is really needed: a field to type in, a list that belongs together, one main button. When in doubt: no box.

## 📌 PIN 6: every page can be saved as PDF
- Every page with something to keep has Download: all tool pages, reports, lists, the history, one line of it (pages of settings do not need it). A page that has no report of its own saves **what it shows on the screen** ("ওই পেজে যেটুকু আছে সেটাই পিডিএফ হবে স্ক্রিন হিসেবে"). `ToolHeader` and `KPage` do this by themselves (`ScreenExport`, `ScreenBody`, `Modifier.pageScroll()` in `ChromePage.kt`), the older `Page` with `download = true`; do not switch it off with `export = false`.
- Every menu that offers kinds of files (picture, Excel, CSV and so on) also offers PDF.

## 📌 PIN 7: what can be changed can be reset
- Wherever something can be customised there is Default / Reset for that page, and it is listed in `ui/Resets.kt`, so it is also in Account → Reset (one place, a page, or everything). A reset never deletes the user's own data and never takes a PIN lock off.

## 📌 PIN 8: what can be made or scanned can be deleted, and comes back
- Every list of the user's own things has a delete that is easy to find (three dots beside the line) and the line "Bring back" for 7 seconds after it (`Undo.say`). A new list deletes **without a question**, because it can be brought back; the older pages that ask first (alarm, rate alert, price, design, person) still ask and have the line too.
- Scans and codes also wait 30 days under "Deleted scans" (`ScanBinPage`). The Khata, the cashbook and the notes keep their own bin, and the Khata its question and PIN.

## 📌 PIN 9: Arabic in Bangla letters follows tajweed and makhraj (v0.1.456.1, after the books the owner gave)
- **The full rules with page numbers: ONEMATE_TAJWEED_RULES.md. Read it before a single Arabic word is written in Bangla**, in the app, in a sample picture or in an answer. What the books say, by topic: ONEMATE_TAJWEED_BOOK_NOTES.md. Ready texts: claude/ONEMATE_TAJWEED_TEXTS.md in the Project. The maker of the text in one file: claude/onemate_tajweed.py there.
- In short: every Arabic letter has a sign of its own: ح হ় · ص স় · ز জ় · ق ক্ব · ط ত্ব · **ض য্ব (never দ or দ্ব)** · ظ জ্ব · ث ছ · ذ য · ع ‘ · ء ’. The eight heavy letters (خ ص ض ط ظ غ ق ر) have no আ-কার with alif or at the beginning of a word: ক্ব-লা, আর-রহমান; inside a word the short zabar keeps it: বারাকা-ত, খইরাইঁ. Lam of Allah: আল্ল-হু after zabar or pesh, বিল্লা-হি after zer. Dashes are alifs: "-" one, "---" three, "----" four. Ikhfa is ঁ with ন (মিঁন শার্‌রি), **never ং**.
- Titles and ordinary Bangla text keep the usual spelling (আল্লাহ, আর-রহমান); the exact form stands under it.
- Nothing is written by ear or by hand. A new text goes through `tools/tajweed`, and the test `SayTest` stays green.

## 📌 PIN 10: the two signs for shortcuts and menu (approved 2027-01-02, v0.1.456)
- **Shortcuts (left)** = a box with a curved arrow going out of it. **Menu (right)** = three lines. Both in Mate blue `WhiteLook.BlueDeep` #2F6FDB. The two old "four squares" are gone everywhere.
- Code: `ShortcutIcon` (line 1.7) and `MenuLines` (line 1.8) in `ui/KeyRows.kt`. Use these two and no other picture wherever shortcuts or the menu are meant: keyboards (upright, sideways, one-hand, Expand), Convert, page headers, guide, manual, samples.
- Approved pictures: notes/samples-0.1.456/.

## 📌 PIN 11: the dark look is switched off (order of 2027-01-02, v0.1.456)
- `Features.darkMode = false`. The app is always light, and **nothing that belongs to the dark look may be seen or pressed**: no switch, no dark skin, no dark side of a theme, no "Dark" tile. What was saved as dark earlier (phone, account, backup) is shown light.
- The code of the dark look stays. It is switched on again only when the owner has a new dark design ready and says so.
- Samples are made in the light look only.

## 📌 PIN 12: no page opens with a keypad (approved 2027-01-02, v0.1.457)
- A keypad comes **from the bottom edge only after a tap on a box**. It goes away with the arrow at its top right, the key শেষ, Back, or a tap beside it. Several boxes: the large key is পরের, on the last box শেষ. The box that is typed in always stays visible above the keypad.
- Code: `NumberPadHost` for text fields; `PadSwitch` + `padBox` with `PadDock` or `PadPopup` for pages with boxes of their own (ui/NumberPad.kt). Never put keys into the page itself. Only Basic, Scientific, the calculator's Convert page and small windows made for typing have their keys at once.

## 📌 PIN 13: "Add" never looks chosen (order of 2027-01-02 17:45, v0.1.458)
- Among tiles the tile **যোগ করুন** is white like the ones beside it; only its plus and its word are blue. A soft blue tile among tiles means "this one is chosen" and nothing else. In the folder: `homeTile(...)`, on home: `EveryPlus`.

## 📌 PIN 14: "সব টুল" and "আমার" turn with the finger (approved 2027-01-02, v0.1.458)
- A stroke to the left or to the right over the EVERYDAY box brings the other one, round and round, no end on either side. The box goes with the finger, the blue bar goes along to the other word, a short pull goes back. Scrolling up and down, a tap, holding a tile and dragging a shortcut stay as they are. Code: `EveryRing` in ui/Everyday.kt, the arithmetic in engine/RingMath.kt (test `RingMathTest`).
