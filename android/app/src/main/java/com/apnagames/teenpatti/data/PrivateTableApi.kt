package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for private (invite-only) tables.
 *
 * Endpoints (JWT-protected):
 *   POST /v1/private-tables            — create a new private table
 *   POST /v1/private-tables/join       — join by 6-char code
 *   POST /v1/private-tables/{id}/start — host starts the game
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object PrivateTableApi {

    private val client get() = HttpClientProvider.client
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    data class CreateResult(
        val tableId: String,
        val joinCode: String,
        val tableJson: JSONObject
    )

    data class JoinResult(
        val tableId: String,
        val joinCode: String,
        val tableJson: JSONObject
    )

    /**
     * Create a new private table with the given boot amount.
     * Returns the table ID, join code, and raw table snapshot.
     */
    fun createTable(bootAmount: Long): CreateResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val body = JSONObject().apply {
            put("boot_amount", bootAmount)
        }.toString().toRequestBody(jsonMedia)

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/private-tables")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: create private table failed")
            val root = JSONObject(resp.body?.string().orEmpty())
            val table = root.optJSONObject("table") ?: error("No table in create-private-table response")
            val tableId = table.optString("table_id").ifBlank { table.optString("id") }
                .ifBlank { error("No table_id in create-private-table response") }
            val joinCode = root.optString("join_code").ifBlank { table.optString("join_code") }
                .ifBlank { error("No join_code in create-private-table response") }
            return CreateResult(tableId = tableId, joinCode = joinCode, tableJson = table)
        }
    }

    /**
     * Join a private table by its 6-character invite code.
     * Returns the table ID, join code, and raw table snapshot.
     */
    fun joinByCode(code: String): JoinResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val body = JSONObject().apply {
            put("join_code", code.uppercase().trim())
        }.toString().toRequestBody(jsonMedia)

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/private-tables/join")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: join private table failed")
            val root = JSONObject(resp.body?.string().orEmpty())
            val table = root.optJSONObject("table") ?: error("No table in join-private-table response")
            val tableId = table.optString("table_id").ifBlank { table.optString("id") }
                .ifBlank { error("No table_id in join-private-table response") }
            val joinCode = root.optString("join_code").ifBlank { table.optString("join_code") }
                .ifBlank { code.uppercase().trim() }
            return JoinResult(tableId = tableId, joinCode = joinCode, tableJson = table)
        }
    }

    /**
     * Host starts the private table (transitions game from lobby to BETTING).
     */
    fun startTable(tableId: String) {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val body = "{}".toRequestBody(jsonMedia)

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/private-tables/$tableId/start")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: start private table failed")
        }
    }
}
