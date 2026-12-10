package com.lantechbd.onemate.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.lantechbd.onemate.data.Geo

/**
 * Keeps the approximate position fresh while the app is open, but only when the user has switched on
 * "Save place with records" (Account page) and allowed the approximate location permission.
 * It never asks for a permission by itself: the switch and its disclosure live on the Account page.
 */
@Composable
fun PlaceStampRefresher() {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(tick) {
        if (Geo.enabled && Geo.hasPermission(context)) {
            Geo.refresh(context)
            UiSettings.applyCountry(context, Geo.countryCode(context))
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
}
