package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Advanced Medical calculators, doses, bedside scores and special calculators (catalog M22 to M43). Dose tools only do
 * arithmetic on numbers the user types from the label or the hospital protocol; they hold no drug list.
 */
object MedicalAdv2 {
    private fun fail(n: String) = MedKit.fail(n)
    private fun r(l: String, d: Double) = MedKit.r(l, d)
    private fun text(l: String, v: String) = MedKit.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MedKit.d(v, i)
    private fun done(rows: List<EqRow>, note: String? = null) = MedKit.done(rows, note)
    private const val DOSE_NOTE = "Arithmetic only: the dose per kg, the limits and the strength must come from the product label or the hospital protocol, and a second person should check"

    /** M22: drip rate (v = volume mL, minutes, drop factor drops/mL). */
    fun drip(v: List<BigDecimal>): EqResult {
        val vol = d(v, 0); val min = d(v, 1); val df = d(v, 2)
        if (vol <= 0.0 || min <= 0.0 || df <= 0.0) return fail("Volume, minutes and drop factor must be above zero")
        val perMin = vol * df / min
        return done(listOf(r("rate (mL/h)", vol / min * 60.0), r("drops a minute", perMin), r("seconds for one drop", 60.0 / perMin)), "Drop factor is printed on the set: 10, 15 or 20 for a usual set, 60 for a micro-drip set. $DOSE_NOTE")
    }

    /** M22: pump rate from a dose by weight, or the dose from a rate (v = drug mg in the bag, bag mL, weight kg, dose mcg/kg/min, rate mL/h; rate 0 means find the rate). */
    fun infusion(v: List<BigDecimal>): EqResult {
        val mg = d(v, 0); val ml = d(v, 1); val kg = d(v, 2); val dose = d(v, 3); val rate = d(v, 4)
        if (mg <= 0.0 || ml <= 0.0 || kg <= 0.0 || dose < 0.0 || rate < 0.0) return fail("Drug, bag volume and weight must be above zero; dose and rate cannot be below zero")
        val conc = mg * 1000.0 / ml
        val rows = arrayListOf(r("strength (mcg/mL)", conc))
        if (rate > 0.0) {
            val dm = rate * conc / 60.0 / kg
            rows += r("dose (mcg/kg/min)", dm); rows += r("dose (mcg/min)", rate * conc / 60.0); rows += r("drug per hour (mg/h)", rate * conc / 1000.0)
        } else {
            if (dose <= 0.0) return fail("Type a dose, or a rate to find the dose")
            val rt = dose * kg * 60.0 / conc
            rows += r("pump rate (mL/h)", rt); rows += r("dose (mcg/min)", dose * kg); rows += r("drug per hour (mg/h)", dose * kg * 60.0 / 1000.0); rows += r("time the bag lasts (hours)", ml / rt)
        }
        return done(rows, "Rate = dose × weight × 60 ÷ strength. Type rate 0 to find the pump rate, or a rate to find the dose. $DOSE_NOTE")
    }

    /** M22: dilution of a strength (v = stock strength, wanted strength, final volume). */
    fun dilution(v: List<BigDecimal>): EqResult {
        val c1 = d(v, 0); val c2 = d(v, 1); val vf = d(v, 2)
        if (c1 <= 0.0 || c2 <= 0.0 || vf <= 0.0) return fail("All values must be above zero")
        if (c2 > c1) return fail("The wanted strength cannot be above the stock strength")
        val v1 = c2 * vf / c1
        return done(listOf(r("stock to take (same volume unit)", v1), r("diluent to add", vf - v1), r("dilution (1 in …)", c1 / c2)), "C₁V₁ = C₂V₂. Use the same unit for both strengths. $DOSE_NOTE")
    }

    /** M23: dose by body weight (v = weight kg, dose mg/kg, doses a day, highest single mg, highest daily mg, strength mg/mL; 0 skips a limit). */
    fun weightDose(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val dk = d(v, 1); val n = d(v, 2); val mx1 = d(v, 3); val mxd = d(v, 4); val conc = d(v, 5)
        if (w <= 0.0 || w > 300.0 || dk <= 0.0 || n < 1.0 || n > 24.0 || mx1 < 0.0 || mxd < 0.0 || conc < 0.0) return fail("Weight, dose and doses a day must be above zero; limits and strength cannot be below zero")
        var one = w * dk
        val rows = arrayListOf(r("calculated dose (mg)", one))
        if (mx1 > 0.0 && one > mx1) { one = mx1; rows += text("single-dose limit", "reached: the dose is held at the limit") }
        rows += r("dose to give (mg)", one)
        var day = one * n
        if (mxd > 0.0 && day > mxd) rows += text("daily limit", "EXCEEDED: ${ModeFmt.num(day, 4)} mg a day is above ${ModeFmt.num(mxd, 4)} mg; lower the dose or the number of doses")
        rows += r("total a day (mg)", day)
        if (conc > 0.0) rows += r("volume per dose (mL)", one / conc)
        return done(rows, "Dose = weight × dose per kg. Opioid conversion tables are not included because a wrong figure is dangerous. $DOSE_NOTE")
    }

    /** M23: highest volume of a local anaesthetic (v = weight kg, highest mg/kg from the label, strength %, adult top limit mg; 0 skips). */
    fun localAnaesthetic(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val mk = d(v, 1); val pct = d(v, 2); val cap = d(v, 3)
        if (w <= 0.0 || w > 300.0 || mk <= 0.0 || pct <= 0.0 || pct > 10.0 || cap < 0.0) return fail("Weight and mg/kg above zero, strength 0 to 10 %, limit not below zero")
        var mg = w * mk
        val rows = ArrayList<EqRow>()
        if (cap > 0.0 && mg > cap) { mg = cap; rows += text("top limit", "reached: held at the top limit") }
        rows += r("highest dose (mg)", mg); rows += r("strength (mg/mL)", pct * 10.0); rows += r("highest volume (mL)", mg / (pct * 10.0))
        return done(rows, "1 % is 10 mg/mL. The mg/kg depends on the drug and on whether adrenaline (epinephrine) is added; read it from the label. Keep the total of all sites below this")
    }

