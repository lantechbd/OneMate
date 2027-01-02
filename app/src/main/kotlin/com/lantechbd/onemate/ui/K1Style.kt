package com.lantechbd.onemate.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------------------------
// Keyboard 1: the new keyboard designs (R1-R4, S1-S6, A1-A4, B1-B4), each for the Basic and the Scientific keyboard.
// Every colour below was copied from the approved sample page. Keyboard 2 is the set of earlier keyboard styles (KeyStyles.all).
// Only one of the two keyboards is active at a time; Keyboard 1 shows in the light theme (the dark theme keeps Keyboard 2).
// ---------------------------------------------------------------------------------------------

/** A ring drawn outside the display box (a CSS spread shadow). */
class K1Ring(val dp: Float, val color: Color)

/**
 * The face of one key. [top] to [bottom] is the fill (a straight vertical gradient, or a radial one when [radial] is 1 = light from the upper left,
 * 2 = a dish lit from the lower edge); [mid] is an optional middle stop at 60 percent. [bar] is the hard lower edge of [barDp] dp,
 * [soft] a soft drop shadow, [hi] a thin white line on the upper edge, [border] an outline.
 */
class K1Face(
    val top: Color, val bottom: Color, val ink: Color,
    val mid: Color? = null, val bar: Color? = null, val barDp: Float = 0f,
    val radial: Int = 0, val border: Color? = null, val borderDp: Float = 0f,
    val soft: Boolean = false, val hi: Boolean = false,
)

/** One complete Keyboard 1 design. */
class K1Design(
    val code: String, val en: String, val bn: String,
    val circle: Boolean, val keyR: Int, val fnCircle: Boolean, val fnR: Int,
    val bg1: Color, val bg2: Color, val brushed: Boolean,
    val lcd1: Color, val lcd2: Color, val lcdR: Int, val rings: List<K1Ring>, val lcdHi: Boolean, val lcdInset: Float,
    val lcdInk: Color, val lcdDim: Color, val accent: Color,
    val key: K1Face, val op: K1Face, val eq: K1Face, val fn: K1Face, val ac: K1Face,
)

internal object K1 {
    /** The design that is on until the user picks another: A1 (Solar silver). */
    const val DEFAULT = "A1"

