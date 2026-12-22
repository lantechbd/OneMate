package com.lantechbd.onemate.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * v0.1.396: a search box whose text field IS the whole box. The icon, the hint and the clear button are drawn inside the
 * field, so a tap anywhere on the box is the field's own tap: it takes the cursor and opens the keyboard, also when the
 * field was already focused and the keyboard had been closed. No click handler stands between the finger and the field.
 * [modifier] gives the size, shape and colour of the box.
 */
@Composable
internal fun SearchBoxField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier,
    textStyle: TextStyle,
    hintStyle: TextStyle,
    iconTint: Color,
    iconSize: Dp = 18.dp,
    startPad: Dp = 14.dp,
    endPad: Dp = 8.dp,
    gap: Dp = 10.dp,
    showIcon: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = textStyle,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorBrush = SolidColor(GColors.Amber),
        modifier = if (focusRequester != null) modifier.focusRequester(focusRequester) else modifier,
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().padding(start = startPad, end = endPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                if (showIcon) SvgIcon(Icons.Search, iconSize, iconTint, 1.8f)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) BasicText(hint, maxLines = 1, style = hintStyle)
                    inner()
                }
                if (value.isNotEmpty()) Box(
                    Modifier.size(30.dp).clip(CircleShape).clickable { onChange("") },
                    contentAlignment = Alignment.Center,
                ) { SvgIcon(Icons.Close, 14.dp, GColors.TextSecondary, 2.2f) }
                trailing?.invoke()
            }
        },
    )
}
