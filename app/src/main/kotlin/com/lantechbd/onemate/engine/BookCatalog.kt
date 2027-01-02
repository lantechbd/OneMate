package com.lantechbd.onemate.engine

/** A writer or a translator; [office] = no person but a department of the publisher, or a group. */
class BookPerson(val key: String, val bn: String, val en: String, val shortBn: String = bn, val shortEn: String = en, val office: Boolean = false)

/** A subject: it has a shelf of its own. [wordBn] stands where there is little room; [sign] and [inks] dress the covers that are drawn. */
class BookSubject(val key: String, val bn: String, val en: String, val wordBn: String, val wordEn: String, val sign: String, val inks: List<Pair<Long, Long>>)

/**
 * v0.1.458: every book of the publisher's library that has a file there, with its subject, its writer and, for a translation, its translator.
 * Each address was opened once on 2 January 2027. Older editions and doubles are left out. A new book = one line here; its subject gives it a drawn
 * cover, and with cover = true the picture assets/books/<id>.jpg is shown. 27 more titles of the library have no file yet: see
 * notes/ONEMATE_BOOKS_WAITING.md (also in the Project under claude/).
 */
internal object BookCatalog {
    private const val LIB = "https://library.hadeethfoundationbd.com/"

    private fun person(key: String, bn: String, en: String, shortBn: String = bn, shortEn: String = en, office: Boolean = false) = BookPerson(key, bn, en, shortBn, shortEn, office)
    private val GHALIB = person("gh", "মুহাম্মাদ আসাদুল্লাহ আল-গালিব", "Muhammad Asadullah Al-Ghalib", "আসাদুল্লাহ আল-গালিব", "Asadullah Al-Ghalib")
    private val MALEK = person("malek", "মুহাম্মাদ আব্দুল মালেক", "Muhammad Abdul Malek")
    private val MUNAJJID = person("munajjid", "মুহাম্মাদ ছালেহ আল-মুনাজ্জিদ", "Muhammad Saleh Al-Munajjid", "ছালেহ আল-মুনাজ্জিদ", "Saleh Al-Munajjid")
    private val KABIR = person("kabir", "ড. মুহাম্মাদ কাবীরুল ইসলাম", "Dr. Muhammad Kabirul Islam", "ড. কাবীরুল ইসলাম", "Dr. Kabirul Islam")
    private val NURUL = person("nurul", "ড. নূরুল ইসলাম", "Dr. Nurul Islam")
    private val ALBANI = person("albani", "মুহাম্মাদ নাছিরুদ্দীন আলবানী (রহঃ)", "Muhammad Nasiruddin Al-Albani", "নাছিরুদ্দীন আলবানী", "Nasiruddin Al-Albani")
    private val ZUBAIR = person("zubair", "যুবায়ের আলী যাঈ (রহঃ)", "Zubair Ali Zai", "যুবায়ের আলী যাঈ")
    private val RAHIM = person("rahim", "মুহাম্মাদ আব্দুর রহীম", "Muhammad Abdur Rahim")
    private val AHMAD = person("ahmad", "আহমাদুল্লাহ", "Ahmadullah")
    private val UTHAYMIN = person("uthaymin", "মুহাম্মাদ বিন ছালেহ আল-উছায়মীন (রহঃ)", "Muhammad bin Saleh Al-Uthaymin", "ছালেহ আল-উছায়মীন", "Saleh Al-Uthaymin")
    private val KHALEQ = person("khaleq", "আব্দুর রহমান বিন আব্দুল খালেক", "Abdur Rahman bin Abdul Khaleq", "আব্দুর রহমান আব্দুল খালেক", "Abdur Rahman Abdul Khaleq")
    private val SAQIB = person("saqib", "ড. আহমাদ আব্দুল্লাহ ছাকিব", "Dr. Ahmad Abdullah Saqib", "ড. আব্দুল্লাহ ছাকিব", "Dr. Abdullah Saqib")
    private val ALI = person("ali", "মাওলানা আহমাদ আলী", "Maulana Ahmad Ali")
    private val MNURUL = person("mnurul", "মাওলানা মুহাম্মাদ নূরুল ইসলাম", "Maulana Muhammad Nurul Islam", "মাওলানা নূরুল ইসলাম", "Maulana Nurul Islam")
    private val HABIB = person("habib", "শাহ মুহাম্মাদ হাবীবুর রহমান", "Shah Muhammad Habibur Rahman", "শাহ হাবীবুর রহমান", "Shah Habibur Rahman")
    private val MARUF = person("maruf", "আব্দুল্লাহ আল-মা‘রূফ", "Abdullah Al-Maruf")
    private val BAZ = person("baz", "আব্দুল আযীয বিন আব্দুল্লাহ বিন বায (রহঃ)", "Abdul Aziz bin Abdullah bin Baz", "আব্দুল আযীয বিন বায", "Abdul Aziz bin Baz")
    private val WALIULLAH = person("waliullah", "শাহ অলিউল্লাহ দেহলভী (রহঃ)", "Shah Waliullah Dehlawi", "শাহ অলিউল্লাহ দেহলভী")
    private val KHUMAIS = person("khumais", "ড. মুহাম্মাদ বিন আব্দুর রহমান আল-খুমাইয়িস", "Dr. Muhammad bin Abdur Rahman Al-Khumayyis", "ড. মুহাম্মাদ আল-খুমাইয়িস", "Dr. Muhammad Al-Khumayyis")
    private val UMAR = person("umar", "ড. নাছের বিন সোলায়মান আল-ওমর", "Dr. Nasser bin Sulaiman Al-Omar", "ড. নাছের আল-ওমর", "Dr. Nasser Al-Omar")
    private val HAKAMI = person("hakami", "ড. হাফেয বিন মুহাম্মাদ আল-হাকামী", "Dr. Hafiz bin Muhammad Al-Hakami", "ড. হাফেয আল-হাকামী", "Dr. Hafiz Al-Hakami")
    private val RUHAILI = person("ruhaili", "ড. সুলায়মান আর-রুহাইলী", "Dr. Sulayman Ar-Ruhaili")
    private val GAFFAR = person("gaffar", "মাওলানা আব্দুল গাফফার হাসান", "Maulana Abdul Ghaffar Hasan", "আব্দুল গাফফার হাসান", "Abdul Ghaffar Hasan")
    private val ZAMIR = person("zamir", "মাওলানা আবূ যায়েদ যমীর", "Maulana Abu Zaid Zameer", "আবূ যায়েদ যমীর", "Abu Zaid Zameer")
    private val KHATTAB = person("khattab", "মাহমূদ শীছ খাত্ত্বাব", "Mahmud Shith Khattab")
    private val KAFI = person("kafi", "আব্দুল্লাহেল কাফী আল-কোরায়শী", "Abdullahel Kafi Al-Quraishi", "আব্দুল্লাহেল কাফী", "Abdullahel Kafi")
    private val SAKHAWAT = person("sakhawat", "ড. মুহাম্মাদ সাখাওয়াত হোসাইন", "Dr. Muhammad Sakhawat Hossain", "ড. সাখাওয়াত হোসাইন", "Dr. Sakhawat Hossain")
    private val MIZAN = person("mizan", "মীযানুর রহমান", "Mizanur Rahman")
    private val TANZIL = person("tanzil", "তানযীলুর রহমান", "Tanzilur Rahman")
    private val SOHRAB = person("sohrab", "সোহরাবুদ্দীন আহমাদ", "Sohrabuddin Ahmad")
    private val SHARIFA = person("sharifa", "শরীফা খাতুন", "Sharifa Khatun")
    private val AKHTAR = person("akhtar", "শেখ আখতার হোসাইন", "Sheikh Akhtar Hossain", "আখতার হোসাইন", "Akhtar Hossain")
    private val BOARD = person("board", "হাদীছ ফাউণ্ডেশন শিক্ষা বোর্ড", "Hadeeth Foundation Education Board", "শিক্ষা বোর্ড", "Education Board", office = true)
    private val RESEARCH = person("research", "গবেষণা বিভাগ, হাদীছ ফাউণ্ডেশন", "Hadeeth Foundation Research", "গবেষণা বিভাগ", "Research division", office = true)
    private val ANDOLON = person("movement", "আহলেহাদীছ আন্দোলন বাংলাদেশ", "Ahlehadeeth Andolon Bangladesh", "আহলেহাদীছ আন্দোলন", "Ahlehadeeth Andolon", office = true)
    private val HERA = person("hera", "আল-হেরা শিল্পীগোষ্ঠী", "Al-Hera Shilpigoshthi", office = true)

