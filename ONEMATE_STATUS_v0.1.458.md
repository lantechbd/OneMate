# 📌 READ THIS FIRST, in every chat: rules of the owner for every answer, every sample picture and every build (2027-01-02)

The full text with the code to use: ONEMATE_DESIGN_RULES.md (root of the source, and in the Project as claude/ONEMATE_DESIGN_RULES.md).

**Arabic in Bangla letters (Quran, dua, zikr, adhan, names), to write, change or check: collect it from the Project, in this order:** claude/ONEMATE_TAJWEED_RULES.md (the rules, and how to use the rest), claude/ONEMATE_TAJWEED_TEXTS.md (ready texts, Arabic and Bangla), claude/onemate_tajweed.py (makes a new text, one file), claude/ONEMATE_TAJWEED_BOOK_NOTES.md (what the three books say, with page numbers). Order of the owner, 2027-01-02 08:49.

**Newest code:** GitHub lantechbd/OneMate, branch main, is the Full version v0.1.458 (pushed on 2027-01-02 with the owner's yes), the same as the zip he got. app/google-services.json and donate.properties are never there; every zip for the owner needs google-services.json (Project: claude/google-services.json). Lite = the same code with `onemate.measure` and `onemate.draw` false in gradle.properties.

1. **NEVER a stroke (outline, border, ring)** round anything: not in the app, not in a sample picture. A chosen box gets a soft fill, a chosen picture a tick, a white box a soft shadow.
2. **No box lightly.** Show an icon and its word without a box behind them. A box only where it is really needed.
3. Buttons: soft blue #E3ECFD with blue #2F6FDB, no amber in the light look. Shortcuts = a box with a curved arrow, menu = three lines, both blue (never the old four squares). Among tiles "যোগ করুন" is white: a soft blue tile means "chosen".
4. Every page with something to keep has Download with **PDF**; without a report of its own it saves what the screen shows. Every save menu offers PDF.
5. Whatever can be customised has **Reset / Default**. Whatever can be deleted can be **brought back**.
6. Arabic in Bangla letters only by the rules of tajweed and makhraj in ONEMATE_TAJWEED_RULES.md (after the owner's books) and made with the tool, never by ear: আল্ল-হু but বিল্লা-হি; ক্ব-লা, আর-রহমান (no আ-কার on a thick letter with alif or at the beginning of a word); ض = য্ব, never দ; ikhfa = ঁন, never ং; "-" one alif, "---" three, "----" four.
7. **Only the light look.** The dark look is switched off (`Features.darkMode = false`) until the owner has a new design for it; nothing of it may be seen or pressed. Samples in the light look only.
8. Samples first; build only after "ফাইনাল" or a clear order. Explanations in Bangla, code comments in English, UI text t("English","বাংলা").
9. Never push to GitHub without a clear yes in the chat; google-services.json never goes there.
10. The size of the APK stays as it is (the owner's decision of 2027-01-02).
11. No page opens with a keypad; it comes from the bottom edge after a tap.

---

## v0.1.458 (versionCode 653): the whole library by subject and by writer, "সব টুল" and "আমার" turn with the finger, white "যোগ করুন" (2027-01-02, samples approved one by one; order at 18:39: "খ) সবগুলো থাকবে, মোট ১৬২টা। Final")

Home (ui/Everyday.kt `EveryRing`, engine/RingMath.kt; sample OneMate-Home-Swipe-1)
- A stroke to the left or to the right over the EVERYDAY box brings the other one, round and round. The box goes with the finger, the blue bar goes along to the other word, the page below follows with the height between the two. A third of the way or a quick stroke turns it, less goes back, and so does a touch that the system takes away.
- The touch is taken only when it clearly goes to the side; the page takes it at the same distance when it goes up or down, so both can never move at once. Taps, holding a tile and dragging a shortcut are as before.
- The plus in "আমার" is white too.

Shortcut folder (ui/Shortcuts.kt; sample OneMate-Shortcut-Add-1, number 2)
- "যোগ করুন" is a white tile with a blue plus. The shadow of the last row was cut off; repaired.

Books (engine/BookCatalog.kt, BookList.kt, ui/BookPages.kt, BookParts.kt; samples OneMate-Books-11 and 12)
- "বই ও প্রশ্নোত্তর" has three parts: বিষয় (the chosen books on top, then 13 shelves), লেখক (32 writers and translators, 4 institutions, with how many books and on what) and আমার বই (being read, kept, on the phone). A field finds a book or a writer by any word; the search of the whole Islamic page finds them too.
- A subject opens with its books under their writers; a writer opens with the books under their subjects. Writer and translator are two different things now: on the cover, on the page of the book and in the numbers ("১২টি অনুবাদ").
- **135 books.** The owner chose to keep all 162 titles; 27 of them have no file on the publisher's site, so they cannot be fetched and are not shown. The names, and how to add a book: notes/ONEMATE_BOOKS_WAITING.md (Project: claude/ONEMATE_BOOKS_WAITING.md).
- 10 of the 135 are only the first pages (the publisher gives no more). They are marked "নমুনা".
- The pages of ফৎওয়া সংকলন-১ and -২ on the publisher's site each lead to the other volume; in the app each opens its own file. Where the page of a new edition has an empty button the older edition is used (7 books).
- Covers: 10 real ones, 4 tables of one page, the rest drawn in the colours and with the sign of the subject.
- Long pages open at once with their first shelves and get the rest with the next frames (`grown`).

Offline (data/Offline.kt, ui/OfflinePages.kt)
- The first page fetches only what is needed most with one button: both translations, all hadith topics, the tables of duas and the three chosen books. All 135 books at once would be far too much for a first time.
- On the page ডাউনলোড the books stand by subject: a whole subject with one tick, or open it and choose. "সব বাছুন" still takes everything.

Other
- Header: a name that does not fit beside the signs gets its short word ("দাওয়াত ও ইতিহাস"); the whole name is in the PDF and in a shortcut.
- A subject, a writer and a book can each be made a shortcut.
- Website page and guide carry the new version number.

Checked here: every one of the 135 files was opened once on the publisher's site (2027-01-02); whole app type-checked three times (Full, Lite, Compose plug-in) with 0 errors; 568 unit tests OK; 85 + 29 + 7 steps of pressing through the pages OK; every new page drawn and looked at in Bangla and English, no name of a book or writer is cut on the shelves.
NOT checked: not built with Android Studio, not seen on a phone. Look first at: the stroke over the home box (also together with scrolling and with dragging a shortcut), how smoothly the page with 13 shelves opens on the Huawei, and one new book from download to reading.

Open
- Phone result of v0.1.457 and v0.1.458.
- Before the Play Store: the publisher's written permission for the books (a letter was written for the owner on 2027-01-02), a scholar for the pronunciation, Google Play billing for donations.
- Waiting for the owner: trade licence for a payment gateway (card, people abroad).
- Idea, not ordered: after a download the first page of the PDF could stand as the cover on the shelf.

---

## v0.1.457 (versionCode 652): one box on the home page, keypad from the bottom edge, new shortcut folder, donation, shelf of books with a reader, everything offline, website (2027-01-02, samples approved one by one; order at 13:21: "আপনি আমাকে সব কিছু রেডি করে দেন")

The owner gives the app from his own website now and goes to the Play Store only when Google lets developers offer other ways to pay there (announced for 30 September 2027). Full list of what was decided and why: Project doc claude/ONEMATE_NEXT_BUILD_v0.1.457.md.

Home (ui/Everyday.kt, ui/HomeMine.kt; sample OneMate-Home-One-box-1, number 2)
- EVERYDAY is one white box: 24 tiles, four in a row, no small titles, "শিগগির আসছে" at the foot. "সব টুল | আমার" stand without a white ground; the chosen word is blue with a bar, like "সব" above. "আমার" is one box too, its three parts keep their titles.

Keypad (ui/NumberPad.kt, ToolPad.kt, ToolParts.kt; samples OneMate-Keypad-1 and 2)
- No page opens with a keypad. A tap on a box brings it from the bottom edge; the arrow at its top right, the key শেষ, Back or a tap beside it puts it away. With several boxes the large key is পরের and on the last box শেষ.
- `PadSwitch` + `Modifier.padBox` + `PadDock` (a page as tall as the screen: the room above gets smaller) or `PadPopup` (a page that scrolls as a whole). Used on Currency, Convert (3 parts), Cashbook form, Equation, Vector, Matrix, Statistics, Base-N, function tools, my functions, Graph, CAS. The old KKeys is gone; অদলবদল is the round button.
- All other number boxes (`NumberPadHost`): the same arrow and শেষ (`KeypadGuard.isLast`), 00 in place of the point for whole numbers, and the page moves so that the box stands above the keypad.
- Equation: a, b, c stand under the note, the answer below.
- New pages: never put keys into the page; use one of the two above.

Shortcut folder (engine/ShortcutList.kt, ui/Shortcuts.kt)
- Starts with eleven: Basic, Scientific, Convert, Islamic, Torch, Note, Scan, Bazaar, Clock, Qibla, Cashbook. Every one can be taken away; "আগের মতো করুন" brings them back. A folder the user changed stays. The plus stays while editing. The hint about holding is shown the first four times.
- At the foot: "♥ ভালোবেসে পাশে থাকুন, ডোনেট করুন ›".

Donation (ui/DonateScreen.kt, engine/DonateMath.kt, donate.properties; samples OneMate-Donate-6 to 10)
- Page "পাশে থাকুন": tea glass, the letter signed "মো: কাওসার আহমেদ", ৳50 / 100 / 250 / 500 or any amount, bKash, Nagad, Rocket; then a sheet with the number, a copy button and three steps; then the thanks (without "আপনার সাহায্য পৌঁছে গেছে", because the app cannot know it).
- Numbers and gateway addresses come from donate.properties (in .gitignore, never to GitHub, never into the Project or memory). Nothing set = no line in a release build; in a debug build the line is shown. "কার্ড" appears with `link`, "বিদেশ থেকে" with `linkAbroad`.
- `Features.donate` must be false in a build for the Play Store until Google Play billing is built. "রেটিং দিন" of the sample is left out while the app is not in the Play Store.

Books (engine/BookList.kt, data/BookStore.kt, ui/BookParts.kt, BookPages.kt, BookReader.kt; samples OneMate-Books-1, 4, 5, 6, 8, 10)
- Six shelves, 17 books (10 real covers in assets/books, 7 drawn), 3 tables of duas, websites only at the foot. Writers corrected; field for the translator.
- A book is fetched from the publisher's own address (library.hadeethfoundationbd.com) after "ডাউনলোড করুন", goes on after a broken connection, and is read inside the app: turn, enlarge, all pages, go to page, bookmarks, light and paper (white, cream, night), sideways two pages; the last page is kept. The owner's Drive copies are NOT used (rights are with the publisher, written yes still missing).
- A new book = one line in BookList.books, its id on a shelf, its cover as assets/books/<id>.jpg (360 wide) and cover = true.

Offline (data/Offline.kt, engine/OfflineMath.kt, ui/OfflinePages.kt; samples OneMate-Offline-1 and 2)
- Once, before the Islamic page: "অফলাইনে পড়ুন". Then the page ডাউনলোড: all, several or one by one; only Wi-Fi (on at the start); what runs, stop, go on, cancel, remove with "ফিরিয়ে আনুন". A sign at every surah, hadith topic and book, and in the header of Al-Quran, Al-Hadith and Books.
- One queue for everything; it is kept over a restart, and `OfflineJob` (JobScheduler) goes on when the internet is back. QuranStore.download and HadithStore.downloadAll are replaced by it.
- Real sizes are shown for books (asked from the site). For the translations and hadith the size is known only after the download.

Website (web/index.html, web/img, ONEMATE_WEBSITE_GUIDE_BN.md)
- Ready page for https://lantechbd.com/onemate/ in Bangla and English; version and file name stand at the top of index.html. Privacy policy: books and donation added.

Checked here: whole app type-checked three times (Full, Lite, Compose plug-in) with 0 errors; 560 unit tests OK; 85 + 29 steps of pressing through the pages OK, among them a download from a small test server (whole, cut off and gone on, error page) and the queue (fail, cancel, stop, restart); every new page drawn and looked at. Found and repaired on the way: a thing could be queued twice.
NOT checked: not built with Android Studio, not seen on a phone. The publisher's PDF links were read from his pages, but no book was downloaded with the app; look first at: one book from download to reading, turning the phone in the reader, the download going on after Wi-Fi was switched off and on.

---

## v0.1.456.1 (versionCode 651): the আ-কার of thick letters inside a word, as the books print it (2027-01-02)

Found while the notes of the books were written for the Project: every thick letter with zabar in the Bangla texts of the books (surahs 1, 99-108, 110-114; 85 places) was compared with the app. v0.1.456 had 73 the same, now 80; in the other five the books write it both ways.

Corrected (1,055 words in 905 ayahs are spelled more clearly; the rules of tajweed are the same as before)
- with tanween: কাছীরাঁন, খইরাইঁ, না-রাঁন (was কাছীরঁন, খইরইঁ, না-রঁন);
- before hamza and ‘ain inside a word: ওয়াম্‌রাআতুহূ, আরাআইতা, ইয়াক্ব্‌রাঊনা, আত্বা‘না- (was ওয়াম্‌রআতুহূ, আরআইতা, ইয়াক্ব্‌রঊনা, আত্ব‘না-): here the vowel could really be lost in reading;
- before ই and ও inside a word: লিয়ুরাও, ক্বুরাইশ (was লিয়ুরও, ক্বুরইশ);
- in the last syllable: ওয়াক্বাব্, ‘উক্বাদ্, লাক্বাদ্ (was ওয়াক্বব্, ‘উক্বদ্, লাক্বদ্).
- "ওয়া" (and) stands apart in 17 ayahs where it was stuck to the next word (মাত্তাক্বাও ওয়া আ-মানূ, was ওয়াআ-মানূ).
- Also in 6 duas, one prayer lesson, one name (Al-Musawwir), and on the page of signs (two sample words and the note).

The maker itself: a hard test was made for it (spelling.py: the whole Quran turned into the two ways in which duas are written). It showed faults that no text of the app had met yet (وَالَّذِي, أُولُو, فَاتَّقُوا, تَاللَّهِ, كُلَّهُ in a new dua would have come out wrong); all repaired, and the print of Bangla books (لِلّٰهِ, فِيْ, بِهٖ) is understood now.

Files: tools/tajweed/writer.py (settle, write), engine.py and dua.py, and what put.py writes: assets/quran_say_bn.txt, engine/IslamTexts, IslamLessons, AllahNames; ui/IslamLearn; test SayTest (two tests more). New: ONEMATE_TAJWEED_BOOK_NOTES.md, tools/tajweed/onemate_tajweed.py (the maker in one file), onefile.py (makes it) and spelling.py (the hard test). Nothing else changed.

Checked here: all checks of ONEMATE_TAJWEED_RULES.md, section 10, give the same results as in v0.1.456; the whole app type-checked three times with 0 errors; 550 unit tests OK. NOT built with Android Studio, NOT seen on a phone.

For later chats, in the Project: rules, ready texts, notes of the books and the one-file tool (see the top of this page).

---

## v0.1.456 (versionCode 650): pronunciation after the owner's tajweed books, new signs for shortcuts and menu, dark look off (2027-01-02, order at 07:16)

Pronunciation (Arabic in Bangla letters)
- Read whole, page by page: "আরবী ক্বায়েদা" part 1 and 2 (PDFs of the owner) and "তাজবীদ শিক্ষা" (publisher's page), all by Dr. Muhammad Asadullah Al-Ghalib, Hadeeth Foundation Bangladesh. The rules with page numbers, and what was not taken and why: ONEMATE_TAJWEED_RULES.md.
- Made again by these rules: 6,236 ayahs, 75 duas and zikr, 13 pieces of the prayer lessons, the names of Allah, of the surahs and the paras.
- What changed: lam of Allah thick or thin (আল্ল-হু in 1,992 places, বিল্লা-হি in 712); thick letter with alif without আ-কার (ক্ব-লা); ikhfa ঁন in place of ং (মিঁন শার্‌রি); ض য্ব in place of দ্ব; dashes count alifs (1, 3, 4); sakta written in 18:1, 36:52, 75:27, 83:14 and ishmam in 12:11; names আল-ক্বাবিয, আয-যুহা.
- **Old fault of v0.1.453 to 0.1.455 repaired:** in 15 places a doubled lam + hum (e.g. 2:79, 5:51) was taken for the word Allah and got a long vowel that is not there.
- The page "Signs of the pronunciation" is written again: the 17 places of the letters (makhraj) with every letter, thick and thin, madd, noon, meem and ghunna, sakin and qalqala, stops, with the three books named as the source. A row of dashes is never broken at the end of a line.
- The search of the Quran finds ض typed as য or দ, and words with and without the sign of the nose.
- The maker of the pronunciation is now part of the source: tools/tajweed (README there). It was not kept before.

Signs for shortcuts and menu (samples OneMate-Icons-All-1 to 5, approved "পারফেক্ট")
- Shortcuts = a box with a curved arrow, menu = three lines, both blue #2F6FDB, in place of the two four-squares signs: Basic, Scientific, Expand (corner of the right-arrow key and its SHIFT face), Convert, one-hand right and left, sideways; page headers of CNC, Electrical, Electronics; folder, sheet "Add shortcut", reset page; words and pictures of the guide and the manual.

Dark look off (`Features.darkMode = false`, no. 8 in the list on top of ui/Features.kt)
- Always light, whatever was saved earlier on the phone, in the account, in a backup or comes from Remote Config.
- Hidden: brightness in Settings and in the settings of single pages, dark skins, the dark side of themes, home styles and keyboards, the tile "Dark" of the shortcut folder (it now begins with seven pages and "Add").
- The window before the first page and the start screen of Android 12 and newer are light (they were black), with the whole icon. The phone's date box in the Khata is light too.
- The code of the dark look stays in the source.

Repaired on the way
- In the list of themes a tick covered the word "On": now a soft fill.

Files
- New: ONEMATE_TAJWEED_RULES.md, tools/tajweed (13 scripts, README), res/values-v31/themes.xml, notes/samples-0.1.456.
- Written again by the scripts: assets/quran_say_bn.txt, engine/IslamTexts, IslamLessons, AllahNames, QuranInfo. By hand: ui/IslamLearn (page of signs), KeyRows (ShortcutIcon, MenuLines), Theme, Places and the pages that had the old signs or a dark choice.
- Manifests, permissions, libraries, data that leaves the phone: unchanged. Nothing new to declare in Play Console.

Checked here
- The pronunciation: against a separate tajweed marking of the whole Quran (ikhfa 5,301, iqlab 562, idgham 3,933 + 1,035, lazim 148: no ayah differs; long vowels before a hamza 5,170, the kind differs in 53 ayahs, where the books decide); lam of Allah 2,704 places counted a second way, 0 differ; the Bangla read back into sounds, 3 ayahs looked at by hand. All duas and lessons were read beside their Arabic by eye.
- The whole app type-checked three times with 0 errors (Full, Lite, with the Compose checker); 548 unit tests OK; 85 checks by pressing buttons and 50 checks of the dark look in a stand-in of the app; all keyboards, the page of signs, surahs, duas, names, folder, reset and choosers looked at as drawings.
- NOT built with Android Studio, NOT seen on a phone.

Open
- Phone result of v0.1.450 to v0.1.456.1.
- Before Play Store: a trusted scholar should read the pronunciation, the lessons, the names, duas and zikr. Play Console forms (store/play-declarations-v0.1.456-en.txt); location declaration needed from 27 January 2027. Upload web/privacy-policy.html.
- Later, samples first: Discount, Bazaar, Compass, Counter in the new look. Not made yet: Resize, Translator, Reminder, Recorder, Health, Magnifier. A new dark design, when the owner wants it.
- The small dot of the open page under the function keys of Scientific is amber, as in the approved picture; blue only if the owner asks.
- GitHub repo lantechbd/OneMate, branch main: v0.1.456.1 (pushed on 2027-01-02 with the owner's yes; before that 0.1.449).

---

## v0.1.455 (versionCode 649): pronunciation by tajweed, shortcuts, new home, reset, bin for scans, PDF everywhere, no outline anywhere (2027-01-01, samples A1-A3, B1-B4, C1-C4, D1-D3, E1-E4 approved one by one; build order at 20:39)

Approved pictures: notes/samples-0.1.455/. The list with every rule: notes/ONEMATE_FINAL_SAMPLES_v0.1.455.md (also in the Project).

Pronunciation (Arabic in Bangla letters)
- Every Arabic word in Bangla letters was made again from the marked Arabic by one set of rules (tajweed and makhraj): all 6,236 ayahs, 75 duas and zikr, 13 pieces of the prayer lessons, 98 names of Allah, 114 surah names, 30 para names. Every Arabic letter has a sign of its own; the eight heavy letters are written without আ-কার; long vowels of 2, 4-5 and 6 counts, ikhfa, iqlab, idgham, qalqala and the stop at the end of an ayah are written too.
- On the page of a name: the usual spelling as the title, and under it the exact pronunciation with the signs (new field `exact`).
- The page "Signs of the pronunciation" is rewritten: five groups, every sign with how it is made and a word.
- Compared by program with a separate tajweed marking of the whole Quran (cpfair/quran-tajweed): ikhfa 5,301, iqlab 562, idgham 3,933 + 1,035, long vowels 5,170, six-count 148: all the same. Real faults found in the old text on the way: 110:3, 33:10, 33:66-67, 76:15, 28:82, 2:72 and the small seen of 52:37.
- The search understands the old and the new spelling.

Shortcuts (B1-B4, C1-C4)
- The three-dot menu of every page begins with Favorite, Pin and Shortcut (icon and word, no box). Shortcut asks for a name and where: inside OneMate, on the phone's home screen, or both. It can be made of a part too (Qibla, Alarm, one calculator of a page).
- The four-squares button opens the shortcut folder: three columns, as many rows as needed, the eight pages first. Hold: red minus on every tile, drag to another place, Reset, Done. "Add" opens a list of everything in the app (over 800 entries) with search and kinds.
- The phone's home screen: Android asks the user each time; no permission. A link that comes from outside is checked before it is opened (`Places.opens`).

Home (A1-A3, B3)
- EVERYDAY: four columns in three cards (money, days, scan and tools) with soft two-tone icons. Tabs "All tools" and "Mine": what is on now (alarm, timer, stopwatch, torch, prayer reminder, bills) with a switch or Stop, the shortcuts (drag to order), the favorites. Basic has the four signs + - x = (a lone plus looked like "add").
- Added by Claude: the block is also there in the dark looks (until now its tools could only be found with the search there).
- Added by Claude: the dark looks have the same page header as the light one (search, language, three dots), so Favorite, Pin, Shortcut, Download and Reset are on every page in every look. The six small boxes that stood there left two letters of the title.

Reset (D1-D3)
- Last line of the three-dot menu: "Reset this page", only where something can be put back. It asks first and says what goes back and what stays; for 7 seconds it can be taken back.
- Account > Reset (was "Default all"): home, shortcut folder, favorites and pins, 12 pages, the whole app, or everything. User data is never deleted and a PIN lock never goes off.

Scans: delete and bring back (E1-E4)
- Three dots beside every scan and every code (also on the QR Scan page): name, share, lock, delete. Hold: choose several. Deleting does not ask; "Bring back" stays for 7 seconds and the page "Deleted scans" keeps them 30 days with their pictures. The page opens from the three-dot menu of Scan and QR Scan and from the Recycle Bin.
- The same line "Bring back" after deleting an alarm, timer, rate alert, price, QR design, made code, code list, emergency person, calendar event, bazaar line, and after the counter was set to 0.

PDF
- Every page has Download (picture / PDF). Pages without a report save what the screen shows; pages that scroll are saved whole, very long lists (Quran, hadith, calculators) as the part that is seen. New too: Khata reports, the whole history from its three-dot menu, one line of the history, a saved walk, a read code.

No outline anywhere
- All 78 outlines were taken out: chosen boxes and number boxes have a soft fill (`Modifier.chosen`), chosen pictures a tick (`Modifier.chosenTick`), keys of the optional keyboards a light shadow or a faint fill, crop frames only their corners, marks on photos a soft fill. Key style 5 is called Minimal (was Minimal Outline). The switch for outlines of the mouse pad is hidden (`Features.padOutline = false`).
- The test `StrokeTest` keeps it so.

Repaired on the way
- "Basic" in the page list did nothing while a tool was open. Age and Password never came up under Favorite. In the dark looks the three-dot menu was white with white letters. The empty mark in the two first questions of the Islamic page could not be seen in the dark look. The result picture, the sign-in button and the danger buttons have no outline any more. A page could not be saved as a picture while the app was shown in full screen (`capturePage`).

Files
- New: engine/ShortcutList; data/ResetKeys; ui/Places, Overlays (bottom sheet, line "Bring back", drag grid), Shortcuts, PhoneShortcut, HomeMine, Resets, ScanBin; tests SayTest, ShortcutListTest, StrokeTest.
- Written again: assets/quran_say_bn.txt, engine/IslamTexts, IslamLessons, AllahNames, QuranInfo (names), ui/Everyday (block), IslamLearn (signs).
- store/play-declarations-v0.1.455-en.txt (nothing new to declare), web/privacy-policy.html (3e: 30 days in the bin). Manifests and libraries: unchanged.

Checked here
- The whole app type-checked three times with 0 errors (Full, Lite, with the Compose checker); 543 unit tests OK; the new functions tried by pressing their buttons in a stand-in of the app (85 checks); the new pages drawn and laid beside the approved pictures, also in the dark look.
- NOT built with Android Studio, NOT seen on a phone. Never tried at all: the question of Android for a shortcut on the home screen, dragging with a finger, the download of a page that has no report of its own.

Open
- Phone result of v0.1.450 to v0.1.455 (crash logs of 0.1.452 and 0.1.454 were repaired in 0.1.454.1).
- Before Play Store: a trusted scholar should read the pronunciation, the lessons, the names, duas and zikr. Play Console forms (store/play-declarations-v0.1.455-en.txt); location declaration needed from 27 January 2027. Upload web/privacy-policy.html of this version.
- Later, samples first: Discount, Bazaar, Compass, Counter in the new look. Not made yet: Resize, Translator, Reminder, Recorder, Health, Magnifier.
- GitHub repo is still at 0.1.449.

---

## v0.1.454.1 (versionCode 648): crash on holding a finger on a text (2027-01-01)

Reported from the phone (Samsung, Android 17), in v0.1.452 and twice in v0.1.454: "IllegalArgumentException: layouts are not part of the same hierarchy".

Cause: the whole app sits in one SelectionContainer (MainActivity). Dialogs, menus and the number keypad are windows of their own, but their texts joined that selection. Sorting texts of two windows closes the app.

Repair
- ui/Windows.kt: AppDialog and AppPopup. Text in them stays out of the page's selection, and their text boxes bring their own copy and paste bar. All 37 places use them. Never call Dialog or Popup directly (WindowsTest checks it).
- The problem log now keeps the useful part of a crash (the app's own lines) and the name of the open page. Nothing typed on the page is recorded.
- Holding a finger on the text of a pop-up or dialog no longer selects it. Text of the pages is selected and copied as before.

Checked here: the three type checks of the whole app with 0 errors, 529 unit tests OK. Not built with Android Studio, not run on a phone. Waiting for the owner's result.

---

## v0.1.454 (versionCode 647): Clock, Currency, Convert, Weather, Emergency, Torch, Notes, Scan, QR Scan and QR Code pages; samples in every box (2027-01-01, 82 samples OneMate-454-A1 to N10, approved one by one, "Final" at 11:43)

Approved pictures: notes/samples-0.1.454/ (code and name on each). The list with every rule: ONEMATE_FINAL_SAMPLES_v0.1.454.md (Project and notes/).

Owner's rules added
- **No box may look empty.** Where nothing is typed yet a faint sample value stands there with the word Demo / ডেমো (or "type here"), and the page shows the faint answer of the sample. It is never used, saved, shared or put in the history. The first digit typed makes the page the user's own. Valid everywhere in the app where something is typed.
- Choices in drop-down lists, not in many radio buttons.
- What is inside another page has no icon of its own on home, but the function must stay. Which one goes inside which is decided by the owner only. PDF Maker and Bazaar keep their icons.
- Home shows 30 tiles. Gone from home (still found by the search, old favourites and pins still open): Bangla, Hijri, Prayer, Alarm, Timer, Stopwatch.
- Islam is called Islamic / ইসলামিক. In the calendar the third month is called Hijri, not Arabic.
- Never silently Dhaka: when the place is not known the page asks for the district.

What is new
- A Language button in place of the globe (soft blue; it names the language it changes to). B Auto location for the Islamic page (Google location, approximate only). C Month tab: English, Bangla or Hijri month.
- D Clock: analogue and digital, world clock, compare times, night clock; own alarms (sum to stop, snooze, rising sound), prayer alarms that move with the prayer times, several timers, stopwatch with laps. Rings when the app is closed (AlarmManager.setAlarmClock, ClockService, AlarmActivity over the lock screen).
- E Currency: convert with flags and words, today's rates, money in hand (remittance, freelance), chart and rate alert (once a day, JobScheduler). F Convert: one page with two lists, Bangla names, local units (shotok, katha, bigha, bhori, ana, roti), all units, sums with units.
- G Weather: today, hourly, 9 days, places, notifications from the last forecast (MET Norway). H Emergency: 999, all numbers, own people, place link, medical card, siren. J Torch: steady, SOS, flash (at most 3 a second), Morse, screen light.
- K Notes: folders, pins, templates, sums in a note, checklists, reminders, lock, older texts, bin, PDF and picture. Old notebook notes come over by themselves once.
- L Scan: paper to PDF, sums with steps, QR, text in Bangla and English, receipts to the Cashbook, ID copy in real size. M QR Scan: link check, Wi-Fi, price book, counting goods, settings. N QR Code: 16 kinds, 8 dot shapes, eyes, colours, frame, size with corners, A4 stickers, codes from a list, own designs.
- Samples in all 820 calculators and in Equation, Statistics, Matrix, Function tools, Algebra, My functions, Graph, Sheet, Chemistry, Base-N, Text tools, Khata forms, CNC, electrical and electronics boxes, the code boxes of the dialogs (ui/ToolDemo.kt).
- Help texts and how-to lists for all new pages. Sources and licences on the About part and in licenses/other.

Repaired on the way
- Convert, multiply or divide: answers with a volume were 1000 times too large or small (UnitConvert.product).
- Partial fractions wrote "/(x + 2)" when the top is 1.
- RSA, big numbers and factoring used a constant that phones before Android 13 do not have (the page would have closed the app there).
- Fixed national holidays were missing in the calendar list.
- Three old unit tests brought up to date.

New permissions (both manifests): USE_FULL_SCREEN_INTENT, FOREGROUND_SERVICE, FOREGROUND_SERVICE_SYSTEM_EXEMPTED, WAKE_LOCK, VIBRATE, ACCESS_NETWORK_STATE; ACCESS_FINE_LOCATION now also in Lite (Emergency link, QR place code). The two manifests must stay equal apart from the Measure lines.

New libraries: play-services-location 21.3.0, play-services-mlkit-document-scanner 16.0.0, play-services-code-scanner 16.1.0, play-services-mlkit-barcode-scanning 18.3.1, Tesseract4Android 4.9.0 (from jitpack.io, only this group is looked for there).
- Switch `onemate.banglaread` in gradle.properties (true in both zips). If jitpack.io cannot be reached and the build stops there, write false: only the reading of Bangla is left out. Source: app/src/banglaReadOn and banglaReadOff.

Files
- New: AlarmActivity; data/AutoPlace, ClockAlerts, ClockStore, CodeReader, CodeStore, EmergencyStore, MoneyStore, NoteAlerts, NoteStore, ScanStore, TextRead, TorchControl, UnitStore, WeatherAlerts, WeatherStore; engine/ClockMath, ClockTones, Coins, MoneyMath, Morse, Notes, NumberWords, PageClean, PagePdf, QrArt, QrRead, SavedRow, ScanRead, UnitPage, Weather; ui/Kit (shared parts of the new pages), ArtView, ClockAlarms, ClockScreen, CodeKit, CodePage, EmergencyScreen, Flags, MoneyScreen, NoteEdit, NoteEditor, NoteMenu, NotesScreen, PickKit, PlaceUi, PrintKit, QrCodeScreen, QrDesign, QrPrint, QrScan, ScanArt, ScanPages, ToolDemo, TorchScreen, UnitScreen, WeatherScreen; assets/flags.tsv; res/font/caveat_sums.ttf.
- Removed: ui/ConvertScreen, CurrencyScreen, NotebookScreen, QrScreen (their work is in the new pages).
- store/play-declarations-v0.1.454-en.txt: texts for the new forms of Play Console. web/privacy-policy.html: 3b, 3e, 3f, 3h, 5.

Checked here
- The WHOLE app was type-checked for the first time (Full, Lite, and with the Compose checker): no faults. The Android part against the real Android 36 library, the AndroidX part against stand-ins that were compared with the official interface lists. Everything newer than Android 8 is guarded.
- Every word, place, size and colour of the new pages compared with the 82 pictures by program; what differs is live (time, weather, counts).
- 527 unit tests pass. All QR designs were read by ZXing small, blurred, turned and dark. Sums, receipts, dates and links with their own tests.
- NOT built with Android Studio, NOT seen on a phone. Never tried at all: the scanning screens of Google, Tesseract on Android, alarms on a locked phone, notifications.

Open
- Phone result of v0.1.450 to v0.1.454 (none received yet).
- Play Console: location declaration (needed from 27 January 2027), full-screen intent, foreground service, Data safety (approximate location for the weather). Upload web/privacy-policy.html.
- Weather notifications use the last forecast fetched while the app was open (condition of MET Norway).
- Later, samples first: Discount, Bazaar, Compass, Counter in the new look. Not made yet: Resize, Translator, Reminder, Recorder, Health, Magnifier.
- GitHub repo is still at 0.1.449.

---

## v0.1.453 (versionCode 646): Cashbook, names of Allah, Quran in Bangla letters, four new Islam pages (2027-01-01, samples OneMate-Cashbook-v2-1 to 8, OneMate-Islam-v7 and v8, approved "B, 2= all, 3= perfect. Final")

Owner's rules added
- Bangla is the main focus: it must be perfect. Names with a hyphen: Al-Quran / আল-কুরআন, Al-Hadith / আল-হাদিস.
- App pinning ("Lock to this app") stays OFF: `Features.appPinning = false` (switched-off list at the top of ui/Features.kt, no. 7).
- The Quran in Bangla letters is a help only: always under the Arabic, never alone, can be switched off, with a note to learn from the Arabic.

Cashbook (home tile ev_cashbook)
- Tabs Entries, Report, Budget, Bills. Three-dot menu: Wallets, Cashbook settings, Recycle Bin. Several books (home, shop), each with its own wallets, entries, bills and budget.
- Entry form: expense, income, transfer; 18 expense and 9 income categories plus own ones; wallet, date, repeat (day, week, month, year), note, receipt picture. The keypad and the save button stay under the page; Next goes to the note.
- Report: month, last month, year, chosen days; ring, bars, six months, the same days of last month; PDF, Excel, picture.
- Budget: whole month and per category, told at 80% and when used up. Bills: every 1, 2, 3, 6 or 12 months, unpaid ones of three earlier months stay in the list; "Mark paid" asks the amount and writes the expense.
- Wallets: first amounts once, count the cash, transfers. The balance counts entries from the day of the first amount on.
- Khata: switch in the settings (OFF at first). Payments written in Khata after it was switched on are shown as income (customers) or expense (suppliers) in the first cash wallet; they are read live, not copied, and are changed in Khata only.
- Reminders OFF for the evening, ON for bills (need notifications allowed). Inexact alarms.
- PIN lock (app PIN); asked at each opening and after two minutes away. With the lock on, notifications show no amounts.
- All on the phone: files/cashbook/book.json, book.bak, photos/. Backup: a zip with the receipts; bringing back adds and never removes. NOT synced to the cloud.
- bKash, Nagad and bank amounts are typed by hand (SMS reading is not allowed by Play policy for this kind of app).

Islam page
- Opening: card "Names of Allah" with the name of the day (sample B). 98 names: 81 from the Quran, 17 from sahih hadith, each with its place; the ayah or hadith is shown on the page of the name. The list in Tirmidhi 3507 is weak and is not used.
- New pages: Learn prayer (18 steps and the rakats), Wudu (wudu, ghusl, tayammum), Night prayer (last third of the night from the prayer times, qunut), Hajj and Umrah. 80 steps, every one with its source (Quran, Bukhari, Muslim; a few sahih ones of Abu Dawud and Nasai).
- Quran in Bangla letters for all 6,236 ayahs (assets/quran_say_bn.txt), made by rule from the marked Arabic text; page "Signs". The same signs are now used in the duas and zikr.
- Bangla of the page proofread; 27 surah names corrected; times say রাত, ভোর, সকাল, দুপুর, বিকাল, সন্ধ্যা in place of AM/PM. The search accepts both usual spellings (ফাতেহা/ফাতিহা, কোরআন/কুরআন, নামায/নামাজ).

Files
- New: engine/Cashbook.kt, AllahNames.kt, IslamLessons.kt; data/CashStore.kt, CashAlerts.kt; ui/CashParts.kt, CashScreen.kt, CashForm.kt, CashPages.kt, IslamLearn.kt; res/font/amiri_names.ttf (Amiri Bold, OFL, only the letters of the names); assets/quran_say_bn.txt.
- Changed: Islam* (ui), IslamTexts, QuranInfo, HadithBooks, IslamStore, QuranStore, HadithStore, Everyday, CalcScreen, MainActivity, OneMateApp, AccountScreen (font credit), Features, SettingsGroups, both manifests (CashAlertReceiver), web/privacy-policy.html (3g, 5).

Checked here
- Cashbook: sums, months, repeats, bills, budget, file form, backup, bringing back and a broken file, by running them. The pronunciation was compared with a separate Latin text: 4,302 ayahs agree letter by letter, in the rest only the way of writing differs. Every hadith number was looked up in the text.
- All new screens type-checked against stand-in libraries with the Compose checker.
- NOT built with Android Studio, NOT seen on a phone.

Open
- Before Play Store: a trusted scholar should read the pronunciation, the lessons, the names, duas and zikr. Several scholars do not allow writing the Quran in other letters (islamqa.info 191497); the owner was told. Upload web/privacy-policy.html. Hide the faded "Coming soon" tiles.
- Offered, not asked for: forbidden prayer times, funeral prayer, missed-fast count.
- GitHub repo is still at 0.1.449.

---

## v0.1.452 (versionCode 645): the Islam page (2027-01-01, samples OneMate-Islam-v2 to v5, Religion-3, -6, -11, approved "Final")

Owner's rules for this page
- Only the Quran and SAHIH hadith. Hasan and weaker hadith are left out everywhere (owner has not asked for hasan; he would write "হাসানও থাকবে").
- No tasbih beads and no counter: zikr is counted on the fingers.
- Spelling in Bangla: আল কুরআন / কুরআন (never কোরআন). Everything in Bangla and English.
- Sahih Bukhari and Sahih Muslim stand on top of the Hadith page.
- Only Islam is shown now. Later, in this order: Christianity, Judaism, Buddhism, Hinduism. The home tile is called Islam until then. Nothing about this is written in the app.
- The hadith must always stay free (condition of HadeethEnc.com): never put this page behind Premium.

What is in it
- Home tiles Islam (ev_religion) and Prayer (ev_prayer). First time: two questions (district, Asr by one or two lengths).
- Opening page: next prayer, five times, Quran, Hadith, Books, Qibla, Zikr, Duas, Ramadan, Zakat, Islamic days, Month table, Settings, a dua of the day.
- Prayer times: 64 districts; counted on the phone, and the month from aladhan.com is saved for offline. A saved time more than 6 minutes from the counted one is not used.
- Reminders (all OFF until the user taps a bell): prayer, sehri alarm, iftar, special days. Exact time only when the user allows it in Android (SCHEDULE_EXACT_ALARM).
- Qibla compass (true north), Ramadan table, Zakat (gold or silver nisab, prices typed by the user), Islamic days, month table.
- Quran: whole Arabic text in the app (6,236 ayahs). Bangla and English translation (Rowwad Translation Center) from QuranEnc.com: a surah is fetched when opened, or all at once; then offline. Bookmarks, copy, share, last place.
- Hadith: HadeethEnc.com, 9 topics, by topic or all at once; then offline. 97 chapters of Bukhari and 56 of Muslim with number ranges; each chapter and number opens on sunnah.com.
- Duas 51 (18 from the Quran), zikr 24, each with its source.
- Books page: names and links only of at-tahreek.com, ahlehadeethbd.com, ahlehadeethbd.org, jamiyat.org.bd, nirf.org.bd, ikhlasbd.com (and the online library of Hadeeth Foundation, library.hadeethfoundationbd.com).
- Search over surahs, duas, saved translation and saved hadith; "2:255" opens an ayah.

Files
- engine: PrayerMath, Districts, IslamTexts, HadithBooks, QuranInfo. data: IslamStore, PrayerOnline, PrayerAlerts, QuranStore, HadithStore; Geo.once(). ui: IslamParts, IslamScreen, IslamPages, IslamRead.
- assets/quran_ar.txt; res/font/amiri_quran.ttf, noto_naskh_arabic.ttf (both OFL, licences in licenses/fonts).
- Changed: Everyday.kt, CalcScreen.kt, MainActivity.kt (openIslam), OneMateApp.kt, AccountScreen.kt (credits), both manifests (receiver, SCHEDULE_EXACT_ALARM), web/privacy-policy.html (3b, 3f).

Quran text
- From QuranEnc.com; its font encoding was changed to standard Unicode for Amiri Quran. 5 missing spaces (15:7, 27:20, 36:22, 37:164, 41:47) and lost marks in 17:7 and 2:72 were put right. Compared with a second copy: every letter of all ayahs agrees; one small seen sign in 52:37 is not shown.

Checked here
- Prayer math against aladhan.com (Dhaka, 4 days of January 2027: at most 1 minute apart), order of times in 64 districts over 4 years, qibla 277.6 degrees from Dhaka, zakat, days.
- The readers of QuranEnc, HadeethEnc and aladhan with answers in the real form of the sites. All new screens type-checked against stand-in libraries with the Compose checker.
- NOT built with Android Studio, NOT seen on a phone.

Open
- Before Play Store: a trusted scholar should read the duas, zikr and sources; upload web/privacy-policy.html to the site; look at the Data safety form (approximate location); email QuranEnc.com if the app will have a paid version; hide the faded "Coming soon" tiles.
- Full Bukhari and Muslim text in Bangla: needs permission of the publisher or sunnah.com. Later phase ("Advance"): the owner can give copies (files or photos); first 2 to 3 test pages.
- Books and fatwa text of the six sites: only after written permission.
- Hadith/translation inside the app from the first start: not done, they are downloaded once by the app.

---

## v0.1.451 (versionCode 644): the Calendar page (2027-01-01, samples OneMate-Calendar-1 to 8)

- One page for the Everyday tiles Calendar, Bangla, Hijri and Holidays. Tabs Month, Year, Events, Holidays; three-dot menu: Go to a date, Date tools, Calendar settings. Search in the header (events and holidays).
- The phone's own calendar is NOT used (owner's decision); no calendar permission. Entries are saved in the prefs file onemate_calendar; backup and restore as a text file. Not synced to the cloud.
- Files: engine/CalendarMath.kt (Bangla and Hijri both ways), engine/CalendarEvents.kt (entries, repeats, reminders, file form), engine/Holidays.kt (the 2027 list), data/CalendarStore.kt, data/CalendarAlerts.kt (reminders), data/CalendarOnline.kt (Remote Config), ui/CalendarScreen.kt, ui/CalendarPages.kt, ui/CalendarParts.kt.
- Hijri: Umm al-Qura table 1365 to 1500 AH, one day behind for Bangladesh, user adjustment -2 to +2.
- Holidays 2027: 29 (15 + 14) plus the optional ones by religion. 13 April (Chaitra Sankranti) is for the three hill districts only, so it is not red and is not taken off the working days.
- Every new year: put the new list in Firebase Remote Config, parameter `holidays_bd` (one line for each holiday: date|kind|group|moon|English|Bangla, see engine/Holidays.kt). `hijri_adjust_bd` (-2 to 2) corrects the Hijri date on all phones.
- Reminders: inexact alarms (can come some minutes late), shown up to 12 hours late after the phone was off. Receiver added to BOTH manifests (src/main and src/measureOn).
- ToolHeader has a new last parameter `more` (own lines of a page in the three-dot menu).
- Fixed from 0.1.450: the Timer sound was cut off at once; the home tiles now have the icons of the approved sample 9; number boxes of Timer and Discount use the app's keypad; grey boxes of the new Everyday pages are white with a soft shadow; SET_ALARM was missing in the Full manifest.
- Checked here: all date math, repeats and reminders by running them; the new screens type-checked against stand-in libraries. NOT built with Android Studio.

---

## v0.1.450 (versionCode 643): home EVERYDAY block redesigned (2027-01-01)

- EVERYDAY: 36 small tiles, 5 in a row, order of importance; hide/show button at the right of the heading (remembered). Light look only.
- Files: ui/Everyday.kt (tile list, block), ui/EverydayScreens.kt (new pages), engine/EverydayMath.kt (Bangla date, discount, time text).
- Working: Basic, Scientific, Khata, Currency, Convert, Note, Scan, QR Code, Age, Password (existing); Calendar, Bangla, Hijri, Clock, Alarm, Emergency, Torch, Bazaar, Discount, Timer, Stopwatch, Counter, Compass (new).
- NOT BUILT (faded, "Coming soon"): Religion, Cashbook, Prayer, Weather, QR Scan, PDF Maker, Resize, Translator, Reminder, Holidays, Recorder, Health, Magnifier.
- Open: dates are calculated on the phone (no internet sync yet); Hijri default adjust -1; Timer sound only while its page is open.
- LIFE & WORK now also holds Programmer, Measure, Finance, Utilities, Productivity. The Converters tile is gone from the home page.
- Manifest: added com.android.alarm.permission.SET_ALARM.
- NOT compiled with Android (only the date math was run, and a syntax check).

---

# OneMate STATUS v0.1.447 (2026-12-27) — Convert and Currency pages in the new light style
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
- (Khata step numbers moved again, see below.)

## v0.1.437 (versionCode 628) — Spreadsheet and Notebook pages, light look (samples SHEET-NEW, NOTES-NEW, approved "Final")
- SheetScreen (light look only): header with search, globe and ⋮ menu; chart chip white with blue bar/grid icon; cells white with soft shadow and blue ring on the chosen cell; column letter and row number of the chosen cell blue; chart bars blue on a white card.
- SheetScreen keypad (light): A–H, SUM…VLOOKUP white keys with blue text; ( ) × ÷ + − soft blue (EqSoft); , < > : ↓ light grey; Use = solid blue key with white text; cell errors red.
- ToolPad ExprBox: new param `light: Boolean = false` (before onClick) — white box with a blue active ring; only Spreadsheet passes it.
- NotebookScreen (light): header ⋮ menu (title "Notebook" now shows in full); search box white round pill (CatalogSearch lightPill); New note = soft blue button with a plus; empty notebook shows a blue page icon, "No notes yet." and the hint "Tap New note to write your first one"; note cards white with soft shadow.
- (Khata step numbers moved again, see below.)

## v0.1.438 (versionCode 629) — Base-N and Program pages, light look (samples BASEN-KEYPAD, BASEN-PROGRAM, approved "Final")
- BaseNScreen (light): header ⋮ menu; DEC/HEX/BIN/OCT in one white block, chosen one soft blue; Input/Result chip soft blue (ToolTabs new param `light: Boolean = false` before onSelect); A and B boxes white, active one blue ring and blue letter.
- BaseNScreen keypad (light): A–F row (light grey, faded when not allowed) above the standard ToolKeypadCompact (the Electrical keypad). "00" sits where the dot is (ToolKeypadCompact new param `dotLabel: String = "."` before onSign; it still calls onDot). Long press on CE = ±. No "=" key: the Result tab does the same. Dark look keeps the old keypad.
- ProgramScreen (light): header ⋮ menu; Slot 1–3 (white, bookmark or play mark) and Save 1–3 (soft blue, download mark) in two even rows — fixes "Save 3" breaking into one letter per line; inputs, code and answer boxes white; Run solid blue with a play mark; errors red.
- (Khata step numbers moved again, see below.)

## v0.1.439 (versionCode 630) — More/home mode page: one open tile, pinned tiles may stay open
- ModeSheet entryToggle: opening a tile closes every other open tile that is NOT pinned (ModeMarks.pins, long press → Pin). A pinned open tile stays open, so two can be open on purpose. Unpinned: only one open (Math formulas closes when Physics formulas opens).
- Saved state (Back): pinned open tiles plus the last opened tile come back.
- Note: single-open came first in v0.1.432.3; a phone on an older build still shows several open.
- (Khata step numbers moved again, see below.)

## v0.1.440 (versionCode 631) — mode page open panels, FX-1 style (samples FX-PANEL, ALL-PANELS, approved "Final")
- ModeSheet openPanel, light look only: no gold pointer; soft panel (#F6F8FB); heading = blue mode icon + blue name + grey tool count ("8 tools" / "1 tool"); tools two per row as white cards (whiteSoft) with a 34dp soft-blue icon box (catToolIcon, blue 1.5 stroke) and the name (13sp, wraps up to 3 lines, never smaller). Long press Favorite/Pin marks kept. Dark look unchanged.
- Applies to every tile with tools: Mathematics, Chemistry, Finance, Converters, Utilities, Productivity, Programming, Engineering (arrow), Math formulas, Physics formulas.
- (Khata step numbers moved again, see below.)

## v0.1.441 (versionCode 632) — single-tool tiles open their page directly
- ModeSheet entryToggle: a tile with exactly one tool (now Finance) opens that tool's page at once (tap, arrow or the long-press open), no list of one. Tiles with two or more tools still open the FX-1 panel to choose.
- (Khata step numbers moved again, see below.)

## v0.1.442 (versionCode 633) — new header style (search, globe, ⋮) on the remaining 22 pages
- ToolHeader `menu = WhiteLook.on` and `onPages = PageChooser.show()` (light look only) added on: formula pages (Math and Physics formulas), Equation, Statistics, Matrix/Vector, Algebra (CAS), Graph, Function tools, My functions, Chemistry, Periodic table, Programmer text tools, Image to OLED, Algorithm animation, API·DNS·SSL, Device info, Scan/Draw, Measure, Saved results, Result picture, Flashcards and quiz, Pulse and breathing, Application manual.
- Electrical, Electronics and CNC home pages keep their own box header (user's choice).
- ToolHeader menu mode: a page with no onSearch uses onPages for the search icon, so the search icon always shows (QR, Notebook too).
- Dark look unchanged.
- (Khata step numbers moved again, see below.)

## v0.1.443 (versionCode 634) — tool list picker (four-squares list), new look (sample PICKER-NEW, approved "final")
- ToolChips picker dialog, light look only: soft panel #F6F8FB (22dp corners), white round search box (CatalogSearch lightPill), options two per row as white cards (whiteSoft) with a 32dp soft-blue icon box (kindIcon, blue) and the name (13sp, wraps up to 3 lines); chosen option = soft blue card, blue SemiBold name. Long lists scroll inside (max 480dp). Dark look unchanged.
- One change covers every page with more than four options: Program examples, generic tool pages (Engineering, Geometry, Agriculture, Medical, Electrical, Electronics… lists), Equation, Statistics, Function tools, Algebra, Base-N result ops, Programmer text tools, Matrix/Vector ops, My functions, Graph modes, OLED, Algorithm animation, API methods.
- (Khata step numbers moved again, see below.)

## v0.1.444 (versionCode 635) — icons for every picker option (sample NEW-ICONS, approved "Final")
- CatalogIcons: 38 new line icons (circle, sphere, cylinder, cone, polygon, percent, trend, egg, sigma, fx, matrix, vector, terminal, key, tooth, ecg, drip, compass, paint, tiles, pile, wall, tank, log, cart, car, signal, magnet, segment, arm, level, layout, loop, dice, scissors, recycle, flipflop, led). Now 173 icons.
- PageTile KIND_ICON_WORDS: about 400 more words appended after the old ones (old matches unchanged; the new words only apply where nothing matched before). All 449 options that showed the general calculator icon (list ONEMATE_NO_ICON_LIST.md) now get a theme icon.
- A new calculator whose name matches no word still gets the general icon; add a word then.
- (Khata step numbers moved again, see below.)

## v0.1.444.1 (versionCode 636) — fix: keypad closed after every digit on panel tool pages
- GenericToolScreen (panel pages such as PF capacitor, Engineering): the keypad no longer closes when the page scrolls. Typing a digit grows the answer, the page moved by itself and that counted as a scroll, so the keypad hid after each digit. Now only a tap outside the boxes (or Next on the last box, or Back) closes it.

## v0.1.445 (versionCode 637) — unit menu on every kg/cm box; keypad hides on an outside tap on every tool page
- New AutoUnits.kt: a value box whose label ends in kg, g, cm, mm, m, L or mL (and that has no units of its own) gets the unit chip menu: kg → g, kg, lb, oz; g → mg, g, kg, oz, lb; cm → mm, cm, m, in, ft; mm → mm, cm, m, in; m → mm, cm, m, km, in, ft; L → mL, L, gal (US); mL → mL, L, fl oz. The number is turned into the label's unit before the formula (formulas unchanged). The box label drops the unit ("weight", "height"); history and export save the chosen unit ("weight lb"). About 700 boxes across Medical, Agriculture, Engineering, Civil, Mechanical… pages.
- GenericToolScreen: a tap outside the boxes now hides the keypad on every tool page (before only on panel pages); a tap on a box opens it again; plain pages still open with the keypad shown.
- (Khata step numbers moved again, see below.)

## v0.1.446 (versionCode 638) — one standard page for every tool (Electrical page style; sample STANDARD-PAGE, approved "Final")
- GenericToolScreen, light look: every tool page now works like the Ohm page — `panelTool = k.panel != null || WhiteLook.on`. A kind with no panel uses the plain answer panel ("gen:plain" in panelName; step 2 is "Answer"). No more answer-above / arrow / fixed-keypad layout: boxes on top, keypad opens on a tap on a box and closes on a tap outside, numbered steps below. Covers the ~489 plain pages (Agriculture, Medical, Programmer, Finance, Geometry, Date, Complex, Stats plus, Polynomial, Inequality, Convert groups, CALC/SOLVE…). Dark look unchanged.
- Card 1 "Your values": the boxes sit in a ProFold numbered card (the Electrical page's card: blue number, title, blue chevron in a soft circle, opens/closes).
- SectionHead, light look: every step head is a white card head (number 20sp blue, title 17sp) like the Electrical cards (affects all pages that use SectionHead).
- Result picture step: a closed ProFold card ("the answer as a picture to save or share"), opens with a tap.
- (Electrical, Electronics and CNC header change was undone in v0.1.446.1.)
- Not done in this build: the content of steps after the head (answer card, lab, graph…) is not yet inside the same white card as its head; it sits right under it.
- (Khata step numbers moved again, see below.)

## v0.1.446.1 (versionCode 639) — fixes
- Electrical, Electronics and CNC home pages: header back to their own box (warning, download, pages, ?, globe, mouse), no ⋮. These three special pages are left out of every general change.
- Keypad closed after every digit (BMI, PF capacitor and all tool pages): the root closes the keypad for any tap that touched no number box, and the keypad keys were not counted. New Modifier.keypadTouch() in NumberPad.kt marks a touch on the keys (and on the whole keypad sheet in GenericToolScreen) like a touch on a box. ToolKeypadCompact uses it, so every page with that keypad keeps it open while typing. (The v0.1.444.1 scroll change was not the cause.)

## v0.1.447 (versionCode 640) — value boxes: unit chip beside the name, two-part height, sex as a list (sample BMI-3BOX, approved "Final")
- GenericToolScreen inputBoxes rebuilt around one `boxCell(id, name, modifier)`: the unit chip (UnitMenuChip) sits on the name row, the number gets the full width below (a long number like 70.96 is no longer covered). Box height 56dp (48dp when more than 6 boxes). Light look: blue ring and blue cursor on the box in typing.
- Two-part height: a box whose label starts with "height" and has a length unit (cm/mm/m auto units) is shown as a full-width "height" row with two boxes and a "+" (5 ft + 6 in, 1 m + 65 cm); each part has its own unit. The second part is kept in spare slot 15 - i (values and unitSel), added in the base unit in `typed`; a line under it shows the total ("height = 167.64 cm"). Next goes main → second part → next box; AC clears both. (BMI, BMR and other "height …" boxes.)
- Sex: every box labelled "sex" (all are 1 male / 2 female) is a ChoiceMenu (new in UnitMenu.kt): big blue Male / Female with a chevron and a drop-down list; an empty box starts as Male (1). No keypad for it.
- Khata step 2 now v0.1.448, step 3 v0.1.449.

---

## v0.1.448 (versionCode 641) — every code box is a drop-down list

Owner's ask: "সবগুলো মেল ফিমেল ড্রপ ডাউন করে দেন। 1, 2 এগুলো রাখবেন না ... যে ক্ষেত্রেই হোক না কেন।"

- New `ui/ChoiceBoxes.kt`: `Pick(value, name)` and the shared lists in `Choice` (yesNo, sex, child, area, metal, phases,
  layer, layout, quizShow, often, limb, groups, unitsOf, plus builders n / from / list / v / score).
- `ToolKind` got `picks: Map<Int, List<Pick>>` and `pickFn` (a list that follows another box: unit +/− and ×/÷ pages).
- 146 calculators now pick their code boxes from a list (all of ToolKinds2–7, plus the two unit pages of ToolKinds.kt):
  sex (10 tools, Glasgow-Blatchford, Ventilator and Heart risk included), boy/girl, every 0/1 yes-no box of the medical
  scores, every land "unit" box (decimal, bigha, acre, hectare — found from the engine's area() / AK.ha()), materials,
  shapes, kinds, cases, curves, layers, crops, animals, scores with their meaning (GCS, APGAR, NIHSS, Braden, PHQ-9,
  GAD-7, PEWS, HEART, Child-Pugh, SOFA vasopressor, ASA, Mallampati, ECOG, Karnofsky, Bishop), and the rest.
- Box names lost their codes ("sex 1/2" → "sex", "kind 1-6" → "kind", "1 T · 2 P" → "known" ...); hints lost every
  "1 = ..., 2 = ..." sentence (English and Bengali). `AREA_HINT` and `YN` removed.
- GenericToolScreen: a pick box is never typed into (keypad skips it, Next passes over it, AC keeps it); a value not in
  the list starts at the first entry; a list with long names takes a full row and wraps to two lines; history and the
  exported page show the picked name, not the number. Auto units never go on a pick box.
- `ChoiceMenu`: long lists scroll (max 420dp), entries wrap.
- Engine: name accessors `Electronics.pinoutNames`, `Agri.localUnitNames`, `MechAdvGeneral.materialNames/symbolNames`,
  `CivilAdvSite.symbolNames/densityNames`; four notes no longer say "type 1 to N" / "give 1 or 2".
- Kept as typed numbers on purpose (real numbers, not codes): K-map outputs 0/1, data bits, stop bits, SF, card number,
  counts (risk factors, Caprini), corners, IP-code digits, 7-segment digit, HTTP code.
- Bishop station starts at 0.
- Not compiled here (Compose); bracket balance checked on every changed file.
- Khata Step 2 / Step 3 move to v0.1.449 / v0.1.450.

---

## v0.1.449 (versionCode 642) — page-list icon is black

Owner's rule: four squares that open the **page list** (Basic, Scientific, Electrical, Electronics, CNC, Measure ...) are a
working icon → **black**. **Blue** four squares are only for the **menu of all modes / categories**.

Searched the whole app for the four-squares icon and every `PageChooser.show()`:
- ToolParts `ToolHeader` ⋮ menu row "Page list": blue → black (`iconInk`). Covers every tool page with the new header.
- ToolParts `ToolHeader` one-box header (Electrical, Electronics, CNC, Manual): page-list icon blue → black in the light look.
- PageExport `PagesButton`: blue → black in the light look.
- Guide animation key strip: the page-list key is black in the light look.
- Already black/grey, unchanged: page-list keys on the Basic keypad (CalcKeypad), Convert keypad (KeyPages), function row
  (KeyRows), Scientific shift face (SciFullKeys).
- Kept blue on purpose (they open the mode menu or the full tool list, not the page list): home "More" icon (CalcDisplay),
  keypad More keys (CalcKeypad right end, SciKeypad, KeyRows), tool-chip "More" pickers (ToolParts), ModeSheet section head.
- Dark theme keeps its amber.
- Khata Step 2 / Step 3 now v0.1.450 / v0.1.451.
