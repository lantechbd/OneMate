package com.lantechbd.onemate.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private val StepRed = Color(0xFFFF6B5E)

/** The picture code, a "show another picture" link and the box to type the code. Shared by the delete and restore dialogs. */
@Composable
private fun CaptchaPart(code: String, typed: String, onTyped: (String) -> Unit, onReload: () -> Unit) {
    BasicText(t("Type the letters and numbers you see in the picture:", "ছবিতে যে অক্ষর ও সংখ্যা দেখছেন সেগুলো নিচে লিখুন:"), style = label(14, GColors.TabText))
    CaptchaImage(code)
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onReload).padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SvgIcon(Icons.Reload, 18.dp, GColors.Amber, 2f)
        BasicText(t("Show another picture", "অন্য ছবি দেখান"), style = label(13, GColors.Amber, FontWeight.SemiBold))
    }
    BasicTextField(
        value = typed, onValueChange = { onTyped(it.take(8)) }, singleLine = true,
        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily, letterSpacing = 4.sp),
        cursorBrush = SolidColor(GColors.Amber),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, capitalization = KeyboardCapitalization.Characters),
        modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(horizontal = 16.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                if (typed.isEmpty()) BasicText(t("Type the code here", "কোডটি এখানে লিখুন"), modifier = Modifier.faint(true), maxLines = 1, style = label(16, GColors.TextPrimary))
                inner()
            }
        },
    )
}

@Composable
private fun StepButtons(onDismiss: () -> Unit, ready: Boolean, danger: Boolean, text: String, onClick: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
            BasicText(t("Cancel", "বাতিল"), style = label(15, GColors.TextPrimary, FontWeight.Medium))
        }
        Box(
            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp))
                .background(if (!ready) GColors.SurfaceHigh else if (danger) StepRed else GColors.Amber)
                .clickable(enabled = ready, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { BasicText(text, style = label(15, if (ready) GColors.Ink else GColors.TextSecondary, FontWeight.SemiBold)) }
    }
}

/**
 * Three steps, like deleting the account: what is deleted, what it means, then copying a picture code.
 * Only the last step can confirm. Back goes one step back.
 */
@Composable
fun ThreeStepDialog(
    title1: String, body1: String, title2: String, body2: String, confirmLabel: String,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
) {
    val noRipple = remember { MutableInteractionSource() }
    var step by remember { mutableStateOf(1) }
    var typed by remember { mutableStateOf("") }
    var code by remember { mutableStateOf(newCaptcha()) }
    BackHandler { if (step > 1) step-- else onDismiss() }
    Box(
        Modifier.fillMaxSize().imePadding().background(Color.Black.copy(alpha = 0.7f)).clickable(interactionSource = noRipple, indication = null, onClick = {}).mouseRoom(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(t("Step $step of 3", "ধাপ $step / 3"), style = label(12, GColors.Amber, FontWeight.Bold))
            when (step) {
                1 -> {
                    BasicText(title1, style = label(20, GColors.TextPrimary, FontWeight.SemiBold))
                    BasicText(body1, style = label(14, GColors.TabText))
                }
                2 -> {
                    BasicText(title2, style = label(20, StepRed, FontWeight.SemiBold))
                    BasicText(body2, style = label(14, GColors.TabText))
                }
                else -> {
                    BasicText(t("Confirm it is you", "নিশ্চিত করুন যে এটা আপনি"), style = label(20, StepRed, FontWeight.SemiBold))
                    CaptchaPart(code, typed, { typed = it }, { code = newCaptcha(); typed = "" })
                }
            }
            val ready = step < 3 || typed.trim().equals(code, ignoreCase = true)
            StepButtons(onDismiss, ready, danger = step == 3, text = if (step < 3) t("Continue", "চালিয়ে যান") else confirmLabel) { if (step < 3) step++ else onConfirm() }
        }
    }
}