    /** In the order of the list; with the same number of books the earlier one stands first. */
    val people: List<BookPerson> = listOf(
        GHALIB, MALEK, MUNAJJID, KABIR, NURUL, ALBANI, ZUBAIR, RAHIM, AHMAD, UTHAYMIN, KHALEQ, SAQIB,
        ALI, MNURUL, HABIB, MARUF, BAZ, WALIULLAH, KHUMAIS, UMAR, HAKAMI, RUHAILI, GAFFAR, ZAMIR,
        KHATTAB, KAFI, SAKHAWAT, MIZAN, TANZIL, SOHRAB, SHARIFA, AKHTAR, BOARD, RESEARCH, ANDOLON, HERA,
    )

    val subjects: List<BookSubject> = listOf(
        BookSubject("quran", "কুরআন ও তাফসীর", "Quran and tafseer", "কুরআন", "Quran", "book", listOf(0xFF1F7A3EL to 0xFF0B4420L, 0xFF157A63L to 0xFF0A4438L, 0xFF3B7D2EL to 0xFF1B4512L)),
        BookSubject("hadith", "হাদিস", "Hadith", "হাদিস", "Hadith", "books", listOf(0xFF9A3B3BL to 0xFF5A1A1EL, 0xFFC05A2EL to 0xFF742C10L, 0xFFA5324FL to 0xFF5E1528L)),
        BookSubject("aqida", "আক্বীদা ও তাওহীদ", "Belief and Tawheed", "আক্বীদা", "Belief", "star", listOf(0xFF2F4F9EL to 0xFF172A5EL, 0xFF22638FL to 0xFF0E3553L, 0xFF4A4FA8L to 0xFF252863L)),
        BookSubject("ibadat", "নামাজ, রোজা, যাকাত ও হজ", "Prayer, fasting, zakat and Hajj", "নামাজ ও ইবাদত", "Worship", "mosque", listOf(0xFF157A63L to 0xFF0A4438L, 0xFF2F4F9EL to 0xFF172A5EL, 0xFFB7791FL to 0xFF6E4208L)),
        BookSubject("doa", "দোয়া ও যিকর", "Dua and zikr", "দোয়া", "Dua", "hand", listOf(0xFF1E7F8CL to 0xFF0B454EL, 0xFF2C6FB0L to 0xFF143B63L, 0xFF3E8E6AL to 0xFF1B4C36L)),
        BookSubject("life", "নবী ও মনীষীদের জীবনী", "Lives of the Prophets and scholars", "জীবনী", "Lives", "tale", listOf(0xFF9A3B3BL to 0xFF5A1A1EL, 0xFF7A4B2AL to 0xFF42240FL, 0xFFA3541FL to 0xFF5D2A0AL)),
        BookSubject("heart", "চরিত্র ও আত্মশুদ্ধি", "Character and the heart", "চরিত্র", "Character", "heart", listOf(0xFFA5324FL to 0xFF5E1528L, 0xFF6A4BB8L to 0xFF35236FL, 0xFF1E7F8CL to 0xFF0B454EL)),
        BookSubject("home", "পরিবার ও সমাজ", "Family and society", "পরিবার", "Family", "people", listOf(0xFF2C6FB0L to 0xFF143B63L, 0xFFC05A2EL to 0xFF742C10L, 0xFF3E8E6AL to 0xFF1B4C36L)),
        BookSubject("money", "লেনদেন ও হালাল-হারাম", "Dealings, halal and haram", "লেনদেন", "Dealings", "coin", listOf(0xFFB7791FL to 0xFF6E4208L, 0xFF7A6A1EL to 0xFF423808L, 0xFFA3541FL to 0xFF5D2A0AL)),
        BookSubject("sunnah", "সুন্নাত ও বিদ‘আত", "Sunnah and bidah", "সুন্নাত", "Sunnah", "leaf", listOf(0xFF3B7D2EL to 0xFF1B4512L, 0xFF157A63L to 0xFF0A4438L, 0xFF5E7A1EL to 0xFF303F0AL)),
        BookSubject("fatwa", "ফতোয়া ও প্রশ্নোত্তর", "Fatwa and answers", "ফতোয়া", "Fatwa", "question", listOf(0xFF6A4BB8L to 0xFF35236FL, 0xFF22638FL to 0xFF0E3553L, 0xFF8A3F8FL to 0xFF4A1B4EL)),
        BookSubject("school", "শিশু ও পাঠ্যবই", "Children and textbooks", "শিশু ও পাঠ্যবই", "Textbooks", "letters", listOf(0xFF2C6FB0L to 0xFF143B63L, 0xFFC05A2EL to 0xFF742C10L, 0xFF3E8E6AL to 0xFF1B4C36L)),
        BookSubject("call", "দাওয়াত, আন্দোলন ও ইতিহাস", "Dawah, movement and history", "দাওয়াত ও ইতিহাস", "Dawah, history", "speech", listOf(0xFF4A4E58L to 0xFF1D2027L, 0xFF22638FL to 0xFF0E3553L, 0xFF7A4B2AL to 0xFF42240FL)),
    )

    /** How many drawn covers a person has in a subject, so that books side by side differ in colour. */
    private val used = HashMap<String, Int>()

    private fun book(
        id: String, bn: String, en: String, writer: BookPerson, subject: String, pdf: String, page: String = id, short: String = bn, shortEn: String = en, by: BookPerson? = null,
        pages: Int = 0, cover: Boolean = false, sign: String = "", ink: Pair<Long, Long>? = null, english: Boolean = false, chart: Boolean = false, sample: Boolean = false, under: BookPerson = by ?: writer,
    ): Book {
        val s = subjects.first { it.key == subject }
        val place = under.key + subject
        val n = used[place] ?: 0
        used[place] = n + 1
        val (top, foot) = ink ?: s.inks[n % s.inks.size]
        return Book(id, bn, en, short, shortEn, writer, subject, LIB + pdf, LIB + "read-online/" + page, pages, cover, sign.ifEmpty { s.sign }, top, foot, by, english, chart, sample, under)
    }

