package com.lantechbd.onemate.engine

/**
 * v0.1.453: one step of a lesson. [src] is where it comes from (see [IslamText.src]); the words that are said have their Arabic, how
 * to say them and the meaning. [link] opens a longer text of the app: "d:opening" a dua, "surah:1:1" a surah.
 */
class LessonStep(
    val en: String, val bn: String, val textEn: String, val textBn: String, val src: String, val arabic: String = "", val sayEn: String = "",
    val sayBn: String = "", val meanEn: String = "", val meanBn: String = "", val link: String = "",
)

/** One tab of a lesson. */
class LessonPart(val en: String, val bn: String, val steps: List<LessonStep>)

/**
 * v0.1.453: learn the prayer, wudu, the night prayer, hajj and umrah. The owner's rule: only the Quran and sahih hadith. Every source
 * number was looked up in the hadith text itself.
 */
object IslamLessons {
    val parts: Map<String, List<LessonPart>> by lazy {
        mapOf("learn" to prayer(), "wudu" to wudu(), "night" to night(), "hajj" to hajj())
    }

    private fun prayer() = listOf(
        LessonPart("Step by step", "ধাপে ধাপে", prayer1()),
        LessonPart("Rakats", "রাকাত", prayer2()),
    )

    private fun prayer1() = listOf(
        LessonStep("Face the Qibla", "কিবলার দিকে দাঁড়ান", "With wudu, stand facing the Qibla. One who cannot stand prays sitting, and if not that, lying on the side.",
            "অজু করে কিবলার দিকে মুখ করে দাঁড়ান। দাঁড়াতে না পারলে বসে, তা-ও না পারলে কাত হয়ে শুয়ে পড়ুন।", "B6251 B1117"),
        LessonStep("Intention", "নিয়ত", "Know in your heart which prayer you are praying. The intention is in the heart.",
            "কোন নামাজ পড়ছেন তা মনে স্থির করুন। নিয়ত মনের কাজ।", "B1"),
        LessonStep("The first takbir", "তাকবিরে তাহরিমা", "Say it and raise both hands to the shoulders.",
            "দুই হাত কাঁধ পর্যন্ত তুলে বলুন।", "B735 M390",
            "اللَّهُ أَكْبَرُ", "Allahu akbar", "আল্ল-হু আক্‌বার",
            "Allah is the Greatest.", "আল্লাহ সবচেয়ে বড়।"),
        LessonStep("Right hand over left", "ডান হাত বাঁ হাতের ওপর", "Put the right hand on the left forearm and stand calmly.",
            "ডান হাত বাঁ হাতের বাহুর ওপর রাখুন, শান্ত হয়ে দাঁড়ান।", "B740"),
        LessonStep("The opening dua", "শুরুর দোয়া", "Say it quietly in the first rakat.",
            "প্রথম রাকাতে মনে মনে পড়ুন।", "B744 M598", link = "d:opening"),
        LessonStep("Refuge from Satan", "আউযুবিল্লাহ", "Before reading the Quran, ask Allah for refuge.",
            "কুরআন পড়ার আগে আল্লাহর কাছে আশ্রয় চান।", "Q16:98",
            "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ", "A'udhu billahi minash-shaytanir-rajim", "আ‘ঊযু বিল্লা-হি মিনাশ শাইত্ব-নির রজীম",
            "I seek refuge in Allah from the outcast Satan.", "বিতাড়িত শয়তান থেকে আল্লাহর কাছে আশ্রয় চাই।"),
        LessonStep("Surah al-Fatihah", "সূরা ফাতিহা", "Read it in every rakat. There is no prayer without it.",
            "প্রতি রাকাতে পড়ুন। এটি ছাড়া নামাজ হয় না।", "B756 M394", link = "surah:1:1"),
        LessonStep("Amin", "আমীন", "Say Amin after al-Fatihah.",
            "ফাতিহা শেষে আমীন বলুন।", "B780 M410",
            "آمِينَ", "Amin", "আ-মীন",
            "O Allah, accept.", "হে আল্লাহ! কবুল করুন।"),
        LessonStep("Another surah", "আরেকটি সূরা", "In the first two rakats read another surah or some ayahs. In the last two, al-Fatihah is enough.",
            "প্রথম দুই রাকাতে আরেকটি সূরা বা কিছু আয়াত পড়ুন। শেষের রাকাতগুলোতে শুধু ফাতিহা।", "B776 M451", link = "surah:112:1"),
        LessonStep("Ruku", "রুকু", "Say Allahu akbar, raise the hands and bow. Hold the knees and keep the back straight.",
            "আল্লাহু আকবার বলে দুই হাত তুলে রুকুতে যান। দুই হাঁটু ধরুন, পিঠ সোজা রাখুন।", "B735 B828 M772",
            "سُبْحَانَ رَبِّيَ الْعَظِيمِ", "Subhana rabbiyal-'azim", "সুব্‌হ়া-না রব্বিয়াল ‘আজ্বীম",
            "Glory to my Lord, the Most Great.", "আমার মহান রবের পবিত্রতা বর্ণনা করছি।"),
        LessonStep("Rising from ruku", "রুকু থেকে ওঠা", "Raise the hands while rising and stand up straight.",
            "উঠতে উঠতে বলুন, দুই হাত তুলুন এবং সোজা হয়ে দাঁড়ান।", "B735 B789",
            "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ، رَبَّنَا وَلَكَ الْحَمْدُ", "Sami'allahu liman hamidah, rabbana wa lakal-hamd", "সামি‘আল্ল-হু লিমান হ়ামিদাহ, রব্বানা- ওয়া লাকাল হ়াম্‌দ্",
            "Allah hears the one who praises Him. Our Lord, all praise is Yours.", "আল্লাহ তার কথা শোনেন, যে তাঁর প্রশংসা করে। হে আমাদের রব! সব প্রশংসা আপনারই।"),
        LessonStep("Sajda", "সিজদা", "Say Allahu akbar and go down on seven parts: forehead with nose, two hands, two knees and the toes of both feet. Keep the forearms off the ground.",
            "আল্লাহু আকবার বলে সাত অঙ্গে সিজদা করুন: নাকসহ কপাল, দুই হাত, দুই হাঁটু ও দুই পায়ের আঙুল। কনুই মাটিতে বিছাবেন না।", "B812 B822 M772",
            "سُبْحَانَ رَبِّيَ الأَعْلَى", "Subhana rabbiyal-a'la", "সুব্‌হ়া-না রব্বিয়াল আ‘লা-",
            "Glory to my Lord, the Most High.", "আমার সর্বোচ্চ রবের পবিত্রতা বর্ণনা করছি।"),
        LessonStep("Sitting between the two sajdas", "দুই সিজদার মাঝে বসা", "Sit calmly, say this, then make the second sajda like the first.",
            "শান্ত হয়ে বসে এটি বলুন, তারপর একইভাবে দ্বিতীয় সিজদা করুন।", "B757 D874",
            "رَبِّ اغْفِرْ لِي", "Rabbighfir li", "রব্বিগ্‌ফির লী",
            "My Lord, forgive me.", "হে আমার রব! আমাকে ক্ষমা করুন।"),
        LessonStep("The second rakat", "দ্বিতীয় রাকাত", "Stand up and do the same again, without the opening dua.",
            "উঠে দাঁড়িয়ে একইভাবে দ্বিতীয় রাকাত পড়ুন। শুরুর দোয়াটি আর লাগবে না।", "B757"),
        LessonStep("Tashahhud", "তাশাহহুদ", "After two rakats sit, raise the forefinger of the right hand and read the tashahhud.",
            "দুই রাকাতের পর বসে ডান হাতের শাহাদাত আঙুল তুলে তাশাহহুদ পড়ুন।", "B831 M402 M580", link = "d:tashahhud"),
        LessonStep("Durood", "দরুদ", "In the last sitting read the durood after the tashahhud.",
            "শেষ বৈঠকে তাশাহহুদের পর দরুদ পড়ুন।", "B3370 M406", link = "d:durood"),
        LessonStep("Refuge from four things", "চার জিনিস থেকে আশ্রয়", "Then ask for refuge from four things, and make your own dua.",
            "এরপর চার জিনিস থেকে আশ্রয় চান এবং নিজের দোয়া করুন।", "M588 B1377", link = "d:refuge"),
        LessonStep("Salam", "সালাম", "Turn to the right, then to the left, and say it each time. The prayer is done.",
            "ডানে, তারপর বাঁয়ে মুখ ফিরিয়ে প্রতিবার বলুন। নামাজ শেষ হলো।", "M582 D996",
            "السَّلاَمُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ", "As-salamu 'alaykum wa rahmatullah", "আস সালা-মু ‘আলাইকুম ওয়া রহ়্‌মাতুল্ল-হ",
            "Peace be upon you and the mercy of Allah.", "আপনাদের ওপর শান্তি ও আল্লাহর রহমত হোক।"),
    )

