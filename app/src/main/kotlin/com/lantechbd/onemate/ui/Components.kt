package com.lantechbd.onemate.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.TextStyle

val KeyShape = RoundedCornerShape(16.dp)
/** Number, dot, operator and equals keys: 64dp, as in the design SVG. The grey round function keys keep their own size. */
val KeyHeight = 64.dp
val KeyGap = 10.dp

/** Extra size factor for the keys of the upright Basic keypad (the other keypads leave it at 1). */
val LocalKeyBoost = androidx.compose.runtime.compositionLocalOf { 1f }

/** Very soft shadow, light theme only (the dark theme stays flat). */
fun Modifier.softShadow(shape: androidx.compose.ui.graphics.Shape): Modifier =
    if (UiSettings.shownDark) this
    else this.shadow(2.dp, shape, clip = false, ambientColor = Color(0x22101114), spotColor = Color(0x33101114))

/** v0.1.279.8: soft shadow of the big cards, only on a tool page of the plain Light look. */
fun Modifier.toolCardShadow(shape: androidx.compose.ui.graphics.Shape): Modifier =
    if (GColors.PlainLightTool) this.shadow(3.dp, shape, clip = false, ambientColor = Color(0x22101114), spotColor = Color(0x44101114)) else this

/** Feedback of a key press: a small vibration, and a click sound when the sound setting is on. */
internal fun keyTap(view: android.view.View) {
    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    if (UiSettings.sound) view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
}

