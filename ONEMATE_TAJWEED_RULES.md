# OneMate: Arabic in Bangla letters. The rules of tajweed and makhraj (v0.1.456.1, 2027-01-02)

## How to use this in a new chat (the owner's order of 2027-01-02, 08:49: "যেন নতুন চ্যাটে গেলেও এখান থেকে কালেক্ট করে")
Whenever Arabic has to be written in Bangla letters, or such a text has to be changed or checked (Quran, dua, zikr, adhan, a name, a sample picture, an answer):
1. Read this file first. The newest copy is the one in the Project (claude/ONEMATE_TAJWEED_RULES.md).
2. Perhaps the text is ready: `claude/ONEMATE_TAJWEED_TEXTS.md` has Arabic and Bangla of the prayer, every dua and zikr of the app, the 98 names of Allah, the names of the surahs and paras, Al-Fatihah, Ayatul Kursi, 2:285-286, 59:22-24, the surahs 93-114, the adhan and everyday words. Search it by the Bangla title (project_search) and copy.
3. If not, make it with the tool: `tools/tajweed/onemate_tajweed.py` when the source is at hand, else `claude/onemate_tajweed.py` from the Project (one file, needs nothing else; write it to the disk unchanged and run `--test` first). Give it the Arabic **with all its signs**: `python3 onemate_tajweed.py "رَبِّ زِدْنِي عِلْمًا"`. Arab spelling and the print of Bangla books (اَلْحَمْدُ لِلّٰهِ رَبِّ الْعٰلَمِيْنَ) are both understood. Use what it gives; never write the Bangla by ear or by hand.
4. Where a rule stands in the books, with examples and page numbers: `claude/ONEMATE_TAJWEED_BOOK_NOTES.md` (in Bangla, good for answering the owner).
5. For the app itself: put the Arabic into the Kotlin file and run `tools/tajweed/put.py` in the source (README there), then the checks of section 10 and the test `SayTest`.
6. If a rule has to change: change it in `tools/tajweed` first, run all checks, run `tools/tajweed/onefile.py` (it makes the one-file tool again), then bring this file, the notes, the ready texts and the tool in the Project up to date.

Order of the owner (2027-01-02, 07:16): "আমি চাই বইয়ের প্রত্যেকটি পার্ট আপনি খুব গভীরভাবে পর্যবেক্ষণ করে এখান থেকে তাজবিদ, মাখরাজ এই ২ টা ঠিক করে তারপরে আমাদের যে চেঞ্জগুলো দরকার সেগুলো চেঞ্জ করবেন ... এরপর সেটা মেমোরি করে আমার অ্যাপসের এটা অ্যাপ্লাই করবেন।"

These rules hold for **every** Arabic word in Bangla letters in the app, in samples and in answers: the Quran, duas, zikr, the prayer lessons, the names of Allah. Nothing is written by ear.

## Sources (read whole, every page)
Dr. Muhammad Asadullah Al-Ghalib, Hadeeth Foundation Bangladesh:
- **Q1** = আরবী ক্বায়েদা, 1st part (the owner's PDF). **Q2** = আরবী ক্বায়েদা, 2nd part (the owner's PDF).
- **TS** = তাজবীদ শিক্ষা, read on the publisher's page: https://library.hadeethfoundationbd.com/read-online/tajweed_sikkha
Page numbers below are the printed ones. The words of the rules are our own; nothing is copied from the books.

## 1. Every letter has a sign of its own (makhraj: Q1 p8-11, Q2 p13-16, TS p19-23)
| No | Place | Letter = sign |
|---|---|---|
| 1 | hollow of the mouth, with the air | madd letters ا و ي = "-", ূ, ী |
| 2 | start (bottom) of the throat | ء = ’ (nothing at the start of a word), ه = হ |
| 3 | middle of the throat | ع = ‘, ح = হ় |
| 4 | end (top) of the throat | غ = গ (thick), خ = খ (thick) |
| 5 | root of the tongue and the palate above it | ق = ক্ব (thick) |
| 6 | a little in front of that | ك = ক |
| 7 | middle of the tongue and the palate | ج = জ, ش = শ, ي = ইয়/য়/ই |
| 8 | back side edge of the tongue and the upper molars | **ض = য্ব (thick)** |
| 9 | front of the tongue, gum of the upper teeth | ل = ল |
| 10 | the same, through the nose | ن = ন |
| 11 | tip of the tongue, gum of the upper teeth | ر = র |
| 12 | front of the tongue, root of the upper front teeth | ط = ত্ব (thick), د = দ, ت = ত |
| 13 | tip of the tongue, edge of the upper front teeth, soft | ظ = জ্ব (thick), ذ = য, ث = ছ |
| 14 | tip of the tongue, edge of the lower front teeth, with a hiss | ص = স় (thick), ز = জ়, س = স |
| 15 | inside of the lower lip, edge of the upper front teeth | ف = ফ |
| 16 | both lips | ب = ব (wet part), م = ম (dry part), و = ওয়/ও (a small gap stays) |
| 17 | inside of the nose | نّ = ন্ন, مّ = ম্ম |

