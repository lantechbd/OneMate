package com.lantechbd.onemate.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.lantechbd.onemate.data.AuthUser

/** Orange of the Menu (four squares) sign inside the three-dot menu. */
private val MenuOrange = Color(0xFFDE8A06)

/**
 * v0.1.363: the three-dot button of the simple light look. It sits at the right end of the top row and opens one small
 * white menu with every tool that used to stand beside the OneMate name: Menu, Khata, Camera, (Ruler), Auto-rotate,
 * Screen capture, (page settings), History and Account.
 */
@Composable
internal fun HeaderMenuButton(
    modifier: Modifier, boxSize: Dp, user: AuthUser?, photo: String,
    onModes: () -> Unit, onKhata: () -> Unit, onScan: () -> Unit, onMeasure: () -> Unit, onHistory: () -> Unit, onAccount: () -> Unit,
    dots: Boolean = false,
) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val snap = rememberSnapAction()
    val drop = with(LocalDensity.current) { boxSize.roundToPx() }
    val ink = WhiteLook.PageOpen
    Box(
        (if (dots) modifier.size(width = 30.dp, height = boxSize) else modifier.size(boxSize)).clip(RoundedCornerShape(10.dp)).clickable { open = true },
        contentAlignment = Alignment.Center,
    ) {
        // Three dots, one above the other
        if (dots) {
            // v0.1.364: the small amber dots of the expanded Scientific bar (14 dp box, radius 1.2 dp, 3.9 dp apart)
            Canvas(Modifier.size(14.dp)) {
                val r = 1.2.dp.toPx()
                val gap = 3.9.dp.toPx()
                for (i in -1..1) drawCircle(MenuOrange, r, Offset(size.width / 2f, size.height / 2f + gap * i))
            }
        } else Canvas(Modifier.size(20.dp)) {
            val r = 1.9.dp.toPx()
            for (i in 0..2) drawCircle(ink, r, Offset(size.width / 2f, size.height * (0.2f + 0.3f * i)))
        }
        if (open) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, drop),
                onDismissRequest = { open = false },
                properties = PopupProperties(focusable = true),
            ) {
                val shape = RoundedCornerShape(12.dp)
                Column(
                    Modifier.width(188.dp).shadow(14.dp, shape, clip = false).clip(shape).background(Color.White).padding(vertical = 6.dp),
                ) {
                    val pick: (() -> Unit) -> () -> Unit = { act -> { open = false; act() } }
                    MenuRow(t("Menu", "মেনু"), GridIcon, MenuOrange, 2.2f, pick(onModes))
                    MenuRow(t("Khata", "খাতা"), Icons.LedgerFlat, WhiteLook.SoftInk, 1.8f, pick(onKhata))
                    MenuRow(t("Camera", "ক্যামেরা"), Icons.Camera, WhiteLook.SoftInk, 1.7f, pick(onScan))
                    if (Features.measure) MenuRow(t("Ruler", "রুলার"), Icons.Ruler, WhiteLook.SoftInk, 1.7f, pick(onMeasure))
                    // The auto-rotate switch (it was the turning-phone icon in the strip); amber while it is on
                    MenuRow(
                        t("Auto-rotate", "অটো রোটেট"), RotateIconPaths, if (UiSettings.autoRotate) GColors.Amber else WhiteLook.SoftInk, 1.8f,
                        pick { UiSettings.noteRotateUsed(context); UiSettings.setAutoRotate(context, !UiSettings.autoRotate) },
                    )
                    MenuRow(t("Screen capture", "স্ক্রিন ক্যাপচার"), listOf("M6 2v14a2 2 0 0 0 2 2h14", "M18 22V8a2 2 0 0 0-2-2H2"), WhiteLook.SoftInk, 2f, pick(snap))
                    if (UiSettings.pageGear) {
                        MenuRow(
                            t("Page settings", "পেজ সেটিং"), Icons.Gear, if (UiSettings.here.isEmpty) WhiteLook.SoftInk else GColors.Amber, 1.8f,
                            pick {
                                if (UiSettings.allSettingsOpen) {
                                    Toast.makeText(context, t("These are the settings of all pages. Go back to a page to change only that page.", "এগুলো সব পাতার সেটিং। শুধু একটি পাতা বদলাতে সেই পাতায় ফিরে যান।"), Toast.LENGTH_LONG).show()
                                } else UiSettings.pageSheet = UiSettings.pageId
                            },
                        )
                    }
                    MenuRow(t("History", "হিস্ট্রি"), Icons.History, WhiteLook.SoftInk, 1.8f, pick(onHistory))
                    // Account: the picture of a signed-in user, or a person icon
                    Row(
                        Modifier.fillMaxWidth().height(40.dp).clickable(onClick = pick(onAccount)).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(19.dp), contentAlignment = Alignment.Center) {
                            if (user != null) {
                                val initial = (user.name.firstOrNull() ?: user.email.firstOrNull() ?: 'G').uppercaseChar().toString()
                                PhotoAvatar(photo, initial, 22)
                            } else SvgIcon(Icons.User, 19.dp, WhiteLook.SoftInk, 1.8f)
                        }
                        MenuWord(t("Account", "অ্যাকাউন্ট"))
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(label: String, icon: List<String>, tint: Color, stroke: Float, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(40.dp).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SvgIcon(icon, 19.dp, tint, stroke)
        MenuWord(label)
    }
}

@Composable
private fun MenuWord(label: String) {
    BasicText(label, maxLines = 1, style = TextStyle(color = WhiteLook.NumInk, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, fontFamily = InterFamily))
}
