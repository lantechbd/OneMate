# OneMate: how a book is added, and the books that have no file yet (v0.1.458, 2027-01-02)

The owner's order: every book of the publisher's library stays in the app ("খ) সবগুলো থাকবে, মোট ১৬২টা। Final"). 135 of the 162 titles have a file on the publisher's site and are in the app. The 27 below have none, so there is nothing to fetch. This list replaces claude/onemate_books_catalog.py (the old list of 162).

## The list in the app
`app/src/main/kotlin/com/lantechbd/onemate/engine/BookCatalog.kt` is the only list. Writers and translators stand at the top (`person`), then the 13 subjects, then one line for each book.

To add a book:
1. Open its page on https://library.hadeethfoundationbd.com/ and look where the PDF button leads. Open the file once: a missing file goes to the publisher's login page.
2. Write one line `book("id", "নাম", "English name", WRITER, "subject", "books_pdf/…pdf", page = "…")`. For a translation `by = TRANSLATOR`, for a file with a few pages only `sample = true`, for one picture `chart = true`.
3. A short name (it must fit under a cover of 90 dp) and the number of pages when they are known.
4. A real cover: assets/books/<id>.jpg, 360 wide, and `cover = true`. Without it a cover is drawn in the colours of the subject.
5. Run BookListTest.

Only the publisher's own addresses are used. Copies from Google Drive or from other people are not used before the publisher's written yes.

## No file on the publisher's site (looked at on 2027-01-02)
Page = the last part of https://library.hadeethfoundationbd.com/read-online/<page>

| Book | Writer | Subject | Page |
|---|---|---|---|
| Philosophy of Life in Islam (the link is there, the file is gone) | মুহাম্মাদ আসাদুল্লাহ আল-গালিব | heart | philosophy-of-life |
| প্রাথমিক বাংলা শিক্ষা (২য় ভাগ) | মুহাম্মাদ আসাদুল্লাহ আল-গালিব | school | pratohmik_bangla_shikkha_2nd_vag |
| শিক্ষা ব্যবস্থা : প্রস্তাবনা সমূহ | মুহাম্মাদ আসাদুল্লাহ আল-গালিব | school | educate |
| ভারতবর্ষে জিহাদ আন্দোলন | মুহাম্মাদ আসাদুল্লাহ আল-গালিব | call | varotbarso |
| ধৈর্য : গুরুত্ব ও তাৎপর্য | ড. মুহাম্মাদ কাবীরুল ইসলাম | heart | dhorjo |
| মাওলানা ছানাউল্লাহ অমৃতসরী | ড. নূরুল ইসলাম | life | sanaholla |
| সৃষ্টির সন্ধানে | রফীক আহমাদ | aqida | sister-sandana |
| কুরআন মাজীদ (২৯তম পারা) | গবেষণা বিভাগ | quran | quran_majid_29_para |
| হাদীছ সংকলন (১) | গবেষণা বিভাগ | hadith | hadis_sonkolon |
| মৃত্যুকে স্মরণ করুন! | গবেষণা বিভাগ | heart | soron-korun |
| মাসনূন দোআ ও যিকর | গবেষণা বিভাগ | doa | masnun-doha-o-zikr |
| সহজ আরবী ক্বায়েদা | গবেষণা বিভাগ | school | sohoj_arbi_kayda |

Hadeeth Foundation Education Board (school), 15: শিশুর বাংলা; দ্বীনিয়াত শিক্ষা ৪; সহজ আরবী ১, ২; সহজ ইংরেজী ১, ২; সহজ গণিত ১, ২; সহজ বাংলা ১, ৩; সহজ গল্প পাঠ; প্রাথমিক বাংলা (২য় শ্রেণী); কুরআন মাজীদ (৩০তম পারা); মুখতাছারুল আক্বীদা; সোনামণিদের মাসনূন দোআ শিক্ষা (the publisher's Google Drive link is dead).

## The publisher gives the first pages only (marked "নমুনা" in the app), 10
তরজমাতুল কুরআন (20 pages), পোষাক ও পর্দা (18), শিশুর আরবী, শিশুর ইংরেজী, শিশুর গণিত, শিশুর দ্বীনিয়াত, দ্বীনিয়াত শিক্ষা ১, ২, ৩ (15 each), সহজ উর্দূ ১ (10).

## Where the app goes another way than the publisher's pages
- ফৎওয়া সংকলন-১ and -২: each page leads to the file of the other volume. In the app every volume opens its own file.
- ইনসানে কামেল, তালাক ও তাহলীল, বায়‘এ মুআজ্জাল, ছবি ও মূর্তি, শবেবরাত, ধর্মনিরপেক্ষতাবাদ, সমাজ বিপ্লবের ধারা: the page of the new edition has an empty button, so the older edition is used.
- পোষাক ও পর্দা: the page points to the old shop, where the file is gone; the same file lies in the library and is used.
