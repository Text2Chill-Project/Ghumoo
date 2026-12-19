package org.kashi.ghumoo

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
expect fun getCurrentTimestamp(): Long
expect fun getFormattedDate(): String
expect fun generateUuid(): String
