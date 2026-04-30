package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the server-authoritative auto-join matchmaking endpoint.
 *
 * Endpoint (JWT-protected):
 *   POST /v1/match/auto-join
 *     Server picks the highest eligible bet-room tier based on player's chip
 *     balance (chips ÷ 7), seats the player, and returns the table snapshot.
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object AutoJoinApi {

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val client get() = HttpClientProvider.client

    enum class FailureType {
        NOT_ELIGIBLE,
        UNAUTHORIZED,
        SERVICE_UNAVAILABLE,
        NETWORK,
        UNKNOWN
    }

    class AutoJoinFailureException(
        val type: FailureType,
        val minChipsRequired: Long? = null,
        val currentChips: Long? = null,
        message: String
    ) : IllegalStateException(message)

    // ── Result ────────────────────────────────────────────────────────────────

    data class AutoJoinResult(
        val tierId: String,
        val bootAmount: Long,
        val tableId: String,
        val buyInAmount: Long,
        /** Full table snapshot JSON — passed directly to OnlineGameEngine.applySnapshot() */
        val tableSnapshot: JSONObject?
    )

    // ── API call ──────────────────────────────────────────────────────────────

    /**
     * Asks the server to place this player at the best-fit table.
     *
     * Throws on network / auth / eligibility failure.
     * Clients should catch [Exception] and show "insufficient chips" when the
     * server returns a 409 NOT_ELIGIBLE error.
     */
    /**
     * [variation] — game mode to match into: "classic", "ak47", or "muflis".
     * Server filters bet-room tiers to only those matching the requested variation,
     * then picks the highest tier the player's chip balance supports.
     */
    fun autoJoin(variation: String = "classic"): AutoJoinResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val body = """{"variation":"$variation"}""".toRequestBody(JSON_MEDIA)

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/match/auto-join")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()

        try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val parsed = runCatching { JSONObject(body) }.getOrNull()
                    val err = parsed?.optJSONObject("error")
                    val code = err?.optString("code").orEmpty()
                    val minRequired = err
                        ?.optLong("min_chips_required")
                        ?.takeIf { it > 0L }
                    val chips = err
                        ?.optLong("chips")
                        ?.takeIf { it >= 0L }

                    when {
                        code.equals("NOT_ELIGIBLE", ignoreCase = true) ->
                            throw AutoJoinFailureException(
                                type = FailureType.NOT_ELIGIBLE,
                                minChipsRequired = minRequired,
                                currentChips = chips,
                                message = "NOT_ELIGIBLE"
                            )
                        resp.code == 401 || code.equals("UNAUTHORIZED", ignoreCase = true) ->
                            throw AutoJoinFailureException(
                                type = FailureType.UNAUTHORIZED,
                                message = "UNAUTHORIZED"
                            )
                        resp.code == 503 || code.equals("SERVICE_UNAVAILABLE", ignoreCase = true) ->
                            throw AutoJoinFailureException(
                                type = FailureType.SERVICE_UNAVAILABLE,
                                message = "SERVICE_UNAVAILABLE"
                            )
                        else ->
                            throw AutoJoinFailureException(
                                type = FailureType.UNKNOWN,
                                message = "HTTP ${resp.code}: auto-join failed"
                            )
                    }
                }
                val root = JSONObject(resp.body?.string().orEmpty())
                return AutoJoinResult(
                    tierId        = root.optString("tierId"),
                    bootAmount    = root.optLong("bootAmount", 100L),
                    tableId       = root.optString("tableId"),
                    buyInAmount   = root.optLong("buyInAmount", 5000L),
                    tableSnapshot = root.optJSONObject("table")
                )
            }
        } catch (e: AutoJoinFailureException) {
            throw e
        } catch (e: Exception) {
            throw AutoJoinFailureException(
                type = FailureType.NETWORK,
                message = e.message ?: "network error"
            )
        }
    }
}
