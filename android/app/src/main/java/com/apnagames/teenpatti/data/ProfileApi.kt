package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

object ProfileApi {

    data class MyProfile(
        val playerId: String,
        val playerTag: String,
        val displayName: String,
        val avatarId: String,
        val country: String,
        val bio: String,
        val updatedAtMs: Long
    )

    private val client get() = HttpClientProvider.client

    /** GET /v1/profile/me — returns the authenticated player's persisted profile. */
    fun fetchMyProfile(): MyProfile {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/profile/me")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: fetch profile failed")
            return parseProfile(resp.body?.string().orEmpty())
        }
    }

    /**
     * PATCH /v1/profile/me — updates only non-null fields.
     * Returns the saved profile.
     */
    fun patchMyProfile(
        displayName: String? = null,
        avatarId: String? = null,
        country: String? = null,
        bio: String? = null
    ): MyProfile {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val body = JSONObject()
        if (displayName != null) body.put("display_name", displayName)
        if (avatarId    != null) body.put("avatar_id", avatarId)
        if (country     != null) body.put("country", country)
        if (bio         != null) body.put("bio", bio)
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/profile/me")
            .addHeader("Authorization", "Bearer $token")
            .method("PATCH", body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: patch profile failed")
            return parseProfile(resp.body?.string().orEmpty())
        }
    }

    private fun parseProfile(json: String): MyProfile {
        val root = JSONObject(json)
        return MyProfile(
            playerId    = root.optString("player_id", ""),
            playerTag   = root.optString("player_tag", ""),
            displayName = root.optString("display_name", ""),
            avatarId    = root.optString("avatar_id", "0"),
            country     = root.optString("country", "IN"),
            bio         = root.optString("bio", ""),
            updatedAtMs = root.optLong("updated_at_ms", 0L)
        )
    }
}