    private fun prayer2() = emptyList<LessonStep>()

    private fun wudu() = listOf(
        LessonPart("Wudu", "অজু", wudu1()),
        LessonPart("Ghusl", "গোসল", wudu2()),
        LessonPart("Tayammum", "তায়াম্মুম", wudu3()),
    )

    private fun wudu1() = listOf(
        LessonStep("Intention", "নিয়ত", "Intend in your heart to make wudu.",
            "মনে মনে অজুর নিয়ত করুন।", "B1"),
        LessonStep("Bismillah", "বিসমিল্লাহ", "Begin with the name of Allah.",
            "আল্লাহর নামে শুরু করুন।", "D101",
            "بِسْمِ اللَّهِ", "Bismillah", "বিস্‌মিল্লা-হ",
            "In the name of Allah.", "আল্লাহর নামে।"),
        LessonStep("Both hands", "দুই হাত", "Wash both hands to the wrists, three times.",
            "দুই হাত কবজি পর্যন্ত তিনবার ধুয়ে নিন।", "B159 M226"),
        LessonStep("Mouth and nose", "কুলি ও নাক", "Rinse the mouth, take water into the nose and blow it out, three times.",
            "কুলি করুন, নাকে পানি দিয়ে ঝেড়ে ফেলুন, তিনবার।", "B159 M226"),
        LessonStep("The face", "মুখমণ্ডল", "Wash the whole face three times.",
            "পুরো মুখমণ্ডল তিনবার ধুয়ে নিন।", "Q5:6 B159"),
        LessonStep("The arms", "দুই হাত কনুইসহ", "Wash the right arm to the elbow three times, then the left.",
            "আগে ডান হাত কনুই পর্যন্ত তিনবার, তারপর বাঁ হাত।", "Q5:6 B159 B168"),
        LessonStep("The head", "মাথা মাসেহ", "With wet hands wipe the whole head once: from the front to the back, and back to the front.",
            "ভেজা হাতে পুরো মাথা একবার মাসেহ করুন: সামনে থেকে পেছনে, আবার পেছন থেকে সামনে।", "Q5:6 B185"),
        LessonStep("The ears", "দুই কান", "Wipe the inside with the forefingers and the outside with the thumbs.",
            "শাহাদাত আঙুল দিয়ে কানের ভেতর, বুড়ো আঙুল দিয়ে বাইরের দিক মাসেহ করুন।", "D135"),
        LessonStep("The feet", "দুই পা", "Wash the right foot to the ankle three times, then the left.",
            "আগে ডান পা টাখনু পর্যন্ত তিনবার, তারপর বাঁ পা।", "Q5:6 B159"),
        LessonStep("Dua after wudu", "অজুর পরের দোয়া", "The eight gates of Paradise are opened for the one who says it.",
            "যে এটি পড়ে, তার জন্য জান্নাতের আটটি দরজা খুলে দেওয়া হয়।", "M234", link = "d:wudu"),
        LessonStep("Two rakats", "দুই রাকাত নামাজ", "The past sins of one who then prays two rakats with full attention are forgiven.",
            "এরপর মনোযোগ দিয়ে দুই রাকাত পড়লে আগের গুনাহ মাফ হয়।", "B159"),
        LessonStep("What breaks it", "যা অজু ভাঙে", "Urine, stool and wind. Camel meat also calls for wudu.",
            "প্রস্রাব, পায়খানা ও বায়ু। উটের গোশত খেলেও অজু করতে হয়।", "B135 M360"),
        LessonStep("When in doubt", "সন্দেহ হলে", "Your wudu stays until you hear a sound or notice a smell.",
            "শব্দ বা গন্ধ না পাওয়া পর্যন্ত অজু আছে ধরে নিন।", "B137 M361"),
        LessonStep("Wiping over socks", "মোজার ওপর মাসেহ", "If you put them on with wudu: one day and night at home, three days and nights on a journey.",
            "অজু অবস্থায় মোজা পরলে: নিজ বাড়িতে এক দিন এক রাত, সফরে তিন দিন তিন রাত।", "B206 M276"),
    )

