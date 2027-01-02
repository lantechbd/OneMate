package com.lantechbd.onemate.engine

/**
 * v0.1.453: one of the names of Allah. [src] is where it stands: "Q59:22" an ayah, or a hadith with its book letter ("M91", see
 * [IslamText.src]). For the names of a hadith its words are kept here; an ayah is read from the Quran text of the app.
 */
class AllahName(
    val arabic: String, val en: String, val bn: String, val meanEn: String, val meanBn: String, val src: String,
    val hadith: String = "", val sayBn: String = "", val textEn: String = "", val textBn: String = "",
    /** v0.1.455: how the name is said when it stands alone, in Bangla letters with every sign of [IslamLessons]. */
    val exact: String = "",
) {
    val fromQuran: Boolean get() = src.startsWith("Q")
}

/**
 * v0.1.453: the names of Allah that stand in the Quran or in a sahih hadith, each with its place; every place was looked up in the
 * text itself. The list that goes with the hadith in Tirmidhi 3507 is weak, so it is not used. The Prophet ﷺ said that Allah has
 * ninety-nine names (Bukhari 7392, Muslim 2677) but no sahih hadith lists them.
 */
object AllahNames {
    val all: List<AllahName> by lazy { first() + second() }

    /** How many of them stand in the Quran; the others come from hadith. */
    val quran: Int get() = all.count { it.fromQuran }

