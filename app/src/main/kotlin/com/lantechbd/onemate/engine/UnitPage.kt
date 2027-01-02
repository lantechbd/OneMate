package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** v0.1.454 (samples F1 to F7): one unit of the Convert page with its names. [noteEn]/[noteBn] tell the size of a local unit, whose [sign] is empty. */
class PageUnit(val sign: String, val en: String, val bn: String, val factor: Double, val inverse: Boolean = false, val noteEn: String = "", val noteBn: String = "") {
    val local: Boolean get() = noteBn.isNotEmpty()
    /** The key under which a choice is kept. */
    val key: String get() = sign.ifEmpty { en }
}

/** A kind of measure: [title] is its name in [UnitConvert]. */
class PageGroup(val title: String, val en: String, val bn: String, val units: List<PageUnit>, val temperature: Boolean) {
    val canAdd: Boolean get() = !temperature && units.none { it.inverse }
    fun unit(key: String): PageUnit? = units.firstOrNull { it.key == key }
}

/** A topic of the first drop-down list; [sub] names what is in it. */
class PageTopic(val en: String, val bn: String, val subEn: String, val subBn: String, val icon: String, val groups: List<String>)

/**
 * The names of every measure and unit in Bangla and English. The sizes come from [UnitConvert]; only the units of this country are
 * added here, so the numbered lists of the other Convert pages stay as they are.
 */
object UnitPage {
    private const val FT2 = 0.09290304
    private const val BHORI = 0.011664

    /** Local units: a shotok is a hundredth of an acre; the katha and the bigha differ from place to place (the page says so). */
    private val LOCAL: Map<String, List<PageUnit>> = mapOf(
        "Area" to listOf(
            PageUnit("", "Shotok (decimal)", "শতক", 435.6 * FT2, noteEn = "435.6 square feet", noteBn = "৪৩৫.৬ বর্গফুট"),
            PageUnit("", "Katha", "কাঠা", 720 * FT2, noteEn = "720 square feet", noteBn = "৭২০ বর্গফুট"),
            PageUnit("", "Bigha", "বিঘা", 14400 * FT2, noteEn = "14,400 square feet", noteBn = "১৪,৪০০ বর্গফুট"),
        ),
        "Mass" to listOf(
            PageUnit("", "Bhori", "ভরি", BHORI, noteEn = "11.664 grams", noteBn = "১১.৬৬৪ গ্রাম"),
            PageUnit("", "Ana", "আনা", BHORI / 16, noteEn = "1/16 bhori", noteBn = "১/১৬ ভরি"),
            PageUnit("", "Roti", "রতি", BHORI / 96, noteEn = "1/96 bhori", noteBn = "১/৯৬ ভরি"),
        ),
    )

