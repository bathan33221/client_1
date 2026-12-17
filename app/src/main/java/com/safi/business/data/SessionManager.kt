package com.safi.business.data

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("safi_secure_prefs", Context.MODE_PRIVATE)

    companion object {
        const val DEFAULT_BASE_URL = "http://fr-one.enzonic.com:26160/"
        const val DEFAULT_UPDATE_CHECK_INTERVAL_MS = 30L * 60L * 1000L // 30 minutes
    }

    var token: String?
        get() = prefs.getString("jwt_token", null)
        set(value) = prefs.edit().putString("jwt_token", value).apply()

    var baseUrl: String
        get() {
            val saved = prefs.getString("base_url", DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
            return if (saved.endsWith("/")) saved else "$saved/"
        }
        set(value) {
            val clean = value.trim().let { if (it.endsWith("/")) it else "$it/" }
            prefs.edit().putString("base_url", clean).apply()
        }

    var skippedVersionCode: Int
        get() = prefs.getInt("skipped_version_code", 0)
        set(value) = prefs.edit().putInt("skipped_version_code", value).apply()

    var lastUpdateCheckMs: Long
        get() = prefs.getLong("last_update_check_ms", 0L)
        set(value) = prefs.edit().putLong("last_update_check_ms", value).apply()

    fun shouldCheckForUpdate(intervalMs: Long = DEFAULT_UPDATE_CHECK_INTERVAL_MS): Boolean {
        val last = lastUpdateCheckMs
        if (last <= 0L) return true
        return (System.currentTimeMillis() - last) >= intervalMs
    }

    fun markUpdateChecked() {
        lastUpdateCheckMs = System.currentTimeMillis()
    }

    fun clearSession() {
        prefs.edit().remove("jwt_token").apply()
    }
}
