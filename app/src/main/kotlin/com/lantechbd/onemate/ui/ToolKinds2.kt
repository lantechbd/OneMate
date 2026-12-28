package com.lantechbd.onemate.ui

import com.lantechbd.onemate.engine.Calc2
import com.lantechbd.onemate.engine.Electrical
import com.lantechbd.onemate.engine.Civil
import com.lantechbd.onemate.engine.Electronics
import com.lantechbd.onemate.engine.Mechanical
import com.lantechbd.onemate.engine.Engineering
import com.lantechbd.onemate.engine.NumberTheory
import com.lantechbd.onemate.engine.Stats3
import com.lantechbd.onemate.engine.DateTools
import com.lantechbd.onemate.engine.Finance
import com.lantechbd.onemate.engine.Geometry
import com.lantechbd.onemate.engine.Polynomial
import com.lantechbd.onemate.engine.Stats2

/** The Finance tool: money over time, loans, cash flows and depreciation. */
internal fun financeKinds(): List<ToolKind> = listOf(
    ToolKind("FV", listOf("N", "I%", "PV", "PMT"), Finance::futureValue, hint = t("Future value. N = periods, I% = rate per period; money you pay is negative", "ভবিষ্যৎ মান। N = সময়কাল, I% = প্রতি সময়ের হার; যা দেন তা ঋণাত্মক"), defaults = listOf("", "", "", "0")),
    ToolKind("PV", listOf("N", "I%", "PMT", "FV"), Finance::presentValue, hint = t("Present value of payments and a final amount", "কিস্তি ও শেষ অঙ্কের বর্তমান মান"), defaults = listOf("", "", "0", "0")),
    ToolKind("PMT", listOf("N", "I%", "PV", "FV"), Finance::payment, hint = t("The regular payment", "নিয়মিত কিস্তি"), defaults = listOf("", "", "", "0")),
    ToolKind("N", listOf("I%", "PV", "PMT", "FV"), Finance::periods, hint = t("How many periods", "কত সময়কাল লাগবে"), defaults = listOf("", "", "", "0")),
    ToolKind("I%", listOf("N", "PV", "PMT", "FV"), Finance::rate, hint = t("The rate per period in percent", "প্রতি সময়ের হার, শতকরা"), defaults = listOf("", "", "0", "")),
    ToolKind(t("Simple", "সরল সুদ"), listOf("P", "r%", "years"), Finance::simpleInterest, hint = t("Simple interest on a principal", "আসলের উপর সরল সুদ")),
    ToolKind(t("Compound", "চক্রবৃদ্ধি"), listOf("P", "r%", "per year", "years"), Finance::compoundInterest, hint = t("Compound interest; per year = times it is added each year", "চক্রবৃদ্ধি সুদ; per year = বছরে কতবার যোগ হয়"), defaults = listOf("", "", "12", "")),
    ToolKind(t("Loan", "ঋণ"), listOf("loan", "r%/yr", "years", "per year", "after k"), Finance::loan, hint = t("Equal payments; after k = balance after that many payments (0 to skip)", "সমান কিস্তি; after k = এতটা কিস্তির পর বাকি (না চাইলে 0)"), defaults = listOf("", "", "", "12", "0"), columns = 5),
    ToolKind("NPV", listOf("r%", "C0", "C1", "C2", "C3", "C4", "C5"), Finance::npv, hint = t("Net present value; C0 is paid now, then one amount per period", "নিট বর্তমান মান; C0 এখন, তারপর প্রতি সময়ে এক অঙ্ক"), defaults = listOf("", "", "", "0", "0", "0", "0"), columns = 4),
    ToolKind("IRR", listOf("C0", "C1", "C2", "C3", "C4", "C5"), Finance::irr, hint = t("Rate of return of a list of cash flows (C0 is usually negative)", "নগদ প্রবাহের মুনাফার হার (C0 সাধারণত ঋণাত্মক)"), defaults = listOf("", "", "", "0", "0", "0"), columns = 3),
    ToolKind(t("Straight line", "সমহার ক্ষয়"), listOf("cost", "salvage", "life", "year"), Finance::straightLine, hint = t("Depreciation spread evenly over the life", "আয়ুষ্কাল জুড়ে সমান ক্ষয়")),
    ToolKind(t("Declining", "হ্রাসমান ক্ষয়"), listOf("cost", "salvage", "life", "year", "factor"), Finance::declining, hint = t("Declining balance; factor 2 = double declining", "হ্রাসমান জের; factor 2 = দ্বিগুণ হার"), defaults = listOf("", "0", "", "", "2"), columns = 5),
    ToolKind(t("Margin", "মার্জিন"), listOf("cost", "%"), Finance::margin, hint = t("Selling price from cost: with margin on price, and with markup on cost", "খরচ থেকে বিক্রয়মূল্য: মূল্যের উপর মার্জিনে ও খরচের উপর মার্কআপে")),
)