    // group | English | Bangla ; then its units: sign = English = Bangla, in the order of the list on the page
    private const val TEXT = """
Length|Length|দৈর্ঘ্য;m=Metre=মিটার;ft=Foot=ফুট;in=Inch=ইঞ্চি;cm=Centimetre=সেন্টিমিটার;mm=Millimetre=মিলিমিটার;km=Kilometre=কিলোমিটার;mi=Mile=মাইল;yd=Yard=গজ;nmi=Nautical mile=নটিক্যাল মাইল;mil=Mil=মিল
Area|Area|ক্ষেত্রফল;m²=Square metre=বর্গমিটার;ft²=Square foot=বর্গফুট;acre=Acre=একর;ha=Hectare=হেক্টর;km²=Square kilometre=বর্গকিলোমিটার;cm²=Square centimetre=বর্গসেন্টিমিটার;in²=Square inch=বর্গইঞ্চি;mi²=Square mile=বর্গমাইল
Volume|Volume|আয়তন;L=Litre=লিটার;mL=Millilitre=মিলিলিটার;m³=Cubic metre=ঘনমিটার;ft³=Cubic foot=ঘনফুট;cm³=Cubic centimetre=ঘনসেন্টিমিটার;gal (US)=US gallon=মার্কিন গ্যালন;qt (US)=US quart=মার্কিন কোয়ার্ট;pt (US)=US pint=মার্কিন পাইন্ট;fl oz (US)=US fluid ounce=মার্কিন ফ্লুইড আউন্স
Mass|Mass and weight|ভর ও ওজন;kg=Kilogram=কিলোগ্রাম;g=Gram=গ্রাম;mg=Milligram=মিলিগ্রাম;t=Tonne=মেট্রিক টন;lb=Pound=পাউন্ড;oz=Ounce=আউন্স;st=Stone=স্টোন
Time|Time|সময়;s=Second=সেকেন্ড;min=Minute=মিনিট;h=Hour=ঘণ্টা;day=Day=দিন;week=Week=সপ্তাহ;year=Year=বছর;ms=Millisecond=মিলিসেকেন্ড
Fuel|Fuel|জ্বালানি;km/L=Km per litre=কিমি/লিটার;L/100km=Litres per 100 km=লিটার/১০০ কিমি;mpg (US)=Miles per US gallon=মাইল/মার্কিন গ্যালন;mpg (UK)=Miles per UK gallon=মাইল/ব্রিটিশ গ্যালন;L/100mi=Litres per 100 miles=লিটার/১০০ মাইল;mi/L=Miles per litre=মাইল/লিটার
Pressure|Pressure|চাপ;bar=Bar=বার;psi=Pound per sq inch=পাউন্ড/বর্গইঞ্চি;kPa=Kilopascal=কিলোপ্যাসকেল;Pa=Pascal=প্যাসকেল;atm=Atmosphere=বায়ুচাপ;mmHg=Mm of mercury=মিমি পারদ
Force|Force|বল;N=Newton=নিউটন;kN=Kilonewton=কিলোনিউটন;kgf=Kilogram-force=কিলোগ্রাম-বল;lbf=Pound-force=পাউন্ড-বল;dyn=Dyne=ডাইন
Torque|Torque|টর্ক;N·m=Newton metre=নিউটন-মিটার;kN·m=Kilonewton metre=কিলোনিউটন-মিটার;kgf·m=Kilogram-force metre=কেজি-বল মিটার;lbf·ft=Pound-foot=পাউন্ড-ফুট;lbf·in=Pound-inch=পাউন্ড-ইঞ্চি
Speed|Speed|বেগ;km/h=Km per hour=কিমি/ঘণ্টা;m/s=Metre per second=মিটার/সেকেন্ড;mph=Mile per hour=মাইল/ঘণ্টা;knot=Knot=নট;ft/s=Foot per second=ফুট/সেকেন্ড
Acceleration|Acceleration|ত্বরণ;m/s²=Metre per s²=মিটার/বর্গসেকেন্ড;g=Gravity=অভিকর্ষ;ft/s²=Foot per s²=ফুট/বর্গসেকেন্ড;cm/s²=Centimetre per s²=সেমি/বর্গসেকেন্ড
Flow|Flow|প্রবাহ;L/min=Litre per minute=লিটার/মিনিট;L/s=Litre per second=লিটার/সেকেন্ড;m³/h=Cubic metre per hour=ঘনমিটার/ঘণ্টা;m³/s=Cubic metre per second=ঘনমিটার/সেকেন্ড;gal/min=Gallon per minute=গ্যালন/মিনিট;ft³/min=Cubic foot per minute=ঘনফুট/মিনিট
Frequency|Frequency|কম্পাঙ্ক;Hz=Hertz=হার্টজ;kHz=Kilohertz=কিলোহার্টজ;MHz=Megahertz=মেগাহার্টজ;GHz=Gigahertz=গিগাহার্টজ;rpm=Turns per minute=ঘূর্ণন/মিনিট;rad/s=Radian per second=রেডিয়ান/সেকেন্ড
Angular speed|Angular speed|কৌণিক বেগ;rpm=Turns per minute=ঘূর্ণন/মিনিট;rad/s=Radian per second=রেডিয়ান/সেকেন্ড;deg/s=Degree per second=ডিগ্রি/সেকেন্ড;rev/s=Turns per second=ঘূর্ণন/সেকেন্ড;rev/h=Turns per hour=ঘূর্ণন/ঘণ্টা;deg/h=Degree per hour=ডিগ্রি/ঘণ্টা
Density|Density|ঘনত্ব;kg/m³=Kg per cubic metre=কেজি/ঘনমিটার;g/cm³=Gram per cm³=গ্রাম/ঘনসেমি;kg/L=Kg per litre=কেজি/লিটার;lb/ft³=Pound per cubic foot=পাউন্ড/ঘনফুট;lb/in³=Pound per cubic inch=পাউন্ড/ঘনইঞ্চি
Dynamic viscosity|Viscosity|সান্দ্রতা;Pa·s=Pascal second=প্যাসকেল-সেকেন্ড;mPa·s=Millipascal second=মিলিপ্যাসকেল-সেকেন্ড;P=Poise=পয়েজ;cP=Centipoise=সেন্টিপয়েজ;lb/(ft·s)=Pound per foot second=পাউন্ড/ফুট-সেকেন্ড
Mineralization|Mineral content|খনিজের পরিমাণ;ppm=Parts per million=পিপিএম;ppb=Parts per billion=পিপিবি;mg/L=Milligram per litre=মিলিগ্রাম/লিটার;g/L=Gram per litre=গ্রাম/লিটার;%=Percent=শতাংশ;‰=Per thousand=প্রতি হাজারে
Kinematic viscosity|Kinematic viscosity|গতীয় সান্দ্রতা;m²/s=Square metre per s=বর্গমিটার/সেকেন্ড;cm²/s=Cm² per second=বর্গসেমি/সেকেন্ড;mm²/s=Mm² per second=বর্গমিমি/সেকেন্ড;St=Stokes=স্টোকস;cSt=Centistokes=সেন্টিস্টোকস;ft²/s=Square foot per s=বর্গফুট/সেকেন্ড
Data|Data|ডেটা;MB=Megabyte=মেগাবাইট;GB=Gigabyte=গিগাবাইট;KB=Kilobyte=কিলোবাইট;TB=Terabyte=টেরাবাইট;B=Byte=বাইট;bit=Bit=বিট
Data transfer|Data speed|ডেটার গতি;Mbit/s=Megabit per second=মেগাবিট/সেকেন্ড;MB/s=Megabyte per second=মেগাবাইট/সেকেন্ড;kbit/s=Kilobit per second=কিলোবিট/সেকেন্ড;KB/s=Kilobyte per second=কিলোবাইট/সেকেন্ড;Gbit/s=Gigabit per second=গিগাবিট/সেকেন্ড;GB/s=Gigabyte per second=গিগাবাইট/সেকেন্ড;bit/s=Bit per second=বিট/সেকেন্ড;B/s=Byte per second=বাইট/সেকেন্ড
Data (1KB=1000B)|Data, 1 KB = 1000 B|ডেটা, ১ KB = ১০০০ B;MB=Megabyte=মেগাবাইট;GB=Gigabyte=গিগাবাইট;KB=Kilobyte=কিলোবাইট;TB=Terabyte=টেরাবাইট;B=Byte=বাইট;bit=Bit=বিট;KiB=Kibibyte=কিবিবাইট;MiB=Mebibyte=মেবিবাইট;GiB=Gibibyte=গিবিবাইট
Energy|Energy|শক্তি;kWh=Kilowatt hour=কিলোওয়াট-ঘণ্টা;kJ=Kilojoule=কিলোজুল;J=Joule=জুল;kcal=Kilocalorie=কিলোক্যালরি;cal=Calorie=ক্যালরি;Wh=Watt hour=ওয়াট-ঘণ্টা;BTU=BTU=বিটিইউ;eV=Electronvolt=ইলেকট্রন-ভোল্ট
Power|Power|ক্ষমতা;W=Watt=ওয়াট;kW=Kilowatt=কিলোওয়াট;hp=Horsepower=হর্সপাওয়ার;PS=Metric horsepower=মেট্রিক হর্সপাওয়ার
Temperature|Temperature|তাপমাত্রা;°C=Celsius=সেলসিয়াস;°F=Fahrenheit=ফারেনহাইট;K=Kelvin=কেলভিন
Current|Current|কারেন্ট;A=Ampere=অ্যাম্পিয়ার;mA=Milliampere=মিলিঅ্যাম্পিয়ার;µA=Microampere=মাইক্রোঅ্যাম্পিয়ার;nA=Nanoampere=ন্যানোঅ্যাম্পিয়ার;kA=Kiloampere=কিলোঅ্যাম্পিয়ার
Voltage|Voltage|ভোল্টেজ;V=Volt=ভোল্ট;mV=Millivolt=মিলিভোল্ট;µV=Microvolt=মাইক্রোভোল্ট;kV=Kilovolt=কিলোভোল্ট;MV=Megavolt=মেগাভোল্ট
Resistance|Resistance|রোধ;Ω=Ohm=ওহম;kΩ=Kilo-ohm=কিলোওহম;MΩ=Megaohm=মেগাওহম;mΩ=Milliohm=মিলিওহম;GΩ=Gigaohm=গিগাওহম
Charge|Charge|চার্জ;mAh=Milliampere hour=মিলিঅ্যাম্পিয়ার-ঘণ্টা;Ah=Ampere hour=অ্যাম্পিয়ার-ঘণ্টা;C=Coulomb=কুলম্ব;µC=Microcoulomb=মাইক্রোকুলম্ব
Capacitance|Capacitance|ধারকত্ব;µF=Microfarad=মাইক্রোফ্যারাড;nF=Nanofarad=ন্যানোফ্যারাড;pF=Picofarad=পিকোফ্যারাড;mF=Millifarad=মিলিফ্যারাড;F=Farad=ফ্যারাড
Luminance|Luminance|ঔজ্জ্বল্য;cd/m²=Candela per m²=ক্যান্ডেলা/বর্গমিটার;nit=Nit=নিট;lambert=Lambert=ল্যাম্বার্ট;stilb=Stilb=স্টিলব;cd/ft²=Candela per ft²=ক্যান্ডেলা/বর্গফুট;ft-lambert=Foot-lambert=ফুট-ল্যাম্বার্ট
Illuminance|Amount of light|আলোর পরিমাণ;lx=Lux=লাক্স;lm/m²=Lumen per m²=লুমেন/বর্গমিটার;fc=Foot-candle=ফুট-ক্যান্ডেল;phot=Phot=ফট
Radiation|Radiation dose|বিকিরণ;mSv=Millisievert=মিলিসিভার্ট;Sv=Sievert=সিভার্ট;mGy=Milligray=মিলিগ্রে;Gy=Gray=গ্রে;rem=Rem=রেম;rad=Rad=র‍্যাড
Radioactivity|Radioactivity|তেজস্ক্রিয়তা;Bq=Becquerel=বেকেরেল;kBq=Kilobecquerel=কিলোবেকেরেল;MBq=Megabecquerel=মেগাবেকেরেল;Ci=Curie=কুরি;mCi=Millicurie=মিলিকুরি;µCi=Microcurie=মাইক্রোকুরি;Rd=Rutherford=রাদারফোর্ড
Magnetic flux density|Magnetic field|চৌম্বক ক্ষেত্র;T=Tesla=টেসলা;mT=Millitesla=মিলিটেসলা;µT=Microtesla=মাইক্রোটেসলা;G=Gauss=গাউস;gamma=Gamma=গামা
Angle|Angle|কোণ;deg=Degree=ডিগ্রি;rad=Radian=রেডিয়ান;grad=Gradian=গ্রেডিয়ান;turn=Full turn=পূর্ণ চক্র
Units and fractions|Fractions|ভগ্নাংশ;unit=One=একটি;half=Half=অর্ধেক;quarter=Quarter=সিকি;pair=Pair=জোড়া;dozen=Dozen=ডজন;score=Score=কুড়ি;gross=Gross=গ্রোস;%=Percent=শতাংশ;‰=Per thousand=প্রতি হাজারে
SI prefixes|SI prefixes|SI উপসর্গ;unit=One=একক;kilo=Kilo=কিলো;mega=Mega=মেগা;giga=Giga=গিগা;tera=Tera=টেরা;peta=Peta=পেটা;hecto=Hecto=হেক্টো;deca=Deca=ডেকা;deci=Deci=ডেসি;centi=Centi=সেন্টি;milli=Milli=মিলি;micro=Micro=মাইক্রো;nano=Nano=ন্যানো;pico=Pico=পিকো;femto=Femto=ফেমটো
Astronomical distance|Space distance|মহাকাশের দূরত্ব;ly=Light year=আলোকবর্ষ;AU=Astronomical unit=পৃথিবী-সূর্য দূরত্ব;pc=Parsec=পারসেক;km=Kilometre=কিলোমিটার;Mm=Megametre=মেগামিটার;m=Metre=মিটার
Typography|Type size|ছাপার অক্ষরের মাপ;pt=Point=পয়েন্ট;px=Pixel=পিক্সেল;mm=Millimetre=মিলিমিটার;cm=Centimetre=সেন্টিমিটার;in=Inch=ইঞ্চি;pica=Pica=পাইকা;twip=Twip=টুইপ
"""
    private val SIGNS = mapOf("deg" to "°", "unit" to "1", "half" to "1/2", "quarter" to "1/4", "pair" to "2", "dozen" to "12", "score" to "20", "gross" to "144", "deca" to "da", "hecto" to "h", "kilo" to "k", "mega" to "M", "giga" to "G", "tera" to "T", "peta" to "P", "deci" to "d", "centi" to "c", "milli" to "m", "micro" to "µ", "nano" to "n", "pico" to "p", "femto" to "f")