    val all: List<K1Design> = listOf(
    K1Design(
        code = "R1", en = "Classic round", bn = "ক্লাসিক রাউন্ড",
        circle = true, keyR = 0, fnCircle = true, fnR = 0,
        bg1 = Color(0xFFF3F1EB), bg2 = Color(0xFFE3E0D6), brushed = false,
        lcd1 = Color(0xFFD6DCC9), lcd2 = Color(0xFFCAD1BB), lcdR = 14, rings = listOf(K1Ring(4f, Color(0xFFD2CFC5)), K1Ring(5f, Color(0xFFBDBAB0))), lcdHi = true, lcdInset = 0.2f,
        lcdInk = Color(0xFF2A3025), lcdDim = Color(0xFF6F7766), accent = Color(0xFFD97706),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFDCD9CF), Color(0xFF26282C), mid = Color(0xFFECEAE3), bar = Color(0xFFBDB9AE), barDp = 5f, radial = 1, soft = true, hi = true),
        op = K1Face(Color(0xFFFFCB72), Color(0xFFD97A06), Color(0xFFFFFFFF), mid = Color(0xFFF29A1E), bar = Color(0xFFA55A00), barDp = 5f, radial = 1, soft = true),
        eq = K1Face(Color(0xFFFFB24A), Color(0xFFC25E00), Color(0xFFFFFFFF), mid = Color(0xFFE8780C), bar = Color(0xFF8F4400), barDp = 5f, radial = 1, soft = true),
        fn = K1Face(Color(0xFF9A9DA3), Color(0xFF6A6D73), Color(0xFFFFFFFF), bar = Color(0xFF45474C), barDp = 4f, radial = 1, soft = true),
        ac = K1Face(Color(0xFFF0705F), Color(0xFFC4372B), Color(0xFFFFFFFF), bar = Color(0xFF45474C), barDp = 4f, radial = 1, soft = true),
    ),
    K1Design(
        code = "R2", en = "Solar classic", bn = "সোলার ক্লাসিক",
        circle = false, keyR = 10, fnCircle = false, fnR = 8,
        bg1 = Color(0xFFF0F2F5), bg2 = Color(0xFFD8DCE3), brushed = false,
        lcd1 = Color(0xFFCAD2BC), lcd2 = Color(0xFFBFC8B0), lcdR = 6, rings = listOf(K1Ring(3f, Color(0xFF8E959E)), K1Ring(4f, Color(0xFF6F7782))), lcdHi = true, lcdInset = 0.25f,
        lcdInk = Color(0xFF1E2419), lcdDim = Color(0xFF59614F), accent = Color(0xFFE07A00),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFE4E8ED), Color(0xFF20242B), bar = Color(0xFFA5ACB6), barDp = 4f, soft = true, hi = true),
        op = K1Face(Color(0xFFEEF0F3), Color(0xFFCDD2DA), Color(0xFF2B3038), bar = Color(0xFF959CA7), barDp = 4f, soft = true, hi = true),
        eq = K1Face(Color(0xFFFFA93C), Color(0xFFE07A00), Color(0xFFFFFFFF), bar = Color(0xFFA85A00), barDp = 4f, soft = true),
        fn = K1Face(Color(0xFF8B95A2), Color(0xFF667180), Color(0xFFFFFFFF), bar = Color(0xFF424B57), barDp = 3f, soft = true),
        ac = K1Face(Color(0xFFEE6A5A), Color(0xFFC4372B), Color(0xFFFFFFFF), bar = Color(0xFF424B57), barDp = 3f, soft = true),
    ),
    K1Design(
        code = "R3", en = "Matte ivory", bn = "ম্যাট আইভরি",
        circle = false, keyR = 22, fnCircle = false, fnR = 14,
        bg1 = Color(0xFFEFEBE2), bg2 = Color(0xFFEFEBE2), brushed = false,
        lcd1 = Color(0xFFF9F8F2), lcd2 = Color(0xFFF9F8F2), lcdR = 20, rings = listOf(K1Ring(1f, Color(0xFFDDD8C9))), lcdHi = false, lcdInset = 0.12f,
        lcdInk = Color(0xFF25241F), lcdDim = Color(0xFFA19C8F), accent = Color(0xFFD9780A),
        key = K1Face(Color(0xFFFBFAF5), Color(0xFFFBFAF5), Color(0xFF2B2A27), bar = Color(0xFFD5D0C1), barDp = 6f, soft = true),
        op = K1Face(Color(0xFFF4B862), Color(0xFFF4B862), Color(0xFF573500), bar = Color(0xFFD39440), barDp = 6f, soft = true),
        eq = K1Face(Color(0xFFE8780C), Color(0xFFE8780C), Color(0xFFFFFFFF), bar = Color(0xFFB25A00), barDp = 6f, soft = true),
        fn = K1Face(Color(0xFFE1DCCE), Color(0xFFE1DCCE), Color(0xFF5B574C), bar = Color(0xFFC9C3B3), barDp = 4f),
        ac = K1Face(Color(0xFFE9887A), Color(0xFFE9887A), Color(0xFFFFFFFF), bar = Color(0xFFC9C3B3), barDp = 4f),
    ),
    K1Design(
        code = "R4", en = "Retro pastel", bn = "রেট্রো প্যাস্টেল",
        circle = false, keyR = 20, fnCircle = false, fnR = 14,
        bg1 = Color(0xFFF8EEE4), bg2 = Color(0xFFF1E2D3), brushed = false,
        lcd1 = Color(0xFFDCE8CE), lcd2 = Color(0xFFD1DFC1), lcdR = 18, rings = listOf(K1Ring(5f, Color(0xFFFFFDF8)), K1Ring(6f, Color(0xFFE3D2BF))), lcdHi = false, lcdInset = 0.2f,
        lcdInk = Color(0xFF2D3A25), lcdDim = Color(0xFF76856A), accent = Color(0xFFE0701E),
        key = K1Face(Color(0xFFFFFDF6), Color(0xFFFFFDF6), Color(0xFF3B2F28), bar = Color(0xFFE3D4BF), barDp = 6f, soft = true),
        op = K1Face(Color(0xFFFFC9A8), Color(0xFFFFC9A8), Color(0xFF8A3B10), bar = Color(0xFFE0A27C), barDp = 6f, soft = true),
        eq = K1Face(Color(0xFFFF8A5B), Color(0xFFFF8A5B), Color(0xFFFFFFFF), bar = Color(0xFFD2643A), barDp = 6f, soft = true),
        fn = K1Face(Color(0xFFCFEBDD), Color(0xFFCFEBDD), Color(0xFF2F6B52), bar = Color(0xFFA9CDBB), barDp = 4f),
        ac = K1Face(Color(0xFFF59A9A), Color(0xFFF59A9A), Color(0xFFFFFFFF), bar = Color(0xFFA9CDBB), barDp = 4f),
    ),
    K1Design(
        code = "S1", en = "Minimal rubber", bn = "মিনিমাল রাবার",
        circle = true, keyR = 0, fnCircle = true, fnR = 0,
        bg1 = Color(0xFFF3F2EF), bg2 = Color(0xFFF3F2EF), brushed = false,
        lcd1 = Color(0xFFE1E5D9), lcd2 = Color(0xFFE1E5D9), lcdR = 16, rings = listOf(K1Ring(1f, Color(0xFFD3D6CB))), lcdHi = false, lcdInset = 0.09f,
        lcdInk = Color(0xFF2A2E27), lcdDim = Color(0xFF7C8274), accent = Color(0xFFD97706),
        key = K1Face(Color(0xFFFBFBF9), Color(0xFFFBFBF9), Color(0xFF2A2A2A), bar = Color(0xFFDAD7CF), barDp = 3f, soft = true),
        op = K1Face(Color(0xFFFBFBF9), Color(0xFFFBFBF9), Color(0xFFD9780A), bar = Color(0xFFDAD7CF), barDp = 3f, soft = true),
        eq = K1Face(Color(0xFFF08A10), Color(0xFFF08A10), Color(0xFFFFFFFF), bar = Color(0xFFBF6A00), barDp = 3f, soft = true),
        fn = K1Face(Color(0x00F3F2EF), Color(0x00F3F2EF), Color(0xFF55544F), border = Color(0xFFD6D4CC), borderDp = 1.5f),
        ac = K1Face(Color(0x00F3F2EF), Color(0x00F3F2EF), Color(0xFFE5483D), border = Color(0xFFD6D4CC), borderDp = 1.5f),
    ),
    K1Design(
        code = "S2", en = "Concave dish", bn = "কনকেভ ডিশ",
        circle = true, keyR = 0, fnCircle = true, fnR = 0,
        bg1 = Color(0xFFEDEDEA), bg2 = Color(0xFFEDEDEA), brushed = false,
        lcd1 = Color(0xFFF7F7F2), lcd2 = Color(0xFFF7F7F2), lcdR = 22, rings = listOf(K1Ring(1f, Color(0xFFDAD9D2))), lcdHi = true, lcdInset = 0.08f,
        lcdInk = Color(0xFF25251F), lcdDim = Color(0xFFA4A49D), accent = Color(0xFFD97706),
        key = K1Face(Color(0xFFDCDCD6), Color(0xFFF8F8F5), Color(0xFF2A2A28), radial = 2, border = Color(0xFFDCDCD6), borderDp = 1f),
        op = K1Face(Color(0xFFF4DFB8), Color(0xFFFFF3DE), Color(0xFFC25E00), radial = 2, border = Color(0xFFE8D3AA), borderDp = 1f),
        eq = K1Face(Color(0xFFFFB24A), Color(0xFFE8780C), Color(0xFFFFFFFF), radial = 1, soft = true),
        fn = K1Face(Color(0xFFDEDED9), Color(0xFFF6F6F3), Color(0xFF4B4B46), radial = 2, border = Color(0xFFDCDCD6), borderDp = 1f),
        ac = K1Face(Color(0xFFDEDED9), Color(0xFFF6F6F3), Color(0xFFE5483D), radial = 2, border = Color(0xFFDCDCD6), borderDp = 1f),
    ),
    K1Design(
        code = "S3", en = "Flush plate", bn = "ফ্লাশ প্লেট",
        circle = false, keyR = 7, fnCircle = false, fnR = 7,
        bg1 = Color(0xFFF2F4F6), bg2 = Color(0xFFE2E5E9), brushed = false,
        lcd1 = Color(0xFFD3DAC8), lcd2 = Color(0xFFC9D1BC), lcdR = 8, rings = listOf(K1Ring(3f, Color(0xFFB9BFC6)), K1Ring(4f, Color(0xFF9EA5AD))), lcdHi = false, lcdInset = 0.2f,
        lcdInk = Color(0xFF1F261A), lcdDim = Color(0xFF5F6955), accent = Color(0xFFD97706),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFF1F2328)),
        op = K1Face(Color(0xFFFFE8C4), Color(0xFFFFE8C4), Color(0xFFB45F00)),
        eq = K1Face(Color(0xFFF29A1E), Color(0xFFF29A1E), Color(0xFFFFFFFF)),
        fn = K1Face(Color(0xFFE7EAEE), Color(0xFFE7EAEE), Color(0xFF454B54)),
        ac = K1Face(Color(0xFFFFDAD4), Color(0xFFFFDAD4), Color(0xFFD23A2C)),
    ),
    K1Design(
        code = "S4", en = "Square keycaps", bn = "চৌকো কিক্যাপ",
        circle = false, keyR = 14, fnCircle = false, fnR = 10,
        bg1 = Color(0xFFEFEDE6), bg2 = Color(0xFFEFEDE6), brushed = false,
        lcd1 = Color(0xFFF8F8F3), lcd2 = Color(0xFFF8F8F3), lcdR = 8, rings = listOf(K1Ring(2f, Color(0xFF2B2B2B)), K1Ring(5f, Color(0xFFEFEDE6)), K1Ring(6f, Color(0xFFCFCCBF))), lcdHi = false, lcdInset = 0f,
        lcdInk = Color(0xFF1E1E1E), lcdDim = Color(0xFF8A877B), accent = Color(0xFFD97706),
        key = K1Face(Color(0xFFFDFDFB), Color(0xFFFDFDFB), Color(0xFF1E1E1E), bar = Color(0xFFCFCBC0), barDp = 4f, border = Color(0xFFDAD7CE), borderDp = 1f),
        op = K1Face(Color(0xFFFFF7EA), Color(0xFFFFF7EA), Color(0xFFD9780A), bar = Color(0xFFCFCBC0), barDp = 4f, border = Color(0xFFDAD7CE), borderDp = 1f),
        eq = K1Face(Color(0xFFF08A10), Color(0xFFF08A10), Color(0xFFFFFFFF), bar = Color(0xFFA55A00), barDp = 4f, border = Color(0xFFC26E00), borderDp = 1f),
        fn = K1Face(Color(0xFFFDFDFB), Color(0xFFFDFDFB), Color(0xFF0E8479), bar = Color(0xFFCFCBC0), barDp = 3f, border = Color(0xFFDAD7CE), borderDp = 1f),
        ac = K1Face(Color(0xFFFDFDFB), Color(0xFFFDFDFB), Color(0xFFD23A2C), bar = Color(0xFFCFCBC0), barDp = 3f, border = Color(0xFFDAD7CE), borderDp = 1f),
    ),
    K1Design(
        code = "S5", en = "Sage pebble", bn = "সেজ পেবল",
        circle = false, keyR = 30, fnCircle = false, fnR = 18,
        bg1 = Color(0xFFE5EBE1), bg2 = Color(0xFFE5EBE1), brushed = false,
        lcd1 = Color(0xFFF6F9F0), lcd2 = Color(0xFFF6F9F0), lcdR = 26, rings = listOf(K1Ring(1f, Color(0xFFD2DBCC))), lcdHi = false, lcdInset = 0.1f,
        lcdInk = Color(0xFF26301F), lcdDim = Color(0xFF9CA895), accent = Color(0xFFD97706),
        key = K1Face(Color(0xFFFCFBF6), Color(0xFFFCFBF6), Color(0xFF26301F), border = Color(0xFFEEF0E6), borderDp = 1f, soft = true, hi = true),
        op = K1Face(Color(0xFFF7DA9C), Color(0xFFF7DA9C), Color(0xFF6B4700), border = Color(0xFFEBCB86), borderDp = 1f, soft = true),
        eq = K1Face(Color(0xFFEE7F0E), Color(0xFFEE7F0E), Color(0xFFFFFFFF), soft = true),
        fn = K1Face(Color(0xFFD4DDCF), Color(0xFFD4DDCF), Color(0xFF46583E)),
        ac = K1Face(Color(0xFFF3D3CC), Color(0xFFF3D3CC), Color(0xFFB8402F)),
    ),
    K1Design(
        code = "S6", en = "Brushed silver", bn = "ব্রাশড সিলভার",
        circle = false, keyR = 13, fnCircle = false, fnR = 11,
        bg1 = Color(0xFFEEF0F3), bg2 = Color(0xFFD2D6DC), brushed = true,
        lcd1 = Color(0xFFD9E0CF), lcd2 = Color(0xFFCED6C3), lcdR = 5, rings = listOf(K1Ring(3f, Color(0xFFAEB4BC)), K1Ring(4f, Color(0xFF8E959E))), lcdHi = true, lcdInset = 0.2f,
        lcdInk = Color(0xFF1C2217), lcdDim = Color(0xFF5A6350), accent = Color(0xFFD97706),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFE3E6EA), Color(0xFF21252B), bar = Color(0xFFA3AAB3), barDp = 3f, border = Color(0xFFB9BFC7), borderDp = 1f, soft = true, hi = true),
        op = K1Face(Color(0xFFFFF4DF), Color(0xFFFFDCA6), Color(0xFF8A4A00), bar = Color(0xFFA3AAB3), barDp = 3f, border = Color(0xFFB9BFC7), borderDp = 1f, soft = true, hi = true),
        eq = K1Face(Color(0xFFFFA93C), Color(0xFFE07A00), Color(0xFFFFFFFF), bar = Color(0xFFA85A00), barDp = 3f, border = Color(0xFFC26E00), borderDp = 1f, soft = true),
        fn = K1Face(Color(0xFFE1E4E9), Color(0xFFC8CDD4), Color(0xFF2E333B), bar = Color(0xFFA3AAB3), barDp = 2f, border = Color(0xFFB2B8C0), borderDp = 1f, hi = true),
        ac = K1Face(Color(0xFFE1E4E9), Color(0xFFC8CDD4), Color(0xFFC4372B), bar = Color(0xFFA3AAB3), barDp = 2f, border = Color(0xFFB2B8C0), borderDp = 1f, hi = true),
    ),
    K1Design(
        code = "A1", en = "Solar silver", bn = "সোলার সিলভার",
        circle = false, keyR = 10, fnCircle = false, fnR = 8,
        bg1 = Color(0xFFF0F2F5), bg2 = Color(0xFFD8DCE3), brushed = false,
        lcd1 = Color(0xFFCAD2BC), lcd2 = Color(0xFFBFC8B0), lcdR = 6, rings = listOf(K1Ring(3f, Color(0xFF8E959E)), K1Ring(4f, Color(0xFF6F7782))), lcdHi = true, lcdInset = 0.25f,
        lcdInk = Color(0xFF1E2419), lcdDim = Color(0xFF59614F), accent = Color(0xFFE07A00),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFE4E8ED), Color(0xFF20242B), bar = Color(0xFFA5ACB6), barDp = 4f, soft = true, hi = true),
        op = K1Face(Color(0xFFEEF0F3), Color(0xFFCDD2DA), Color(0xFF2B3038), bar = Color(0xFF959CA7), barDp = 4f, soft = true, hi = true),
        eq = K1Face(Color(0xFFFFA93C), Color(0xFFE07A00), Color(0xFFFFFFFF), bar = Color(0xFFA85A00), barDp = 4f, soft = true),
        fn = K1Face(Color(0xFF8B95A2), Color(0xFF667180), Color(0xFFFFFFFF), bar = Color(0xFF424B57), barDp = 3f, soft = true),
        ac = K1Face(Color(0xFFEE6A5A), Color(0xFFC4372B), Color(0xFFFFFFFF), bar = Color(0xFF8F2219), barDp = 3f, soft = true),
    ),
    K1Design(
        code = "A2", en = "Solar mint", bn = "সোলার মিন্ট",
        circle = false, keyR = 10, fnCircle = false, fnR = 8,
        bg1 = Color(0xFFEAF4F0), bg2 = Color(0xFFCFE2DC), brushed = false,
        lcd1 = Color(0xFFCFDCC4), lcd2 = Color(0xFFC2D1B6), lcdR = 6, rings = listOf(K1Ring(3f, Color(0xFF8FA8A0)), K1Ring(4f, Color(0xFF6C8A82))), lcdHi = true, lcdInset = 0.25f,
        lcdInk = Color(0xFF1E2419), lcdDim = Color(0xFF59614F), accent = Color(0xFFE5532D),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFDDEBE6), Color(0xFF20242B), bar = Color(0xFF9DB8B1), barDp = 4f, soft = true, hi = true),
        op = K1Face(Color(0xFFE6F2EE), Color(0xFFC3DDD5), Color(0xFF214A43), bar = Color(0xFF8DADA4), barDp = 4f, soft = true, hi = true),
        eq = K1Face(Color(0xFFFF8A65), Color(0xFFE5532D), Color(0xFFFFFFFF), bar = Color(0xFFA83A1B), barDp = 4f, soft = true),
        fn = K1Face(Color(0xFF6FA39B), Color(0xFF4C7F78), Color(0xFFFFFFFF), bar = Color(0xFF33605A), barDp = 3f, soft = true),
        ac = K1Face(Color(0xFFEE6A5A), Color(0xFFC4372B), Color(0xFFFFFFFF), bar = Color(0xFF8F2219), barDp = 3f, soft = true),
    ),
    K1Design(
        code = "A3", en = "Solar sky", bn = "সোলার স্কাই",
        circle = false, keyR = 10, fnCircle = false, fnR = 8,
        bg1 = Color(0xFFEBF1FA), bg2 = Color(0xFFD0DDF0), brushed = false,
        lcd1 = Color(0xFFCCD8D8), lcd2 = Color(0xFFBFCDCF), lcdR = 6, rings = listOf(K1Ring(3f, Color(0xFF8F9FB8)), K1Ring(4f, Color(0xFF6B7E9C))), lcdHi = true, lcdInset = 0.25f,
        lcdInk = Color(0xFF1E2419), lcdDim = Color(0xFF59614F), accent = Color(0xFFEE8A00),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFDEE7F4), Color(0xFF20242B), bar = Color(0xFFA3B3CB), barDp = 4f, soft = true, hi = true),
        op = K1Face(Color(0xFFE8EEF8), Color(0xFFC6D4EA), Color(0xFF26406B), bar = Color(0xFF92A5C3), barDp = 4f, soft = true, hi = true),
        eq = K1Face(Color(0xFFFFB547), Color(0xFFEE8A00), Color(0xFFFFFFFF), bar = Color(0xFFA85F00), barDp = 4f, soft = true),
        fn = K1Face(Color(0xFF7E9BC8), Color(0xFF5578AB), Color(0xFFFFFFFF), bar = Color(0xFF3A5885), barDp = 3f, soft = true),
        ac = K1Face(Color(0xFFEE6A5A), Color(0xFFC4372B), Color(0xFFFFFFFF), bar = Color(0xFF8F2219), barDp = 3f, soft = true),
    ),
    K1Design(
        code = "A4", en = "Solar rose", bn = "সোলার রোজ",
        circle = false, keyR = 10, fnCircle = false, fnR = 8,
        bg1 = Color(0xFFF8EEEA), bg2 = Color(0xFFEBD8D1), brushed = false,
        lcd1 = Color(0xFFD6D6C0), lcd2 = Color(0xFFCBCBB3), lcdR = 6, rings = listOf(K1Ring(3f, Color(0xFFB39A98)), K1Ring(4f, Color(0xFF957A7A))), lcdHi = true, lcdInset = 0.25f,
        lcdInk = Color(0xFF1E2419), lcdDim = Color(0xFF59614F), accent = Color(0xFFD8431F),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFF3E6E1), Color(0xFF20242B), bar = Color(0xFFC4A9A3), barDp = 4f, soft = true, hi = true),
        op = K1Face(Color(0xFFF6E8E3), Color(0xFFE4CBC3), Color(0xFF5B3A36), bar = Color(0xFFB89A92), barDp = 4f, soft = true, hi = true),
        eq = K1Face(Color(0xFFF57C5C), Color(0xFFD8431F), Color(0xFFFFFFFF), bar = Color(0xFF9C2E12), barDp = 4f, soft = true),
        fn = K1Face(Color(0xFFAD8892), Color(0xFF8A6571), Color(0xFFFFFFFF), bar = Color(0xFF664550), barDp = 3f, soft = true),
        ac = K1Face(Color(0xFFEE6A5A), Color(0xFFC4372B), Color(0xFFFFFFFF), bar = Color(0xFF8F2219), barDp = 3f, soft = true),
    ),
    K1Design(
        code = "B1", en = "Brushed silver", bn = "ব্রাশড সিলভার",
        circle = false, keyR = 13, fnCircle = false, fnR = 11,
        bg1 = Color(0xFFEEF0F3), bg2 = Color(0xFFD2D6DC), brushed = true,
        lcd1 = Color(0xFFD9E0CF), lcd2 = Color(0xFFCED6C3), lcdR = 5, rings = listOf(K1Ring(3f, Color(0xFFAEB4BC)), K1Ring(4f, Color(0xFF8E959E))), lcdHi = true, lcdInset = 0.2f,
        lcdInk = Color(0xFF1C2217), lcdDim = Color(0xFF5A6350), accent = Color(0xFFD97706),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFE3E6EA), Color(0xFF21252B), bar = Color(0xFFA3AAB3), barDp = 3f, border = Color(0xFFB9BFC7), borderDp = 1f, soft = true, hi = true),
        op = K1Face(Color(0xFFFFF4DF), Color(0xFFFFDCA6), Color(0xFF8A4A00), bar = Color(0xFFA3AAB3), barDp = 3f, border = Color(0xFFB9BFC7), borderDp = 1f, soft = true, hi = true),
        eq = K1Face(Color(0xFFFFA93C), Color(0xFFE07A00), Color(0xFFFFFFFF), bar = Color(0xFFA85A00), barDp = 3f, border = Color(0xFFC26E00), borderDp = 1f, soft = true),
        fn = K1Face(Color(0xFFE1E4E9), Color(0xFFC8CDD4), Color(0xFF2E333B), bar = Color(0xFFA3AAB3), barDp = 2f, border = Color(0xFFB2B8C0), borderDp = 1f, hi = true),
        ac = K1Face(Color(0xFFE1E4E9), Color(0xFFC8CDD4), Color(0xFFC4372B), bar = Color(0xFFA3AAB3), barDp = 2f, border = Color(0xFFB2B8C0), borderDp = 1f, hi = true),
    ),
    K1Design(
        code = "B2", en = "Champagne", bn = "শ্যাম্পেন",
        circle = false, keyR = 13, fnCircle = false, fnR = 11,
        bg1 = Color(0xFFF6F0E2), bg2 = Color(0xFFDDD2B8), brushed = true,
        lcd1 = Color(0xFFDDE0C6), lcd2 = Color(0xFFD1D5B8), lcdR = 5, rings = listOf(K1Ring(3f, Color(0xFFC2B58F)), K1Ring(4f, Color(0xFFA39569))), lcdHi = true, lcdInset = 0.2f,
        lcdInk = Color(0xFF1C2217), lcdDim = Color(0xFF5A6350), accent = Color(0xFFBF7A00),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFEFE8D6), Color(0xFF21252B), bar = Color(0xFFB7A981), barDp = 3f, border = Color(0xFFCBBE9A), borderDp = 1f, soft = true, hi = true),
        op = K1Face(Color(0xFFFBEFC9), Color(0xFFF1D58C), Color(0xFF6E4A00), bar = Color(0xFFB7A981), barDp = 3f, border = Color(0xFFCBBE9A), borderDp = 1f, soft = true, hi = true),
        eq = K1Face(Color(0xFFE8A33A), Color(0xFFBF7A00), Color(0xFFFFFFFF), bar = Color(0xFF8A5600), barDp = 3f, border = Color(0xFFA06500), borderDp = 1f, soft = true),
        fn = K1Face(Color(0xFFEDE4CB), Color(0xFFD5C8A6), Color(0xFF5A4B22), bar = Color(0xFFB4A57E), barDp = 2f, border = Color(0xFFC2B58F), borderDp = 1f, hi = true),
        ac = K1Face(Color(0xFFEDE4CB), Color(0xFFD5C8A6), Color(0xFFC4372B), bar = Color(0xFFB4A57E), barDp = 2f, border = Color(0xFFC2B58F), borderDp = 1f, hi = true),
    ),
    K1Design(
        code = "B3", en = "Ice blue", bn = "আইস ব্লু",
        circle = false, keyR = 13, fnCircle = false, fnR = 11,
        bg1 = Color(0xFFEFF4FA), bg2 = Color(0xFFCDDBEA), brushed = true,
        lcd1 = Color(0xFFD3DFDC), lcd2 = Color(0xFFC6D5D2), lcdR = 5, rings = listOf(K1Ring(3f, Color(0xFFA9B8CB)), K1Ring(4f, Color(0xFF8499B3))), lcdHi = true, lcdInset = 0.2f,
        lcdInk = Color(0xFF1C2217), lcdDim = Color(0xFF5A6350), accent = Color(0xFF2467D1),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFE2EAF4), Color(0xFF21252B), bar = Color(0xFF9CAAC0), barDp = 3f, border = Color(0xFFB3C0D3), borderDp = 1f, soft = true, hi = true),
        op = K1Face(Color(0xFFE3EEFD), Color(0xFFBCD4F5), Color(0xFF1F4E8C), bar = Color(0xFF9CAAC0), barDp = 3f, border = Color(0xFFB3C0D3), borderDp = 1f, soft = true, hi = true),
        eq = K1Face(Color(0xFF4C97F0), Color(0xFF2467D1), Color(0xFFFFFFFF), bar = Color(0xFF184A9C), barDp = 3f, border = Color(0xFF1E5BBF), borderDp = 1f, soft = true),
        fn = K1Face(Color(0xFFE0E9F5), Color(0xFFC3D2E6), Color(0xFF26406B), bar = Color(0xFF94A6BE), barDp = 2f, border = Color(0xFFA9B8CB), borderDp = 1f, hi = true),
        ac = K1Face(Color(0xFFE0E9F5), Color(0xFFC3D2E6), Color(0xFFC4372B), bar = Color(0xFF94A6BE), barDp = 2f, border = Color(0xFFA9B8CB), borderDp = 1f, hi = true),
    ),
    K1Design(
        code = "B4", en = "Mint", bn = "মিন্ট",
        circle = false, keyR = 13, fnCircle = false, fnR = 11,
        bg1 = Color(0xFFEEF6F2), bg2 = Color(0xFFCCE0D6), brushed = true,
        lcd1 = Color(0xFFD2E2D0), lcd2 = Color(0xFFC5D8C3), lcdR = 5, rings = listOf(K1Ring(3f, Color(0xFFA4BDB0)), K1Ring(4f, Color(0xFF7FA08F))), lcdHi = true, lcdInset = 0.2f,
        lcdInk = Color(0xFF1C2217), lcdDim = Color(0xFF5A6350), accent = Color(0xFF12935F),
        key = K1Face(Color(0xFFFFFFFF), Color(0xFFE0EDE6), Color(0xFF21252B), bar = Color(0xFF98B0A3), barDp = 3f, border = Color(0xFFB0C6BA), borderDp = 1f, soft = true, hi = true),
        op = K1Face(Color(0xFFDDF3E8), Color(0xFFB2E0CB), Color(0xFF1B6B4C), bar = Color(0xFF98B0A3), barDp = 3f, border = Color(0xFFB0C6BA), borderDp = 1f, soft = true, hi = true),
        eq = K1Face(Color(0xFF2FC08A), Color(0xFF12935F), Color(0xFFFFFFFF), bar = Color(0xFF0B6B44), barDp = 3f, border = Color(0xFF0F8656), borderDp = 1f, soft = true),
        fn = K1Face(Color(0xFFDDEBE4), Color(0xFFBFD8CC), Color(0xFF1F4D3D), bar = Color(0xFF8FAC9E), barDp = 2f, border = Color(0xFFA4BDB0), borderDp = 1f, hi = true),
        ac = K1Face(Color(0xFFDDEBE4), Color(0xFFBFD8CC), Color(0xFFC4372B), bar = Color(0xFF8FAC9E), barDp = 2f, border = Color(0xFFA4BDB0), borderDp = 1f, hi = true),
    )
    )

    /** True while Keyboard 1 is the active keyboard. */
    // v0.1.361: off until the user turns it on (the white light look is drawn by Keyboard 2)
    var on by mutableStateOf(false)
    var code by mutableStateOf(DEFAULT)

    /** Keyboard 1 draws only in the light theme. */
    val active: Boolean get() = on && !UiSettings.shownDark

    val design: K1Design get() = all.firstOrNull { it.code == code } ?: all.first { it.code == DEFAULT }

    private const val FILE = "onemate_k1"

    fun load(context: Context) {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        on = p.getBoolean("on", false)
        code = p.getString("design", DEFAULT) ?: DEFAULT
    }

    fun setOn(context: Context, value: Boolean) {
        on = value
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("on", value).apply()
    }

    fun setDesign(context: Context, value: String) {
        code = value
        on = true
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("design", value).putBoolean("on", true).apply()
    }

    private val styles = HashMap<String, KeyStyle>()

    /** The KeyStyle that stands for design [d]; the layout code reads its shape from it, the faces are drawn from [KeyStyle.k1]. */
    fun style(d: K1Design): KeyStyle = styles.getOrPut(d.code) {
        KeyStyle(
            "K1-" + d.code, d.en, d.bn, d.circle, if (d.circle) 0 else d.keyR,
            DigitFill.BRIGHT, OpFill.SOLID, EqFill.SOLID, Depth.NONE, k1 = d,
        )
    }

    /** The colours of the scientific key groups (the same for every design): fill, ink, border. */
    class Group(val fill: Color, val ink: Color, val border: Color)
    val trig = Group(Color(0xFFDCE6F8), Color(0xFF2B5CA8), Color(0xFFB7C7E4))
    val hyp = Group(Color(0xFFD8EFE2), Color(0xFF1E6B47), Color(0xFFB1D5C1))
    val consts = Group(Color(0xFFFBE9C6), Color(0xFF8A5A00), Color(0xFFE4CE9E))
    val misc = Group(Color(0xFFE8EAEE), Color(0xFF3F4550), Color(0xFFC9CDD4))
    val root = Group(Color(0xFFD5EFEB), Color(0xFF17776B), Color(0xFFAED3CD))
}

