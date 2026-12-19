package org.kashi.ghumoo.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
actual fun LocationPermissionHandler(
    onPermissionResult: (Boolean) -> Unit
) {
    // iOS handles permissions automatically in the location service.
    // Report from an effect, not during composition, so callers can safely update state.
    LaunchedEffect(Unit) { onPermissionResult(true) }
}
