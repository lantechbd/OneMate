package com.lantechbd.onemate.calc

import com.lantechbd.onemate.engine.CxValue
import com.lantechbd.onemate.engine.DisplayFmt
import java.math.BigDecimal

/** One step of the CHECK tooltip, for example "+ 45" with running total "250". */
data class CheckEntry(val label: String, val total: String)

/** CHECK panel state: every step of the expression, oldest first (the last entry is the newest). */
data class CheckState(val entries: List<CheckEntry>)

/** A finished calculation shown above the current one, for example "125 + 80" = "205". */
data class HistoryLine(val id: Long, val expression: String, val result: String)

/** Complete UI state of the calculator. */
data class CalcState(
    /** Raw expression using display symbols (+ − × ÷ ( ) %), without spaces. */
    val expression: String = "",
    /** Caret position inside [expression] (0..length). */
    val cursor: Int = 0,
    /** Finished calculations of this session, oldest first. */
    val lines: List<HistoryLine> = emptyList(),
    val nextLineId: Long = 1L,
    /** Formatted live result (or "Error"). */
    val result: String = "0",
    val resultValue: BigDecimal? = null,
    /** True right after "=": the expression holds the previous result as the start of a new calculation. */
    val seeded: Boolean = false,
    val memory: BigDecimal? = null,
    val check: CheckState? = null,
    /** Scientific mode: angle unit, 0 = degrees, 1 = radians, 2 = gradians. */
    val angle: Int = 0,
    /** Scientific mode: results use E notation earlier (very large and very small values). */
    val sci: Boolean = false,
    /** The last finished result (the "Ans" key). */
    val ans: BigDecimal? = null,
    /** Simple fraction of the live result (for example "13/2" or "π/6"), or null. */
    val fraction: String? = null,
    /** S⇔D: the fraction is shown big and the decimal small. */
    val fractionBig: Boolean = false,
    /** Mixed fractions (6 1/2) instead of improper ones (13/2) in the fraction line. */
    val mixed: Boolean = false,
    /** Results are written in engineering notation (exponent a multiple of three). */
    val eng: Boolean = false,
    /** Values of the memory variables of the STO key. */
    val vars: Map<String, BigDecimal> = emptyMap(),
    /** STO was pressed: the next variable key stores the current value instead of typing the variable. */
    val storeArmed: Boolean = false,
    /** The result before the last one (the "PreAns" key). */
    val preAns: BigDecimal? = null,
    /** How results are written: Norm, Fix or Sci, and SI prefix letters. */
    val fmt: DisplayFmt = DisplayFmt.DEFAULT,
    /** Show repeating decimals (1/6 = 0.1666…) with an overline under the result. */
    val recur: Boolean = false,
    /** The repeating-decimal form of the live result: the part before the repeating digits, and the repeating digits. */
    val recurring: Pair<String, String>? = null,
    /** The live result when it is a complex number a + bi (then [resultValue] is null). */
    val complex: CxValue? = null,
    /** The live result of "a ÷R b" written as quotient and remainder (for example "3 R 2"). */
    val divRemText: String? = null,
) {
    /** True when angles are measured in degrees. */
    val degrees: Boolean get() = angle == 0

    /** True when the expression has operators, brackets, functions or constants, so a separate expression line is useful. */
    val showExpression: Boolean
        get() = expression.drop(1).any { it in "+−×÷()%^!²³¹°′″⁄" } || expression.startsWith("(") ||
            expression.any { it.isLetter() && it != 'E' }

    /** Text for the big line. */
    val bigText: String
        get() = when {
            expression.isEmpty() -> "0"
            showExpression -> if (fractionBig && fraction != null) fraction else result
            else -> expression
        }
}