    /** All of them, subject after subject. The addresses stand here only, so a changed one is changed in one place. */
    val books: List<Book> = listOf(
        // Quran and tafseer
        book("torjomatul-quran", "তরজমাতুল কুরআন", "Tarjamatul Quran", GHALIB, "quran", "books/Tarjamatul_Quran_1-30_%20para_by_prof_dr_asadullah_al-ghalib_demo.pdf",
            pages = 20, ink = 0xFF1F7A3EL to 0xFF0B4420L, sample = true),
        book("tafseer_30", "তাফসীরুল কুরআন (৩০তম পারা)", "Tafseerul Quran, part 30", GHALIB, "quran", "books_pdf/25.tafseerul_quran_30th%20para_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "tafseerul_quran_30", short = "তাফসীর, ৩০তম পারা", shortEn = "Tafseer, part 30", pages = 570, cover = true),
        book("tafseer_29", "তাফসীরুল কুরআন (২৯তম পারা)", "Tafseerul Quran, part 29", GHALIB, "quran", "books_pdf/tafseerul_quran_29_para_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "tafseerul_quran_29_para", short = "তাফসীর, ২৯তম পারা", shortEn = "Tafseer, part 29", pages = 367, cover = true),
        book("tafseer_26_28", "তাফসীরুল কুরআন (২৬-২৮ পারা)", "Tafseerul Quran, parts 26 to 28", GHALIB, "quran", "books_pdf/tafseerul_quran_26_28_para_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "tafseerul_quran_26_28_para", short = "তাফসীর, ২৬-২৮ পারা", shortEn = "Tafseer, 26 to 28", pages = 529, cover = true),
        book("quran_onudhabon", "কুরআন অনুধাবন", "Understanding the Quran", GHALIB, "quran", "books_pdf/quran_onudhabon_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            shortEn = "Quran understood"),
        book("tajweed_sikkha", "তাজবীদ শিক্ষা", "Learning Tajweed", GHALIB, "quran", "books_pdf/tajweed_sikkha_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            shortEn = "Tajweed", sign = "speech", ink = 0xFF6A4BB8L to 0xFF35236FL),
        // Hadith
        book("hadeeth_shonkolon_for_students", "হাদীছ সংকলন", "Collection of hadith", RESEARCH, "hadith", "books_pdf/68.hadeeth_shonkolon_for_students_by_hadeeth_foundation_bangladesh.pdf",
            shortEn = "Hadith collection", ink = 0xFF9A3B3BL to 0xFF5A1A1EL),
        book("stories_of_hadeeth_compiled", "হাদীছের গল্প", "Stories from the hadith", RESEARCH, "hadith", "books_pdf/44.Stories_of_hadeeth_compiled_by_the_research_cell_of_hfb.pdf",
            shortEn = "Hadith stories", sign = "tale", ink = 0xFFC05A2EL to 0xFF742C10L),
        book("pramanikota", "হাদীছের প্রামাণিকতা", "The authority of hadith", GHALIB, "hadith", "books_pdf/15.hadeeth-er_pramanikota_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "hadeeth-er_pramanikota", shortEn = "Authority of hadith"),
        book("songshoy", "হাদীছ অস্বীকারকারীদের সংশয় নিরসন", "Answers to the doubts of those who deny hadith", SAQIB, "hadith", "books/hadeeth_oshikar_karider_shongshoi_niroshon_by_dr_saqib_4th_p..pdf",
            page = "hadeeth_oshikar_karider_shonghshoi_niroshon", short = "সংশয় নিরসন", shortEn = "Doubts answered", pages = 219),
        book("sotontro_dolil", "হাদীছ শরী‘আতের স্বতন্ত্র দলীল", "Hadith, an independent proof of the Shariah", ALBANI, "hadith", "books_pdf/hadeeth_shariater_sotrontro_dolil_by_muhammad_naasiruddeen_albani_HFB.pdf",
            page = "hadeeth-shariater-sotrontro-dolil", short = "স্বতন্ত্র দলীল", shortEn = "Independent proof", by = MIZAN),
        // Belief and Tawheed
        book("aqeedah_islamiah", "আক্বীদা ইসলামিয়াহ", "The belief of Islam", GHALIB, "aqida", "books_pdf/aqeedah_islamiah_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            shortEn = "Islamic belief"),
        book("allahke_dorshon", "আল্লাহকে দর্শন", "Seeing Allah", GHALIB, "aqida", "books_pdf/allahke_dorshon_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "allah-ke-dorson", pages = 41, cover = true),
        book("tawheed", "তাওহীদের শিক্ষা ও আজকের সমাজ", "The teaching of Tawheed and society today", GHALIB, "aqida", "books_pdf/taweeder_shikkha_o_ajker_samaj_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "taweeder_shikkha_o_ajker_samaj", short = "তাওহীদের শিক্ষা", shortEn = "Tawheed today"),
        book("ferqae_nazia", "ফিরক্বা নাজিয়াহ", "Firqa Najiyah, the saved group", GHALIB, "aqida", "books_pdf/26.ferqae_nazia_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            shortEn = "Firqa Najiyah"),
        book("hayatunnobi", "হায়াতুন্নবী (ছাঃ)", "Hayatun Nabi (sm)", GHALIB, "aqida", "books_pdf/Hayatunnabi_by_prof._dr._md._asadullah_al-ghalib.pdf",
            shortEn = "Hayatun Nabi"),
        book("bibortonbad", "বিবর্তনবাদ", "The theory of evolution", GHALIB, "aqida", "books_pdf/bibortonbad_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            shortEn = "Evolution"),
        book("accident", "এক্সিডেন্ট", "Accident", GHALIB, "aqida", "books_pdf/accident_by_prof._dr._muhammad_asadullah_al-ghalib.pdf"),
        book("char_imam", "চার ইমামের আক্বীদা", "The belief of the four Imams", KHUMAIS, "aqida", "books_pdf/char_imamer_aqeedah_by_muhammad_abdul_malak.pdf",
            page = "char_imamer_aqeedah", shortEn = "The four Imams", by = MALEK),
        book("barabari", "ধর্মে বাড়াবাড়ি", "Excess in religion", GAFFAR, "aqida", "books_pdf/45.deen_me_gulu_by_d._kabirul_islam.pdf",
            page = "deen_me_gulu", by = KABIR),
        book("ek_nojore", "এক নযরে আহলেহাদীছদের আক্বীদা ও আমল", "Belief and practice of the Ahlehadeeth at a glance", ZUBAIR, "aqida", "books_pdf/ak_nojore_ahlehadeethder_aqidah_o_amol_by_dr._nurul_islam.pdf",
            page = "ak_nojore_ahlehadeethder_aqidah_o_amol", short = "আক্বীদা ও আমল", shortEn = "Belief and practice", by = NURUL),
        book("taqlid", "ইসলামে তাক্বলীদের বিধান", "The ruling on Taqlid in Islam", ZUBAIR, "aqida", "books_pdf/islame_taqlider_bidhan_by_zubair_ali_zai.pdf",
            page = "islame_taqlider_bidhan", short = "তাক্বলীদের বিধান", shortEn = "Ruling on Taqlid", by = AHMAD),
        book("aqeedahe_muhammadi", "আক্বীদায়ে মুহাম্মাদী", "Aqeeda-e-Muhammadi", ALI, "aqida", "books_pdf/aqeedahe_muhammadi_by_maolana_ahmad_ali.pdf",
            shortEn = "Aqeeda Muhammadi"),
        // Prayer, fasting, zakat and Hajj
        book("salatur_rasool_sm", "ছালাতুর রাসূল (ছাঃ)", "Salatur Rasool (sm), Bangla", GHALIB, "ibadat", "books_pdf/08.Salatur_Rasool_(sm)_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            shortEn = "Salatur Rasool", pages = 305, cover = true),
        book("salatur_rasool_sm_english", "Salatur Rasool (sm), English", "Salatur Rasool (sm), English", GHALIB, "ibadat", "books_pdf/salatur_rasool_(sm)_english_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            short = "Salatur Rasool (sm)", shortEn = "Salatur Rasool (sm)", pages = 338, cover = true, english = true),
        book("siyam_o_qiyam", "ছিয়াম ও ক্বিয়াম", "Siyam and Qiyam", GHALIB, "ibadat", "books_pdf/siyam_o_qiyam_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            sign = "moon", ink = 0xFF2F4F9EL to 0xFF172A5EL),
        book("zakat_o_sadaka", "যাকাত ও ছাদাক্বা", "Zakat and Sadaqah", GHALIB, "ibadat", "books/Zakat_O_Sadakah_by_prof._dr._md_asadullah_al-ghalib.pdf",
            shortEn = "Zakat, Sadaqah", pages = 113, sign = "coin", ink = 0xFFB7791FL to 0xFF6E4208L),
        book("hajj_omrah", "হজ্জ ও ওমরাহ", "Hajj and Umrah", GHALIB, "ibadat", "books/Hazz_&_Omrah_10th_ed._by_prof._dr._md_asadullah_al-ghalib.pdf",
            pages = 256, sign = "kaaba", ink = 0xFF4A4E58L to 0xFF1D2027L),
        book("kurbani", "মাসায়েলে কুরবানী ও আক্বীক্বা", "Rules of Qurbani and Aqiqah", GHALIB, "ibadat", "books_pdf/masail-i-qurbani_7th_ed._by_prof._dr._muhammad_asadullah_al-ghalib_HFB.pdf",
            page = "kurbani-o-akika", short = "কুরবানী ও আক্বীক্বা", shortEn = "Qurbani, Aqiqah", sign = "leaf", ink = 0xFF3B7D2EL to 0xFF1B4512L),
        book("mumin_din_rat", "মুমিন কিভাবে দিন-রাত অতিবাহিত করবে", "How a believer spends day and night", KABIR, "ibadat", "books_pdf/mumin_kevaba_din_rat_otebaheto_korba_by_dr._kabirul_islam.pdf",
            page = "mumin-kevaba-din-rat-otebaheto-korba", short = "মুমিনের দিন-রাত", shortEn = "Day and night"),
        // Dua and zikr
        book("kitabud_doa", "ছহীহ কিতাবুদ দো‘আ", "Sahih Kitabud Dua", MNURUL, "doa", "books_pdf/50.sahih_kitabud_doa_3rd_ed_by_%20muhammad_nurul_islam.pdf",
            page = "sahih_kitabud_doa_3rd_ed"),
        book("doa_in_salat", "ছালাতের মধ্যে পঠিতব্য দো‘আ সমূহ", "Duas inside the prayer", RESEARCH, "doa", "books_pdf/doa_in_salat_ahlehadeeth_andolon_bangladesh.jpg",
            short = "ছালাতের মধ্যে", shortEn = "In the prayer", ink = 0xFF1E8E3EL to 0xFF1E8E3EL, chart = true),
        book("dua_after_salat", "ছালাতের পর পঠিতব্য দো‘আ সমূহ", "Duas after the prayer", RESEARCH, "doa", "books_pdf/dua_after_salat_ahlehadeeth_andolon_bangladesh.jpg",
            short = "ছালাতের পর", shortEn = "After the prayer", ink = 0xFF2F6FDBL to 0xFF2F6FDBL, chart = true),
        book("doinondin_pothitobbo_dua", "দৈনন্দিন পঠিতব্য দো‘আ সমূহ", "Duas of every day", RESEARCH, "doa", "books_pdf/doinondin_pothitobbo_dua_ahlehadeeth_andolon_bangladesh.jpg",
            short = "দৈনন্দিন", shortEn = "Every day", ink = 0xFF7C4DDBL to 0xFF7C4DDBL, chart = true),
        // Lives of the Prophets and scholars
        book("nobider_1", "নবীদের কাহিনী-১", "Stories of the Prophets 1", GHALIB, "life", "books_pdf/23.Nobider_kahini_part-1_by_dr._md._asadullah_al-ghalib.pdf",
            page = "nobider_kahini_part-1", shortEn = "The Prophets 1", pages = 288, cover = true),
        book("nobider_2", "নবীদের কাহিনী-২", "Stories of the Prophets 2", GHALIB, "life", "books_pdf/24.Nobider_kahini_part-2_by_dr._md._asadullah_al-ghalib.pdf",
            page = "nobider_kahini_part-2", shortEn = "The Prophets 2", pages = 224, cover = true),
        book("seeratur_rasool", "সীরাতুর রাসূল (ছাঃ)", "Seeratur Rasool (sm)", GHALIB, "life", "books_pdf/59.seeratur_Rasool%20_SM_by_prof_dr._muhammad_asadullah_al_ghalib.pdf",
            shortEn = "Seeratur Rasool", pages = 857),
        book("ihsan_ilahi", "ইহসান ইলাহী যহীর", "Ihsan Ilahi Zaheer", NURUL, "life", "books_pdf/53.Ihsan%20Ilahi%20Jaheer%20final%20most.pdf",
            page = "ihsan-ilahi-jaheer"),
        book("maulana_ahmad_ali", "সাহিত্যিক মাওলানা আহমাদ আলী", "The writer Maulana Ahmad Ali", AKHTAR, "life", "books_pdf/shahittik_maulana_ahmad_ali.pdf",
            page = "shahittik_maulana_ahmad_ali", short = "আহমাদ আলী", shortEn = "Maulana Ahmad Ali"),
        book("karasmriti", "সাড়ে ১৬ মাসের কারাস্মৃতি", "Sixteen and a half months in prison", MNURUL, "life", "books_pdf/56.Share_Sholo_masher_kara_smriti_by_Muhammad_Nurul_islam.%20.pdf",
            page = "share_sholo_masher_kara_smriti", short = "কারাস্মৃতি", shortEn = "Months in prison"),
        // Character and the heart
        book("hingsha", "হিংসা ও অহংকার", "Envy and pride", GHALIB, "heart", "books_pdf/29.hingsha_o_ohonkar_by_prof._dr._md._asadullah_al-ghalib.pdf",
            page = "hingsha_o_ohonkar"),
        book("mal_o_morjada", "মাল ও মর্যাদার লোভ", "Greed for wealth and honour", GHALIB, "heart", "books_pdf/mal_o_morjadar_lov_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "mal_o_morjadar_lov", shortEn = "Wealth and honour"),
        book("mrittuke_soron", "মৃত্যুকে স্মরণ", "Remembering death", GHALIB, "heart", "books_pdf/mrittuke_soron_by_prof._dr._muhammad_asadullah_al-ghalib.pdf"),
        book("insane_kamil", "ইনসানে কামেল", "Insan-e-Kamel, the complete human", GHALIB, "heart", "books_pdf/21.Insane_kamil_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            shortEn = "Insan-e-Kamel"),
        book("mullobodh", "মানবিক মূল্যবোধ", "Human values", GHALIB, "heart", "books_pdf/mullobodher_obokkhoi_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "mullobodher_obokkhoi"),
        book("jibon_dorshon", "জীবন দর্শন", "The philosophy of life", GHALIB, "heart", "books_pdf/28.gebon_dorshon_prof._dr._muhammad_asadullah_al_ghalib.pdf",
            shortEn = "Jibon Dorshon"),
        book("wasiatnama", "অছিয়ত নামা", "Wasiyat Nama, the testament of Shah Waliullah", WALIULLAH, "heart", "books_pdf/wasiatnama_by_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            shortEn = "Wasiyat Nama", by = GHALIB),
        book("ikhlas", "ইখলাছ", "Ikhlas, sincerity", MUNAJJID, "heart", "books_pdf/ikhlas_by_muhammad_saleh_al-munajjid.pdf",
            shortEn = "Ikhlas", by = MALEK),
        book("attosomalochona", "আত্মসমালোচনা", "Calling oneself to account", MUNAJJID, "heart", "books_pdf/attosomalochona_by_muhammad_saleh_al-munajjid.pdf",
            shortEn = "Self-criticism", by = MALEK),
        book("allahor_upor_vorsha", "আল্লাহর উপর ভরসা", "Trust in Allah", MUNAJJID, "heart", "books_pdf/64.allahor_upor_vorsha_by_muhammad_saleh_al-munajjid.pdf",
            by = MALEK),
        book("munafiqi", "মুনাফিকী", "Hypocrisy", MUNAJJID, "heart", "books_pdf/57.munafiqi_by_Muhammad_Saleh_Al_-Munajjid.pdf",
            by = MALEK),
        book("netritter_moh", "নেতৃত্বের মোহ", "The love of leadership", MUNAJJID, "heart", "books_pdf/58.netritter_moh_by_Muhammad_Saleh_Al_-Munajjid.pdf",
            shortEn = "Love of leadership", by = MALEK),
        book("probitti", "প্রবৃত্তির অনুসরণ", "Following one's desires", MUNAJJID, "heart", "books_pdf/61.probittir_onushoron_by_muhammad_saleh_al-munajjid.pdf.pdf",
            page = "probittir_onushoron", shortEn = "Following desires", by = MALEK),
        book("vul_shongshodhon", "ভুল সংশোধনে নববী পদ্ধতি", "The Prophet's way of correcting mistakes", MUNAJJID, "heart", "books_pdf/66.vul_shongshodhone_nobobi_poddhoti_by_muhammad_saleh_al-munajjid.pdf",
            page = "vul_shongshodhone_nobobi_poddhoti", short = "ভুল সংশোধন", shortEn = "Correcting mistakes", by = MALEK),
        book("tasfiyah", "তাছফিয়াহ ও তারবিয়াহ : মুসলিম জীবনে এর প্রয়োজনীয়তা", "Tasfiyah and Tarbiyah: the need of them in a Muslim's life", ALBANI, "heart", "books_pdf/tasfiyia_o_tarbiya_by_muhammad_nasiruddeen_albani_HFB.pdf",
            page = "tasfiyia_o_tarbiya", short = "তাছফিয়াহ ও তারবিয়াহ", shortEn = "Tasfiyah, Tarbiyah", by = MALEK),
        book("moddhopontha", "মধ্যপন্থা : গুরুত্ব ও প্রয়োজনীয়তা", "The middle way: its importance and need", KABIR, "heart", "books_pdf/46.madhaypantha_by_d._kabirul_islam.pdf",
            page = "madhaypantha", short = "মধ্যপন্থা", shortEn = "The middle way"),
        book("tarunno", "তারুণ্যের আত্মপাঠ ও সমাজচিন্তা", "Youth: reading oneself, thinking of society", SAQIB, "heart", "books_pdf/tarunner_attopath_by_dr._ahmad_abdullah_saqib.pdf",
            page = "tarunnor-attopath", short = "তারুণ্যের আত্মপাঠ", shortEn = "Self-study of youth"),
        book("olpe_tusti", "অল্পে তুষ্টি : জীবনের প্রশান্তি", "Contentment: the peace of life", MARUF, "heart", "books_pdf/olpe%20tusti_by_abdullah_al_maruf.pdf",
            page = "olpe_tusti_jiboner_proshanti", short = "অল্পে তুষ্টি", shortEn = "Contentment"),
        book("golper_gyan", "গল্পের মাধ্যমে জ্ঞান", "Knowledge through stories", RESEARCH, "heart", "books_pdf/48.Golper_maddhome_gan_by_hadeeth_foundation_bangladesh.pdf",
            page = "golper_maddhome_gan", shortEn = "Wisdom in stories"),
        book("sofor_suchi", "জীবনের সফরসূচী", "The journey of life", RESEARCH, "heart", "books_pdf/safarsuchi_ahlehadeeth_andolon_bangladesh.jpg",
            page = "safarsuchi_ahlehadeeth_andolon_bangladesh", shortEn = "Journey of life", ink = 0xFF7A4FA3L to 0xFF7A4FA3L, chart = true),
        // Family and society
        book("poshak_o_porda", "পোষাক ও পর্দা", "Dress and hijab", GHALIB, "home", "books/Poshak_O_Porda_by_prof._dr._md_asadullah_al-ghalib_demo.pdf",
            pages = 18, sample = true),
        book("talak", "তালাক ও তাহলীল", "Talaq and Tahlil", GHALIB, "home", "books_pdf/talak_o_tahlil_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "talak_o_tahlil"),
        book("shikkhok", "শিক্ষক-শিক্ষার্থী ও অভিভাবকের কর্তব্য", "Duties of teachers, students and guardians", GHALIB, "home", "books_pdf/shikkhok_sikkarti_o_obivaboker_kortobbo_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "shikkhok-sikkarti-o-obivaboker-kortobbo", short = "শিক্ষক ও অভিভাবক", shortEn = "Teachers, guardians"),
        book("basgriho", "মুমিনের বাসগৃহ কেমন হবে?", "What a believer's home is like", KABIR, "home", "books_pdf/muminer_basgro_kemon_habe_by_dr._kabirul_islam.pdf",
            page = "muminer-basgro-kamon-hobe", short = "মুমিনের বাসগৃহ", shortEn = "A believer's home"),
        book("protibeshi", "ইসলামে প্রতিবেশীর অধিকার", "The rights of neighbours in Islam", KABIR, "home", "books_pdf/islame_protibeshir_odhikar_by_dr._kabirul_islam.pdf",
            page = "islame_protibeshir_odhikar", short = "প্রতিবেশীর অধিকার", shortEn = "Rights of neighbours"),
        book("poribar", "ইসলামী পরিবার গঠনের উপায়", "How to build an Islamic family", KABIR, "home", "books_pdf/islami_poribar_gothoner%20upai_by_dr._kabirul_islam.pdf",
            page = "islami_poribar_gothoner_upai", short = "পরিবার গঠনের উপায়", shortEn = "An Islamic family"),
        book("attiyota", "আত্মীয়তার সম্পর্ক", "The ties of kinship", KABIR, "home", "books_pdf/attiotar_shomporko_by_dr._kabirul_islam.pdf",
            page = "attiotar_shomporko", shortEn = "Ties of kinship"),
        book("pita_mata", "পিতা-মাতার প্রতি সন্তানের দায়িত্ব ও কর্তব্য", "The duties of children to their parents", RAHIM, "home", "books_pdf/pita-matar_proti_shontaner_daitto_o_kortobbo_by_abdur_rahim.pdf",
            page = "pita-matar_proti_shontaner_daitto_o_kortobbo", short = "সন্তানের কর্তব্য", shortEn = "Duties to parents"),
        book("jubok", "যুবকদের কিছু সমস্যা", "Some problems of young people", UTHAYMIN, "home", "books_pdf/juboshomajer_kotipoi_shomosha_by_muhammad_bin_saleh_al-uchaymin.pdf",
            page = "juboshomajer_kotipoi_shomosha", shortEn = "Problems of youth", by = AHMAD),
        book("odhopoton", "যুবসমাজের অধঃপতন : কারণ ও প্রতিকার", "The decline of youth: causes and cure", RUHAILI, "home", "books_pdf/juboshomajer_odhopoton_by_sulaiman-ar-ruhaili_bangla.pdf",
            page = "jubosomajer_adhopoton_karon-o-patekar", short = "যুবসমাজের অধঃপতন", shortEn = "Decline of youth"),
        // Dealings, halal and haram
        book("muajjal", "বায়‘এ মুআজ্জাল", "Bay Muajjal, selling on credit", GHALIB, "money", "books_pdf/bai_a_moazzal_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "bai_a_moazzal", shortEn = "Bay Muajjal"),
        book("chobi_o_murti", "ছবি ও মূর্তি", "Pictures and statues", GHALIB, "money", "books_pdf/22.sobi_o_murti_2nd_ed._by_prof._dr._muhammad_asadullah_al_ghalib.pdf",
            page = "sobi_o_murti"),
        book("halka_haram", "যে সকল হারামকে মানুষ হালকা মনে করে", "Forbidden things that people take lightly", MUNAJJID, "money", "books_pdf/49.je_shokol_haram_ke_manush_halka_mone_kore_by_sheikh_saleh_munazzid.pdf",
            page = "je_shokol_haram_ke_manush_halka_mone_kore", short = "হালকা মনে করা হারাম", shortEn = "Taken lightly", by = MALEK),
        book("munafakhori", "ইসলামের দৃষ্টিতে মুনাফাখোরী, মজুদদারী ও পণ্যে ভেজাল", "Profiteering, hoarding and adulteration as Islam sees them", NURUL, "money", "books_pdf/Islamer_dristite_munafakhory_mojuddary_o_ponno_vagal_by_dr._nurul_islam.pdf",
            page = "islamer_dristite_munafakhory_mojuddary_o_ponno_vagal", short = "মুনাফাখোরী ও ভেজাল", shortEn = "Profiteering"),
        book("sud", "সূদ", "Sud, interest (Bangla)", HABIB, "money", "books_pdf/35.sud_by_muhammad_habibur_rahman.pdf",
            shortEn = "Sud"),
        book("interest", "Interest", "Interest", HABIB, "money", "books_pdf/41.Interest_by_Shah_muhammad_habibur_rahman.pdf",
            english = true),
        book("rin", "ইসলামী শরী‘আতে ঋণের বিধান", "The rules of debt in the Shariah", MARUF, "money", "books_pdf/islame_shariater_riner_bidhan_by%20abdullah_maruf.pdf",
            page = "islame-shariate-riner-bidhan", short = "ঋণের বিধান", shortEn = "Rules of debt"),
        book("dhon_shompod", "ধন-সম্পদ : প্রয়োজনীয়তা ও অপব্যবহারের পরিণতি", "Wealth: the need of it and the end of its misuse", SAKHAWAT, "money", "books_pdf/dhon_shompod_proyojoniota_o_opobaboharar_porinoti_by_dr._muhammad_sakhawat_hosain.pdf",
            page = "dhon_shompod_proyojoniota_o_opobaboharar_porinoti", short = "ধন-সম্পদ", shortEn = "Wealth"),
        // Sunnah and bidah
        book("bidaat_shabdhan", "বিদ‘আত হ’তে সাবধান", "Beware of bidah", BAZ, "sunnah", "books_pdf/bidaat_hote_shabdhan_by_abdul_aziz_bin_abdullah_bin_baz%20.pdf",
            page = "bidaat_hote_shabdhan", by = GHALIB),
        book("shobebarat", "শবেবরাত", "Shab-e-Barat", GHALIB, "sunnah", "books_pdf/06_shobebarat_by_prof._dr._muhammad_asadullah_al_ghalib.pdf"),
        book("milad", "মীলাদ প্রসঙ্গ", "About Milad", GHALIB, "sunnah", "books_pdf/05_milad_prosongo_by_prof._dr._muhammad_asadullah_al_ghalib.pdf",
            page = "hmilad_prosongo"),
        book("ashura", "আশূরায়ে মুহাররম ও আমাদের করণীয়", "Ashura of Muharram and what we should do", GHALIB, "sunnah", "books_pdf/16.Ashura-i-muharram_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "ashura-i-muharram", short = "আশূরায়ে মুহাররম", shortEn = "Ashura of Muharram"),
        book("bidat_onishto", "বিদ‘আত ও তার অনিষ্টকারিতা", "Bidah and its harm", UTHAYMIN, "sunnah", "books_pdf/bidat_o_tar_anistokari_by_sheikh_osaimeen_HFB.pdf",
            page = "bidat_anistokari", short = "বিদ‘আতের অনিষ্ট", by = RAHIM),
        book("kolemakhani", "কোরআন ও কালেমাখানী সমস্যা সমাধান", "Quran-khani and Kalema-khani, the question settled", ALI, "sunnah", "books_pdf/65.quran_o_kolemakhani_by_maolana_ahmad_ali.pdf",
            page = "quran_o_kolemakhani", short = "কালেমাখানী", shortEn = "Quran-khani"),
        book("borshoboron", "বর্ষবরণ", "Welcoming the New Year", SHARIFA, "sunnah", "books_pdf/69.borshoboron_by_sharifa_khatun.pdf",
            shortEn = "New Year"),
        // Fatwa and answers
        book("nine_questions", "নয়টি প্রশ্নের উত্তর", "Answers to nine questions", ALBANI, "fatwa", "books_pdf/31.9th_Quest_2nd_ed_by_prof._dr._muhammad_asadullah_al_ghalib.pdf",
            page = "9th_quest", shortEn = "Nine questions", by = GHALIB, pages = 33, cover = true),
        book("fatwa_1", "ফৎওয়া সংকলন-১", "Collection of fatwas 1", RESEARCH, "fatwa", "books_pdf/fatwa_shonkolon_1_19_year_by_hadeeth_foundation_bangladesh.pdf",
            page = "fatwa_shonkolon_1", shortEn = "Fatwas 1"),
        book("fatwa_2", "ফৎওয়া সংকলন-২", "Collection of fatwas 2", RESEARCH, "fatwa", "books_pdf/fatwa_sonkolon_2_%20by_hadeeth_foundation_bangladesh.pdf",
            page = "fatwa_sonkolon_2", shortEn = "Fatwas 2"),
        // Children and textbooks
        book("qaida_1", "আরবী ক্বায়েদা (১ম ভাগ)", "Arabic Qaida, part 1", GHALIB, "school", "books_pdf/arabic_qaida_1_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "arabic_qaida_1_part", short = "আরবী ক্বায়েদা ১", shortEn = "Arabic Qaida 1"),
        book("qaida_2", "আরবী ক্বায়েদা (২য় ভাগ)", "Arabic Qaida, part 2", GHALIB, "school", "books_pdf/arabi_qaida_2_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "arabi_qaida_2_part", short = "আরবী ক্বায়েদা ২", shortEn = "Arabic Qaida 2"),
        book("madrasha_pathyoboi", "মাদ্রাসার পাঠ্যবই সমূহের অন্তরালে", "Behind the textbooks of the madrasa", GHALIB, "school", "books_pdf/madrasar_patto_boi_somuher_ontorale_dr._md._asadullah_al-ghalib.pdf",
            page = "madrashar-pathobai-shomuher-ontorala", short = "মাদ্রাসার পাঠ্যবই", shortEn = "Madrasa textbooks"),
        book("banan_riti", "বাংলা বানান রীতি ও আমাদের প্রস্তাবনা", "Bangla spelling and our proposals", GHALIB, "school", "books_pdf/bangla_banan_riti_by_prof._dr._md._asadullah_al-ghalib.pdf",
            page = "bangla_banan_riti", short = "বাংলা বানান রীতি", shortEn = "Bangla spelling"),
        book("shishur_arbi", "শিশুর আরবী", "Arabic for children", BOARD, "school", "books_pdf/baby_arbi_shikkha.pdf",
            page = "baby_arbi", pages = 15, sample = true),
        book("shishur_ingreji", "শিশুর ইংরেজী", "English for children", BOARD, "school", "books_pdf/baby_english%20book%202nd_shikkha.pdf",
            page = "baby_english", pages = 15, sample = true),
        book("shishur_gonit", "শিশুর গণিত", "Maths for children", BOARD, "school", "books_pdf/baby_math_shikkha.pdf",
            page = "baby_math", pages = 15, sample = true),
        book("shishur_diniyat", "শিশুর দ্বীনিয়াত", "Deeniyat for children", BOARD, "school", "books_pdf/baby_diniyat_shikkha.pdf",
            shortEn = "Kids' Deeniyat", pages = 15, sample = true),
        book("diniyat_1", "দ্বীনিয়াত শিক্ষা (১ম ভাগ)", "Deeniyat, part 1", BOARD, "school", "books_pdf/diniat%20shikkha-1.pdf",
            page = "diniat_shikkha_1", short = "দ্বীনিয়াত শিক্ষা ১", shortEn = "Deeniyat 1", pages = 15, sample = true),
        book("diniyat_2", "দ্বীনিয়াত শিক্ষা (২য় ভাগ)", "Deeniyat, part 2", BOARD, "school", "books_pdf/diniat%20shikkha-2_.pdf",
            page = "diniat_shikkha_2", short = "দ্বীনিয়াত শিক্ষা ২", shortEn = "Deeniyat 2", pages = 15, sample = true),
        book("diniyat_3", "দ্বীনিয়াত শিক্ষা (৩য় ভাগ)", "Deeniyat, part 3", BOARD, "school", "books_pdf/diniat%20shikkha-3.pdf",
            page = "diniat_shikkha_3", short = "দ্বীনিয়াত শিক্ষা ৩", shortEn = "Deeniyat 3", pages = 15, sample = true),
        book("sohoj_urdu", "সহজ উর্দূ (প্রথম ভাগ)", "Easy Urdu, part 1", BOARD, "school", "books_pdf/shohoj_urdu_class_2.pdf",
            page = "shuohoj_urdu", short = "সহজ উর্দূ ১", shortEn = "Easy Urdu 1", pages = 10, sample = true),
        book("sadharon_gyan_1", "সাধারণ জ্ঞান (১ম ভাগ)", "General knowledge, part 1", BOARD, "school", "books_pdf/general_knowledge_1_by_gobasona_bevag_hadeeth_foundation_bangladesh.pdf",
            page = "general_knowledge_1", short = "সাধারণ জ্ঞান ১", shortEn = "Knowledge 1", pages = 29),
        book("sadharon_gyan_2", "সাধারণ জ্ঞান (২য় ভাগ)", "General knowledge, part 2", BOARD, "school", "books_pdf/general_knowledge_2_by_gobasona_bevag_hadeeth_foundation_bangladesh.pdf",
            page = "general_knowledge_2", short = "সাধারণ জ্ঞান ২", shortEn = "Knowledge 2", pages = 33),
        book("sadharon_gyan_3", "সাধারণ জ্ঞান (৩য় ভাগ)", "General knowledge, part 3", BOARD, "school", "books_pdf/general_knowledge_3_by_gobasona_bevag_hadeeth_foundation_bangladesh.pdf",
            page = "general_knowledge_3", short = "সাধারণ জ্ঞান ৩", shortEn = "Knowledge 3", pages = 53),
        book("sadharon_gyan_4", "সাধারণ জ্ঞান (৪র্থ ভাগ)", "General knowledge, part 4", BOARD, "school", "books_pdf/general_knowledge_4_by_gobasona_bevag_hadeeth_foundation_bangladesh.pdf",
            page = "general_knowledge_4", short = "সাধারণ জ্ঞান ৪", shortEn = "Knowledge 4", pages = 57),
        // Dawah, movement and history
        book("khelafot", "ইসলামী খেলাফত ও নেতৃত্ব নির্বাচন", "Islamic Khilafah and the choice of leaders", GHALIB, "call", "books_pdf/islami_khelafot_o_netritto_nirbachon_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "islami_khelafot_o_netritto_nirbachon", short = "খেলাফত ও নেতৃত্ব", shortEn = "Khilafah", pages = 177, cover = true),
        book("andolon_ki_o_keno", "আহলেহাদীছ আন্দোলন কি ও কেন?", "Ahlehadeeth movement, what and why? (Bangla)", GHALIB, "call", "books_pdf/02.ahlehadeeth_andolon_ki_o_kano_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "ahlehadeeth_andolon_ki_o_kano", short = "আন্দোলন কি ও কেন?", shortEn = "What and why?"),
        book("what_and_why", "Ahlehadeeth Movement: What and Why?", "Ahlehadeeth Movement: What and Why?", GHALIB, "call", "books_pdf/40.ahlehadeeth_andolon_what_by_prof._Dr.muhammad_asadullah_Al-ghalib.pdf",
            page = "ahle_hadeeth_movement_what_and_why", short = "What and Why?", shortEn = "What and Why?", by = SOHRAB, english = true, under = GHALIB),
        book("ki_chay", "আহলেহাদীছ আন্দোলন বাংলাদেশ কি চায়, কেন চায় ও কিভাবে চায়?", "What the Ahlehadeeth movement wants, why and how", GHALIB, "call", "books_pdf/ahlehadeeth_andolon_ki_chai_kano_chai_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "ahlehadeeth_andolon_ki_chai_kano_chai", short = "কি চায়, কেন চায়?", shortEn = "What it wants"),
        book("utpotti", "আহলেহাদীছ আন্দোলন : উৎপত্তি ও ক্রমবিকাশ, দক্ষিণ এশিয়ার প্রেক্ষিতসহ", "Ahlehadeeth movement: its origin and development, with South Asia", GHALIB, "call", "books_pdf/01.Ahlehadith_Movement_.Its_Origin_And_Development_With_Special_Reference_To_The_South_Asian_Region_Written_ByProf.Dr.pdf",
            page = "ahlehadith_movement_.its_origin_and_development_with_special_reference_to_the_south_asian_region", short = "উৎপত্তি ও ক্রমবিকাশ", shortEn = "Origin and growth"),
        book("iqamate_din", "ইক্বামতে দ্বীন : পথ ও পদ্ধতি", "Iqamat-e-Deen: the way and the method", GHALIB, "call", "books_pdf/14.iqamate-din-poth-o-podhoti_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "iqamate-din-poth-o-podhoti", short = "ইক্বামতে দ্বীন", shortEn = "Iqamat-e-Deen"),
        book("dawat_o_jihad", "দাওয়াত ও জিহাদ", "Dawah and Jihad", GHALIB, "call", "books_pdf/03.dawat_o_Jihad_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "dawat-o-jihad_new"),
        book("jihad_o_qital", "জিহাদ ও ক্বিতাল", "Jihad and Qital", GHALIB, "call", "books_pdf/27.jihad_o_qital_by%20prof.%20dr.%20muhammad%20asadullah%20al-ghalib.pdf"),
        book("jongibad_protirodh", "জঙ্গীবাদ প্রতিরোধে কিছু পরামর্শ এবং চরমপন্থীদের বিশ্বাসগত বিভ্রান্তির জবাব", "Advice against militancy and an answer to the errors of the extremists", GHALIB, "call", "books_pdf/choromponthider_bissasgoto_bibvrantir_jobab_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "choromponthider_bissasgoto_bibvrantir_jobab", short = "জঙ্গীবাদ প্রতিরোধ", shortEn = "Against militancy"),
        book("samaj_biplob", "সমাজ বিপ্লবের ধারা", "The course of a change in society", GHALIB, "call", "books_pdf/17_Shomaj%20Biplob%20last%20final%2016..02.2016%204th%20ed.%20finffffal.pdf",
            page = "shomaj-biplober-dhara", shortEn = "Change in society"),
        book("samaj_poriborton", "সমাজ পরিবর্তনের স্থায়ী কর্মসূচী", "A lasting programme for changing society", GHALIB, "call", "books_pdf/samaj_poribortoner_sthayee_karmashuchi_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "samaj_poribortoner_sthayee_karmashuchi", short = "সমাজ পরিবর্তন", shortEn = "Changing society"),
        book("naitik_vitti", "নৈতিক ভিত্তি ও প্রস্তাবনা", "The moral basis and proposals", GHALIB, "call", "books_pdf/19.naitik%20vitti%20_2nd%20ed.%203rd%20print%204.12.2016_ok_.pdf",
            page = "naitik-vitt-o-prostabona", short = "নৈতিক ভিত্তি", shortEn = "The moral basis"),
        book("udatto_ahban", "উদাত্ত আহবান", "An open call", GHALIB, "call", "books_pdf/12.Udatto_Ahban_By_Dr.AsadullahAl-ghalib_ok.pdf",
            page = "udatto-ahban"),
        book("amar_bil_maruf", "আমর বিল মা‘রূফ ও নাহি ‘আনিল মুনকার", "Enjoining good and forbidding evil", GHALIB, "call", "books_pdf/amor_bil_maroof_by_prof._dr._asadullah_al-ghalib.pdf",
            page = "amor", short = "আমর বিল মা‘রূফ", shortEn = "Enjoining good"),
        book("tinti_motobad", "তিনটি মতবাদ", "Three doctrines", GHALIB, "call", "books_pdf/18.tinti_motobad_by_prof._dr._muhammad_asadullah_al-ghalib_HFB.pdf"),
        book("dhormoniropekkhota", "ধর্মনিরপেক্ষতাবাদ", "Secularism", GHALIB, "call", "books_pdf/20.%20dhrmo_neropecotabad_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "dhormo_niropekkhotabad"),
        book("digdorshon_1", "দিগদর্শন-১", "Digdorshon 1, editorials", GHALIB, "call", "books_pdf/55.Dikdorshon_1_%5BCompilation_of_Editorials%5D_by_Professor_%20Dr.%20_Muhammad_%20Asadullah_Al-Ghalib.pdf",
            page = "dikdorshon_1", shortEn = "Digdorshon 1"),
        book("digdorshon_2", "দিগদর্শন-২", "Digdorshon 2, editorials", GHALIB, "call", "books_pdf/60.Digdorshon_2_by_prof._dr._muhammad_asadullah_al_ghalib.pdf",
            shortEn = "Digdorshon 2"),
        book("salafi_dawat", "সালাফী দাওয়াতের মূলনীতি", "The principles of the Salafi dawah", KHALEQ, "call", "books_pdf/63.salafi_dawat_er_mulniti_by_abdur_rahman_abdul_khaleq.pdf",
            page = "salafi_dawat_er_mulniti", short = "সালাফী দাওয়াত", shortEn = "Salafi dawah", by = GHALIB),
        book("arab_bisho", "আরব বিশ্বে ইস্রাঈলের আগ্রাসী নীল নকশা", "Israel's plan of aggression in the Arab world", KHATTAB, "call", "books_pdf/arab_biswey_israiler_agrasi_neel_naksha_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "arab_biswey_israiler_agrasi_neel_naksha", short = "ইস্রাঈলের নীল নকশা", shortEn = "The Arab world", by = GHALIB),
        book("sadeqpuri", "বৃটিশ ভারতের স্বাধীনতা আন্দোলনে ছাদেকপুরী পরিবারের আত্মত্যাগ", "The sacrifice of the Sadeqpur family in the freedom movement of British India", GHALIB, "call", "books/sadeqpur_poribar_short_book.pdf",
            page = "british_varoter_shadhinota_andolone_sadeqpuri_poribarer_attotag", short = "ছাদেকপুরী পরিবার", shortEn = "The Sadeqpur family", pages = 17),
        book("taimur", "আধুনিক আরবী সাহিত্যে তায়মূর পরিবারের অবদান", "The Taymur family in modern Arabic literature", GHALIB, "call", "books_pdf/arbi_shahitte_taimur_poribarer_obodan_by_prof._dr._md._asadullah_al-ghalib.pdf",
            short = "তায়মূর পরিবার", shortEn = "The Taymur family"),
        book("bijoyer_shorup", "ইসলামী আন্দোলনে বিজয়ের স্বরূপ", "What victory means in the Islamic movement", UMAR, "call", "books_pdf/34.islami_andolone_bijoyer_shorup_by_prof._dr._muhammad_asadullah_al-ghalib.pdf",
            page = "islami_andolone_bijoyer_shorup", short = "বিজয়ের স্বরূপ", shortEn = "What victory means", by = MALEK),
        book("jamat_procheshta", "শরী‘আতের আলোকে জামা‘আতবদ্ধ প্রচেষ্টা", "Working together in the light of the Shariah", KHALEQ, "call", "books_pdf/shariater_aloke_jamatboddho_prochesta_by_muhammad_abdul_malak.pdf",
            page = "shariater_aloke_jamatboddho_prochesta", short = "জামা‘আতবদ্ধ প্রচেষ্টা", shortEn = "Working together", by = MALEK),
        book("jamat_jibon", "জামা‘আতবদ্ধ জীবন যাপনের অপরিহার্যতা", "Why one must live in a community", HAKAMI, "call", "books_pdf/67.jamatboddho_jibon_japon_dr.%20hafej_bin_muhammad_al-hakami.pdf",
            page = "jamatboddho_jibon_japon", short = "জামা‘আতবদ্ধ জীবন", shortEn = "Living together", by = RAHIM),
        book("emarat", "শারঈ ইমারত", "Shar'i Imarat", NURUL, "call", "books_pdf/62.sar-e-emarat_by_nurul_islam.pdf.pdf",
            page = "sar-e-emarat"),
        book("boishishto_nam", "আহলেহাদীছ একটি বৈশিষ্ট্যগত নাম", "Ahlehadeeth, a name of quality", ZUBAIR, "call", "books_pdf/54.ahlehadeeth_ekti_%20boishishtogoto_nam_by_Zubair_Ali_Zai.pdf",
            page = "ahlehadeeth_ekti_boishishtogoto_nam", short = "একটি বৈশিষ্ট্যগত নাম", shortEn = "A name of quality", by = AHMAD),
        book("potrer_jowab", "একটি পত্রের জওয়াব", "The answer to a letter", KAFI, "call", "books_pdf/akti_potrer_Jowab_by_abdullah_al-kafi_al-quraishi.pdf",
            page = "akti_potrer_jowab", shortEn = "Answer to a letter"),
        book("opobad", "আহলেহাদীছ জামা‘আতের বিরুদ্ধে কতিপয় মিথ্যা অপবাদ পর্যালোচনা", "A look at some false charges against the Ahlehadeeth", ZAMIR, "call", "books_pdf/Ahlehadeeth_Jamater%20Biruddhe_Kotipoi%20Mittha_Opobad%20Porjalochona_by_Maolana_Abu_Zaid_Zameer_HFB.pdf",
            page = "ahlehadeeth_jamater-biruddhe_kotipoi_mittha_opobad_porjalochona", short = "অপবাদ পর্যালোচনা", shortEn = "False charges", by = TANZIL),
        book("jongibad_bhumika", "জঙ্গীবাদ ও সন্ত্রাসবাদের বিরুদ্ধে ‘আহলেহাদীছ আন্দোলন বাংলাদেশ’-এর ভূমিকা", "The stand of Ahlehadeeth Andolon Bangladesh against militancy and terrorism", ANDOLON, "call", "books_pdf/jongibad_o_sontrashbader_biruddhe_ahlehadeeth_andoloner_vumika.pdf",
            page = "jongibad_o_sontrashbader_biruddhe_ahlehadeeth_andoloner_vumika", short = "জঙ্গীবাদের বিরুদ্ধে", shortEn = "Against terrorism"),
        book("jagoroni", "জাগরণী", "Jagoroni", HERA, "call", "books_pdf/jagoroni_al-hera_by_hadeeth_foundation_bangladesh.pdf",
            page = "jagrani", pages = 97),
    )
}
