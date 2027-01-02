package com.lantechbd.onemate.engine

/**
 * v0.1.452: a surah. v0.1.455: the Bangla names follow the rules of tajweed and makhraj (see SignsPage): a heavy letter at the beginning has
 * no long sign (rahman, qadr), q T D have the sign of the heavy letters, th is chha, ain has its mark, and the end is said as at a stop.
 */
class Surah(val number: Int, val en: String, val bn: String, val arabic: String, val ayahs: Int, val meccan: Boolean)

/** v0.1.452: where a para (juz) begins, as in the prints used in Bangladesh (named by its first words). */
class Para(val number: Int, val en: String, val bn: String, val surah: Int, val ayah: Int)

object QuranInfo {
    const val AYAHS = 6236

    /** Written over every surah but the first (where it is ayah 1) and the ninth. */
    const val BISMILLAH = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

    val surahs: List<Surah> by lazy { listOf(
        Surah(1, "Al-Fatihah", "আল-ফাতিহাহ", "الفاتحة", 7, true),
        Surah(2, "Al-Baqarah", "আল-বাক্বারাহ", "البقرة", 286, false),
        Surah(3, "Ali 'Imran", "আলি ‘ইমরান", "آل عمران", 200, false),
        Surah(4, "An-Nisa", "আন-নিসা", "النساء", 176, false),
        Surah(5, "Al-Ma'idah", "আল-মাইদাহ", "المائدة", 120, false),
        Surah(6, "Al-An'am", "আল-আন‘আম", "الأنعام", 165, true),
        Surah(7, "Al-A'raf", "আল-আ‘রাফ", "الأعراف", 206, true),
        Surah(8, "Al-Anfal", "আল-আনফাল", "الأنفال", 75, false),
        Surah(9, "At-Tawbah", "আত-তাওবাহ", "التوبة", 129, false),
        Surah(10, "Yunus", "ইউনুস", "يونس", 109, true),
        Surah(11, "Hud", "হূদ", "هود", 123, true),
        Surah(12, "Yusuf", "ইউসুফ", "يوسف", 111, true),
        Surah(13, "Ar-Ra'd", "আর-রা‘দ", "الرعد", 43, false),
        Surah(14, "Ibrahim", "ইবরাহীম", "ابراهيم", 52, true),
        Surah(15, "Al-Hijr", "আল-হিজর", "الحجر", 99, true),
        Surah(16, "An-Nahl", "আন-নাহল", "النحل", 128, true),
        Surah(17, "Al-Isra", "আল-ইসরা", "الإسراء", 111, true),
        Surah(18, "Al-Kahf", "আল-কাহফ", "الكهف", 110, true),
        Surah(19, "Maryam", "মারইয়াম", "مريم", 98, true),
        Surah(20, "Taha", "ত্বা-হা", "طه", 135, true),
        Surah(21, "Al-Anbya", "আল-আম্বিয়া", "الأنبياء", 112, true),
        Surah(22, "Al-Hajj", "আল-হাজ্জ", "الحج", 78, false),
        Surah(23, "Al-Mu'minun", "আল-মু’মিনূন", "المؤمنون", 118, true),
        Surah(24, "An-Nur", "আন-নূর", "النور", 64, false),
        Surah(25, "Al-Furqan", "আল-ফুরক্বান", "الفرقان", 77, true),
        Surah(26, "Ash-Shu'ara", "আশ-শু‘আরা", "الشعراء", 227, true),
        Surah(27, "An-Naml", "আন-নামল", "النمل", 93, true),
        Surah(28, "Al-Qasas", "আল-ক্বসাস", "القصص", 88, true),
        Surah(29, "Al-'Ankabut", "আল-‘আনকাবূত", "العنكبوت", 69, true),
        Surah(30, "Ar-Rum", "আর-রূম", "الروم", 60, true),
        Surah(31, "Luqman", "লুক্বমান", "لقمان", 34, true),
        Surah(32, "As-Sajdah", "আস-সাজদাহ", "السجدة", 30, true),
        Surah(33, "Al-Ahzab", "আল-আহযাব", "الأحزاب", 73, false),
        Surah(34, "Saba", "সাবা", "سبإ", 54, true),
        Surah(35, "Fatir", "ফাত্বির", "فاطر", 45, true),
        Surah(36, "Ya-Sin", "ইয়াসীন", "يس", 83, true),
        Surah(37, "As-Saffat", "আস-সাফফাত", "الصافات", 182, true),
        Surah(38, "Sad", "সাদ", "ص", 88, true),
        Surah(39, "Az-Zumar", "আয-যুমার", "الزمر", 75, true),
        Surah(40, "Ghafir", "গাফির", "غافر", 85, true),
        Surah(41, "Fussilat", "ফুসসিলাত", "فصلت", 54, true),
        Surah(42, "Ash-Shuraa", "আশ-শূরা", "الشورى", 53, true),
        Surah(43, "Az-Zukhruf", "আয-যুখরুফ", "الزخرف", 89, true),
        Surah(44, "Ad-Dukhan", "আদ-দুখান", "الدخان", 59, true),
        Surah(45, "Al-Jathiyah", "আল-জাছিয়াহ", "الجاثية", 37, true),
        Surah(46, "Al-Ahqaf", "আল-আহক্বাফ", "الأحقاف", 35, true),
        Surah(47, "Muhammad", "মুহাম্মাদ", "محمد", 38, false),
        Surah(48, "Al-Fath", "আল-ফাতহ", "الفتح", 29, false),
        Surah(49, "Al-Hujurat", "আল-হুজুরাত", "الحجرات", 18, false),
        Surah(50, "Qaf", "ক্বাফ", "ق", 45, true),
        Surah(51, "Adh-Dhariyat", "আয-যারিয়াত", "الذاريات", 60, true),
        Surah(52, "At-Tur", "আত-ত্বূর", "الطور", 49, true),
        Surah(53, "An-Najm", "আন-নাজম", "النجم", 62, true),
        Surah(54, "Al-Qamar", "আল-ক্বমার", "القمر", 55, true),
        Surah(55, "Ar-Rahman", "আর-রহমান", "الرحمن", 78, false),
        Surah(56, "Al-Waqi'ah", "আল-ওয়াক্বি‘আহ", "الواقعة", 96, true),
        Surah(57, "Al-Hadid", "আল-হাদীদ", "الحديد", 29, false),
        Surah(58, "Al-Mujadila", "আল-মুজাদালাহ", "المجادلة", 22, false),
        Surah(59, "Al-Hashr", "আল-হাশর", "الحشر", 24, false),
        Surah(60, "Al-Mumtahanah", "আল-মুমতাহিনাহ", "الممتحنة", 13, false),
        Surah(61, "As-Saf", "আস-সফ", "الصف", 14, false),
        Surah(62, "Al-Jumu'ah", "আল-জুমু‘আহ", "الجمعة", 11, false),
        Surah(63, "Al-Munafiqun", "আল-মুনাফিক্বূন", "المنافقون", 11, false),
        Surah(64, "At-Taghabun", "আত-তাগাবুন", "التغابن", 18, false),
        Surah(65, "At-Talaq", "আত-ত্বলাক্ব", "الطلاق", 12, false),
        Surah(66, "At-Tahrim", "আত-তাহরীম", "التحريم", 12, false),
        Surah(67, "Al-Mulk", "আল-মুলক", "الملك", 30, true),
        Surah(68, "Al-Qalam", "আল-ক্বলাম", "القلم", 52, true),
        Surah(69, "Al-Haqqah", "আল-হাক্ক্বাহ", "الحاقة", 52, true),
        Surah(70, "Al-Ma'arij", "আল-মা‘আরিজ", "المعارج", 44, true),
        Surah(71, "Nuh", "নূহ", "نوح", 28, true),
        Surah(72, "Al-Jinn", "আল-জিন", "الجن", 28, true),
        Surah(73, "Al-Muzzammil", "আল-মুযযাম্মিল", "المزمل", 20, true),
        Surah(74, "Al-Muddaththir", "আল-মুদ্দাছছির", "المدثر", 56, true),
        Surah(75, "Al-Qiyamah", "আল-ক্বিয়ামাহ", "القيامة", 40, true),
        Surah(76, "Al-Insan", "আল-ইনসান", "الانسان", 31, false),
        Surah(77, "Al-Mursalat", "আল-মুরসালাত", "المرسلات", 50, true),
        Surah(78, "An-Naba", "আন-নাবা", "النبإ", 40, true),
        Surah(79, "An-Nazi'at", "আন-নাযি‘আত", "النازعات", 46, true),
        Surah(80, "'Abasa", "‘আবাসা", "عبس", 42, true),
        Surah(81, "At-Takwir", "আত-তাকওয়ীর", "التكوير", 29, true),
        Surah(82, "Al-Infitar", "আল-ইনফিত্বার", "الإنفطار", 19, true),
        Surah(83, "Al-Mutaffifin", "আল-মুত্বাফফিফীন", "المطففين", 36, true),
        Surah(84, "Al-Inshiqaq", "আল-ইনশিক্বাক্ব", "الإنشقاق", 25, true),
        Surah(85, "Al-Buruj", "আল-বুরূজ", "البروج", 22, true),
        Surah(86, "At-Tariq", "আত-ত্বারিক্ব", "الطارق", 17, true),
        Surah(87, "Al-A'la", "আল-আ‘লা", "الأعلى", 19, true),
        Surah(88, "Al-Ghashiyah", "আল-গাশিয়াহ", "الغاشية", 26, true),
        Surah(89, "Al-Fajr", "আল-ফাজর", "الفجر", 30, true),
        Surah(90, "Al-Balad", "আল-বালাদ", "البلد", 20, true),
        Surah(91, "Ash-Shams", "আশ-শামস", "الشمس", 15, true),
        Surah(92, "Al-Layl", "আল-লাইল", "الليل", 21, true),
        Surah(93, "Ad-Duhaa", "আয-যুহা", "الضحى", 11, true),
        Surah(94, "Ash-Sharh", "আশ-শারহ", "الشرح", 8, true),
        Surah(95, "At-Tin", "আত-তীন", "التين", 8, true),
        Surah(96, "Al-'Alaq", "আল-‘আলাক্ব", "العلق", 19, true),
        Surah(97, "Al-Qadr", "আল-ক্বদর", "القدر", 5, true),
        Surah(98, "Al-Bayyinah", "আল-বাইয়্যিনাহ", "البينة", 8, false),
        Surah(99, "Az-Zalzalah", "আয-যালযালাহ", "الزلزلة", 8, false),
        Surah(100, "Al-'Adiyat", "আল-‘আদিয়াত", "العاديات", 11, true),
        Surah(101, "Al-Qari'ah", "আল-ক্বারি‘আহ", "القارعة", 11, true),
        Surah(102, "At-Takathur", "আত-তাকাছুর", "التكاثر", 8, true),
        Surah(103, "Al-'Asr", "আল-‘আসর", "العصر", 3, true),
        Surah(104, "Al-Humazah", "আল-হুমাযাহ", "الهمزة", 9, true),
        Surah(105, "Al-Fil", "আল-ফীল", "الفيل", 5, true),
        Surah(106, "Quraysh", "ক্বুরাইশ", "قريش", 4, true),
        Surah(107, "Al-Ma'un", "আল-মা‘ঊন", "الماعون", 7, true),
        Surah(108, "Al-Kawthar", "আল-কাওছার", "الكوثر", 3, true),
        Surah(109, "Al-Kafirun", "আল-কাফিরূন", "الكافرون", 6, true),
        Surah(110, "An-Nasr", "আন-নাসর", "النصر", 3, false),
        Surah(111, "Al-Masad", "আল-মাসাদ", "المسد", 5, true),
        Surah(112, "Al-Ikhlas", "আল-ইখলাস", "الإخلاص", 4, true),
        Surah(113, "Al-Falaq", "আল-ফালাক্ব", "الفلق", 5, true),
        Surah(114, "An-Nas", "আন-নাস", "الناس", 6, true),
    ) }

