package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the persona endpoints.
 *
 * Endpoints (all JWT-protected):
 *   GET  /v1/persona/state     — current persona, config, pending transition
 *   POST /v1/persona/refresh   — force re-evaluation (e.g. after level change)
 *
 * All calls are blocking — always invoke from an IO coroutine dispatcher.
 */
object PersonaApi {

    private val client get() = HttpClientProvider.client

    // ── Result data classes ────────────────────────────────────────────────────

    data class PersonaConfig(
        val personaType: String,
        val configVersion: Long,
        val levelMin: Int,
        val levelMax: Int,
        val rewardMultiplier: Double,
        val welcomeMultiplier: Double,
        val streakMultiplier: Double,
        val piggyBankMultiplier: Double,
        val effectiveAt: String
    )

    data class PlayerPersona(
        val personaType: String,
        val configVersion: Long,
        val assignedAt: String,
        val levelAtAssignment: Int
    )

    data class PersonaTransition(
        val id: Long,
        val fromPersona: String,
        val toPersona: String,
        val triggeredBy: String,
        val effectiveAt: String,
        val status: String,
        val applyMode: String,
        val notes: String
    )

    data class PersonaState(
        val playerId: String,
        val level: Int,
        val current: PlayerPersona,
        val currentConfig: PersonaConfig?,
        val pendingTransition: PersonaTransition?,
        val shopPersonaType: String,
        val appliedCount: Int,
        val evaluatedAt: String
    )

    // ── API calls ──────────────────────────────────────────────────────────────

    /**
     * Fetches the player's full persona state.
     * Returns null when unauthenticated or on any network/server error.
     */
    fun fetchState(forceRefresh: Boolean = false): PersonaState? {
        val token = AuthTokenStore.jwt ?: return null
        val url = "${BackendConfig.httpUrl()}/v1/persona/state" +
            if (forceRefresh) "?refresh=true" else ""
        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()
        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                parseState(JSONObject(resp.body?.string().orEmpty()))
            }
        } catch (_: Exception) { null }
    }

    /**
     * Forces a persona re-evaluation on the server.
     * Returns the updated state, or null on error.
     */
    fun refresh(): PersonaState? {
        val token = AuthTokenStore.jwt ?: return null
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/persona/refresh")
            .post("".toByteArray().toRequestBody())
            .addHeader("Authorization", "Bearer $token")
            .build()
        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                parseState(JSONObject(resp.body?.string().orEmpty()))
            }
        } catch (_: Exception) { null }
    }

    // ── Parsing ────────────────────────────────────────────────────────────────

    private fun parseState(root: JSONObject): PersonaState {
        val currentObj = root.optJSONObject("current") ?: JSONObject()
        val cfgObj     = root.optJSONObject("current_config")
        val txObj      = root.optJSONObject("pending_transition")
        return PersonaState(
            playerId     = root.optString("player_id", ""),
            level        = root.optInt("level", 0),
            current      = parsePlayerPersona(currentObj),
            currentConfig = cfgObj?.let { parseConfig(it) },
            pendingTransition = txObj?.let { parseTx(it) },
            shopPersonaType  = root.optString("shop_persona_type", ""),
            appliedCount     = root.optInt("applied_transition_count", 0),
            evaluatedAt      = root.optString("evaluated_at", "")
        )
    }

    private fun parsePlayerPersona(o: JSONObject) = PlayerPersona(
        personaType        = o.optString("persona_type", "BRONZE"),
        configVersion      = o.optLong("config_version", 0L),
        assignedAt         = o.optString("assigned_at", ""),
        levelAtAssignment  = o.optInt("level_at_assignment", 0)
    )

    private fun parseConfig(o: JSONObject) = PersonaConfig(
        personaType         = o.optString("persona_type", "BRONZE"),
        configVersion       = o.optLong("config_version", 0L),
        levelMin            = o.optInt("level_min", 0),
        levelMax            = o.optInt("level_max", 0),
        rewardMultiplier    = o.optDouble("reward_multiplier", 1.0),
        welcomeMultiplier   = o.optDouble("welcome_multiplier", 1.0),
        streakMultiplier    = o.optDouble("streak_multiplier", 1.0),
        piggyBankMultiplier = o.optDouble("piggy_bank_multiplier", 1.0),
        effectiveAt         = o.optString("effective_at", "")
    )

    private fun parseTx(o: JSONObject) = PersonaTransition(
        id           = o.optLong("id", 0L),
        fromPersona  = o.optString("from_persona", ""),
        toPersona    = o.optString("to_persona", ""),
        triggeredBy  = o.optString("triggered_by", ""),
        effectiveAt  = o.optString("effective_at", ""),
        status       = o.optString("status", "PENDING"),
        applyMode    = o.optString("apply_mode", "DEFERRED"),
        notes        = o.optString("notes", "")
    )
}
