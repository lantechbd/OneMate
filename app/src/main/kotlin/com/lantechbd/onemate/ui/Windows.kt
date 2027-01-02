package com.lantechbd.onemate.ui

import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuDropdownProvider
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/*
 * v0.1.454.1: every dialog, menu and keypad that lies above a page opens through the functions of this file.
 *
 * All pages sit inside one SelectionContainer (MainActivity), so any text can be copied by holding a finger on it. A dialog or a
 * pop-up is composed by its page, but it is a window of its own. Two things of the page's container reached into it and closed the
 * app with "layouts are not part of the same hierarchy":
 *  1. The texts of the window joined the page's selection. The next time a finger was held on a text, the texts of both windows were
 *     sorted by their place, which is not possible across windows.
 *  2. The copy and paste bar of a text box in a dialog was placed by the page's container, again across windows.
 * Here a window keeps out of the page's selection, and its text boxes bring their own copy and paste bar.
 *
 * Do not call androidx.compose.ui.window.Dialog or Popup anywhere else (WindowsTest looks for it).
 */

/** What is shown inside a window of its own. */
@Composable
private fun OwnWindow(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalTextContextMenuToolbarProvider provides null,
        LocalTextContextMenuDropdownProvider provides null,
    ) { DisableSelection(content) }
}

/** A dialog above the page. */
@Composable
internal fun AppDialog(onDismissRequest: () -> Unit, properties: DialogProperties = DialogProperties(), content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) { OwnWindow(content) }
}

/** A menu, tip or keypad above the page, placed by [popupPositionProvider]. */
@Composable
internal fun AppPopup(
    popupPositionProvider: PopupPositionProvider, onDismissRequest: (() -> Unit)? = null, properties: PopupProperties = PopupProperties(),
    content: @Composable () -> Unit,
) {
    Popup(popupPositionProvider = popupPositionProvider, onDismissRequest = onDismissRequest, properties = properties) { OwnWindow(content) }
}

/** A menu, tip or keypad above the page, placed by [alignment] and [offset]. */
@Composable
internal fun AppPopup(
    alignment: Alignment = Alignment.TopStart, offset: IntOffset = IntOffset(0, 0), onDismissRequest: (() -> Unit)? = null,
    properties: PopupProperties = PopupProperties(), content: @Composable () -> Unit,
) {
    Popup(alignment = alignment, offset = offset, onDismissRequest = onDismissRequest, properties = properties) { OwnWindow(content) }
}