    /** M24: STOP-Bang sleep apnoea screen (v = eight yes/no boxes). */
    fun stopBang(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 7)) return fail(MedKit.FLAGS)
        val s = MedKit.sum(v, 0, 7)
        val risk = if (s >= 5) "high risk of moderate to severe sleep apnoea" else if (s >= 3) "intermediate risk" else "low risk"
        return done(listOf(r("STOP-Bang", s.toDouble()), text("risk", risk)), "One point each: snoring, tired, observed pauses, high pressure, BMI over 35, age over 50, neck over 40 cm, male. Tell the anaesthetist")
    }

    /** M24: Revised Cardiac Risk Index (v = six yes/no boxes). */
    fun rcri(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 5)) return fail(MedKit.FLAGS)
        val s = MedKit.sum(v, 0, 5)
        val pct = if (s == 0) 0.4 else if (s == 1) 0.9 else if (s == 2) 6.6 else 11.0
        return done(listOf(r("RCRI", s.toDouble()), text("class", if (s == 0) "I" else if (s == 1) "II" else if (s == 2) "III" else "IV"), r("major cardiac event after surgery in the original study (%)", pct)), "One point each: high-risk surgery, heart disease, heart failure, stroke or TIA, insulin-treated diabetes, creatinine over 2 mg/dL. Newer studies give higher percentages")
    }

    /** M24: ASA class and Mallampati class meaning (v = ASA 0-6, Mallampati 0-4; 0 skips). */
    fun asaMallampati(v: List<BigDecimal>): EqResult {
        val a = v[0].toInt(); val m = v[1].toInt()
        if (a !in 0..6 || m !in 0..4) return fail("ASA 0 to 6 and Mallampati 0 to 4 (0 skips)")
        val asa = listOf("", "healthy person", "mild systemic disease without limits (smoker, controlled pressure, mild obesity)", "severe systemic disease with some limit (poorly controlled diabetes, BMI over 40)", "severe disease that is a constant threat to life (recent heart attack, sepsis)", "dying: not expected to live without the operation", "brain-dead organ donor")
        val mal = listOf("", "I: soft palate, uvula and pillars all seen: easy view expected", "II: soft palate and uvula seen", "III: soft palate and only the base of the uvula seen: harder view", "IV: hard palate only: hardest view")
        val rows = ArrayList<EqRow>()
        if (a > 0) rows += text("ASA $a", asa[a])
        if (m > 0) rows += text("Mallampati $m", mal[m])
        if (rows.isEmpty()) return fail("Type an ASA class 1 to 6 or a Mallampati class 1 to 4")
        return done(rows, "ASA gets the letter E added for an emergency. Mallampati is judged with the patient sitting, mouth open, tongue out, no sound")
    }

    /** M25: Alvarado score for appendicitis (v = eight yes/no boxes). */
    fun alvarado(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 7)) return fail(MedKit.FLAGS)
        val w = listOf(1, 1, 1, 2, 1, 1, 2, 1)
        val s = (0..7).sumOf { w[it] * v[it].toInt() }
        val c = if (s <= 4) "appendicitis unlikely" else if (s <= 6) "possible: observe or image" else if (s <= 8) "probable: surgical review" else "very probable: surgical review"
        return done(listOf(r("Alvarado", s.toDouble()), text("reading", c)), "Points: pain moving to the right lower side 1, no appetite 1, nausea or vomiting 1, right lower tenderness 2, rebound 1, fever 1, white cells above 10 2, left shift 1")
    }

    /** M25: Glasgow-Blatchford score (v = urea mmol/L, haemoglobin g/dL, sex 1 male 2 female, systolic, pulse, black stool, fainting, liver disease, heart failure). */
    fun blatchford(v: List<BigDecimal>): EqResult {
        val u = d(v, 0); val hb = d(v, 1); val sex = v[2].toInt(); val sys = d(v, 3); val pulse = d(v, 4)
        if (u < 0.0 || hb <= 0.0 || sex !in 1..2 || sys <= 0.0 || pulse <= 0.0 || !MedKit.flags(v, 5, 8)) return fail("Urea and Hb above zero, sex 1 or 2, pressure and pulse above zero, and 0/1 in the last four boxes")
        var s = if (u >= 25.0) 6 else if (u >= 10.0) 4 else if (u >= 8.0) 3 else if (u >= 6.5) 2 else 0
        s += if (sex == 1) (if (hb < 10.0) 6 else if (hb < 12.0) 3 else if (hb < 13.0) 1 else 0) else (if (hb < 10.0) 6 else if (hb < 12.0) 1 else 0)
        s += if (sys < 90.0) 3 else if (sys < 100.0) 2 else if (sys < 110.0) 1 else 0
        s += (if (pulse >= 100.0) 1 else 0) + v[5].toInt() + 2 * v[6].toInt() + 2 * v[7].toInt() + 2 * v[8].toInt()
        return done(listOf(r("Glasgow-Blatchford", s.toDouble()), text("reading", if (s == 0) "0: very low risk, may not need admission or treatment" else if (s <= 1) "1: low risk" else "higher score means more chance of needing a transfusion, endoscopy or surgery")), "Upper gut bleeding. Urea in mmol/L (urea nitrogen mg/dL × 0.357). Points: urea up to 6, Hb up to 6, pressure up to 3, pulse 100 or more 1, black stool 1, fainting 2, liver disease 2, heart failure 2")
    }

    /** M25: BISAP for pancreatitis (v = five yes/no boxes). */
    fun bisap(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 4)) return fail(MedKit.FLAGS)
        val s = MedKit.sum(v, 0, 4)
        return done(listOf(r("BISAP", s.toDouble()), text("reading", if (s >= 3) "3 or more: higher risk of organ failure and death" else "below 3: lower risk")), "One point each: urea nitrogen over 25 mg/dL, confusion, SIRS (2 or more), age over 60, fluid around the lung")
    }

    /** M25: Ranson criteria for pancreatitis (v = eleven yes/no boxes: five on admission, six at 48 hours). */
    fun ranson(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 10)) return fail(MedKit.FLAGS)
        val a = MedKit.sum(v, 0, 4); val b = MedKit.sum(v, 5, 10); val s = a + b
        val mort = if (s <= 2) "about 2 %" else if (s <= 4) "about 15 %" else if (s <= 6) "about 40 %" else "about 100 % in the old series"
        return done(listOf(r("Ranson", s.toDouble()), text("on admission / at 48 hours", "$a of 5 / $b of 6"), text("death in the original series", mort)), "These are the cut-offs for pancreatitis NOT from gallstones: age over 55, white cells over 16, glucose over 200 mg/dL, LDH over 350, AST over 250; at 48 hours haematocrit fall over 10 points, urea nitrogen rise over 5, calcium below 8 mg/dL, PaO₂ below 60, base deficit over 4, fluid loss over 6 L. Gallstone cut-offs differ")
    }

    /** M26: Padua prediction score (v = eleven yes/no boxes). */
    fun padua(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 10)) return fail(MedKit.FLAGS)
        val w = listOf(3, 3, 3, 3, 2, 1, 1, 1, 1, 1, 1)
        val s = (0..10).sumOf { w[it] * v[it].toInt() }
        return done(listOf(r("Padua", s.toDouble()), text("clot risk", if (s >= 4) "high (4 or more): clot prevention is usually advised unless bleeding risk is high" else "low (below 4)")), "Points: active cancer 3, earlier clot 3, little movement 3, known clotting tendency 3, recent injury or surgery 2, age 70 or more 1, heart or lung failure 1, heart attack or stroke 1, infection or rheumatic disease 1, BMI 30 or more 1, hormone treatment 1")
    }

    /** M26: Caprini score by counting factors (v = age, number of 1-point factors, 2-point, 3-point, 5-point). */
    fun caprini(v: List<BigDecimal>): EqResult {
        val age = d(v, 0)
        if (age < 0.0 || age > 120.0 || (1..4).any { d(v, it) < 0.0 || d(v, it) > 40.0 }) return fail("Age 0 to 120 and counts 0 to 40")
        val agePts = if (age >= 75.0) 3 else if (age >= 61.0) 2 else if (age >= 41.0) 1 else 0
        val s = agePts + v[1].toInt() + 2 * v[2].toInt() + 3 * v[3].toInt() + 5 * v[4].toInt()
        val c = if (s == 0) "very low" else if (s <= 2) "low" else if (s <= 4) "moderate" else "high (5 or more)"
        return done(listOf(r("Caprini", s.toDouble()), text("risk", c), text("points from age", agePts.toString())), "Count the factors on your own copy of the Caprini form (minor surgery, bed rest, swollen legs, varicose veins, obesity, pregnancy and so on for 1 point; major surgery, cancer, plaster for 2; age over 75, earlier clot for 3; stroke, hip or leg fracture for 5) and type how many of each")
    }

    /** M27: cardiac output, resistance and oxygen delivery (v = pulse, stroke volume mL, output L/min, mean pressure, venous pressure, Hb g/dL, SaO₂ %, PaO₂, height cm, weight kg). */
    fun cardiacOutput(v: List<BigDecimal>): EqResult {
        val hr = d(v, 0); val sv = d(v, 1); var co = d(v, 2); val map = d(v, 3); val cvp = d(v, 4); val hb = d(v, 5); val sa = d(v, 6); val pa = d(v, 7); val h = d(v, 8); val w = d(v, 9)
        if ((0..9).any { d(v, it) < 0.0 } || sa > 100.0) return fail("Values cannot be below zero and saturation is up to 100 %")
        if (sv > 0.0 && hr > 0.0) co = hr * sv / 1000.0
        if (co <= 0.0) return fail("Type pulse and stroke volume, or the output in L/min")
        val rows = arrayListOf(r("cardiac output (L/min)", co))
        val bsa = if (h > 0.0 && w > 0.0) sqrt(h * w / 3600.0) else 0.0
        if (bsa > 0.0) { rows += r("body surface (m²)", bsa); rows += r("cardiac index (L/min/m²)", co / bsa); if (hr > 0.0) rows += r("stroke volume index (mL/m²)", co * 1000.0 / hr / bsa) }
        if (map > 0.0 && map > cvp) { rows += r("systemic vascular resistance (dyn·s/cm⁵)", 80.0 * (map - cvp) / co); if (bsa > 0.0) rows += r("SVR index (dyn·s·m²/cm⁵)", 80.0 * (map - cvp) / (co / bsa)) }
        if (hb > 0.0 && sa > 0.0) {
            val cao2 = 1.34 * hb * sa / 100.0 + 0.003 * pa
            rows += r("arterial oxygen content (mL/dL)", cao2); rows += r("oxygen delivery (mL/min)", co * cao2 * 10.0)
            if (bsa > 0.0) rows += r("oxygen delivery index (mL/min/m²)", co * cao2 * 10.0 / bsa)
        }
        return done(rows, "Usual: output 4 to 8 L/min, index 2.5 to 4, SVR 800 to 1200, oxygen delivery about 1000 mL/min. If stroke volume is typed the output is pulse × stroke volume; else the typed output is used. Body surface by Mosteller")
    }

    /** M28: ventilator numbers (v = sex 1 male 2 female, height cm, SpO₂ %, FiO₂ %, breaths a minute, tidal volume mL, plateau pressure, PEEP). */
    fun ventilator(v: List<BigDecimal>): EqResult {
        val sex = v[0].toInt(); val h = d(v, 1); val sp = d(v, 2); val fi = d(v, 3); val rr = d(v, 4); val vt = d(v, 5); val pp = d(v, 6); val pe = d(v, 7)
        if (sex !in 1..2 || h < 100.0 || h > 230.0 || sp <= 0.0 || sp > 100.0 || fi < 21.0 || fi > 100.0 || rr <= 0.0 || vt <= 0.0 || pp < 0.0 || pe < 0.0) return fail("Sex 1 or 2, height 100 to 230 cm, SpO₂ up to 100, FiO₂ 21 to 100, breathing and tidal volume above zero")
        val ibw = (if (sex == 1) 50.0 else 45.5) + 0.91 * (h - 152.4)
        val rox = (sp / (fi / 100.0)) / rr
        val rows = arrayListOf(r("ideal body weight (kg)", ibw), r("tidal volume at 6 mL/kg (mL)", 6.0 * ibw), r("tidal volume at 8 mL/kg (mL)", 8.0 * ibw), r("your tidal volume per kg ideal weight (mL/kg)", vt / ibw), r("minute ventilation (L/min)", rr * vt / 1000.0), r("ROX index", rox))
        rows += text("ROX reading", if (rox >= 4.88) "4.88 or more: lower chance that high-flow oxygen fails" else if (rox < 2.85) "below 2.85: high chance of failure; think of intubation" else "2.85 to 4.88: unsure, measure again")
        rows += r("rapid shallow breathing index (breaths/min/L)", rr / (vt / 1000.0))
        if (pp > 0.0 && pp > pe) {
            rows += r("driving pressure (cmH₂O)", pp - pe); rows += r("static compliance (mL/cmH₂O)", vt / (pp - pe))
            rows += text("pressures", (if (pp > 30.0) "plateau above 30: too high. " else "plateau 30 or below. ") + (if (pp - pe > 15.0) "Driving pressure above 15: raises risk." else "Driving pressure 15 or less."))
        }
        return done(rows, "Ideal weight uses height and sex (ARDSNet). Lung-protective tidal volume is 6 to 8 mL/kg of ideal weight. RSBI below 105 favours a successful breathing trial. Type 0 plateau pressure to skip compliance")
    }

    /** M29: ECG rate, axis and intervals (v = small boxes between two R waves, net height lead I mm, net height aVF mm, PR ms, QRS ms, QT ms). */
    fun ecg(v: List<BigDecimal>): EqResult {
        val box = d(v, 0); val i = d(v, 1); val avf = d(v, 2); val pr = d(v, 3); val qrs = d(v, 4); val qt = d(v, 5)
        if (box < 0.0 || pr < 0.0 || qrs < 0.0 || qt < 0.0) return fail("Boxes and times cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (box > 0.0) rows += r("heart rate (beats/min)", 1500.0 / box)
        if (i != 0.0 || avf != 0.0) {
            val ax = Math.toDegrees(atan2(avf, i))
            val name = when { ax >= -30.0 && ax <= 90.0 -> "normal (−30° to +90°)"; ax < -30.0 && ax >= -90.0 -> "left axis deviation"; ax > 90.0 -> "right axis deviation"; else -> "extreme axis (north-west)" }
            rows += r("QRS axis (degrees)", ax); rows += text("axis", name)
        }
        if (pr > 0.0) rows += text("PR interval", "${ModeFmt.num(pr, 4)} ms: " + if (pr < 120.0) "short (below 120)" else if (pr > 200.0) "long (above 200: first-degree block)" else "usual (120 to 200)")
        if (qrs > 0.0) rows += text("QRS width", "${ModeFmt.num(qrs, 4)} ms: " + if (qrs >= 120.0) "wide (120 or more)" else "narrow")
        if (qt > 0.0 && box > 0.0) {
            val rr = box * 0.04
            val baz = qt / sqrt(rr)
            rows += r("QTc by Bazett (ms)", baz); rows += r("QTc by Fridericia (ms)", qt / Math.cbrt(rr))
            rows += text("QTc", if (baz > 500.0) "markedly long (above 500)" else if (baz > 460.0) "long" else "not long")
        }
        if (rows.isEmpty()) return fail("Type the boxes between R waves, or the heights of lead I and aVF, or the times")
        return done(rows, "Paper 25 mm/s: one small box is 0.04 s, so rate = 1500 ÷ small boxes (300 ÷ large boxes). The axis uses the net height (up minus down) of lead I and aVF. Type 0 for what you do not have")
    }

    private fun childBand(months: Double): List<Double> = when {
        months < 12.0 -> listOf(100.0, 160.0, 30.0, 60.0)
        months < 36.0 -> listOf(90.0, 150.0, 24.0, 40.0)
        months < 72.0 -> listOf(80.0, 140.0, 22.0, 34.0)
        months < 144.0 -> listOf(70.0, 120.0, 18.0, 30.0)
        else -> listOf(60.0, 100.0, 12.0, 20.0)
    }

    /** M30: usual vital signs of a child by age (v = age months, pulse, breaths, systolic; 0 skips a measured value). */
    fun childVitals(v: List<BigDecimal>): EqResult {
        val m = d(v, 0); val hr = d(v, 1); val rr = d(v, 2); val sys = d(v, 3)
        if (m < 0.0 || m > 216.0 || hr < 0.0 || rr < 0.0 || sys < 0.0) return fail("Age 0 to 216 months; measured values cannot be below zero")
        val b = childBand(m)
        val low = if (m < 12.0) 70.0 else if (m < 144.0) 70.0 + 2.0 * (m / 12.0) else 90.0
        val rows = arrayListOf(text("usual pulse", "${ModeFmt.num(b[0], 4)} to ${ModeFmt.num(b[1], 4)} a minute"), text("usual breathing", "${ModeFmt.num(b[2], 4)} to ${ModeFmt.num(b[3], 4)} a minute"), r("lowest usual systolic (mmHg)", low))
        if (hr > 0.0) rows += text("your pulse", if (hr < b[0]) "slow for age" else if (hr > b[1]) "fast for age" else "within the usual range")
        if (rr > 0.0) rows += text("your breathing", if (rr < b[2]) "slow for age" else if (rr > b[3]) "fast for age" else "within the usual range")
        if (sys > 0.0) rows += text("your systolic", if (sys < low) "below the lowest usual: shock is possible" else "not low")
        return done(rows, "Rest values for a calm child; fever, crying and illness raise pulse and breathing. Lowest systolic = 70 + 2 × age in years for ages 1 to 10")
    }

    /** M30: fluid plan of a dehydrated child (v = weight kg, % dehydration, hours to replace). */
    fun childFluid(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val p = d(v, 1); val hrs = d(v, 2)
        if (w <= 0.0 || w > 100.0 || p < 0.0 || p > 15.0 || hrs <= 0.0 || hrs > 48.0) return fail("Weight 0 to 100 kg, dehydration 0 to 15 %, hours 1 to 48")
        val day = if (w <= 10.0) 100.0 * w else if (w <= 20.0) 1000.0 + 50.0 * (w - 10.0) else 1500.0 + 20.0 * (w - 20.0)
        val hour = if (w <= 10.0) 4.0 * w else if (w <= 20.0) 40.0 + 2.0 * (w - 10.0) else 60.0 + (w - 20.0)
        val deficit = p * w * 10.0
        val rows = arrayListOf(r("maintenance a day (mL)", day), r("maintenance an hour (mL/h)", hour), r("deficit (mL)", deficit), r("maintenance plus deficit over $hrs h (mL/h)", hour + deficit / hrs))
        rows += text("grade", if (p == 0.0) "no dehydration" else if (p < 5.0) "mild, below 5 %" else if (p < 10.0) "moderate, 5 to 9 %" else "severe, 10 % or more")
        return done(rows, "Holliday-Segar: 100, 50, 20 mL/kg a day (4, 2, 1 mL/kg/h). Deficit = % × weight × 10 mL. Oral rehydration is first choice when the child can drink; newborns and shock need a doctor's plan")
    }

    /** M30: paediatric early warning score (v = behaviour 0-3, heart and circulation 0-3, breathing 0-3, nebuliser or repeated vomiting 0/1). */
    fun pews(v: List<BigDecimal>): EqResult {
        if ((0..2).any { d(v, it) < 0.0 || d(v, it) > 3.0 || d(v, it) != v[it].toInt().toDouble() } || !MedKit.flags(v, 3, 3)) return fail("Each of the first three is 0 to 3; the last is 0 or 1")
        val s = MedKit.sum(v, 0, 2) + 2 * v[3].toInt()
        val act = when { s <= 2 -> "routine watching"; s == 3 -> "watch more often and tell the nurse in charge"; s == 4 -> "urgent review by a doctor"; else -> "emergency review: call for help now" }
        return done(listOf(r("PEWS", s.toDouble()), text("usual action", act)), "Behaviour: 0 playing or sleeping, 1 sleepy, 2 irritable, 3 lethargic. Heart: 0 pink, 1 pale, 2 grey or slow refill, 3 grey and mottled with fast pulse. Breathing: 0 normal, 1 working harder, 2 much harder, 3 grunting. Local escalation rules come first")
    }

    /** M31: fetal weight by Hadlock (v = BPD, HC, AC, FL in cm; 0 skips BPD or HC). */
    fun hadlock(v: List<BigDecimal>): EqResult {
        val bpd = d(v, 0); val hc = d(v, 1); val ac = d(v, 2); val fl = d(v, 3)
        if (bpd < 0.0 || hc < 0.0 || ac <= 0.0 || fl <= 0.0 || bpd > 15.0 || hc > 45.0 || ac > 50.0 || fl > 11.0) return fail("AC and FL above zero; BPD up to 15, HC up to 45, AC up to 50, FL up to 11 cm")
        val lg: Double; val which: String
        if (bpd > 0.0 && hc > 0.0) { lg = 1.3596 - 0.00386 * ac * fl + 0.0064 * hc + 0.00061 * bpd * ac + 0.0424 * ac + 0.174 * fl; which = "Hadlock with BPD, HC, AC, FL" }
        else if (hc > 0.0) { lg = 1.326 - 0.00326 * ac * fl + 0.0107 * hc + 0.0438 * ac + 0.158 * fl; which = "Hadlock with HC, AC, FL" }
        else { lg = 1.304 + 0.05281 * ac + 0.1938 * fl - 0.004 * ac * fl; which = "Hadlock with AC, FL" }
        val g = Math.pow(10.0, lg)
        return done(listOf(r("estimated fetal weight (g)", g), r("in pounds", g / 453.592), text("formula used", which)), "Weight comes with an error of about 10 to 15 %. BPD = biparietal diameter, HC = head, AC = abdomen, FL = femur length, all in cm. Compare with a growth chart for the weeks of pregnancy")
    }

    /** M33: Centor (McIsaac) score for sore throat (v = tonsil pus, tender neck nodes, fever, no cough (all 0/1), age). */
    fun centor(v: List<BigDecimal>): EqResult {
        val age = d(v, 4)
        if (!MedKit.flags(v, 0, 3) || age < 0.0 || age > 120.0) return fail("The first four boxes are 0 or 1; age 0 to 120")
        val s = MedKit.sum(v, 0, 3) + (if (age < 3.0) 0 else if (age < 15.0) 1 else if (age < 45.0) 0 else -1)
        val p = if (s <= 0) "about 1 to 3 %" else if (s == 1) "about 5 to 10 %" else if (s == 2) "about 11 to 17 %" else if (s == 3) "about 28 to 35 %" else "about 51 to 53 %"
        val plan = if (s <= 1) "no test or antibiotic usually" else if (s <= 3) "throat swab or rapid test" else "test, and treatment may be considered"
        return done(listOf(r("Centor (McIsaac)", s.toDouble()), text("chance of group A strep", p), text("usual plan", plan)), "One point each: tonsil pus, tender front neck nodes, fever over 38 °C, no cough. Age 3 to 14 adds 1; 45 or more subtracts 1")
    }

    /** M33: SIRS criteria (v = temperature °C, pulse, breaths, white cells ×10³/µL, bands %). */
    fun sirs(v: List<BigDecimal>): EqResult {
        val t = d(v, 0); val hr = d(v, 1); val rr = d(v, 2); val w = d(v, 3); val b = d(v, 4)
        if (t < 25.0 || t > 45.0 || hr <= 0.0 || rr <= 0.0 || w < 0.0 || b < 0.0 || b > 100.0) return fail("Temperature 25 to 45 °C; pulse and breathing above zero")
        val c = listOf(t > 38.0 || t < 36.0, hr > 90.0, rr > 20.0, w > 12.0 || (w > 0.0 && w < 4.0) || b > 10.0)
        val s = c.count { it }
        return done(listOf(r("SIRS criteria met", s.toDouble()), text("reading", if (s >= 2) "2 or more: SIRS present; look for infection or another cause" else "below 2: SIRS not met"), text("which", listOf("temperature", "pulse", "breathing", "white cells").filterIndexed { i, _ -> c[i] }.joinToString(", ").ifEmpty { "none" })), "Criteria: temperature over 38 or below 36, pulse over 90, breathing over 20, white cells over 12 or below 4 or bands over 10 %. Sepsis today is judged by organ failure (qSOFA, SOFA), not SIRS alone")
    }

    /** M34: ECOG and Karnofsky meaning (v = ECOG 0-5, Karnofsky 0-100; −1 skips). */
    fun ecogKarnofsky(v: List<BigDecimal>): EqResult {
        val e = v[0].toInt(); val k = v[1].toInt()
        if (e !in -1..5 || k !in -1..100) return fail("ECOG 0 to 5 and Karnofsky 0 to 100; −1 skips one")
        val ecog = listOf("0: fully active, no limits", "1: cannot do heavy work but walks and does light work", "2: walks and cares for self, cannot work, up more than half the day", "3: limited self-care, in bed or chair more than half the day", "4: completely disabled, no self-care, bed or chair all day", "5: dead")
        val kps = mapOf(100 to "normal, no complaints", 90 to "normal activity, minor signs", 80 to "normal activity with effort, some signs", 70 to "cares for self, cannot do normal work", 60 to "needs some help, cares for most needs", 50 to "needs much help and frequent care", 40 to "disabled, needs special care", 30 to "severely disabled, hospital stay is indicated", 20 to "very sick, needs active support", 10 to "dying", 0 to "dead")
        val rows = ArrayList<EqRow>()
        if (e >= 0) { rows += text("ECOG $e", ecog[e]); rows += text("about Karnofsky", listOf("90 to 100", "70 to 80", "50 to 60", "30 to 40", "10 to 20", "0")[e]) }
        if (k >= 0) { val kk = k / 10 * 10; rows += text("Karnofsky $kk", kps[kk] ?: ""); rows += text("about ECOG", if (kk >= 90) "0" else if (kk >= 70) "1" else if (kk >= 50) "2" else if (kk >= 30) "3" else if (kk >= 10) "4" else "5") }
        if (rows.isEmpty()) return fail("Type an ECOG or a Karnofsky value")
        return done(rows, "Performance status for cancer care. The two scales match only roughly")
    }

    /** M35: Ottawa ankle and foot rules (v = pain near the ankle bones, pain in the midfoot, back-edge tenderness of the outer ankle bone, of the inner ankle bone, base of the 5th foot bone, navicular bone, cannot take 4 steps). */
    fun ottawaAnkle(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 6)) return fail(MedKit.FLAGS)
        val a = v[0].toInt() == 1 && (v[2].toInt() == 1 || v[3].toInt() == 1 || v[6].toInt() == 1)
        val f = v[1].toInt() == 1 && (v[4].toInt() == 1 || v[5].toInt() == 1 || v[6].toInt() == 1)
        return done(listOf(text("ankle X-ray", if (a) "needed by the rule" else "not needed by the rule"), text("foot X-ray", if (f) "needed by the rule" else "not needed by the rule")), "Used only for adults and older children with a recent twisting injury, not with other injuries or numbness. The rules are very good at ruling a break out; they do not replace clinical judgement")
    }

    /** M35: Ottawa knee rule (v = age 55 or more, only the kneecap tender, head of the fibula tender, cannot bend to 90°, cannot take 4 steps; all 0/1). */
    fun ottawaKnee(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 4)) return fail(MedKit.FLAGS)
        val any = MedKit.sum(v, 0, 4) > 0
        return done(listOf(text("knee X-ray", if (any) "needed by the rule" else "not needed by the rule"), r("signs present", MedKit.sum(v, 0, 4).toDouble())), "Any one sign means an X-ray. For adults 18 and over with a recent knee injury; very safe for ruling out a break")
    }

    /** M36: Snellen and logMAR (v = mode 1 from Snellen, 2 from logMAR; Snellen top, Snellen bottom, logMAR). */
    fun vision(v: List<BigDecimal>): EqResult {
        val mode = v[0].toInt(); val top = d(v, 1); val bot = d(v, 2); val lm = d(v, 3)
        if (mode !in 1..2) return fail("Mode 1 (type Snellen) or 2 (type logMAR)")
        val ratio: Double
        if (mode == 1) { if (top <= 0.0 || bot <= 0.0) return fail("Snellen top and bottom must be above zero, like 6 and 12"); ratio = bot / top }
        else { if (lm < -0.5 || lm > 3.0) return fail("logMAR must be −0.5 to 3"); ratio = Math.pow(10.0, lm) }
        val dec = 1.0 / ratio
        val cls = if (dec >= 0.3) "usual or mild loss (6/18 or better)" else if (dec >= 0.1) "moderate loss (worse than 6/18, 6/60 or better)" else if (dec >= 0.05) "severe loss (worse than 6/60, 3/60 or better)" else "blindness range (worse than 3/60)"
        return done(listOf(r("logMAR", Math.log10(ratio)), r("decimal acuity", dec), text("metric", "6/${ModeFmt.num(6.0 * ratio, 4)}"), text("feet", "20/${ModeFmt.num(20.0 * ratio, 4)}"), text("WHO class", cls)), "logMAR = log₁₀(bottom ÷ top); 0 is 6/6, 0.3 is 6/12, 1.0 is 6/60. Lower logMAR is better. Class by best-corrected acuity of the better eye")
    }

    private val FDI_NAMES = listOf("central incisor", "lateral incisor", "canine", "first premolar", "second premolar", "first molar", "second molar", "third molar")
    private val PRIMARY_NAMES = listOf("central incisor", "lateral incisor", "canine", "first molar", "second molar")

    /** M36: tooth number conversion (v = system 1 FDI to Universal, 2 Universal to FDI; number). */
    fun tooth(v: List<BigDecimal>): EqResult {
        val sys = v[0].toInt(); val n = v[1].toInt()
        if (sys !in 1..2) return fail("System 1 (type an FDI number) or 2 (type a Universal number 1 to 32)")
        if (sys == 2) {
            if (n !in 1..32) return fail("Universal number 1 to 32")
            val q = (n - 1) / 8 + 1; val pos = if (q == 1) 8 - ((n - 1) % 8) else if (q == 2) (n - 1) % 8 + 1 else if (q == 3) 8 - ((n - 1) % 8) else (n - 1) % 8 + 1
            val fdi = when (q) { 1 -> 10 + (9 - n); 2 -> 20 + (n - 8); 3 -> 30 + (25 - n); else -> 40 + (n - 24) }
            return done(listOf(r("FDI number", fdi.toDouble()), text("tooth", "${listOf("", "upper right", "upper left", "lower left", "lower right")[q]} ${FDI_NAMES[pos - 1]}")), "Universal numbering runs from the upper right third molar (1) round to the lower right third molar (32)")
        }
        val q = n / 10; val p = n % 10
        if (q in 1..4 && p in 1..8) {
            val uni = when (q) { 1 -> 9 - p; 2 -> 8 + p; 3 -> 25 - p; else -> 24 + p }
            return done(listOf(r("Universal number", uni.toDouble()), text("tooth", "${listOf("", "upper right", "upper left", "lower left", "lower right")[q]} ${FDI_NAMES[p - 1]}")), "FDI: first digit is the quarter (1 upper right, 2 upper left, 3 lower left, 4 lower right), second is the tooth from the middle")
        }
        if (q in 5..8 && p in 1..5) {
            val letter = when (q) { 5 -> 'A' + (5 - p); 6 -> 'F' + (p - 1); 7 -> 'K' + (5 - p); else -> 'P' + (p - 1) }
            return done(listOf(text("Universal letter", letter.toString()), text("milk tooth", "${listOf("", "", "", "", "", "upper right", "upper left", "lower left", "lower right")[q]} ${PRIMARY_NAMES[p - 1]}")), "Milk teeth: FDI 51 to 85 are lettered A to T")
        }
        return fail("FDI number: 11 to 48 for adult teeth or 51 to 85 for milk teeth")
    }

    private fun scale(v: List<BigDecimal>, n: Int): Boolean = (0 until n).all { d(v, it) in 0.0..3.0 && d(v, it) == v[it].toInt().toDouble() }

    /** M40: PHQ-9 (v = nine answers 0-3). */
    fun phq9(v: List<BigDecimal>): EqResult {
        if (!scale(v, 9)) return fail("Each answer is 0 (not at all), 1 (several days), 2 (more than half the days) or 3 (nearly every day)")
        val s = MedKit.sum(v, 0, 8)
        val band = if (s <= 4) "minimal" else if (s <= 9) "mild" else if (s <= 14) "moderate" else if (s <= 19) "moderately severe" else "severe"
        val rows = arrayListOf(r("PHQ-9", s.toDouble()), text("level", band), text("screen", if (s >= 10) "10 or more: positive screen, a full assessment is advised" else "below 10: negative screen"))
        if (v[8].toInt() > 0) rows += text("item 9", "Thoughts of death or self-harm were marked. Please speak to a doctor or counsellor today, or call your local emergency number or crisis line if you are in danger")
        return done(rows, "Over the last 2 weeks. A screen, not a diagnosis; a trained person makes the diagnosis and plan")
    }

    /** M40: GAD-7 (v = seven answers 0-3). */
    fun gad7(v: List<BigDecimal>): EqResult {
        if (!scale(v, 7)) return fail("Each answer is 0 (not at all), 1 (several days), 2 (more than half the days) or 3 (nearly every day)")
        val s = MedKit.sum(v, 0, 6)
        val band = if (s <= 4) "minimal" else if (s <= 9) "mild" else if (s <= 14) "moderate" else "severe"
        return done(listOf(r("GAD-7", s.toDouble()), text("level", band), text("screen", if (s >= 10) "10 or more: positive screen, a full assessment is advised" else "below 10: negative screen")), "Over the last 2 weeks. A screen, not a diagnosis")
    }

    /** M41: newborn bilirubin conversion and rise (v = bilirubin, unit 1 mg/dL or 2 µmol/L, age in hours, earlier value, hours since it). */
    fun jaundice(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val u = v[1].toInt(); val age = d(v, 2); val prev = d(v, 3); val gap = d(v, 4)
        if (b < 0.0 || u !in 1..2 || age < 0.0 || age > 720.0 || prev < 0.0 || gap < 0.0) return fail("Bilirubin above zero, unit 1 or 2, age 0 to 720 hours")
        val mg = if (u == 1) b else b / 17.1; val umol = if (u == 1) b * 17.1 else b
        val rows = arrayListOf(r("bilirubin (mg/dL)", mg), r("bilirubin (µmol/L)", umol))
        if (age < 24.0) rows += text("age", "jaundice in the first 24 hours is never usual: call the doctor now")
        if (prev > 0.0 && gap > 0.0) {
            val pm = if (u == 1) prev else prev / 17.1
            val rate = (mg - pm) / gap
            rows += r("rise (mg/dL per hour)", rate)
            rows += text("rise reading", if (rate >= 0.2) "0.2 or more an hour: fast; think of blood-group clash or breakdown" else "slower than 0.2 an hour")
        }
        return done(rows, "Whether a level needs light treatment depends on the age in hours, the weeks of pregnancy and risk factors, and is read from your hospital's nomogram or the national chart, which this app does not include")
    }

    /** M42: glucose infusion rate (v = weight kg, dextrose %, rate mL/h). */
    fun gir(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val p = d(v, 1); val rt = d(v, 2)
        if (w <= 0.0 || w > 300.0 || p <= 0.0 || p > 50.0 || rt < 0.0) return fail("Weight above zero, dextrose 0 to 50 %, rate not below zero")
        val gir = rt * p * 10.0 / 60.0 / w
        return done(listOf(r("glucose infusion rate (mg/kg/min)", gir), r("dextrose given a day (g)", rt * 24.0 * p / 100.0), r("calories from dextrose (kcal/kg/day)", gir * 1.44 * 3.4)), "GIR = rate × % × 10 ÷ 60 ÷ weight. A newborn often needs 4 to 8 mg/kg/min; follow blood sugar and the unit's protocol")
    }

    /** M42: parenteral nutrition totals (v = weight kg, dextrose g/day, amino acids g/day, lipid 20 % mL/day, total volume mL/day). */
    fun nutrition(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val dex = d(v, 1); val aa = d(v, 2); val lip = d(v, 3); val vol = d(v, 4)
        if (w <= 0.0 || w > 300.0 || dex < 0.0 || aa < 0.0 || lip < 0.0 || vol <= 0.0) return fail("Weight and volume above zero; the others cannot be below zero")
        val kd = dex * 3.4; val kl = lip * 2.0; val ka = aa * 4.0
        val rows = arrayListOf(r("total calories (kcal/day)", kd + kl + ka), r("calories per kg (kcal/kg/day)", (kd + kl + ka) / w), r("protein (g/kg/day)", aa / w), r("glucose rate (mg/kg/min)", dex * 1000.0 / 1440.0 / w), r("lipid (g/kg/day)", lip * 0.2 / w))
        if (aa > 0.0) rows += r("non-protein kcal per gram nitrogen", (kd + kl) / (aa / 6.25))
        val osm = (dex * 5.0 + aa * 10.0 + lip * 0.27) / (vol / 1000.0)
        rows += r("osmolarity, estimated (mOsm/L)", osm)
        rows += text("vein", if (osm > 900.0) "above about 900: needs a central vein" else "about 900 or below: a peripheral vein may be possible")
        return done(rows, "Dextrose 3.4 kcal/g, amino acids 4 kcal/g, lipid 20 % 2 kcal/mL. Osmolarity: dextrose 5, amino acids 10 mOsm per gram, lipid 20 % about 0.27 per mL. Targets differ for preterm babies, children and adults; the nutrition team's order comes first")
    }

    /** M43: Braden score for pressure sores (v = sensation 1-4, moisture 1-4, activity 1-4, movement 1-4, nutrition 1-4, friction 1-3). */
    fun braden(v: List<BigDecimal>): EqResult {
        val lim = listOf(4, 4, 4, 4, 4, 3)
        if (!(0..5).all { d(v, it) >= 1.0 && d(v, it) <= lim[it] && d(v, it) == v[it].toInt().toDouble() }) return fail("Sensation, moisture, activity, movement and nutrition are 1 to 4; friction is 1 to 3")
        val s = MedKit.sum(v, 0, 5)
        val c = if (s <= 9) "very high risk" else if (s <= 12) "high risk" else if (s <= 14) "moderate risk" else if (s <= 18) "mild risk" else "no special risk"
        return done(listOf(r("Braden", s.toDouble()), text("pressure sore risk", c)), "Lower is worse (6 to 23). 1 is the worst answer of each part: no feeling, always wet, bed-bound, immobile, very poor eating, friction problem. Turn, pad and check the skin as the ward plan says")
    }

    /** M43: Abbreviated Mental Test (v = number of the ten questions answered correctly). */
    fun amt(v: List<BigDecimal>): EqResult {
        val s = d(v, 0)
        if (s < 0.0 || s > 10.0 || s != v[0].toInt().toDouble()) return fail("A whole number from 0 to 10")
        return done(listOf(r("AMT score", s), text("reading", if (s >= 8.0) "8 to 10: usual" else if (s >= 7.0) "7: borderline" else "6 or below: possible confusion or memory problem; look for a cause such as infection, drugs, pain or dementia")), "Ten short questions (age, time, address, year, place, two people, birth date, a war or event date, the king or president, count backwards). Cut-offs vary between 6 and 8. A screen only")
    }
}