A different letter is a different meaning (TS p12-13, p23-26), so two Arabic letters never share a sign.

**ض is never d.** Q2 p14 and TS p21-22: its sound is nearest to ظ and has nothing to do with دال; in Bangla it is to be written with য, not দ; who cannot say it reads য, never দ. Until v0.1.455 the app had দ্ব: that was wrong.

## 2. Thick and thin (Q2 p17, p50-53; TS p17, p29)
- Always thick: خ ص ض ط ظ غ ق. Thick is said with the mouth in its usual shape, not rounded.
- Thick letter with zabar or with alif: **no আ-কার**: ক্ব-লা, স়ির-ত্ব্, খলাক্ব্, গফূর (Q2 p15: র without আ-কার is the thick one). The short zabar follows the print of the books (compared letter by letter in 16 surahs, BOOK_NOTES section 16):
  - no আ-কার: at the beginning of a word (রহ়্‌মা-ন), after a letter without a vowel (আখ্‌রজাতিল), after a dash (আখ্‌বা-রহা-), and inside a word before a doubled letter or a letter without a vowel (মুস়ল্লীন);
  - আ-কার without a dash everywhere else inside a word: before another syllable (বারাকা-ত, খলাক্বা), before hamza or ‘ain (ওয়াম্‌রাআতুহূ, আত্বা‘না-), before ই and ও (লিয়ুরাও, ক্বুরাইশ; but nouns after li, bi, a: লিক্বওমি, বিগইরি), in the last syllable (ওয়াক্বাব্), and always with tanween (কাছীরাঁন, খইরাইঁ). It is thick there too.
- ر: thick with zabar or pesh, thin with zer. Sakin: thick after zabar or pesh, thin after zer, but thick when a thick letter follows in the same word (মির্‌স়-দা-) or the zer is a passing one. At a stop: thin after a sakin ya; after another sakin letter the vowel before it decides.
- **The lam of Allah**: thick after zabar or pesh and at the start = ল্ল- (আল্ল-হু, হুওয়াল্ল-হু, আল্ল-হুম্মা), thin after zer = ল্লা- (বিল্লা-হি, লিল্লা-হি). Every other lam is thin. 2,704 places in the Quran: 1,992 thick, 712 thin.

## 3. Long vowels: one dash = one alif (Q1 p5-6, p17-18; Q2 p36-42; TS p35)
| Kind | Alifs | Written |
|---|---|---|
| the plain long vowel | 1 | "-" after আ-কার or a thick letter; ূ and ী have no dash |
| hamza in the next word (munfasil), also ya/ha joined to the word (ইয়া---আইয়্যুহা, হা---উলা----ই) | 3 | --- |
| hamza in the same word (muttasil) | 4 | ---- |
| a sakin or doubled letter after it (lazim), and the three-letter names at the head of surahs | 4 | ---- (আলিফ লা----ম মী----ম, স়----দ্) |
| two-letter names at the head of surahs | 1 | হা-, র-, ত্ব-, ইয়া- |
| end of an ayah, leen at a stop | 1 to 3, 1 to 2 | no dash; explained on the page of signs |
Arab reciters count 4-5 and 6 harakat for the middle kinds; the page of signs says so.

## 4. Noon sakin and tanween (Q1 p19-21, Q2 p43-45, TS p18)
- Izhar before ء ه ع ح غ خ: ন, clear (মিন খওফ).
- Idgham: ي ও و with the nose (মাইঁ ইয়া..., ...ওঁ ওয়া), م ن with the nose (মিম মা-, মিন না-র), ل ر without (মির রব্বিহিম, মিল লাদুন্না-). Not inside one word (দুন্‌ইয়া-).
- Iqlab before ب: ম (মিম বা‘দি).
- **Ikhfa before the other fifteen: ঁ + ন (আঁন্‌তা, মিঁন শার্‌রি). Never ং** (the books say so in plain words). The ঁ is the books' own sign for the nose, the ন is how they write it; so ikhfa can be told from izhar.
- Tanween before a sakin letter of the next word: a small "নি" (খইরুনিত্ব্‌মাআন্না), not at a stop (Q2 p49).

## 5. Meem sakin and ghunna (Q2 p46-48)
Ikhfa before ب, idgham before م, izhar before the other 26, above all before و and ف. Ghunna: a whole alif on نّ and مّ, a little less in ikhfa, iqlab, idgham.