    private fun wudu2() = listOf(
        LessonStep("When it is needed", "কখন দরকার", "After janabah, and for women when menses or bleeding after birth ends.",
            "জানাবাতের পর, আর নারীদের হায়েজ বা নিফাস শেষ হলে।", "Q5:6 B291 B320"),
        LessonStep("Intention", "নিয়ত", "Intend in your heart to become pure.",
            "মনে মনে পবিত্র হওয়ার নিয়ত করুন।", "B1"),
        LessonStep("Hands and private parts", "হাত ও লজ্জাস্থান", "Wash both hands, then wash the private parts with the left hand and clean that hand.",
            "দুই হাত ধুয়ে বাঁ হাতে লজ্জাস্থান পরিষ্কার করুন, তারপর হাতটি পরিষ্কার করে নিন।", "B257 M316"),
        LessonStep("Wudu", "অজু", "Make wudu as for the prayer.",
            "নামাজের অজুর মতো অজু করুন।", "B248 M316"),
        LessonStep("The head", "মাথা", "Let the water reach the roots of the hair, then pour three handfuls on the head. Plaits need not be undone.",
            "চুলের গোড়ায় পানি পৌঁছান, তারপর মাথায় তিন আঁজলা পানি ঢালুন। বেণি খুলতে হবে না।", "B248 M330"),
        LessonStep("The whole body", "পুরো শরীর", "Pour water over the whole body, beginning with the right side.",
            "ডান দিক থেকে শুরু করে পুরো শরীরে পানি ঢালুন।", "B248 B168"),
    )

