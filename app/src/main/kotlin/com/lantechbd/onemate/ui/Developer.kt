package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lantechbd.onemate.R

/**
 * Developer page, drawn as an "About" window: dark header with the app mark, profile card, about text,
 * contact buttons, an information strip and a Close button.
 * It is dark in every look except the simple light look, which has its own light page (v0.1.397).
 */
private object Dev {
    // v0.1.397 (sample E132): the simple light look has its own light page: white cards on the light grey page,
    // the pinned soft blue buttons; every other look keeps the dark window
    val light: Boolean get() = WhiteLook.on
    val Background get() = if (light) Color(0xFFF4F5F7) else Color(0xFF0D0F12)
    val Window get() = if (light) Color(0xFFF4F5F7) else Color(0xFF1B1E24)
    val TitleBar get() = if (light) Color(0xFFF4F5F7) else Color(0xFF22262D)
    val Header = Color(0xFF111317)
    val Card get() = if (light) Color(0xFFFFFFFE) else Color(0xFF262A32)
    val Line get() = if (light) Color(0xFFE4E6EA) else Color(0xFF3A404A)
    val Text get() = if (light) Color(0xFF22252B) else Color(0xFFECEEF2)
    val Soft get() = if (light) Color(0xFF6B7079) else Color(0xFFC3C9D3)
    val Muted get() = if (light) Color(0xFF6B7079) else Color(0xFFA4ACB9)
    val Accent = Color(0xFFFFB020)
    val AccentSoft = Color(0xFFFFC04D)
    val Chip = Color(0xFF3D3322)
    val OnAccent = Color(0xFF1F232A)
    /** The "Mate" of the light page (a deeper amber that reads well on white). */
    val MateLight = Color(0xFFE58A00)
}

/** v0.1.397: a light card's soft shadow. */
private fun Modifier.devCardShadow(shape: androidx.compose.ui.graphics.Shape): Modifier =
    if (Dev.light) this.shadow(1.5.dp, shape, false, Color(0x14000000), Color(0x1F000000)) else this

private fun devStyle(size: Float, color: Color, weight: FontWeight = FontWeight.Normal, lineHeight: Float = 0f, letterSpacing: Float = 0f, align: TextAlign = TextAlign.Unspecified) =
    TextStyle(
        color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily, textAlign = align,
        lineHeight = if (lineHeight > 0f) lineHeight.sp else TextUnit.Unspecified,
        letterSpacing = if (letterSpacing != 0f) letterSpacing.sp else TextUnit.Unspecified,
    )

@Composable
private fun DevCard(padding: Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(if (Dev.light) 18.dp else 14.dp)
    Column(Modifier.fillMaxWidth().devCardShadow(shape).clip(shape).background(Dev.Card).padding(if (Dev.light) 16.dp else padding), content = content)
}

@Composable
private fun DevLabel(text: String) {
    // Wide letter spacing suits Latin capitals only; it would pull Bangla letters apart
    val spacing = if (text.all { it.code < 128 }) 1.2f else 0f
    BasicText(text, style = devStyle(11f, Dev.Muted, FontWeight.SemiBold, letterSpacing = spacing))
}

/** The app icon on its own dark tile (the launcher art keeps a wide margin, so it is drawn larger than the tile). */
@Composable
private fun DevMark(size: Dp) {
    val shape = RoundedCornerShape(size / 4)
    // v0.1.399 (sample E151-C): the white app icon, with a thin light edge so it does not melt into a white page
    Box(Modifier.size(size).clip(shape).background(Color.White).border(1.dp, Color(0xFFE4E6EA), shape), contentAlignment = Alignment.Center) {
        Image(painter = painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.requiredSize(size * 1.6f))
    }
}

