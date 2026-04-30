package com.apnagames.teenpatti.data.analytics

import android.util.Log
import com.apnagames.teenpatti.data.BackendConfig
import com.apnagames.teenpatti.data.HttpClientProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Lightweight fire-and-forget analytics client that supplements Firebase Analytics
 * with server-side event ingestion for business-intelligence dashboards.
 *
 * Events are buffered locally and flushed automatically:
 *   • When the buffer reaches [MAX_BATCH] events, OR
 *   • Every [FLUSH_INTERVAL_MS] milliseconds
 *
 * All network I/O runs on a background coroutine — callers are never blocked.
 * Failures are silently swallowed so analytics never affects the game experience.
 *
 * Usage:
 *   ServerAnalyticsClient.track("lifecycle.app_open")
 *   ServerAnalyticsClient.track("economy.offer.shown", mapOf("offer_id" to "vip_pack"))
 */
object ServerAnalyticsClient {

    private const val TAG = "ServerAnalytics"
    private const val MAX_BATCH = 20
    private const val FLUSH_INTERVAL_MS = 30_000L
    private const val ENDPOINT = "/v1/analytics/events"

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val channel = Channel<ClientEvent>(capacity = 500)
    private var flushJob: Job? = null

    /** Stored session ID shared across all events in one app session. */
    @Volatile
    var sessionId: String = newSessionId()
        private set

    init {
        startFlushLoop()
    }

    // ── Public API ─────────────────────────────────────────────────────────────

    /**
     * Enqueues a named event to be batched and sent to the server.
     * Returns immediately — never blocks.
     *
     * @param eventType  Dot-namespaced event name (e.g. "lifecycle.app_open").
     * @param payload    Optional key/value map serialised as the event payload.
     */
    fun track(eventType: String, payload: Map<String, Any?> = emptyMap()) {
        val event = ClientEvent(
            eventType = eventType,
            sessionId = sessionId,
            occurredAt = Instant.now().toString(),
            payload = payload
        )
        channel.trySend(event) // drop if buffer full — analytics must never block
    }

    /**
     * Forces an immediate flush of any buffered events.
     * Call before the process exits (e.g., from onStop / onDestroy).
     */
    fun flush() {
        scope.launch { drainAndPost() }
    }

    /** Resets the session ID — call when a new game session begins. */
    fun newSession() {
        sessionId = newSessionId()
    }

    // ── Lifecycle events ───────────────────────────────────────────────────────

    fun onAppOpen()          = track("lifecycle.app_open")
    fun onLoginSuccess()     = track("lifecycle.login_success")
    fun onScreenView(screen: String) = track("lifecycle.screen_view", mapOf("screen" to screen))

    // ── Internal ───────────────────────────────────────────────────────────────

    private fun startFlushLoop() {
        flushJob?.cancel()
        flushJob = scope.launch {
            val batch = mutableListOf<ClientEvent>()
            while (isActive) {
                // Drain up to MAX_BATCH events from the channel (non-blocking poll).
                var received = channel.tryReceive()
                while (received.isSuccess && batch.size < MAX_BATCH) {
                    received.getOrNull()?.let { batch.add(it) }
                    received = channel.tryReceive()
                }
                if (batch.size >= MAX_BATCH) {
                    post(batch.toList())
                    batch.clear()
                } else {
                    // Wait for the flush interval, then drain whatever arrived.
                    delay(FLUSH_INTERVAL_MS)
                    var r = channel.tryReceive()
                    while (r.isSuccess && batch.size < MAX_BATCH) {
                        r.getOrNull()?.let { batch.add(it) }
                        r = channel.tryReceive()
                    }
                    if (batch.isNotEmpty()) {
                        post(batch.toList())
                        batch.clear()
                    }
                }
            }
        }
    }

    private suspend fun drainAndPost() {
        val batch = mutableListOf<ClientEvent>()
        var r = channel.tryReceive()
        while (r.isSuccess) {
            r.getOrNull()?.let { batch.add(it) }
            if (batch.size >= MAX_BATCH) {
                post(batch.toList())
                batch.clear()
            }
            r = channel.tryReceive()
        }
        if (batch.isNotEmpty()) post(batch.toList())
    }

    private fun post(events: List<ClientEvent>) {
        if (events.isEmpty()) return
        runCatching {
            val arr = JSONArray()
            events.forEach { e ->
                val obj = JSONObject()
                    .put("event_type", e.eventType)
                    .put("session_id", e.sessionId)
                    .put("occurred_at", e.occurredAt)
                if (e.payload.isNotEmpty()) {
                    val p = JSONObject()
                    e.payload.forEach { (k, v) -> p.put(k, v) }
                    obj.put("payload", p)
                }
                arr.put(obj)
            }
            val body = JSONObject().put("events", arr).toString()
            val url = "${BackendConfig.httpUrl().trimEnd('/')}$ENDPOINT"
            val req = Request.Builder()
                .url(url)
                .post(body.toRequestBody(JSON_MEDIA))
                .build()
            HttpClientProvider.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.d(TAG, "flush ${events.size} events → HTTP ${resp.code}")
                }
            }
        }.onFailure { e ->
            Log.d(TAG, "flush failed (non-fatal): ${e.message}")
        }
    }

    private fun newSessionId(): String =
        "sess_${System.currentTimeMillis()}_${(10000..99999).random()}"

    // ── Data model ─────────────────────────────────────────────────────────────

    private data class ClientEvent(
        val eventType: String,
        val sessionId: String,
        val occurredAt: String,
        val payload: Map<String, Any?>
    )
}
