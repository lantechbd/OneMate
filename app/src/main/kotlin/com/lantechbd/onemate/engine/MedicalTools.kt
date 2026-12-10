package com.lantechbd.onemate.engine

import java.math.BigDecimal
import java.util.GregorianCalendar

/**
 * Basic calculators of the Medical mode (catalog M1 to M37). Published textbook formulas and scores only. Every answer
 * carries the reminder that it is a reference for trained people and not a diagnosis.
 */
object Medical {
    const val CAUTION = "For learning and quick reference only, not a diagnosis; a qualified clinician must decide"
    private fun fail(n: String) = ModeFmt.fail(n)
    private fun r(l: String, d: Double) = ToolFmt.row(l, ToolFmt.fromDouble(d, 6))
    private fun text(l: String, v: String) = ModeFmt.text(l, v)
    private fun num(d: Double) = ModeFmt.num(d, 4)
    private fun d(v: List<BigDecimal>, i: Int) = v[i].toDouble()
    private fun done(rows: List<EqRow>, note: String? = null) = EqResult(rows, if (note == null) CAUTION else "$note. $CAUTION")
    private const val SEX = "Sex: 1 male, 2 female"

    /** M1: body mass index, body surface and ideal weight (v = weight kg, height cm, sex). */
    fun bmi(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val h = d(v, 1); val sex = v[2].toInt()
        if (w <= 0.0 || h < 30.0 || h > 260.0) return fail("Weight must be above zero and height 30 to 260 cm")
        if (sex != 1 && sex != 2) return fail(SEX)
        val m = h / 100.0
        val x = w / (m * m)
        val cat = when { x < 18.5 -> "underweight"; x < 25.0 -> "normal"; x < 30.0 -> "overweight"; else -> "obese" }
        val asian = when { x < 18.5 -> "underweight"; x < 23.0 -> "normal"; x < 27.5 -> "overweight"; else -> "obese" }
        val inchesOver = Math.max(0.0, h / 2.54 - 60.0)
        return done(
            listOf(
                r("BMI (kg/m²)", x), text("WHO class", cat), text("Asian cut-offs", asian),
                text("healthy weight", num(18.5 * m * m) + " to " + num(24.9 * m * m) + " kg"),
                r("body surface, Mosteller (m²)", Math.sqrt(h * w / 3600.0)), r("body surface, DuBois (m²)", 0.007184 * Math.pow(w, 0.425) * Math.pow(h, 0.725)),
                r("ideal weight, Devine (kg)", (if (sex == 1) 50.0 else 45.5) + 2.3 * inchesOver),
            ),
            "Adults only. Asian cut-offs: 23 overweight, 27.5 obese",
        )
    }

    private val ACTIVITY = listOf(1.2, 1.375, 1.55, 1.725, 1.9)

    /** M2: resting energy, daily calories and body fat (v = weight kg, height cm, age, sex, activity 1-5). */
    fun bmr(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val h = d(v, 1); val age = d(v, 2); val sex = v[3].toInt(); val act = v[4].toInt()
        if (w <= 0.0 || h < 100.0 || h > 260.0 || age < 15.0 || age > 110.0) return fail("Adults only: weight above zero, height 100 to 260 cm, age 15 to 110")
        if (sex != 1 && sex != 2) return fail(SEX)
        if (act < 1 || act > 5) return fail("Activity: 1 sitting, 2 light, 3 moderate, 4 hard, 5 very hard")
        val base = 10.0 * w + 6.25 * h - 5.0 * age + (if (sex == 1) 5.0 else -161.0)
        val day = base * ACTIVITY[act - 1]
        val m = h / 100.0
        val fat = 1.20 * w / (m * m) + 0.23 * age - 10.8 * (if (sex == 1) 1.0 else 0.0) - 5.4
        return done(listOf(r("BMR, Mifflin-St Jeor (kcal/day)", base), r("calories a day (kcal)", day), r("to lose about 0.5 kg a week (kcal)", day - 500.0), r("body fat, Deurenberg (%)", fat)), "Activity: 1 sitting, 2 light, 3 moderate, 4 hard, 5 very hard. Body fat from BMI is a rough estimate")
    }

    private val NORMALS: List<Pair<String, List<Pair<String, String>>>> = listOf(
        "adult vital signs" to listOf("pulse" to "60 to 100 a minute", "breathing" to "12 to 20 a minute", "blood pressure" to "below 120/80; high from 140/90", "temperature" to "36.1 to 37.2 °C", "SpO₂" to "95 to 100 %"),
        "blood count" to listOf("haemoglobin, men" to "13 to 17 g/dL", "haemoglobin, women" to "12 to 15 g/dL", "white cells" to "4 to 11 ×10⁹/L", "platelets" to "150 to 450 ×10⁹/L", "haematocrit" to "men 40 to 50 %, women 36 to 46 %"),
        "kidney and salts" to listOf("sodium" to "135 to 145 mmol/L", "potassium" to "3.5 to 5.0 mmol/L", "chloride" to "98 to 107 mmol/L", "bicarbonate" to "22 to 28 mmol/L", "creatinine" to "men 0.7 to 1.3, women 0.6 to 1.1 mg/dL", "urea nitrogen (BUN)" to "7 to 20 mg/dL", "calcium" to "8.5 to 10.5 mg/dL"),
        "sugar and fats" to listOf("fasting glucose" to "3.9 to 5.5 mmol/L (70 to 99 mg/dL); diabetes from 7.0 (126)", "2 hours after 75 g glucose" to "below 7.8 mmol/L (140 mg/dL)", "HbA1c" to "below 5.7 %; 5.7 to 6.4 prediabetes; diabetes from 6.5", "total cholesterol" to "below 200 mg/dL", "LDL" to "below 100 mg/dL is best", "HDL" to "above 40 (men), 50 (women) mg/dL", "triglycerides" to "below 150 mg/dL"),
        "liver" to listOf("bilirubin, total" to "0.2 to 1.2 mg/dL", "ALT" to "up to about 40 U/L", "AST" to "up to about 40 U/L", "alkaline phosphatase" to "44 to 147 U/L", "albumin" to "3.5 to 5.0 g/dL"),
        "child vital signs" to listOf("newborn to 1 year" to "pulse 100 to 160, breathing 30 to 60", "1 to 3 years" to "pulse 90 to 150, breathing 24 to 40", "3 to 5 years" to "pulse 80 to 140, breathing 22 to 34", "6 to 12 years" to "pulse 70 to 120, breathing 18 to 30", "over 12 years" to "pulse 60 to 100, breathing 12 to 20"),
    )

