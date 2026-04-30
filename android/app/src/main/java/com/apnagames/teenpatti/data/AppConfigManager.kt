package com.apnagames.teenpatti.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

/**
 * Fetches app-wide configuration from the backend, including the force-upgrade
 * version gate. All network errors are swallowed and safe defaults are returned
 * so a server outage never blocks users from running the current version.
 */
object AppConfigManager {

    data class AppConfig(
        /** Minimum Android versionCode required to run. 0 = no restriction. */
        val minVersionCode: Int = 0,
        /** Play Store URL to redirect the user to when force-upgrade is triggered. */
        val storeUrl: String = "",
        /** Human-readable message shown in the force-upgrade dialog. */
        val forceUpdateMessage: String = "A new version is required to continue playing. Please update the app."
    )

    private val client get() = HttpClientProvider.client

    /**
     * Fetches [AppConfig] from GET /v1/liveops/config.
     * Returns [AppConfig] with defaults on any error (fail-open).
     */
    suspend fun fetch(): AppConfig = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("${BackendConfig.httpUrl()}/v1/liveops/config")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching AppConfig()
                val body = response.body?.string() ?: return@runCatching AppConfig()
                val root = JSONObject(body)
                val cfg = root.optJSONObject("appConfig") ?: return@runCatching AppConfig()
                AppConfig(
                    minVersionCode   = cfg.optInt("minVersionCode", 0),
                    storeUrl         = cfg.optString("storeUrl", ""),
                    forceUpdateMessage = cfg.optString("forceUpdateMessage",
                        "A new version is required to continue playing. Please update the app.")
                )
            }
        }.getOrDefault(AppConfig())
    }
}
