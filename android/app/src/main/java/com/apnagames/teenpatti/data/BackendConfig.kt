package com.apnagames.teenpatti.data

import android.content.Context

/**
 * Backend endpoints for PvP mode.
 *
 * Physical device via USB (recommended for dev):
 *   1. Run: adb reverse tcp:8080 tcp:8080
 *   2. Keep DEFAULT_BASE_HTTP_URL = "http://localhost:8080"
 *
 * Android emulator: change to "http://10.0.2.2:8080"
 * Physical device on same Wi-Fi (no USB): change to your laptop LAN IP, e.g. "http://192.168.29.75:8080"
 *   (may require disabling AP isolation on your router)
 */
object BackendConfig {
    private const val DEFAULT_BASE_HTTP_URL: String = "http://localhost:8080"
    private const val PREFS_NAME = "backend_config"
    private const val KEY_BASE_HTTP_URL = "base_http_url"

    @Volatile
    private var initialized = false
    private var baseHttpUrl: String = DEFAULT_BASE_HTTP_URL
    private var appContext: Context? = null

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_BASE_HTTP_URL, DEFAULT_BASE_HTTP_URL).orEmpty()
        baseHttpUrl = normalize(stored)
        initialized = true
    }

    fun httpUrl(): String = baseHttpUrl

    fun wsUrl(): String = when {
        baseHttpUrl.startsWith("https://") -> baseHttpUrl.replace("https://", "wss://")
        baseHttpUrl.startsWith("http://") -> baseHttpUrl.replace("http://", "ws://")
        else -> "ws://$baseHttpUrl"
    }

    fun updateHttpUrl(input: String): String {
        val normalized = normalize(input)
        baseHttpUrl = normalized
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_BASE_HTTP_URL, normalized)
            ?.apply()
        return normalized
    }

    /**
     * Dev-only fallback candidates used when the configured host is unreachable.
     * Order matters: we prefer the currently configured value first.
     */
    fun devFallbackHttpUrls(): List<String> {
        val current = normalize(baseHttpUrl)
        val out = linkedSetOf<String>()
        out += current
        // USB + adb reverse
        out += "http://localhost:8080"
        out += "http://127.0.0.1:8080"
        // Android emulator host loopback
        out += "http://10.0.2.2:8080"
        return out.toList()
    }

    private fun normalize(input: String): String {
        val trimmed = input.trim().removeSuffix("/")
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return withScheme.ifBlank { DEFAULT_BASE_HTTP_URL }
    }
}