    /** M21: usual normal values (v = list number 1-6). */
    fun normals(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt()
        if (k < 1 || k > NORMALS.size) return fail("List: " + NORMALS.mapIndexed { i, n -> "${i + 1} ${n.first}" }.joinToString(", "))
        return done(listOf(text("list", NORMALS[k - 1].first)) + NORMALS[k - 1].second.map { text(it.first, it.second) }, "Typical adult ranges; every laboratory prints its own range, which comes first")
    }

    /** M37: a count over some seconds as a rate a minute (v = pulse beats, seconds, breaths, seconds; 0 skips a pair). */
    fun rates(v: List<BigDecimal>): EqResult {
        val beats = d(v, 0); val s1 = d(v, 1); val breaths = d(v, 2); val s2 = d(v, 3)
        if (v.any { it.signum() < 0 }) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        if (beats > 0.0 && s1 > 0.0) { val p = beats / s1 * 60.0; rows += r("pulse (a minute)", p); rows += text("adult pulse at rest", if (p < 60.0) "slow (below 60)" else if (p <= 100.0) "normal (60 to 100)" else "fast (above 100)") }
        if (breaths > 0.0 && s2 > 0.0) { val b = breaths / s2 * 60.0; rows += r("breathing (a minute)", b); rows += text("adult breathing at rest", if (b < 12.0) "slow (below 12)" else if (b <= 20.0) "normal (12 to 20)" else "fast (above 20)") }
        if (rows.isEmpty()) return fail("Type the beats or breaths you counted and the seconds you counted for")
        return done(rows, "Count for 30 or 60 seconds with a watch; children are normally faster")
    }

    /** M3: mean arterial pressure, pulse pressure and corrected QT (v = systolic, diastolic, QT ms, heart rate; QT 0 skips). */
    fun heart(v: List<BigDecimal>): EqResult {
        val sys = d(v, 0); val dia = d(v, 1); val qt = d(v, 2); val hr = d(v, 3)
        if (sys <= 0.0 || dia <= 0.0 || dia >= sys) return fail("Systolic must be above diastolic, and both above zero")
        if (qt < 0.0 || hr < 0.0) return fail("QT and heart rate cannot be below zero")
        val rows = arrayListOf(r("mean arterial pressure (mmHg)", dia + (sys - dia) / 3.0), r("pulse pressure (mmHg)", sys - dia))
        if (qt > 0.0) {
            if (hr < 20.0 || hr > 300.0) return fail("Type a heart rate of 20 to 300 for the QT correction")
            val rr = 60.0 / hr
            val baz = qt / Math.sqrt(rr)
            rows += r("QTc, Bazett (ms)", baz); rows += r("QTc, Fridericia (ms)", qt / Math.cbrt(rr))
            rows += text("QTc", if (baz > 500.0) "markedly long (above 500)" else if (baz > 460.0) "long" else "not long")
        }
        return done(rows, "MAP = diastolic + pulse pressure ÷ 3. QTc is called long above about 450 ms in men and 460 ms in women; Bazett over-corrects at fast rates")
    }

    /** M6: kidney filtration (v = creatinine mg/dL, age, sex, weight kg; weight 0 skips Cockcroft-Gault). */
    fun egfr(v: List<BigDecimal>): EqResult {
        val scr = d(v, 0); val age = d(v, 1); val sex = v[2].toInt(); val w = d(v, 3)
        if (scr <= 0.0 || scr > 30.0) return fail("Creatinine must be above 0 and at most 30 mg/dL (µmol/L ÷ 88.4)")
        if (age < 18.0 || age > 110.0) return fail("Adults only: age 18 to 110")
        if (sex != 1 && sex != 2) return fail(SEX)
        if (w < 0.0) return fail("Weight cannot be below zero")
        val k = if (sex == 2) 0.7 else 0.9
        val a = if (sex == 2) -0.241 else -0.302
        val x = 142.0 * Math.pow(Math.min(scr / k, 1.0), a) * Math.pow(Math.max(scr / k, 1.0), -1.200) * Math.pow(0.9938, age) * (if (sex == 2) 1.012 else 1.0)
        val stage = when { x >= 90.0 -> "G1 (90 or more): normal or high"; x >= 60.0 -> "G2 (60 to 89): mildly low"; x >= 45.0 -> "G3a (45 to 59)"; x >= 30.0 -> "G3b (30 to 44)"; x >= 15.0 -> "G4 (15 to 29): severely low"; else -> "G5 (below 15): kidney failure" }
        val rows = arrayListOf(r("eGFR, CKD-EPI 2021 (mL/min/1.73 m²)", x), text("stage", stage))
        if (w > 0.0) rows += r("creatinine clearance, Cockcroft-Gault (mL/min)", (140.0 - age) * w / (72.0 * scr) * (if (sex == 2) 0.85 else 1.0))
        return done(rows, "Needs a steady creatinine; kidney disease is only called chronic after 3 months")
    }

