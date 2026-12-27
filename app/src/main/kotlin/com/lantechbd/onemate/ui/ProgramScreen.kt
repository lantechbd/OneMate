package com.lantechbd.onemate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.engine.Program
import java.math.BigDecimal

private val programExamples: List<Pair<String, String>>
    get() = listOf(
        t("Sum 1..10", "যোগফল ১..১০") to "S=0\nFor I=1 To 10\nS=S+I\nNext\nDisp S",
        t("Factorial", "ফ্যাক্টোরিয়াল") to "N=6\nF=1\nFor I=2 To N\nF=F*I\nNext\nDisp F",
        t("Input & list", "ইনপুট ও তালিকা") to "Def F(X)=X*X+1\nInput N\nFor I=1 To N\nL[I]=F(I)\nDisp L[I]\nNext",
        "Goto" to "A=1\nLbl TOP\nDisp A\nA=A+1\nIf A<4 Then\nGoto TOP\nEnd",
        t("Procedure", "প্রসিডিউর") to "Proc SHOW\nDisp S\nEndProc\nDef F(X,Y)=X*Y+1\nS=F(3,4)\nCall SHOW",
        "Fibonacci" to "A=0\nB=1\nFor I=1 To 12\nDisp A\nT=A+B\nA=B\nB=T\nNext",
        t("Even / odd", "জোড় / বিজোড়") to "N=17\nIf N mod 2=0 Then\nDisp \"even\"\nElse\nDisp \"odd\"\nEnd",
        t("Collatz", "কলাটজ") to "N=27\nK=0\nWhile N>1\nIf N mod 2=0 Then\nN=N/2\nElse\nN=3*N+1\nEnd\nK=K+1\nEnd\nDisp K",
    )

/** Programs saved with the Save key; they live as long as the app runs and are also kept in the preferences file. */
internal object ProgramStore {
    val slots = androidx.compose.runtime.mutableStateListOf("", "", "")
    private var loaded = false

    fun load(context: android.content.Context) {
        if (loaded) return
        loaded = true
        val sp = context.getSharedPreferences("onemate_programs", android.content.Context.MODE_PRIVATE)
        for (i in 0 until 3) slots[i] = sp.getString("slot$i", "") ?: ""
    }

    fun save(context: android.content.Context, i: Int, text: String) {
        slots[i] = text
        context.getSharedPreferences("onemate_programs", android.content.Context.MODE_PRIVATE).edit().putString("slot$i", text).apply()
    }
}

