package com.lantechbd.onemate.engine

/** v0.1.452: a district of Bangladesh with the place of its main town (used for prayer times and the qibla). */
class District(val en: String, val bn: String, val lat: Double, val lon: Double)

object Districts {
    val all: List<District> by lazy { listOf(
        District("Bagerhat", "বাগেরহাট", 22.66, 89.79),
        District("Bandarban", "বান্দরবান", 22.20, 92.22),
        District("Barguna", "বরগুনা", 22.16, 90.12),
        District("Barishal", "বরিশাল", 22.70, 90.37),
        District("Bhola", "ভোলা", 22.69, 90.65),
        District("Bogura", "বগুড়া", 24.85, 89.37),
        District("Brahmanbaria", "ব্রাহ্মণবাড়িয়া", 23.96, 91.11),
        District("Chandpur", "চাঁদপুর", 23.23, 90.67),
        District("Chapai Nawabganj", "চাঁপাইনবাবগঞ্জ", 24.60, 88.27),
        District("Chattogram", "চট্টগ্রাম", 22.34, 91.83),
        District("Chuadanga", "চুয়াডাঙ্গা", 23.64, 88.84),
        District("Cox's Bazar", "কক্সবাজার", 21.43, 92.01),
        District("Cumilla", "কুমিল্লা", 23.46, 91.18),
        District("Dhaka", "ঢাকা", 23.8103, 90.4125),
        District("Dinajpur", "দিনাজপুর", 25.63, 88.64),
        District("Faridpur", "ফরিদপুর", 23.61, 89.84),
        District("Feni", "ফেনী", 23.02, 91.40),
        District("Gaibandha", "গাইবান্ধা", 25.33, 89.54),
        District("Gazipur", "গাজীপুর", 24.00, 90.42),
        District("Gopalganj", "গোপালগঞ্জ", 23.01, 89.82),
        District("Habiganj", "হবিগঞ্জ", 24.38, 91.41),
        District("Jamalpur", "জামালপুর", 24.92, 89.95),
        District("Jashore", "যশোর", 23.17, 89.21),
        District("Jhalokathi", "ঝালকাঠি", 22.64, 90.20),
        District("Jhenaidah", "ঝিনাইদহ", 23.54, 89.17),
        District("Joypurhat", "জয়পুরহাট", 25.10, 89.02),
        District("Khagrachhari", "খাগড়াছড়ি", 23.11, 91.98),
        District("Khulna", "খুলনা", 22.82, 89.55),
        District("Kishoreganj", "কিশোরগঞ্জ", 24.44, 90.78),
        District("Kurigram", "কুড়িগ্রাম", 25.81, 89.65),
        District("Kushtia", "কুষ্টিয়া", 23.90, 89.12),
        District("Lakshmipur", "লক্ষ্মীপুর", 22.94, 90.84),
        District("Lalmonirhat", "লালমনিরহাট", 25.91, 89.45),
        District("Madaripur", "মাদারীপুর", 23.17, 90.20),
        District("Magura", "মাগুরা", 23.49, 89.42),
        District("Manikganj", "মানিকগঞ্জ", 23.86, 90.00),
        District("Meherpur", "মেহেরপুর", 23.77, 88.63),
        District("Moulvibazar", "মৌলভীবাজার", 24.48, 91.77),
        District("Munshiganj", "মুন্সীগঞ্জ", 23.54, 90.53),
        District("Mymensingh", "ময়মনসিংহ", 24.75, 90.40),
        District("Naogaon", "নওগাঁ", 24.81, 88.94),
        District("Narail", "নড়াইল", 23.17, 89.50),
        District("Narayanganj", "নারায়ণগঞ্জ", 23.62, 90.50),
        District("Narsingdi", "নরসিংদী", 23.92, 90.72),
        District("Natore", "নাটোর", 24.41, 88.98),
        District("Netrokona", "নেত্রকোণা", 24.88, 90.73),
        District("Nilphamari", "নীলফামারী", 25.93, 88.86),
        District("Noakhali", "নোয়াখালী", 22.87, 91.10),
        District("Pabna", "পাবনা", 24.00, 89.24),
        District("Panchagarh", "পঞ্চগড়", 26.34, 88.55),
        District("Patuakhali", "পটুয়াখালী", 22.36, 90.33),
        District("Pirojpur", "পিরোজপুর", 22.58, 89.97),
        District("Rajbari", "রাজবাড়ী", 23.76, 89.65),
        District("Rajshahi", "রাজশাহী", 24.3745, 88.6042),
        District("Rangamati", "রাঙামাটি", 22.65, 92.18),
        District("Rangpur", "রংপুর", 25.75, 89.25),
        District("Satkhira", "সাতক্ষীরা", 22.71, 89.07),
        District("Shariatpur", "শরীয়তপুর", 23.21, 90.35),
        District("Sherpur", "শেরপুর", 25.02, 90.01),
        District("Sirajganj", "সিরাজগঞ্জ", 24.45, 89.70),
        District("Sunamganj", "সুনামগঞ্জ", 25.07, 91.40),
        District("Sylhet", "সিলেট", 24.90, 91.87),
        District("Tangail", "টাঙ্গাইল", 24.25, 89.92),
        District("Thakurgaon", "ঠাকুরগাঁও", 26.03, 88.46),
    ) }

    /** The place of Dhaka in the list. */
    val dhaka: Int by lazy { all.indexOfFirst { it.en == "Dhaka" } }

    /** The nearest district and how far its town is in km. */
    fun nearest(lat: Double, lon: Double): Pair<Int, Double> = all.indices.map { it to PrayerMath.distanceKm(lat, lon, all[it].lat, all[it].lon) }.minByOrNull { it.second }!!
}