    /** M13: sugar and fat numbers (v = HbA1c %, fasting glucose mg/dL, fasting insulin µU/mL, total cholesterol, HDL, triglycerides mg/dL; 0 skips). */
    fun sugarFat(v: List<BigDecimal>): EqResult {
        val a1c = d(v, 0); val glu = d(v, 1); val ins = d(v, 2); val tc = d(v, 3); val hdl = d(v, 4); val tg = d(v, 5)
        if (v.any { it.signum() < 0 }) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        var extra: String? = null
        if (a1c > 0.0) {
            if (a1c < 3.0 || a1c > 20.0) return fail("HbA1c is 3 to 20 %")
            val mg = 28.7 * a1c - 46.7
            rows += r("average glucose (mg/dL)", mg); rows += r("average glucose (mmol/L)", mg / 18.016); rows += r("HbA1c, IFCC (mmol/mol)", (a1c - 2.15) * 10.929)
            rows += text("HbA1c", if (a1c < 5.7) "normal (below 5.7)" else if (a1c < 6.5) "prediabetes (5.7 to 6.4)" else "diabetes range (6.5 or more)")
        }
        if (glu > 0.0 && ins > 0.0) { val h = glu * ins / 405.0; rows += r("HOMA-IR", h); rows += text("insulin resistance", if (h < 2.0) "unlikely (below 2)" else if (h < 2.9) "possible" else "likely (2.9 or more)") }
        if (tc > 0.0 && hdl > 0.0 && tg > 0.0) {
            if (tg >= 400.0) extra = "LDL cannot be estimated when triglycerides are 400 mg/dL or more"
            else { rows += r("LDL, Friedewald (mg/dL)", tc - hdl - tg / 5.0); rows += r("non-HDL cholesterol (mg/dL)", tc - hdl) }
        }
        if (rows.isEmpty()) return fail(extra ?: "Type HbA1c, or glucose with insulin, or the three lipid values")
        return done(rows, extra ?: "HOMA-IR = glucose × insulin ÷ 405; LDL = total − HDL − triglycerides ÷ 5 (fasting sample). mmol/L glucose × 18 = mg/dL")
    }

    /** Analytes of the unit converter: name, conventional unit, SI unit, factor (conventional × factor = SI). */
    private val LAB = listOf(
        listOf("glucose", "mg/dL", "mmol/L", "0.0555"), listOf("cholesterol (total, LDL, HDL)", "mg/dL", "mmol/L", "0.02586"), listOf("triglycerides", "mg/dL", "mmol/L", "0.01129"),
        listOf("creatinine", "mg/dL", "µmol/L", "88.4"), listOf("urea nitrogen (BUN) to urea", "mg/dL", "mmol/L", "0.357"), listOf("uric acid", "mg/dL", "µmol/L", "59.48"),
        listOf("calcium", "mg/dL", "mmol/L", "0.2495"), listOf("bilirubin", "mg/dL", "µmol/L", "17.1"), listOf("haemoglobin", "g/dL", "g/L", "10"),
        listOf("vitamin D (25-OH)", "ng/mL", "nmol/L", "2.496"), listOf("iron", "µg/dL", "µmol/L", "0.179"), listOf("magnesium", "mg/dL", "mmol/L", "0.4114"),
    )

    /** M14: a lab value in the other unit (v = test 1-12, value, direction 1 conventional to SI, 2 SI to conventional). */
    fun labUnits(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt(); val x = d(v, 1); val dir = v[2].toInt()
        if (k < 1 || k > LAB.size) return fail("Test: " + LAB.mapIndexed { i, l -> "${i + 1} ${l[0]}" }.joinToString(", "))
        if (x <= 0.0) return fail("The value must be above zero")
        if (dir != 1 && dir != 2) return fail("Direction: 1 from ${LAB[k - 1][1]} to ${LAB[k - 1][2]}, 2 the other way")
        val l = LAB[k - 1]; val f = l[3].toDouble()
        return done(listOf(text("test", l[0]), if (dir == 1) r(l[2], x * f) else r(l[1], x / f), text("from", num(x) + " " + (if (dir == 1) l[1] else l[2]))), "Direction 1: ${l[1]} to ${l[2]}; 2: the other way")
    }

    /** M9: Glasgow coma scale (v = eyes 1-4, voice 1-5, movement 1-6). */
    fun gcs(v: List<BigDecimal>): EqResult {
        val e = v[0].toInt(); val vb = v[1].toInt(); val m = v[2].toInt()
        if (e !in 1..4 || vb !in 1..5 || m !in 1..6) return fail("Eyes 1 to 4, voice 1 to 5, movement 1 to 6")
        val s = e + vb + m
        return done(listOf(r("GCS", s.toDouble()), text("written", "E${e} V${vb} M${m}"), text("head injury grade", if (s >= 13) "mild (13 to 15)" else if (s >= 9) "moderate (9 to 12)" else "severe (8 or less): airway at risk")), "Eyes: 4 open, 3 to voice, 2 to pressure, 1 none. Voice: 5 oriented, 4 confused, 3 words, 2 sounds, 1 none. Movement: 6 obeys, 5 localises, 4 normal flexion, 3 abnormal flexion, 2 extension, 1 none")
    }