/** The fill of a face for a key of size [size]. */
internal fun K1Face.brush(size: Size): Brush {
    val colors = if (mid != null) listOf(top, mid, bottom) else listOf(top, bottom)
    return when (radial) {
        1 -> {
            // Light from the upper left: centre at 35 percent / 25 percent, reaching the farthest corner
            val c = Offset(size.width * 0.35f, size.height * 0.25f)
            val r = kotlin.math.hypot(size.width * 0.65f, size.height * 0.75f)
            if (mid != null) Brush.radialGradient(0f to top, 0.6f to mid, 1f to bottom, center = c, radius = r)
            else Brush.radialGradient(listOf(top, bottom), center = c, radius = r)
        }
        2 -> {
            // A dish: lit from the lower part, the colour settles at 72 percent
            val c = Offset(size.width * 0.5f, 0f)
            val r = kotlin.math.hypot(size.width * 0.5f, size.height)
            Brush.radialGradient(0f to top, 0.72f to bottom, 1f to bottom, center = c, radius = r)
        }
        else -> Brush.verticalGradient(colors)
    }
}

/**
 * Draws a Keyboard 1 key: the hard lower edge, the soft shadow, the gradient fill and the thin white line on top.
 * v0.1.455: no outline any more (the owner's rule); a key that had one stands apart by a light shadow, a see-through one by a soft fill.
 * While [pressed] the key sinks onto its lower edge.
 */