    private fun wudu3() = listOf(
        LessonStep("When it is allowed", "কখন করা যায়", "When there is no water, or when illness keeps you from using it.",
            "পানি না পেলে, অথবা অসুস্থতার কারণে পানি ব্যবহার করতে না পারলে।", "Q5:6"),
        LessonStep("Strike clean earth", "পবিত্র মাটিতে হাত", "With the intention in your heart, strike clean earth once with both palms and blow off the dust.",
            "মনে নিয়ত করে দুই হাতের তালু পবিত্র মাটিতে একবার মারুন, তারপর ফুঁ দিয়ে ধুলো ঝেড়ে ফেলুন।", "B338 M368"),
        LessonStep("Face and hands", "মুখ ও হাত", "Wipe the face, then both hands to the wrists. It serves for wudu and for ghusl.",
            "মুখমণ্ডল মাসেহ করুন, তারপর দুই হাত কবজি পর্যন্ত। অজু ও গোসল দুটোর বদলেই এটি চলে।", "B338 B347"),
        LessonStep("When water is found", "পানি পেলে", "Tayammum ends as soon as water can be used.",
            "পানি ব্যবহার করতে পারলেই তায়াম্মুম শেষ হয়ে যায়।", "D332"),
    )

    private fun night() = listOf(
        LessonPart("How to pray it", "কীভাবে পড়বেন", night1()),
        LessonPart("Duas", "দোয়া", night2()),
    )

    private fun night1() = listOf(
        LessonStep("The best prayer after the fard", "ফরজের পরে সেরা নামাজ", "The night prayer is the best of all prayers after the fard ones.",
            "ফরজ নামাজের পরে সবচেয়ে উত্তম নামাজ রাতের নামাজ।", "M1163"),
        LessonStep("When", "সময়", "From Isha until Fajr. In the last third of the night Allah answers the one who calls on Him.",
            "এশার পর থেকে ফজর পর্যন্ত। রাতের শেষ তৃতীয়াংশে আল্লাহ বান্দার ডাকে সাড়া দেন।", "B1145 M736"),
        LessonStep("Begin with two short rakats", "হালকা দুই রাকাত দিয়ে শুরু", "Begin the night prayer with two light rakats.",
            "রাতের নামাজ হালকা দুই রাকাত দিয়ে শুরু করুন।", "M768"),
        LessonStep("Two by two", "দুই দুই রাকাত", "Pray in twos and give salam after each two.",
            "দুই রাকাত করে পড়ুন, প্রতি দুই রাকাতে সালাম ফেরান।", "B990 M749"),
        LessonStep("How many", "কত রাকাত", "The Prophet ﷺ prayed no more than eleven rakats with witr, in Ramadan and outside it.",
            "নবী ﷺ রমজানে ও রমজানের বাইরে বিতরসহ এগারো রাকাতের বেশি পড়তেন না।", "B1147 M738"),
        LessonStep("End with witr", "বিতর দিয়ে শেষ", "Make witr the last prayer of the night. It can be one, three or five rakats.",
            "রাতের শেষ নামাজ হবে বিতর। এক, তিন বা পাঁচ রাকাত পড়া যায়।", "B998 D1422"),
        LessonStep("If you may not wake up", "জাগতে না পারার ভয় থাকলে", "Then pray witr before sleeping. Praying it at the end of the night is better.",
            "তাহলে ঘুমানোর আগেই বিতর পড়ে নিন। শেষ রাতে পড়া উত্তম।", "M755"),
        LessonStep("Keep to it", "নিয়মিত পড়ুন", "Even a little. The Prophet ﷺ told a man not to be like one who used to pray at night and then stopped.",
            "অল্প হলেও নিয়মিত পড়ুন। নবী ﷺ বলেছেন, তার মতো হয়ো না যে রাতে নামাজ পড়ত, তারপর ছেড়ে দিয়েছে।", "B1152"),
        LessonStep("In Ramadan", "রমজানে", "The past sins of one who prays at night in Ramadan with faith and hope of reward are forgiven. Praying with the imam until he ends counts as the whole night.",
            "যে ঈমান ও সওয়াবের আশায় রমজানের রাতে নামাজ পড়ে, তার আগের গুনাহ মাফ হয়। ইমামের সাথে শেষ পর্যন্ত পড়লে পুরো রাতের সওয়াব লেখা হয়।", "B37 D1375"),
    )

