package com.lantechbd.onemate.engine

import java.math.BigDecimal
import kotlin.math.exp
import kotlin.math.ln

/**
 * Catalog M5: ten-year risk of a heart or blood-vessel event from the published Framingham general cardiovascular
 * risk equation (D'Agostino 2008, laboratory version). It is an equation, not the region-by-region WHO/ISH colour
 * chart, and it is a learning reference, never a diagnosis.
 */
object MedicalRisk {
    private fun fail(n: String) = MedKit.fail(n)
    private fun r(l: String, d: Double) = MedKit.r(l, d)
    private fun text(l: String, v: String) = MedKit.text(l, v)
    private fun d(v: List<BigDecimal>, i: Int) = MedKit.d(v, i)

    /** v = sex (1 male, 2 female), age years, total cholesterol mg/dL, HDL mg/dL, systolic mmHg, on pressure drugs, smoker, diabetes. */
    fun cvdRisk(v: List<BigDecimal>): EqResult {
        val sex = v[0].toInt()
        val age = d(v, 1); val tc = d(v, 2); val hdl = d(v, 3); val sbp = d(v, 4)
        if (sex !in 1..2) return fail("Sex: 1 male, 2 female")
        if (age < 30.0 || age > 74.0) return fail("The equation is for ages 30 to 74")
        if (tc < 100.0 || tc > 500.0 || hdl < 10.0 || hdl > 150.0 || sbp < 80.0 || sbp > 250.0) return fail("Check the values: cholesterol 100-500, HDL 10-150 mg/dL, systolic 80-250 mmHg")
        if (!MedKit.flags(v, 5, 7)) return fail(MedKit.FLAGS)
        val treated = v[5].toInt() == 1; val smoker = v[6].toInt() == 1; val diabetes = v[7].toInt() == 1
        val male = sex == 1
        val sum = if (male) {
            3.06117 * ln(age) + 1.12370 * ln(tc) - 0.93263 * ln(hdl) + (if (treated) 1.99881 else 1.93303) * ln(sbp) +
                (if (smoker) 0.65451 else 0.0) + (if (diabetes) 0.57367 else 0.0)
        } else {
            2.32888 * ln(age) + 1.20904 * ln(tc) - 0.70833 * ln(hdl) + (if (treated) 2.82263 else 2.76157) * ln(sbp) +
                (if (smoker) 0.52873 else 0.0) + (if (diabetes) 0.69154 else 0.0)
        }
        val mean = if (male) 23.9802 else 26.1931
        val s0 = if (male) 0.88936 else 0.95012
        val risk = (1.0 - Math.pow(s0, exp(sum - mean))) * 100.0
        val band = if (risk < 10.0) "under 10 %: low" else if (risk < 20.0) "10 to under 20 %: moderate" else if (risk < 30.0) "20 to under 30 %: high" else if (risk < 40.0) "30 to under 40 %: very high" else "40 % or more: highest"
        return MedKit.done(
            listOf(r("10-year risk (%)", risk), text("band (the cut-offs used on WHO/ISH charts)", band), r("total cholesterol : HDL", tc / hdl)),
            "Framingham general cardiovascular equation, not the WHO/ISH region chart; it can over-estimate in some populations; use it to compare and to talk, not to decide",
        )
    }
}