/** One step: copy the picture code to confirm. Used before a customer or an account is restored from the Recycle Bin. */
@Composable
fun CaptchaDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val noRipple = remember { MutableInteractionSource() }
    var typed by remember { mutableStateOf("") }
    var code by remember { mutableStateOf(newCaptcha()) }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().imePadding().background(Color.Black.copy(alpha = 0.7f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss).mouseRoom(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(title, style = label(20, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(message, style = label(14, GColors.TabText))
            CaptchaPart(code, typed, { typed = it }, { code = newCaptcha(); typed = "" })
            StepButtons(onDismiss, typed.trim().equals(code, ignoreCase = true), danger = false, text = confirmLabel, onClick = onConfirm)
        }
    }
}

/**
 * Two small checks against fake or automatic messages: a one-line sum (add or subtract) and the picture code.
 * Both must be right before [onConfirm] can be pressed.
 */
@Composable
fun VerifyDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val noRipple = remember { MutableInteractionSource() }
    val rnd = remember { java.security.SecureRandom() }
    var plus by remember { mutableStateOf(true) }
    var a by remember { mutableStateOf(3 + rnd.nextInt(17)) }
    var b by remember { mutableStateOf(2 + rnd.nextInt(8)) }
    fun newSum() {
        plus = rnd.nextBoolean()
        if (plus) { a = 3 + rnd.nextInt(17); b = 2 + rnd.nextInt(8) } else { a = 10 + rnd.nextInt(16); b = 2 + rnd.nextInt(8) }
    }
    var sumTyped by remember { mutableStateOf("") }
    var typed by remember { mutableStateOf("") }
    var code by remember { mutableStateOf(newCaptcha()) }
    val answer = if (plus) a + b else a - b
    val ready = sumTyped.trim() == answer.toString() && typed.trim().equals(code, ignoreCase = true)
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().imePadding().background(Color.Black.copy(alpha = 0.7f)).clickable(interactionSource = noRipple, indication = null, onClick = onDismiss).mouseRoom(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(title, style = label(20, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(message, style = label(14, GColors.TabText))
            BasicText(t("1. Solve the sum", "১. যোগ-বিয়োগটি করুন"), style = label(13, GColors.Amber, FontWeight.Bold))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BasicText("$a ${if (plus) "+" else "\u2212"} $b =", style = label(24, GColors.TextPrimary, FontWeight.Bold))
                BasicTextField(
                    value = sumTyped, onValueChange = { sumTyped = it.filter { c -> c.isDigit() }.take(3) }, singleLine = true,
                    textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily),
                    cursorBrush = SolidColor(GColors.Amber),
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(horizontal = 16.dp),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                            if (sumTyped.isEmpty()) BasicText(t("Answer", "উত্তর"), modifier = Modifier.faint(true), maxLines = 1, style = label(16, GColors.TextPrimary))
                            inner()
                        }
                    },
                )
            }
            BasicText(t("2. Copy the picture code", "২. ছবির কোডটি লিখুন"), style = label(13, GColors.Amber, FontWeight.Bold))
            CaptchaPart(code, typed, { typed = it }, { code = newCaptcha(); typed = ""; newSum(); sumTyped = "" })
            StepButtons(onDismiss, ready, danger = false, text = confirmLabel, onClick = onConfirm)
        }
    }
}

/** Privacy policy, terms and the data-delete page open inside the app (full screen, with a back arrow) instead of another browser. */
object InAppWeb {
    var page by mutableStateOf<Pair<String, String>?>(null)

    fun open(title: String, url: String) { page = title to url }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppWebHost() {
    val p = InAppWeb.page ?: return
    Page(title = p.first, onBack = { InAppWeb.page = null }) {
        AndroidView(
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.WHITE)
                    // The pages are plain text pages: no scripts, no file access
                    settings.javaScriptEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.domStorageEnabled = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val u = request.url
                            val ours = u.scheme == "https" && (u.host.orEmpty() == "lantechbd.com" || u.host.orEmpty().endsWith(".lantechbd.com"))
                            if (ours) return false
                            // Anything else (mail, other sites) opens in the phone's own app
                            try { view.context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u.toString()))) } catch (ex: Exception) { /* no app can open it */ }
                            return true
                        }

                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                            if (request.isForMainFrame) {
                                view.loadDataWithBaseURL(null, "<html><body style=\"font-family:sans-serif;padding:24px;color:#333\"><p>" +
                                    t("Could not load the page. Check your internet and try again.", "পেজটি খোলা যায়নি। ইন্টারনেট দেখে আবার চেষ্টা করুন।") + "</p></body></html>", "text/html", "utf-8", null)
                            }
                        }
                    }
                    loadUrl(p.second)
                }
            },
            onRelease = { it.stopLoading(); it.destroy() },
        )
    }
}