    private fun night2() = listOf(
        LessonStep("Dua in witr (qunut)", "বিতরের দোয়া (কুনুত)", "The Prophet ﷺ taught it to Hasan (ra) for witr.",
            "নবী ﷺ হাসান (রা.)-কে বিতরে পড়ার জন্য এটি শিখিয়েছিলেন।", "D1425",
            "اللَّهُمَّ اهْدِنِي فِيمَنْ هَدَيْتَ، وَعَافِنِي فِيمَنْ عَافَيْتَ، وَتَوَلَّنِي فِيمَنْ تَوَلَّيْتَ، وَبَارِكْ لِي فِيمَا أَعْطَيْتَ، وَقِنِي شَرَّ مَا قَضَيْتَ، إِنَّكَ تَقْضِي وَلاَ يُقْضَى عَلَيْكَ، وَإِنَّهُ لاَ يَذِلُّ مَنْ وَالَيْتَ، وَلاَ يَعِزُّ مَنْ عَادَيْتَ، تَبَارَكْتَ رَبَّنَا وَتَعَالَيْتَ", "Allahummah-dini fiman hadayt, wa 'afini fiman 'afayt, wa tawallani fiman tawallayt, wa barik li fima a'tayt, wa qini sharra ma qadayt, innaka taqdi wa la yuqda 'alayk, wa innahu la yadhillu man walayt, wa la ya'izzu man 'adayt, tabarakta rabbana wa ta'alayt", "আল্ল-হুম্মাহ্‌দিনী ফীমান হাদাইত, ওয়া ‘আ-ফিনী ফীমান ‘আ-ফাইত, ওয়া তাওয়াল্লানী ফীমাঁন তাওয়াল্লাইত, ওয়া বা-রিক লী ফীমা--- আ‘ত্বইত, ওয়া ক্বিনী শার্‌রা মা- ক্বয্বাইত, ইন্নাকা তাক্ব্‌য্বী ওয়ালা- ইউক্ব্‌য্ব- ‘আলাইক, ওয়া ইন্নাহূ লা- ইয়াযিল্লু মাওঁ ওয়া-লাইত, ওয়ালা- ইয়া‘ইজ়্‌জ়ু মান ‘আ-দাইত, তাবা-রক্‌তা রব্বানা- ওয়া তা‘আ-লাইত",
            "O Allah, guide me among those You guided, keep me well among those You kept well, take care of me among those You take care of, bless me in what You gave, and guard me from the evil of what You decreed. You decree and none decrees over You. The one You befriend is never humbled, and the one You oppose is never honoured. Blessed are You, our Lord, and Exalted.", "হে আল্লাহ! আপনি যাদের হিদায়াত দিয়েছেন তাদের সাথে আমাকেও হিদায়াত দিন, যাদের নিরাপদ রেখেছেন তাদের সাথে আমাকেও নিরাপদ রাখুন, যাদের অভিভাবক হয়েছেন তাদের সাথে আমারও অভিভাবক হোন। আমাকে যা দিয়েছেন তাতে বরকত দিন এবং আপনি যা ফয়সালা করেছেন তার অনিষ্ট থেকে আমাকে রক্ষা করুন। আপনিই ফয়সালা করেন, আপনার ওপর কেউ ফয়সালা করতে পারে না। আপনি যার বন্ধু সে কখনো অপমানিত হয় না, আর আপনি যার শত্রু সে কখনো সম্মানিত হয় না। হে আমাদের রব! আপনি বরকতময় ও সুউচ্চ।"),
        LessonStep("After the salam of witr", "বিতরের সালামের পরে", "Say it three times; the last time longer.",
            "তিনবার বলুন, শেষবার টেনে।", "D1430 N1699",
            "سُبْحَانَ الْمَلِكِ الْقُدُّوسِ", "Subhanal-malikil-quddus", "সুব্‌হ়া-নাল মালিকিল ক্বুদ্দূস",
            "Glory to the King, the Most Holy.", "অতি পবিত্র অধিপতির পবিত্রতা বর্ণনা করছি।"),
        LessonStep("For forgiveness, before dawn", "শেষ রাতে ক্ষমা চাওয়া", "The Quran praises those who ask for forgiveness before dawn.",
            "যারা শেষ রাতে ক্ষমা চায়, কুরআন তাদের প্রশংসা করেছে।", "Q51:18", link = "d:m1"),
    )