    /** M9: quick SOFA (v = breaths a minute, systolic mmHg, GCS). */
    fun qsofa(v: List<BigDecimal>): EqResult {
        val rr = d(v, 0); val sys = d(v, 1); val g = d(v, 2)
        if (rr <= 0.0 || sys <= 0.0 || g < 3.0 || g > 15.0) return fail("Breathing and pressure must be above zero and GCS 3 to 15")
        val s = (if (rr >= 22.0) 1 else 0) + (if (sys <= 100.0) 1 else 0) + (if (g < 15.0) 1 else 0)
        return done(listOf(r("qSOFA", s.toDouble()), text("reading", if (s >= 2) "2 or more: higher risk of a poor outcome from infection; look for organ failure" else "below 2: lower risk, but keep watching")), "One point each: breathing 22 or more, systolic 100 or less, altered mind. It does not rule sepsis out")
    }

    /** The NEWS2 points of each sign, in the order breathing, SpO₂, oxygen, pressure, pulse, awareness, temperature. */
    fun news2Parts(rr: Double, spo2: Double, oxygen: Boolean, sys: Double, pulse: Double, alert: Boolean, temp: Double): List<Int> = listOf(
        when { rr <= 8.0 -> 3; rr <= 11.0 -> 1; rr <= 20.0 -> 0; rr <= 24.0 -> 2; else -> 3 },
        when { spo2 <= 91.0 -> 3; spo2 <= 93.0 -> 2; spo2 <= 95.0 -> 1; else -> 0 },
        if (oxygen) 2 else 0,
        when { sys <= 90.0 -> 3; sys <= 100.0 -> 2; sys <= 110.0 -> 1; sys <= 219.0 -> 0; else -> 3 },
        when { pulse <= 40.0 -> 3; pulse <= 50.0 -> 1; pulse <= 90.0 -> 0; pulse <= 110.0 -> 1; pulse <= 130.0 -> 2; else -> 3 },
        if (alert) 0 else 3,
        when { temp <= 35.0 -> 3; temp <= 36.0 -> 1; temp <= 38.0 -> 0; temp <= 39.0 -> 1; else -> 2 },
    )

    /** M9: NEWS2 early warning score (v = breaths, SpO₂ %, on oxygen 0/1, systolic, pulse, awareness 0 alert / 1 not, temperature °C). */
    fun news2(v: List<BigDecimal>): EqResult {
        val rr = d(v, 0); val sp = d(v, 1); val o2 = v[2].toInt(); val sys = d(v, 3); val pulse = d(v, 4); val cv = v[5].toInt(); val t = d(v, 6)
        if (rr <= 0.0 || sp < 50.0 || sp > 100.0 || sys <= 0.0 || pulse <= 0.0 || t < 25.0 || t > 45.0) return fail("Check the values: SpO₂ 50 to 100 %, temperature 25 to 45 °C, the rest above zero")
        if (o2 !in 0..1 || cv !in 0..1) return fail("Oxygen is 0 (room air) or 1; awareness is 0 (alert) or 1 (confused or not alert)")
        val parts = news2Parts(rr, sp, o2 == 1, sys, pulse, cv == 0, t)
        val s = parts.sum()
        val red = parts.any { it == 3 }
        val risk = when { s >= 7 -> "high: emergency assessment, think of critical care"; s >= 5 -> "medium: urgent review"; red -> "low-medium: one sign scores 3, urgent ward review"; s >= 1 -> "low: watch 4 to 6 hourly"; else -> "low: routine watching" }
        return done(listOf(r("NEWS2", s.toDouble()), text("risk", risk), text("points", "breathing ${parts[0]}, SpO₂ ${parts[1]}, oxygen ${parts[2]}, pressure ${parts[3]}, pulse ${parts[4]}, awareness ${parts[5]}, temperature ${parts[6]}")), "SpO₂ scale 1 (not for people with chronic CO₂ retention, who use scale 2). Adults only, not in pregnancy")
    }

    /** M9: SOFA organ failure score (v = PaO₂/FiO₂ mmHg, ventilated 0/1, platelets ×10³/µL, bilirubin mg/dL, MAP mmHg, vasopressor level 0-3, GCS, creatinine mg/dL). */
    fun sofa(v: List<BigDecimal>): EqResult {
        val pf = d(v, 0); val vent = v[1].toInt(); val plt = d(v, 2); val bil = d(v, 3); val map = d(v, 4); val vaso = v[5].toInt(); val g = d(v, 6); val cr = d(v, 7)
        if (pf <= 0.0 || plt < 0.0 || bil < 0.0 || map <= 0.0 || cr < 0.0) return fail("Values must be above zero")
        if (vent !in 0..1 || vaso !in 0..3 || g < 3.0 || g > 15.0) return fail("Ventilated is 0 or 1, vasopressor level 0 to 3 and GCS 3 to 15")
        val resp = when { pf >= 400.0 -> 0; pf >= 300.0 -> 1; pf >= 200.0 -> 2; pf >= 100.0 -> if (vent == 1) 3 else 2; else -> if (vent == 1) 4 else 2 }
        val coag = when { plt >= 150.0 -> 0; plt >= 100.0 -> 1; plt >= 50.0 -> 2; plt >= 20.0 -> 3; else -> 4 }
        val liver = when { bil < 1.2 -> 0; bil < 2.0 -> 1; bil < 6.0 -> 2; bil < 12.0 -> 3; else -> 4 }
        val cardio = when (vaso) { 0 -> if (map >= 70.0) 0 else 1; 1 -> 2; 2 -> 3; else -> 4 }
        val brain = when { g >= 15.0 -> 0; g >= 13.0 -> 1; g >= 10.0 -> 2; g >= 6.0 -> 3; else -> 4 }
        val kidney = when { cr < 1.2 -> 0; cr < 2.0 -> 1; cr < 3.5 -> 2; cr < 5.0 -> 3; else -> 4 }
        val s = resp + coag + liver + cardio + brain + kidney
        return done(listOf(r("SOFA", s.toDouble()), text("points", "lungs $resp, clotting $coag, liver $liver, circulation $cardio, brain $brain, kidney $kidney"), text("reading", "a rise of 2 or more with infection defines sepsis")), "Vasopressor level: 0 none, 1 dopamine up to 5 or any dobutamine, 2 dopamine above 5 or adrenaline/noradrenaline up to 0.1, 3 dopamine above 15 or adrenaline/noradrenaline above 0.1 µg/kg/min. Urine output is not counted here")
    }

