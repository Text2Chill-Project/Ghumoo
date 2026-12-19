package org.kashi.ghumoo

import android.os.Build
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()
actual fun getCurrentTimestamp(): Long = System.currentTimeMillis()
actual fun getFormattedDate(): String = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
actual fun generateUuid(): String = UUID.randomUUID().toString()
