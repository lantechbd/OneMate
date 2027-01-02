package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.CalcException
import com.lantechbd.onemate.engine.EqRow
import com.lantechbd.onemate.engine.Evaluator
import com.lantechbd.onemate.engine.ToolFmt
import com.lantechbd.onemate.engine.UserFunctions
import java.math.BigDecimal

/** The saved formulas of ƒ1 to ƒ7 live in the preferences file and in [UserFunctions.bodies]. */
internal object FunctionStore {
    private var loaded = false

    fun load(context: android.content.Context) {
        if (loaded) return
        loaded = true
        val sp = context.getSharedPreferences("onemate_functions", android.content.Context.MODE_PRIVATE)
        for (name in UserFunctions.NAMES) sp.getString(name, null)?.let { UserFunctions.bodies[name] = it }
    }

    fun save(context: android.content.Context, name: String, shown: String, closed: String) {
        UserFunctions.bodies[name] = closed
        context.getSharedPreferences("onemate_functions", android.content.Context.MODE_PRIVATE).edit().putString(name, closed).putString("$name.shown", shown).apply()
    }

    fun shownText(context: android.content.Context, name: String): String =
        context.getSharedPreferences("onemate_functions", android.content.Context.MODE_PRIVATE).getString("$name.shown", null) ?: UserFunctions.bodies[name].orEmpty()
}

/** Own functions: type a formula of X, press "=" to save it as ƒ1…ƒ7, then use ƒ1(3) anywhere in the calculator. */
@Composable
internal fun FunctionsScreen(angle: Int, ans: BigDecimal?, memory: Map<String, BigDecimal>, onBack: () -> Unit) {
    val ambText = GColors.AmberText
    val context = LocalContext.current
    var slot by remember { mutableStateOf(0) }
    var active by remember { mutableStateOf(0) }
    // Box 0 is the formula, box 1 the X value used for the test line
    val texts = remember { mutableStateListOf(FunctionStore.shownText(context, UserFunctions.NAMES[0]), "2") }
    var saved by remember { mutableStateOf("") }

    val pad = rememberPadSwitch()
    fun select(i: Int) {
        slot = i; active = 0; saved = ""
        texts[0] = FunctionStore.shownText(context, UserFunctions.NAMES[i])
    }

    val name = UserFunctions.NAMES[slot]
    // v0.1.454: until a formula is typed a sample and its answer stand there, faint
    val demoOn = texts[0].isEmpty()
    val test: EqRow? = remember(texts[0] + "|" + texts[1] + "|" + slot) {
        try {
            val x = Evaluator.evaluate(ExprEdit.closed(texts[1].ifEmpty { "2" }), angle == 0, ans, angle == 2, memory)
            val body = ExprEdit.closed(texts[0].ifEmpty { "X²+2×X+1" })
            if (body.isBlank()) null
            else ToolFmt.row("$name(" + ToolFmt.text(x) + ")", Evaluator.evaluate(body, angle == 0, ans, angle == 2, mapOf("X" to x)))
        } catch (e: CalcException) {
            ToolFmt.note("", e.message ?: "Math error")
        } catch (e: ArithmeticException) {
            ToolFmt.note("", t("Math error", "গণনার ভুল"))
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolHeader(t("My functions", "আমার ফাংশন"), onBack, toolHelp("funcs"), onPages = if (WhiteLook.on) ({ PageChooser.show() }) else null, menu = WhiteLook.on)
        ToolChips(UserFunctions.NAMES, slot) { select(it) }
        Column(Modifier.weight(1f).fillMaxWidth().pageScroll(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ExprBox("$name(X) =", texts[0], "X²+2×X+1", pad.open && active == 0, Modifier.fillMaxWidth().keypadTouch(), demo = true) { active = 0; pad.open = true }
            ExprBox("X =", texts[1], "2", pad.open && active == 1, Modifier.fillMaxWidth().keypadTouch()) { active = 1; pad.open = true }
            if (demoOn) DemoLine(t("The faint formula is a sample. Type your own.", "আবছা সূত্রটি নমুনা। নিজের সূত্র লিখুন।"))
            if (test != null) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp).faint(demoOn)) { ToolResultLine(test, { }, big = true) }
            }
            if (saved.isNotEmpty()) BasicText(saved, style = TextStyle(color = ambText, fontSize = 15.sp, fontFamily = InterFamily))
            BasicText(
                t("Press = to save. Then type $name( on the Variables page of the keypad.", "= চাপলে সেভ হবে। তারপর কীপ্যাডের Variables পাতায় $name( চাপুন।"),
                style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
            )
        }
        PadDock(pad) { ExprPad(
            onKey = { k -> texts[active] = ExprEdit.key(texts[active], k) },
            onBack = { texts[active] = ExprEdit.back(texts[active]) },
            onClear = { texts[active] = "" },
            onClearAll = { for (i in texts.indices) texts[i] = "" },
            onDone = {
                FunctionStore.save(context, name, texts[0], ExprEdit.closed(texts[0]))
                pad.open = false
                saved = t("Saved as $name", "$name হিসেবে সেভ হলো")
            },
            doneLabel = "=",
            allowEquals = false,
        ) }
    }
}