/** All user actions the keypad and the display can send. */
sealed interface CalcAction {
    data class Digit(val digit: Char) : CalcAction
    /** Text pasted from the clipboard: typed in key by key at the caret. */
    data class Paste(val text: String) : CalcAction
    data object Dot : CalcAction
    data class Operator(val symbol: Char) : CalcAction
    data object OpenBracket : CalcAction
    data object CloseBracket : CalcAction
    data object Percent : CalcAction
    data object ToggleSign : CalcAction
    data object AllClear : CalcAction
    data object ClearEntry : CalcAction
    data object Backspace : CalcAction
    data object Equals : CalcAction
    data object MemoryClear : CalcAction
    data object MemoryRecall : CalcAction
    data object MemoryAdd : CalcAction
    data object MemorySubtract : CalcAction
    data object CheckTap : CalcAction
    /** Removes one finished line from the calculator screen (it stays in the History page). */
    data class RemoveLine(val id: Long) : CalcAction
    data object CheckClose : CalcAction
    /** Tap on the expression: moves the caret. */
    data class SetCursor(val position: Int) : CalcAction
    /** Loads an older expression (for example from the history screen) for editing. */
    data class LoadExpression(val text: String) : CalcAction
    /** Scientific mode: inserts a function such as "sin" (written as "sin(") at the caret. */
    data class Func(val name: String) : CalcAction
    /** Scientific mode: inserts a constant, Ans or a number text (with a multiplication sign when needed). */
    data class Const(val name: String) : CalcAction
    /** Scientific mode: records a tool answer in the history lines without touching the running expression. */
    data class LogLine(val tool: String, val result: String) : CalcAction
    /** Scientific mode: inserts a binary operator ("^" or a word such as "mod", "P", "C"). */
    data class Binary(val token: String) : CalcAction
    /** Scientific mode: puts a postfix sign ("!", "²", "³", "⁻¹") after the value at the caret. */
    data class Postfix(val token: String) : CalcAction
    /** Scientific mode: the E key (times ten to the power). */
    data object Exp : CalcAction
    /** Scientific mode: a random number between 0 and 1 (six decimals). */
    data object Rand : CalcAction
    /** Several actions one after the other. */
    data class Seq(val actions: List<CalcAction>) : CalcAction
    /** Scientific mode: degrees (true) or radians (false). */
    data class SetDegrees(val degrees: Boolean) : CalcAction
    /** Scientific mode: angle unit, 0 = degrees, 1 = radians, 2 = gradians. */
    data class SetAngle(val unit: Int) : CalcAction
    /** Scientific mode: a variable key (A B D F X Y): types the variable, or stores the value after STO. */
    data class Variable(val name: String) : CalcAction
    /** Scientific mode: the STO key (arms or disarms the next variable key). */
    data object StoreArm : CalcAction
    /** Scientific mode: sets all variables back to zero. */
    data object ClearVars : CalcAction
    /** Scientific mode: engineering notation on or off. */
    data object ToggleEng : CalcAction
    /** Scientific mode: mixed or improper fractions in the fraction line. */
    data object ToggleMixed : CalcAction
    /** Scientific mode switched on or off (changes only how big and small results are written). */
    data class SetSci(val on: Boolean) : CalcAction
    /** S⇔D: swaps the big result between decimal and fraction. */
    data object ToggleFraction : CalcAction
    /** Adds the value of an older expression (from the history screen) to what is being typed, with a plus sign when needed. */
    data class AddValue(val text: String) : CalcAction
    /** Scientific mode: an SI prefix letter (k M G T m µ n p f) after the number at the caret. */
    data class Si(val prefix: Char) : CalcAction
    /** Scientific mode: results in Norm (automatic) style. */
    data object SetNorm : CalcAction
    /** Scientific mode: Fix style; each press shows one more decimal place (0 to 9). */
    data object CycleFix : CalcAction
    /** Scientific mode: Sci style; each press shows one more significant digit (1 to 10). */
    data object CycleSci : CalcAction
    /** Scientific mode: results written with SI prefix letters (12.5k) on or off. */
    data object ToggleSi : CalcAction
    /** Scientific mode: repeating decimals shown with an overline, on or off. */
    data object ToggleRecur : CalcAction
    /** Stores values in the memory variables (the answer of CALC and SOLVE). */
    data class SetVars(val values: Map<String, BigDecimal>) : CalcAction
    /** One step back and one step forward through the changes of the calculation (handled by [EditHistory]). */
    data object Undo : CalcAction
    data object Redo : CalcAction
}