internal fun Modifier.k1Face(f: K1Face, shape: Shape, pressed: Boolean): Modifier {
    var r = this
    val bar = f.barDp
    if (pressed && bar > 0f) r = r.graphicsLayer { translationY = bar.dp.toPx() }
    val clear = f.top.alpha == 0f
    if (!pressed && (f.soft || (f.border != null && !clear))) r = r.shadow(4.dp, shape, false, Color(0x26000000), Color(0x33000000))
    if (!pressed && f.bar != null && bar > 0f) {
        r = r.drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            translate(0f, bar.dp.toPx()) {
                when (outline) {
                    is Outline.Rounded -> drawRoundRect(f.bar, Offset(outline.roundRect.left, outline.roundRect.top), Size(outline.roundRect.width, outline.roundRect.height), CornerRadius(outline.roundRect.topLeftCornerRadius.x, outline.roundRect.topLeftCornerRadius.y))
                    is Outline.Rectangle -> drawRect(f.bar, Offset(outline.rect.left, outline.rect.top), Size(outline.rect.width, outline.rect.height))
                    is Outline.Generic -> drawPath(outline.path, f.bar)
                }
            }
        }
    }
    r = r.clip(shape).drawBehind { drawRect(f.brush(size)) }
    if (f.border != null && clear) r = r.background(f.border.copy(alpha = 0.5f))
    if (f.hi) r = r.drawWithContent { drawContent(); drawRect(Color.White.copy(alpha = 0.9f), Offset.Zero, Size(size.width, 1.dp.toPx())) }
    return r
}