    /** The sign as it is shown beside the name. */
    fun sign(u: PageUnit): String = SIGNS[u.sign] ?: u.sign

    val GROUPS: List<PageGroup> = TEXT.trim().lines().map { line ->
        val cells = line.split(';')
        val (title, en, bn) = cells[0].split('|')
        val own = UnitConvert.GROUPS.first { it.title == title }
        val named = cells.drop(1).map { c -> c.split('=').let { p -> own.units.first { it.name == p[0] }.let { u -> PageUnit(u.name, p[1], p[2], u.factor, u.inverse) } } }
        PageGroup(title, en, bn, (LOCAL[title] ?: emptyList()) + named, own.temperature)
    }
    private val byTitle = GROUPS.associateBy { it.title }
    fun group(title: String): PageGroup? = byTitle[title]

    val TOPICS: List<PageTopic> = listOf(
        PageTopic("Dimension", "মাত্রা", "Length, area, volume", "দৈর্ঘ্য, ক্ষেত্রফল, আয়তন", "Length", listOf("Length", "Area", "Volume")),
        PageTopic("Useful", "প্রয়োজনীয়", "Time, fuel", "সময়, জ্বালানি", "Time", listOf("Time", "Fuel")),
        PageTopic("Mechanics", "বলবিদ্যা", "Pressure, mass and weight, force, torque", "চাপ, ভর ও ওজন, বল, টর্ক", "Mass", listOf("Mass", "Pressure", "Force", "Torque")),
        PageTopic("Motion", "গতি", "Speed, acceleration, flow, frequency", "বেগ, ত্বরণ, প্রবাহ, কম্পাঙ্ক", "Speed", listOf("Speed", "Acceleration", "Flow", "Frequency", "Angular speed")),
        PageTopic("Chemistry", "রসায়ন", "Density, viscosity, mineral content", "ঘনত্ব, সান্দ্রতা, খনিজের পরিমাণ", "Density", listOf("Density", "Dynamic viscosity", "Mineralization", "Kinematic viscosity")),
        PageTopic("Computing", "কম্পিউটিং", "Data, data speed", "ডেটা, ডেটার গতি", "Data", listOf("Data", "Data transfer", "Data (1KB=1000B)")),
        PageTopic("Energy", "শক্তি", "Energy, power, temperature", "শক্তি, ক্ষমতা, তাপমাত্রা", "Energy", listOf("Energy", "Power", "Temperature")),
        PageTopic("Electricity", "বিদ্যুৎ", "Current, voltage, resistance, charge", "কারেন্ট, ভোল্টেজ, রোধ, চার্জ", "Charge", listOf("Current", "Voltage", "Resistance", "Charge", "Capacitance")),
        PageTopic("Optics", "আলোকবিজ্ঞান", "Luminance, amount of light", "ঔজ্জ্বল্য, আলোর পরিমাণ", "Luminance", listOf("Luminance", "Illuminance")),
        PageTopic("Radioactivity", "তেজস্ক্রিয়তা", "Radiation, radioactivity", "বিকিরণ, তেজস্ক্রিয়তা", "Radiation", listOf("Radiation", "Radioactivity")),
        PageTopic("Magnetism", "চুম্বকত্ব", "Magnetic field", "চৌম্বক ক্ষেত্র", "Magnetic flux density", listOf("Magnetic flux density")),
        PageTopic("Mathematics", "গণিত", "Angle, fractions, SI prefixes", "কোণ, ভগ্নাংশ, SI উপসর্গ", "Angle", listOf("Angle", "Units and fractions", "SI prefixes", "Astronomical distance")),
        PageTopic("Other", "অন্যান্য", "Type size", "ছাপার অক্ষরের মাপ", "Typography", listOf("Typography")),
    )
    fun topicOf(title: String): Int = TOPICS.indexOfFirst { title in it.groups }.coerceAtLeast(0)

