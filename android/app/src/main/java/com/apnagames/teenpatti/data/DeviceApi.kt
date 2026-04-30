package com.apnagames.teenpatti.data

import android.util.Log
import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Registers / refreshes the device FCM push token with the server.
 *
 * Endpoint (JWT-protected):
 *   POST /v1/devices/register   body: { "token": "<fcm-token>" }
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object DeviceApi {

    private const val TAG = "DeviceApi"
    private val client get() = HttpClientProvider.client

    /**
     * Sends the current FCM token to the server so the player can receive
     * push notifications.  Silently ignores failures (non-critical path).
     */
    fun registerToken(token: String) {
        val jwt = AuthTokenStore.jwt ?: run {
            Log.d(TAG, "No JWT — skipping token registration")
            return
        }
        try {
            val body = JSONObject().put("token", token).toString()
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder()
                .url("${BackendConfig.httpUrl()}/v1/devices/register")
                .addHeader("Authorization", "Bearer $jwt")
                .post(body)
                .build()

            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    Log.i(TAG, "FCM token registered with server")
                } else {
                    Log.w(TAG, "Server rejected token registration: HTTP ${resp.code}")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Token registration failed (non-fatal): ${e.message}")
        }
    }
}