/** The display window of a design: outer rings, the lit lower edge, the fill and the dark inner top edge. */
internal fun K1Design.lcdModifier(): Modifier {
    val d = this
    return Modifier
        .drawBehind {
            val r = d.lcdR.dp.toPx()
            val widest = d.rings.maxOf { it.dp }
            if (d.lcdHi) {
                val e = widest.dp.toPx()
                val dy = (if (widest <= 1f) 1f else 2f).dp.toPx()
                drawRoundRect(Color.White, Offset(-e, -e + dy), Size(size.width + 2 * e, size.height + 2 * e), CornerRadius(r + e))
            }
            d.rings.sortedByDescending { it.dp }.forEach { ring ->
                val e = ring.dp.dp.toPx()
                drawRoundRect(ring.color, Offset(-e, -e), Size(size.width + 2 * e, size.height + 2 * e), CornerRadius(r + e))
            }
        }
        .clip(RoundedCornerShape(d.lcdR.dp))
        .background(Brush.verticalGradient(listOf(d.lcd1, d.lcd2)))
        .drawBehind { drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = d.lcdInset), Color.Transparent), endY = 9.dp.toPx())) }
}

/** The screen behind the keys of the active design. */
internal fun K1Design.pageBrush(): Brush = Brush.verticalGradient(listOf(bg1, bg2))

