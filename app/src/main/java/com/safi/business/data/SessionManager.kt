package com.safi.business.data

import android.content.Context
import android.content.SharedPreferences
import com.safi.business.BuildConfig

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("safi_client1_session", Context.MODE_PRIVATE)

    private val lockedBaseUrl: String
        get() {
            val raw = BuildConfig.API_BASE_URL.trim().ifEmpty { "https://sg38.enzonic.com/" }
            return if (raw.endsWith("/")) raw else "$raw/"
        }

    init {
        val current = prefs.getString(KEY_BASE_URL, null)
        if (current != lockedBaseUrl) {
            prefs.edit()
                .putString(KEY_BASE_URL, lockedBaseUrl)
                .remove(KEY_TOKEN)
                .apply()
        }
    }

    var baseUrl: String
        get() = lockedBaseUrl
        set(value) {
            val normalized = value.trim().ifEmpty { lockedBaseUrl }
                .let { if (it.endsWith("/")) it else "$it/" }
            prefs.edit().putString(KEY_BASE_URL, normalized).apply()
        }

    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(value) {
            if (value.isNullOrBlank()) {
                prefs.edit().remove(KEY_TOKEN).apply()
            } else {
                prefs.edit().putString(KEY_TOKEN, value).apply()
            }
        }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .putString(KEY_BASE_URL, lockedBaseUrl)
            .apply()
    }

    companion object {
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_TOKEN = "auth_token"
    }
}
