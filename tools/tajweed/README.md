# The maker of the Bangla pronunciation (tajweed and makhraj)

Every Arabic word in Bangla letters in OneMate is made by these scripts from the fully marked Arabic text, never by hand.
The rules: `ONEMATE_TAJWEED_RULES.md`; what the three books say, with page numbers: `ONEMATE_TAJWEED_BOOK_NOTES.md` (both in the root of the source and in the Project). Python 3.9 or newer, no extra packages.
Nothing here goes into the app; Android Studio does not look at this folder.

## Making the texts again
Run from anywhere; the scripts find the source tree by themselves and write into it.

| Command | Writes |
|---|---|
| `python3 tools/tajweed/put.py` | `assets/quran_say_bn.txt` (6,236 ayahs), `engine/IslamTexts.kt` (duas, zikr), `engine/IslamLessons.kt`, `engine/AllahNames.kt` |
| `python3 tools/tajweed/info.py` | the names of the 114 surahs and 30 paras in `engine/QuranInfo.kt` |

Run twice, the second run says "changed 0". A new dua or lesson: write its Arabic with all signs into the Kotlin file, put any text in `sayBn`, run `put.py`.

## Checks (all of them after every change of a rule)
| Command | What it does | Right answer |
|---|---|---|
| `back.py` | reads the Bangla back into sounds: no sign may be read in two ways | 3 ayahs (2:196, 16:90, 21:45), looked at by hand |
| `allah.py` | thick or thin lam of Allah, decided a second time from the Arabic signs alone | 2,704 places, 0 differ |
| `long.py` | long vowels counted a second time from the letters | 4 ayahs (2:72, 11:41, 39:69, 89:23), rare letter forms, right |
| `madd.py` | length of madd found by rule, for texts that are written without the madda sign | 2 (6:143, 6:144) |
| `spelling.py` | the whole Quran turned into the two ways in which duas are written (Arab spelling; print of Bangladesh, India and Pakistan) and read by `dua.py` | 23 and 22 ayahs, only words that the Quran alone writes in its own way |
| `signs.py` | every sample word of the page "Signs of the pronunciation" stands in the texts of the app | not found 0 |
| `rules.py` | the rules counted per ayah against a separate tajweed marking | ikhfa, iqlab, both idgham and lazim differ in 0 ayahs; the two other madds differ in the 53 ayahs named in the rules |

`rules.py` needs `tajweed.hafs.uthmani-pause-sajdah.json` beside it: https://github.com/cpfair/quran-tajweed (folder output, CC BY 4.0). It is not part of this source.

## The scripts
- `engine.py`: from the marked Arabic to the sounds (which letter is said, doubled, joined, hidden; where a stop changes it; the single special places).
- `writer.py`: from the sounds to Bangla letters; the one table of signs is here (`CB`).
- `dua.py`: texts in ordinary spelling (duas, hadith) are first turned into the signs of the Quran text. Both ways of writing are understood: الْعَالَمِينَ، إِنَّا، فِي and الْعٰلَمِيْنَ، اِنَّا، فِيْ، لِلّٰهِ، بِهٖ.
- `onemate_tajweed.py`: the same maker in one file, for a chat without this source; texts only, it does not write into the app. It is made by `onefile.py`: after a change of a rule run that and put the new file into the Project (claude/onemate_tajweed.py).
- `names.py`, `lessons.py`: the names of Allah (title in the usual spelling, exact form with signs) and the prayer lessons.