    private fun date(day: Int, month: Int, year: Int) = ModeFmt.date(day, month, year)
    private fun show(c: GregorianCalendar, days: Int) = ModeFmt.dayText(c, days)
    private fun dayNumber(c: GregorianCalendar): Long = java.time.LocalDate.of(c.get(GregorianCalendar.YEAR), c.get(GregorianCalendar.MONTH) + 1, c.get(GregorianCalendar.DAY_OF_MONTH)).toEpochDay()

    /** M17: due date and pregnancy age (v = last period day, month, year, then today day, month, year). */
    fun pregnancy(v: List<BigDecimal>): EqResult {
        val lmp = date(v[0].toInt(), v[1].toInt(), v[2].toInt()) ?: return fail("The first date does not exist")
        val today = date(v[3].toInt(), v[4].toInt(), v[5].toInt()) ?: return fail("The second date does not exist")
        val days = (dayNumber(today) - dayNumber(lmp)).toInt()
        if (days < 0 || days > 320) return fail("The second date must be 0 to 320 days after the last period")
        val weeks = days / 7
        return done(
            listOf(text("due date", show(lmp, 280)), text("pregnancy age", "$weeks weeks ${days % 7} days"), text("trimester", if (weeks < 14) "first" else if (weeks < 28) "second" else "third"), text("term (37 weeks) from", show(lmp, 259)), r("days to the due date", (280 - days).toDouble())),
            "Naegele's rule: first day of the last period + 280 days, for a regular 28-day cycle; an early scan is more exact",
        )
    }

    /** M17: Bishop score (v = opening cm, thinning %, station −3 to +2, firmness 0 firm 1 medium 2 soft, position 0 back 1 middle 2 front). */
    fun bishop(v: List<BigDecimal>): EqResult {
        val dil = d(v, 0); val eff = d(v, 1); val st = v[2].toInt(); val cons = v[3].toInt(); val pos = v[4].toInt()
        if (dil < 0.0 || dil > 10.0 || eff < 0.0 || eff > 100.0) return fail("Opening is 0 to 10 cm and thinning 0 to 100 %")
        if (st !in -3..3 || cons !in 0..2 || pos !in 0..2) return fail("Station −3 to +3; firmness and position 0 to 2")
        val a = when { dil < 1.0 -> 0; dil < 3.0 -> 1; dil < 5.0 -> 2; else -> 3 }
        val b = when { eff < 40.0 -> 0; eff < 60.0 -> 1; eff < 80.0 -> 2; else -> 3 }
        val c = when { st <= -3 -> 0; st == -2 -> 1; st <= 0 -> 2; else -> 3 }
        val s = a + b + c + cons + pos
        return done(listOf(r("Bishop score", s.toDouble()), text("cervix", if (s >= 8) "favourable (8 or more): induction likely to work" else if (s <= 5) "unfavourable (5 or less): ripening may be needed" else "in between (6 to 7)")), "Points: opening, thinning, station, firmness, position")
    }

    /** M18: APGAR score (v = heart rate, breathing, tone, reflex, colour; each 0 to 2). */
    fun apgar(v: List<BigDecimal>): EqResult {
        val p = (0..4).map { v[it].toInt() }
        if (p.any { it !in 0..2 }) return fail("Each of the five signs scores 0, 1 or 2")
        val s = p.sum()
        return done(listOf(r("APGAR", s.toDouble()), text("reading", if (s >= 7) "reassuring (7 to 10)" else if (s >= 4) "moderately low (4 to 6): needs help" else "low (0 to 3): resuscitate")), "Heart rate: 0 none, 1 below 100, 2 100 or more. Breathing: 0 none, 1 weak, 2 good cry. Tone: 0 limp, 1 some bending, 2 active. Reflex: 0 none, 1 grimace, 2 cry. Colour: 0 blue or pale, 1 body pink, 2 all pink. Scored at 1 and 5 minutes")
    }