/** One role of the profile card: small amber icon and the role name on a tinted chip. */
@Composable
private fun DevRole(icon: List<String>, text: String, modifier: Modifier) {
    // v0.1.397 (sample E133-A): light look: a white chip with a soft shadow, the icon in a small soft blue box
    if (Dev.light) {
        val shape = RoundedCornerShape(10.dp)
        Row(
            modifier.whiteSoft(shape).clip(shape).background(Color(0xFFFFFFFE)).padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(WhiteLook.EqSoft), contentAlignment = Alignment.Center) {
                SvgIcon(icon, 13.dp, WhiteLook.BlueDeep, 2f)
            }
            Spacer(Modifier.width(8.dp))
            BasicText(text, maxLines = 2, style = devStyle(12f, Dev.Text, FontWeight.Medium))
        }
        return
    }
    Row(
        modifier.clip(RoundedCornerShape(8.dp)).background(Dev.Chip).padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SvgIcon(icon, 14.dp, Dev.AccentSoft, 1.8f)
        Spacer(Modifier.width(7.dp))
        BasicText(text, maxLines = 2, style = devStyle(11.5f, Dev.Text, FontWeight.Medium))
    }
}

/** One contact button: amber round icon above a short name, opens the link when tapped. */
@Composable
private fun DevContact(icon: List<String>, text: String, url: String, modifier: Modifier) {
    val uri = LocalUriHandler.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier.clip(shape)
            .clickable { try { uri.openUri(url) } catch (e: Exception) { /* no app can open this link */ } }
            .padding(horizontal = 2.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (Dev.light) {
            // v0.1.397: the pinned soft blue button with a blue icon
            Box(Modifier.size(46.dp).whiteSoft(CircleShape).clip(CircleShape).background(WhiteLook.EqSoft), contentAlignment = Alignment.Center) {
                SvgIcon(icon, 20.dp, WhiteLook.BlueDeep, 1.8f)
            }
        } else Box(Modifier.size(40.dp).clip(CircleShape).background(Dev.Accent), contentAlignment = Alignment.Center) {
            SvgIcon(icon, 20.dp, Dev.OnAccent, 1.8f)
        }
        Spacer(Modifier.height(8.dp))
        BasicText(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = devStyle(if (Dev.light) 12f else 11.5f, Dev.Text, if (Dev.light) FontWeight.Medium else FontWeight.SemiBold, align = TextAlign.Center))
    }
}

/** One column of the information strip: small label on top, value below. */
@Composable
private fun DevInfo(label: String, value: String, modifier: Modifier) {
    Column(modifier.padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText(label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = devStyle(10.5f, Dev.Muted, align = TextAlign.Center))
        Spacer(Modifier.height(3.dp))
        BasicText(value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = devStyle(12.5f, Dev.Text, FontWeight.SemiBold, align = TextAlign.Center))
    }
}

@Composable
private fun DevInfoLine() {
    Box(Modifier.width(1.dp).height(32.dp).background(Dev.Line))
}

/** Title bar of the window with the close cross. */
@Composable
private fun DevTitleBar(onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Dev.TitleBar).padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        DevMark(18.dp)
        Spacer(Modifier.width(8.dp))
        BasicText(t("About OneMate", "OneMate সম্পর্কে"), modifier = Modifier.weight(1f), style = if (Dev.light) devStyle(15f, Dev.Text, FontWeight.Medium) else devStyle(12.5f, Dev.Muted))
        Box(Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
            SvgIcon(Icons.Close, if (Dev.light) 17.dp else 15.dp, if (Dev.light) Dev.Text else Dev.Muted, 2f)
        }
    }
    if (!Dev.light) Box(Modifier.fillMaxWidth().height(1.dp).background(Dev.Line))
}

