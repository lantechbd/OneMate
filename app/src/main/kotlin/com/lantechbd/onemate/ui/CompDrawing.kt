package com.lantechbd.onemate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

private val METAL = Color(0xFFC9CCD1)
private val DARK = Color(0xFF1C1C1C)
private val GOLD = Color(0xFFE8B020)

private fun DrawScope.leg(x0: Float, y0: Float, x1: Float, y1: Float, color: Color = METAL) {
    drawLine(color, Offset(x0, y0), Offset(x1, y1), strokeWidth = size.height * 0.045f, cap = StrokeCap.Round)
}

private fun DrawScope.box(x: Float, y: Float, w: Float, h: Float, color: Color, r: Float = 0.04f) {
    drawRoundRect(color, Offset(size.width * x, size.height * y), Size(size.width * w, size.height * h), CornerRadius(size.height * r))
}

/** A transistor or regulator body: package 0 TO-92, 1 TO-220, 2 SOT-23, 3 metal can. */
private fun DrawScope.transistor(pkg: Int, col: Color) {
    val w = size.width
    val h = size.height
    when (pkg) {
        1 -> {
            box(0.3f, 0.06f, 0.4f, 0.26f, METAL)
            drawCircle(Color(0xFF14161A), h * 0.05f, Offset(w * 0.5f, h * 0.17f))
            box(0.3f, 0.32f, 0.4f, 0.36f, col)
            for (x in listOf(0.38f, 0.5f, 0.62f)) leg(w * x, h * 0.68f, w * x, h * 0.95f)
        }
        2 -> {
            box(0.34f, 0.3f, 0.32f, 0.3f, col, 0.02f)
            leg(w * 0.4f, h * 0.6f, w * 0.4f, h * 0.82f)
            leg(w * 0.6f, h * 0.6f, w * 0.6f, h * 0.82f)
            leg(w * 0.5f, h * 0.3f, w * 0.5f, h * 0.14f)
        }
        3 -> {
            drawCircle(col, h * 0.34f, Offset(w * 0.5f, h * 0.45f))
            drawCircle(Color(0x33000000), h * 0.22f, Offset(w * 0.5f, h * 0.45f), style = Stroke(width = 2f))
            leg(w * 0.44f, h * 0.78f, w * 0.44f, h * 0.97f)
            leg(w * 0.56f, h * 0.78f, w * 0.56f, h * 0.97f)
        }
        else -> {
            drawCircle(col, h * 0.27f, Offset(w * 0.5f, h * 0.36f))
            box(0.5f - h * 0.27f / w, 0.36f, 2f * h * 0.27f / w, 0.27f, col, 0.01f)
            for (x in listOf(0.42f, 0.5f, 0.58f)) leg(w * x, h * 0.63f, w * x, h * 0.95f)
        }
    }
}