/** The Program tool: type a short program, run it, read what it prints. */
@Composable
internal fun ProgramScreen(angle: Int, ans: BigDecimal?, onBack: () -> Unit) {
    val ambText = GColors.AmberText
    var source by remember { mutableStateOf(programExamples[0].second) }
    var result by remember { mutableStateOf<Program.Run?>(null) }
    var inputs by remember { mutableStateOf("") }
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { ProgramStore.load(context) }
    // What the program printed is also kept in the history
    result?.let { run ->
        RecordHistory(t("Program", "প্রোগ্রাম"), "", source.lines().firstOrNull { it.isNotBlank() }.orEmpty().take(60), (run.error ?: run.output.joinToString(", ")))
    }

    Column(
        modifier = Modifier.fillMaxSize().background(GColors.Background)
            .pointerInput(Unit) { /* the tool covers the calculator: touches stop here */ }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // v0.1.438 (sample BASEN-PROGRAM): light look = header menu, white boxes, slots and saves in two even rows, solid blue Run
        val lightLook = WhiteLook.on
        val box = RoundedCornerShape(14.dp)
        val boxMod = if (lightLook) Modifier.whiteSoft(box) else Modifier
        val boxBg = if (lightLook) Color.White else GColors.SurfaceHigh
        ToolHeader(t("Program", "প্রোগ্রাম"), onBack, toolHelp("program"), onPages = if (lightLook) ({ PageChooser.show() }) else null, menu = lightLook)
        ToolChips(programExamples.map { it.first }, -1) { source = programExamples[it].second; result = null }
        if (lightLook) {
            val chip = RoundedCornerShape(12.dp)
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                for (i in 0 until 3) {
                    val filled = ProgramStore.slots[i].isNotEmpty()
                    androidx.compose.foundation.layout.Row(
                        Modifier.weight(1f).height(38.dp).whiteSoft(chip).clip(chip).background(Color.White)
                            .clickable { if (filled) { source = ProgramStore.slots[i]; result = null } },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                    ) {
                        // A filled slot shows a play mark, an empty one a bookmark
                        SvgIcon(if (filled) listOf("M8 5l11 7-11 7z") else listOf("M7 4h10v16l-5-3-5 3z"), 15.dp, if (filled) WhiteLook.BlueDeep else Color(0xFF7A808A), 1.6f)
                        Box(Modifier.padding(start = 6.dp))
                        BasicText(t("Slot ", "স্লট ") + (i + 1), maxLines = 1, style = TextStyle(color = if (filled) GColors.TextPrimary else Color(0xFF33373E), fontSize = 13.5.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
                    }
                }
            }
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                for (i in 0 until 3) {
                    androidx.compose.foundation.layout.Row(
                        Modifier.weight(1f).height(38.dp).clip(chip).background(WhiteLook.EqSoft).clickable { ProgramStore.save(context, i, source) },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                    ) {
                        SvgIcon(listOf("M12 4v11", "M7 10l5 5 5-5", "M5 20h14"), 15.dp, WhiteLook.BlueDeep, 1.6f)
                        Box(Modifier.padding(start = 6.dp))
                        BasicText(t("Save ", "সেভ ") + (i + 1), maxLines = 1, style = TextStyle(color = WhiteLook.BlueDeep, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
                    }
                }
            }
        } else androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0 until 3) {
                val filled = ProgramStore.slots[i].isNotEmpty()
                BasicText(
                    (if (filled) "▶ " else "▫ ") + t("Slot ", "স্লট ") + (i + 1),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(GColors.SurfaceHigh)
                        .clickable { if (filled) { source = ProgramStore.slots[i]; result = null } }.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = TextStyle(color = if (filled) GColors.TextPrimary else GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily),
                )
            }
            for (i in 0 until 3) {
                BasicText(
                    t("Save ", "সেভ ") + (i + 1),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                        .clickable { ProgramStore.save(context, i, source) }.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = TextStyle(color = ambText, fontSize = 13.sp, fontFamily = InterFamily),
                )
            }
        }
        androidx.compose.foundation.text.BasicTextField(
            value = inputs, onValueChange = { inputs = it.take(200) }, singleLine = true,
            textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 15.sp, fontFamily = MonoFamily),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(GColors.Amber),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().then(boxMod).clip(if (lightLook) box else RoundedCornerShape(10.dp)).background(boxBg).padding(horizontal = 12.dp, vertical = if (lightLook) 12.dp else 8.dp)) {
                    if (inputs.isEmpty()) BasicText(t("Inputs for Input A, B…: 5, 7, 2", "Input এর মান: 5, 7, 2"), style = TextStyle(color = GColors.TextSecondary, fontSize = 14.sp, fontFamily = InterFamily))
                    inner()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        androidx.compose.foundation.text.BasicTextField(
            value = source, onValueChange = { source = it.take(2000) },
            textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 16.sp, fontFamily = MonoFamily),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(GColors.Amber),
            modifier = Modifier.fillMaxWidth().weight(1f).then(boxMod).clip(box).background(boxBg).padding(12.dp).verticalScroll(rememberScrollState()),
        )
        Box(
            Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (lightLook) WhiteLook.BlueDeep else AccentFill)
                .clickable { result = Program(angle == 0, angle == 2, ans, inputs.split(",", ";", " ").mapNotNull { parseToolNumber(it.trim()) }).run(source) },
            contentAlignment = Alignment.Center,
        ) {
            if (lightLook) androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                SvgIcon(listOf("M8 5l11 7-11 7z"), 17.dp, Color.White, 1.6f)
                Box(Modifier.padding(start = 8.dp))
                BasicText(t("Run", "চালান"), style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily))
            } else BasicText(t("Run", "চালান"), style = TextStyle(color = Color.Black, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = InterFamily))
        }
        Column(Modifier.fillMaxWidth().weight(1f).then(boxMod).clip(box).background(if (lightLook) Color.White else GColors.Surface).padding(12.dp).verticalScroll(rememberScrollState())) {
            val r = result
            if (r == null) {
                BasicText(t("The answers appear here. Variables are the letters A–Z except C, E, G, P, R.", "উত্তর এখানে আসবে। ভ্যারিয়েবল হলো A–Z অক্ষর, তবে C, E, G, P, R বাদে।"), style = TextStyle(color = GColors.TextSecondary, fontSize = 13.sp, fontFamily = InterFamily))
            } else {
                for (line in r.output) BasicText(line, style = TextStyle(color = GColors.TextPrimary, fontSize = 18.sp, fontFamily = MonoFamily))
                if (r.error != null) BasicText(r.error, modifier = Modifier.padding(top = 6.dp), style = TextStyle(color = if (lightLook) Color(0xFFD93025) else ambText, fontSize = 14.sp, fontFamily = InterFamily))
            }
        }
    }
}