    /** The unit that stands in the second box when a measure is opened for the first time. */
    fun partner(g: PageGroup, from: PageUnit): PageUnit {
        val named = g.units.filter { it.key != from.key }
        return if (from.local) named.firstOrNull { it.local } ?: named.first() else named.firstOrNull { !it.local } ?: from
    }

    private fun base(g: PageGroup, x: Double, u: PageUnit): Double = if (g.temperature) when (u.sign) { "°F" -> (x - 32.0) * 5.0 / 9.0; "K" -> x - 273.15; else -> x } else if (u.inverse) u.factor / x else x * u.factor
    private fun unbase(g: PageGroup, b: Double, u: PageUnit): Double = if (g.temperature) when (u.sign) { "°F" -> b * 9.0 / 5.0 + 32.0; "K" -> b + 273.15; else -> b } else if (u.inverse) u.factor / b else b / u.factor

    /** [x] of the unit [from] in the unit [to], or null when there is no answer (a fuel value of 0). */
    fun convert(g: PageGroup, x: Double, from: PageUnit, to: PageUnit): Double? = (if (from.key == to.key) x else unbase(g, base(g, x, from), to)).takeIf { !it.isNaN() && !it.isInfinite() }

    /** Two amounts of one measure added or taken from each other, in the unit [to]. */
    fun add(g: PageGroup, a: Double, ua: PageUnit, b: Double, ub: PageUnit, minus: Boolean, to: PageUnit): Double = (a * ua.factor + (if (minus) -1.0 else 1.0) * b * ub.factor) / to.factor

