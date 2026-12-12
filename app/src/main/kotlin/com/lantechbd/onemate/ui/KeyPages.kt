package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.calc.CalcAction
import com.lantechbd.onemate.calc.CalcState
import com.lantechbd.onemate.engine.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

// v0.1.226: the twelve small Basic keys are four sideways pages (Basic, Convert, Currency, Area & Volume).
// The pages go round: after the last comes the first, and from the first a move the other way shows the last.
// The page marks are drawn by the calculator screen, the same dots as the Scientific pages.

/** Where the twelve small keys are and which page they show, read by the calculator screen to draw the page marks. */
internal object BasicPagesUi {
    const val COUNT = 4
    var page by mutableStateOf(0)
    var bounds by mutableStateOf<Rect?>(null)
}

/** One conversion key: shows [from] on top and "-> [to]" below; [fn] turns a value in [from] into [to]. */
internal class ConvKey(val from: String, val to: String, val fn: (Double) -> Double)

private fun mul(f: Double): (Double) -> Double = { it * f }
private fun dv(f: Double): (Double) -> Double = { it / f }

/** Page 2: length, mass and temperature (the factors are exact definitions). */
internal val CONVERT_PAGE = listOf(
    ConvKey("in", "mm", mul(25.4)), ConvKey("mm", "in", dv(25.4)), ConvKey("ft", "m", mul(0.3048)), ConvKey("m", "ft", dv(0.3048)),
    ConvKey("cm", "in", dv(2.54)), ConvKey("in", "cm", mul(2.54)), ConvKey("km", "mi", dv(1.609344)), ConvKey("mi", "km", mul(1.609344)),
    ConvKey("kg", "lb", dv(0.45359237)), ConvKey("lb", "kg", mul(0.45359237)),
    ConvKey("°C", "°F") { it * 9.0 / 5.0 + 32.0 }, ConvKey("°F", "°C") { (it - 32.0) * 5.0 / 9.0 },
)

/** Page 4: area and volume. */
internal val AREA_PAGE = listOf(
    ConvKey("ft²", "m²", mul(0.09290304)), ConvKey("m²", "ft²", dv(0.09290304)),
    ConvKey("acre", "ha", mul(0.40468564224)), ConvKey("ha", "acre", dv(0.40468564224)),
    ConvKey("in²", "cm²", mul(6.4516)), ConvKey("cm²", "in²", dv(6.4516)),
    ConvKey("L", "gal", dv(3.785411784)), ConvKey("gal", "L", mul(3.785411784)),
    ConvKey("m³", "ft³", dv(0.028316846592)), ConvKey("ft³", "m³", mul(0.028316846592)),
    ConvKey("yd²", "m²", mul(0.83612736)), ConvKey("m²", "yd²", dv(0.83612736)),
)

/** Page 3: the currencies of the keys; the money is turned into or from taka (BDT). */
private val MONEY_CODES = listOf("USD", "EUR", "GBP", "SAR", "AED", "INR", "MYR", "SGD", "JPY", "CNY", "KWD")

/** A key face of a page: [top] big, [bottom] small in amber (may be empty), [onClick] when pressed. */
private class PageKey(val top: String, val bottom: String, val amberTop: Boolean = false, val onClick: () -> Unit)

/** A plain decimal text of [x] with ten significant digits, the minus sign as the calculator writes it; empty when [x] is not a number. */
private fun plainText(x: Double): String {
    if (x.isNaN() || x.isInfinite()) return ""
    val s = BigDecimal(x).round(MathContext(10)).stripTrailingZeros().toPlainString()
    return s.replace('-', '−')
}

/** Money text: two decimals (more for tiny amounts), without trailing zeros. */
private fun moneyText(x: Double): String {
    if (x.isNaN() || x.isInfinite()) return ""
    val scale = if (x != 0.0 && Math.abs(x) < 0.01) 6 else if (Math.abs(x) < 1.0) 4 else 2
    return BigDecimal(x).setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('-', '−')
}

