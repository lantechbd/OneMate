package com.lantechbd.onemate.engine

import java.math.BigDecimal

/**
 * Own functions of the calculator: ƒ1 to ƒ7, each a formula of X (for example X^2+1).
 * Once saved they are written like any function: ƒ1(3).
 */
object UserFunctions {
    val NAMES = (1..7).map { "ƒ$it" }

    /** The formula of each function, already closed (brackets balanced). */
    val bodies = HashMap<String, String>()
    private var depth = 0

    fun apply(name: String, x: BigDecimal, degrees: Boolean, grad: Boolean, ans: BigDecimal?): BigDecimal {
        val body = bodies[name]?.takeIf { it.isNotBlank() } ?: throw CalcException("$name is not defined")
        if (++depth > 30) { depth = 0; throw CalcException("Function calls go too deep") }
        try {
            return Evaluator.evaluate(body, degrees, ans, grad, mapOf("X" to x))
        } finally {
            if (depth > 0) depth--
        }
    }
}
