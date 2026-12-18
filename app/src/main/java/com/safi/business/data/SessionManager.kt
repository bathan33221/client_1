package com.safi.business.data

import android.content.Context
import android.content.SharedPreferences
import com.safi.business.BuildConfig

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("safi_client1_session", Context.MODE_PRIVATE)

    private val lockedBaseUrl: String
        get() {
            val raw = BuildConfig.API_BASE_URL.trim().ifEmpty { "http://sg38.enzonic.com:25518/" }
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

    var skippedVersionCode: Int
        get() = prefs.getInt(KEY_SKIPPED_VERSION, 0)
        set(value) {
            prefs.edit().putInt(KEY_SKIPPED_VERSION, value).apply()
        }

    fun shouldCheckForUpdate(minIntervalMs: Long = 6 * 60 * 60 * 1000L): Boolean {
        val lastCheck = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        return (System.currentTimeMillis() - lastCheck) >= minIntervalMs
    }

    fun markUpdateChecked(timestampMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, timestampMs).apply()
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
        private const val KEY_SKIPPED_VERSION = "skipped_version_code"
        private const val KEY_LAST_UPDATE_CHECK = "last_update_check"
    }
}
