package com.lantechbd.onemate.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.lantechbd.onemate.engine.Coins
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** v0.1.454 (sample E1): the round flags of the currencies, from assets/flags.tsv (circle-flags, MIT licence). Each is drawn once in the size it is needed. */
private object FlagBox {
    private val kept = HashMap<String, ImageBitmap?>()
    private var lines: Map<String, String>? = null

    fun ready(flag: String, px: Int): ImageBitmap? = synchronized(kept) { kept["$flag:$px"] }

    fun make(context: Context, flag: String, px: Int): ImageBitmap? = synchronized(kept) {
        kept.getOrPut("$flag:$px") {
            try {
                val all = lines ?: context.assets.open("flags.tsv").bufferedReader().useLines { l -> l.filter { '\t' in it }.associate { it.substringBefore('\t') to it.substringAfter('\t') } }.also { lines = it }
                all[flag]?.let { body ->
                    val svg = com.caverock.androidsvg.SVG.getFromString("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"512\" height=\"512\" viewBox=\"0 0 512 512\">$body</svg>")
                    svg.documentWidth = px.toFloat()
                    svg.documentHeight = px.toFloat()
                    val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
                    svg.renderToCanvas(android.graphics.Canvas(b))
                    b.asImageBitmap()
                }
            } catch (ex: Exception) { null }
        }
    }
}

/** The round flag of a currency; one without a flag shows the first letter of its code. */
@Composable
internal fun Flag(code: String, size: Int) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.dp.roundToPx() }
    val flag = Coins.of(code).flag
    var picture by remember(flag, px) { mutableStateOf(FlagBox.ready(flag, px)) }
    LaunchedEffect(flag, px) { if (picture == null && flag.isNotEmpty()) picture = withContext(Dispatchers.Default) { FlagBox.make(context, flag, px) } }
    Box(Modifier.size(size.dp).then(if (WhiteLook.on) Modifier.whiteTile(CircleShape) else Modifier).clip(CircleShape).background(Kc.field), contentAlignment = Alignment.Center) {
        val p = picture
        if (p != null) Image(p, contentDescription = code, modifier = Modifier.size(size.dp)) else if (flag.isEmpty()) Tx(code.take(1), size * 0.4, 600, Kc.muted)
    }
}