    private fun hajj() = listOf(
        LessonPart("Umrah", "উমরাহ", hajj1()),
        LessonPart("Hajj", "হজ", hajj2()),
        LessonPart("In ihram", "ইহরামে নিষেধ", hajj3()),
    )

    private fun hajj1() = listOf(
        LessonStep("The reward", "ফজিলত", "One umrah to the next removes the sins between them.",
            "এক উমরাহ থেকে আরেক উমরাহ মাঝের গুনাহ মুছে দেয়।", "B1773 M1349"),
        LessonStep("Ihram at the miqat", "মিকাত থেকে ইহরাম", "Take ihram at the miqat of your route, or before it on a plane. Make ghusl first; men may use perfume on the body before ihram.",
            "আপনার পথের মিকাত থেকে ইহরাম বাঁধুন, বিমানে হলে মিকাতের আগেই। তার আগে গোসল করুন। পুরুষেরা ইহরামের আগে শরীরে সুগন্ধি লাগাতে পারেন।", "B1524 M1209 M1189"),
        LessonStep("Clothes of ihram", "ইহরামের কাপড়", "Men wear two unsewn cloths and leave the head bare. Women wear their usual covering clothes, without niqab and gloves.",
            "পুরুষ সেলাই ছাড়া দুটি কাপড় পরবেন, মাথা খোলা রাখবেন। নারীরা স্বাভাবিক পর্দার কাপড় পরবেন, নিকাব ও হাতমোজা ছাড়া।", "B1542 B1838"),
        LessonStep("Intention and talbiyah", "নিয়ত ও তালবিয়া", "Say “Labbayka 'umrah”, then keep saying the talbiyah on the way to Makkah.",
            "“লাব্বাইকা ‘উমরাহ” বলুন, তারপর মক্কার পথে তালবিয়া পড়তে থাকুন।", "B1549 M1184",
            "لَبَّيْكَ اللَّهُمَّ لَبَّيْكَ، لَبَّيْكَ لاَ شَرِيكَ لَكَ لَبَّيْكَ، إِنَّ الْحَمْدَ وَالنِّعْمَةَ لَكَ وَالْمُلْكَ، لاَ شَرِيكَ لَكَ", "Labbayk Allahumma labbayk, labbayka la sharika laka labbayk, innal-hamda wan-ni'mata laka wal-mulk, la sharika lak", "লাব্বাইকাল্ল-হুম্মা লাব্বাইক, লাব্বাইকা লা- শারীকা লাকা লাব্বাইক, ইন্নাল হ়াম্‌দা ওয়ান নি‘মাতা লাকা ওয়াল মুল্‌ক, লা- শারীকা লাক",
            "Here I am, O Allah, here I am. Here I am, You have no partner, here I am. All praise, favour and dominion are Yours. You have no partner.", "আমি হাজির, হে আল্লাহ! আমি হাজির। আমি হাজির, আপনার কোনো শরিক নেই, আমি হাজির। নিশ্চয় সব প্রশংসা, নিয়ামত ও রাজত্ব আপনারই। আপনার কোনো শরিক নেই।"),
        LessonStep("Tawaf, seven rounds", "তাওয়াফ, সাত চক্কর", "Begin at the Black Stone with the Kaaba on your left. Men walk fast in the first three rounds. Kiss or touch the stone if you can without pushing, or point to it.",
            "হাজরে আসওয়াদ থেকে শুরু করুন, কাবা থাকবে বাঁ দিকে। পুরুষ প্রথম তিন চক্কর দ্রুত হাঁটবেন। ধাক্কা না দিয়ে পারলে পাথরে চুমু দিন বা হাত ছোঁয়ান, না পারলে ইশারা করুন।", "B1603 B1597 B1612"),
        LessonStep("Two rakats at Maqam Ibrahim", "মাকামে ইবরাহিমে দুই রাকাত", "Pray behind it if there is room, or anywhere in the mosque. Read al-Kafirun and al-Ikhlas.",
            "জায়গা পেলে মাকামের পেছনে, না পেলে মসজিদের যেকোনো জায়গায় পড়ুন। সূরা কাফিরুন ও ইখলাস পড়ুন।", "Q2:125 B1623 M1218"),
        LessonStep("Sa'i, seven times", "সাঈ, সাতবার", "Begin at Safa and end at Marwa; going once is one. On Safa and on Marwa face the Kaaba and say this three times, with your own duas between.",
            "সাফা থেকে শুরু, মারওয়ায় শেষ। একবার যাওয়া এক চক্কর। সাফা ও মারওয়ায় কাবার দিকে মুখ করে এটি তিনবার বলুন, মাঝে নিজের দোয়া করুন।", "Q2:158 M1218",
            "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَىْءٍ قَدِيرٌ، لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ، أَنْجَزَ وَعْدَهُ وَنَصَرَ عَبْدَهُ وَهَزَمَ الأَحْزَابَ وَحْدَهُ", "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamd, wa huwa 'ala kulli shay'in qadir, la ilaha illallahu wahdah, anjaza wa'dah, wa nasara 'abdah, wa hazamal-ahzaba wahdah", "লা--- ইলা-হা ইল্লাল্ল-হু ওয়াহ়্‌দাহূ লা- শারীকা লাহ, লাহুল মুল্‌কু ওয়া লাহুল হ়াম্‌দ্, ওয়া হুওয়া ‘আলা- কুল্লি শাই’ইঁন ক্বদীর, লা--- ইলা-হা ইল্লাল্ল-হু ওয়াহ়্‌দাহ, আঁন্‌জাজ়া ওয়া‘দাহূ ওয়া নাস়ারা ‘আব্‌দাহূ ওয়া হাজ়ামাল আহ়্‌জ়া-বা ওয়াহ়্‌দাহ",
            "None is worthy of worship but Allah alone, without partner. His is the dominion and the praise, and He has power over all things. None is worthy of worship but Allah alone. He kept His promise, helped His servant and defeated the confederates alone.", "আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই, তিনি এক, তাঁর কোনো শরিক নেই। রাজত্ব তাঁর, প্রশংসাও তাঁর, আর তিনি সবকিছুর ওপর ক্ষমতাবান। আল্লাহ ছাড়া কোনো সত্য ইলাহ নেই, তিনি এক। তিনি তাঁর ওয়াদা পূর্ণ করেছেন, তাঁর বান্দাকে সাহায্য করেছেন এবং একাই সব দলকে পরাজিত করেছেন।"),
        LessonStep("Shave or cut the hair", "মাথা মুণ্ডন বা চুল ছোট", "Men shave, which is better, or cut the whole head short. Women cut only a little from the ends. The umrah is done and ihram ends.",
            "পুরুষ মাথা মুণ্ডন করবেন, এটিই উত্তম, অথবা পুরো মাথার চুল ছোট করবেন। নারীরা চুলের আগা থেকে সামান্য কাটবেন। উমরাহ শেষ, ইহরামও শেষ।", "B1727 D1985"),
    )