/** More statistics: distributions, tests and confidence intervals. */
internal fun statsPlusKinds(): List<ToolKind> {
    val noLimit = t("For no limit type −99999 or 99999", "সীমা না থাকলে −99999 বা 99999 লিখুন")
    return listOf(
        ToolKind("t Dist", listOf("lower", "upper", "df"), Stats2::tDist, hint = "P(lower ≤ T ≤ upper).  $noLimit"),
        ToolKind("Inv t", listOf("area", "df"), Stats2::tInv, hint = t("The t with P(T ≤ t) = area", "যে t এর জন্য P(T ≤ t) = area")),
        ToolKind("χ² Dist", listOf("lower", "upper", "df"), Stats2::chiDist, hint = "P(lower ≤ χ² ≤ upper).  $noLimit", defaults = listOf("0", "", "")),
        ToolKind("Inv χ²", listOf("area", "df"), Stats2::chiInv, hint = t("The χ² with P(X ≤ χ²) = area", "যে χ² এর জন্য P(X ≤ χ²) = area")),
        ToolKind("F Dist", listOf("lower", "upper", "df1", "df2"), Stats2::fDist, hint = "P(lower ≤ F ≤ upper).  $noLimit", defaults = listOf("0", "", "", "")),
        ToolKind("Inv F", listOf("area", "df1", "df2"), Stats2::fInv, hint = t("The F with P(X ≤ F) = area", "যে F এর জন্য P(X ≤ F) = area")),
        ToolKind(t("Geometric", "জ্যামিতিক"), listOf("k", "p"), Stats2::geometric, hint = t("First success on trial k", "k-তম চেষ্টায় প্রথম সফলতা")),
        ToolKind(t("Neg. binomial", "ঋণাত্মক দ্বিপদী"), listOf("x", "r", "p"), Stats2::negativeBinomial, hint = t("The r-th success comes on trial x", "r-তম সফলতা x-তম চেষ্টায়")),
        ToolKind(t("Hypergeo.", "অতিজ্যামিতিক"), listOf("x", "N", "K", "n"), Stats2::hypergeometric, hint = t("x successes when n are drawn from N holding K successes", "N এর মধ্যে K সফল থেকে n টা তুললে x টা সফল")),
        ToolKind("z Test", listOf("mean", "μ₀", "σ", "n"), Stats2::zTest, hint = t("Test of a mean when σ is known", "σ জানা থাকলে গড়ের পরীক্ষা")),
        ToolKind("t Test", listOf("mean", "μ₀", "s", "n"), Stats2::tTest, hint = t("Test of a mean from a sample", "নমুনা থেকে গড়ের পরীক্ষা")),
        ToolKind("2-t Test", listOf("mean1", "s1", "n1", "mean2", "s2", "n2"), Stats2::twoSampleT, hint = t("Compares two sample means", "দুই নমুনার গড়ের তুলনা"), columns = 3),
        ToolKind("χ² Test", listOf("O1", "O2", "O3", "O4", "E1", "E2", "E3", "E4"), Stats2::chiTest, hint = t("Observed against expected counts; leave unused cells 0", "প্রাপ্ত ও প্রত্যাশিত সংখ্যা; ব্যবহার না হলে 0"), defaults = listOf("", "", "0", "0", "", "", "0", "0")),
        ToolKind(t("CI mean", "গড়ের সীমা"), listOf("mean", "s", "n", "conf %", "σ known"), Stats2::confidenceMean, hint = t("Confidence interval for a mean", "গড়ের আস্থার ব্যবধি"), defaults = listOf("", "", "", "95", "0"), columns = 5, picks = mapOf(4 to Choice.yesNo())),
        ToolKind(t("CI prop.", "অনুপাতের সীমা"), listOf("x", "n", "conf %"), Stats2::confidenceProportion, hint = t("Confidence interval of a proportion", "অনুপাতের আস্থার ব্যবধি"), defaults = listOf("", "", "95")),
        ToolKind("ANOVA", listOf("mean1", "s1", "n1", "mean2", "s2", "n2", "mean3", "s3", "n3"), Stats3::anova, hint = t("One-way ANOVA of three groups from their mean, standard deviation and size", "তিন দলের গড়, সাধারণ বিচ্যুতি ও সংখ্যা থেকে এক-মুখী ANOVA"), columns = 3),
        ToolKind("2-prop z", listOf("x1", "n1", "x2", "n2"), Stats3::twoProportions, hint = t("Compares two proportions (successes and trials of each)", "দুই অনুপাতের তুলনা (প্রতিটির সফল ও মোট চেষ্টা)")),
        ToolKind("r×c χ²", listOf("a11", "a12", "a13", "a14", "a21", "a22", "a23", "a24", "a31", "a32", "a33", "a34", "a41", "a42", "a43", "a44"), Stats3::table, hint = t("Independence test of a table up to 4×4: type the counts row by row; rows and columns left at 0 are ignored", "৪×৪ পর্যন্ত সারণির স্বাধীনতার পরীক্ষা: সারি ধরে গণনা লিখুন; ০ রাখা সারি ও কলাম বাদ যায়"), defaults = List(16) { "0" }, columns = 4),
        ToolKind("2×2 χ²", listOf("a", "b", "c", "d"), Stats3::contingency, hint = t("Independence test of a 2×2 table: a b on the first row, c d on the second", "২×২ সারণির স্বাধীনতার পরীক্ষা: প্রথম সারিতে a b, দ্বিতীয়তে c d")),
        ToolKind(t("Sign test", "চিহ্ন পরীক্ষা"), listOf("k", "n"), Stats3::signTest, hint = t("Non-parametric sign test: k plus signs out of n pairs", "নন-প্যারামেট্রিক চিহ্ন পরীক্ষা: n জোড়ার k টা ধনাত্মক")),
        ToolKind("Mann-Whitney", listOf("n1", "n2", "A1", "A2", "A3", "A4", "A5", "A6", "B1", "B2", "B3", "B4", "B5", "B6"), Stats3::mannWhitney, hint = t("Non-parametric test of two samples (3 to 6 values each); write 0 in unused boxes", "দুই নমুনার নন-প্যারামেট্রিক পরীক্ষা (প্রতিটিতে ৩ থেকে ৬ মান); অব্যবহৃত ঘরে 0 লিখুন"), defaults = listOf("", "", "", "", "", "", "0", "0", "", "", "", "", "0", "0"), columns = 4),
        ToolKind(t("Slope CI", "ঢালের সীমা"), listOf("slope", "SE", "n", "conf %"), Stats3::slopeInterval, hint = t("Confidence interval of a regression slope", "রিগ্রেশন ঢালের আস্থার ব্যবধি"), defaults = listOf("", "", "", "95")),
    )
}

/** Shape formulas. */
internal fun geometryKinds(): List<ToolKind> = listOf(
    ToolKind(t("Triangle SSS", "ত্রিভুজ ৩ বাহু"), listOf("a", "b", "c"), Geometry::triangleSSS, diagram = "tri_sss", hint = t("Three sides: area, angles, circles", "তিন বাহু: ক্ষেত্রফল, কোণ, বৃত্ত")),
    ToolKind(t("Triangle SAS", "ত্রিভুজ ২ বাহু+কোণ"), listOf("b", "c", "A°"), Geometry::triangleSAS, diagram = "tri_sas", hint = t("Two sides and the angle between them (degrees)", "দুই বাহু ও মাঝের কোণ (ডিগ্রি)")),
    ToolKind(t("Triangle ASA", "ত্রিভুজ ২ কোণ+বাহু"), listOf("B°", "C°", "a"), Geometry::triangleASA, diagram = "tri_asa", hint = t("Two angles and the side between them", "দুই কোণ ও মাঝের বাহু")),
    ToolKind(t("Circle", "বৃত্ত"), listOf("r"), Geometry::circle, diagram = "circle"),
    ToolKind(t("Sector", "বৃত্তকলা"), listOf("r", "angle°"), Geometry::sector, diagram = "sector", hint = t("Arc, sector and segment of a circle", "বৃত্তচাপ, বৃত্তকলা ও বৃত্তাংশ")),
    ToolKind(t("Polygon", "বহুভুজ"), listOf("sides", "length"), Geometry::polygon, diagram = "polygon", hint = t("Regular polygon", "সুষম বহুভুজ")),
    ToolKind(t("2 points", "২ বিন্দু"), listOf("x1", "y1", "x2", "y2"), Geometry::twoPoints, diagram = "two_points", hint = t("Distance, midpoint and the line through them", "দূরত্ব, মধ্যবিন্দু ও সরলরেখা")),
    ToolKind(t("3 points", "৩ বিন্দু"), listOf("x1", "y1", "x2", "y2", "x3", "y3"), Geometry::threePoints, diagram = "three_points", hint = t("Area of the triangle and its centroid", "ত্রিভুজের ক্ষেত্রফল ও ভরকেন্দ্র"), columns = 3),
    ToolKind(t("Sphere", "গোলক"), listOf("r"), Geometry::sphere),
    ToolKind(t("Cylinder", "চোঙ"), listOf("r", "h"), Geometry::cylinder),
    ToolKind(t("Cone", "শঙ্কু"), listOf("r", "h"), Geometry::cone),
    ToolKind(t("Box", "আয়তঘন"), listOf("l", "w", "h"), Geometry::box),
)