/** Basic key: coloured rounded box with press feedback and haptic tap. */
@Composable
fun Key(
    modifier: Modifier = Modifier,
    container: Color,
    shape: androidx.compose.ui.graphics.Shape = KeyShape,
    height: Dp = KeyHeight,
    role: KeyRole? = null,
    style: KeyStyle? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val view = LocalView.current
    val bg = if (pressed) lerp(container, Color.Black, 0.18f) else container
    // A key that names its role and style is drawn in that keyboard style; every other key keeps its plain look
    val face = if (role != null && style != null) KeyStyles.face(modifier.height(height), style, role, shape, container, pressed)
    else modifier.height(height).softShadow(shape).clip(shape).background(bg)
    Box(
        modifier = face
            .combinedClickable(
                interactionSource = interaction, indication = null,
                onLongClick = if (onLongClick == null) null else { { keyTap(view); onLongClick() } },
                onClick = { keyTap(view); onClick() },
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun KeyLabel(text: String, size: Int, weight: FontWeight = FontWeight.Medium, color: Color = GColors.Ink) {
    BasicText(
        text = text,
        style = TextStyle(
            color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily,
        ),
    )
}

/**
 * Round key. What you see is a full circle, but the touch area is the whole grid cell (an invisible rectangle),
 * so a tap next to the circle still counts. The circle shrinks a little and darkens while it is pressed.
 */
@Composable
fun RowScope.CircleKey(
    container: Color,
    ring: Color? = null,
    rounded: Boolean = false,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    // Circle by default; a rounded square for the "=" key
    val oneHandMode = UiSettings.handSide != HandSide.OFF
    val look = KeyStyles.basic
    // The role of the key follows from its colour: amber is an operator, a key with a ring is equals, anything else a number key
    val role = if (ring != null || rounded) KeyRole.EQUALS else if (container == GColors.Amber) KeyRole.OP else KeyRole.DIGIT
    // A style with rectangular keys fills the whole cell; the round styles keep the circle
    val roundLook = look.classic || look.round
    // Every key is round in one-hand mode, the equals key included
    // v0.1.363: the simple light look has square keys with slightly rounded corners (sample Q1), the equals key included
    val squareLook = WhiteLook.on
    val keyShape = if (squareLook) RoundedCornerShape(9.dp)
    else if (!roundLook && !oneHandMode) RoundedCornerShape(look.radius.dp)
    else if (rounded && !oneHandMode) RoundedCornerShape(18.dp) else RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val view = LocalView.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "keyScale",
    )
    val bg = if (pressed) lerp(container, Color.Black, 0.2f) else container
    Box(
        modifier = Modifier
            .weight(1f)
            .height(KeyHeight * UiSettings.keyScale * LocalKeyBoost.current)
            .clickable(interactionSource = interaction, indication = null) {
                keyTap(view)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = (
                if (rounded && !oneHandMode) Modifier.fillMaxWidth().height(KeyHeight * UiSettings.keyScale * LocalKeyBoost.current)
                // One-hand mode: the cell is narrower than the key, so the circle takes the cell width (always round)
                else if (oneHandMode) Modifier.fillMaxWidth().aspectRatio(1f)
                else if (!roundLook || squareLook) Modifier.height(KeyHeight * UiSettings.keyScale * LocalKeyBoost.current).fillMaxWidth()
                else Modifier.height(KeyHeight * UiSettings.keyScale * LocalKeyBoost.current).widthIn(max = KeyHeight * UiSettings.keyScale * LocalKeyBoost.current).fillMaxWidth()
            )
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .then(
                    if (look.classic) {
                        (if (rounded && !oneHandMode) Modifier else Modifier.softShadow(keyShape)).clip(keyShape).background(bg)
                    } else KeyStyles.face(Modifier, look, role, keyShape, container, pressed),
                )
                .then(if (ring != null) Modifier.border(1.5.dp, ring, keyShape) else Modifier),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** Single key that fills one grid cell (drawn as a circle). */
@Composable
fun RowScope.SingleKey(
    container: Color,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    CircleKey(container = container, onClick = onClick, content = content)
}

/** Draws stroke-only icons from SVG path data on a 24x24 grid. */
@Composable
fun SvgIcon(paths: List<String>, size: Dp, color: Color, strokeWidth: Float, modifier: Modifier = Modifier, fill: Boolean = false) {
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier = modifier.size(size)) {
        val scale = this.size.width / 24f
        withTransform({ scale(scale, scale, Offset.Zero) }) {
            parsed.forEach { path ->
                if (fill) drawPath(path, color)
                drawPath(
                    path, color,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

/**
 * The mouse sign chosen in the lab. With stroke it is drawn as lines; without stroke the body is filled and the inner lines are cut out of it,
 * so the key behind shows through.
 */
@Composable
fun MouseGlyph(size: Dp, color: Color, strokeWidth: Float, modifier: Modifier = Modifier, index: Int = UiSettings.mouseIcon) {
    val shape = MouseIcons.all[index.coerceIn(0, MouseIcons.all.size - 1)]
    if (!UiSettings.mouseIconSolid) {
        SvgIcon(shape.body + shape.cut + shape.extra, size, color, strokeWidth, modifier)
        return
    }
    val body = remember(shape) { shape.body.map { PathParser().parsePathString(it).toPath() } }
    val cut = remember(shape) { shape.cut.map { PathParser().parsePathString(it).toPath() } }
    val extra = remember(shape) { shape.extra.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier = modifier.size(size).graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        val scale = this.size.width / 24f
        val line = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        withTransform({ scale(scale, scale, Offset.Zero) }) {
            body.forEach { path ->
                drawPath(path, color)
                drawPath(path, color, style = line)
            }
            cut.forEach { path -> drawPath(path, Color.Black, style = line, blendMode = BlendMode.Clear) }
            extra.forEach { path -> drawPath(path, color, style = line) }
        }
    }
}

object Icons {
    val Backspace = listOf("M9 5h10a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9l-6-7z", "M13 10l4 4M17 10l-4 4")
    val History = listOf("M3 12a9 9 0 1 0 3-6.7", "M3 4v5h5", "M12 7v5l3 2")
    val Close = listOf("M6 6l12 12M18 6L6 18")
    val Ledger = listOf("M6 3h11a2 2 0 0 1 2 2v16H8a2 2 0 0 1-2-2z", "M6 19a2 2 0 0 1 2-2h11", "M10 8h6M10 12h6")
    /** Same ledger book, but 4 units lower (same width), for the top row. */
    val LedgerFlat = listOf("M6 5h11a2 2 0 0 1 2 2v12H8a2 2 0 0 1-2-2z", "M6 17a2 2 0 0 1 2-2h11", "M10 8.5h6M10 11.5h6")
    val Search = listOf("M11 4a7 7 0 1 0 0.01 0", "M16.5 16.5L21 21")
    val Hand = listOf("M8 13V6.5a1.5 1.5 0 0 1 3 0V12M11 11V5a1.5 1.5 0 0 1 3 0v6M14 11V6.5a1.5 1.5 0 0 1 3 0V14a6 6 0 0 1-6 6h-1a6 6 0 0 1-5-2.7L3.5 14.5a1.5 1.5 0 0 1 2.4-1.7L8 15")
    val Ruler = listOf("M3 17L17 3l4 4L7 21z", "M7 13l2 2M10 10l2 2M13 7l2 2")
    val Camera = listOf("M4 8h3l2-3h6l2 3h3v11H4z", "M12 11a3 3 0 1 0 0.01 0")
    val Reload = listOf("M20 12a8 8 0 1 1-2.4-5.7", "M20 4v5h-5")
    val Eye = listOf("M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z", "M12 9.2a2.8 2.8 0 1 0 0 5.6 2.8 2.8 0 0 0 0-5.6z")
    val Import = listOf("M12 3v11M8 10l4 4 4-4", "M4 15v4a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-4")
    val Export = listOf("M12 15V4M8 8l4-4 4 4", "M4 15v4a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-4")
    val Copy = listOf("M9 9h10a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9a1 1 0 0 1-1-1V10a1 1 0 0 1 1-1z", "M5 15H4a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h10a1 1 0 0 1 1 1v1")
    val Code = listOf("M8 7l-5 5 5 5M16 7l5 5-5 5M14 4l-4 16")
    val Target = listOf("M12 5a7 7 0 1 0 0 14 7 7 0 0 0 0-14z", "M12 9.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5z", "M12 2v3M12 19v3M2 12h3M19 12h3")
    val Pen = listOf("M4 20l4-1 11-11-3-3L5 16z", "M14 7l3 3")
    val Back = listOf("M15 5l-7 7 7 7")
    val Shield = listOf("M12 3l8 3v6c0 4.5-3.2 8.2-8 9-4.8-.8-8-4.5-8-9V6l8-3z", "M12 11v5", "M12 8h.01")
    val Document = listOf("M7 3h7l5 5v13H7z", "M14 3v5h5", "M10 13h6M10 17h6")
    val Info = listOf("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M12 11v6", "M12 7.5h.01")
    val Mail = listOf("M4 6h16v12H4z", "M4 7l8 6 8-6")
    val Download = listOf("M12 4v11", "M7.5 10.5L12 15l4.5-4.5", "M5 19.5h14")
    val Share = listOf("M18 8a3 3 0 1 0 0-6 3 3 0 0 0 0 6z", "M6 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z", "M18 22a3 3 0 1 0 0-6 3 3 0 0 0 0 6z", "M8.6 13.5l6.8 4", "M15.4 6.5l-6.8 4")
    val Pin = listOf("M9 4h6l-1 6 3 3v1H7v-1l3-3z", "M12 14v6")
    val Fingerprint = listOf("M12 10a2 2 0 0 0-2 2c0 1.02-.1 2.51-.26 4", "M14 13.12c0 2.38 0 6.38-1 8.88", "M17.29 21.02c.12-.6.43-2.3.5-3.02", "M2 12a10 10 0 0 1 18-6", "M21.8 16c.2-2 .131-5.354 0-6", "M5 19.5C5.5 18 6 15 6 12a6 6 0 0 1 .34-2", "M8.65 22c.21-.66.45-1.32.57-2", "M9 6.8a6 6 0 0 1 9 5.2v2")
    val Star = listOf("M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z")
    val Trash = listOf("M4 7h16", "M10 11v6M14 11v6", "M6 7l1 13h10l1-13", "M9 7V4h6v3")
    /** Ledger book with a bookmark: "save to khata". */
    val Book = listOf("M5 4h12a2 2 0 0 1 2 2v14H7a2 2 0 0 1-2-2V4z", "M9 4v8l2-1.5 2 1.5V4")
    /** Spiral notebook (khata): cover, three binding rings on the left and text lines. */
    val Notebook = listOf("M7 3h11a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7z", "M3 7.5h5M3 12h5M3 16.5h5", "M12 8h5M12 12h5M12 16h3")
    val User = listOf("M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z", "M4 21c0-4 3.6-7 8-7s8 3 8 7")
    /** Settings gear. */
    val Gear = listOf("M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z", "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z")
    val Sun = listOf("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z", "M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4")
    val Moon = listOf("M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z")
    val ChevronDown = listOf("M6 9l6 6 6-6")
    val ChevronUp = listOf("M6 15l6-6 6 6")
    val Chevron = listOf("M9 5l7 7-7 7")
    val Warning = listOf("M12 3.5l9.5 16.5h-19z", "M12 10v4.5", "M12 17.5v.5")
    val Add = listOf("M12 5v14M5 12h14")
    val Globe = listOf("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M3 12h18", "M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18")
    val Chat = listOf("M4 5h16v11H9l-5 4z")
    val Briefcase = listOf("M4 8h16v11H4z", "M9 8V5h6v3", "M4 13h16")
    val Lock = listOf("M6 11h12a1 1 0 0 1 1 1v8a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1z", "M8 11V8a4 4 0 0 1 8 0v3", "M12 15v2")
    val LockOpen = listOf("M6 11h12a1 1 0 0 1 1 1v8a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1z", "M8 11V8a4 4 0 0 1 7.6-1.7", "M12 15v2")
}

/** Multi-colour Google "G" mark for the sign-in button (48x48 source grid). */
@Composable
fun GoogleG(size: Dp) {
    val parts = remember {
        listOf(
            "M45.12 24.5c0-1.56-.14-3.06-.4-4.5H24v8.51h11.84c-.51 2.75-2.06 5.08-4.39 6.64v5.52h7.11c4.16-3.83 6.56-9.47 6.56-16.17z" to Color(0xFF4285F4),
            "M24 46c5.94 0 10.92-1.97 14.56-5.33l-7.11-5.52c-1.97 1.32-4.49 2.1-7.45 2.1-5.73 0-10.58-3.87-12.31-9.07H4.34v5.7C7.96 41.07 15.4 46 24 46z" to Color(0xFF34A853),
            "M11.69 28.18C11.25 26.86 11 25.45 11 24s.25-2.86.69-4.18v-5.7H4.34C2.85 17.09 2 20.45 2 24c0 3.55.85 6.91 2.34 9.88l7.35-5.7z" to Color(0xFFFBBC05),
            "M24 10.75c3.23 0 6.13 1.11 8.41 3.29l6.31-6.31C34.91 4.18 29.93 2 24 2 15.4 2 7.96 6.93 4.34 14.12l7.35 5.7c1.73-5.2 6.58-9.07 12.31-9.07z" to Color(0xFFEA4335),
        ).map { (d, c) -> PathParser().parsePathString(d).toPath() to c }
    }
    Canvas(modifier = Modifier.size(size)) {
        val k = this.size.width / 48f
        withTransform({ scale(k, k, Offset.Zero) }) {
            parts.forEach { (path, color) -> drawPath(path, color) }
        }
    }
}

/** One small line "📍 place" (with the time when given). Tap to open the spot on the map. Nothing is shown without a place stamp. */
@Composable
fun PlaceNote(prefix: String, stamp: String, whenMs: Long = 0L, singleLine: Boolean = false) {
    if (stamp.isEmpty()) return
    val context = androidx.compose.ui.platform.LocalContext.current
    val place = com.lantechbd.onemate.data.Geo.placeOf(stamp)
    val url = com.lantechbd.onemate.data.Geo.mapUrl(stamp)
    val time = if (whenMs > 0) java.text.SimpleDateFormat("d MMM yyyy, h:mm a", java.util.Locale.getDefault()).format(java.util.Date(whenMs)) + " · " else ""
    BasicText(
        "📍 " + prefix + time + place,
        modifier = Modifier.clickable(enabled = url != null) {
            try {
                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
            } catch (ex: Exception) { /* no app can open the map */ }
        },
        maxLines = if (singleLine) 1 else Int.MAX_VALUE,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        style = label(11),
    )
}