/** Puts the result of a conversion in the calculator and writes one line in the history above it. */
private fun showConversion(tool: String, from: String, to: String, inText: String, outText: String, onAction: (CalcAction) -> Unit) {
    if (outText.isEmpty()) return
    onAction(CalcAction.Seq(listOf(CalcAction.LogLine(tool, "$inText $from = $outText $to"), CalcAction.LoadExpression(outText))))
}

private fun convertUnit(state: CalcState?, key: ConvKey, onAction: (CalcAction) -> Unit) {
    val v = state?.resultValue?.toDouble() ?: return
    showConversion("convert", key.from, key.to, plainText(v), plainText(key.fn(v)), onAction)
}

private fun convertMoney(context: android.content.Context, state: CalcState?, from: String, to: String, onAction: (CalcAction) -> Unit) {
    val v = state?.resultValue?.toDouble() ?: return
    val rates = readCache(context)
    if (rates == null) {
        android.widget.Toast.makeText(context, t("Open the Currency tool once to load the rates", "রেট আনতে একবার মুদ্রা টুল খুলুন"), android.widget.Toast.LENGTH_LONG).show()
        return
    }
    val out = Currency.convert(rates, v, from, to) ?: return
    showConversion("currency", from, to, moneyText(v), moneyText(out), onAction)
}

/** The twelve small keys with their pages. */
@Composable
internal fun FnGrid(faces: FaceSize, onAction: (CalcAction) -> Unit, onMemory: () -> Unit, tools: KeyTools, state: CalcState?) {
    val n = BasicPagesUi.COUNT
    val context = LocalContext.current
    // The pager has a huge page count and starts in the middle, so it can be turned either way without an end
    val start = remember { (Int.MAX_VALUE / 2).let { it - it % n } }
    val pager = rememberPagerState(initialPage = start, pageCount = { Int.MAX_VALUE })
    var toTaka by remember { mutableStateOf(true) }
    SideEffect { BasicPagesUi.page = pager.currentPage % n }
    DisposableEffect(Unit) { onDispose { BasicPagesUi.bounds = null } }
    Box(
        Modifier.fillMaxWidth().onGloballyPositioned {
            BasicPagesUi.bounds = it.boundsInRoot()
        },
    ) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), pageSpacing = 8.dp) { p ->
            when (p % n) {
                0 -> FnBasicPage(faces, onAction, onMemory, tools)
                1 -> KeyPageGrid(CONVERT_PAGE.map { k -> PageKey(k.from, "→ " + k.to) { convertUnit(state, k, onAction) } })
                2 -> KeyPageGrid(
                    MONEY_CODES.map { code ->
                        if (toTaka) PageKey(code, "→ BDT") { convertMoney(context, state, code, "BDT", onAction) }
                        else PageKey("BDT", "→ $code") { convertMoney(context, state, "BDT", code, onAction) }
                    } + PageKey("⇄", if (toTaka) "to BDT" else "from BDT", amberTop = true) { toTaka = !toTaka },
                )
                else -> KeyPageGrid(AREA_PAGE.map { k -> PageKey(k.from, "→ " + k.to) { convertUnit(state, k, onAction) } })
            }
        }
    }
}

/** Three rows of four pill keys, as high as the Basic page (54 dp keys, 9 dp between rows). */
@Composable
private fun KeyPageGrid(keys: List<PageKey>) {
    val view = LocalView.current
    val pill = RoundedCornerShape(50)
    val fill = KeyStyles.pillFill(KeyStyles.basic)
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        for (r in 0 until 3) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 0 until 4) {
                    val key = keys.getOrNull(r * 4 + c)
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    Box(
                        Modifier.weight(1f).height(54.dp).clip(pill)
                            .background(if (pressed) GColors.SurfaceHigh else fill)
                            .clickable(interactionSource = interaction, indication = null) { if (key != null) { keyTap(view); key.onClick() } },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key != null) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicText(key.top, style = TextStyle(color = if (key.amberTop) GColors.Amber else GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold))
                            if (key.bottom.isNotEmpty()) BasicText(key.bottom, style = TextStyle(color = GColors.AmberText, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}
