package com.lantechbd.onemate.engine

/**
 * v0.1.452: one dua or zikr of the Islam page. [tab] is the place in the tabs of its page, [count] how many times it is said
 * ("" when no number is given) and [src] where it comes from: "B" Bukhari, "M" Muslim, "D" Abu Dawud, "T" Tirmidhi, "I" Ibn Majah
 * with the hadith number, or "Q" with surah:ayah. Several sources are separated by a space.
 */
class IslamText(
    val id: String, val tab: Int, val en: String, val bn: String, val arabic: String, val sayEn: String, val sayBn: String,
    val meanEn: String, val meanBn: String, val src: String, val count: String = "",
) {
    val fromQuran: Boolean get() = src.startsWith("Q")
}

/**
 * v0.1.452: the duas and zikr. Only the Quran and sahih hadith are used (the owner's rule). Every Arabic text was compared letter
 * by letter with the hadith it names, and the Quran ones are cut from the Quran text of the app.
 */
object IslamTexts {
    /** Tabs: 0 daily, 1 prayer, 2 from the Quran. */
    val duas: List<IslamText> by lazy { duas1() + duas2() + duas3() + duas4() + duas5() }

    /** Tabs: 0 after the prayer, 1 morning, 2 evening and before sleeping, 3 any time. */
    val zikr: List<IslamText> by lazy { zikr1() + zikr2() }

    private val BOOKS_EN = mapOf('B' to "Bukhari", 'M' to "Muslim", 'D' to "Abu Dawud", 'T' to "Tirmidhi", 'I' to "Ibn Majah", 'N' to "Nasai")
    private val BOOKS_BN = mapOf('B' to "বুখারি", 'M' to "মুসলিম", 'D' to "আবু দাউদ", 'T' to "তিরমিযি", 'I' to "ইবনে মাজাহ", 'N' to "নাসাঈ")

    private fun digits(s: String, bn: Boolean): String = if (!bn) s else s.map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("")

    /** "Bukhari 142, Muslim 375" or "17:24" for the codes in [IslamText.src]. */
    fun source(src: String, bn: Boolean): String = src.split(' ').filter { it.length > 1 }.joinToString(", ") { s ->
        val number = digits(s.substring(1), bn)
        if (s[0] == 'Q') number else ((if (bn) BOOKS_BN else BOOKS_EN)[s[0]] ?: "") + " " + number
    }

