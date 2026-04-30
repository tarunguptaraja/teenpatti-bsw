package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the wallet endpoint.
 *
 * Endpoints (JWT-protected):
 *   GET  /v1/wallet   — player's current balances (chips, gems, boot)
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object WalletApi {

    private val client get() = HttpClientProvider.client
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private const val legacyDefaultChips = 100_000L

    // ── Data classes ──────────────────────────────────────────────────────────

    data class WalletResult(
        val chips: Long,
        val gems: Long,
        val boot: Long
    )

    data class WalletTransaction(
        val id: Long,
        val currencyCode: String,
        val txnType: String,      // "credit" | "debit"
        val amount: Long,
        val balanceBefore: Long,
        val balanceAfter: Long,
        val sourceType: String,
        val sourceId: String,
        val createdAt: String
    )

    data class TransactionPage(
        val transactions: List<WalletTransaction>,
        val hasMore: Boolean,
        val nextCursor: Long
    )

    // ── API calls ─────────────────────────────────────────────────────────────

    /**
     * Fetches the authenticated player's current wallet balances.
     *
     * Parses the `balances` array from `GET /v1/wallet`:
     * ```json
     * { "balances": [
     *     { "currencyCode": "boot",  "balance": 0 },
     *     { "currencyCode": "chips", "balance": 12500 },
     *     { "currencyCode": "gems",  "balance": 850 }
     * ], "serverTime": "..." }
     * ```
     */
    fun fetchWallet(): WalletResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val baseUrl = BackendConfig.httpUrl().trimEnd('/')
        val request = Request.Builder()
            .url("$baseUrl/v1/wallet")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        return runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                parseWalletResult(resp.body?.string().orEmpty())
            }
        }.getOrElse {
            // Fallback for dev mode when SQL wallet service is disabled:
            // use legacy profile currency endpoint so HomeHub/Profile still reflect chips.
            fetchWalletFromLegacyProfile(baseUrl, token)
        }
    }

    /**
     * Fetches the last [limit] wallet transactions, newest first.
     * Pass [beforeId] > 0 to page to older records.
     *
     * GET /v1/wallet/transactions?limit=20&before=<id>
     */
    fun fetchTransactions(limit: Int = 20, beforeId: Long = 0L): TransactionPage {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }

        val urlBuilder = StringBuilder("${BackendConfig.httpUrl()}/v1/wallet/transactions?limit=$limit")
        if (beforeId > 0L) urlBuilder.append("&before=$beforeId")

        val request = Request.Builder()
            .url(urlBuilder.toString())
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: transactions failed")
            val root = JSONObject(resp.body?.string().orEmpty())
            val arr  = root.optJSONArray("transactions")
            val hasMore = root.optBoolean("hasMore", false)
            val nextCursor = root.optLong("nextCursor", 0L)

            val txns = mutableListOf<WalletTransaction>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    txns += WalletTransaction(
                        id            = o.optLong("id", 0L),
                        currencyCode  = o.optString("currencyCode"),
                        txnType       = o.optString("txnType"),
                        amount        = o.optLong("amount", 0L),
                        balanceBefore = o.optLong("balanceBefore", 0L),
                        balanceAfter  = o.optLong("balanceAfter", 0L),
                        sourceType    = o.optString("sourceType"),
                        sourceId      = o.optString("sourceId"),
                        createdAt     = o.optString("createdAt")
                    )
                }
            }
            return TransactionPage(transactions = txns, hasMore = hasMore, nextCursor = nextCursor)
        }
    }

    private fun parseWalletResult(body: String): WalletResult {
        return parseWalletLike(JSONObject(body))
    }

    private fun fetchWalletFromLegacyProfile(baseUrl: String, token: String): WalletResult {
        val userId = requireNotNull(AuthTokenStore.userId) { "Not authenticated" }
        val primary = getLegacyProfileWallet(baseUrl, token, userId)
        if (primary != null) return primary

        // Missing profile row in dev mode: create a minimal profile and retry once.
        upsertLegacyProfile(baseUrl, token, userId)
        return getLegacyProfileWallet(baseUrl, token, userId)
            ?: WalletResult(chips = legacyDefaultChips, gems = 0L, boot = 0L)
    }

    private fun getLegacyProfileWallet(baseUrl: String, token: String, userId: String): WalletResult? {
        val request = Request.Builder()
            .url("$baseUrl/v1/users/$userId")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (resp.isSuccessful) {
                return parseWalletLike(JSONObject(body))
            }
            if (resp.code == 404) return null
            error("HTTP ${resp.code}: legacy profile wallet failed")
        }
    }

    private fun upsertLegacyProfile(baseUrl: String, token: String, userId: String) {
        val payload = JSONObject()
            .put("user_id", userId)
            .put("display_name", userId.take(10))
        val request = Request.Builder()
            .url("$baseUrl/v1/users")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: legacy profile upsert failed")
        }
    }

    private fun parseWalletLike(json: JSONObject): WalletResult {
        var chips = 0L
        var gems = 0L
        var boot = 0L

        val balances = json.optJSONArray("balances")
        if (balances != null) {
            for (i in 0 until balances.length()) {
                val item = balances.optJSONObject(i) ?: continue
                val code = item.optString("currencyCode")
                    .ifBlank { item.optString("currency_code") }
                    .trim()
                    .lowercase()
                val amount = jsonLong(item, "balance", "amount", "value")
                when (code) {
                    "chips", "coins", "coin" -> chips = amount
                    "gems", "gem" -> gems = amount
                    "boot" -> boot = amount
                }
            }
        }

        if (chips == 0L && gems == 0L && boot == 0L) {
            chips = jsonLong(json, "chips", "coins", "coin_balance", "currency", "balance_chips")
            gems = jsonLong(json, "gems", "gem_balance", "balance_gems")
            boot = jsonLong(json, "boot", "balance_boot")
        }

        if (chips == 0L && gems == 0L && boot == 0L) {
            val walletObj = json.optJSONObject("wallet")
            if (walletObj != null) {
                chips = jsonLong(walletObj, "chips", "coins", "currency")
                gems = jsonLong(walletObj, "gems")
                boot = jsonLong(walletObj, "boot")
            }
        }

        return WalletResult(chips = chips, gems = gems, boot = boot)
    }

    private fun jsonLong(json: JSONObject, vararg keys: String): Long {
        for (key in keys) {
            if (!json.has(key)) continue
            val asLong = json.optLong(key, Long.MIN_VALUE)
            if (asLong != Long.MIN_VALUE) return asLong
            val asString = json.optString(key)
            asString.toLongOrNull()?.let { return it }
        }
        return 0L
    }
}
