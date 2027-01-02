# OneMate: approved samples for v0.1.455 (2027-01-01)

State: approved by the owner ("Perfect"), build ordered 2027-01-01 20:39. BUILT in v0.1.455 (versionCode 649), all of A to E. Not yet seen on a phone.
Light look. Pictures: notes/samples-0.1.455/OneMate-455-A1 ... E4. The same list is in the Project: claude/ONEMATE_FINAL_SAMPLES_v0.1.455.md.

## A. Home, EVERYDAY block
- A1 All tools: 4 tiles in a row, tile 48 dp, icon 24 dp, name 12 sp, white tiles with a soft shadow. Three cards of 8 with a small heading and a coloured bar:
  - হিসাব ও টাকা: Basic, Scientific, Khata, Cashbook, Currency, Convert, Bazaar, Discount
  - দিন ও দরকার: Islamic, Calendar, Clock, Weather, Emergency, Note, Holidays, Age
  - স্ক্যান ও টুল: Scan, QR Scan, QR Code, PDF Maker, Torch, Counter, Compass, Password
  - Icon colours by kind with a soft fill (17%) of the same colour: blue #2F6FDB, green #1E8E3E, violet #7C4DDB, teal #0E9F8E, amber #E08600, red #D93025 (the list is in ui/Places.kt, TILE_INK).
  - The 6 tools not built yet stand in one thin line "শিগগির আসছে" below the cards.
  - Beside the heading: tabs "সব টুল | আমার" and the hide button. The number on "আমার" = how many things are on now. Opens on "সব টুল" the first time, then on the tab used last.
- A2 Mine: "এখন চালু" comes and goes by itself (alarm, timer, stopwatch, torch, prayer reminder, unpaid bill). "পছন্দের": the tools marked as Favorite, with "যোগ করুন".
- A3 Mine, first time: "এখন কিছু চালু নেই", faint samples marked ডেমো, and a line that says what to do.

## B. Favorite, Pin and Shortcut
- B1 Menu: on top of the three-dot menu, side by side: ফেভারিট, পিন, শর্টকাট. NO BOX behind them: only the icon (24 dp) and the word. Blue when on (the star is filled), black when off. Last line of the menu: "এই পেজ রিসেট".
- B2 Add shortcut: the name can be changed; two check boxes, one or both: "OneMate-এর ভেতরে" and "ফোনের হোম স্ক্রিনে".
- B3 Mine with shortcuts: order এখন চালু, শর্টকাট, পছন্দের. A shortcut has a small arrow in the corner and the name of its tool below; it can be dragged. Inner pages are allowed.
- B4 Phone home screen: pinned shortcuts; Android asks the user itself. The choice is hidden where the home screen does not take them.

## C. The four-squares button opens the shortcut folder
- Basic icon: the four signs + − × = (a lone plus looked like "add"), the same in the folder and on home.
- C1 Start: always 3 columns, as many rows as needed: Basic, Scientific, Convert, Electrical, Electronics, CNC, Khata, Dark/Light, and "যোগ করুন" always last. The open page soft blue. Line below: "চেপে ধরলে সরানো ও সাজানো যাবে".
- C2 With shortcuts: scrolls when there are many.
- C3 Edit: a long press shows a red minus on every tile, also on the first 8; drag to another place; "রিসেট" brings the first 8 back and keeps the user's own; "শেষ".
- C4 Add: search, one drop-down for the kind, every page and tool with the name of its tool; plus adds, the tick takes away.
- One list for the whole app: what is made in the menu (B2) comes here and to "আমার"; taken away in one place, it is gone in both. The first 8 are shown in the folder only. Taking a shortcut away never deletes the tool or its data.

## D. Reset everywhere (owner's rule: every place that can be customised must have a reset)
- One word everywhere: "রিসেট" / "Reset".
- D1: "এই পেজ রিসেট" as the last line of the three-dot menu, only where there is something to put back.
- D2: asks first and says what goes back and what stays. Never deletes the user's own data.
- D3: page "রিসেট" in the account and settings: home and shortcuts, one line for each page, the app, and "সব রিসেট". Faded "ডিফল্ট আছে" where nothing was changed. After a reset the line "ফিরিয়ে আনুন".

## E. Scan: delete and bring back
- E1: three dots on every row (Scan page and All scans, codes too; also the lists of QR Scan): নাম বদলান, শেয়ার করুন, তালা দিন, মুছুন.
- E2: after deleting, for some seconds: "... মুছে গেছে" and "ফিরিয়ে আনুন". No question first.
- E3: a long press starts choosing several: সব বাছুন, and শেয়ার, তালা দিন, মুছুন at the bottom.
- E4: "মুছে ফেলা স্ক্যান": 30 days with the pictures, each with its days left; "সব মুছুন" and a long press delete for good (asks first). Opens from the three-dot menu of Scan and QR Scan and from the Recycle Bin. A locked scan needs the PIN. "খালি করুন" (Make room) deletes for good and empties the bin too.
- The other lists that deleted for good (alarms, timers, rate alerts, prices, QR designs, made codes, people, events, bazaar lines) have at least the line "ফিরিয়ে আনুন".

## Rules
- Never a stroke in the app or in a sample; no box lightly (icon and word without a box); every page can be saved as PDF; Arabic in Bangla letters by tajweed and makhraj. Full text: ONEMATE_DESIGN_RULES.md, PIN 4 to 9.
- Favorite and Pin = whole tools. Shortcut = any page, inner pages too.
- Electrical, Electronics and CNC home pages keep their own header without the three dots; there the same three choices come from a long press on the home tile.
- Values in the pictures (times, bill, weather) are examples.
