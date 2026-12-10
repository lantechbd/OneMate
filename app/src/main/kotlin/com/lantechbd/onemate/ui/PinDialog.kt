package com.lantechbd.onemate.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** PIN length limits shared by all PIN screens. */
const val PIN_MIN = 4
const val PIN_MAX = 6

/** What is wrong with a newly chosen PIN (too short, or typed differently the second time), or null when it can be saved. */
internal fun newPinError(pin: String, confirm: String): String? = when {
    pin.length < PIN_MIN -> t("PIN must have at least $PIN_MIN digits.", "পিনে কমপক্ষে $PIN_MIN সংখ্যা লাগবে।")
    pin != confirm -> t("The two PINs do not match.", "দুটি পিন মেলেনি।")
    else -> null
}

private fun pinLabel(size: Int, color: Color = GColors.TextSecondary, weight: FontWeight = FontWeight.Normal) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight, fontFamily = InterFamily)

/**
 * Dialog that asks for a PIN. With [confirmField] it shows a second field ("repeat PIN") for
 * creating a new PIN. [error] is shown in red under the fields; [extra] is an optional link row.
 */
@Composable
fun PinDialog(
    title: String,
    message: String,
    submitLabel: String,
    confirmField: Boolean,
    error: String?,
    onSubmit: (pin: String, confirm: String) -> Unit,
    onDismiss: () -> Unit,
    extra: (@Composable () -> Unit)? = null,
    sideAction: (@Composable () -> Unit)? = null,
) {
    val noRipple = remember { MutableInteractionSource() }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(interactionSource = noRipple, indication = null, onClick = onDismiss).mouseRoom(),
        // The card sits right on top of the keyboard, so Continue and the fingerprint button are easy to reach with one hand
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .padding(start = 12.dp, end = 12.dp, bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GColors.Surface)
                .clickable(interactionSource = noRipple, indication = null, onClick = {}).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(title, style = pinLabel(19, GColors.TextPrimary, FontWeight.SemiBold))
            BasicText(message, style = pinLabel(14, GColors.TabText))
            PinField(pin, t("PIN", "পিন"), Modifier.focusRequester(focus)) { pin = it }
            if (confirmField) PinField(confirm, t("Repeat PIN", "আবার পিন লিখুন"), Modifier) { confirm = it }
            if (error != null) BasicText(error, style = pinLabel(13, Color(0xFFFF6B5E)))
            extra?.invoke()
            // Optional big round action (fingerprint / face) at the right, just above the buttons
            if (sideAction != null) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { sideAction() }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { BasicText(t("Cancel", "বাতিল"), style = pinLabel(15, GColors.TextPrimary, FontWeight.Medium)) }
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(GColors.Amber)
                        .clickable { onSubmit(pin, confirm) },
                    contentAlignment = Alignment.Center,
                ) { BasicText(submitLabel, style = pinLabel(15, GColors.Ink, FontWeight.SemiBold)) }
            }
        }
    }
}

@Composable
private fun PinField(value: String, hint: String, modifier: Modifier, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(PIN_MAX)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        textStyle = TextStyle(color = GColors.TextPrimary, fontSize = 22.sp, fontFamily = MonoFamily, letterSpacing = 6.sp),
        cursorBrush = SolidColor(GColors.Amber),
        modifier = modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp)).background(GColors.SurfaceHigh).padding(horizontal = 16.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) BasicText(hint, style = pinLabel(15, GColors.TabText))
                inner()
            }
        },
    )
}