    private fun hajj2() = listOf(
        LessonStep("Once in a lifetime", "জীবনে একবার ফরজ", "For every adult Muslim who is able to go.",
            "সামর্থ্য আছে এমন প্রত্যেক প্রাপ্তবয়স্ক মুসলিমের ওপর।", "Q3:97 M1337"),
        LessonStep("Tamattu, the usual way", "তামাত্তু, সাধারণ নিয়ম", "First umrah in the months of hajj, then out of ihram until 8 Dhul Hijjah. The Prophet ﷺ advised it for those without a sacrificial animal along.",
            "আগে হজের মাসে উমরাহ, তারপর ৮ জিলহজ পর্যন্ত ইহরাম ছাড়া। যাদের সাথে কুরবানির পশু নেই, নবী ﷺ তাদের এভাবেই করতে বলেছেন।", "Q2:196 M1218"),
        LessonStep("8 Dhul Hijjah: Mina", "৮ জিলহজ: মিনা", "Take ihram for hajj where you stay. Pray Dhuhr, Asr, Maghrib, Isha and Fajr in Mina; the four-rakat prayers as two.",
            "যেখানে আছেন সেখান থেকেই হজের ইহরাম বাঁধুন। মিনায় যোহর, আসর, মাগরিব, এশা ও ফজর পড়ুন, চার রাকাতের নামাজ দুই রাকাত করে।", "M1214 M1218 B1655"),
        LessonStep("9 Dhul Hijjah: Arafah", "৯ জিলহজ: আরাফা", "Hajj is Arafah. Pray Dhuhr and Asr together, then make dua facing the Qibla until the sun has set.",
            "আরাফাই হজ। যোহর ও আসর একসাথে পড়ুন, তারপর সূর্য ডোবা পর্যন্ত কিবলামুখী হয়ে দোয়া করুন।", "D1949 M1218 M1348"),
        LessonStep("The night: Muzdalifah", "রাতে: মুজদালিফা", "Go after sunset. Pray Maghrib and Isha together there, sleep, and pray Fajr early. The weak may leave at night.",
            "সূর্য ডোবার পর যান। সেখানে মাগরিব ও এশা একসাথে পড়ুন, ঘুমান, ফজর প্রথম ওয়াক্তে পড়ুন। দুর্বলরা রাতেই চলে যেতে পারেন।", "Q2:198 B1672 B1676"),
        LessonStep("10 Dhul Hijjah: the stones", "১০ জিলহজ: পাথর মারা", "At the big jamrah throw seven small stones, one by one, saying Allahu akbar with each. The talbiyah ends here.",
            "বড় জামরায় সাতটি ছোট পাথর একটি একটি করে মারুন, প্রতিটির সাথে আল্লাহু আকবার বলুন। তালবিয়া এখানেই শেষ।", "B1750 M1296 M1281"),
        LessonStep("Sacrifice, then the hair", "কুরবানি, তারপর চুল", "Sacrifice an animal, then shave or cut the hair. Now everything but marital relations is allowed again.",
            "পশু কুরবানি করুন, তারপর মাথা মুণ্ডন করুন বা চুল ছোট করুন। এরপর স্ত্রী-সহবাস ছাড়া সব হালাল।", "Q2:196 B1727 B1539"),
        LessonStep("Tawaf of hajj and sa'i", "হজের তাওয়াফ ও সাঈ", "Seven rounds, then sa'i. After it ihram ends completely.",
            "সাত চক্কর তাওয়াফ, তারপর সাঈ। এরপর ইহরাম পুরোপুরি শেষ।", "Q22:29 B1691"),
        LessonStep("If the order changes", "ক্রম আগে-পরে হলে", "There is no harm if the works of the 10th are done in another order by mistake.",
            "ভুলে ১০ তারিখের কাজগুলো আগে-পরে হলে কোনো ক্ষতি নেই।", "B83 M1306"),
        LessonStep("11 to 13: Mina", "১১ থেকে ১৩: মিনা", "Each day after noon throw seven stones at the small, the middle and the big jamrah. One may leave on the 12th before sunset.",
            "প্রতিদিন দুপুরের পর ছোট, মাঝারি ও বড় জামরায় সাতটি করে পাথর মারুন। চাইলে ১২ তারিখ সূর্য ডোবার আগে চলে যেতে পারেন।", "Q2:203 B1746 B1751"),
        LessonStep("Farewell tawaf", "বিদায়ি তাওয়াফ", "The last thing in Makkah. Women in menses are excused.",
            "মক্কা ছাড়ার আগে সবশেষ কাজ। হায়েজ চলা নারীদের জন্য মাফ।", "B1755 M1328"),
    )

