package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/** Shared helpers of the advanced Medical calculators. */
internal object MedKit {
    fun fail(n: String) = ModeFmt.fail(n)
    fun r(l: String, d: Double) = ToolFmt.row(l, ToolFmt.fromDouble(d, 6))
    fun text(l: String, v: String) = ModeFmt.text(l, v)
    fun d(v: List<BigDecimal>, i: Int) = v[i].toDouble()
    fun done(rows: List<EqRow>, note: String? = null) = EqResult(rows, if (note == null) Medical.CAUTION else "$note. ${Medical.CAUTION}")

    /** True when every box from [from] to [to] holds 0 or 1. */
    fun flags(v: List<BigDecimal>, from: Int, to: Int) = (from..to).all { v[it].toDouble() == 0.0 || v[it].toDouble() == 1.0 }
    fun sum(v: List<BigDecimal>, from: Int, to: Int): Int = (from..to).sumOf { v[it].toInt() }
    const val FLAGS = "Each yes/no box must be 1 (yes) or 0 (no)"

    /** Standard normal quantile by bisection on the cumulative curve. */
    fun probit(p: Double): Double {
        var lo = -8.0; var hi = 8.0
        repeat(80) { val m = (lo + hi) / 2; if (MA.phi(m) < p) lo = m else hi = m }
        return (lo + hi) / 2
    }

    /** A score table where each box is a count 0 or more up to its own limit. */
    fun inRange(v: List<BigDecimal>, limits: List<Int>): Boolean = limits.indices.all { v[it].toDouble() >= 0.0 && v[it].toDouble() <= limits[it] && v[it].toDouble() == v[it].toInt().toDouble() }
}

/**
 * Advanced Medical calculators, scores and laboratory part (catalog M4 to M20). Published scoring rules only, written in
 * our own words; no table of a licensed product is copied. Every answer is a learning reference, never a diagnosis.
 */
object MedicalAdv {
    private fun fail(n: String) = MedKit.fail(n)
    private fun r(l: String, d: Double) = MedKit.r(l, d)
    private fun text(l: String, v: String) = MedKit.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MedKit.d(v, i)
    private fun done(rows: List<EqRow>, note: String? = null) = MedKit.done(rows, note)

    /** M4: CHA₂DS₂-VASc (v = heart failure, high pressure, age, diabetes, stroke or TIA, vascular disease, female). */
    fun cha2ds2vasc(v: List<BigDecimal>): EqResult {
        val age = d(v, 2)
        if (!MedKit.flags(v, 0, 1) || !MedKit.flags(v, 3, 6)) return fail(MedKit.FLAGS)
        if (age < 0.0 || age > 120.0) return fail("Age must be 0 to 120")
        val agePts = if (age >= 75.0) 2 else if (age >= 65.0) 1 else 0
        val s = v[0].toInt() + v[1].toInt() + agePts + v[3].toInt() + 2 * v[4].toInt() + v[5].toInt() + v[6].toInt()
        val female = v[6].toInt() == 1
        val other = s - (if (female) 1 else 0)
        val advice = when { other == 0 -> "low: usually no anticoagulant"; other == 1 -> "intermediate: an oral anticoagulant is usually considered"; else -> "higher: an oral anticoagulant is usually advised" }
        return done(listOf(r("CHA₂DS₂-VASc", s.toDouble()), text("stroke risk in atrial fibrillation", advice)), "Points: heart failure 1, high pressure 1, age 65 to 74 is 1 and 75 or more is 2, diabetes 1, stroke or TIA 2, vascular disease 1, female 1. The female point alone does not count as a risk")
    }