    /** M18: rough child size by age (v = years, extra months, sex, father cm, mother cm; parents 0 skip the adult height). */
    fun childGrowth(v: List<BigDecimal>): EqResult {
        val y = d(v, 0); val mo = d(v, 1); val sex = v[2].toInt(); val fa = d(v, 3); val ma = d(v, 4)
        if (y < 0.0 || y > 14.0 || mo < 0.0 || mo >= 12.0) return fail("Age is 0 to 14 years and the extra months 0 to 11")
        if (sex != 1 && sex != 2) return fail("Sex: 1 boy, 2 girl")
        if (fa < 0.0 || ma < 0.0) return fail("Heights cannot be below zero")
        val months = y * 12.0 + mo
        val age = months / 12.0
        val w = when { months < 12.0 -> (months + 9.0) / 2.0; age <= 5.0 -> 2.0 * age + 8.0; else -> 3.0 * age + 7.0 }
        val rows = arrayListOf(r("expected weight (kg)", w))
        if (age >= 2.0 && age <= 12.0) rows += r("expected height (cm)", age * 6.0 + 77.0)
        if (fa > 0.0 && ma > 0.0) { val t = (fa + ma + (if (sex == 1) 13.0 else -13.0)) / 2.0; rows += r("likely adult height (cm)", t); rows += text("range", num(t - 8.5) + " to " + num(t + 8.5) + " cm") }
        return done(rows, "Quick formulas for an average child (weight: under 1 year (months + 9) ÷ 2; 1 to 5 years 2 × age + 8; older 3 × age + 7). They do not replace the WHO growth chart")
    }

    /** M32: dengue warning signs (v = seven signs, each 0 no / 1 yes). */
    fun dengue(v: List<BigDecimal>): EqResult {
        val p = (0..6).map { v[it].toInt() }
        if (p.any { it !in 0..1 }) return fail("Each sign is 0 (no) or 1 (yes)")
        val names = listOf("belly pain or tenderness", "vomiting again and again", "bleeding from the gums or nose", "very sleepy or restless", "fluid in the belly or chest", "liver enlarged over 2 cm", "blood thickening with a fast platelet fall")
        val yes = names.filterIndexed { i, _ -> p[i] == 1 }
        return done(
            listOf(r("warning signs", yes.size.toDouble()), text("present", if (yes.isEmpty()) "none" else yes.joinToString("; ")), text("do", if (yes.isEmpty()) "no warning sign: fluids, paracetamol only, daily check; come back at once if a sign appears" else "a warning sign is present: go to hospital now")),
            "WHO 2009 warning signs, in the order of the boxes: " + names.joinToString(", ") + ". The danger time is when the fever falls (day 3 to 7). No aspirin or ibuprofen",
        )
    }