    private fun first() = listOf(
        AllahName("الله", "Allah", "আল্লাহ", "The only true God", "একমাত্র সত্য ইলাহ", "Q2:255", exact = "আল্ল-হ"),
        AllahName("الرَّحْمَٰنُ", "Ar-Rahman", "আর-রহমান", "The Most Merciful", "পরম করুণাময়", "Q59:22", exact = "আর রহ়্‌মা-ন"),
        AllahName("الرَّحِيمُ", "Ar-Rahim", "আর-রহীম", "The Ever Merciful", "অতি দয়ালু", "Q59:22", exact = "আর রহ়ীম"),
        AllahName("الْمَلِكُ", "Al-Malik", "আল-মালিক", "The King", "একচ্ছত্র অধিপতি", "Q59:23", exact = "আল মালিক"),
        AllahName("الْقُدُّوسُ", "Al-Quddus", "আল-ক্বুদ্দূস", "The Most Holy", "অতি পবিত্র", "Q59:23", exact = "আল ক্বুদ্দূস"),
        AllahName("السَّلَامُ", "As-Salam", "আস-সালাম", "The Giver of peace", "শান্তিদাতা", "Q59:23", exact = "আস সালা-ম"),
        AllahName("الْمُؤْمِنُ", "Al-Mu'min", "আল-মু’মিন", "The Giver of safety", "নিরাপত্তাদাতা", "Q59:23", exact = "আল মু’মিন"),
        AllahName("الْمُهَيْمِنُ", "Al-Muhaymin", "আল-মুহাইমিন", "The Guardian over all", "সবকিছুর রক্ষক", "Q59:23", exact = "আল মুহাইমিন"),
        AllahName("الْعَزِيزُ", "Al-'Aziz", "আল-‘আযীয", "The Almighty", "মহাপরাক্রমশালী", "Q59:23", exact = "আল ‘আজ়ীজ়"),
        AllahName("الْجَبَّارُ", "Al-Jabbar", "আল-জাব্বার", "The Compeller", "মহাপ্রতাপশালী", "Q59:23", exact = "আল জাব্বা-র"),
        AllahName("الْمُتَكَبِّرُ", "Al-Mutakabbir", "আল-মুতাকাব্বির", "The Supremely Great", "অতীব মহিমান্বিত", "Q59:23", exact = "আল মুতাকাব্বির"),
        AllahName("الْخَالِقُ", "Al-Khaliq", "আল-খালিক্ব", "The Creator", "সৃষ্টিকর্তা", "Q59:24", exact = "আল খ-লিক্ব্"),
        AllahName("الْبَارِئُ", "Al-Bari'", "আল-বারি’", "The Maker", "উদ্ভাবনকর্তা", "Q59:24", exact = "আল বা-রি’"),
        AllahName("الْمُصَوِّرُ", "Al-Musawwir", "আল-মুসাওওয়ির", "The Fashioner", "আকৃতিদানকারী", "Q59:24", exact = "আল মুস়াওওয়ির"),
        AllahName("الْحَكِيمُ", "Al-Hakim", "আল-হাকীম", "The All-Wise", "প্রজ্ঞাময়", "Q59:24", exact = "আল হ়াকীম"),
        AllahName("الْأَوَّلُ", "Al-Awwal", "আল-আওওয়াল", "The First", "প্রথম, যাঁর আগে কিছু নেই", "Q57:3", exact = "আল আওওয়াল"),
        AllahName("الْآخِرُ", "Al-Akhir", "আল-আখির", "The Last", "শেষ, যাঁর পরে কিছু নেই", "Q57:3", exact = "আল আ-খির"),
        AllahName("الظَّاهِرُ", "Az-Zahir", "আয-যাহির", "The One above all", "সবার উপরে যিনি", "Q57:3", exact = "আজ জ্ব-হির"),
        AllahName("الْبَاطِنُ", "Al-Batin", "আল-বাত্বিন", "The One nearest to all", "সবার নিকটে যিনি", "Q57:3", exact = "আল বা-ত্বিন"),
        AllahName("الْحَيُّ", "Al-Hayy", "আল-হাইয়ু", "The Ever-Living", "চিরঞ্জীব", "Q2:255", exact = "আল হ়াইয়্যু"),
        AllahName("الْقَيُّومُ", "Al-Qayyum", "আল-ক্বইয়্যূম", "The Sustainer of all", "সবকিছুর ধারক", "Q2:255", exact = "আল ক্বইয়্যূম"),
        AllahName("الْعَلِيُّ", "Al-'Aliyy", "আল-‘আলী", "The Most High", "সুউচ্চ", "Q2:255", exact = "আল ‘আলী"),
        AllahName("الْعَظِيمُ", "Al-'Azim", "আল-‘আযীম", "The Most Great", "মহান", "Q2:255", exact = "আল ‘আজ্বীম"),
        AllahName("الْإِلَٰهُ", "Al-Ilah", "আল-ইলাহ", "The God who is worshipped", "ইবাদতের একমাত্র যোগ্য", "Q2:163", exact = "আল ইলা-হ"),
        AllahName("الْوَاحِدُ", "Al-Wahid", "আল-ওয়াহিদ", "The One", "এক", "Q13:16", exact = "আল ওয়া-হ়িদ্"),
        AllahName("الْقَهَّارُ", "Al-Qahhar", "আল-ক্বহহার", "The Subduer", "প্রবল প্রতাপশালী", "Q13:16", exact = "আল ক্বহ্‌হা-র"),
        AllahName("الْأَحَدُ", "Al-Ahad", "আল-আহাদ", "The Only One", "একক, অদ্বিতীয়", "Q112:1", exact = "আল আহ়াদ্"),
        AllahName("الصَّمَدُ", "As-Samad", "আস-সমাদ", "The One all depend on", "সবাই যাঁর মুখাপেক্ষী", "Q112:2", exact = "আস় স়মাদ্"),
        AllahName("الْأَعْلَى", "Al-A'la", "আল-আ‘লা", "The Highest", "সর্বোচ্চ", "Q87:1", exact = "আল আ‘লা-"),
        AllahName("الْأَكْرَمُ", "Al-Akram", "আল-আকরাম", "The Most Generous", "সবচেয়ে মহানুভব", "Q96:3", exact = "আল আক্‌রম"),
        AllahName("الْبَرُّ", "Al-Barr", "আল-বার্‌র", "The Kind", "পরম অনুগ্রহকারী", "Q52:28", exact = "আল বার্‌র্"),
        AllahName("السَّمِيعُ", "As-Sami'", "আস-সামী‘", "The All-Hearing", "সর্বশ্রোতা", "Q42:11", exact = "আস সামী‘"),
        AllahName("الْبَصِيرُ", "Al-Basir", "আল-বাসীর", "The All-Seeing", "সর্বদ্রষ্টা", "Q42:11", exact = "আল বাস়ীর"),
        AllahName("التَّوَّابُ", "At-Tawwab", "আত-তাওওয়াব", "The Accepter of repentance", "তওবা কবুলকারী", "Q2:37", exact = "আত তাওওয়া-ব্"),
        AllahName("الْحَافِظُ", "Al-Haafiz", "আল-হাফিয", "The Protector", "হেফাজতকারী", "Q12:64", exact = "আল হ়া-ফিজ্ব"),
        AllahName("الْحَسِيبُ", "Al-Hasib", "আল-হাসীব", "The Reckoner", "হিসাব গ্রহণকারী", "Q4:6", exact = "আল হ়াসীব্"),
        AllahName("الْحَفِيظُ", "Al-Hafeez", "আল-হাফীয", "The Preserver", "সবকিছুর সংরক্ষক", "Q11:57", exact = "আল হ়াফীজ্ব"),
        AllahName("الْحَفِيُّ", "Al-Hafiyy", "আল-হাফী", "The Ever Gracious", "অতি মেহেরবান", "Q19:47", exact = "আল হ়াফী"),
        AllahName("الْحَقُّ", "Al-Haqq", "আল-হাক্ক্ব", "The Truth", "পরম সত্য", "Q24:25", exact = "আল হ়াক্‌ক্ব্"),
        AllahName("الْمُبِينُ", "Al-Mubin", "আল-মুবীন", "The One who makes clear", "সত্যের স্পষ্ট প্রকাশকারী", "Q24:25", exact = "আল মুবীন"),
        AllahName("الْحَلِيمُ", "Al-Halim", "আল-হালীম", "The Forbearing", "পরম সহনশীল", "Q2:235", exact = "আল হ়ালীম"),
        AllahName("الْحَمِيدُ", "Al-Hamid", "আল-হামীদ", "The Praiseworthy", "চির প্রশংসিত", "Q31:26", exact = "আল হ়ামীদ্"),
        AllahName("الْخَبِيرُ", "Al-Khabir", "আল-খবীর", "The All-Aware", "সব বিষয়ে অবহিত", "Q6:18", exact = "আল খবীর"),
        AllahName("الْخَلَّاقُ", "Al-Khallaq", "আল-খল্লাক্ব", "The Supreme Creator", "মহাস্রষ্টা", "Q15:86", exact = "আল খল্লা-ক্ব্"),
        AllahName("الرَّءُوفُ", "Ar-Ra'uf", "আর-রঊফ", "The Most Kind", "পরম স্নেহশীল", "Q24:20", exact = "আর রঊফ"),
        AllahName("الرَّزَّاقُ", "Ar-Razzaq", "আর-রযযাক্ব", "The Provider", "রিজিকদাতা", "Q51:58", exact = "আর রজ়্‌জ়া-ক্ব্"),
        AllahName("الْقَوِيُّ", "Al-Qawiyy", "আল-ক্বওয়ী", "The Strong", "মহাশক্তিধর", "Q11:66", exact = "আল ক্বওয়ী"),
        AllahName("الْمَتِينُ", "Al-Matin", "আল-মাতীন", "The Firm", "অটল শক্তির অধিকারী", "Q51:58", exact = "আল মাতীন"),
        AllahName("الرَّقِيبُ", "Ar-Raqib", "আর-রক্বীব", "The Watchful", "সদা পর্যবেক্ষক", "Q4:1", exact = "আর রক্বীব্"),
    )