    /** M4: HAS-BLED bleeding risk (v = nine yes/no boxes). */
    fun hasBled(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 8)) return fail(MedKit.FLAGS)
        val s = MedKit.sum(v, 0, 8)
        val risk = if (s >= 3) "high (3 or more): correct what can be corrected and review often" else if (s >= 1) "moderate" else "low"
        return done(listOf(r("HAS-BLED", s.toDouble()), text("bleeding risk", risk)), "One point each: pressure over 160, kidney disease, liver disease, stroke, earlier bleeding, unstable INR, age over 65, drugs (aspirin, NSAID), alcohol. A high score is a reason for care, not to stop an anticoagulant by itself")
    }

    /** M4: HEART score (v = history 0-2, ECG 0-2, age, number of risk factors, known vascular disease 0/1, troponin 0-2). */
    fun heartScore(v: List<BigDecimal>): EqResult {
        val h = v[0].toInt(); val e = v[1].toInt(); val age = d(v, 2); val rf = v[3].toInt(); val ath = v[4].toInt(); val t = v[5].toInt()
        if (h !in 0..2 || e !in 0..2 || t !in 0..2 || ath !in 0..1 || rf !in 0..9 || age < 0.0 || age > 120.0) return fail("History, ECG and troponin are 0 to 2; known disease 0 or 1; risk factors 0 to 9; age 0 to 120")
        val agePts = if (age >= 65.0) 2 else if (age >= 45.0) 1 else 0
        val rfPts = if (ath == 1 || rf >= 3) 2 else if (rf >= 1) 1 else 0
        val s = h + e + agePts + rfPts + t
        val risk = when { s <= 3 -> "low (0 to 3): about 2 in 100 have a major cardiac event in 6 weeks"; s <= 6 -> "moderate (4 to 6): about 12 to 17 in 100; observation and tests"; else -> "high (7 to 10): about 50 or more in 100; early invasive plan" }
        return done(listOf(r("HEART score", s.toDouble()), text("risk", risk), text("points", "history $h, ECG $e, age $agePts, risk factors $rfPts, troponin $t")), "Chest pain in the emergency room. Risk factors counted: high pressure, high cholesterol, diabetes, obesity, smoking, family history")
    }

    /** M4: TIMI risk score for unstable angina and NSTEMI (v = seven yes/no boxes). */
    fun timi(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 6)) return fail(MedKit.FLAGS)
        val s = MedKit.sum(v, 0, 6)
        val pct = listOf(4.7, 4.7, 8.3, 13.2, 19.9, 26.2, 40.9, 40.9)[s]
        val risk = if (s <= 2) "low" else if (s <= 4) "intermediate" else "high"
        return done(listOf(r("TIMI", s.toDouble()), text("risk", risk), r("death, heart attack or urgent revascularisation in 14 days (%)", pct)), "One point each: age 65 or more, 3 or more risk factors, known narrowing of 50 % or more, aspirin in the last 7 days, two or more angina episodes in 24 hours, ST change, raised marker")
    }

    /** M7: anion gap, corrected sodium and calcium, osmolality and FENa (v = Na, Cl, HCO₃, glucose mg/dL, Ca mg/dL, albumin g/dL, urea nitrogen mg/dL, measured osmolality, urine Na, urine creatinine, blood creatinine). */
    fun electrolytes(v: List<BigDecimal>): EqResult {
        val na = d(v, 0); val cl = d(v, 1); val hco = d(v, 2); val glu = d(v, 3); val ca = d(v, 4); val alb = d(v, 5); val bun = d(v, 6); val osm = d(v, 7); val una = d(v, 8); val ucr = d(v, 9); val pcr = d(v, 10)
        if (na < 90.0 || na > 200.0 || cl <= 0.0 || hco <= 0.0) return fail("Type sodium (90 to 200), chloride and bicarbonate above zero")
        if ((3..10).any { d(v, it) < 0.0 }) return fail("Values cannot be below zero")
        val rows = ArrayList<EqRow>()
        val ag = na - cl - hco
        rows += r("anion gap (mEq/L)", ag)
        if (alb > 0.0) rows += r("anion gap corrected for albumin", ag + 2.5 * (4.0 - alb))
        rows += text("anion gap reading", if (ag > 12.0) "high (above about 12): look for lactate, ketones, kidney failure, toxins" else if (ag < 4.0) "low: check albumin and the lab values" else "usual (about 4 to 12)")
        if (glu > 0.0) rows += r("sodium corrected for glucose (mEq/L)", na + 1.6 * (glu - 100.0) / 100.0)
        if (ca > 0.0 && alb > 0.0) rows += r("calcium corrected for albumin (mg/dL)", ca + 0.8 * (4.0 - alb))
        if (glu > 0.0 && bun > 0.0) {
            val calc = 2.0 * na + glu / 18.0 + bun / 2.8
            rows += r("calculated osmolality (mOsm/kg)", calc)
            if (osm > 0.0) { val gap = osm - calc; rows += r("osmolal gap", gap); rows += text("osmolal gap reading", if (gap > 10.0) "raised (above 10): think of alcohols or other unmeasured osmoles" else "not raised") }
        }
        if (una > 0.0 && ucr > 0.0 && pcr > 0.0) {
            val fe = una * pcr / (na * ucr) * 100.0
            rows += r("FENa (%)", fe)
            rows += text("FENa reading", if (fe < 1.0) "below 1 %: fits a low-flow kidney (before the kidney) cause" else if (fe > 2.0) "above 2 %: fits tubular injury" else "1 to 2 %: in between")
        }
        return done(rows, "Anion gap = Na − Cl − HCO₃ (no potassium). Corrected Na adds 1.6 per 100 mg/dL of glucose above 100. Corrected Ca adds 0.8 per 1 g/dL of albumin below 4. Osmolality = 2·Na + glucose/18 + urea nitrogen/2.8. Type 0 for what you do not have")
    }

    /** M8: blood gas reading, A-a gradient and P/F (v = pH, PaCO₂ mmHg, HCO₃, PaO₂ mmHg, FiO₂ %, age, air pressure mmHg). */
    fun abg(v: List<BigDecimal>): EqResult {
        val ph = d(v, 0); val pc = d(v, 1); val hc = d(v, 2); val po = d(v, 3); val fi = d(v, 4); val age = d(v, 5); val pb = d(v, 6)
        if (ph < 6.5 || ph > 8.0 || pc < 5.0 || pc > 200.0 || hc < 1.0 || hc > 60.0 || po <= 0.0 || fi < 21.0 || fi > 100.0 || age < 0.0 || age > 120.0 || pb < 300.0 || pb > 800.0) return fail("Check: pH 6.5 to 8, PaCO₂ 5 to 200, HCO₃ 1 to 60, PaO₂ above 0, FiO₂ 21 to 100 %, air pressure 300 to 800")
        val acid = ph < 7.35; val alk = ph > 7.45
        val hiC = pc > 45.0; val loC = pc < 35.0; val loH = hc < 22.0; val hiH = hc > 26.0
        val primary = when {
            acid && hiC && loH -> "mixed respiratory and metabolic acidosis"
            acid && hiC -> "respiratory acidosis"
            acid && loH -> "metabolic acidosis"
            acid -> "acidaemia with near-usual CO₂ and bicarbonate: recheck the values"
            alk && loC && hiH -> "mixed respiratory and metabolic alkalosis"
            alk && loC -> "respiratory alkalosis"
            alk && hiH -> "metabolic alkalosis"
            alk -> "alkalaemia with near-usual CO₂ and bicarbonate: recheck the values"
            hiC || loC || loH || hiH -> "pH in range but CO₂ or bicarbonate is off: compensated or mixed disorder"
            else -> "no acid-base disorder"
        }
        val rows = arrayListOf(text("acid-base pattern", primary), r("pH from the Henderson-Hasselbalch check", 6.1 + Math.log10(hc / (0.03 * pc))))
        if (loH && !hiC) rows += r("expected PaCO₂ by Winter's formula (±2)", 1.5 * hc + 8.0)
        if (hiH && !loC) rows += r("expected PaCO₂ for metabolic alkalosis", 40.0 + 0.7 * (hc - 24.0))
        val aa = fi / 100.0 * (pb - 47.0) - pc / 0.8 - po
        rows += r("A-a gradient (mmHg)", aa); rows += r("usual upper limit for this age (about age/4 + 4)", age / 4.0 + 4.0)
        val pf = po / (fi / 100.0)
        rows += r("PaO₂/FiO₂ (P/F)", pf)
        rows += text("P/F reading", if (pf >= 300.0) "300 or more: usual" else if (pf >= 200.0) "200 to 300: mild oxygen problem (ARDS grade needs PEEP of 5 or more and imaging)" else if (pf >= 100.0) "100 to 200: moderate" else "below 100: severe")
        return done(rows, "Alveolar gas equation with respiratory quotient 0.8. A normal A-a gradient with low PaO₂ points to low breathing; a raised one to a lung cause. Use the usual lab ranges of your own hospital")
    }

    /** M10: CURB-65 (v = confusion 0/1, urea mmol/L, breaths, systolic, diastolic, age). */
    fun curb65(v: List<BigDecimal>): EqResult {
        val c = v[0].toInt(); val urea = d(v, 1); val rr = d(v, 2); val sys = d(v, 3); val dia = d(v, 4); val age = d(v, 5)
        if (c !in 0..1 || urea < 0.0 || rr <= 0.0 || sys <= 0.0 || dia <= 0.0 || age < 0.0) return fail("Confusion is 0 or 1; the rest must be above zero")
        val s = c + (if (urea > 7.0) 1 else 0) + (if (rr >= 30.0) 1 else 0) + (if (sys < 90.0 || dia <= 60.0) 1 else 0) + (if (age >= 65.0) 1 else 0)
        val mort = listOf(0.6, 2.7, 6.8, 14.0, 27.8, 27.8)[s]
        val plan = when { s <= 1 -> "low risk: treatment at home may be possible"; s == 2 -> "consider a short hospital stay"; s == 3 -> "severe pneumonia: hospital"; else -> "very severe: think of intensive care" }
        return done(listOf(r("CURB-65", s.toDouble()), text("plan", plan), r("30-day death in the original study (%)", mort)), "One point each: confusion, urea above 7 mmol/L (urea nitrogen above 19 mg/dL), breathing 30 or more, systolic below 90 or diastolic 60 or less, age 65 or more")
    }

    /** M10: Wells score for deep vein thrombosis (v = ten yes/no boxes, the last is "another diagnosis at least as likely"). */
    fun wellsDvt(v: List<BigDecimal>): EqResult {
        if (!MedKit.flags(v, 0, 9)) return fail(MedKit.FLAGS)
        val s = MedKit.sum(v, 0, 8) - 2 * v[9].toInt()
        val tier = if (s >= 3) "high" else if (s >= 1) "moderate" else "low"
        return done(listOf(r("Wells DVT", s.toDouble()), text("three-level risk", tier), text("two-level", if (s >= 2) "DVT likely: scan" else "DVT unlikely: a D-dimer test can help")), "One point each: active cancer, paralysis or leg in plaster, bedridden 3 days or recent surgery, tenderness along the deep veins, whole leg swollen, calf 3 cm bigger, pitting swelling, collateral surface veins, earlier DVT; minus 2 if another diagnosis is at least as likely")
    }

    /** M10: Wells score for pulmonary embolism (v = DVT signs 0/1, PE most likely 0/1, pulse, immobile or surgery 0/1, earlier DVT or PE 0/1, coughing blood 0/1, cancer 0/1). */
    fun wellsPe(v: List<BigDecimal>): EqResult {
        val pulse = d(v, 2)
        if (!MedKit.flags(v, 0, 1) || !MedKit.flags(v, 3, 6)) return fail(MedKit.FLAGS)
        if (pulse <= 0.0) return fail("Type the pulse")
        val s = 3.0 * v[0].toInt() + 3.0 * v[1].toInt() + (if (pulse > 100.0) 1.5 else 0.0) + 1.5 * v[3].toInt() + 1.5 * v[4].toInt() + v[5].toInt() + v[6].toInt()
        val tier = if (s > 6.0) "high" else if (s >= 2.0) "moderate" else "low"
        return done(listOf(r("Wells PE", s), text("three-level risk", tier), text("two-level", if (s > 4.0) "PE likely: imaging" else "PE unlikely: a D-dimer test can help")), "Points: signs of DVT 3, PE the most likely diagnosis 3, pulse over 100 1.5, immobile 3 days or surgery in 4 weeks 1.5, earlier DVT or PE 1.5, coughing blood 1, cancer 1")
    }

    /** M11: burn size by the rule of nines and the first-day fluid plan (v = % of head, right arm, left arm, front trunk, back trunk, right leg, left leg, perineum burned; weight kg; hours since the burn). */
    fun burn(v: List<BigDecimal>): EqResult {
        val share = listOf(9.0, 9.0, 9.0, 18.0, 18.0, 18.0, 18.0, 1.0)
        val w = d(v, 8); val h = d(v, 9)
        if ((0..7).any { d(v, it) < 0.0 || d(v, it) > 100.0 }) return fail("Each region burned is 0 to 100 %")
        if (w <= 0.0 || w > 300.0 || h < 0.0 || h > 24.0) return fail("Weight above zero and hours since the burn 0 to 24")
        val tbsa = (0..7).sumOf { d(v, it) / 100.0 * share[it] }
        val rows = arrayListOf(r("burn area (% of the body)", tbsa))
        if (tbsa < 10.0) { rows += text("fluid plan", "below 10 %: oral fluids are usual; a burn centre decides"); return done(rows, "Count only partial-thickness (blisters) and full-thickness burns; reddening alone is not counted. Rule of nines is for adults; children have a bigger head") }
        val total = 4.0 * w * tbsa
        rows += r("Parkland total for 24 hours (mL)", total); rows += r("half in the first 8 hours (mL)", total / 2)
        if (h < 8.0) rows += r("rate for the rest of the first 8 hours (mL/h)", total / 2 / (8.0 - h)) else rows += text("first 8 hours", "already over: the doctor decides how to catch up")
        rows += r("rate for the next 16 hours (mL/h)", total / 2 / 16.0)
        rows += r("target urine (mL/h, adult 0.5 mL/kg/h)", 0.5 * w)
        return done(rows, "Parkland: 4 mL × kg × % burned of Ringer's lactate, counted from the time of the burn, then changed by urine output. Adult figures; a child's plan differs. Modified Brooke uses 2 mL instead of 4")
    }

    /** M12: Child-Pugh (v = bilirubin mg/dL, albumin g/dL, INR, ascites 0 none/1 mild/2 moderate-severe, brain fog 0 none/1 grade 1-2/2 grade 3-4). */
    fun childPugh(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val a = d(v, 1); val inr = d(v, 2); val asc = v[3].toInt(); val enc = v[4].toInt()
        if (b < 0.0 || a <= 0.0 || inr <= 0.0 || asc !in 0..2 || enc !in 0..2) return fail("Bilirubin, albumin and INR above zero; ascites and encephalopathy 0, 1 or 2")
        val s = (if (b < 2.0) 1 else if (b <= 3.0) 2 else 3) + (if (a > 3.5) 1 else if (a >= 2.8) 2 else 3) + (if (inr < 1.7) 1 else if (inr <= 2.3) 2 else 3) + (asc + 1) + (enc + 1)
        val cls = if (s <= 6) "A (well compensated)" else if (s <= 9) "B (significant impairment)" else "C (decompensated)"
        val survive = if (s <= 6) "about 100 % one-year survival" else if (s <= 9) "about 80 %" else "about 45 %"
        return done(listOf(r("Child-Pugh points", s.toDouble()), text("class", cls), text("one-year survival, older series", survive)), "Bilirubin below 2, 2 to 3, above 3; albumin above 3.5, 2.8 to 3.5, below 2.8; INR below 1.7, 1.7 to 2.3, above 2.3 score 1, 2, 3. Ascites and brain fog score 1 to 3")
    }

    /** M12: MELD and MELD-Na (v = bilirubin mg/dL, INR, creatinine mg/dL, sodium, dialysis twice a week 0/1). */
    fun meld(v: List<BigDecimal>): EqResult {
        val b = d(v, 0); val inr = d(v, 1); val cr = d(v, 2); val na = d(v, 3); val dia = v[4].toInt()
        if (b <= 0.0 || inr <= 0.0 || cr <= 0.0 || na < 100.0 || na > 170.0 || dia !in 0..1) return fail("Bilirubin, INR and creatinine above zero, sodium 100 to 170, dialysis 0 or 1")
        val bb = maxOf(1.0, b); val ii = maxOf(1.0, inr); val cc = if (dia == 1) 4.0 else minOf(4.0, maxOf(1.0, cr))
        val m = Math.round(10.0 * (0.957 * ln(cc) + 0.378 * ln(bb) + 1.120 * ln(ii) + 0.643)).toDouble()
        val nn = minOf(137.0, maxOf(125.0, na))
        val mn = Math.round(m + 1.32 * (137.0 - nn) - 0.033 * m * (137.0 - nn)).toDouble()
        val band = if (mn >= 40.0) "40 or more: very high short-term risk" else if (mn >= 30.0) "30 to 39: high" else if (mn >= 20.0) "20 to 29: moderate" else if (mn >= 10.0) "10 to 19: lower" else "below 10: low"
        return done(listOf(r("MELD", m), r("MELD-Na", mn), text("three-month risk band (MELD-Na)", band)), "Values below 1 count as 1; creatinine is capped at 4 (and set to 4 on dialysis); sodium is held between 125 and 137. This is the classic MELD, not MELD 3.0")
    }

    /** M12: FIB-4 and APRI (v = age, AST, ALT, platelets ×10⁹/L, AST upper limit). */
    fun fib4(v: List<BigDecimal>): EqResult {
        val age = d(v, 0); val ast = d(v, 1); val alt = d(v, 2); val plt = d(v, 3); val uln = d(v, 4)
        if (age <= 0.0 || ast <= 0.0 || alt <= 0.0 || plt <= 0.0 || uln <= 0.0) return fail("All values must be above zero")
        val f = age * ast / (plt * sqrt(alt)); val a = ast / uln / plt * 100.0
        val lo = if (age >= 65.0) 2.0 else 1.3
        val fr = if (f < lo) "low (below ${if (age >= 65.0) "2.0" else "1.3"}): advanced scarring unlikely" else if (f > 2.67) "high (above 2.67): advanced scarring likely, refer" else "in between: a second test is needed"
        val ar = if (a < 0.5) "below 0.5: significant scarring unlikely" else if (a > 1.5) "above 1.5: significant scarring likely (above 2 suggests cirrhosis)" else "0.5 to 1.5: in between"
        return done(listOf(r("FIB-4", f), text("FIB-4 reading", fr), r("APRI", a), text("APRI reading", ar)), "FIB-4 = age × AST ÷ (platelets × √ALT); APRI = (AST ÷ upper limit) ÷ platelets × 100. Platelets in 10⁹/L")
    }

    /** M15: absolute neutrophil count and reticulocyte index (v = white cells ×10³/µL, neutrophils %, bands %, reticulocytes %, haematocrit %). */
    fun anc(v: List<BigDecimal>): EqResult {
        val w = d(v, 0); val n = d(v, 1); val b = d(v, 2); val rt = d(v, 3); val hct = d(v, 4)
        if (w <= 0.0 || n < 0.0 || b < 0.0 || n + b > 100.0 || rt < 0.0 || hct < 0.0 || hct > 70.0) return fail("White cells above zero, neutrophils plus bands up to 100 %, haematocrit 0 to 70 %")
        val anc = w * 1000.0 * (n + b) / 100.0
        val sev = if (anc >= 1500.0) "normal (1500 or more)" else if (anc >= 1000.0) "mild neutropenia" else if (anc >= 500.0) "moderate neutropenia" else "severe neutropenia (below 500): infection risk is high"
        val rows = arrayListOf(r("ANC (cells/µL)", anc), text("reading", sev))
        if (rt > 0.0 && hct > 0.0) {
            val corr = rt * hct / 45.0
            val mat = if (hct >= 40.0) 1.0 else if (hct >= 30.0) 1.5 else if (hct >= 20.0) 2.0 else 2.5
            val rpi = corr / mat
            rows += r("reticulocytes corrected for anaemia (%)", corr); rows += r("reticulocyte production index", rpi)
            rows += text("marrow response", if (rpi >= 2.0) "2 or more: marrow is answering (bleeding or breakdown)" else "below 2: marrow is not answering enough")
        }
        return done(rows, "ANC = white cells × (neutrophils + bands %). Corrected reticulocytes = reticulocyte % × haematocrit ÷ 45; the index divides that by a maturation time of 1 to 2.5 days. Type 0 reticulocytes to skip")
    }

    /** M16: NIHSS stroke scale (v = the 15 item scores in order). */
    fun nihss(v: List<BigDecimal>): EqResult {
        val lim = listOf(3, 2, 2, 2, 3, 3, 4, 4, 4, 4, 2, 2, 3, 2, 2)
        if (!MedKit.inRange(v, lim)) return fail("Each item is a whole number from 0 up to its own top: " + lim.joinToString(" "))
        val s = MedKit.sum(v, 0, 14)
        val cat = if (s == 0) "no stroke signs" else if (s <= 4) "minor" else if (s <= 15) "moderate" else if (s <= 20) "moderate to severe" else "severe"
        return done(listOf(r("NIHSS", s.toDouble()), text("severity", cat), text("arms and legs", "motor total ${MedKit.sum(v, 6, 9)} of 16")), "Items in order: consciousness 0-3, questions 0-2, commands 0-2, gaze 0-2, vision 0-3, face 0-3, left arm 0-4, right arm 0-4, left leg 0-4, right leg 0-4, ataxia 0-2, sensation 0-2, language 0-3, speech 0-2, neglect 0-2. Score at the bedside by the official examination; this only adds up")
    }

    /** M19: sensitivity, specificity and predictive values (v = true positive, false positive, false negative, true negative). */
    fun diagnostic(v: List<BigDecimal>): EqResult {
        val tp = d(v, 0); val fp = d(v, 1); val fn = d(v, 2); val tn = d(v, 3)
        if ((0..3).any { d(v, it) < 0.0 } || tp + fp + fn + tn <= 0.0) return fail("Counts cannot be below zero and cannot all be zero")
        val rows = ArrayList<EqRow>()
        val sens = if (tp + fn > 0.0) tp / (tp + fn) else Double.NaN
        val spec = if (tn + fp > 0.0) tn / (tn + fp) else Double.NaN
        if (!sens.isNaN()) rows += r("sensitivity (%)", sens * 100.0)
        if (!spec.isNaN()) rows += r("specificity (%)", spec * 100.0)
        if (tp + fp > 0.0) rows += r("positive predictive value (%)", tp / (tp + fp) * 100.0)
        if (tn + fn > 0.0) rows += r("negative predictive value (%)", tn / (tn + fn) * 100.0)
        if (!sens.isNaN() && !spec.isNaN()) {
            rows += if (spec < 1.0) r("positive likelihood ratio", sens / (1.0 - spec)) else text("positive likelihood ratio", "very large (no false positives)")
            rows += if (spec > 0.0) r("negative likelihood ratio", (1.0 - sens) / spec) else text("negative likelihood ratio", "very large")
        }
        rows += r("accuracy (%)", (tp + tn) / (tp + fp + fn + tn) * 100.0); rows += r("prevalence in this table (%)", (tp + fn) / (tp + fp + fn + tn) * 100.0)
        return done(rows, "Predictive values depend on how common the disease is in the table; sensitivity and specificity do not")
    }

    /** M19: probability after a test (v = chance before the test %, sensitivity %, specificity %). */
    fun postTest(v: List<BigDecimal>): EqResult {
        val pre = d(v, 0); val se = d(v, 1); val sp = d(v, 2)
        if (pre <= 0.0 || pre >= 100.0 || se < 0.0 || se > 100.0 || sp < 0.0 || sp > 100.0) return fail("Chance before the test above 0 and below 100; sensitivity and specificity 0 to 100")
        val odds = pre / (100.0 - pre)
        val rows = ArrayList<EqRow>()
        if (sp < 100.0) { val lrp = se / (100.0 - sp); val o = odds * lrp; rows += r("positive likelihood ratio", lrp); rows += r("chance after a positive test (%)", o / (1.0 + o) * 100.0) } else rows += r("chance after a positive test (%)", 100.0)
        if (sp > 0.0) { val lrn = (100.0 - se) / sp; val o = odds * lrn; rows += r("negative likelihood ratio", lrn); rows += r("chance after a negative test (%)", o / (1.0 + o) * 100.0) }
        return done(rows, "Bayes with odds: after-odds = before-odds × likelihood ratio. The test only moves the chance; it does not give a yes or no")
    }

    /** M20: trial result measures (v = events in the treated group, treated total, events in the control group, control total). */
    fun trial(v: List<BigDecimal>): EqResult {
        val ee = d(v, 0); val et = d(v, 1); val ce = d(v, 2); val ct = d(v, 3)
        if (et <= 0.0 || ct <= 0.0 || ee < 0.0 || ce < 0.0 || ee > et || ce > ct) return fail("Events cannot be more than the group total, and totals must be above zero")
        val eer = ee / et; val cer = ce / ct; val arr = cer - eer
        val rows = arrayListOf(r("risk in treated (%)", eer * 100.0), r("risk in control (%)", cer * 100.0), r("absolute risk reduction (%)", arr * 100.0))
        if (cer > 0.0) { rows += r("relative risk reduction (%)", arr / cer * 100.0); rows += r("relative risk", eer / cer) }
        if (arr != 0.0) rows += r(if (arr > 0.0) "number needed to treat" else "number needed to harm", abs(1.0 / arr))
        if (ee < et && ce < ct && ce > 0.0 && ee > 0.0) {
            val or = (ee / (et - ee)) / (ce / (ct - ce))
            val se = sqrt(1.0 / ee + 1.0 / (et - ee) + 1.0 / ce + 1.0 / (ct - ce))
            rows += r("odds ratio", or); rows += text("odds ratio 95 % interval", ModeFmt.num(Math.exp(ln(or) - 1.96 * se), 4) + " to " + ModeFmt.num(Math.exp(ln(or) + 1.96 * se), 4))
            val rr = eer / cer; val sr = sqrt(1.0 / ee - 1.0 / et + 1.0 / ce - 1.0 / ct)
            rows += text("relative risk 95 % interval", ModeFmt.num(Math.exp(ln(rr) - 1.96 * sr), 4) + " to " + ModeFmt.num(Math.exp(ln(rr) + 1.96 * sr), 4))
        }
        return done(rows, "NNT = 1 ÷ absolute risk reduction. A positive reduction means the treated group did better. Intervals use the log method and need events in both groups")
    }

    /** M20: sample size (v = kind 1 proportion, 2 mean, 3 two means, 4 two proportions; confidence %, power %, a, b). */
    fun sampleSize(v: List<BigDecimal>): EqResult {
        val k = v[0].toInt(); val conf = d(v, 1); val pw = d(v, 2); val a = d(v, 3); val b = d(v, 4)
        if (k !in 1..4 || conf <= 50.0 || conf >= 100.0 || pw <= 50.0 || pw >= 100.0) return fail("Kind 1 to 4, confidence above 50 and below 100, power above 50 and below 100")
        val za = MedKit.probit((1.0 + conf / 100.0) / 2.0); val zb = MedKit.probit(pw / 100.0)
        val n: Double; val what: String
        when (k) {
            1 -> { if (a <= 0.0 || a >= 100.0 || b <= 0.0 || b >= 100.0) return fail("Expected % and margin % must be between 0 and 100"); val p = a / 100.0; val e = b / 100.0; n = za * za * p * (1.0 - p) / (e * e); what = "people for a survey of one proportion" }
            2 -> { if (a <= 0.0 || b <= 0.0) return fail("Standard deviation and margin must be above zero"); n = (za * a / b).pow(2); what = "people to estimate a mean" }
            3 -> { if (a <= 0.0 || b <= 0.0) return fail("Standard deviation and difference must be above zero"); n = 2.0 * a * a * (za + zb).pow(2) / (b * b); what = "people in each group to compare two means" }
            else -> { if (a <= 0.0 || a >= 100.0 || b <= 0.0 || b >= 100.0 || a == b) return fail("Two different percentages between 0 and 100"); val p1 = a / 100.0; val p2 = b / 100.0; n = (za + zb).pow(2) * (p1 * (1.0 - p1) + p2 * (1.0 - p2)) / ((p1 - p2) * (p1 - p2)); what = "people in each group to compare two proportions" }
        }
        val c = ceil(n - 1e-9)
        return done(listOf(r(what, c), r("z for the confidence", za), r("z for the power", zb)), "Kind 1: a = expected %, b = margin %. Kind 2: a = standard deviation, b = margin. Kind 3: a = standard deviation, b = difference to find. Kind 4: a and b = the two expected %. Add about 10 to 20 % for drop-outs")
    }
}