/** Date calculations (the date is typed as day, month, year). */
internal fun dateKinds(): List<ToolKind> = listOf(
    ToolKind(t("Days between", "দিনের ব্যবধান"), listOf("d1", "m1", "y1", "d2", "m2", "y2"), DateTools::between, hint = t("Days from the first date to the second", "প্রথম তারিখ থেকে দ্বিতীয় তারিখ পর্যন্ত দিন"), columns = 3),
    ToolKind(t("Add days", "দিন যোগ"), listOf("d", "m", "y", "days"), DateTools::addDays, hint = t("The date after adding days (a minus number goes back)", "দিন যোগ করলে কোন তারিখ (ঋণাত্মক হলে পেছনে)")),
    ToolKind(t("Weekday", "বার"), listOf("d", "m", "y"), DateTools::weekday, hint = t("Which day of the week a date falls on", "তারিখটা সপ্তাহের কোন বার")),
    ToolKind(t("Age", "বয়স"), listOf("d", "m", "y", "d", "m", "y"), DateTools::age, hint = t("Birth date first, then the date to count to", "আগে জন্মতারিখ, তারপর যে তারিখ পর্যন্ত গুনবেন"), columns = 3),
)

/** Equations of degree 5 to 8 and the eigenvalues of a 2×2 matrix. */
internal fun polynomialKinds(): List<ToolKind> {
    val letters = "abcdefghi"
    val degrees = (2..8).map { deg ->
        val labels = (0..deg).map { letters[it].toString() }
        ToolKind(
            t("Degree $deg", "$deg ঘাত"), labels, { v -> Polynomial.solve(v) },
            hint = t("Type the ${deg + 1} numbers from the highest power down; all roots are shown", "সবচেয়ে বড় ঘাত থেকে ${deg + 1}টা সংখ্যা লিখুন; সব মূল দেখাবে"),
            columns = if (deg + 1 > 5) 5 else deg + 1,
        )
    }
    return degrees + ToolKind(t("Eigen 2×2", "আইগেন ২×২"), listOf("a", "b", "c", "d"), Calc2::eigen2, hint = t("Eigenvalues and unit eigenvectors of [[a, b], [c, d]]", "[[a, b], [c, d]] এর আইগেনমান ও একক আইগেনভেক্টর"))
}

/** Number theory: modular arithmetic, totient, counting and common divisors. */
internal fun numberTheoryKinds(): List<ToolKind> = listOf(
    ToolKind("aᵇ mod n", listOf("a", "b", "n"), NumberTheory::modPow, hint = t("Power modulo n, also for very large numbers", "n দিয়ে ভাগশেষে ঘাত, বিশাল সংখ্যাতেও")),
    ToolKind("a⁻¹ mod n", listOf("a", "n"), NumberTheory::modInverse, hint = t("Modular inverse of a", "a এর মডুলার বিপরীত")),
    ToolKind("φ(n)", listOf("n"), NumberTheory::totient, hint = t("Euler totient and the prime factors of n", "অয়লারের φ ও n এর মৌলিক উৎপাদক")),
    ToolKind("nPr · nCr", listOf("n", "r"), NumberTheory::arrangements, hint = t("Arrangements, combinations and the row of Pascal's triangle", "বিন্যাস, সমাবেশ ও পাস্কাল ত্রিভুজের সারি")),
    ToolKind("GCD · LCM", listOf("a", "b", "c", "d"), NumberTheory::gcdLcm, hint = t("Of up to four whole numbers; 0 skips a box", "চারটা পর্যন্ত পূর্ণসংখ্যার; 0 দিলে বাক্স বাদ"), defaults = listOf("", "", "0", "0")),
)

