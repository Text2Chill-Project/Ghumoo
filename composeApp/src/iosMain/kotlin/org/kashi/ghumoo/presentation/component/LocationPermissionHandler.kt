package org.kashi.ghumoo.presentation.component

import androidx.compose.runtime.Composable

@Composable
actual fun LocationPermissionHandler(
    onPermissionResult: (Boolean) -> Unit
) {
    // iOS handles permissions automatically in the location service
    onPermissionResult(true)
}