    private fun duas1() = listOf(
        IslamText("sleep", 0, "Before sleeping", "ঘুমানোর আগে",
            "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            "Bismika Allahumma amutu wa ahya", "বিস্‌মিকাল্ল-হুম্মা আমূতু ওয়া আহ়্‌ইয়া-",
            "In Your name, O Allah, I die and I live.",
            "হে আল্লাহ! আপনার নামেই আমি মরি ও বাঁচি।", "B6324", ""),
        IslamText("wake", 0, "When waking up", "ঘুম থেকে উঠে",
            "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا، وَإِلَيْهِ النُّشُورُ",
            "Alhamdu lillahil-ladhi ahyana ba'da ma amatana wa ilayhin-nushur", "আলহ়াম্‌দু লিল্লা-হিল্লাযী--- আহ়্‌ইয়া-না- বা‘দা মা--- আমা-তানা-, ওয়া ইলাইহিন নুশূর",
            "All praise is for Allah, who gave us life after making us die, and to Him is the rising.",
            "সব প্রশংসা আল্লাহর, যিনি আমাদের মৃত্যু দেওয়ার পর আবার জীবন দিলেন, আর তাঁর কাছেই পুনরুত্থান।", "B6324", ""),
        IslamText("toilet", 0, "Before entering the toilet", "টয়লেটে ঢোকার আগে",
            "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ",
            "Allahumma inni a'udhu bika minal-khubuthi wal-khaba'ith", "আল্ল-হুম্মা ইন্নী--- আ‘ঊযু বিকা মিনাল খুবুছি ওয়াল খবা----ইছ",
            "O Allah, I seek refuge in You from the male and female devils.",
            "হে আল্লাহ! আমি আপনার কাছে পুরুষ ও নারী শয়তান থেকে আশ্রয় চাই।", "B142 M375", ""),
        IslamText("eat", 0, "Before eating", "খাওয়ার আগে",
            "بِسْمِ اللَّهِ",
            "Bismillah", "বিস্‌মিল্লা-হ",
            "In the name of Allah. The Prophet ﷺ told a boy to say Allah's name, eat with his right hand and eat from what is near him.",
            "আল্লাহর নামে। নবী ﷺ এক বালককে আল্লাহর নাম নিতে, ডান হাতে খেতে ও নিজের কাছের দিক থেকে খেতে বলেছিলেন।", "B5376 M2022", ""),
        IslamText("ate", 0, "After eating", "খাওয়ার পরে",
            "الْحَمْدُ لِلَّهِ كَثِيرًا طَيِّبًا مُبَارَكًا فِيهِ، غَيْرَ مَكْفِيٍّ وَلاَ مُوَدَّعٍ وَلاَ مُسْتَغْنًى عَنْهُ، رَبَّنَا",
            "Alhamdu lillahi kathiran tayyiban mubarakan fih, ghayra makfiyyin wa la muwadda'in wa la mustaghnan 'anhu, rabbana", "আলহ়াম্‌দু লিল্লা-হি কাছীরাঁন ত্বইয়্যিবাম মুবা-রকাঁন ফীহ, গইরা মাক্‌ফিয়্যিওঁ ওয়ালা- মুওয়াদ্দা‘ইওঁ ওয়ালা- মুস্‌তাগ্‌নান ‘আন্‌হ, রব্বানা-",
            "Praise be to Allah, plentiful, pure and blessed praise. Our Lord, it can never be enough, never be left, and never be done without.",
            "আল্লাহর জন্য অনেক, পবিত্র ও বরকতময় প্রশংসা। হে আমাদের রব! এ প্রশংসা কখনো যথেষ্ট হওয়ার নয়, ছেড়ে দেওয়ারও নয়, আর এ ছাড়া চলেও না।", "B5458", ""),
        IslamText("masjidin", 0, "Entering the mosque", "মসজিদে ঢোকার সময়",
            "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
            "Allahummaf-tah li abwaba rahmatik", "আল্ল-হুম্মাফ্‌তাহ় লী--- আব্‌ওয়া-বা রহ়্‌মাতিক",
            "O Allah, open the doors of Your mercy for me.",
            "হে আল্লাহ! আমার জন্য আপনার রহমতের দরজাগুলো খুলে দিন।", "M713", ""),
        IslamText("masjidout", 0, "Leaving the mosque", "মসজিদ থেকে বের হওয়ার সময়",
            "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ",
            "Allahumma inni as'aluka min fadlik", "আল্ল-হুম্মা ইন্নী--- আস্‌আলুকা মিঁন ফায্ব্‌লিক",
            "O Allah, I ask You for some of Your bounty.",
            "হে আল্লাহ! আমি আপনার কাছে আপনার অনুগ্রহ চাই।", "M713", ""),
        IslamText("adhan", 0, "After the adhan", "আজানের পরে",
            "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلاَةِ الْقَائِمَةِ آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ",
            "Allahumma rabba hadhihid-da'watit-tammah, was-salatil-qa'imah, ati Muhammadanil-wasilata wal-fadilah, wab'ath-hu maqaman mahmudanil-ladhi wa'adtah", "আল্ল-হুম্মা রব্বা হা-যিহিদ দা‘ওয়াতিত তা----ম্মাহ, ওয়াস় স়লা-তিল ক্ব----ইমাতি আ-তি মুহ়াম্মাদানিল ওয়াসীলাতা ওয়াল ফায্বীলাহ, ওয়াব্‌‘আছ্‌হু মাক্ব-মাম মাহ়্‌মূদানিল্লাযী ওয়া‘আত্তাহ",
            "O Allah, Lord of this perfect call and of the prayer about to be held, give Muhammad the Wasilah and the high rank, and raise him to the praised station You promised him.",
            "হে আল্লাহ! এই পূর্ণাঙ্গ আহ্বান ও প্রতিষ্ঠিত নামাজের রব! মুহাম্মাদ ﷺ-কে ওয়াসীলা ও উচ্চ মর্যাদা দিন এবং তাঁকে সেই প্রশংসিত স্থানে পৌঁছে দিন, যার ওয়াদা আপনি করেছেন।", "B614", ""),
        IslamText("place", 0, "Stopping at a place", "কোথাও গিয়ে থামলে",
            "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            "A'udhu bi-kalimatil-lahit-tammati min sharri ma khalaq", "আ‘ঊযু বিকালিমা-তিল্লা-হিত তা----ম্মা-তি মিঁন শার্‌রি মা- খলাক্ব্",
            "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            "আমি আল্লাহর পরিপূর্ণ বাণীসমূহের মাধ্যমে তাঁর সৃষ্টির অনিষ্ট থেকে আশ্রয় চাই।", "M2708", ""),
        IslamText("travel", 0, "Starting a journey", "সফরের শুরুতে",
            "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ",
            "Subhanal-ladhi sakhkhara lana hadha wa ma kunna lahu muqrinin, wa inna ila rabbina lamunqalibun", "সুব্‌হ়া-নাল্লাযী সাখ্‌খরা লানা- হা-যা- ওয়ামা- কুন্না- লাহূ মুক্ব্‌রিনীন, ওয়া ইন্না--- ইলা- রব্বিনা- লামুঁন্‌ক্বলিবূন",
            "Glory be to Him who placed this under our control, when we could not have done so ourselves, and to our Lord we shall return. The Prophet ﷺ first said Allahu Akbar three times.",
            "পবিত্র সেই সত্তা, যিনি এটিকে আমাদের অধীন করে দিয়েছেন, আমরা নিজেরা একে আয়ত্ত করতে পারতাম না। আর আমরা আমাদের রবের কাছেই ফিরে যাব। নবী ﷺ আগে তিনবার আল্লাহু আকবার বলতেন।", "M1342", ""),
        IslamText("sneeze", 0, "When sneezing", "হাঁচি দিলে",
            "الْحَمْدُ لِلَّهِ",
            "Alhamdu lillah", "আলহ়াম্‌দু লিল্লা-হ",
            "All praise is for Allah. The one who hears says: may Allah have mercy on you (yarhamukallah).",
            "সব প্রশংসা আল্লাহর। যে শুনবে সে বলবে: আল্লাহ আপনার ওপর রহম করুন (ইয়ারহামুকাল্লাহ)।", "B6224", ""),
        IslamText("sneeze2", 0, "Answer of the one who sneezed", "হাঁচিদাতার জবাব",
            "يَهْدِيكُمُ اللَّهُ وَيُصْلِحُ بَالَكُمْ",
            "Yahdikumullahu wa yuslihu balakum", "ইয়াহ্‌দীকুমুল্ল-হু ওয়া ইউস়্‌লিহ়ু বা-লাকুম",
            "May Allah guide you and set your affairs right.",
            "আল্লাহ আপনাদের পথ দেখান এবং আপনাদের অবস্থা ভালো করে দিন।", "B6224", ""),
    )

    private fun duas2() = listOf(
        IslamText("distress", 0, "In distress", "বিপদ ও কষ্টের সময়",
            "لاَ إِلَهَ إِلاَّ اللَّهُ الْعَظِيمُ الْحَلِيمُ، لاَ إِلَهَ إِلاَّ اللَّهُ رَبُّ الْعَرْشِ الْعَظِيمِ، لاَ إِلَهَ إِلاَّ اللَّهُ رَبُّ السَّمَوَاتِ، وَرَبُّ الأَرْضِ، وَرَبُّ الْعَرْشِ الْكَرِيمِ",
            "La ilaha illallahul-'azimul-halim, la ilaha illallahu rabbul-'arshil-'azim, la ilaha illallahu rabbus-samawati wa rabbul-ardi wa rabbul-'arshil-karim", "লা--- ইলা-হা ইল্লাল্ল-হুল ‘আজ্বীমুল হ়ালীম, লা--- ইলা-হা ইল্লাল্ল-হু রব্বুল ‘আর্‌শিল ‘আজ্বীম, লা--- ইলা-হা ইল্লাল্ল-হু রব্বুস সামা-ওয়া-ত, ওয়া রব্বুল আর্‌য্ব, ওয়া রব্বুল ‘আর্‌শিল কারীম",
            "None has the right to be worshipped but Allah, the Great, the Forbearing; none but Allah, Lord of the mighty Throne; none but Allah, Lord of the heavens, Lord of the earth and Lord of the noble Throne.",
            "আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই, তিনি মহান, সহনশীল। আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই, তিনি মহান আরশের রব। আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই, তিনি আসমান, জমিন ও সম্মানিত আরশের রব।", "B6346 M2730", ""),
        IslamText("worry", 0, "Worry, debt and laziness", "দুশ্চিন্তা, ঋণ ও অলসতা থেকে",
            "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْجُبْنِ وَالْبُخْلِ، وَضَلَعِ الدَّيْنِ، وَغَلَبَةِ الرِّجَالِ",
            "Allahumma inni a'udhu bika minal-hammi wal-hazan, wal-'ajzi wal-kasal, wal-jubni wal-bukhl, wa dala'id-dayn, wa ghalabatir-rijal", "আল্ল-হুম্মা ইন্নী--- আ‘ঊযু বিকা মিনাল হাম্মি ওয়াল হ়াজ়ান, ওয়াল ‘আজ্‌জ়ি ওয়াল কাসাল, ওয়াল জুব্‌নি ওয়াল বুখ্‌ল, ওয়া য্বলা‘ইদ দাইন, ওয়া গলাবাতির রিজা-ল",
            "O Allah, I seek refuge in You from worry and grief, from weakness and laziness, from cowardice and miserliness, from the burden of debt and from being overpowered by people.",
            "হে আল্লাহ! আমি আপনার কাছে দুশ্চিন্তা ও দুঃখ, অক্ষমতা ও অলসতা, কাপুরুষতা ও কৃপণতা, ঋণের বোঝা এবং মানুষের দমন-পীড়ন থেকে আশ্রয় চাই।", "B6369", ""),
        IslamText("visit", 0, "Visiting a sick person", "রোগী দেখতে গেলে",
            "لاَ بَأْسَ طَهُورٌ إِنْ شَاءَ اللَّهُ",
            "La ba'sa tahurun in sha' Allah", "লা- বা’সা ত্বহূরুন ইঁন শা----আল্ল-হ",
            "No harm, it will be a purification, if Allah wills.",
            "কোনো ক্ষতি নেই, ইনশাআল্লাহ এটি পাপ থেকে পবিত্র হওয়ার কারণ হবে।", "B3616", ""),
        IslamText("cure", 0, "For a sick person", "রোগীর সুস্থতার জন্য",
            "اللَّهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَاسَ، اشْفِهِ وَأَنْتَ الشَّافِي، لاَ شِفَاءَ إِلاَّ شِفَاؤُكَ، شِفَاءً لاَ يُغَادِرُ سَقَمًا",
            "Allahumma rabban-nasi adh-hibil-ba's, ishfihi wa antash-shafi, la shifa'a illa shifa'uk, shifa'an la yughadiru saqama", "আল্ল-হুম্মা রব্বান না-সি আয্‌হিবিল বা-স, ইশ্‌ফিহী ওয়া আঁন্‌তাশ শা-ফী, লা- শিফা----আ ইল্লা- শিফা----উক, শিফা----আল লা- ইউগ-দিরু সাক্বামা-",
            "O Allah, Lord of mankind, take away the suffering and cure him. You are the One who cures, there is no cure but Yours, a cure that leaves no illness.",
            "হে আল্লাহ! মানুষের রব! কষ্ট দূর করে দিন, তাকে সুস্থ করুন। আপনিই সুস্থতা দানকারী, আপনার সুস্থতা ছাড়া কোনো সুস্থতা নেই। এমন সুস্থতা দিন, যা কোনো রোগ বাকি রাখে না।", "B5743", ""),
        IslamText("rain", 0, "When it rains", "বৃষ্টি হলে",
            "صَيِّبًا نَافِعًا",
            "Sayyiban nafi'a", "স়ইয়্যিবান না-ফি‘আ-",
            "A beneficial rain (make it so, O Allah).",
            "হে আল্লাহ! উপকারী বৃষ্টি দিন।", "B1032", ""),
        IslamText("anger", 0, "When angry", "রাগ হলে",
            "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ",
            "A'udhu billahi minash-shaytanir-rajim", "আ‘ঊযু বিল্লা-হি মিনাশ শাইত্ব-নির রজীম",
            "I seek refuge in Allah from the outcast Satan.",
            "আমি বিতাড়িত শয়তান থেকে আল্লাহর কাছে আশ্রয় চাই।", "M2610 B6115", ""),
        IslamText("guide", 0, "Guidance and contentment", "হিদায়াত ও সচ্ছলতা",
            "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى",
            "Allahumma inni as'alukal-huda wat-tuqa wal-'afafa wal-ghina", "আল্ল-হুম্মা ইন্নী--- আস্‌আলুকাল হুদা- ওয়াত তুক্ব- ওয়াল ‘আফা-ফা ওয়াল গিনা-",
            "O Allah, I ask You for guidance, piety, chastity and freedom from need.",
            "হে আল্লাহ! আমি আপনার কাছে হিদায়াত, তাকওয়া, চারিত্রিক পবিত্রতা ও সচ্ছলতা চাই।", "M2721", ""),
        IslamText("four", 0, "Forgiveness and provision", "ক্ষমা ও রিজিক",
            "اللَّهُمَّ اغْفِرْ لِي وَارْحَمْنِي وَاهْدِنِي وَارْزُقْنِي",
            "Allahummagh-fir li warhamni wahdini warzuqni", "আল্ল-হুম্মাগ্‌ফির লী ওয়ার্‌হ়াম্‌নী ওয়াহ্‌দিনী ওয়ার্‌জ়ুক্ব্‌নী",
            "O Allah, forgive me, have mercy on me, guide me and provide for me.",
            "হে আল্লাহ! আমাকে ক্ষমা করুন, আমার ওপর রহম করুন, আমাকে পথ দেখান এবং আমাকে রিজিক দিন।", "M2697", ""),
        IslamText("useful", 0, "From knowledge that does not help", "অনুপকারী জ্ঞান থেকে",
            "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ عِلْمٍ لاَ يَنْفَعُ وَمِنْ قَلْبٍ لاَ يَخْشَعُ وَمِنْ نَفْسٍ لاَ تَشْبَعُ وَمِنْ دَعْوَةٍ لاَ يُسْتَجَابُ لَهَا",
            "Allahumma inni a'udhu bika min 'ilmin la yanfa', wa min qalbin la yakhsha', wa min nafsin la tashba', wa min da'watin la yustajabu laha", "আল্ল-হুম্মা ইন্নী--- আ‘ঊযু বিকা মিন ‘ইল্‌মিল লা- ইয়াঁন্‌ফা‘, ওয়া মিঁন ক্বল্‌বিল লা- ইয়াখ্‌শা‘, ওয়া মিন নাফ্‌সিল লা- তাশ্‌বা‘, ওয়া মিঁন দা‘ওয়াতিল লা- ইউস্‌তাজা-বু লাহা-",
            "O Allah, I seek refuge in You from knowledge that does not benefit, a heart that is not humble, a soul that is never satisfied and a prayer that is not answered.",
            "হে আল্লাহ! আমি আপনার কাছে এমন জ্ঞান থেকে আশ্রয় চাই যা উপকার করে না, এমন অন্তর থেকে যা বিনয়ী হয় না, এমন মন থেকে যা তৃপ্ত হয় না এবং এমন দোয়া থেকে যা কবুল হয় না।", "M2722", ""),
        IslamText("istikhara", 0, "Istikhara, before a decision", "ইস্তিখারা, সিদ্ধান্তের আগে",
            "اللَّهُمَّ إِنِّي أَسْتَخِيرُكَ بِعِلْمِكَ وَأَسْتَقْدِرُكَ بِقُدْرَتِكَ، وَأَسْأَلُكَ مِنْ فَضْلِكَ الْعَظِيمِ، فَإِنَّكَ تَقْدِرُ وَلاَ أَقْدِرُ وَتَعْلَمُ وَلاَ أَعْلَمُ وَأَنْتَ عَلاَّمُ الْغُيُوبِ، اللَّهُمَّ إِنْ كُنْتَ تَعْلَمُ أَنَّ هَذَا الأَمْرَ خَيْرٌ لِي فِي دِينِي وَمَعَاشِي وَعَاقِبَةِ أَمْرِي فَاقْدُرْهُ لِي وَيَسِّرْهُ لِي ثُمَّ بَارِكْ لِي فِيهِ، وَإِنْ كُنْتَ تَعْلَمُ أَنَّ هَذَا الأَمْرَ شَرٌّ لِي فِي دِينِي وَمَعَاشِي وَعَاقِبَةِ أَمْرِي فَاصْرِفْهُ عَنِّي وَاصْرِفْنِي عَنْهُ، وَاقْدُرْ لِي الْخَيْرَ حَيْثُ كَانَ ثُمَّ أَرْضِنِي بِهِ",
            "Allahumma inni astakhiruka bi'ilmika wa astaqdiruka biqudratika, wa as'aluka min fadlikal-'azim, fa innaka taqdiru wa la aqdiru, wa ta'lamu wa la a'lamu, wa anta 'allamul-ghuyub. Allahumma in kunta ta'lamu anna hadhal-amra khayrun li fi dini wa ma'ashi wa 'aqibati amri faqdurhu li wa yassirhu li thumma barik li fih, wa in kunta ta'lamu anna hadhal-amra sharrun li fi dini wa ma'ashi wa 'aqibati amri fasrifhu 'anni wasrifni 'anhu, waqdur liyal-khayra haythu kana thumma ardini bih", "আল্ল-হুম্মা ইন্নী--- আস্‌তাখীরুকা বি‘ইল্‌মিকা ওয়া আস্‌তাক্ব্‌দিরুকা বিক্বুদ্‌রতিক, ওয়া আস্‌আলুকা মিঁন ফায্ব্‌লিকাল ‘আজ্বীম, ফা’ইন্নাকা তাক্ব্‌দিরু ওয়ালা--- আক্ব্‌দির, ওয়া তা‘লামু ওয়ালা--- আ‘লাম, ওয়া আঁন্‌তা ‘আল্লা-মুল গুয়ূব্, আল্ল-হুম্মা ইঁন কুঁন্‌তা তা‘লামু আন্না হা-যাল আম্‌রা খইরুল লী ফী দীনী ওয়া মা‘আ-শী ওয়া ‘আ-ক্বিবাতি আম্‌রী ফাক্ব্‌দুর্‌হু লী ওয়া ইয়াস্‌সির্‌হু লী ছুম্মা বা-রিক লী ফীহ, ওয়া ইঁন কুঁন্‌তা তা‘লামু আন্না হা-যাল আম্‌রা শার্‌রুল লী ফী দীনী ওয়া মা‘আ-শী ওয়া ‘আ-ক্বিবাতি আম্‌রী ফাস়্‌রিফ্‌হু ‘আন্নী ওয়াস়্‌রিফ্‌নী ‘আন্‌হ, ওয়াক্ব্‌দুর লিল খইরা হ়াইছু কা-না ছুম্মা আর্‌য্বিনী বিহ",
            "After two rak'ahs of voluntary prayer: O Allah, I ask You for the best by Your knowledge, for ability by Your power, and for Your great bounty. You are able and I am not, You know and I do not, and You know all that is hidden. O Allah, if You know this matter is good for me in my religion, my living and the end of my affair, then decree it for me, make it easy and bless it. If You know it is bad for me in my religion, my living and the end of my affair, then turn it away from me and me from it, decree what is good for me wherever it is, and make me pleased with it. Name your need.",
            "দুই রাকাত নফল নামাজের পরে: হে আল্লাহ! আমি আপনার জ্ঞানের সাহায্যে আপনার কাছে কল্যাণ চাই, আপনার শক্তির সাহায্যে শক্তি চাই এবং আপনার মহান অনুগ্রহ চাই। আপনার ক্ষমতা আছে, আমার নেই। আপনি জানেন, আমি জানি না। আপনি সব গোপন বিষয় জানেন। হে আল্লাহ! আপনি যদি জানেন এই কাজ আমার দ্বীন, জীবিকা ও পরিণামের জন্য ভালো, তবে তা আমার জন্য নির্ধারণ করুন, সহজ করুন এবং তাতে বরকত দিন। আর যদি জানেন এটি আমার দ্বীন, জীবিকা ও পরিণামের জন্য খারাপ, তবে তা আমার থেকে দূরে রাখুন, আমাকেও তা থেকে দূরে রাখুন, কল্যাণ যেখানেই থাকুক তা আমার জন্য নির্ধারণ করুন এবং আমাকে তাতে সন্তুষ্ট রাখুন। “এই কাজ” বলার জায়গায় নিজের প্রয়োজনের কথা বলবেন।", "B1166", ""),
        IslamText("qadr", 0, "Laylatul Qadr", "লাইলাতুল কদরে",
            "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
            "Allahumma innaka 'afuwwun tuhibbul-'afwa fa'fu 'anni", "আল্ল-হুম্মা ইন্নাকা ‘আফুওওয়ুঁন তুহ়িব্বুল ‘আফ্‌ওয়া ফা‘ফু ‘আন্নী",
            "O Allah, You are the One who pardons and You love to pardon, so pardon me.",
            "হে আল্লাহ! আপনি ক্ষমাশীল, ক্ষমা করতে ভালোবাসেন, তাই আমাকে ক্ষমা করুন।", "I3850", ""),
        IslamText("wudu", 1, "After wudu", "অজুর পরে",
            "أَشْهَدُ أَنْ لاَ إِلَهَ إِلاَّ اللَّهُ وَأَنَّ مُحَمَّدًا عَبْدُ اللَّهِ وَرَسُولُهُ",
            "Ash-hadu an la ilaha illallah wa anna Muhammadan 'abdullahi wa rasuluh", "আশ্‌হাদু আল লা--- ইলা-হা ইল্লাল্ল-হু ওয়া আন্না মুহ়াম্মাদান ‘আব্‌দুল্ল-হি ওয়া রসূলুহ",
            "I bear witness that none has the right to be worshipped but Allah, and that Muhammad is the servant of Allah and His messenger.",
            "আমি সাক্ষ্য দিচ্ছি, আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই এবং মুহাম্মাদ আল্লাহর বান্দা ও তাঁর রাসূল।", "M234", ""),
    )

    private fun duas3() = listOf(
        IslamText("opening", 1, "Opening the prayer", "নামাজের শুরুতে",
            "اللَّهُمَّ بَاعِدْ بَيْنِي وَبَيْنَ خَطَايَاىَ كَمَا بَاعَدْتَ بَيْنَ الْمَشْرِقِ وَالْمَغْرِبِ، اللَّهُمَّ نَقِّنِي مِنَ الْخَطَايَا كَمَا يُنَقَّى الثَّوْبُ الأَبْيَضُ مِنَ الدَّنَسِ، اللَّهُمَّ اغْسِلْ خَطَايَاىَ بِالْمَاءِ وَالثَّلْجِ وَالْبَرَدِ",
            "Allahumma ba'id bayni wa bayna khatayaya kama ba'adta baynal-mashriqi wal-maghrib, Allahumma naqqini minal-khataya kama yunaqqath-thawbul-abyadu minad-danas, Allahummagh-sil khatayaya bil-ma'i wath-thalji wal-barad", "আল্ল-হুম্মা বা-‘ইদ্ বাইনী ওয়া বাইনা খত্ব-য়া-য়া কামা- বা-‘আত্তা বাইনাল মাশ্‌রিক্বি ওয়াল মাগ্‌রিব্, আল্ল-হুম্মা নাক্‌ক্বিনী মিনাল খত্ব-য়া- কামা- ইউনাক্‌ক্বছ ছাওবুল আব্‌ইয়ায্বু মিনাদ দানাস, আল্ল-হুম্মাগ্‌সিল খত্ব-য়া-য়া বিল মা----ই ওয়াছ ছাল্‌জি ওয়াল বারাদ্",
            "O Allah, put a distance between me and my sins as You put between east and west. O Allah, cleanse me of sins as a white garment is cleansed of dirt. O Allah, wash away my sins with water, snow and hail.",
            "হে আল্লাহ! আমার ও আমার গুনাহের মাঝে পূর্ব ও পশ্চিমের মতো দূরত্ব করে দিন। হে আল্লাহ! সাদা কাপড় যেমন ময়লা থেকে পরিষ্কার করা হয়, আমাকে তেমন গুনাহ থেকে পরিষ্কার করুন। হে আল্লাহ! পানি, বরফ ও শিলা দিয়ে আমার গুনাহ ধুয়ে দিন।", "B744", ""),
        IslamText("ruku", 1, "In ruku", "রুকুতে",
            "سُبْحَانَ رَبِّيَ الْعَظِيمِ",
            "Subhana rabbiyal-'azim", "সুব্‌হ়া-না রব্বিয়াল ‘আজ্বীম",
            "Glory be to my Lord, the Great.",
            "আমার মহান রবের পবিত্রতা বর্ণনা করছি।", "M772", ""),
        IslamText("rise", 1, "Rising from ruku", "রুকু থেকে উঠে",
            "رَبَّنَا وَلَكَ الْحَمْدُ، حَمْدًا كَثِيرًا طَيِّبًا مُبَارَكًا فِيهِ",
            "Rabbana wa lakal-hamd, hamdan kathiran tayyiban mubarakan fih", "রব্বানা- ওয়া লাকাল হ়াম্‌দ্, হ়াম্‌দাঁন কাছীরাঁন ত্বইয়্যিবাম মুবা-রকাঁন ফীহ",
            "Our Lord, all praise is Yours: plentiful, pure and blessed praise.",
            "হে আমাদের রব! সব প্রশংসা আপনারই, অনেক, পবিত্র ও বরকতময় প্রশংসা।", "B799", ""),
        IslamText("sujud", 1, "In sujud", "সিজদায়",
            "سُبْحَانَ رَبِّيَ الأَعْلَى",
            "Subhana rabbiyal-a'la", "সুব্‌হ়া-না রব্বিয়াল আ‘লা-",
            "Glory be to my Lord, the Most High.",
            "আমার সর্বোচ্চ রবের পবিত্রতা বর্ণনা করছি।", "M772", ""),
        IslamText("both", 1, "In ruku and sujud", "রুকু ও সিজদায়",
            "سُبْحَانَكَ اللَّهُمَّ رَبَّنَا وَبِحَمْدِكَ، اللَّهُمَّ اغْفِرْ لِي",
            "Subhanakallahumma rabbana wa bihamdik, Allahummagh-fir li", "সুব্‌হ়া-নাকাল্ল-হুম্মা রব্বানা- ওয়া বিহ়াম্‌দিক, আল্ল-হুম্মাগ্‌ফির লী",
            "Glory and praise be to You, O Allah, our Lord. O Allah, forgive me.",
            "হে আল্লাহ, আমাদের রব! আপনার প্রশংসাসহ আপনার পবিত্রতা বর্ণনা করি। হে আল্লাহ! আমাকে ক্ষমা করুন।", "B794 M484", ""),
        IslamText("tashahhud", 1, "Tashahhud", "তাশাহহুদ",
            "التَّحِيَّاتُ لِلَّهِ، وَالصَّلَوَاتُ وَالطَّيِّبَاتُ، السَّلاَمُ عَلَيْكَ أَيُّهَا النَّبِيُّ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ، السَّلاَمُ عَلَيْنَا وَعَلَى عِبَادِ اللَّهِ الصَّالِحِينَ، أَشْهَدُ أَنْ لاَ إِلَهَ إِلاَّ اللَّهُ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ",
            "At-tahiyyatu lillahi was-salawatu wat-tayyibat, as-salamu 'alayka ayyuhan-nabiyyu wa rahmatullahi wa barakatuh, as-salamu 'alayna wa 'ala 'ibadillahis-salihin, ash-hadu an la ilaha illallah, wa ash-hadu anna Muhammadan 'abduhu wa rasuluh", "আত তাহ়িয়্যা-তু লিল্লা-হ, ওয়াস় স়লাওয়া-তু ওয়াত ত্বইয়্যিবা-ত, আস সালা-মু ‘আলাইকা আইয়্যুহান নাবিয়্যু ওয়া রহ়্‌মাতুল্ল-হি ওয়া বারাকা-তুহ, আস সালা-মু ‘আলাইনা- ওয়া ‘আলা- ‘ইবা-দিল্লা-হিস় স়-লিহ়ীন, আশ্‌হাদু আল লা--- ইলা-হা ইল্লাল্ল-হ, ওয়া আশ্‌হাদু আন্না মুহ়াম্মাদান ‘আব্‌দুহূ ওয়া রসূলুহ",
            "All greetings, prayers and good things are for Allah. Peace be upon you, O Prophet, and the mercy of Allah and His blessings. Peace be upon us and upon the righteous servants of Allah. I bear witness that none has the right to be worshipped but Allah, and that Muhammad is His servant and messenger.",
            "সব সম্মান, সব নামাজ ও সব ভালো কাজ আল্লাহর জন্য। হে নবী! আপনার ওপর শান্তি, আল্লাহর রহমত ও বরকত হোক। আমাদের ওপর ও আল্লাহর নেক বান্দাদের ওপর শান্তি হোক। আমি সাক্ষ্য দিচ্ছি, আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই এবং মুহাম্মাদ তাঁর বান্দা ও রাসূল।", "B831 M402", ""),
        IslamText("durood", 1, "Durood of Ibrahim", "দরুদে ইবরাহীম",
            "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ، وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ، وَعَلَى آلِ مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ، وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ",
            "Allahumma salli 'ala Muhammadin wa 'ala ali Muhammad, kama sallayta 'ala Ibrahima wa 'ala ali Ibrahim, innaka hamidun majid. Allahumma barik 'ala Muhammadin wa 'ala ali Muhammad, kama barakta 'ala Ibrahima wa 'ala ali Ibrahim, innaka hamidun majid", "আল্ল-হুম্মা স়ল্লি ‘আলা- মুহ়াম্মাদ্, ওয়া ‘আলা--- আ-লি মুহ়াম্মাদ্, কামা- স়ল্লাইতা ‘আলা--- ইব্‌র-হীমা ওয়া ‘আলা--- আ-লি ইব্‌র-হীম, ইন্নাকা হ়ামীদুম মাজীদ্, আল্ল-হুম্মা বা-রিক ‘আলা- মুহ়াম্মাদ্, ওয়া ‘আলা--- আ-লি মুহ়াম্মাদ্, কামা- বা-রক্‌তা ‘আলা--- ইব্‌র-হীম, ওয়া ‘আলা--- আ-লি ইব্‌র-হীম, ইন্নাকা হ়ামীদুম মাজীদ্",
            "O Allah, send Your grace on Muhammad and the family of Muhammad, as You sent it on Ibrahim and the family of Ibrahim. You are worthy of praise, full of glory. O Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim. You are worthy of praise, full of glory.",
            "হে আল্লাহ! মুহাম্মাদ ও তাঁর পরিবারের ওপর রহমত পাঠান, যেমন ইবরাহীম ও তাঁর পরিবারের ওপর পাঠিয়েছেন। নিশ্চয় আপনি প্রশংসিত, মহিমান্বিত। হে আল্লাহ! মুহাম্মাদ ও তাঁর পরিবারকে বরকত দিন, যেমন ইবরাহীম ও তাঁর পরিবারকে দিয়েছেন। নিশ্চয় আপনি প্রশংসিত, মহিমান্বিত।", "B3370", ""),
        IslamText("refuge", 1, "Four refuges, before the salam", "চার জিনিস থেকে আশ্রয়, সালামের আগে",
            "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ عَذَابِ جَهَنَّمَ وَمِنْ عَذَابِ الْقَبْرِ وَمِنْ فِتْنَةِ الْمَحْيَا وَالْمَمَاتِ وَمِنْ شَرِّ فِتْنَةِ الْمَسِيحِ الدَّجَّالِ",
            "Allahumma inni a'udhu bika min 'adhabi jahannam, wa min 'adhabil-qabr, wa min fitnatil-mahya wal-mamat, wa min sharri fitnatil-masihid-dajjal", "আল্ল-হুম্মা ইন্নী--- আ‘ঊযু বিকা মিন ‘আযা-বি জাহান্নাম, ওয়া মিন ‘আযা-বিল ক্বব্‌র, ওয়া মিঁন ফিত্‌নাতিল মাহ়্‌ইয়া- ওয়াল মামা-ত, ওয়া মিঁন শার্‌রি ফিত্‌নাতিল মাসীহ়িদ দাজ্জা-ল",
            "O Allah, I seek refuge in You from the punishment of Hell, from the punishment of the grave, from the trials of life and death, and from the evil of the trial of the False Messiah.",
            "হে আল্লাহ! আমি আপনার কাছে জাহান্নামের আজাব, কবরের আজাব, জীবন ও মৃত্যুর ফিতনা এবং মাসীহ দাজ্জালের ফিতনার অনিষ্ট থেকে আশ্রয় চাই।", "M588", ""),
        IslamText("salam", 1, "Before the salam", "সালামের আগে",
            "اللَّهُمَّ إِنِّي ظَلَمْتُ نَفْسِي ظُلْمًا كَثِيرًا وَلاَ يَغْفِرُ الذُّنُوبَ إِلاَّ أَنْتَ، فَاغْفِرْ لِي مَغْفِرَةً مِنْ عِنْدِكَ، وَارْحَمْنِي إِنَّكَ أَنْتَ الْغَفُورُ الرَّحِيمُ",
            "Allahumma inni zalamtu nafsi zulman kathiran wa la yaghfirudh-dhunuba illa ant, faghfir li maghfiratan min 'indik, warhamni innaka antal-ghafurur-rahim", "আল্ল-হুম্মা ইন্নী জ্বলাম্‌তু নাফ্‌সী জ্বুল্‌মাঁন কাছীরাওঁ ওয়ালা- ইয়াগ্‌ফিরুয যুনূবা ইল্লা--- আঁন্‌ত, ফাগ্‌ফির লী মাগ্‌ফিরাতাম মিন ‘ইঁন্‌দিক, ওয়ার্‌হ়াম্‌নী--- ইন্নাকা আঁন্‌তাল গফূরুর রহ়ীম",
            "O Allah, I have wronged myself greatly and none forgives sins but You, so grant me forgiveness from Yourself and have mercy on me. You are the Forgiving, the Merciful.",
            "হে আল্লাহ! আমি নিজের ওপর অনেক জুলুম করেছি, আর আপনি ছাড়া কেউ গুনাহ ক্ষমা করে না। তাই আপনার পক্ষ থেকে আমাকে ক্ষমা করুন এবং আমার ওপর রহম করুন। নিশ্চয় আপনি ক্ষমাশীল, দয়ালু।", "B834", ""),
        IslamText("q2201", 2, "Good in both worlds", "দুনিয়া ও আখিরাতের কল্যাণ",
            "رَبَّنَآ ءَاتِنَا فِى ٱلدُّنْيَا حَسَنَةࣰ وَفِى ٱلْـَٔاخِرَةِ حَسَنَةࣰ وَقِنَا عَذَابَ ٱلنَّارِ",
            "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanatan wa qina 'adhaban-nar", "রব্বানা--- আ-তিনা- ফিদ দুন্‌ইয়া- হ়াসানাতাওঁ ওয়া ফিল আ-খিরাতি হ়াসানাতাওঁ ওয়া ক্বিনা- ‘আযা-বান না-র",
            "Our Lord, give us good in this world and good in the Hereafter, and save us from the punishment of the Fire. The Prophet ﷺ said this dua the most (Bukhari 6389).",
            "হে আমাদের রব! আমাদের দুনিয়াতে কল্যাণ দিন, আখিরাতেও কল্যাণ দিন এবং আগুনের আজাব থেকে বাঁচান। নবী ﷺ এই দোয়াটি সবচেয়ে বেশি পড়তেন (বুখারি ৬৩৮৯)।", "Q2:201", ""),
        IslamText("q1724", 2, "For your parents", "মা-বাবার জন্য",
            "رَبِّ ٱرْحَمْهُمَا كَمَا رَبَّيَانِى صَغِيرࣰا",
            "Rabbir-hamhuma kama rabbayani saghira", "রব্বির্‌হ়াম্‌হুমা- কামা- রব্বায়া-নী স়গীর-",
            "My Lord, have mercy on them both, as they raised me when I was small.",
            "হে আমার রব! তাঁদের দুজনের ওপর রহম করুন, যেমন তাঁরা ছোটবেলায় আমাকে লালনপালন করেছেন।", "Q17:24", ""),
        IslamText("q20114", 2, "For knowledge", "জ্ঞানের জন্য",
            "رَبِّ زِدْنِى عِلْمࣰا",
            "Rabbi zidni 'ilma", "রব্বি জ়িদ্‌নী ‘ইল্‌মা-",
            "My Lord, increase me in knowledge.",
            "হে আমার রব! আমার জ্ঞান বাড়িয়ে দিন।", "Q20:114", ""),
    )

    private fun duas4() = listOf(
        IslamText("q723", 2, "For forgiveness, the dua of Adam", "ক্ষমার জন্য, আদম (আ.)-এর দোয়া",
            "رَبَّنَا ظَلَمْنَآ أَنفُسَنَا وَإِن لَّمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ ٱلْخَٰسِرِينَ",
            "Rabbana zalamna anfusana wa in lam taghfir lana wa tarhamna lanakunanna minal-khasirin", "রব্বানা- জ্বলাম্‌না--- আঁন্‌ফুসানা- ওয়া ইল লাম তাগ্‌ফির লানা- ওয়া তার্‌হ়াম্‌না- লানাকূনান্না মিনাল খ-সিরীন",
            "Our Lord, we have wronged ourselves. If You do not forgive us and have mercy on us, we will surely be among the losers.",
            "হে আমাদের রব! আমরা নিজেদের ওপর জুলুম করেছি। আপনি যদি আমাদের ক্ষমা না করেন ও রহম না করেন, তবে আমরা অবশ্যই ক্ষতিগ্রস্তদের মধ্যে পড়ব।", "Q7:23", ""),
        IslamText("q2187", 2, "In distress, the dua of Yunus", "বিপদে, ইউনুস (আ.)-এর দোয়া",
            "لَآ إِلَٰهَ إِلَّآ أَنتَ سُبْحَٰنَكَ إِنِّى كُنتُ مِنَ ٱلظَّـٰلِمِينَ",
            "La ilaha illa anta subhanaka inni kuntu minaz-zalimin", "লা--- ইলা-হা ইল্লা--- আঁন্‌তা সুব্‌হ়া-নাকা ইন্নী কুঁন্‌তু মিনাজ জ্ব-লিমীন",
            "None has the right to be worshipped but You. Glory be to You, I was one of the wrongdoers.",
            "আপনি ছাড়া কোনো সত্য ইলাহ নেই, আপনি পবিত্র। নিশ্চয় আমি জালিমদের একজন ছিলাম।", "Q21:87", ""),
        IslamText("q2183", 2, "In illness, the dua of Ayyub", "অসুখে, আইয়ুব (আ.)-এর দোয়া",
            "أَنِّى مَسَّنِىَ ٱلضُّرُّ وَأَنتَ أَرْحَمُ ٱلرَّـٰحِمِينَ",
            "Anni massaniyad-durru wa anta arhamur-rahimin", "আন্নী মাস্‌সানিয়ায য্বুর্‌রু ওয়া আঁন্‌তা আর্‌হ়ামুর র-হ়িমীন",
            "Harm has touched me, and You are the most merciful of those who show mercy.",
            "আমাকে কষ্ট স্পর্শ করেছে, আর আপনি দয়ালুদের মধ্যে সবচেয়ে দয়ালু।", "Q21:83", ""),
        IslamText("q2025", 2, "Before speaking, the dua of Musa", "কথা বলার আগে, মূসা (আ.)-এর দোয়া",
            "رَبِّ ٱشْرَحْ لِى صَدْرِى ۝ وَيَسِّرْ لِىٓ أَمْرِى ۝ وَٱحْلُلْ عُقْدَةࣰ مِّن لِّسَانِى ۝ يَفْقَهُوا۟ قَوْلِى",
            "Rabbish-rah li sadri, wa yassir li amri, wahlul 'uqdatan min lisani, yafqahu qawli", "রব্বিশ্‌রহ় লী স়দ্‌রী, ওয়া ইয়াস্‌সির লী--- আম্‌রী, ওয়াহ়্‌লুল ‘উক্ব্‌দাতাম মিল লিসা-নী, ইয়াফ্‌ক্বহূ ক্বওলী",
            "My Lord, open my chest for me, make my task easy for me, and untie the knot from my tongue, so they may understand my words.",
            "হে আমার রব! আমার বুক প্রশস্ত করে দিন, আমার কাজ সহজ করে দিন এবং আমার জিহ্বার জড়তা দূর করে দিন, যেন তারা আমার কথা বুঝতে পারে।", "Q20:25-28", ""),
        IslamText("q2574", 2, "For spouse and children", "জীবনসঙ্গী ও সন্তানের জন্য",
            "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَٰجِنَا وَذُرِّيَّـٰتِنَا قُرَّةَ أَعْيُنࣲ وَٱجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
            "Rabbana hab lana min azwajina wa dhurriyyatina qurrata a'yunin waj'alna lil-muttaqina imama", "রব্বানা- হাব্ লানা- মিন আজ়্‌ওয়া-জিনা- ওয়া যুর্‌রিয়্যা-তিনা- ক্বুর্‌রতা আ‘য়ুনিওঁ ওয়াজ্‌‘আল্‌না- লিল মুত্তাক্বীনা ইমা-মা-",
            "Our Lord, grant us spouses and children who are a joy to our eyes, and make us an example for the righteous.",
            "হে আমাদের রব! আমাদের জীবনসঙ্গী ও সন্তানদের আমাদের চোখের শীতলতা বানিয়ে দিন এবং আমাদেরকে মুত্তাকিদের জন্য আদর্শ বানান।", "Q25:74", ""),
        IslamText("q338", 2, "For a good child, the dua of Zakariyya", "নেক সন্তানের জন্য, যাকারিয়া (আ.)-এর দোয়া",
            "رَبِّ هَبْ لِى مِن لَّدُنكَ ذُرِّيَّةࣰ طَيِّبَةًۖ إِنَّكَ سَمِيعُ ٱلدُّعَآءِ",
            "Rabbi hab li min ladunka dhurriyyatan tayyibatan innaka sami'ud-du'a", "রব্বি হাব্ লী মিল লাদুঁন্‌কা যুর্‌রিয়্যাতাঁন ত্বইয়্যিবাতান ইন্নাকা সামী‘উদ দু‘আ----’",
            "My Lord, grant me good offspring from Yourself. You are the One who hears prayer.",
            "হে আমার রব! আপনার পক্ষ থেকে আমাকে পবিত্র সন্তান দান করুন। নিশ্চয় আপনি দোয়া শোনেন।", "Q3:38", ""),
        IslamText("q38", 2, "For a steady heart", "অন্তর স্থির রাখার জন্য",
            "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةًۚ إِنَّكَ أَنتَ ٱلْوَهَّابُ",
            "Rabbana la tuzigh qulubana ba'da idh hadaytana wa hab lana min ladunka rahmah, innaka antal-wahhab", "রব্বানা- লা- তুজ়িগ ক্বুলূবানা- বা‘দা ইয হাদাইতানা- ওয়া হাব্ লানা- মিল লাদুঁন্‌কা রহ়্‌মাহ, ইন্নাকা আঁন্‌তাল ওয়াহ্‌হা-ব্",
            "Our Lord, do not let our hearts turn away after You have guided us, and grant us mercy from Yourself. You are the Giver.",
            "হে আমাদের রব! হিদায়াত দেওয়ার পর আমাদের অন্তর বাঁকা করে দেবেন না এবং আপনার পক্ষ থেকে আমাদের রহমত দিন। নিশ্চয় আপনি মহাদাতা।", "Q3:8", ""),
        IslamText("q1440", 2, "To keep up the prayer, for parents and believers", "নামাজ কায়েম, মা-বাবা ও মুমিনদের জন্য",
            "رَبِّ ٱجْعَلْنِى مُقِيمَ ٱلصَّلَوٰةِ وَمِن ذُرِّيَّتِىۚ رَبَّنَا وَتَقَبَّلْ دُعَآءِ ۝ رَبَّنَا ٱغْفِرْ لِى وَلِوَٰلِدَىَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ ٱلْحِسَابُ",
            "Rabbij-'alni muqimas-salati wa min dhurriyyati, rabbana wa taqabbal du'a. Rabbanagh-fir li wa liwalidayya wa lil-mu'minina yawma yaqumul-hisab", "রব্বিজ্‌‘আল্‌নী মুক্বীমাস় স়লা-তি ওয়া মিঁন যুর্‌রিয়্যাতী, রব্বানা- ওয়া তাক্বব্বাল দু‘আ----’, রব্বানাগ্‌ফির লী ওয়া লিওয়া-লিদাইয়্যা ওয়া লিল মু’মিনীনা ইয়াওমা ইয়াক্বূমুল হ়িসা-ব্",
            "My Lord, make me one who keeps up the prayer, and my offspring too. Our Lord, accept my prayer. Our Lord, forgive me, my parents and the believers on the Day of Reckoning.",
            "হে আমার রব! আমাকে ও আমার বংশধরদের নামাজ কায়েমকারী বানান। হে আমাদের রব! আমার দোয়া কবুল করুন। হে আমাদের রব! হিসাবের দিন আমাকে, আমার মা-বাবাকে ও মুমিনদের ক্ষমা করুন।", "Q14:40-41", ""),
        IslamText("q2127", 2, "That a deed is accepted", "কাজ কবুল হওয়ার জন্য",
            "رَبَّنَا تَقَبَّلْ مِنَّآۖ إِنَّكَ أَنتَ ٱلسَّمِيعُ ٱلْعَلِيمُ",
            "Rabbana taqabbal minna innaka antas-sami'ul-'alim", "রব্বানা- তাক্বব্বাল মিন্না--- ইন্নাকা আঁন্‌তাস সামী‘উল ‘আলীম",
            "Our Lord, accept this from us. You are the All-Hearing, the All-Knowing.",
            "হে আমাদের রব! আমাদের পক্ষ থেকে কবুল করুন। নিশ্চয় আপনি সব শোনেন, সব জানেন।", "Q2:127", ""),
        IslamText("q1810", 2, "For mercy and the right way", "রহমত ও সঠিক পথের জন্য",
            "رَبَّنَآ ءَاتِنَا مِن لَّدُنكَ رَحْمَةࣰ وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدࣰا",
            "Rabbana atina min ladunka rahmatan wa hayyi' lana min amrina rashada", "রব্বানা--- আ-তিনা- মিল লাদুঁন্‌কা রহ়্‌মাতাওঁ ওয়া হাইয়্যি’ লানা- মিন আম্‌রিনা- রশাদা-",
            "Our Lord, grant us mercy from Yourself and guide us rightly in our affair.",
            "হে আমাদের রব! আপনার পক্ষ থেকে আমাদের রহমত দিন এবং আমাদের কাজে সঠিক পথের ব্যবস্থা করে দিন।", "Q18:10", ""),
        IslamText("q2824", 2, "When in need, the dua of Musa", "অভাবের সময়, মূসা (আ.)-এর দোয়া",
            "رَبِّ إِنِّى لِمَآ أَنزَلْتَ إِلَىَّ مِنْ خَيْرࣲ فَقِيرࣱ",
            "Rabbi inni lima anzalta ilayya min khayrin faqir", "রব্বি ইন্নী লিমা--- আঁন্‌জ়াল্‌তা ইলাইয়্যা মিন খইরিঁন ফাক্বীর",
            "My Lord, I am in need of whatever good You send down to me.",
            "হে আমার রব! আপনি আমার প্রতি যে কল্যাণই পাঠান, আমি তার মুখাপেক্ষী।", "Q28:24", ""),
        IslamText("q3173", 2, "Trust in Allah", "আল্লাহর ওপর ভরসা",
            "حَسْبُنَا ٱللَّهُ وَنِعْمَ ٱلْوَكِيلُ",
            "Hasbunallahu wa ni'mal-wakil", "হ়াস্‌বুনাল্ল-হু ওয়া নি‘মাল ওয়াকীল",
            "Allah is enough for us, and He is the best to trust.",
            "আল্লাহই আমাদের জন্য যথেষ্ট, আর তিনি কত উত্তম কর্মবিধায়ক।", "Q3:173", ""),
    )

    private fun duas5() = listOf(
        IslamText("q23118", 2, "For pardon and mercy", "ক্ষমা ও রহমতের জন্য",
            "رَبِّ ٱغْفِرْ وَٱرْحَمْ وَأَنتَ خَيْرُ ٱلرَّـٰحِمِينَ",
            "Rabbigh-fir warham wa anta khayrur-rahimin", "রব্বিগ্‌ফির ওয়ার্‌হ়াম ওয়া আঁন্‌তা খইরুর র-হ়িমীন",
            "My Lord, forgive and have mercy. You are the best of those who show mercy.",
            "হে আমার রব! ক্ষমা করুন ও রহম করুন। আপনি দয়ালুদের মধ্যে সর্বশ্রেষ্ঠ।", "Q23:118", ""),
        IslamText("q5910", 2, "For those who believed before us", "আগের মুমিনদের জন্য",
            "رَبَّنَا ٱغْفِرْ لَنَا وَلِإِخْوَٰنِنَا ٱلَّذِينَ سَبَقُونَا بِٱلْإِيمَٰنِ وَلَا تَجْعَلْ فِى قُلُوبِنَا غِلࣰّا لِّلَّذِينَ ءَامَنُوا۟ رَبَّنَآ إِنَّكَ رَءُوفࣱ رَّحِيمٌ",
            "Rabbanagh-fir lana wa li-ikhwaninal-ladhina sabaquna bil-imani wa la taj'al fi qulubina ghillan lilladhina amanu rabbana innaka ra'ufun rahim", "রব্বানাগ্‌ফির লানা- ওয়া লিইখ্‌ওয়া-নিনাল্লাযীনা সাবাক্বূনা- বিল ঈমা-নি ওয়ালা- তাজ্‌‘আল ফী ক্বুলূবিনা- গিল্লাল লিল্লাযীনা আ-মানূ রব্বানা--- ইন্নাকা রঊফুর রহ়ীম",
            "Our Lord, forgive us and our brothers who believed before us, and put no ill will in our hearts toward those who believe. Our Lord, You are Kind, Merciful.",
            "হে আমাদের রব! আমাদের ও আমাদের সেই ভাইদের ক্ষমা করুন যারা আমাদের আগে ঈমান এনেছে এবং মুমিনদের প্রতি আমাদের অন্তরে কোনো বিদ্বেষ রাখবেন না। হে আমাদের রব! নিশ্চয় আপনি স্নেহশীল, দয়ালু।", "Q59:10", ""),
        IslamText("q2286", 2, "For ease and forgiveness", "সহজতা ও ক্ষমার জন্য",
            "رَبَّنَا لَا تُؤَاخِذْنَآ إِن نَّسِينَآ أَوْ أَخْطَأْنَاۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَآ إِصْرࣰا كَمَا حَمَلْتَهُۥ عَلَى ٱلَّذِينَ مِن قَبْلِنَاۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِۦۖ وَٱعْفُ عَنَّا وَٱغْفِرْ لَنَا وَٱرْحَمْنَآۚ أَنتَ مَوْلَىٰنَا فَٱنصُرْنَا عَلَى ٱلْقَوْمِ ٱلْكَٰفِرِينَ",
            "Rabbana la tu'akhidhna in nasina aw akhta'na, rabbana wa la tahmil 'alayna isran kama hamaltahu 'alal-ladhina min qablina, rabbana wa la tuhammilna ma la taqata lana bih, wa'fu 'anna waghfir lana warhamna, anta mawlana fansurna 'alal-qawmil-kafirin", "রব্বানা- লা- তুআ-খিয্‌না--- ইন নাসীনা--- আও আখ্‌ত্বা’না-, রব্বানা- ওয়ালা- তাহ়্‌মিল ‘আলাইনা--- ইস়্‌রাঁন কামা- হ়ামাল্‌তাহূ ‘আলাল্লাযীনা মিঁন ক্বব্‌লিনা-, রব্বানা- ওয়ালা- তুহ়াম্মিল্‌না- মা- লা- ত্ব-ক্বতা লানা- বিহী ওয়া‘ফু ‘আন্না- ওয়াগ্‌ফির লানা- ওয়ার্‌হ়াম্‌না-, আঁন্‌তা মাওলা-না- ফাঁন্‌স়ুর্‌না- ‘আলাল ক্বওমিল কা-ফিরীন",
            "Our Lord, do not hold us to account if we forget or make a mistake. Our Lord, do not put on us a burden like the one You put on those before us. Our Lord, do not burden us with more than we can bear. Pardon us, forgive us and have mercy on us. You are our Protector, so help us against the disbelieving people.",
            "হে আমাদের রব! আমরা ভুলে গেলে বা ভুল করলে আমাদের পাকড়াও করবেন না। হে আমাদের রব! আমাদের আগের লোকদের ওপর যেমন ভারী বোঝা দিয়েছিলেন, আমাদের ওপর তেমন দেবেন না। হে আমাদের রব! যা বহনের শক্তি আমাদের নেই, তা আমাদের ওপর চাপাবেন না। আমাদের মাফ করুন, ক্ষমা করুন ও রহম করুন। আপনি আমাদের অভিভাবক, তাই কাফির সম্প্রদায়ের বিরুদ্ধে আমাদের সাহায্য করুন।", "Q2:286", ""),
    )

    private fun zikr1() = listOf(
        IslamText("a1", 0, "Astaghfirullah", "আস্তাগফিরুল্লাহ",
            "أَسْتَغْفِرُ اللَّهَ",
            "Astaghfirullah", "আস্‌তাগ্‌ফিরুল্ল-হ",
            "I ask Allah for forgiveness.",
            "আমি আল্লাহর কাছে ক্ষমা চাই।", "M591", "3"),
        IslamText("a2", 0, "Allahumma antas-salam", "আল্লাহুম্মা আংতাস সালাম",
            "اللَّهُمَّ أَنْتَ السَّلاَمُ وَمِنْكَ السَّلاَمُ تَبَارَكْتَ ذَا الْجَلاَلِ وَالإِكْرَامِ",
            "Allahumma antas-salamu wa minkas-salam, tabarakta dhal-jalali wal-ikram", "আল্ল-হুম্মা আঁন্‌তাস সালা-মু ওয়া মিঁন্‌কাস সালা-মু তাবা-রক্‌তা যাল জালা-লি ওয়াল ইক্‌র-ম",
            "O Allah, You are Peace and from You comes peace. Blessed are You, Owner of majesty and honour.",
            "হে আল্লাহ! আপনি শান্তি, আপনার থেকেই শান্তি আসে। আপনি বরকতময়, হে মহিমা ও সম্মানের অধিকারী।", "M591", "1"),
        IslamText("a3", 0, "Subhanallah", "সুবহানাল্লাহ",
            "سُبْحَانَ اللَّهِ",
            "Subhanallah", "সুব্‌হ়া-নাল্ল-হ",
            "Glory be to Allah.",
            "আল্লাহ পবিত্র।", "M597", "33"),
        IslamText("a4", 0, "Alhamdulillah", "আলহামদুলিল্লাহ",
            "الْحَمْدُ لِلَّهِ",
            "Alhamdulillah", "আলহ়াম্‌দু লিল্লা-হ",
            "All praise is for Allah.",
            "সব প্রশংসা আল্লাহর।", "M597", "33"),
        IslamText("a5", 0, "Allahu Akbar", "আল্লাহু আকবার",
            "اللَّهُ أَكْبَرُ",
            "Allahu Akbar", "আল্ল-হু আক্‌বার",
            "Allah is the Greatest.",
            "আল্লাহ সবচেয়ে বড়।", "M597", "33"),
        IslamText("a6", 0, "To make one hundred", "একশ পূর্ণ করতে",
            "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَىْءٍ قَدِيرٌ",
            "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamd, wa huwa 'ala kulli shay'in qadir", "লা--- ইলা-হা ইল্লাল্ল-হু ওয়াহ়্‌দাহূ লা- শারীকা লাহ, লাহুল মুল্‌কু ওয়া লাহুল হ়াম্‌দ্, ওয়া হুওয়া ‘আলা- কুল্লি শাই’ইঁন ক্বদীর",
            "None has the right to be worshipped but Allah alone, with no partner. His is the kingdom and His is the praise, and He has power over all things.",
            "আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই, তিনি এক, তাঁর কোনো শরিক নেই। রাজত্ব তাঁর, প্রশংসাও তাঁর, আর তিনি সবকিছুর ওপর ক্ষমতাবান।", "M597", "1"),
        IslamText("a7", 0, "La mani'a lima a'tayt", "লা মানি‘আ লিমা আ‘ত্বইত",
            "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ، وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَىْءٍ قَدِيرٌ، اللَّهُمَّ لاَ مَانِعَ لِمَا أَعْطَيْتَ، وَلاَ مُعْطِيَ لِمَا مَنَعْتَ، وَلاَ يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ",
            "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamd, wa huwa 'ala kulli shay'in qadir. Allahumma la mani'a lima a'tayt, wa la mu'tiya lima mana't, wa la yanfa'u dhal-jaddi minkal-jadd", "লা--- ইলা-হা ইল্লাল্ল-হু ওয়াহ়্‌দাহূ লা- শারীকা লাহ, লাহুল মুল্‌ক, ওয়া লাহুল হ়াম্‌দ্, ওয়া হুওয়া ‘আলা- কুল্লি শাই’ইঁন ক্বদীর, আল্ল-হুম্মা লা- মা-নি‘আ লিমা--- আ‘ত্বইত, ওয়ালা- মু‘ত্বিয়া লিমা- মানা‘ত, ওয়ালা- ইয়াঁন্‌ফা‘উ যাল জাদ্দি মিঁন্‌কাল জাদ্দ্",
            "None has the right to be worshipped but Allah alone, with no partner. His is the kingdom and His is the praise, and He has power over all things. O Allah, none can hold back what You give and none can give what You hold back, and the wealth of the wealthy cannot help him against You.",
            "আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই, তিনি এক, তাঁর কোনো শরিক নেই। রাজত্ব তাঁর, প্রশংসাও তাঁর, আর তিনি সবকিছুর ওপর ক্ষমতাবান। হে আল্লাহ! আপনি যা দেন তা কেউ আটকাতে পারে না, আপনি যা আটকান তা কেউ দিতে পারে না, আর কোনো ধনীর ধন আপনার কাছে তার উপকারে আসে না।", "B844 M593", "1"),
        IslamText("m1", 1, "The best way to ask forgiveness", "ক্ষমা চাওয়ার সেরা দোয়া",
            "اللَّهُمَّ أَنْتَ رَبِّي، لاَ إِلَهَ إِلاَّ أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَىَّ وَأَبُوءُ لَكَ بِذَنْبِي، فَاغْفِرْ لِي، فَإِنَّهُ لاَ يَغْفِرُ الذُّنُوبَ إِلاَّ أَنْتَ",
            "Allahumma anta rabbi la ilaha illa ant, khalaqtani wa ana 'abduk, wa ana 'ala 'ahdika wa wa'dika mastata't, a'udhu bika min sharri ma sana't, abu'u laka bini'matika 'alayya wa abu'u laka bidhanbi, faghfir li, fa innahu la yaghfirudh-dhunuba illa ant", "আল্ল-হুম্মা আঁন্‌তা রব্বী, লা--- ইলা-হা ইল্লা--- আঁন্‌ত, খলাক্ব্‌তানী ওয়া আনা ‘আব্‌দুক, ওয়া আনা ‘আলা- ‘আহ্‌দিকা ওয়া ওয়া‘দিকা মাস্‌তাত্বা‘ত, আ‘ঊযু বিকা মিঁন শার্‌রি মা- স়না‘ত, আবূ----উ লাকা বিনি‘মাতিকা ‘আলাইয়্যা ওয়া আবূ----উ লাকা বিযাম্‌বী, ফাগ্‌ফির লী, ফা’ইন্নাহূ লা- ইয়াগ্‌ফিরুয যুনূবা ইল্লা--- আঁন্‌ত",
            "O Allah, You are my Lord, none has the right to be worshipped but You. You created me and I am Your servant, and I keep my covenant and promise to You as far as I can. I seek refuge in You from the evil I have done. I admit Your favour upon me and I admit my sin, so forgive me, for none forgives sins but You.",
            "হে আল্লাহ! আপনি আমার রব, আপনি ছাড়া কোনো সত্য ইলাহ নেই। আপনি আমাকে সৃষ্টি করেছেন, আমি আপনার বান্দা। আমি সাধ্যমতো আপনার অঙ্গীকার ও ওয়াদার ওপর আছি। আমি যা করেছি তার অনিষ্ট থেকে আপনার কাছে আশ্রয় চাই। আমার ওপর আপনার নিয়ামত স্বীকার করছি, আমার গুনাহও স্বীকার করছি। আমাকে ক্ষমা করুন, কারণ আপনি ছাড়া কেউ গুনাহ ক্ষমা করে না।", "B6306", "1"),
        IslamText("m2", 1, "Subhanallahi wa bihamdih", "সুবহানাল্লাহি ওয়া বিহামদিহ",
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            "Subhanallahi wa bihamdih", "সুব্‌হ়া-নাল্ল-হি ওয়া বিহ়াম্‌দিহ",
            "Glory and praise be to Allah.",
            "আল্লাহর প্রশংসাসহ তাঁর পবিত্রতা বর্ণনা করি।", "M2692", "100"),
        IslamText("m3", 1, "As many as His creation", "তাঁর সৃষ্টির সমান সংখ্যায়",
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ وَرِضَا نَفْسِهِ وَزِنَةَ عَرْشِهِ وَمِدَادَ كَلِمَاتِهِ",
            "Subhanallahi wa bihamdih, 'adada khalqih, wa rida nafsih, wa zinata 'arshih, wa midada kalimatih", "সুব্‌হ়া-নাল্ল-হি ওয়া বিহ়াম্‌দিহী ‘আদাদা খল্‌ক্বিহী ওয়া রিয্ব- নাফ্‌সিহী ওয়া জ়িনাতা ‘আর্‌শিহী ওয়া মিদা-দা কালিমা-তিহ",
            "Glory and praise be to Allah, as many as His creation, as much as pleases Him, as heavy as His Throne and as much as the ink of His words.",
            "আল্লাহর প্রশংসাসহ তাঁর পবিত্রতা বর্ণনা করি, তাঁর সৃষ্টির সংখ্যার সমান, তাঁর সন্তুষ্টির সমান, তাঁর আরশের ওজনের সমান এবং তাঁর বাণীসমূহের কালির সমান।", "M2726", "3"),
        IslamText("m4", 1, "In the morning", "সকাল হলে",
            "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ",
            "Asbahna wa asbahal-mulku lillah", "আস়্‌বাহ়্‌না- ওয়া আস়্‌বাহ়াল মুল্‌কু লিল্লা-হ",
            "We have reached the morning, and the kingdom belongs to Allah. The rest is as in the evening zikr.",
            "আমরা সকালে উপনীত হয়েছি, আর রাজত্ব আল্লাহরই। বাকিটা সন্ধ্যার জিকিরের মতোই।", "M2723", "1"),
        IslamText("e1", 2, "The best way to ask forgiveness", "ক্ষমা চাওয়ার সেরা দোয়া",
            "اللَّهُمَّ أَنْتَ رَبِّي، لاَ إِلَهَ إِلاَّ أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَىَّ وَأَبُوءُ لَكَ بِذَنْبِي، فَاغْفِرْ لِي، فَإِنَّهُ لاَ يَغْفِرُ الذُّنُوبَ إِلاَّ أَنْتَ",
            "Allahumma anta rabbi la ilaha illa ant, khalaqtani wa ana 'abduk, wa ana 'ala 'ahdika wa wa'dika mastata't, a'udhu bika min sharri ma sana't, abu'u laka bini'matika 'alayya wa abu'u laka bidhanbi, faghfir li, fa innahu la yaghfirudh-dhunuba illa ant", "আল্ল-হুম্মা আঁন্‌তা রব্বী, লা--- ইলা-হা ইল্লা--- আঁন্‌ত, খলাক্ব্‌তানী ওয়া আনা ‘আব্‌দুক, ওয়া আনা ‘আলা- ‘আহ্‌দিকা ওয়া ওয়া‘দিকা মাস্‌তাত্বা‘ত, আ‘ঊযু বিকা মিঁন শার্‌রি মা- স়না‘ত, আবূ----উ লাকা বিনি‘মাতিকা ‘আলাইয়্যা ওয়া আবূ----উ লাকা বিযাম্‌বী, ফাগ্‌ফির লী, ফা’ইন্নাহূ লা- ইয়াগ্‌ফিরুয যুনূবা ইল্লা--- আঁন্‌ত",
            "O Allah, You are my Lord, none has the right to be worshipped but You. You created me and I am Your servant, and I keep my covenant and promise to You as far as I can. I seek refuge in You from the evil I have done. I admit Your favour upon me and I admit my sin, so forgive me, for none forgives sins but You.",
            "হে আল্লাহ! আপনি আমার রব, আপনি ছাড়া কোনো সত্য ইলাহ নেই। আপনি আমাকে সৃষ্টি করেছেন, আমি আপনার বান্দা। আমি সাধ্যমতো আপনার অঙ্গীকার ও ওয়াদার ওপর আছি। আমি যা করেছি তার অনিষ্ট থেকে আপনার কাছে আশ্রয় চাই। আমার ওপর আপনার নিয়ামত স্বীকার করছি, আমার গুনাহও স্বীকার করছি। আমাকে ক্ষমা করুন, কারণ আপনি ছাড়া কেউ গুনাহ ক্ষমা করে না।", "B6306", "1"),
    )

    private fun zikr2() = listOf(
        IslamText("e2", 2, "In the evening", "সন্ধ্যা হলে",
            "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ وَالْحَمْدُ لِلَّهِ لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَىْءٍ قَدِيرٌ رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
            "Amsayna wa amsal-mulku lillah, wal-hamdu lillah, la ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamd, wa huwa 'ala kulli shay'in qadir. Rabbi as'aluka khayra ma fi hadhihil-laylah wa khayra ma ba'daha, wa a'udhu bika min sharri ma fi hadhihil-laylah wa sharri ma ba'daha. Rabbi a'udhu bika minal-kasali wa su'il-kibar. Rabbi a'udhu bika min 'adhabin fin-nar wa 'adhabin fil-qabr", "আম্‌সাইনা- ওয়া আম্‌সাল মুল্‌কু লিল্লা-হ, ওয়াল হ়াম্‌দু লিল্লা-হ, লা--- ইলা-হা ইল্লাল্ল-হু ওয়াহ়্‌দাহূ লা- শারীকা লাহ, লাহুল মুল্‌কু ওয়া লাহুল হ়াম্‌দ্, ওয়া হুওয়া ‘আলা- কুল্লি শাই’ইঁন ক্বদীর, রব্বি আস্‌আলুকা খইরা মা- ফী হা-যিহিল লাইলাতি ওয়া খইরা মা- বা‘দাহা-, ওয়া আ‘ঊযু বিকা মিঁন শার্‌রি মা- ফী হা-যিহিল লাইলাতি ওয়া শার্‌রি মা- বা‘দাহা-, রব্বি আ‘ঊযু বিকা মিনাল কাসালি ওয়া সূ----ইল কিবার, রব্বি আ‘ঊযু বিকা মিন ‘আযা-বিঁন ফিন না-রি ওয়া ‘আযা-বিঁন ফিল ক্বব্‌র",
            "We have reached the evening, and the kingdom belongs to Allah. All praise is for Allah. None has the right to be worshipped but Allah alone, with no partner. His is the kingdom and His is the praise, and He has power over all things. My Lord, I ask You for the good of this night and of what follows it, and I seek refuge in You from its evil and the evil of what follows it. My Lord, I seek refuge in You from laziness and the misery of old age. My Lord, I seek refuge in You from punishment in the Fire and punishment in the grave.",
            "আমরা সন্ধ্যায় উপনীত হয়েছি, আর রাজত্ব আল্লাহরই। সব প্রশংসা আল্লাহর। আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই, তিনি এক, তাঁর কোনো শরিক নেই। রাজত্ব তাঁর, প্রশংসাও তাঁর, আর তিনি সবকিছুর ওপর ক্ষমতাবান। হে আমার রব! আমি আপনার কাছে এই রাতের ও এর পরের কল্যাণ চাই, আর এই রাতের ও এর পরের অনিষ্ট থেকে আপনার আশ্রয় চাই। হে আমার রব! অলসতা ও বার্ধক্যের কষ্ট থেকে আপনার আশ্রয় চাই। হে আমার রব! আগুনের আজাব ও কবরের আজাব থেকে আপনার আশ্রয় চাই।", "M2723", "1"),
        IslamText("e3", 2, "Subhanallahi wa bihamdih", "সুবহানাল্লাহি ওয়া বিহামদিহ",
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            "Subhanallahi wa bihamdih", "সুব্‌হ়া-নাল্ল-হি ওয়া বিহ়াম্‌দিহ",
            "Glory and praise be to Allah.",
            "আল্লাহর প্রশংসাসহ তাঁর পবিত্রতা বর্ণনা করি।", "M2692", "100"),
        IslamText("e4", 2, "Against harm at night", "রাতের অনিষ্ট থেকে",
            "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            "A'udhu bi-kalimatil-lahit-tammati min sharri ma khalaq", "আ‘ঊযু বিকালিমা-তিল্লা-হিত তা----ম্মা-তি মিঁন শার্‌রি মা- খলাক্ব্",
            "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            "আমি আল্লাহর পরিপূর্ণ বাণীসমূহের মাধ্যমে তাঁর সৃষ্টির অনিষ্ট থেকে আশ্রয় চাই।", "M2709", "1"),
        IslamText("e5", 2, "Before sleeping: Subhanallah", "ঘুমানোর আগে: সুবহানাল্লাহ",
            "سُبْحَانَ اللَّهِ",
            "Subhanallah", "সুব্‌হ়া-নাল্ল-হ",
            "Glory be to Allah.",
            "আল্লাহ পবিত্র।", "B3113", "33"),
        IslamText("e6", 2, "Before sleeping: Alhamdulillah", "ঘুমানোর আগে: আলহামদুলিল্লাহ",
            "الْحَمْدُ لِلَّهِ",
            "Alhamdulillah", "আলহ়াম্‌দু লিল্লা-হ",
            "All praise is for Allah.",
            "সব প্রশংসা আল্লাহর।", "B3113", "33"),
        IslamText("e7", 2, "Before sleeping: Allahu Akbar", "ঘুমানোর আগে: আল্লাহু আকবার",
            "اللَّهُ أَكْبَرُ",
            "Allahu Akbar", "আল্ল-হু আক্‌বার",
            "Allah is the Greatest.",
            "আল্লাহ সবচেয়ে বড়।", "B3113", "34"),
        IslamText("t1", 3, "Light on the tongue, heavy on the scale", "জিহ্বায় হালকা, পাল্লায় ভারী",
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
            "Subhanallahi wa bihamdih, subhanallahil-'azim", "সুব্‌হ়া-নাল্ল-হি ওয়া বিহ়াম্‌দিহ, সুব্‌হ়া-নাল্ল-হিল ‘আজ্বীম",
            "Glory and praise be to Allah. Glory be to Allah, the Great.",
            "আল্লাহর প্রশংসাসহ তাঁর পবিত্রতা বর্ণনা করি। মহান আল্লাহ পবিত্র।", "B7563 M2694", ""),
        IslamText("t2", 3, "Dearer than all the sun rises on", "সূর্যের নিচের সবকিছুর চেয়ে প্রিয়",
            "سُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ وَلاَ إِلَهَ إِلاَّ اللَّهُ وَاللَّهُ أَكْبَرُ",
            "Subhanallah, wal-hamdu lillah, wa la ilaha illallah, wallahu akbar", "সুব্‌হ়া-নাল্ল-হি ওয়াল হ়াম্‌দু লিল্লা-হ, ওয়ালা--- ইলা-হা ইল্লাল্ল-হু ওয়াল্ল-হু আক্‌বার",
            "Glory be to Allah, all praise is for Allah, none has the right to be worshipped but Allah, and Allah is the Greatest.",
            "আল্লাহ পবিত্র, সব প্রশংসা আল্লাহর, আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই, আল্লাহ সবচেয়ে বড়।", "M2695", ""),
        IslamText("t3", 3, "A treasure of Paradise", "জান্নাতের ভান্ডার",
            "لاَ حَوْلَ وَلاَ قُوَّةَ إِلاَّ بِاللَّهِ",
            "La hawla wa la quwwata illa billah", "লা- হ়াওলা ওয়ালা- ক্বুওওয়াতা ইল্লা- বিল্লা-হ",
            "There is no might and no power except with Allah.",
            "আল্লাহর সাহায্য ছাড়া কোনো শক্তি ও সামর্থ্য নেই।", "B6384 M2704", ""),
        IslamText("t4", 3, "One hundred times in a day", "দিনে একশ বার",
            "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَىْءٍ قَدِيرٌ",
            "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamd, wa huwa 'ala kulli shay'in qadir", "লা--- ইলা-হা ইল্লাল্ল-হু ওয়াহ়্‌দাহূ লা- শারীকা লাহ, লাহুল মুল্‌কু ওয়া লাহুল হ়াম্‌দ্, ওয়া হুওয়া ‘আলা- কুল্লি শাই’ইঁন ক্বদীর",
            "None has the right to be worshipped but Allah alone, with no partner. His is the kingdom and His is the praise, and He has power over all things.",
            "আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই, তিনি এক, তাঁর কোনো শরিক নেই। রাজত্ব তাঁর, প্রশংসাও তাঁর, আর তিনি সবকিছুর ওপর ক্ষমতাবান।", "B3293 M2691", "100"),
        IslamText("t5", 3, "Asking forgiveness every day", "প্রতিদিন ক্ষমা চাওয়া",
            "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
            "Astaghfirullaha wa atubu ilayh", "আস্‌তাগ্‌ফিরুল্ল-হা ওয়া আতূবু ইলাইহ",
            "I ask Allah for forgiveness and turn to Him. The Prophet ﷺ said this more than seventy times a day.",
            "আমি আল্লাহর কাছে ক্ষমা চাই ও তাঁর দিকে ফিরে আসি। নবী ﷺ দিনে সত্তর বারেরও বেশি এটি বলতেন।", "B6307", "70+"),
        IslamText("t6", 3, "Durood of Ibrahim", "দরুদে ইবরাহীম",
            "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ، وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ، وَعَلَى آلِ مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ، وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ",
            "Allahumma salli 'ala Muhammadin wa 'ala ali Muhammad, kama sallayta 'ala Ibrahima wa 'ala ali Ibrahim, innaka hamidun majid. Allahumma barik 'ala Muhammadin wa 'ala ali Muhammad, kama barakta 'ala Ibrahima wa 'ala ali Ibrahim, innaka hamidun majid", "আল্ল-হুম্মা স়ল্লি ‘আলা- মুহ়াম্মাদ্, ওয়া ‘আলা--- আ-লি মুহ়াম্মাদ্, কামা- স়ল্লাইতা ‘আলা--- ইব্‌র-হীমা ওয়া ‘আলা--- আ-লি ইব্‌র-হীম, ইন্নাকা হ়ামীদুম মাজীদ্, আল্ল-হুম্মা বা-রিক ‘আলা- মুহ়াম্মাদ্, ওয়া ‘আলা--- আ-লি মুহ়াম্মাদ্, কামা- বা-রক্‌তা ‘আলা--- ইব্‌র-হীম, ওয়া ‘আলা--- আ-লি ইব্‌র-হীম, ইন্নাকা হ়ামীদুম মাজীদ্",
            "O Allah, send Your grace on Muhammad and the family of Muhammad, as You sent it on Ibrahim and the family of Ibrahim. You are worthy of praise, full of glory. O Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim. You are worthy of praise, full of glory.",
            "হে আল্লাহ! মুহাম্মাদ ও তাঁর পরিবারের ওপর রহমত পাঠান, যেমন ইবরাহীম ও তাঁর পরিবারের ওপর পাঠিয়েছেন। নিশ্চয় আপনি প্রশংসিত, মহিমান্বিত। হে আল্লাহ! মুহাম্মাদ ও তাঁর পরিবারকে বরকত দিন, যেমন ইবরাহীম ও তাঁর পরিবারকে দিয়েছেন। নিশ্চয় আপনি প্রশংসিত, মহিমান্বিত।", "B3370", ""),
    )
}

/**
 * v0.1.453: search that does not stop at Bangla spelling. Long and short vowels, the three s letters and the two forms of "y", "r"
 * with a dot count as the same, so both common spellings of a surah, a book or a prayer are found.
 */
object BanglaFind {
    private fun same(c: Char): Char = when (c) {
        '\u09C0', '\u09C7' -> '\u09BF'                         // long i, e -> i
        '\u09C2', '\u09CB' -> '\u09C1'                         // long u, o -> u
        '\u099B', '\u09B6', '\u09B7' -> '\u09B8'               // chha, sha, ssa -> sa
        '\u09AF', '\u09DF' -> '\u099C'                         // ya, yya -> ja
        '\u0988', '\u098F' -> '\u0987'                         // the same vowels at the start of a word
        '\u098A', '\u0993' -> '\u0989'
        '\u09DC' -> '\u09A1'
        '\u09DD' -> '\u09A2'
        '\u09A3' -> '\u09A8'                                   // nna -> na
        '\u0981', '\u09BC', '\u09CD', '\'', '\u2018', '\u2019', '-', '\u200C', '\u200D' -> SKIP      // v0.1.456: the sign of the nose too
        else -> c.lowercaseChar()
    }

    private const val SKIP = '\u0000'

    /** The words to look for, ready for [has]. */
    fun key(query: String): String = buildString { query.trim().forEach { c -> same(c).let { if (it != SKIP) append(it) } } }

    /**
     * For names and for the pronunciation: also leaves out the long a, a silent b, the y between two vowels and the h after a last a,
     * which people write in different ways (rahman and raahman, bakara and baqarah, kariya and qari'ah). v0.1.455: w and bh count as b.
     */
    fun name(s: String): String = key(
        s.replace("\u09CD\u09AC", "").replace("\u09CD\u09AF", "").replace("\u09DF", "\u09AF\u09BC")
            .replace("\u0993\u0993\u09AF\u09BC", "\u09AC").replace("\u0993\u09AF\u09BC", "\u09AC").replace("\u0989\u09AF\u09BC", "\u09AC").replace('\u09AD', '\u09AC')
            .replace("\u09AF\u09BC", ""),
    ).let { if (it.endsWith("\u09BE\u09B9") || it.endsWith("\u0986\u09B9")) it.dropLast(1) else it }
        .replace("\u09BE", "").replace("\u0986", "").replace('\u0987', '\u09BF').replace('\u0989', '\u09C1')

    /**
     * v0.1.456: [name] of a pronunciation, and the same once more with the letter Dad as d. The texts write it with the j letter, as the
     * books of tajweed ask, but many people look for "fadl" or "duha".
     */
    fun said(s: String): List<String> = listOf(name(s), name(s.replace("\u09AF\u09CD\u200C\u09AF\u09CD\u09AC", "\u09A6\u09A6").replace("\u09AF\u09CD\u09AC", "\u09A6"))).distinct()

    /** True when [key] is somewhere in [text]. Nothing is copied, so long texts are quick. */
    fun has(text: String, key: String): Boolean {
        if (key.isEmpty()) return false
        for (start in text.indices) {
            if (same(text[start]) != key[0]) continue
            var i = start + 1
            var k = 1
            while (k < key.length && i < text.length) {
                val c = same(text[i++])
                if (c == SKIP) continue
                if (c != key[k]) break
                k++
            }
            if (k == key.length) return true
        }
        return false
    }
}
