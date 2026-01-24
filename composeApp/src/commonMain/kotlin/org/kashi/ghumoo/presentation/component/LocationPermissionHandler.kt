package org.kashi.ghumoo.presentation.component

import androidx.compose.runtime.Composable

@Composable
expect fun LocationPermissionHandler(
    onPermissionResult: (Boolean) -> Unit
)