/** Dark header: app mark, name, tagline, version and the amber corner. The first card overlaps its lower part. */
@Composable
private fun DevHeader(version: String) {
    // v0.1.397 (sample E132): light look: a white card with a soft blue circle in the corner and the version in a soft blue pill
    if (Dev.light) {
        val shape = RoundedCornerShape(18.dp)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 6.dp).devCardShadow(shape).clip(shape).background(Dev.Card)
                .drawBehind { drawCircle(WhiteLook.EqSoft.copy(alpha = 0.7f), 75.dp.toPx(), Offset(size.width + 15.dp.toPx(), 15.dp.toPx())) }
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DevMark(56.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Row {
                    BasicText("One", style = devStyle(26f, Dev.Text, FontWeight.Bold, letterSpacing = -0.5f))
                    BasicText("Mate", style = devStyle(26f, Dev.MateLight, FontWeight.Bold, letterSpacing = -0.5f))
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText("Universal Calculator", modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis, style = devStyle(12.5f, Dev.Soft))
                    Spacer(Modifier.width(8.dp))
                    BasicText(
                        "v$version", maxLines = 1, softWrap = false,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(WhiteLook.EqSoft).padding(horizontal = 8.dp, vertical = 2.dp),
                        style = devStyle(11f, WhiteLook.BlueDeep, FontWeight.SemiBold),
                    )
                }
            }
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 128.dp).background(Dev.Header)
            .drawBehind {
                val side = 50.dp.toPx()
                val corner = Path().apply {
                    moveTo(size.width - side, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, side)
                    close()
                }
                drawPath(corner, Dev.Accent)
                drawLine(Dev.Line, Offset(0f, size.height), Offset(size.width, size.height), 2.dp.toPx())
            }
            .padding(start = 18.dp, top = 20.dp, end = 40.dp, bottom = 42.dp),
    ) {
        DevMark(54.dp)
        Spacer(Modifier.width(14.dp))
        Column {
            Row {
                BasicText("One", style = devStyle(27f, Color.White, FontWeight.Bold, letterSpacing = -0.4f))
                BasicText("Mate", style = devStyle(27f, Dev.Accent, FontWeight.Bold, letterSpacing = -0.4f))
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText("Universal Calculator", modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis, style = devStyle(12.5f, Dev.Soft))
                Spacer(Modifier.width(8.dp))
                BasicText(
                    "v$version", maxLines = 1, softWrap = false,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 1.dp),
                    style = devStyle(11f, Dev.Accent, FontWeight.SemiBold),
                )
            }
        }
    }
}

/** Photo on the left; the name and the four roles on the right (two columns when the screen is wide). */
@Composable
private fun DevProfile() {
    val screen = LocalConfiguration.current.screenWidthDp
    val wide = screen >= 560
    val photo = if (screen < 360) 86.dp else if (wide) 112.dp else 100.dp
    val roles = listOf(
        Icons.Code to "Software Engineer",
        Icons.Target to "CNC Systems Architect",
        Icons.Globe to "Web Developer",
        Icons.Pen to "Graphic Designer",
    )
    DevCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.profile_photo),
                contentDescription = "Md Kawser Ahmed",
                contentScale = ContentScale.Crop,
                modifier = if (Dev.light) {
                    // v0.1.397: a thin white and soft blue ring around the photo
                    Modifier.size(photo * 0.92f).clip(CircleShape).background(WhiteLook.EqSoft).padding(2.dp).clip(CircleShape).background(Color.White).padding(3.dp).clip(CircleShape)
                } else Modifier.size(photo).shadow(elevation = 8.dp, shape = CircleShape)
                    .padding(3.dp).clip(CircleShape),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText("Md Kawser Ahmed", maxLines = 2, style = devStyle(if (wide) 21f else if (Dev.light) 16.5f else 18f, Dev.Text, FontWeight.Bold))
                if (wide) {
                    roles.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { DevRole(it.first, it.second, Modifier.weight(1f)) }
                        }
                    }
                } else {
                    roles.forEach { DevRole(it.first, it.second, Modifier.fillMaxWidth()) }
                }
            }
        }
    }
}