    /** What the first measure makes with each other one: title of the second to title of the answer. */
    fun partners(first: String, divide: Boolean): List<Pair<String, String>> = UnitConvert.PAIRS.filter { it.key.first == first && it.key.second == (if (divide) '/' else '*') }.map { it.key.third to it.value }

    /** Two amounts multiplied or divided, in the unit [to] of the answer's measure, or null when divided by zero. */
    fun times(a: Double, ua: PageUnit, b: Double, ub: PageUnit, divide: Boolean, g1: String, g2: String, answer: PageGroup, to: PageUnit): Double? {
        // The base units of this page's measures are those of UnitConvert; kg, m, s and N fit together, litre and gram-like ones are brought to them first
        val x = a * ua.factor * SCALE.getOrDefault(g1, 1.0)
        val y = b * ub.factor * SCALE.getOrDefault(g2, 1.0)
        if (divide && y == 0.0) return null
        return (if (divide) x / y else x * y) / SCALE.getOrDefault(answer.title, 1.0) / to.factor
    }
    // One base unit of the measure in SI units: a litre is 0.001 m³, a litre per second 0.001 m³/s
    private val SCALE = mapOf("Volume" to 0.001, "Flow" to 0.001)

    /**
     * A result with [digits] figures that count; from a million on every figure before the point is shown, and very large or very small
     * ones are written with a power of ten. English digits without commas.
     */
    fun text(x: Double, digits: Int = 6): String {
        if (x == 0.0) return "0"
        val a = Math.abs(x)
        if (a >= 1e15 || a < 1e-7) {
            val p = Math.floor(Math.log10(a)).toInt()
            var m = BigDecimal(x).movePointLeft(p).round(MathContext(digits, RoundingMode.HALF_UP)).stripTrailingZeros()
            var q = p
            if (m.abs() >= BigDecimal.TEN) { m = m.movePointLeft(1).stripTrailingZeros(); q++ }
            return m.toPlainString() + "×10" + q.toString().map { c -> if (c == '-') '⁻' else "⁰¹²³⁴⁵⁶⁷⁸⁹"[c - '0'] }.joinToString("")
        }
        // The last figure of a double is not exact; 15 figures first take its dust away
        val clean = BigDecimal(x).round(MathContext(15, RoundingMode.HALF_UP))
        val r = if (a >= Math.pow(10.0, digits.toDouble())) clean.setScale(0, RoundingMode.HALF_UP) else clean.round(MathContext(digits, RoundingMode.HALF_UP))
        return r.stripTrailingZeros().toPlainString()
    }
}