    /** M32: mid-upper-arm circumference of a child (v = MUAC cm, age months). */
    fun muac(v: List<BigDecimal>): EqResult {
        val cm = d(v, 0); val mo = d(v, 1)
        if (cm < 5.0 || cm > 40.0) return fail("MUAC is 5 to 40 cm")
        if (mo < 6.0 || mo > 59.0) return fail("These limits are for children of 6 to 59 months")
        val c = when { cm < 11.5 -> "red: severe acute malnutrition (below 11.5 cm)"; cm < 12.5 -> "yellow: moderate acute malnutrition (11.5 to 12.5 cm)"; else -> "green: not wasted (12.5 cm or more)" }
        return done(listOf(r("MUAC (mm)", cm * 10.0), text("class", c)), "WHO limits for 6 to 59 months, left arm, midway between shoulder and elbow. Swelling of both feet means severe malnutrition whatever the tape says")
    }
    /**
     * WHO Child Growth Standards, weight-for-age, birth to 60 months (simplified field tables): for each month
     * −3 SD; −2 SD; median; +2 SD; +3 SD in kg.
     */
    private const val WFA_BOYS = "2.1;2.5;3.3;4.4;5.0 2.9;3.4;4.5;5.8;6.6 3.8;4.3;5.6;7.1;8.0 4.4;5.0;6.4;8.0;9.0 4.9;5.6;7.0;8.7;9.7 5.3;6.0;7.5;9.3;10.4 5.7;6.4;7.9;9.8;10.9 5.9;6.7;8.3;10.3;11.4 6.2;6.9;8.6;10.7;11.9 6.4;7.1;8.9;11.0;12.3 6.6;7.4;9.2;11.4;12.7 6.8;7.6;9.4;11.7;13.0 6.9;7.7;9.6;12.0;13.3 7.1;7.9;9.9;12.3;13.7 7.2;8.1;10.1;12.6;14.0 7.4;8.3;10.3;12.8;14.3 7.5;8.4;10.5;13.1;14.6 7.7;8.6;10.7;13.4;14.9 7.8;8.8;10.9;13.7;15.3 8.0;8.9;11.1;13.9;15.6 8.1;9.1;11.3;14.2;15.9 8.2;9.2;11.5;14.5;16.2 8.4;9.4;11.8;14.7;16.5 8.5;9.5;12.0;15.0;16.8 8.6;9.7;12.2;15.3;17.1 8.8;9.8;12.4;15.5;17.5 8.9;10.0;12.5;15.8;17.8 9.0;10.1;12.7;16.1;18.1 9.1;10.2;12.9;16.3;18.4 9.2;10.4;13.1;16.6;18.7 9.4;10.5;13.3;16.9;19.0 9.5;10.7;13.5;17.1;19.3 9.6;10.8;13.7;17.4;19.6 9.7;10.9;13.8;17.6;19.9 9.8;11.0;14.0;17.8;20.2 9.9;11.2;14.2;18.1;20.4 10.0;11.3;14.3;18.3;20.7 10.1;11.4;14.5;18.6;21.0 10.2;11.5;14.7;18.8;21.3 10.3;11.6;14.8;19.0;21.6 10.4;11.8;15.0;19.3;21.9 10.5;11.9;15.2;19.5;22.1 10.6;12.0;15.3;19.7;22.4 10.7;12.1;15.5;20.0;22.7 10.8;12.2;15.7;20.2;23.0 10.9;12.4;15.8;20.5;23.3 11.0;12.5;16.0;20.7;23.6 11.1;12.6;16.2;20.9;23.9 11.2;12.7;16.3;21.2;24.2 11.3;12.8;16.5;21.4;24.5 11.4;12.9;16.7;21.7;24.8 11.5;13.1;16.8;21.9;25.1 11.6;13.2;17.0;22.2;25.4 11.7;13.3;17.2;22.4;25.7 11.8;13.4;17.3;22.7;26.0 11.9;13.5;17.5;22.9;26.3 12.0;13.6;17.7;23.2;26.6 12.1;13.7;17.8;23.4;26.9 12.2;13.8;18.0;23.7;27.2 12.3;14.0;18.2;23.9;27.6 12.4;14.1;18.3;24.2;27.9"
    private const val WFA_GIRLS = "2.0;2.4;3.2;4.2;4.8 2.7;3.2;4.2;5.5;6.2 3.4;3.9;5.1;6.6;7.5 4.0;4.5;5.8;7.5;8.5 4.4;5.0;6.4;8.2;9.3 4.8;5.4;6.9;8.8;10.0 5.1;5.7;7.3;9.3;10.6 5.3;6.0;7.6;9.8;11.1 5.6;6.3;7.9;10.2;11.6 5.8;6.5;8.2;10.5;12.0 5.9;6.7;8.5;10.9;12.4 6.1;6.9;8.7;11.2;12.8 6.3;7.0;8.9;11.5;13.1 6.4;7.2;9.2;11.8;13.5 6.6;7.4;9.4;12.1;13.8 6.7;7.6;9.6;12.4;14.1 6.9;7.7;9.8;12.6;14.5 7.0;7.9;10.0;12.9;14.8 7.2;8.1;10.2;13.2;15.1 7.3;8.2;10.4;13.5;15.4 7.5;8.4;10.6;13.7;15.7 7.6;8.6;10.9;14.0;16.0 7.8;8.7;11.1;14.3;16.4 7.9;8.9;11.3;14.6;16.7 8.1;9.0;11.5;14.8;17.0 8.2;9.2;11.7;15.1;17.3 8.4;9.4;11.9;15.4;17.7 8.5;9.5;12.1;15.7;18.0 8.6;9.7;12.3;16.0;18.3 8.8;9.8;12.5;16.2;18.7 8.9;10.0;12.7;16.5;19.0 9.0;10.1;12.9;16.8;19.3 9.1;10.3;13.1;17.1;19.6 9.3;10.4;13.3;17.3;20.0 9.4;10.5;13.5;17.6;20.3 9.5;10.7;13.7;17.9;20.6 9.6;10.8;13.9;18.1;20.9 9.7;10.9;14.0;18.4;21.3 9.8;11.1;14.2;18.7;21.6 9.9;11.2;14.4;19.0;22.0 10.1;11.3;14.6;19.2;22.3 10.2;11.5;14.8;19.5;22.7 10.3;11.6;15.0;19.8;23.0 10.4;11.7;15.2;20.1;23.4 10.5;11.8;15.3;20.4;23.7 10.6;12.0;15.5;20.7;24.1 10.7;12.1;15.7;20.9;24.5 10.8;12.2;15.9;21.2;24.8 10.9;12.3;16.1;21.5;25.2 11.0;12.4;16.3;21.8;25.5 11.1;12.6;16.4;22.1;25.9 11.2;12.7;16.6;22.4;26.3 11.3;12.8;16.8;22.6;26.6 11.4;12.9;17.0;22.9;27.0 11.5;13.0;17.2;23.2;27.4 11.6;13.2;17.3;23.5;27.7 11.7;13.3;17.5;23.8;28.1 11.8;13.4;17.7;24.1;28.5 11.9;13.5;17.9;24.4;28.8 12.0;13.6;18.0;24.6;29.2 12.1;13.7;18.2;24.9;29.5"
    private fun wfa(table: String): List<List<Double>> = table.split(' ').map { m -> m.split(';').map { it.toDouble() } }
    private val BOYS by lazy { wfa(WFA_BOYS) }
    private val GIRLS by lazy { wfa(WFA_GIRLS) }

    /** The WHO weight-for-age limits of a month (0-60) and sex (1 boy, 2 girl): −3 SD, −2 SD, median, +2 SD, +3 SD in kg. */
    fun weightForAgeRow(months: Int, sex: Int): List<Double> = (if (sex == 1) BOYS else GIRLS)[months.coerceIn(0, 60)]