    private fun second() = listOf(
        AllahName("الشَّاكِرُ", "Ash-Shakir", "আশ-শাকির", "The Rewarder of good", "সৎকাজের পুরস্কারদাতা", "Q4:147", exact = "আশ শা-কির"),
        AllahName("الشَّكُورُ", "Ash-Shakur", "আশ-শাকূর", "The Most Appreciative", "অল্প কাজেও বড় প্রতিদানকারী", "Q35:30", exact = "আশ শাকূর"),
        AllahName("الشَّهِيدُ", "Ash-Shahid", "আশ-শাহীদ", "The Witness", "সবকিছুর সাক্ষী", "Q22:17", exact = "আশ শাহীদ্"),
        AllahName("الْعَالِمُ", "Al-'Aalim", "আল-‘আলিম", "The Knower of the unseen", "দৃশ্য ও অদৃশ্যের জ্ঞানী", "Q6:73", exact = "আল ‘আ-লিম"),
        AllahName("الْعَفُوُّ", "Al-'Afuww", "আল-‘আফুউ", "The Pardoner", "মার্জনাকারী", "Q4:149", exact = "আল ‘আফুওওয়ু"),
        AllahName("الْعَلِيمُ", "Al-'Aleem", "আল-‘আলীম", "The All-Knowing", "সর্বজ্ঞ", "Q2:32", exact = "আল ‘আলীম"),
        AllahName("الْغَفَّارُ", "Al-Ghaffar", "আল-গফফার", "The Ever Forgiving", "বারবার ক্ষমাকারী", "Q38:66", exact = "আল গফ্‌ফা-র"),
        AllahName("الْغَفُورُ", "Al-Ghafur", "আল-গফূর", "The Most Forgiving", "পরম ক্ষমাশীল", "Q15:49", exact = "আল গফূর"),
        AllahName("الْغَنِيُّ", "Al-Ghaniyy", "আল-গনী", "The Free of all need", "অভাবমুক্ত", "Q35:15", exact = "আল গনী"),
        AllahName("الْفَتَّاحُ", "Al-Fattah", "আল-ফাত্তাহ", "The Best of judges", "শ্রেষ্ঠ ফয়সালাকারী", "Q34:26", exact = "আল ফাত্তা-হ়"),
        AllahName("الْقَادِرُ", "Al-Qaadir", "আল-ক্বাদির", "The Able", "সবকিছুতে সক্ষম", "Q6:65", exact = "আল ক্ব-দির"),
        AllahName("الْقَاهِرُ", "Al-Qahir", "আল-ক্বাহির", "The Dominant over His servants", "বান্দাদের ওপর ক্ষমতাবান", "Q6:18", exact = "আল ক্ব-হির"),
        AllahName("الْقَدِيرُ", "Al-Qadeer", "আল-ক্বদীর", "The All-Powerful", "সর্বশক্তিমান", "Q30:54", exact = "আল ক্বদীর"),
        AllahName("الْقَرِيبُ", "Al-Qarib", "আল-ক্বরীব", "The Near", "অতি নিকটে যিনি", "Q11:61", exact = "আল ক্বরীব্"),
        AllahName("الْمُجِيبُ", "Al-Mujib", "আল-মুজীব", "The One who answers", "ডাকে সাড়াদানকারী", "Q11:61", exact = "আল মুজীব্"),
        AllahName("الْكَبِيرُ", "Al-Kabir", "আল-কাবীর", "The Greatest", "সবচেয়ে বড়", "Q13:9", exact = "আল কাবীর"),
        AllahName("الْمُتَعَالِ", "Al-Muta'al", "আল-মুতা‘আল", "The Most Exalted", "সর্বোচ্চ মর্যাদার অধিকারী", "Q13:9", exact = "আল মুতা‘আ-ল"),
        AllahName("الْكَرِيمُ", "Al-Karim", "আল-কারীম", "The Generous", "মহানুভব", "Q82:6", exact = "আল কারীম"),
        AllahName("اللَّطِيفُ", "Al-Latif", "আল-লাত্বীফ", "The Subtle and Kind", "সূক্ষ্মদর্শী ও দয়ালু", "Q6:103", exact = "আল লাত্বীফ"),
        AllahName("الْمَجِيدُ", "Al-Majid", "আল-মাজীদ", "The Glorious", "মহিমান্বিত", "Q11:73", exact = "আল মাজীদ্"),
        AllahName("الْمُحِيطُ", "Al-Muhit", "আল-মুহীত্ব", "The All-Encompassing", "সবকিছু পরিবেষ্টনকারী", "Q41:54", exact = "আল মুহ়ীত্ব্"),
        AllahName("الْمَلِيكُ", "Al-Maleek", "আল-মালীক", "The Sovereign", "মহা অধিপতি", "Q54:55", exact = "আল মালীক"),
        AllahName("الْمُقْتَدِرُ", "Al-Muqtadir", "আল-মুক্বতাদির", "The Perfect in power", "পূর্ণ ক্ষমতাবান", "Q54:55", exact = "আল মুক্ব্‌তাদির"),
        AllahName("الْمُقِيتُ", "Al-Muqit", "আল-মুক্বীত", "The Keeper of all things", "সবকিছুর তত্ত্বাবধায়ক", "Q4:85", exact = "আল মুক্বীত"),
        AllahName("الْمَوْلَى", "Al-Mawla", "আল-মাওলা", "The Protector", "অভিভাবক", "Q8:40", exact = "আল মাওলা-"),
        AllahName("النَّصِيرُ", "An-Nasir", "আন-নাসীর", "The Helper", "সাহায্যকারী", "Q8:40", exact = "আন নাস়ীর"),
        AllahName("الْوَارِثُ", "Al-Warith", "আল-ওয়ারিছ", "The One who remains after all", "সবকিছুর চূড়ান্ত মালিক", "Q15:23", exact = "আল ওয়া-রিছ"),
        AllahName("الْوَاسِعُ", "Al-Wasi'", "আল-ওয়াসি‘", "The All-Embracing", "প্রাচুর্যময়", "Q2:115", exact = "আল ওয়া-সি‘"),
        AllahName("الْوَدُودُ", "Al-Wadud", "আল-ওয়াদূদ", "The Loving", "পরম স্নেহময়", "Q11:90", exact = "আল ওয়াদূদ্"),
        AllahName("الْوَكِيلُ", "Al-Wakil", "আল-ওয়াকীল", "The Trustee of all affairs", "কর্মবিধায়ক", "Q3:173", exact = "আল ওয়াকীল"),
        AllahName("الْوَلِيُّ", "Al-Waliyy", "আল-ওয়ালী", "The Guardian of the believers", "মুমিনদের অভিভাবক", "Q42:28", exact = "আল ওয়ালী"),
        AllahName("الْوَهَّابُ", "Al-Wahhab", "আল-ওয়াহহাব", "The Giver of gifts", "মহান দাতা", "Q3:8", exact = "আল ওয়াহ্‌হা-ব্"),
        AllahName("الرَّبُّ", "Ar-Rabb", "আর-রব্ব", "The Lord", "প্রতিপালক", "M479", "فَأَمَّا الرُّكُوعُ فَعَظِّمُوا فِيهِ الرَّبَّ عَزَّ وَجَلَّ", "ফাআম্মার রুকূ‘উ ফা‘আজ্‌জ্বিমূ ফীহির রব্বা ‘আজ়্‌জ়া ওয়া জাল্ল্", "In bowing, glorify the Lord, the Mighty and Majestic.", "রুকুতে মহান রবের মহত্ত্ব বর্ণনা করো।", exact = "আর রব্ব্"),
        AllahName("الْجَمِيلُ", "Al-Jamil", "আল-জামীল", "The Beautiful", "সুন্দর", "M91", "إِنَّ اللَّهَ جَمِيلٌ يُحِبُّ الْجَمَالَ", "ইন্নাল্ল-হা জামীলুইঁ ইউহ়িব্বুল জামা-ল", "Allah is beautiful and loves beauty.", "নিশ্চয় আল্লাহ সুন্দর, তিনি সৌন্দর্য ভালোবাসেন।", exact = "আল জামীল"),
        AllahName("الرَّفِيقُ", "Ar-Rafiq", "আর-রফীক্ব", "The Gentle", "কোমল", "M2593", "إِنَّ اللَّهَ رَفِيقٌ يُحِبُّ الرِّفْقَ", "ইন্নাল্ল-হা রফীক্বুইঁ ইউহ়িব্বুর রিফ্‌ক্ব্", "Allah is gentle and loves gentleness.", "নিশ্চয় আল্লাহ কোমল, তিনি কোমলতা ভালোবাসেন।", exact = "আর রফীক্ব্"),
        AllahName("السُّبُّوحُ", "As-Subbuh", "আস-সুব্বূহ", "The One free of every fault", "সব ত্রুটি থেকে মুক্ত", "M487", "سُبُّوحٌ قُدُّوسٌ رَبُّ الْمَلاَئِكَةِ وَالرُّوحِ", "সুব্বূহ়ুঁন ক্বুদ্দূসুর রব্বুল মালা----ইকাতি ওয়ার রূহ়", "Free of every fault, Most Holy, Lord of the angels and the Spirit. The Prophet ﷺ said this in bowing and prostration.", "সব ত্রুটি থেকে মুক্ত, অতি পবিত্র, ফেরেশতা ও রূহের রব। নবী ﷺ রুকু ও সিজদায় এটি বলতেন।", exact = "আস সুব্বূহ়"),
        AllahName("الطَّيِّبُ", "At-Tayyib", "আত-ত্বইয়্যিব", "The Pure", "পবিত্র", "M1015", "إِنَّ اللَّهَ طَيِّبٌ لاَ يَقْبَلُ إِلاَّ طَيِّبًا", "ইন্নাল্ল-হা ত্বইয়্যিবুল লা- ইয়াক্ব্‌বালু ইল্লা- ত্বইয়্যিবা-", "Allah is pure and accepts only what is pure.", "নিশ্চয় আল্লাহ পবিত্র, তিনি পবিত্র ছাড়া কিছু কবুল করেন না।", exact = "আত ত্বইয়্যিব্"),
        AllahName("الْوِتْرُ", "Al-Witr", "আল-ওয়িতর", "The Single One", "বেজোড়, একক", "M2677", "إِنَّ اللَّهَ وِتْرٌ يُحِبُّ الْوِتْرَ", "ইন্নাল্ল-হা ওয়িত্‌রুইঁ ইউহ়িব্বুল ওয়িত্‌র", "Allah is One and loves what is odd in number.", "নিশ্চয় আল্লাহ বেজোড়, তিনি বেজোড় ভালোবাসেন।", exact = "আল ওয়িত্‌র"),
        AllahName("الشَّافِي", "Ash-Shafi", "আশ-শাফী", "The Healer", "আরোগ্যদাতা", "B5742", "اشْفِ أَنْتَ الشَّافِي لاَ شَافِيَ إِلاَّ أَنْتَ", "ইশ্‌ফি আঁন্‌তাশ শা-ফী লা- শা-ফিয়া ইল্লা--- আঁন্‌ত", "Heal, You are the Healer, there is no healer but You.", "আরোগ্য দিন, আপনিই আরোগ্যদাতা, আপনি ছাড়া কোনো আরোগ্যদাতা নেই।", exact = "আশ শা-ফী"),
        AllahName("الْمُقَدِّمُ", "Al-Muqaddim", "আল-মুক্বাদ্দিম", "The One who brings forward", "এগিয়ে দেন যিনি", "B1120", "أَنْتَ الْمُقَدِّمُ وَأَنْتَ الْمُؤَخِّرُ", "আঁন্‌তাল মুক্বদ্দিমু ওয়া আঁন্‌তাল মুআখ্‌খির", "You are the One who brings forward and the One who puts back.", "আপনিই এগিয়ে দেন, আপনিই পিছিয়ে দেন।", exact = "আল মুক্বদ্দিম"),
        AllahName("الْمُؤَخِّرُ", "Al-Mu'akhkhir", "আল-মুআখখির", "The One who puts back", "পিছিয়ে দেন যিনি", "B1120", "أَنْتَ الْمُقَدِّمُ وَأَنْتَ الْمُؤَخِّرُ", "আঁন্‌তাল মুক্বদ্দিমু ওয়া আঁন্‌তাল মুআখ্‌খির", "You are the One who brings forward and the One who puts back.", "আপনিই এগিয়ে দেন, আপনিই পিছিয়ে দেন।", exact = "আল মুআখ্‌খির"),
        AllahName("الْمُعْطِي", "Al-Mu'ti", "আল-মু‘ত্বী", "The Giver", "দাতা", "B3116", "وَاللَّهُ الْمُعْطِي وَأَنَا الْقَاسِمُ", "ওয়াল্ল-হুল মু‘ত্বী ওয়া আনাল ক্ব-সিম", "Allah is the Giver, and I only share out.", "আল্লাহই দাতা, আর আমি শুধু বণ্টনকারী।", exact = "আল মু‘ত্বী"),
        AllahName("الْحَكَمُ", "Al-Hakam", "আল-হাকাম", "The Judge", "চূড়ান্ত বিচারক", "D4955", "إِنَّ اللَّهَ هُوَ الْحَكَمُ", "ইন্নাল্ল-হা হুওয়াল হ়াকাম", "Allah is the Judge.", "নিশ্চয় আল্লাহই চূড়ান্ত বিচারক।", exact = "আল হ়াকাম"),
        AllahName("الْحَيِيُّ", "Al-Hayiyy", "আল-হায়ী", "The Modest", "লজ্জাশীল", "D4012", "إِنَّ اللَّهَ عَزَّ وَجَلَّ حَيِيٌّ سِتِّيرٌ يُحِبُّ الْحَيَاءَ وَالسَّتْرَ", "ইন্নাল্ল-হা ‘আজ়্‌জ়া ওয়া জাল্লা হ়ায়িয়্যুঁন সিত্তীরুইঁ ইউহ়িব্বুল হ়ায়া----আ ওয়াস সাত্‌র", "Allah is modest and covers faults; He loves modesty and covering.", "নিশ্চয় মহান আল্লাহ লজ্জাশীল ও দোষ গোপনকারী। তিনি লজ্জা ও পর্দা ভালোবাসেন।", exact = "আল হ়ায়ী"),
        AllahName("السِّتِّيرُ", "As-Sittir", "আস-সিত্তীর", "The One who covers faults", "দোষ গোপনকারী", "D4012", "إِنَّ اللَّهَ عَزَّ وَجَلَّ حَيِيٌّ سِتِّيرٌ يُحِبُّ الْحَيَاءَ وَالسَّتْرَ", "ইন্নাল্ল-হা ‘আজ়্‌জ়া ওয়া জাল্লা হ়ায়িয়্যুঁন সিত্তীরুইঁ ইউহ়িব্বুল হ়ায়া----আ ওয়াস সাত্‌র", "Allah is modest and covers faults; He loves modesty and covering.", "নিশ্চয় মহান আল্লাহ লজ্জাশীল ও দোষ গোপনকারী। তিনি লজ্জা ও পর্দা ভালোবাসেন।", exact = "আস সিত্তীর"),
        AllahName("السَّيِّدُ", "As-Sayyid", "আস-সাইয়্যিদ", "The Master", "প্রভু", "D4806", "السَّيِّدُ اللَّهُ", "আস সাইয়্যিদুল্ল-হ", "The Master is Allah.", "প্রভু তো আল্লাহই।", exact = "আস সাইয়্যিদ্"),
        AllahName("الْقَابِضُ", "Al-Qabid", "আল-ক্বাবিয", "The One who withholds", "সংকুচিতকারী", "D3451", "إِنَّ اللَّهَ هُوَ الْمُسَعِّرُ الْقَابِضُ الْبَاسِطُ الرَّازِقُ", "ইন্নাল্ল-হা হুওয়াল মুসা‘‘ইরুল ক্ব-বিয্বুল বা-সিত্বুর র-জ়িক্ব্", "It is Allah who sets prices, who withholds, gives amply and provides.", "নিশ্চয় আল্লাহই মূল্য নির্ধারণ করেন, তিনিই সংকুচিত করেন, প্রশস্ত করেন ও রিজিক দেন।", exact = "আল ক্ব-বিয্ব"),
        AllahName("الْبَاسِطُ", "Al-Basit", "আল-বাসিত্ব", "The One who gives amply", "প্রশস্তকারী", "D3451", "إِنَّ اللَّهَ هُوَ الْمُسَعِّرُ الْقَابِضُ الْبَاسِطُ الرَّازِقُ", "ইন্নাল্ল-হা হুওয়াল মুসা‘‘ইরুল ক্ব-বিয্বুল বা-সিত্বুর র-জ়িক্ব্", "It is Allah who sets prices, who withholds, gives amply and provides.", "নিশ্চয় আল্লাহই মূল্য নির্ধারণ করেন, তিনিই সংকুচিত করেন, প্রশস্ত করেন ও রিজিক দেন।", exact = "আল বা-সিত্ব্"),
        AllahName("الْمَنَّانُ", "Al-Mannan", "আল-মান্নান", "The Bestower of favours", "পরম অনুগ্রহদাতা", "D1495", "لاَ إِلَهَ إِلاَّ أَنْتَ الْمَنَّانُ بَدِيعُ السَّمَوَاتِ وَالأَرْضِ", "লা--- ইলা-হা ইল্লা--- আঁন্‌তাল মান্না-নু বাদী‘উস সামা-ওয়া-তি ওয়াল আর্‌য্ব", "None is worthy of worship but You, the Bestower of favours, the Originator of the heavens and the earth.", "আপনি ছাড়া কোনো সত্য ইলাহ নেই, আপনি পরম অনুগ্রহদাতা, আসমান ও জমিনের স্রষ্টা।", exact = "আল মান্না-ন"),
    )
}
