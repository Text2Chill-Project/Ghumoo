package org.kashi.ghumoo.service

expect class LocalStorage() {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}