    /** M18: weight-for-age of a child under five on the WHO standard (v = age months, sex, weight kg). */
    fun weightForAge(v: List<BigDecimal>): EqResult {
        val mo = v[0].toInt(); val sex = v[1].toInt(); val w = d(v, 2)
        if (mo < 0 || mo > 60 || v[0].stripTrailingZeros().scale() > 0) return fail("Age is a whole number of months from 0 to 60")
        if (sex != 1 && sex != 2) return fail("Sex: 1 boy, 2 girl")
        if (w <= 0.0 || w > 60.0) return fail("Weight must be above 0 and at most 60 kg")
        val lim = weightForAgeRow(mo, sex)
        val cls = when { w < lim[0] -> "severely underweight (below −3 SD)"; w < lim[1] -> "underweight (below −2 SD)"; w <= lim[3] -> "in the normal range (−2 SD to +2 SD)"; w <= lim[4] -> "above +2 SD: check weight-for-height"; else -> "above +3 SD: check weight-for-height" }
        return done(
            listOf(text("weight-for-age", cls), r("median for this age (kg)", lim[2]), r("of the median (%)", w / lim[2] * 100.0), text("normal range", num(lim[1]) + " to " + num(lim[3]) + " kg"), r("−3 SD (kg)", lim[0]), r("+3 SD (kg)", lim[4])),
            "WHO Child Growth Standards, weight-for-age, simplified field tables (completed months). A heavy child is judged by weight-for-height, not by this table",
        )
    }
    /** The WHO length/height-for-age limits of a month (0-60) and sex (1 boy, 2 girl) in cm. */
    fun heightForAgeRow(months: Int, sex: Int): List<Double> = (if (sex == 1) WhoGrowth.lhfaBoys else WhoGrowth.lhfaGirls)[months.coerceIn(0, 60)]

    /** The WHO weight-for-length (lying, 45-110 cm) or weight-for-height (standing, 65-120 cm) limits in kg, or null outside the table. */
    fun weightForHeightRow(cm: Double, sex: Int, standing: Boolean): List<Double>? {
        val start = if (standing) 65.0 else 45.0
        val table = if (standing) (if (sex == 1) WhoGrowth.wfhBoys else WhoGrowth.wfhGirls) else (if (sex == 1) WhoGrowth.wflBoys else WhoGrowth.wflGirls)
        val i = Math.round((cm - start) * 2.0).toInt()
        return table.getOrNull(i)?.takeIf { i >= 0 }
    }

    /** M18: length or height for age on the WHO standard (v = age months, sex, cm, measured 1 lying / 2 standing). */
    fun heightForAge(v: List<BigDecimal>): EqResult {
        val mo = v[0].toInt(); val sex = v[1].toInt(); var cm = d(v, 2); val how = v[3].toInt()
        if (mo < 0 || mo > 60 || v[0].stripTrailingZeros().scale() > 0) return fail("Age is a whole number of months from 0 to 60")
        if (sex != 1 && sex != 2) return fail("Sex: 1 boy, 2 girl")
        if (cm < 30.0 || cm > 140.0) return fail("Length or height is 30 to 140 cm")
        if (how != 1 && how != 2) return fail("Measured: 1 lying down, 2 standing")
        // Under 2 years the standard is lying length, from 2 years standing height; the other way is corrected by 0.7 cm
        var fix: String? = null
        if (mo < 24 && how == 2) { cm += 0.7; fix = "0.7 cm was added because a child under 2 is compared as lying length" }
        if (mo >= 24 && how == 1) { cm -= 0.7; fix = "0.7 cm was taken off because a child of 2 or more is compared as standing height" }
        val lim = heightForAgeRow(mo, sex)
        val cls = when { cm < lim[0] -> "severely stunted (below −3 SD)"; cm < lim[1] -> "stunted (below −2 SD)"; cm <= lim[3] -> "in the normal range (−2 SD to +2 SD)"; cm <= lim[4] -> "tall (above +2 SD)"; else -> "very tall (above +3 SD)" }
        return done(
            listOf(text("height-for-age", cls), r("median for this age (cm)", lim[2]), text("normal range", num(lim[1]) + " to " + num(lim[3]) + " cm"), r("−3 SD (cm)", lim[0]), r("+3 SD (cm)", lim[4])),
            (if (fix != null) "$fix. " else "") + "WHO Child Growth Standards, length/height-for-age, simplified field tables (completed months)",
        )
    }

    /** M18: weight for length or height on the WHO standard (v = sex, cm, weight kg, measured 1 lying / 2 standing). */
    fun weightForHeight(v: List<BigDecimal>): EqResult {
        val sex = v[0].toInt(); val cm = d(v, 1); val w = d(v, 2); val how = v[3].toInt()
        if (sex != 1 && sex != 2) return fail("Sex: 1 boy, 2 girl")
        if (how != 1 && how != 2) return fail("Measured: 1 lying down (under 2 years), 2 standing (2 to 5 years)")
        if (w <= 0.0 || w > 60.0) return fail("Weight must be above 0 and at most 60 kg")
        val lim = weightForHeightRow(cm, sex, how == 2) ?: return fail(if (how == 2) "Standing height must be from 65 to 120 cm" else "Lying length must be from 45 to 110 cm")
        val cls = when { w < lim[0] -> "severe wasting (below −3 SD)"; w < lim[1] -> "wasting (below −2 SD)"; w <= lim[3] -> "in the normal range (−2 SD to +2 SD)"; w <= lim[4] -> "overweight (above +2 SD)"; else -> "obese (above +3 SD)" }
        return done(
            listOf(text("weight-for-" + (if (how == 2) "height" else "length"), cls), r("median for this size (kg)", lim[2]), text("normal range", num(lim[1]) + " to " + num(lim[3]) + " kg"), r("−3 SD (kg)", lim[0]), r("+3 SD (kg)", lim[4])),
            "WHO Child Growth Standards, weight-for-length (lying, 45 to 110 cm) and weight-for-height (standing, 65 to 120 cm), simplified field tables; the size is taken to the nearest 0.5 cm. Below −3 SD, or swelling of both feet, is severe acute malnutrition and needs care at once",
        )
    }
}
