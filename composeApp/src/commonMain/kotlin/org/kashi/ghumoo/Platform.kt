package org.kashi.ghumoo

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform