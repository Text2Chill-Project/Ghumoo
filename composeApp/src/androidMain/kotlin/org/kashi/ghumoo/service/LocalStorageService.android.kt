package org.kashi.ghumoo.service

import android.content.Context
import android.content.SharedPreferences

private var storageContext: Context? = null

fun initLocalStorage(context: Context) {
    storageContext = context.applicationContext
}

actual class LocalStorage {
    private val prefs: SharedPreferences? by lazy {
        storageContext?.getSharedPreferences("ghumoo_local_db", Context.MODE_PRIVATE)
    }

    actual fun getString(key: String): String? {
        return prefs?.getString(key, null)
    }

    actual fun putString(key: String, value: String) {
        prefs?.edit()?.putString(key, value)?.apply()
    }

    actual fun remove(key: String) {
        prefs?.edit()?.remove(key)?.apply()
    }
}