/** The key shape of a design for the small previews of the picker. */
private fun K1Design.previewShape(): Shape = if (circle) CircleShape else RoundedCornerShape((keyR / 2.2f).dp)

/**
 * The Keyboard 1 / Keyboard 2 buttons of the Settings, and under them (while Keyboard 1 is chosen) the pictures of all designs.
 * A tap on a picture makes that design the one that is on.
 */
@Composable
internal fun K1Picker() {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(true to t("Keyboard 1", "কিবোর্ড ১"), false to t("Keyboard 2", "কিবোর্ড ২")).forEach { (one, name) ->
                val chosen = K1.on == one
                val shape = RoundedCornerShape(14.dp)
                Box(
                    Modifier.weight(1f).height(46.dp).clip(shape)
                        .background(if (chosen) GColors.Amber else GColors.SurfaceHigh)
                        .clickable { K1.setOn(context, one) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        name,
                        style = TextStyle(color = if (chosen) GColors.Ink else GColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                    )
                }
            }
        }
        BasicText(
            if (K1.on && !Features.darkMode) t("New designs for the Basic and the Scientific keyboard. Tap a picture to use it.", "বেসিক ও সায়েন্টিফিক কিবোর্ডের নতুন ডিজাইন। ছবিতে চাপলে সেটি চালু হবে।")
            else if (K1.on) t("New designs for the Basic and the Scientific keyboard. Tap a picture to use it. They show in the light theme; the dark theme keeps Keyboard 2.", "বেসিক ও সায়েন্টিফিক কিবোর্ডের নতুন ডিজাইন। ছবিতে চাপলে সেটি চালু হবে। এগুলো লাইট থিমে দেখা যায়; ডার্ক থিমে কিবোর্ড ২ থাকে।")
            else t("The earlier keyboard styles with their own settings are below.", "আগের কিবোর্ড স্টাইল ও তাদের নিজস্ব সেটিংস নিচে আছে।"),
            style = TextStyle(color = GColors.TextSecondary, fontSize = 12.sp, fontFamily = InterFamily),
        )
        if (K1.on) K1.all.chunked(3).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEach { d ->
                    val chosen = K1.code == d.code
                    val shape = RoundedCornerShape(12.dp)
                    Column(
                        Modifier.weight(1f).clip(shape).clickable { K1.setDesign(context, d.code) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().height(64.dp).clip(shape).background(d.pageBrush())
                                .chosenTick(chosen)
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf(d.key, d.op, d.eq).forEach { face ->
                                Box(Modifier.weight(1f).height(26.dp).k1Face(face, d.previewShape(), false))
                            }
                        }
                        BasicText(
                            d.code + " · " + tApp(d.en, d.bn), maxLines = 2, overflow = TextOverflow.Ellipsis,
                            style = TextStyle(color = if (chosen) GColors.TextPrimary else GColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, fontFamily = InterFamily),
                        )
                    }
                }
                repeat(3 - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