    private fun hajj3() = listOf(
        LessonStep("Words and deeds", "কথা ও আচরণ", "No marital relations, no sin and no quarrel during hajj.",
            "হজে স্ত্রী-সহবাস, পাপ কাজ ও ঝগড়া করা যাবে না।", "Q2:197"),
        LessonStep("Clothes", "কাপড়", "Men: no shirt, trousers, turban, cap or socks. Women: no niqab and gloves.",
            "পুরুষ: জামা, পায়জামা, পাগড়ি, টুপি ও মোজা নয়। নারী: নিকাব ও হাতমোজা নয়।", "B1542 B1838"),
        LessonStep("Perfume", "সুগন্ধি", "No perfume on the body or the clothes after ihram begins.",
            "ইহরাম শুরুর পর শরীরে বা কাপড়ে সুগন্ধি লাগানো যাবে না।", "B1542 B1838"),
        LessonStep("Hair", "চুল", "Do not shave the head until the sacrifice has been made.",
            "কুরবানির আগে মাথা মুণ্ডন করবেন না।", "Q2:196"),
        LessonStep("Hunting", "শিকার", "No hunting of land animals.",
            "স্থলের প্রাণী শিকার করা যাবে না।", "Q5:95 Q5:96"),
        LessonStep("Marriage", "বিয়ে", "No marriage contract and no proposal.",
            "বিয়ে করা, বিয়ে দেওয়া বা প্রস্তাব দেওয়া যাবে না।", "M1409"),
        LessonStep("Women in menses", "হায়েজ হলে", "Do everything of hajj except the tawaf; make the tawaf after becoming clean.",
            "তাওয়াফ ছাড়া হজের সব কাজ করবেন, পবিত্র হলে তাওয়াফ করবেন।", "B305 B1650"),
    )
}
