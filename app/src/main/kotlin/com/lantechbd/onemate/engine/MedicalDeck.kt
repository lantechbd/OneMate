package com.lantechbd.onemate.engine

import java.util.Random

/** One study card: a question and its answer in English and Bengali; [group] holds the cards whose answers can stand in for each other as wrong choices. */
class MedCard(val cat: Int, val group: String, val qEn: String, val qBn: String, val aEn: String, val aBn: String)

/**
 * Catalog M38: the cards of Flashcards and quiz. Textbook formulas, score parts and usual adult reference ranges,
 * written in our own words. Ranges differ between laboratories; the answers are for revision, not for decisions.
 */
object MedicalDeck {
    const val FORMULAS = 1
    const val SCORES = 2
    const val VALUES = 3

    val cards: List<MedCard> = listOf(
        // Formulas
        MedCard(FORMULAS, "f", "BMI", "BMI", "weight (kg) ÷ height² (m²)", "ওজন (kg) ÷ উচ্চতা² (m²)"),
        MedCard(FORMULAS, "f", "Mean arterial pressure", "মিন আর্টেরিয়াল প্রেশার (MAP)", "diastolic + ⅓ × (systolic − diastolic)", "ডায়াস্টোলিক + ⅓ × (সিস্টোলিক − ডায়াস্টোলিক)"),
        MedCard(FORMULAS, "f", "Pulse pressure", "পালস প্রেশার", "systolic − diastolic", "সিস্টোলিক − ডায়াস্টোলিক"),
        MedCard(FORMULAS, "f", "Anion gap", "অ্যানায়ন গ্যাপ", "Na − (Cl + HCO₃)", "Na − (Cl + HCO₃)"),
        MedCard(FORMULAS, "f", "Calcium corrected for albumin", "অ্যালবুমিন ধরে সংশোধিত ক্যালসিয়াম", "Ca + 0.8 × (4 − albumin g/dL)", "Ca + 0.8 × (4 − অ্যালবুমিন g/dL)"),
        MedCard(FORMULAS, "f", "Bazett corrected QT", "Bazett সংশোধিত QT", "QT ÷ √RR (RR in seconds)", "QT ÷ √RR (RR সেকেন্ডে)"),
        MedCard(FORMULAS, "f", "Parkland formula for burns (adult)", "পোড়ার Parkland সূত্র (প্রাপ্তবয়স্ক)", "4 mL × kg × % burned in 24 h; half in the first 8 h", "4 mL × kg × পোড়া % ২৪ ঘণ্টায়; অর্ধেক প্রথম ৮ ঘণ্টায়"),
        MedCard(FORMULAS, "f", "Cockcroft-Gault creatinine clearance", "Cockcroft-Gault ক্রিয়েটিনিন ক্লিয়ারেন্স", "(140 − age) × kg ÷ (72 × creatinine mg/dL); × 0.85 in women", "(140 − বয়স) × kg ÷ (72 × ক্রিয়েটিনিন mg/dL); নারীতে × 0.85"),
        MedCard(FORMULAS, "f", "Calculated serum osmolality", "হিসাবে সিরাম অসমোলালিটি", "2 × Na + glucose ÷ 18 + urea ÷ 2.8 (mg/dL)", "2 × Na + গ্লুকোজ ÷ 18 + ইউরিয়া ÷ 2.8 (mg/dL)"),
        MedCard(FORMULAS, "f", "Alveolar-arterial (A-a) gradient", "A-a গ্রেডিয়েন্ট", "PAO₂ − PaO₂, where PAO₂ = FiO₂ × (Patm − 47) − PaCO₂ ÷ 0.8", "PAO₂ − PaO₂, যেখানে PAO₂ = FiO₂ × (Patm − 47) − PaCO₂ ÷ 0.8"),
        MedCard(FORMULAS, "f", "Cardiac output", "কার্ডিয়াক আউটপুট", "heart rate × stroke volume", "হৃদস্পন্দন × স্ট্রোক ভলিউম"),
        MedCard(FORMULAS, "f", "Maintenance fluid (4-2-1 rule)", "মেইনটেন্যান্স তরল (৪-২-১ নিয়ম)", "4 mL/kg/h for the first 10 kg, 2 for the next 10, 1 for each kg after", "প্রথম ১০ kg-এ ৪ mL/kg/h, পরের ১০ kg-এ ২, তারপর প্রতি kg-এ ১"),
        MedCard(FORMULAS, "f", "Sodium corrected for high glucose", "উচ্চ গ্লুকোজে সংশোধিত সোডিয়াম", "Na + 1.6 × (glucose − 100) ÷ 100 (glucose mg/dL)", "Na + 1.6 × (গ্লুকোজ − 100) ÷ 100 (গ্লুকোজ mg/dL)"),
        MedCard(FORMULAS, "f", "Ideal body weight, man (Devine)", "আদর্শ ওজন, পুরুষ (Devine)", "50 kg + 2.3 kg for each inch above 5 feet", "৫ ফুটের ওপরে প্রতি ইঞ্চিতে ২.৩ kg যোগ, ৫০ kg থেকে শুরু"),
        MedCard(FORMULAS, "f", "Body surface area (Mosteller)", "দেহতল (Mosteller)", "√(height cm × weight kg ÷ 3600)", "√(উচ্চতা cm × ওজন kg ÷ 3600)"),
        MedCard(FORMULAS, "f", "Naegele's rule for the due date", "প্রসবের তারিখ (Naegele নিয়ম)", "last period + 1 year − 3 months + 7 days", "শেষ মাসিক + ১ বছর − ৩ মাস + ৭ দিন"),
        MedCard(FORMULAS, "f", "Number needed to treat", "Number needed to treat (NNT)", "1 ÷ absolute risk reduction", "১ ÷ অ্যাবসলিউট রিস্ক রিডাকশন"),
        MedCard(FORMULAS, "f", "Sensitivity", "সেনসিটিভিটি", "TP ÷ (TP + FN)", "TP ÷ (TP + FN)"),
        MedCard(FORMULAS, "f", "Specificity", "স্পেসিফিসিটি", "TN ÷ (TN + FP)", "TN ÷ (TN + FP)"),
        MedCard(FORMULAS, "f", "Positive predictive value", "পজিটিভ প্রেডিক্টিভ ভ্যালু (PPV)", "TP ÷ (TP + FP)", "TP ÷ (TP + FP)"),
        MedCard(FORMULAS, "f", "P/F ratio", "P/F অনুপাত", "PaO₂ ÷ FiO₂ (FiO₂ as a fraction)", "PaO₂ ÷ FiO₂ (FiO₂ ভগ্নাংশে)"),
        // Scores
        MedCard(SCORES, "s", "Glasgow Coma Scale: range", "Glasgow Coma Scale: সীমা", "3 to 15", "৩ থেকে ১৫"),
        MedCard(SCORES, "s", "Glasgow Coma Scale: parts", "Glasgow Coma Scale: তিন অংশ", "Eye 4, Verbal 5, Motor 6 (highest scores)", "Eye ৪, Verbal ৫, Motor ৬ (সর্বোচ্চ নম্বর)"),
        MedCard(SCORES, "s", "APGAR: what is scored", "APGAR: কী কী দেখা হয়", "Appearance, Pulse, Grimace, Activity, Respiration; 0 to 2 each, at 1 and 5 minutes", "Appearance, Pulse, Grimace, Activity, Respiration; প্রতিটি ০–২, ১ ও ৫ মিনিটে"),
        MedCard(SCORES, "s", "qSOFA criteria", "qSOFA-এর শর্ত", "Breathing 22 or more, altered mentation, systolic 100 or less; 2 or more is higher risk", "শ্বাস ২২ বা বেশি, মানসিক অবস্থা বদল, সিস্টোলিক ১০০ বা কম; ২ বা বেশি হলে ঝুঁকি বেশি"),
        MedCard(SCORES, "s", "CURB-65 letters", "CURB-65-এর অক্ষর", "Confusion, Urea, Respiratory rate, Blood pressure, age 65 or more", "Confusion, Urea, Respiratory rate, Blood pressure, বয়স ৬৫ বা বেশি"),
        MedCard(SCORES, "s", "CHA₂DS₂-VASc letters (2-point ones)", "CHA₂DS₂-VASc (২ নম্বরের দুটি)", "Age 75 or more, and previous stroke or TIA", "বয়স ৭৫ বা বেশি, এবং আগের স্ট্রোক বা TIA"),
        MedCard(SCORES, "s", "Centor criteria", "Centor-এর শর্ত", "Tonsillar exudate, tender front neck nodes, fever, no cough", "টনসিলে পুঁজ, গলার সামনের গ্রন্থি ব্যথা, জ্বর, কাশি নেই"),
        MedCard(SCORES, "s", "Alvarado score: the two 2-point items", "Alvarado স্কোর: ২ নম্বরের দুটি", "Right lower belly tenderness, and raised white cells", "ডান তলপেটে চাপে ব্যথা, এবং শ্বেতকণা বেশি"),
        MedCard(SCORES, "s", "SIRS: how many criteria make it positive", "SIRS: কয়টি শর্তে পজিটিভ", "2 or more of 4 (temperature, heart rate, breathing, white cells)", "৪টির মধ্যে ২ বা বেশি (তাপমাত্রা, হৃদস্পন্দন, শ্বাস, শ্বেতকণা)"),
        MedCard(SCORES, "s", "Maximum APGAR score", "APGAR-এর সর্বোচ্চ নম্বর", "10", "১০"),
        // Usual adult reference ranges
        MedCard(VALUES, "v", "Sodium", "সোডিয়াম", "135 to 145 mmol/L", "১৩৫ থেকে ১৪৫ mmol/L"),
        MedCard(VALUES, "v", "Potassium", "পটাশিয়াম", "3.5 to 5.0 mmol/L", "৩.৫ থেকে ৫.০ mmol/L"),
        MedCard(VALUES, "v", "Chloride", "ক্লোরাইড", "98 to 106 mmol/L", "৯৮ থেকে ১০৬ mmol/L"),
        MedCard(VALUES, "v", "Bicarbonate (venous)", "বাইকার্বনেট (শিরা)", "22 to 28 mmol/L", "২২ থেকে ২৮ mmol/L"),
        MedCard(VALUES, "v", "Total calcium", "মোট ক্যালসিয়াম", "8.5 to 10.5 mg/dL", "৮.৫ থেকে ১০.৫ mg/dL"),
        MedCard(VALUES, "v", "Fasting glucose", "ফাস্টিং গ্লুকোজ", "70 to 99 mg/dL (3.9 to 5.5 mmol/L)", "৭০ থেকে ৯৯ mg/dL (৩.৯ থেকে ৫.৫ mmol/L)"),
        MedCard(VALUES, "v", "Arterial pH", "আর্টেরিয়াল pH", "7.35 to 7.45", "৭.৩৫ থেকে ৭.৪৫"),
        MedCard(VALUES, "v", "Arterial PaCO₂", "আর্টেরিয়াল PaCO₂", "35 to 45 mmHg", "৩৫ থেকে ৪৫ mmHg"),
        MedCard(VALUES, "v", "Arterial PaO₂ (room air)", "আর্টেরিয়াল PaO₂ (সাধারণ বাতাসে)", "80 to 100 mmHg", "৮০ থেকে ১০০ mmHg"),
        MedCard(VALUES, "v", "Haemoglobin, adult man", "হিমোগ্লোবিন, প্রাপ্তবয়স্ক পুরুষ", "13.5 to 17.5 g/dL", "১৩.৫ থেকে ১৭.৫ g/dL"),
        MedCard(VALUES, "v", "Haemoglobin, adult woman", "হিমোগ্লোবিন, প্রাপ্তবয়স্ক নারী", "12.0 to 15.5 g/dL", "১২.০ থেকে ১৫.৫ g/dL"),
        MedCard(VALUES, "v", "Platelets", "প্লেটলেট", "150 to 450 ×10⁹/L", "১৫০ থেকে ৪৫০ ×10⁹/L"),
        MedCard(VALUES, "v", "White cell count", "শ্বেতকণা", "4 to 11 ×10⁹/L", "৪ থেকে ১১ ×10⁹/L"),
        MedCard(VALUES, "v", "Serum creatinine (adult)", "সিরাম ক্রিয়েটিনিন (প্রাপ্তবয়স্ক)", "0.6 to 1.3 mg/dL", "০.৬ থেকে ১.৩ mg/dL"),
        MedCard(VALUES, "v", "Resting heart rate (adult)", "বিশ্রামে হৃদস্পন্দন (প্রাপ্তবয়স্ক)", "60 to 100 a minute", "প্রতি মিনিটে ৬০ থেকে ১০০"),
        MedCard(VALUES, "v", "Resting breathing rate (adult)", "বিশ্রামে শ্বাসের হার (প্রাপ্তবয়স্ক)", "12 to 20 a minute", "প্রতি মিনিটে ১২ থেকে ২০"),
        MedCard(VALUES, "v", "Body temperature (usual)", "শরীরের তাপমাত্রা (সাধারণ)", "36.5 to 37.5 °C", "৩৬.৫ থেকে ৩৭.৫ °C"),
        MedCard(VALUES, "v", "INR without a blood thinner", "রক্ত-পাতলাকারী ওষুধ ছাড়া INR", "0.8 to 1.2", "০.৮ থেকে ১.২"),
        MedCard(VALUES, "v", "HbA1c, normal", "HbA1c, স্বাভাবিক", "below 5.7 %", "৫.৭ % এর নিচে"),
    )

    fun ofCategory(cat: Int): List<MedCard> = if (cat == 0) cards else cards.filter { it.cat == cat }

    /** Four choices for [card]: its own answer and three different ones from its group, in a shuffled order; [bn] picks the language. */
    fun options(card: MedCard, rnd: Random, bn: Boolean): Pair<List<String>, Int> {
        fun ans(c: MedCard) = if (bn) c.aBn else c.aEn
        val own = ans(card)
        val others = cards.filter { it.group == card.group && ans(it) != own }.map { ans(it) }.distinct().shuffled(rnd).take(3)
        val all = (others + own).shuffled(rnd)
        return all to all.indexOf(own)
    }
}