## 6. Sakin, qalqala, tashdid (Q1 p15-17, Q2 p30-35, TS p30-31)
Sakin: hasanta. Qalqala ق ط (thick) ب ج د (thin) in the middle and at a stop: ক্ব্ ত্ব্ ব্ জ্ দ্. Tashdid: the letter twice. A sakin letter that goes into the next one is not written (ইয়াখ্‌লুক্‌কুম, ‘আবাত্তুম).

## 7. Stops (TS p37-43, Q2 p33)
The last short vowel falls. Round ta = হ. Two zabar = "-". ۚ ۗ ۘ = ",". The four places of sakta are written "(সাকতা)": 18:1, 36:52, 75:27, 83:14. Ishmam 12:11: "(ইশমাম)".

## 8. Single places, all checked (TS p44-51)
ها ضمير: 7:111, 26:36, 27:28 sakin; 39:7 short; 25:69 long; 24:52 sakin qaf with a short ha. Alif written but not said: 3:144, 3:158, 7:103, 9:47, 11:68, 13:30, 18:14, 18:38, 21:34, 27:21, 30:39, 37:68, 47:4, 47:31, 59:13. The seven alifs (أنا, لكنا, الظنونا, الرسولا, السبيلا, سلاسلا, قواريرا): only at a stop. ص said as س: 2:245, 7:69. Long hamza of a question: 6:143-144, 10:51, 10:59, 10:91, 27:59. 11:41 imala মাজ্‌রে-হা-.

## 9. Where the app does not follow the spelling of the books, and why
- وُ وِ are written "ভু ভি" there. Here ওয়ু, ওয়ি: the same book says that و comes from the open gap of the lips (Q2 p16), and ভ closes them.
- They often write ে for zer; here always ি.
- They use one Bangla letter for several Arabic ones (য for ذ ظ ض, ছ for ث ص, হ for ه ح). Here each has its own sign.
- In a few places the books write ল্লা- where their own rule asks for ল্ল- (রহমাতুল্লা-হি). Here the rule decides.
- Titles and ordinary Bangla keep the usual spelling: আল্লাহ, আর-রহমান, আল-ক্বাবিয; the exact form stands under it ("উচ্চারণ: আল্ল-হ").

## 10. How it is made (tools/tajweed in the source)
`python3 tools/tajweed/put.py` makes every pronunciation again from the marked Arabic and writes it into the app (assets/quran_say_bn.txt, engine/IslamTexts.kt, IslamLessons.kt, AllahNames.kt); `info.py` the names of surahs and paras. A new dua: put its Arabic into the Kotlin file, run put.py. Never edit the Bangla by hand.
Checks: `back.py` (the Bangla is read back into sounds: every sign has one meaning), `allah.py` (lam of Allah counted a second way), `long.py` (long vowels counted a second way), `spelling.py` (the whole Quran in ordinary spelling and in the print of Bangla books, read as duas are), `signs.py` (sample words of the page of signs stand in the texts), `rules.py` (against the separate marking github.com/cpfair/quran-tajweed, output/tajweed.hafs.uthmani-pause-sajdah.json, CC BY 4.0; put the file beside the script).
Result of v0.1.456.1:
- the same as the separate marking in every ayah: ikhfa 5,301, iqlab 562, idgham 3,933 + 1,035, long vowels of the kind lazim 148;
- long vowels before a hamza: 5,170 here, 5,169 there (it misses one in 17:7). In 53 ayahs it gives the other kind (three or four alifs); each was looked at, and the rule of the books gives ours: haula'i, also with a letter before it (44 ayahs; ها is a word of its own), "ya Adamu" (2:33, 2:35, 7:19, 20:117, 20:120; named as munfasil in Q1 p18), and 5:29, 17:7, 28:76, 30:10;
- lam of Allah: 2,704 places, the second count gives the same in all; long vowels counted a second way: the same but for 4 ayahs with a rare letter form (2:72, 11:41, 39:69, 89:23), which were read by hand;
- read back into sounds: 6,233 of 6,236 ayahs the same; the other three (2:196, 16:90, 21:45) are a ya before a pause and were read by hand;
- the আ-কার of thick letters against the printed Bangla of the books: 80 of 85 places the same (73 in v0.1.456); in the other five the books write it both ways;
- the whole Quran read from ordinary spelling: 6,213 of 6,236 ayahs the same, from the print of Bangla books 6,021 of 6,043; the others have words that the Quran alone writes in its own way, so give an ayah in the script of the Quran;
- unit test `SayTest` (11 tests).

A scholar should still read it before the Play Store release.
