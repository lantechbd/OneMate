package com.lantechbd.onemate.ui

// The how-to videos of the tools other than Measure. A tool is found from its help text, so no call site needs a key.

private val howKeys = listOf(
    "equation", "stats", "matrix", "vector", "complex", "function", "basen", "distribution", "number", "inequality", "convert", "quartic",
    "sheet", "qr", "graph", "cas", "program", "finance", "statsplus", "geometry", "date", "poly", "funcs", "numth", "eng", "agri", "elec",
    "oled", "algoanim", "netlab", "devinfo", "flashquiz", "tapcount", "elcn", "med", "prog", "progtext", "calc", "solvex", "periodic",
    "formulas", "chem", "currency", "notebook", "scan", "saved", "khata", "resultpic", "clock", "weather", "torch", "qrscan",
)

/** Finds which tool a help text belongs to; null when it is not a known one. */
internal fun howKeyOf(help: String?): String? {
    if (help.isNullOrEmpty()) return null
    return howKeys.firstOrNull { toolHelp(it) == help }
}

private fun step(title: String, text: String, scene: Int) = HowStep(title, text, scene)

/** The how-to list of a tool; empty when the tool has none. */
internal fun howFor(key: String?): List<HowEntry> {
    val k = key ?: return emptyList()
    return when (k) {
        "equation", "inequality", "quartic", "poly", "numth", "number", "complex", "solvex", "calc", "date", "finance", "geometry", "distribution", "statsplus", "basen" -> listOf(
            HowEntry(t("How to use", "কীভাবে ব্যবহার করবেন"), listOf(
                step(t("Pick the kind", "ধরন বাছুন"), t("Choose what you want to work out from the list on top.", "ওপরের তালিকা থেকে কী হিসাব করবেন বাছুন।"), 102),
                step(t("Type the numbers", "সংখ্যা লিখুন"), t("Fill the boxes. The answer shows at once, no need to press equals.", "ঘরগুলো ভরুন। উত্তর সঙ্গে সঙ্গে আসে, সমান চাপতে হয় না।"), 100),
                step(t("Tap the answer", "উত্তরে ট্যাপ"), t("Tap an answer to carry it back to the calculator.", "উত্তরে ট্যাপ করলে ক্যালকুলেটরে চলে যাবে।"), 101),
            )),
        )
        "eng", "agri", "elec", "elcn", "med", "prog", "progtext" -> listOf(
            HowEntry(t("How to use", "কীভাবে ব্যবহার করবেন"), listOf(
                step(t("Pick a calculator", "ক্যালকুলেটর বাছুন"), t("Choose a group, then a calculator. The search box finds one by name.", "গ্রুপ, তারপর ক্যালকুলেটর বাছুন। সার্চে নাম লিখে খোঁজা যায়।"), 102),
                step(t("Fill the boxes", "ঘর ভরুন"), t("Type your values. Units can be changed beside each box.", "মান লিখুন। প্রতিটি ঘরের পাশে ইউনিট বদলানো যায়।"), 100),
                step(t("Save or share", "সেভ বা শেয়ার"), t("Keep the result or send it from the buttons below.", "নিচের বাটন থেকে ফল রাখুন বা পাঠান।"), 116),
            )),
        )
        "convert" -> listOf(
            HowEntry(t("Convert units", "একক রূপান্তর"), listOf(
                step(t("Two menus", "দুই তালিকা"), t("Choose the topic, then the measure.", "বিষয় বাছুন, তারপর মাপ।"), 102),
                step(t("Type the number", "সংখ্যা লিখুন"), t("The other row changes while you type.", "লেখার সঙ্গে সঙ্গে অন্য সারি বদলায়।"), 103),
                step(t("All units", "সব এককে"), t("One number in every unit; a tap copies a line.", "একই মান সব এককে; চাপলে কপি হয়।"), 108),
            )),
        )
        "currency" -> listOf(
            HowEntry(t("Convert money", "মুদ্রা রূপান্তর"), listOf(
                step(t("Type the amount", "অঙ্ক লিখুন"), t("Pick the two currencies; the answer comes in figures and words.", "দুই মুদ্রা বাছুন; উত্তর অঙ্কে ও কথায় আসে।"), 113),
                step(t("Money in hand", "হাতে কত"), t("Remittance or freelance money after the fees.", "রেমিট্যান্স বা ফ্রিল্যান্সের টাকা, ফি বাদে।"), 102),
                step(t("Chart and alert", "গ্রাফ ও অ্যালার্ট"), t("See how the rate moved and ask for an alert.", "রেট কীভাবে বদলেছে দেখুন, অ্যালার্ট দিন।"), 104),
            )),
        )
        "formulas" -> listOf(
            HowEntry(t("Use a formula", "সূত্র ব্যবহার"), listOf(
                step(t("Find a formula", "সূত্র খুঁজুন"), t("Open a group or type a name in the search box.", "গ্রুপ খুলুন বা সার্চে নাম লিখুন।"), 102),
                step(t("Open the card", "কার্ড খুলুন"), t("The card shows the formula and what each letter means.", "কার্ডে সূত্র ও প্রতিটি অক্ষরের মানে থাকে।"), 118),
                step(t("Put in your numbers", "সংখ্যা বসান"), t("Type the known values; the missing one is worked out.", "জানা মান লিখুন; বাকিটা হিসাব হয়ে যায়।"), 100),
            )),
        )
        "graph", "function", "funcs", "cas" -> listOf(
            HowEntry(t("Type and see", "লিখুন ও দেখুন"), listOf(
                step(t("Type the function", "ফাংশন লিখুন"), t("For example x^2 − 2. Use the keys under the box.", "যেমন x^2 − 2। বাক্সের নিচের কী ব্যবহার করুন।"), 100),
                step(t("Watch the curve", "কার্ভ দেখুন"), t("The graph is drawn at once. Pinch to zoom, drag to move.", "গ্রাফ সঙ্গে সঙ্গে আঁকা হয়। চিমটি দিয়ে জুম, টেনে সরান।"), 104),
                step(t("Keep it", "রেখে দিন"), t("Save the function to use it again later.", "ফাংশন সেভ করলে পরে আবার ব্যবহার করা যাবে।"), 108),
            )),
        )
        "stats" -> listOf(
            HowEntry(t("Statistics", "পরিসংখ্যান"), listOf(
                step(t("Enter the data", "ডেটা দিন"), t("Type numbers in the Data tab, one per row.", "ডেটা ট্যাবে প্রতি সারিতে একটি করে সংখ্যা লিখুন।"), 105),
                step(t("Open Result", "ফল ট্যাব"), t("Mean, median, deviation and more appear together.", "গড়, মধ্যমা, বিচ্যুতি ইত্যাদি একসাথে আসে।"), 114),
                step(t("Use a value", "মান নিন"), t("Tap any value to use it in the calculator.", "যেকোনো মানে ট্যাপ করে ক্যালকুলেটরে নিন।"), 101),
            )),
        )
        "matrix", "vector" -> listOf(
            HowEntry(t("Matrix and vector", "ম্যাট্রিক্স ও ভেক্টর"), listOf(
                step(t("Set the size", "আকার ঠিক করুন"), t("Choose rows and columns, then fill the cells.", "সারি ও কলাম বাছুন, তারপর ঘর ভরুন।"), 105),
                step(t("Pick an operation", "কাজ বাছুন"), t("Determinant, inverse, product and more.", "ডিটারমিন্যান্ট, ইনভার্স, গুণফল ইত্যাদি।"), 102),
                step(t("Read the result", "ফল দেখুন"), t("The answer appears under the cells.", "উত্তর ঘরগুলোর নিচে আসে।"), 110),
            )),
        )
        "sheet" -> listOf(
            HowEntry(t("Spreadsheet", "স্প্রেডশিট"), listOf(
                step(t("Tap a cell", "ঘরে ট্যাপ"), t("Type a number or a formula that starts with =.", "সংখ্যা বা = দিয়ে শুরু সূত্র লিখুন।"), 105),
                step(t("See the total", "যোগফল দেখুন"), t("Formulas update whenever a number changes.", "সংখ্যা বদলালে সূত্রের ফল নিজে বদলায়।"), 100),
                step(t("Share the file", "ফাইল পাঠান"), t("Export or share the sheet from the buttons.", "বাটন থেকে শিট এক্সপোর্ট বা শেয়ার করুন।"), 116),
            )),
        )
        "program", "oled", "algoanim", "netlab", "devinfo" -> listOf(
            HowEntry(t("How to use", "কীভাবে ব্যবহার করবেন"), listOf(
                step(t("Write or pick code", "কোড লিখুন বা বাছুন"), t("Type your lines or open an example.", "লাইনগুলো লিখুন বা উদাহরণ খুলুন।"), 109),
                step(t("Run", "চালান"), t("Press the round run button.", "গোল চালানোর বাটন চাপুন।"), 101),
                step(t("Read the output", "ফল দেখুন"), t("The result shows below the code.", "ফল কোডের নিচে আসে।"), 100),
            )),
        )
        "scan" -> listOf(
            HowEntry(t("Scan", "স্ক্যান"), listOf(
                step(t("Pick the job", "কাজ বাছুন"), t("Paper, math, QR, text, receipt or ID copy.", "কাগজ, অঙ্ক, QR, লেখা, রসিদ বা আইডি।"), 102),
                step(t("Take the photo", "ছবি তুলুন"), t("Keep it flat, sharp and well lit.", "সমতল, পরিষ্কার ও আলোতে রাখুন।"), 106),
                step(t("Check and use", "মিলিয়ে নিন"), t("Correct a mistake, then save, share or send it on.", "ভুল থাকলে ঠিক করে সেভ, শেয়ার বা কাজে লাগান।"), 101),
            )),
        )
        "qr" -> listOf(
            HowEntry(t("QR code", "QR কোড"), listOf(
                step(t("What is it for", "কিসের QR"), t("Choose the kind from the menu and fill the boxes.", "তালিকা থেকে ধরন বেছে ঘরগুলো পূরণ করুন।"), 102),
                step(t("Make it yours", "নিজের মতো করুন"), t("Dots, colours, picture and frame.", "বিন্দু, রং, মাঝের ছবি ও ফ্রেম।"), 107),
                step(t("Save or print", "সেভ বা ছাপা"), t("As a picture, or many on one A4 page.", "ছবি হিসেবে, বা এক A4 পাতায় অনেকগুলো।"), 116),
            )),
        )
        "chem" -> listOf(
            HowEntry(t("Chemistry", "রসায়ন"), listOf(
                step(t("Type a formula", "সূত্র লিখুন"), t("For example H2O. Capital letters start each element.", "যেমন H2O। প্রতিটি মৌলের প্রথম অক্ষর বড় হাতের।"), 100),
                step(t("See the molecule", "অণু দেখুন"), t("The molar mass and parts are shown.", "মোলার ভর ও উপাদান দেখায়।"), 112),
                step(t("Balance", "সমতা করুন"), t("Use the balance tab for a reaction.", "বিক্রিয়ার জন্য ব্যালান্স ট্যাব ব্যবহার করুন।"), 102),
            )),
        )
        "periodic" -> listOf(
            HowEntry(t("Periodic table", "পর্যায় সারণি"), listOf(
                step(t("Find an element", "মৌল খুঁজুন"), t("Tap a tile, or search by name or symbol.", "ঘরে ট্যাপ করুন, বা নাম/চিহ্নে খুঁজুন।"), 111),
                step(t("Read the card", "কার্ড পড়ুন"), t("Number, mass and details open in a card.", "সংখ্যা, ভর ও বিবরণ কার্ডে খোলে।"), 118),
            )),
        )
        "saved", "resultpic" -> listOf(
            HowEntry(t("Save and share", "সেভ ও শেয়ার"), listOf(
                step(t("Open an item", "আইটেম খুলুন"), t("Tap it in the list.", "তালিকায় ট্যাপ করুন।"), 102),
                step(t("Choose a format", "ফরম্যাট বাছুন"), t("Picture, PDF or text.", "ছবি, পিডিএফ বা লেখা।"), 108),
                step(t("Send", "পাঠান"), t("Export, share or copy it again any time.", "যেকোনো সময় আবার এক্সপোর্ট, শেয়ার বা কপি।"), 116),
            )),
        )
        "notebook" -> listOf(
            HowEntry(t("Notes", "নোট"), listOf(
                step(t("Start a note", "নোট শুরু"), t("Press the round plus and choose how.", "গোল যোগ চিহ্নে চেপে ধরন বাছুন।"), 117),
                step(t("Sums in a note", "নোটে হিসাব"), t("The answer stands at the right of the line.", "লাইনের ডানে উত্তর বসে।"), 100),
                step(t("It saves itself", "নিজে সেভ হয়"), t("Leave the page and the note stays.", "পেজ ছাড়লেও নোট থাকে।"), 108),
            )),
        )
        "flashquiz" -> listOf(
            HowEntry(t("Flashcards", "ফ্ল্যাশকার্ড"), listOf(
                step(t("Open a card", "কার্ড খুলুন"), t("The question is on the front.", "সামনে প্রশ্ন থাকে।"), 119),
                step(t("Tap to turn", "ট্যাপে উল্টান"), t("The answer is on the back.", "পেছনে উত্তর।"), 119),
                step(t("Take the quiz", "কুইজ দিন"), t("Pick answers and see your score.", "উত্তর বাছুন ও স্কোর দেখুন।"), 102),
            )),
        )
        "tapcount" -> listOf(
            HowEntry(t("Pulse and breathing", "নাড়ি ও শ্বাস"), listOf(
                step(t("Tap with each beat", "প্রতি স্পন্দনে ট্যাপ"), t("Feel the pulse and tap the big button each time.", "নাড়ি অনুভব করে প্রতিবার বড় বাটনে ট্যাপ করুন।"), 101),
                step(t("Keep going", "চালিয়ে যান"), t("After a few taps the rate is shown.", "কয়েকবার ট্যাপের পর হার দেখায়।"), 120),
            )),
        )
        "clock" -> listOf(
            HowEntry(t("Clock", "ঘড়ি"), listOf(
                step(t("New alarm", "নতুন অ্যালার্ম"), t("Press the plus, set the time and the days.", "যোগ চিহ্নে চেপে সময় ও দিন ঠিক করুন।"), 117),
                step(t("Prayer alarm", "নামাজের অ্যালার্ম"), t("It moves with the prayer time of your district.", "আপনার জেলার ওয়াক্তের সাথে বদলায়।"), 102),
                step(t("Timers", "টাইমার"), t("Several at once, each with a name.", "একসাথে কয়েকটি, প্রতিটির নাম দিয়ে।"), 101),
            )),
        )
        "weather" -> listOf(
            HowEntry(t("Weather", "আবহাওয়া"), listOf(
                step(t("Your place", "আপনার জায়গা"), t("It finds the district, or choose one in Places.", "জেলা নিজে খোঁজে, বা \"জায়গা\" থেকে বাছুন।"), 102),
                step(t("Read the day", "দিনটা দেখুন"), t("Today, by the hour and 9 days ahead.", "আজ, ঘণ্টায় আর সামনের ৯ দিন।"), 104),
                step(t("Notifications", "নোটিফিকেশন"), t("Turn on the morning news or the rain warning.", "সকালের খবর বা বৃষ্টির সতর্কতা চালু করুন।"), 108),
            )),
        )
        "torch" -> listOf(
            HowEntry(t("Torch", "টর্চ"), listOf(
                step(t("Light", "আলো"), t("Tap the torch to switch it on or off.", "টর্চে চাপলে জ্বলে, আবার চাপলে নেভে।"), 101),
                step(t("Kind", "ধরন"), t("Steady, SOS, flash or your own Morse words.", "স্থির, SOS, ঝলক বা নিজের লেখা মোর্সে।"), 102),
            )),
        )
        "qrscan" -> listOf(
            HowEntry(t("QR scan", "QR স্ক্যান"), listOf(
                step(t("Press scan", "স্ক্যান চাপুন"), t("Hold the code inside the frame.", "কোডটা ঘরের ভেতর ধরুন।"), 106),
                step(t("Look first", "আগে দেখুন"), t("The address of a link is shown before it opens.", "লিংক খোলার আগে ঠিকানা দেখানো হয়।"), 100),
                step(t("Use it", "কাজে লাগান"), t("Open, copy, join the Wi-Fi or keep the price.", "খুলুন, কপি করুন, ওয়াইফাইয়ে যুক্ত হন বা দাম রাখুন।"), 101),
            )),
        )
        "khata" -> listOf(
            HowEntry(t("Khata: add and follow up", "খাতা: যোগ ও তাগাদা"), listOf(
                step(t("Add a customer", "কাস্টমার যোগ"), t("Tap the plus, type the name and phone.", "প্লাসে চেপে নাম ও ফোন লিখুন।"), 100),
                step(t("Record money", "টাকা লিখুন"), t("Open the name. Add money given or received, with a return date if you like.", "নামে চাপুন। দেওয়া বা পাওয়া টাকা লিখুন, চাইলে ফেরতের তারিখও।"), 115),
                step(t("Remind kindly", "তাগাদা দিন"), t("Use Remind, WhatsApp or SMS. OneMate never sends by itself.", "Remind, WhatsApp বা SMS ব্যবহার করুন। OneMate নিজে কিছু পাঠায় না।"), 116),
                step(t("Keep a backup", "ব্যাকআপ রাখুন"), t("Reports → Backup saves a file. Restore only adds what is missing.", "রিপোর্ট → ব্যাকআপে ফাইল সেভ হয়। রিস্টোর শুধু যা নেই তা যোগ করে।"), 121),
            )),
        )
        else -> emptyList()
    }
}
