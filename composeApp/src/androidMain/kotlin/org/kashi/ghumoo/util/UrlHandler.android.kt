package org.kashi.ghumoo.util

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun openUrl(url: String) {
    val context = LocalContext.current
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        // No browser or maps app installed: tell the user instead of crashing.
        Toast.makeText(context, "No app found to open maps", Toast.LENGTH_SHORT).show()
    }
}