/** Electrical, mechanical and civil formulas. */
internal fun engineeringKinds(): List<ToolKind> = listOf(
    ToolKind(t("Ohm", "ওম"), listOf(t("Voltage", "ভোল্টেজ"), t("Current", "কারেন্ট")), Engineering::ohm, hint = t("Resistance and power from volts and amps", "ভোল্ট ও অ্যাম্পিয়ার থেকে রোধ ও ক্ষমতা"), mainRow = "R", signed = false, panel = "resistor",
        units = listOf(listOf("µV" to "0.000001", "mV" to "0.001", "V" to "1", "kV" to "1000", "MV" to "1000000"), listOf("nA" to "0.000000001", "µA" to "0.000001", "mA" to "0.001", "A" to "1", "kA" to "1000")), unitStart = listOf(2, 3)),
    ToolKind(t("AC power", "এসি ক্ষমতা"), listOf("V", "I", "pf"), Engineering::acPower, hint = t("Apparent, real and reactive power; pf = power factor", "আপাত, প্রকৃত ও রিয়্যাকটিভ ক্ষমতা; pf = পাওয়ার ফ্যাক্টর"), defaults = listOf("", "", "1"), panel = "gen:ptri"),
    ToolKind("R ∥ ‒", listOf("R1", "R2", "R3", "R4"), Engineering::resistors, hint = t("Series and parallel total; 0 skips a box", "সিরিজ ও প্যারালাল মোট; 0 দিলে বাক্স বাদ"), defaults = listOf("", "", "0", "0"), panel = "gen:plain"),
    ToolKind("RC", listOf("R Ω", "C µF"), Engineering::rcCircuit, hint = t("Time constant and cut-off frequency", "সময় ধ্রুবক ও কাট-অফ ফ্রিকোয়েন্সি"), panel = "gen:rc"),
    ToolKind("XL · XC", listOf("f Hz", "L mH", "C µF"), Engineering::reactance, hint = t("Reactances and resonance frequency", "রি-অ্যাকট্যান্স ও রেজোন্যান্স ফ্রিকোয়েন্সি"), panel = "gen:xlxc"),
    ToolKind(t("Colour code", "রঙ কোড"), listOf("Ω"), Engineering::colorCode, hint = t("Colour bands of a resistor value", "রোধের মানের রঙের ব্যান্ড"), panel = "gen:colorcode"),
    ToolKind(t("Beam", "বিম"), listOf("L m", "P N", "E GPa", "I cm⁴"), Engineering::beam, hint = t("Simply supported beam, load P in the middle", "দুই প্রান্তে বসানো বিম, মাঝখানে লোড P"), defaults = listOf("", "", "200", ""), panel = "gen:me_Engineering_beam"),
    ToolKind(t("Shaft", "শ্যাফট"), listOf("rpm", "N·m"), Engineering::shaftPower, hint = t("Power from speed and torque", "গতি ও টর্ক থেকে ক্ষমতা"), panel = "gen:me_Engineering_shaftPower"),
    ToolKind(t("Gears", "গিয়ার"), listOf("driver teeth", "driven teeth", "rpm", "N·m"), Engineering::gears, hint = t("Ratio, output speed and torque", "অনুপাত, আউটপুট গতি ও টর্ক"), panel = "gen:me_Engineering_gears"),
    ToolKind(t("Stress", "পীড়ন"), listOf("F N", "A mm²", "L mm", "E GPa"), Engineering::stress, hint = t("Stress, strain and stretch of a bar", "দণ্ডের পীড়ন, বিকৃতি ও দৈর্ঘ্যবৃদ্ধি"), defaults = listOf("", "", "", "200"), panel = "gen:me_Engineering_stress"),
    ToolKind(t("Concrete", "কংক্রিট"), listOf("L m", "W m", "H m", "cement", "sand", "stone"), Engineering::concrete, hint = t("Materials for a slab; mix parts such as 1 : 2 : 4", "স্ল্যাবের মালমসলা; মিশ্রণ যেমন ১ : ২ : ৪"), defaults = listOf("", "", "", "1", "2", "4"), columns = 3, panel = "gen:me_Engineering_concrete"),
    ToolKind(t("Rebar", "রড"), listOf("dia mm", "length m", "count"), Engineering::rebar, hint = t("Weight of steel bars (d²/162 kg per metre)", "রডের ওজন (d²/162 কেজি প্রতি মিটার)"), defaults = listOf("", "", "1"), panel = "gen:me_Engineering_rebar"),
    ToolKind(t("Slope", "ঢাল"), listOf("rise", "run"), Engineering::slope, hint = t("Grade, angle and length", "ঢালের হার, কোণ ও দৈর্ঘ্য"), panel = "gen:me_Engineering_slope"),
    ToolKind(t("3-phase", "থ্রি-ফেজ"), listOf("V line", "I line", "pf"), Engineering::threePhase, hint = t("Three-phase power", "তিন-ফেজ ক্ষমতা"), defaults = listOf("", "", "1"), panel = "gen:ptri3"),
    ToolKind(t("Divider", "ডিভাইডার"), listOf("Vin", "R1", "R2"), Engineering::divider, hint = t("Voltage divider", "ভোল্টেজ ডিভাইডার"), panel = "gen:divider"),
    ToolKind("LED R", listOf("supply V", "LED V", "LED mA"), Engineering::led, hint = t("Series resistor for a LED", "LED-র সাথে সিরিজ রোধ"), defaults = listOf("", "2", "20"), panel = "ledr"),
    ToolKind(t("Transformer", "ট্রান্সফরমার"), listOf("Vp", "Np", "Ns", "Is A"), Engineering::transformer, hint = t("Ideal transformer", "আদর্শ ট্রান্সফরমার"), panel = "gen:xfmr"),
    ToolKind(t("Battery", "ব্যাটারি"), listOf("mAh", "load mA", "eff %"), Engineering::battery, hint = t("Run time of a battery", "ব্যাটারি কতক্ষণ চলবে"), defaults = listOf("", "", "85"), panel = "gen:plain"),
    ToolKind(t("Gas", "গ্যাস"), listOf("P kPa", "V L", "T °C"), Engineering::idealGas, hint = t("Ideal gas law: amount of gas", "আদর্শ গ্যাস সূত্র: গ্যাসের পরিমাণ"), defaults = listOf("101.325", "", "25"), panel = "gen:me_Engineering_idealGas"),
    ToolKind(t("Heat", "তাপ"), listOf("m kg", "c J/kg·K", "from °C", "to °C"), Engineering::heat, hint = t("Heat to change a temperature (water c = 4186)", "তাপমাত্রা বদলাতে তাপ (পানির c = 4186)"), defaults = listOf("", "4186", "", ""), panel = "gen:me_Engineering_heat"),
    ToolKind(t("Column", "স্তম্ভ"), listOf("E GPa", "I cm⁴", "L m", "ends"), Engineering::buckling, hint = t("Euler buckling load", "অয়লারের বাকলিং লোড"), defaults = listOf("200", "", "", "1"), panel = "gen:me_Engineering_buckling", picks = mapOf(3 to Choice.v("1" to t("Pinned both ends", "দুই মাথা পিন"), "0.7" to t("Fixed and pinned", "এক মাথা ফিক্সড, এক মাথা পিন"), "0.5" to t("Fixed both ends", "দুই মাথা ফিক্সড"), "2" to t("Fixed and free", "এক মাথা ফিক্সড, এক মাথা খোলা")))),
    ToolKind(t("Manning", "ম্যানিং"), listOf("n", "R m", "S", "A m²"), Engineering::manning, hint = t("Open channel velocity and flow", "খোলা নালার বেগ ও প্রবাহ"), panel = "gen:me_Engineering_manning"),
    // Electrical mode (catalog E3 to E16); new kinds go at the end so the numbers in catalog links stay the same
    ToolKind(t("kW → A", "kW → A"), listOf("kW", "V", "pf", "eff %"), Electrical::currentFromPower, hint = t("Current of a load from kW; also kVA and HP", "kW থেকে লোডের কারেন্ট; সাথে kVA ও HP"), defaults = listOf("", "230", "0.8", "100"), panel = "gen:kwflow"),
    ToolKind(t("Cable size", "তারের সাইজ"), listOf("I A", "length m", "V", "drop %"), Electrical::cableSize, hint = t("Smallest wire for the allowed voltage drop (one-way length)", "অনুমোদিত ভোল্টেজ ড্রপে সবচেয়ে ছোট তার (এক দিকের দৈর্ঘ্য)"), defaults = listOf("", "", "230", "3"), panel = "gen:cable"),
    ToolKind(t("Volt drop", "ভোল্টেজ ড্রপ"), listOf("I A", "length m", "mm²", "V"), Electrical::voltageDrop, hint = t("Voltage drop and loss of a copper cable (one-way length)", "তামার তারে ভোল্টেজ ড্রপ ও লস (এক দিকের দৈর্ঘ্য)"), defaults = listOf("", "", "", "230"), panel = "gen:vdrop"),
    ToolKind(t("MCB", "MCB"), listOf("load W", "V", "pf"), Electrical::breaker, hint = t("Load current and the next breaker size", "লোডের কারেন্ট ও পরের ব্রেকার সাইজ"), defaults = listOf("", "230", "1"), panel = "gen:mcb"),
    ToolKind(t("House load", "বাড়ির লোড"), listOf("lights W", "fans W", "sockets W", "heavy W", "demand %", "V"), Electrical::houseLoad, hint = t("Total load, current and main breaker; heavy = AC, heater, pump", "মোট লোড, কারেন্ট ও মেইন ব্রেকার; heavy = এসি, হিটার, পাম্প"), defaults = listOf("0", "0", "0", "0", "70", "230"), columns = 3, panel = "gen:house"),
    ToolKind(t("Bill", "বিল"), listOf("W", "hours/day", "days", "price/kWh"), Electrical::bill, hint = t("Units used and their cost", "খরচ হওয়া ইউনিট ও তার দাম"), defaults = listOf("", "", "30", ""), panel = "gen:bill"),
    ToolKind(t("IPS/UPS", "IPS/UPS"), listOf("battery V", "Ah", "batteries", "load W", "eff %", "depth %"), Electrical::backup, hint = t("Backup time; depth = usable part of the battery", "ব্যাকআপ সময়; depth = ব্যাটারির ব্যবহারযোগ্য অংশ"), defaults = listOf("12", "", "1", "", "85", "80"), columns = 3, panel = "gen:backup"),
    ToolKind(t("Solar", "সোলার"), listOf("kWh/day", "sun hours", "loss %", "panel W", "battery V", "backup days"), Electrical::solar, hint = t("Array size and panel count; battery V 0 = no battery", "অ্যারের সাইজ ও প্যানেলের সংখ্যা; battery V 0 = ব্যাটারি নেই"), defaults = listOf("", "4.5", "20", "550", "0", "1"), columns = 3, panel = "gen:solar"),
    ToolKind(t("Motor", "মোটর"), listOf("HP", "V", "pf", "eff %"), Electrical::motor, hint = t("Full-load current of a motor", "মোটরের ফুল-লোড কারেন্ট"), defaults = listOf("", "400", "0.85", "88"), panel = "gen:motor"),
    ToolKind(t("PF capacitor", "PF ক্যাপাসিটর"), listOf("kW", "pf now", "pf wanted", "V", "Hz"), Electrical::pfCapacitor, hint = t("Capacitor bank to raise the power factor", "পাওয়ার ফ্যাক্টর বাড়াতে ক্যাপাসিটর ব্যাংক"), defaults = listOf("", "", "0.95", "400", "50"), columns = 3, panel = "gen:pfcap"),
    ToolKind(t("Generator", "জেনারেটর"), listOf("running W", "starting W", "pf", "spare %"), Electrical::generator, hint = t("Generator size; starting W = extra watts while motors start", "জেনারেটরের সাইজ; starting W = মোটর চালুর সময়ের বাড়তি ওয়াট"), defaults = listOf("", "0", "0.8", "20"), panel = "gen:gensize"),
    ToolKind("AWG", listOf("AWG"), Electrical::awg, hint = t("AWG number to mm and mm²; 1/0 = 0, 2/0 = −1, 4/0 = −3", "AWG নম্বর থেকে mm ও mm²; 1/0 = 0, 2/0 = −1, 4/0 = −3"), panel = "gen:awgmm"),
    // Electronics mode (catalog EL2 to EL18); links eng@34 to eng@43
    ToolKind(t("SMD resistor", "SMD রেজিস্টর"), listOf("code"), Electronics::smdResistor, hint = t("Value of the 3 or 4 digit code printed on a chip resistor, for example 472 = 4.7 kΩ", "চিপ রেজিস্টরে ছাপা ৩ বা ৪ অঙ্কের কোডের মান, যেমন 472 = 4.7 kΩ"), panel = "gen:smd"),
    ToolKind(t("Capacitor code", "ক্যাপাসিটর কোড"), listOf("code"), Electronics::capacitorCode, hint = t("Value of the code on a capacitor, for example 104 = 100 nF", "ক্যাপাসিটরের কোডের মান, যেমন 104 = 100 nF"), panel = "gen:capcode"),
    ToolKind(t("Inductor code", "ইন্ডাক্টর কোড"), listOf("code"), Electronics::inductorCode, hint = t("3 digit inductor code in µH, for example 472 = 4700 µH", "৩ অঙ্কের ইন্ডাক্টর কোড µH-এ, যেমন 472 = 4700 µH"), panel = "gen:indcode"),
    ToolKind(t("E-series", "E-সিরিজ"), listOf("value Ω", "series"), Electronics::eSeries, hint = t("Nearest standard resistor values; series 6, 12, 24, 48, 96 or 192", "সবচেয়ে কাছের স্ট্যান্ডার্ড রেজিস্টর মান; সিরিজ ৬, ১২, ২৪, ৪৮, ৯৬ বা ১৯২"), defaults = listOf("", "24"), panel = "gen:eseries"),
    ToolKind("555", listOf("R1 kΩ", "R2 kΩ", "C µF"), Electronics::timer555, hint = t("555 timer: astable frequency and duty, and the one-shot pulse (R2 = 0 shows only the pulse)", "555 টাইমার: অ্যাস্টেবল ফ্রিকোয়েন্সি ও ডিউটি, আর একবারের পালস (R2 = 0 হলে শুধু পালস)"), panel = "gen:555"),
    ToolKind(t("Op-amp", "Op-amp"), listOf("Rf kΩ", "Rin kΩ", "Vin V"), Electronics::opAmp, hint = t("Gain and output of the inverting and the non-inverting amplifier", "ইনভার্টিং ও নন-ইনভার্টিং অ্যামপ্লিফায়ারের গেইন ও আউটপুট"), defaults = listOf("", "", "1"), panel = "gen:opamp"),
    ToolKind("LM317", listOf("R1 Ω", "R2 Ω", "wanted V", "Vin V", "load mA"), Electronics::regulator, hint = t("Output of an LM317 from R1 and R2, R2 for a wanted voltage, and the heat in the regulator (0 skips a box)", "R1 ও R2 থেকে LM317-এর আউটপুট, চাওয়া ভোল্টের জন্য R2, আর রেগুলেটরের তাপ (0 দিলে বাক্স বাদ)"), defaults = listOf("240", "0", "0", "0", "0"), columns = 3, panel = "gen:lm317"),
    ToolKind(t("Zener", "জেনার"), listOf("Vin V", "Vz V", "load mA", "Iz min mA"), Electronics::zener, hint = t("Series resistor and powers of a Zener shunt regulator", "জেনার শান্ট রেগুলেটরের সিরিজ রোধ ও ক্ষমতা"), defaults = listOf("", "", "", "5"), panel = "gen:zener"),
    ToolKind(t("AWG · SWG", "AWG · SWG"), listOf("dia mm"), Electronics::wireGauge, hint = t("The AWG and SWG sizes nearest to a measured wire diameter", "মাপা তারের ব্যাসের সবচেয়ে কাছের AWG ও SWG সাইজ"), panel = "gen:awg"),
    ToolKind(t("Pinout", "পিনআউট"), listOf("connector"), Electronics::pinout, hint = t("Pins of a common connector", "প্রচলিত কানেক্টরের পিন"), defaults = listOf("1"), panel = "gen:pinout", picks = mapOf(0 to Choice.list(com.lantechbd.onemate.engine.Electronics.pinoutNames()))),
    // Mechanical mode (catalog MC4 to MC18); links eng@44 to eng@55
    ToolKind(t("Metal weight", "ধাতুর ওজন"), listOf("material", "shape", "A mm", "B mm", "length mm", "qty"), Mechanical::metalWeight, hint = t("A = diameter, side, width, outer dia or across flats; B = thickness or wall", "A = ব্যাস/বাহু/প্রস্থ/বাইরের ব্যাস; B = পুরুত্ব বা দেয়াল"), defaults = listOf("1", "1", "", "0", "", "1"), columns = 3, panel = "gen:me_Mechanical_metalWeight", picks = mapOf(0 to Choice.n(t("Steel", "স্টিল"), t("Stainless steel", "স্টেইনলেস স্টিল"), t("Aluminium", "অ্যালুমিনিয়াম"), t("Copper", "তামা"), t("Brass", "পিতল"), t("Cast iron", "ঢালাই লোহা")), 1 to Choice.n(t("Round bar", "গোল রড"), t("Square bar", "বর্গ রড"), t("Flat or plate", "ফ্ল্যাট বা প্লেট"), t("Pipe", "পাইপ"), t("Hexagon", "ষড়ভুজ")))),
    ToolKind(t("Belt drive", "বেল্ট ড্রাইভ"), listOf("rpm", "driver D mm", "driven D mm", "centre mm"), Mechanical::beltDrive, hint = t("Driven speed, belt length, wrap angle and belt speed", "চালিত গতি, বেল্টের দৈর্ঘ্য, জড়ানো কোণ ও বেল্টের গতি"), panel = "gen:me_Mechanical_beltDrive"),
    ToolKind(t("Chain drive", "চেইন ড্রাইভ"), listOf("driver teeth", "driven teeth", "pitch mm", "centre mm", "rpm"), Mechanical::chainDrive, hint = t("Ratio, driven speed, chain links and sprocket diameters (pitch 12.7 = 08B)", "অনুপাত, চালিত গতি, চেইনের লিংক ও স্প্রকেটের ব্যাস (পিচ 12.7 = 08B)"), defaults = listOf("", "", "12.7", "", ""), columns = 3, panel = "gen:me_Mechanical_chainDrive"),
    ToolKind(t("Spring", "স্প্রিং"), listOf("wire d mm", "coil D mm", "coils", "G GPa", "deflect mm"), Mechanical::spring, hint = t("Round-wire compression spring: rate, force and stress; coil D is the mean diameter", "গোল তারের কমপ্রেশন স্প্রিং: রেট, বল ও পীড়ন; coil D = গড় ব্যাস"), defaults = listOf("", "", "", "79", "0"), columns = 3, panel = "gen:me_Mechanical_spring"),
    ToolKind(t("Bolt torque", "বোল্ট টর্ক"), listOf("dia mm", "pitch mm", "proof MPa", "preload %", "K"), Mechanical::boltTorque, hint = t("Tightening torque for a preload; M10 pitch 1.5, class 8.8 proof about 600 MPa", "প্রিলোডের জন্য টাইট করার টর্ক; M10 পিচ 1.5, ক্লাস 8.8 প্রুফ প্রায় 600 MPa"), defaults = listOf("", "", "600", "75", "0.2"), columns = 3, panel = "gen:me_Mechanical_boltTorque"),
    ToolKind(t("Thread", "থ্রেড"), listOf("dia mm", "pitch mm"), Mechanical::thread, hint = t("Metric thread: tap drill, pitch and minor diameters", "মেট্রিক থ্রেড: ট্যাপ ড্রিল, পিচ ও মাইনর ব্যাস"), panel = "gen:me_Mechanical_thread"),
    ToolKind(t("Speed & feed", "স্পিড ও ফিড"), listOf("cutter D mm", "Vc m/min", "teeth", "fz mm", "depth mm", "width mm"), Mechanical::speedFeed, hint = t("Spindle rpm, feed and removal rate from the cutter's chart values", "কাটারের চার্টের মান থেকে রপম, ফিড ও কাটার হার"), defaults = listOf("", "", "", "", "0", "0"), columns = 3, panel = "gen:me_Mechanical_speedFeed"),
    ToolKind(t("Bolt circle", "বোল্ট সার্কেল"), listOf("circle D mm", "holes", "start °"), Mechanical::boltCircle, hint = t("Hole positions on a circle, centre at (0, 0)", "বৃত্তে ছিদ্রের অবস্থান, কেন্দ্র (0, 0)"), defaults = listOf("", "6", "0"), panel = "gen:me_Mechanical_boltCircle"),
    ToolKind(t("Fit", "ফিট"), listOf("hole size", "hole +", "hole −", "shaft size", "shaft +", "shaft −"), Mechanical::fit, hint = t("Clearance or interference from the size and the signed deviations of a hole and a shaft", "ছিদ্র ও শ্যাফটের মাপ ও চিহ্নসহ বিচ্যুতি থেকে ক্লিয়ারেন্স বা ইন্টারফেরেন্স"), defaults = listOf("", "0", "0", "", "0", "0"), columns = 3),
    ToolKind(t("Cylinder", "সিলিন্ডার"), listOf("bore mm", "rod mm", "bar", "stroke mm", "L/min"), Mechanical::cylinder, hint = t("Hydraulic or pneumatic cylinder: forces, oil volume and speeds (flow 0 skips speeds)", "হাইড্রলিক বা নিউম্যাটিক সিলিন্ডার: বল, তেলের আয়তন ও গতি (flow 0 হলে গতি বাদ)"), defaults = listOf("", "", "", "0", "0"), columns = 3, panel = "gen:me_Mechanical_cylinder"),
    ToolKind(t("Pipe flow", "পাইপ প্রবাহ"), listOf("L/s", "inner D mm", "length m", "rough mm"), Mechanical::pipeFlow, hint = t("Water speed and friction loss in a full pipe", "ভরা পাইপে পানির বেগ ও ঘর্ষণ ক্ষতি"), defaults = listOf("", "", "0", "0.045"), panel = "gen:me_Mechanical_pipeFlow"),
    ToolKind(t("AC tonnage", "এসি টনেজ"), listOf("room m²", "people", "equip W", "lights W", "W per m²"), Mechanical::acTonnage, hint = t("Rough air conditioner size for a room", "ঘরের জন্য এসির মোটামুটি সাইজ"), defaults = listOf("", "0", "0", "0", "140"), columns = 3, panel = "gen:me_Mechanical_acTonnage"),
    // Civil mode (catalog CV2 to CV17); links eng@56 to eng@68
    ToolKind(t("Irregular land", "অনিয়মিত জমি"), listOf("corners", "unit", "x1", "y1", "x2", "y2", "x3", "y3", "x4", "y4", "x5", "y5", "x6", "y6"), Civil::irregularLand, hint = t("Area of a field from its corners in order (3 to 6); unused corners 0", "ক্রম ধরে কোণার বিন্দু থেকে জমির ক্ষেত্রফল (৩ থেকে ৬টি); অব্যবহৃত কোণা 0"), defaults = listOf("4", "2", "", "", "", "", "", "", "0", "0", "0", "0", "0", "0"), columns = 4, panel = "gen:me_Civil_irregularLand", picks = mapOf(1 to Choice.n(t("Metres", "মিটার"), t("Feet", "ফুট")))),
    ToolKind(t("Feet & inches", "ফুট ও ইঞ্চি"), listOf("ft", "in", "+ ft", "+ in"), Civil::feetInches, hint = t("Add two lengths written in feet and inches", "ফুট-ইঞ্চিতে লেখা দুই দৈর্ঘ্য যোগ"), defaults = listOf("0", "0", "0", "0"), panel = "gen:me_Civil_feetInches"),
    ToolKind(t("Bricks", "ইট"), listOf("wall L m", "wall H m", "brick L", "brick W", "brick H", "mortar", "openings m²", "waste %"), Civil::bricks, hint = t("Bricks and mortar of a wall (brick sizes and mortar joint in mm)", "দেয়ালের ইট ও মশলা (ইটের মাপ ও জোড় মিমিতে)"), defaults = listOf("", "", "240", "115", "70", "10", "0", "5"), columns = 4, panel = "gen:me_Civil_bricks"),
    ToolKind(t("Plaster", "প্লাস্টার"), listOf("area m²", "thick mm", "sand parts", "waste %"), Civil::plaster, hint = t("Cement and sand for plaster; mix 1 : sand parts", "প্লাস্টারের সিমেন্ট ও বালু; মিশ্রণ ১ : sand parts"), defaults = listOf("", "12", "4", "10"), panel = "gen:me_Civil_plaster"),
    ToolKind(t("Members", "সদস্য"), listOf("number", "L m", "W m", "D m", "cement", "sand", "stone"), Civil::members, hint = t("Concrete of slabs, beams, columns or footings and their materials; mix parts such as 1 : 2 : 4", "স্ল্যাব, বিম, কলাম বা ফুটিংয়ের কংক্রিট ও মালমসলা; মিশ্রণ যেমন ১ : ২ : ৪"), defaults = listOf("1", "", "", "", "1", "2", "4"), columns = 4, panel = "gen:me_Civil_members"),
    ToolKind(t("Tiles", "টাইলস"), listOf("room L m", "room W m", "tile L mm", "tile W mm", "joint mm", "waste %", "per box"), Civil::tiles, hint = t("Number of floor tiles; tiles per box 0 skips the box count", "মেঝের টাইলসের সংখ্যা; per box 0 হলে বাক্স গণনা বাদ"), defaults = listOf("", "", "600", "600", "3", "10", "0"), columns = 4, panel = "gen:me_Civil_tiles"),
    ToolKind(t("Paint", "রঙ"), listOf("area m²", "coats", "m²/L", "openings m²", "waste %"), Civil::paint, hint = t("Paint needed; coverage is printed on the tin", "কত রঙ লাগবে; কভারেজ টিনে লেখা থাকে"), defaults = listOf("", "2", "10", "0", "5"), columns = 3, panel = "gen:me_Civil_paint"),
    ToolKind(t("Cut & fill", "কাটা ও ভরাট"), listOf("L m", "W m", "depth m", "swell %", "truck m³"), Civil::cutFill, hint = t("Earth volume, loose volume after digging and truck loads", "মাটির আয়তন, খোঁড়ার পর ফোলা আয়তন ও ট্রাকের সংখ্যা"), defaults = listOf("", "", "", "20", "0"), columns = 3, panel = "gen:me_Civil_cutFill"),
    ToolKind(t("Water tank", "পানির ট্যাংক"), listOf("shape", "A m", "B m", "H m", "fill %", "people", "L/person"), Civil::waterTank, hint = t("Box: A = length, B = width. Cylinder: A = diameter, B = 0. People 0 skips the days", "বাক্স: A = দৈর্ঘ্য, B = প্রস্থ। চোঙ: A = ব্যাস, B = 0। people 0 হলে দিন বাদ"), defaults = listOf("1", "", "", "", "100", "0", "135"), columns = 4, panel = "gen:me_Civil_waterTank", picks = mapOf(0 to Choice.n(t("Box", "বাক্স"), t("Cylinder", "সিলিন্ডার")))),
    ToolKind(t("Stairs", "সিঁড়ি"), listOf("total rise mm", "riser mm", "tread mm"), Civil::stairs, hint = t("Steps, riser, tread and slope; tread 0 = automatic", "ধাপ, রাইজার, ট্রেড ও ঢাল; tread 0 = স্বয়ংক্রিয়"), defaults = listOf("", "170", "0"), panel = "gen:me_Civil_stairs"),
    ToolKind(t("Bar cutting", "রড কাটা"), listOf("outer L mm", "dia mm", "45° bends", "90° bends", "135° bends", "9d hooks"), Civil::barCutting, hint = t("Cutting length and weight of a bent bar from its outer length and bends", "বাইরের দৈর্ঘ্য ও বাঁক থেকে বাঁকানো রডের কাটার দৈর্ঘ্য ও ওজন"), defaults = listOf("", "", "0", "0", "0", "0"), columns = 3, panel = "gen:me_Civil_barCutting"),
    ToolKind(t("Shuttering", "শাটারিং"), listOf("member", "L m", "W m", "D m", "count"), Civil::shuttering, hint = t("Formwork area", "ফর্মওয়ার্কের ক্ষেত্রফল"), defaults = listOf("1", "", "", "", "1"), columns = 3, panel = "gen:me_Civil_shuttering", picks = mapOf(0 to Choice.n(t("Slab", "স্ল্যাব"), t("Beam", "বীম"), t("Column", "কলাম"), t("Wall", "দেয়াল")))),
    ToolKind(t("House cost", "বাড়ির খরচ"), listOf("floor ft²", "floors", "rate/ft²", "extra %", "reserve %"), Civil::houseCost, hint = t("Rough cost from the area and your builder's rate", "ক্ষেত্রফল ও ঠিকাদারের রেট থেকে মোটামুটি খরচ"), defaults = listOf("", "1", "", "10", "5"), columns = 3, panel = "gen:me_Civil_houseCost"),
    // Electronics again (catalog EL1, EL6, EL10, EL16 in full); links eng@69 to eng@72
    ToolKind(t("Colour bands", "রঙের ব্যান্ড"), listOf("bands", "band 1", "band 2", "band 3", "band 4", "band 5"), Electronics::colourBands, hint = t("Value of a resistor from its colour bands", "কালার ব্যান্ড থেকে রেজিস্টরের মান"), defaults = listOf("4", "", "", "", "10", "0"), columns = 3, panel = "gen:bands", picks = mapOf(0 to Choice.v("4" to t("4 bands", "৪ ব্যান্ড"), "5" to t("5 bands", "৫ ব্যান্ড")), 1 to Choice.from(0, t("Black", "কালো"), t("Brown", "বাদামি"), t("Red", "লাল"), t("Orange", "কমলা"), t("Yellow", "হলুদ"), t("Green", "সবুজ"), t("Blue", "নীল"), t("Violet", "বেগুনি"), t("Grey", "ধূসর"), t("White", "সাদা"), t("Gold", "সোনালি"), t("Silver", "রুপালি")), 2 to Choice.from(0, t("Black", "কালো"), t("Brown", "বাদামি"), t("Red", "লাল"), t("Orange", "কমলা"), t("Yellow", "হলুদ"), t("Green", "সবুজ"), t("Blue", "নীল"), t("Violet", "বেগুনি"), t("Grey", "ধূসর"), t("White", "সাদা"), t("Gold", "সোনালি"), t("Silver", "রুপালি")), 3 to Choice.from(0, t("Black", "কালো"), t("Brown", "বাদামি"), t("Red", "লাল"), t("Orange", "কমলা"), t("Yellow", "হলুদ"), t("Green", "সবুজ"), t("Blue", "নীল"), t("Violet", "বেগুনি"), t("Grey", "ধূসর"), t("White", "সাদা"), t("Gold", "সোনালি"), t("Silver", "রুপালি")), 4 to Choice.from(0, t("Black", "কালো"), t("Brown", "বাদামি"), t("Red", "লাল"), t("Orange", "কমলা"), t("Yellow", "হলুদ"), t("Green", "সবুজ"), t("Blue", "নীল"), t("Violet", "বেগুনি"), t("Grey", "ধূসর"), t("White", "সাদা"), t("Gold", "সোনালি"), t("Silver", "রুপালি")), 5 to Choice.from(0, t("Black", "কালো"), t("Brown", "বাদামি"), t("Red", "লাল"), t("Orange", "কমলা"), t("Yellow", "হলুদ"), t("Green", "সবুজ"), t("Blue", "নীল"), t("Violet", "বেগুনি"), t("Grey", "ধূসর"), t("White", "সাদা"), t("Gold", "সোনালি"), t("Silver", "রুপালি")))),
    ToolKind("R · C · L", listOf("kind", "1", "2", "3", "4"), Electronics::combine, hint = t("Series and parallel totals. 0 skips a box", "সিরিজ ও প্যারালাল মোট। 0 দিলে বাক্স বাদ"), defaults = listOf("1", "", "", "0", "0"), columns = 5, panel = "gen:combine", picks = mapOf(0 to Choice.n(t("Resistors", "রেজিস্টর"), t("Capacitors", "ক্যাপাসিটর"), t("Inductors", "ইন্ডাক্টর")))),
    ToolKind("RC · RL", listOf("R Ω", "C µF", "L mH"), Electronics::rcRl, hint = t("Time constant and cut-off of an RC and an RL circuit; 0 skips C or L", "RC ও RL সার্কিটের সময় ধ্রুবক ও কাট-অফ; 0 দিলে C বা L বাদ"), defaults = listOf("", "0", "0"), panel = "gen:rc"),
    ToolKind(t("Battery pack", "ব্যাটারি প্যাক"), listOf("cell V", "cell mAh", "series", "parallel", "load mA", "usable %"), Electronics::batteryPack, hint = t("Voltage, capacity, energy and run time of a pack", "প্যাকের ভোল্টেজ, ক্যাপাসিটি, শক্তি ও চলার সময়"), defaults = listOf("3.7", "", "1", "1", "0", "85"), columns = 3, mainRow = "run time", signed = false, panel = "gen:pack"),
) + mechanicalAdvancedKinds() + civilAdvancedKinds() + engineeringExtraKinds()