/** Draws one part of the component pages. [id] is the page, [look] the picture of the kind, [col] its body colour. */
@Composable
internal fun CompDrawing(modifier: Modifier, id: String, look: Int, col: Color) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (id) {
            "diode" -> when (look) {
                3 -> {
                    drawCircle(col, h * 0.26f, Offset(w * 0.5f, h * 0.36f))
                    box(0.5f - h * 0.26f / w, 0.36f, 2f * h * 0.26f / w, 0.2f, col, 0.01f)
                    leg(w * 0.44f, h * 0.56f, w * 0.44f, h * 0.95f)
                    leg(w * 0.56f, h * 0.56f, w * 0.56f, h * 0.88f)
                }
                5 -> {
                    box(0.3f, 0.15f, 0.4f, 0.5f, col)
                    for (x in listOf(0.36f, 0.46f, 0.56f, 0.66f)) leg(w * x, h * 0.65f, w * x, h * 0.95f)
                }
                2 -> {
                    leg(w * 0.1f, h * 0.5f, w * 0.9f, h * 0.5f)
                    box(0.3f, 0.32f, 0.4f, 0.36f, col, 0.02f)
                    box(0.62f, 0.32f, 0.05f, 0.36f, METAL, 0.01f)
                }
                else -> {
                    leg(w * 0.06f, h * 0.5f, w * 0.94f, h * 0.5f)
                    box(0.28f, 0.3f, 0.44f, 0.4f, col, 0.12f)
                    box(if (look == 1) 0.6f else 0.34f, 0.3f, 0.05f, 0.4f, if (look == 1) Color(0xFFEDEDED) else if (look == 4) Color(0xFF14161A) else DARK, 0.01f)
                }
            }
            "bjt" -> transistor(look, col)
            "fet" -> transistor(when (look) { 0 -> 1; 1 -> 0; else -> 2 }, col)
            "ic" -> when (look) {
                1 -> {
                    box(0.28f, 0.34f, 0.44f, 0.4f, col, 0.03f)
                    box(0.38f, 0.14f, 0.24f, 0.18f, METAL, 0.02f)
                    for (x in listOf(0.34f, 0.5f, 0.66f)) leg(w * x, h * 0.74f, w * x, h * 0.92f)
                }
                2 -> transistor(1, col)
                3 -> transistor(0, col)
                4 -> {
                    box(0.28f, 0.22f, 0.44f, 0.56f, col, 0.03f)
                    for (i in 0 until 5) {
                        val x = 0.33f + 0.085f * i
                        leg(w * x, h * 0.1f, w * x, h * 0.22f)
                        leg(w * x, h * 0.78f, w * x, h * 0.9f)
                    }
                    for (i in 0 until 4) {
                        val y = 0.3f + 0.12f * i
                        leg(w * 0.16f, h * y, w * 0.28f, h * y)
                        leg(w * 0.72f, h * y, w * 0.84f, h * y)
                    }
                }
                else -> {
                    box(0.3f, 0.12f, 0.4f, 0.76f, col, 0.03f)
                    drawCircle(Color(0xFF3A3F47), h * 0.05f, Offset(w * 0.5f, h * 0.12f))
                    for (i in 0 until 4) {
                        val y = 0.2f + 0.17f * i
                        leg(w * 0.16f, h * y, w * 0.3f, h * y)
                        leg(w * 0.7f, h * y, w * 0.84f, h * y)
                    }
                }
            }
            "relay" -> when (look) {
                1 -> {
                    leg(w * 0.06f, h * 0.5f, w * 0.94f, h * 0.5f)
                    box(0.22f, 0.36f, 0.56f, 0.28f, col, 0.14f)
                    drawLine(Color(0xFF8A8F98), Offset(w * 0.34f, h * 0.5f), Offset(w * 0.5f, h * 0.45f), strokeWidth = h * 0.03f)
                    drawLine(Color(0xFF8A8F98), Offset(w * 0.66f, h * 0.5f), Offset(w * 0.52f, h * 0.5f), strokeWidth = h * 0.03f)
                }
                2 -> {
                    box(0.18f, 0.22f, 0.64f, 0.56f, col, 0.04f)
                    drawCircle(Color(0xFFFFD0C0), h * 0.04f, Offset(w * 0.3f, h * 0.35f))
                    drawCircle(Color(0xFFFFD0C0), h * 0.04f, Offset(w * 0.4f, h * 0.35f))
                    for (x in listOf(0.28f, 0.4f, 0.6f, 0.72f)) box(x - 0.04f, 0.1f, 0.08f, 0.12f, METAL, 0.01f)
                }
                3 -> {
                    box(0.18f, 0.12f, 0.64f, 0.76f, col, 0.04f)
                    box(0.24f, 0.12f, 0.52f, 0.14f, Color(0xFFE8E8E8), 0.02f)
                    box(0.24f, 0.74f, 0.52f, 0.14f, Color(0xFFE8E8E8), 0.02f)
                    drawCircle(Color(0xFFD6291F), h * 0.07f, Offset(w * 0.5f, h * 0.5f))
                }
                4 -> {
                    box(0.26f, 0.14f, 0.48f, 0.58f, col, 0.05f)
                    for (x in listOf(0.34f, 0.44f, 0.56f, 0.66f)) box(x - 0.015f, 0.72f, 0.03f, 0.22f, GOLD, 0.01f)
                }
                else -> {
                    box(0.26f, 0.12f, 0.48f, 0.6f, col, 0.05f)
                    for (x in listOf(0.34f, 0.42f, 0.5f, 0.58f, 0.66f)) leg(w * x, h * 0.72f, w * x, h * 0.94f)
                    box(0.32f, 0.22f, 0.36f, 0.12f, Color(0x55FFFFFF), 0.01f)
                }
            }
            "switch" -> when (look) {
                1 -> {
                    box(0.28f, 0.42f, 0.44f, 0.4f, Color(0xFF2B2B2B), 0.04f)
                    drawCircle(col, h * 0.22f, Offset(w * 0.5f, h * 0.36f))
                    for (x in listOf(0.36f, 0.64f)) leg(w * x, h * 0.82f, w * x, h * 0.96f)
                }
                2 -> {
                    box(0.22f, 0.32f, 0.56f, 0.36f, col, 0.04f)
                    box(0.34f, 0.22f, 0.16f, 0.22f, Color(0xFF2B2B2B), 0.02f)
                    for (x in listOf(0.34f, 0.5f, 0.66f)) leg(w * x, h * 0.68f, w * x, h * 0.9f)
                }
                3 -> {
                    box(0.26f, 0.2f, 0.48f, 0.6f, col, 0.06f)
                    box(0.3f, 0.26f, 0.4f, 0.3f, Color(0xFF2B2B2B), 0.05f)
                }
                4 -> {
                    box(0.18f, 0.28f, 0.64f, 0.44f, col, 0.04f)
                    for (i in 0 until 4) box(0.24f + 0.14f * i, 0.36f, 0.08f, 0.26f, Color(0xFFF2F2F2), 0.01f)
                }
                5 -> {
                    drawCircle(col, h * 0.3f, Offset(w * 0.5f, h * 0.5f))
                    drawLine(Color(0xFF14161A), Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.26f), strokeWidth = h * 0.05f, cap = StrokeCap.Round)
                }
                else -> {
                    drawCircle(METAL, h * 0.2f, Offset(w * 0.5f, h * 0.7f))
                    drawLine(col, Offset(w * 0.5f, h * 0.7f), Offset(w * 0.62f, h * 0.16f), strokeWidth = h * 0.09f, cap = StrokeCap.Round)
                    drawCircle(col, h * 0.07f, Offset(w * 0.62f, h * 0.16f))
                }
            }
            "conn" -> when (look) {
                1 -> {
                    box(0.2f, 0.3f, 0.6f, 0.4f, col, 0.03f)
                    box(0.28f, 0.42f, 0.44f, 0.12f, Color(0xFF14161A), 0.01f)
                }
                2 -> {
                    box(0.14f, 0.34f, 0.72f, 0.24f, Color(0xFF22252B), 0.02f)
                    for (i in 0 until 6) box(0.2f + 0.11f * i, 0.18f, 0.03f, 0.64f, GOLD, 0.01f)
                }
                3 -> {
                    box(0.2f, 0.26f, 0.6f, 0.46f, col, 0.04f)
                    drawCircle(Color(0xFF8A8F98), h * 0.12f, Offset(w * 0.36f, h * 0.44f))
                    drawCircle(Color(0xFF8A8F98), h * 0.12f, Offset(w * 0.64f, h * 0.44f))
                    for (x in listOf(0.36f, 0.64f)) leg(w * x, h * 0.72f, w * x, h * 0.94f)
                }
                4 -> {
                    box(0.18f, 0.32f, 0.3f, 0.36f, Color(0xFF22252B), 0.03f)
                    box(0.48f, 0.4f, 0.34f, 0.2f, METAL, 0.08f)
                }
                5 -> {
                    box(0.26f, 0.22f, 0.4f, 0.5f, col, 0.06f)
                    box(0.66f, 0.3f, 0.12f, 0.1f, GOLD, 0.01f)
                    box(0.66f, 0.54f, 0.12f, 0.1f, GOLD, 0.01f)
                }
                else -> {
                    box(0.24f, 0.26f, 0.5f, 0.48f, Color(0xFF22252B), 0.04f)
                    drawCircle(Color(0xFF0A0A0A), h * 0.15f, Offset(w * 0.49f, h * 0.5f))
                    drawCircle(METAL, h * 0.05f, Offset(w * 0.49f, h * 0.5f))
                }
            }
            "prot" -> when (look) {
                1 -> {
                    box(0.3f, 0.18f, 0.4f, 0.42f, col, 0.04f)
                    for (x in listOf(0.38f, 0.62f)) box(x - 0.03f, 0.6f, 0.06f, 0.3f, METAL, 0.01f)
                }
                2 -> {
                    drawCircle(col, h * 0.3f, Offset(w * 0.5f, h * 0.42f))
                    for (x in listOf(0.42f, 0.58f)) leg(w * x, h * 0.7f, w * x, h * 0.95f)
                }
                3 -> {
                    leg(w * 0.06f, h * 0.5f, w * 0.94f, h * 0.5f)
                    box(0.3f, 0.3f, 0.4f, 0.4f, col, 0.04f)
                    box(0.58f, 0.3f, 0.05f, 0.4f, Color(0xFFEDEDED), 0.01f)
                }
                4 -> {
                    box(0.34f, 0.08f, 0.32f, 0.84f, col, 0.04f)
                    box(0.44f, 0.2f, 0.12f, 0.3f, Color(0xFF22252B), 0.02f)
                }
                else -> {
                    leg(w * 0.06f, h * 0.5f, w * 0.94f, h * 0.5f)
                    box(0.2f, 0.32f, 0.6f, 0.36f, col, 0.1f)
                    box(0.2f, 0.32f, 0.08f, 0.36f, METAL, 0.04f)
                    box(0.72f, 0.32f, 0.08f, 0.36f, METAL, 0.04f)
                    drawLine(Color(0xFF8A8F98), Offset(w * 0.3f, h * 0.5f), Offset(w * 0.7f, h * 0.5f), strokeWidth = h * 0.025f)
                }
            }
            "time" -> when (look) {
                1 -> {
                    box(0.4f, 0.12f, 0.2f, 0.56f, METAL, 0.1f)
                    for (x in listOf(0.44f, 0.56f)) leg(w * x, h * 0.68f, w * x, h * 0.95f)
                }
                2 -> {
                    box(0.3f, 0.2f, 0.4f, 0.4f, col, 0.04f)
                    for (x in listOf(0.38f, 0.5f, 0.62f)) leg(w * x, h * 0.6f, w * x, h * 0.9f)
                }
                3 -> {
                    box(0.28f, 0.2f, 0.44f, 0.4f, METAL, 0.03f)
                    drawCircle(Color(0xFF14161A), h * 0.03f, Offset(w * 0.32f, h * 0.26f))
                    for (x in listOf(0.34f, 0.44f, 0.56f, 0.66f)) leg(w * x, h * 0.6f, w * x, h * 0.88f)
                }
                4 -> {
                    box(0.18f, 0.18f, 0.64f, 0.56f, col, 0.04f)
                    box(0.36f, 0.3f, 0.28f, 0.3f, Color(0xFF14161A), 0.02f)
                    for (x in listOf(0.3f, 0.42f, 0.54f, 0.66f)) leg(w * x, h * 0.74f, w * x, h * 0.92f, GOLD)
                }
                else -> {
                    drawOval(METAL, Offset(w * 0.28f, h * 0.2f), Size(w * 0.44f, h * 0.36f))
                    for (x in listOf(0.42f, 0.58f)) leg(w * x, h * 0.54f, w * x, h * 0.92f)
                }
            }
            else -> when (look) {
                1 -> transistor(0, col)
                2 -> {
                    box(0.2f, 0.4f, 0.6f, 0.4f, col, 0.03f)
                    drawCircle(Color(0xFFF2F2F2), h * 0.24f, Offset(w * 0.5f, h * 0.36f))
                }
                3 -> {
                    box(0.12f, 0.24f, 0.76f, 0.5f, col, 0.04f)
                    drawCircle(METAL, h * 0.17f, Offset(w * 0.32f, h * 0.49f))
                    drawCircle(METAL, h * 0.17f, Offset(w * 0.68f, h * 0.49f))
                    for (x in listOf(0.3f, 0.42f, 0.54f, 0.66f)) leg(w * x, h * 0.74f, w * x, h * 0.92f, GOLD)
                }
                4 -> {
                    drawLine(Color(0xFF22252B), Offset(w * 0.06f, h * 0.5f), Offset(w * 0.6f, h * 0.5f), strokeWidth = h * 0.05f, cap = StrokeCap.Round)
                    box(0.6f, 0.36f, 0.32f, 0.28f, METAL, 0.12f)
                }
                else -> {
                    box(0.16f, 0.18f, 0.68f, 0.56f, col, 0.04f)
                    box(0.36f, 0.3f, 0.28f, 0.28f, Color(0xFF14161A), 0.02f)
                    for (x in listOf(0.3f, 0.42f, 0.54f, 0.66f)) leg(w * x, h * 0.74f, w * x, h * 0.92f, GOLD)
                }
            }
        }
    }
}
