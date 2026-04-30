package com.apnagames.teenpatti.data.integrity

import android.content.Context
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityTokenRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Thin wrapper around the Google Play Integrity API.
 *
 * At login time the client requests a signed integrity token from Google Play.
 * The token is sent to the server alongside the auth request; the server calls
 * Google's decodeIntegrityToken API to verify device/app health.
 *
 * Returns **null** on any error (Play Store not available, device offline, etc.).
 * This is intentional fail-open behaviour — a Play Store outage should never
 * prevent a legitimate user from logging in. The server treats a missing token
 * as "unverified but allowed" in log mode and blocks only tampered devices in
 * block mode.
 */
object PlayIntegrityClient {

    /**
     * Requests a Play Integrity token for the current login attempt.
     *
     * The nonce includes a random UUID + timestamp so each token is unique
     * and replay-resistant. The server receives the nonce embedded inside the
     * signed token payload returned by Google.
     *
     * Must be called from a coroutine (suspends on the IO dispatcher).
     */
    suspend fun getToken(context: Context): String? = withContext(Dispatchers.IO) {
        runCatching {
            val nonce = UUID.randomUUID().toString() + System.currentTimeMillis()
            IntegrityManagerFactory
                .create(context.applicationContext)
                .requestIntegrityToken(
                    IntegrityTokenRequest.builder()
                        .setNonce(nonce)
                        .build()
                )
                .await()
                .token()
        }.getOrNull()
    }
}