/** Full screen page opened from the Account page. */
@Composable
fun DeveloperScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val version = remember {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            @Suppress("DEPRECATION")
            info.versionName ?: ""
        } catch (ex: Exception) { "" }
    }
    Box(Modifier.fillMaxSize().background(Dev.Background)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val window = RoundedCornerShape(12.dp)
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(window).background(Dev.Window)) {
                DevTitleBar(onBack)
                DevHeader(version)
                // The cards move up over the lower part of the header (the light look puts the header card above them)
                Column(
                    Modifier
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val up = if (Dev.light) -10.dp.roundToPx() else 30.dp.roundToPx()
                            layout(placeable.width, placeable.height - up) { placeable.place(0, -up) }
                        }
                        .fillMaxWidth().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DevProfile()

                    // ---------- About the app ----------
                    DevCard {
                        DevLabel(t("ABOUT THIS APP", "অ্যাপ সম্পর্কে"))
                        BasicText(
                            t(
                                "OneMate is a universal calculator for engineering, medical, science and maths, with a full history, a shop ledger (Khata) and your account synced across devices.",
                                "OneMate ইঞ্জিনিয়ারিং, মেডিকেল, বিজ্ঞান ও গণিতের জন্য একটি ইউনিভার্সাল ক্যালকুলেটর। সঙ্গে আছে পুরো হিস্টোরি, দোকানের খাতা, আর সব ডিভাইসে সিঙ্ক হওয়া অ্যাকাউন্ট।",
                            ),
                            modifier = Modifier.padding(top = 6.dp), style = devStyle(14f, Dev.Text, lineHeight = 21f),
                        )
                    }

                    // ---------- Contact ----------
                    DevCard {
                        DevLabel(t("CONTACT", "যোগাযোগ"))
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DevContact(Icons.Globe, "Website", "https://www.lantechbd.com/", Modifier.weight(1f))
                            DevContact(Icons.Mail, "Email", "mailto:lantechbd.apps@gmail.com", Modifier.weight(1f))
                            DevContact(Icons.Chat, "WhatsApp", "https://wa.me/8801737001690", Modifier.weight(1f))
                            DevContact(Icons.Briefcase, "Fiverr", "https://www.fiverr.com/lantechbd", Modifier.weight(1f))
                        }
                    }

                    // ---------- Information strip ----------
                    DevCard(padding = 10.dp) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            DevInfo(t("App", "অ্যাপ"), "OneMate", Modifier.weight(1f))
                            DevInfoLine()
                            DevInfo(t("Built with", "তৈরি"), "Kotlin", Modifier.weight(1f))
                            DevInfoLine()
                            DevInfo(t("Version", "ভার্সন"), version, Modifier.weight(1f))
                            DevInfoLine()
                            DevInfo(t("Running as", "চলছে"), "Android", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        BasicText(
                            "Uses Jetpack Compose, Firebase, ML Kit, ARCore and AndroidSVG.",
                            modifier = Modifier.fillMaxWidth(), style = devStyle(10.5f, Dev.Muted, lineHeight = 15f, align = TextAlign.Center),
                        )
                    }
                }

                // ---------- Footer: copyright line and the close button ----------
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 12.dp, end = 12.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("\u00A9 2016\u2013$year LanTechBD. All rights reserved.", modifier = Modifier.weight(1f), style = devStyle(11.5f, Dev.Muted, lineHeight = 16f))
                    Spacer(Modifier.width(12.dp))
                    if (Dev.light) Box(
                        // v0.1.397: the pinned soft blue button
                        Modifier.width(104.dp).height(42.dp).whiteSoft(RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(WhiteLook.EqSoft).clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) { BasicText(t("Close", "বন্ধ করুন"), style = devStyle(14f, WhiteLook.BlueDeep, FontWeight.SemiBold)) }
                    else Box(
                        Modifier.width(96.dp).height(38.dp).clip(RoundedCornerShape(8.dp)).background(Dev.Accent).clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) { BasicText(t("Close", "বন্ধ করুন"), style = devStyle(13f, Dev.OnAccent, FontWeight.SemiBold)) }
                }
            }
            // Room below the window, so the phone's own bar never covers it
            Spacer(Modifier.height(36.dp))
        }
    }
}