    val paras: List<Para> by lazy { listOf(
        Para(1, "Alif Lam Mim", "আলিফ লাম মীম", 1, 1),
        Para(2, "Sayaqulu", "সায়াক্বূলু", 2, 142),
        Para(3, "Tilkar Rusul", "তিলকার রুসুল", 2, 253),
        Para(4, "Lan Tanalu", "লান তানালূ", 3, 92),
        Para(5, "Wal Muhsanat", "ওয়াল মুহসানাত", 4, 24),
        Para(6, "La Yuhibbullah", "লা ইউহিব্বুল্লাহ", 4, 148),
        Para(7, "Wa Iza Sami'u", "ওয়া ইযা সামি‘ঊ", 5, 83),
        Para(8, "Wa Law Annana", "ওয়া লাও আন্নানা", 6, 111),
        Para(9, "Qalal Mala'u", "ক্বালাল মালাউ", 7, 88),
        Para(10, "Wa'lamu", "ওয়া‘লামূ", 8, 41),
        Para(11, "Ya'taziruna", "ইয়া‘তাযিরূন", 9, 94),
        Para(12, "Wa Ma Min Dabbah", "ওয়ামা মিন দাব্বাহ", 11, 6),
        Para(13, "Wa Ma Ubarri'u", "ওয়ামা উবাররিউ", 12, 53),
        Para(14, "Rubama", "রুবামা", 15, 2),
        Para(15, "Subhanallazi", "সুবহানাল্লাযী", 17, 1),
        Para(16, "Qala Alam", "ক্বালা আলাম", 18, 75),
        Para(17, "Iqtaraba", "ইক্বতারাবা", 21, 1),
        Para(18, "Qad Aflaha", "ক্বদ আফলাহা", 23, 1),
        Para(19, "Wa Qalallazina", "ওয়া ক্বালাল্লাযীনা", 25, 21),
        Para(20, "Amman Khalaqa", "আম্মান খলাক্ব", 27, 60),
        Para(21, "Utlu Ma Uhiya", "উতলু মা ঊহিয়া", 29, 45),
        Para(22, "Wa Man Yaqnut", "ওয়া মাইঁ ইয়াক্বনুত", 33, 31),
        Para(23, "Wa Ma Liya", "ওয়ামা লিয়া", 36, 22),
        Para(24, "Faman Azlamu", "ফামান আযলামু", 39, 32),
        Para(25, "Ilayhi Yuraddu", "ইলাইহি ইউরাদ্দু", 41, 47),
        Para(26, "Ha Mim", "হা-মীম", 46, 1),
        Para(27, "Qala Fama Khatbukum", "ক্বালা ফামা খত্ববুকুম", 51, 31),
        Para(28, "Qad Sami'allah", "ক্বদ সামি‘আল্লাহ", 58, 1),
        Para(29, "Tabarakallazi", "তাবারাকাল্লাযী", 67, 1),
        Para(30, "Amma Yatasa'alun", "‘আম্মা ইয়াতাসাআলূন", 78, 1),
    ) }

    /** The place of the first ayah of each surah in the list of all ayahs. */
    val starts: IntArray by lazy {
        val a = IntArray(115)
        surahs.forEach { a[it.number] = a[it.number - 1] + it.ayahs }
        IntArray(114) { a[it] }
    }

    /** Cuts the text of a translation from its foot-note signs: pieces of text, and the numbers of the signs "[1]" or "[১]" as -n. */
    fun pieces(text: String): List<Any> {
        val out = ArrayList<Any>()
        var at = 0
        Regex("\\[([0-9০-৯]{1,3})\\]").findAll(text).forEach { m ->
            if (m.range.first > at) out.add(text.substring(at, m.range.first))
            out.add(m.groupValues[1].map { c -> if (c in '০'..'৯') '0' + (c - '০') else c }.joinToString("").toInt())
            at = m.range.last + 1
        }
        if (at < text.length) out.add(text.substring(at))
        return out
    }
}
