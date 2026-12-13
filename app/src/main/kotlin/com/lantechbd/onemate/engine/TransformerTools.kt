package com.lantechbd.onemate.engine

import java.math.BigDecimal

/** v0.1.245: the transformer page. Ideal transformer formulas only (no losses); the note says so. */
object TransformerTools {
    /** v = primary volts, secondary volts, load in VA. */
    fun basic(v: List<BigDecimal>): EqResult {
        val vp = v[0].toDouble(); val vs = v[1].toDouble(); val va = v[2].toDouble()
        if (vp <= 0.0 || vs <= 0.0 || va <= 0.0) return ModeFmt.fail("Volts and VA must be above zero")
        val ratio = vp / vs
        return EqResult(
            listOf(
                ModeFmt.r("turns ratio Np : Ns", ratio),
                ModeFmt.r("secondary current (A)", va / vs),
                ModeFmt.r("primary current (A)", va / vp),
            ),
            "Ideal transformer (no losses): ratio = Vp ÷ Vs, current = VA ÷ volts. A real one draws a little more.",
        )
    }
}
