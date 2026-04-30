package com.apnagames.teenpatti.data

import android.util.Log
import com.apnagames.teenpatti.data.auth.AuthTokenStore
import com.apnagames.teenpatti.domain.engine.GameEngine
import com.apnagames.teenpatti.domain.engine.PlayerAction
import com.apnagames.teenpatti.domain.model.Card
import com.apnagames.teenpatti.domain.model.ConnectionStatus
import com.apnagames.teenpatti.domain.model.GamePhase
import com.apnagames.teenpatti.domain.model.GameState
import com.apnagames.teenpatti.domain.model.GiftFlightEvent
import com.apnagames.teenpatti.domain.model.ReactionEvent
import com.apnagames.teenpatti.domain.model.QuickMessageEvent
import com.apnagames.teenpatti.domain.model.PlayerState
import com.apnagames.teenpatti.domain.model.Rank
import com.apnagames.teenpatti.domain.model.Suit
import com.apnagames.teenpatti.domain.model.GameVariation
import com.apnagames.teenpatti.domain.model.TableConfig
import com.apnagames.teenpatti.domain.model.TableTierId
import com.apnagames.teenpatti.domain.model.TableTiers
import com.apnagames.teenpatti.domain.model.ActiveGift
import com.apnagames.teenpatti.data.DailyChallengesStore
import com.apnagames.teenpatti.data.MissionsApi
import com.apnagames.teenpatti.data.ProgressionApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

/**
 * Network-backed authoritative engine for PvP gameplay.
 * State is sourced from backend table snapshots and ws events.
 */
class OnlineGameEngine(
    private val tierId: TableTierId,
    private val userId: String,
    private val baseHttpUrl: String = BackendConfig.httpUrl(),
    private val baseWsUrl: String = BackendConfig.wsUrl(),
    /** When true, uses server-side auto-join matchmaking (chips ÷ 7 → best tier). */
    private val autoJoin: Boolean = false,
    /**
     * Variation to request during auto-join (e.g. "classic", "ak47", "muflis").
     * Only used when [autoJoin] is true; ignored for direct-tier joins.
     */
    private val autoJoinVariation: String = "classic",
    /** When non-null, the player was already seated by the private-table API; skip the join call. */
    val privateTableId: String? = null
) : GameEngine {
    companion object {
        private const val TAG = "PvPTrace"
        private const val SUPPORTED_WS_PROTOCOL_VERSION = 1
        // Ignore replayed/stale phase timestamps so reconnect animations don't misfire.
        private const val MAX_PHASE_AGE_MS = 30_000L
        private const val DEFAULT_BUY_IN_MULTIPLIER = 100L
        private const val MAX_ACTION_LOG_ENTRIES = 20
        private const val HEARTBEAT_INTERVAL_MS = 5_000L
        private const val RECONNECT_GRACE_MS = 20_000L
        private const val RECONNECT_RETRY_MAX_DELAY_MS = 5_000L
        private const val RECONNECT_MAX_AUTO_ATTEMPTS = 12
        private const val SESSION_TAKEN_OVER_MESSAGE = "This table is now active on another device. Continue there."
        private const val MAX_GIFT_FLIGHT_EVENTS = 24
        private const val MAX_REACTION_EVENTS = 20
        private const val MAX_QUICK_MESSAGES = 20
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client get() = HttpClientProvider.client
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val _state = MutableStateFlow(initialState())
    override val state: StateFlow<GameState> = _state

    private val webSocketLock = Any()
    @Volatile
    private var webSocket: WebSocket? = null
    private var tableId: String? = null
    private var currentHandId: String? = null
    private var sessionId: String? = null
    private var persistedResumeTableId: String? = null
    private var persistedResumeVersion: Long = 0L
    private var resumeBootstrapInProgress: Boolean = false
    private var resumeBootstrapTargetTableId: String? = null
    private var resumeBootstrapRecoveredSeat: Boolean = false
    private var resumeBootstrapJoinFallbackJob: Job? = null
    private var clientSeq: Long = 1
    @Volatile
    private var shutdownRequested: Boolean = false

    private var lastSnapshot: JSONObject? = null
    private var lastLoggedAction: String? = null
    private var lastSentActionLabel: String? = null
    private var lastSentActionKey: String? = null
    private var lastSentActionAtMs: Long = 0L
    private var lastUiMessage: String? = null
    private var lastUiMessageAtMs: Long = 0L
    private var lastForcedShowReasonKey: String? = null
    private var lastPersistedSettlementHandId: String? = null
    private val actionLog = ArrayDeque<String>()
    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempt: Int = 0
    private var reconnectGraceDeadlineMs: Long? = null

    private var myPrivateCards: List<Card> = emptyList()
    private var privateCardsFetchForHand: String? = null
    private var privateCardsFallbackForHand: String? = null
    private var privateCardsFallbackJob: Job? = null
    private var localSeenOverrideHandId: String? = null

    init {
        scope.launch {
            restorePersistedSessionState()
            PvpSessionStore.saveTierId(baseHttpUrl, userId, tierId.name)
            trace("engine.init", "tier=${tierId.name} user_id=$userId base_http=$baseHttpUrl base_ws=$baseWsUrl private_table=${privateTableId ?: "-"}")
            if (privateTableId != null) {
                // Player was already seated by the private-table REST call;
                // skip the normal join/matchmaking flow and connect directly via WebSocket.
                tableId = privateTableId
                persistedResumeTableId = privateTableId
                trace("engine.init.private", "skipping join, connecting directly table_id=$privateTableId")
                connectWebSocket()
            } else if (shouldAttemptDirectResumeBootstrap()) {
                attemptDirectResumeBootstrap()
            } else {
                joinTableAndConnect()
            }
        }
    }

    override suspend fun dispatch(action: PlayerAction) {
        when (action) {
            // Server auto-starts the next hand after 3 s cooldown — no client trigger needed.
            PlayerAction.NewRound -> Unit
            is PlayerAction.ReplaySeed -> Unit // backend controls seed lifecycle
            is PlayerAction.SendGift -> sendGiftAction(action)
            else -> sendPlayerAction(action)
        }
    }

    private fun initialState(): GameState {
        val table = TableTiers.byId(tierId)
        return GameState(
            tableId = "connecting",
            phase = GamePhase.WAITING_FOR_PLAYERS,
            config = table,
            currentBet = table.blindBet,
            players = emptyList(),
            actionLog = listOf("Connecting to PvP server…"),
            connectionStatus = ConnectionStatus.CONNECTING
        )
    }

    private suspend fun joinTableAndConnect() {
        if (autoJoin) {
            autoJoinAndConnect()
            return
        }
        val tier = TableTiers.byId(tierId)
        // Default cash table buy-in = 100x boot/blind (MVP constant) with a minimum floor.
        val buyIn = (tier.blindBet * DEFAULT_BUY_IN_MULTIPLIER).coerceAtLeast(5_000L)
        val joinReq = JSONObject().apply {
            put("user_id", userId)
            put("game_type", "teen_patti")
            put("stakes", tier.blindBet)
            put("buy_in", buyIn)
            put("request_id", "join_${userId}_${System.currentTimeMillis()}")
            put("variation", tierId.variation.id)
        }

        try {
            trace("rest.join.request", "user_id=$userId stakes=${tier.blindBet} buy_in=$buyIn")
            upsertProfileBestEffort()
            val body = postJson("$baseHttpUrl/v1/match/join", joinReq)
            val json = JSONObject(body)
            val table = json.optJSONObject("table")
            if (table == null) {
                failState("Join failed: table missing in response")
                return
            }
            tableId = table.optString("table_id").takeIf { it.isNotBlank() }
                ?: table.optString("id").takeIf { it.isNotBlank() }
            if (!tableId.isNullOrBlank()) {
                persistedResumeTableId = tableId
            }
            trace(
                "rest.join.response",
                "table_id=${tableId ?: "-"} version=${table.optLong("version", 0L)} seats=${table.optJSONArray("seats")?.length() ?: 0}"
            )
            applySnapshot(table)
            connectWebSocket()
        } catch (t: Throwable) {
            trace("rest.join.error", t.message ?: t::class.java.simpleName)
            failState("Join failed: ${t.message ?: "network error"}")
        }
    }

    /**
     * Server-authoritative matchmaking: asks the server to seat this player at the
     * highest table tier their chip balance supports (chips ÷ 7 ≥ boot amount).
     * Uses the [AutoJoinApi] blocking call; must be called from an IO coroutine.
     */
    private suspend fun autoJoinAndConnect() {
        try {
            trace("rest.auto_join.request", "user_id=$userId")
            upsertProfileBestEffort()
            val result = AutoJoinApi.autoJoin(autoJoinVariation)
            tableId = result.tableId.takeIf { it.isNotBlank() }
            if (!tableId.isNullOrBlank()) {
                persistedResumeTableId = tableId
            }
            trace(
                "rest.auto_join.response",
                "tier=${result.tierId} table_id=${result.tableId} boot=${result.bootAmount} buy_in=${result.buyInAmount}"
            )
            val snap = result.tableSnapshot
            if (snap == null) {
                failState("Auto-join: server returned no table snapshot")
                return
            }
            applySnapshot(snap)
            connectWebSocket()
        } catch (t: Throwable) {
            when (t) {
                is AutoJoinApi.AutoJoinFailureException -> {
                    when (t.type) {
                        AutoJoinApi.FailureType.NOT_ELIGIBLE -> {
                            trace(
                                "rest.auto_join.not_eligible",
                                "user_id=$userId chips=${t.currentChips ?: -1} min=${t.minChipsRequired ?: -1}"
                            )
                            val message = when {
                                t.minChipsRequired != null && t.currentChips != null ->
                                    "Need ${formatChips(t.minChipsRequired)} chips to join. You have ${formatChips(t.currentChips)}."
                                t.minChipsRequired != null ->
                                    "Need at least ${formatChips(t.minChipsRequired)} chips to join a table."
                                else ->
                                    "Not enough chips to join any table. Collect free chips to play!"
                            }
                            failState(message)
                        }
                        AutoJoinApi.FailureType.UNAUTHORIZED -> {
                            trace("rest.auto_join.unauthorized", "user_id=$userId")
                            failState("Session expired. Please login again.")
                        }
                        AutoJoinApi.FailureType.SERVICE_UNAVAILABLE -> {
                            trace("rest.auto_join.unavailable", "user_id=$userId")
                            failState("Matchmaking is temporarily unavailable. Please retry.")
                        }
                        AutoJoinApi.FailureType.NETWORK -> {
                            trace("rest.auto_join.network", t.message ?: "network error")
                            failState("Network issue while joining. Please retry.")
                        }
                        AutoJoinApi.FailureType.UNKNOWN -> {
                            val msg = t.message ?: "unknown"
                            trace("rest.auto_join.error", msg)
                            failState("Auto-join failed: $msg")
                        }
                    }
                }
                else -> {
                    val msg = t.message ?: t::class.java.simpleName
                    trace("rest.auto_join.error", msg)
                    failState("Auto-join failed: $msg")
                }
            }
        }
    }

    private fun shouldAttemptDirectResumeBootstrap(): Boolean {
        return !persistedResumeTableId.isNullOrBlank()
    }

    private suspend fun attemptDirectResumeBootstrap() {
        val targetTable = persistedResumeTableId ?: run {
            joinTableAndConnect()
            return
        }
        resumeBootstrapInProgress = true
        resumeBootstrapTargetTableId = targetTable
        resumeBootstrapRecoveredSeat = false
        tableId = targetTable
        _state.update {
            it.copy(
                connectionStatus = ConnectionStatus.CONNECTING,
                isResumingSession = true,
                isReconnectingSession = false,
                reconnectAttempt = 0,
                reconnectDeadlineEpochMs = null
            )
        }
        trace(
            "resume.bootstrap_start",
            "table_id=$targetTable session_id=${sessionId?.take(12) ?: "-"} version=$persistedResumeVersion"
        )
        connectWebSocket()
        resumeBootstrapJoinFallbackJob?.cancel()
        resumeBootstrapJoinFallbackJob = scope.launch {
            delay(2_000)
            if (!resumeBootstrapInProgress) return@launch
            if (!resumeBootstrapRecoveredSeat) {
                trace(
                    "resume.bootstrap_fallback_join",
                    "table_id=${resumeBootstrapTargetTableId ?: "-"} reason=no_self_seat_snapshot"
                )
                resumeBootstrapInProgress = false
                _state.update { it.copy(isResumingSession = false) }
                joinTableAndConnect()
            }
        }
    }

    private fun upsertProfileBestEffort() {
        runCatching {
            val avatarKey = "avatar_index:${PlayerIdentity.avatarIndexForUserId(userId)}"
            val req = JSONObject().apply {
                put("user_id", userId)
                put("display_name", PlayerIdentity.allProfiles
                    .firstOrNull { it.id == userId }?.label ?: userId)
                put("avatar_url", avatarKey)
                put("country", "IN")
                put("currency_code", "INR")
            }
            trace("rest.profile.upsert", "user_id=$userId")
            postJson("$baseHttpUrl/v1/users", req)
        }
    }

    private fun connectWebSocket() {
        if (shutdownRequested) return
        val existingSession = sessionId
        val jwt = AuthTokenStore.jwt?.takeIf { it.isNotBlank() }
        val wsUrl = buildString {
            append(baseWsUrl)
            append("/v1/ws?")
            // user_id is read from JWT claims on the server — do NOT put it in the URL.
            // Some prod proxy configs reject WS upgrades when user_id appears as a query param.
            if (!jwt.isNullOrBlank()) {
                append("token=")
                append(jwt)
                if (!existingSession.isNullOrBlank()) append("&")
            }
            if (!existingSession.isNullOrBlank()) {
                append("session_id=")
                append(existingSession)
            }
        }
        // WS auth is carried in the ?token= query param already; do NOT add an Authorization
        // header — the prod nginx proxy rejects WS upgrade requests that carry that header.
        val req = Request.Builder().url(wsUrl).build()
        synchronized(webSocketLock) {
            if (webSocket != null) return
            trace("ws.connect", "url=$wsUrl")
            webSocket = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (shutdownRequested) {
                    webSocket.close(1000, "shutdown")
                    return
                }
                startHeartbeatLoop(webSocket)
                trace("ws.open", "code=${response.code}")
                reconnectJob?.cancel()
                reconnectJob = null
                reconnectAttempt = 0
                reconnectGraceDeadlineMs = null
                val existingSession = sessionId
                _state.update {
                    it.copy(
                        connectionStatus = ConnectionStatus.CONNECTED,
                        isResumingSession = existingSession != null && resumeBootstrapInProgress,
                        isReconnectingSession = existingSession != null && !resumeBootstrapInProgress,
                        reconnectAttempt = 0,
                        reconnectDeadlineEpochMs = null,
                        sessionTakenOver = false,
                        sessionTakenOverMessage = null
                    )
                }
                val table = tableId ?: persistedResumeTableId
                if (existingSession != null) {
                    // Reconnect: ask the server to replay any missed snapshots and
                    // restore subscriptions from the previous session.
                    val resumeMsg = JSONObject().put("type", "RESUME")
                        .put("session_id", existingSession)
                    val version = (lastSnapshot?.optLong("version", 0L) ?: 0L)
                        .takeIf { it > 0L } ?: persistedResumeVersion
                    if (!table.isNullOrBlank() && version > 0) {
                        resumeMsg.put("last_versions", JSONObject().put(table, version))
                    }
                    sendWs(webSocket, resumeMsg, "RESUME")
                } else {
                    // First connect: get a fresh session, then subscribe.
                    sendWs(webSocket, JSONObject().put("type", "HELLO"), "HELLO")
                    if (!table.isNullOrBlank()) {
                        sendWs(
                            webSocket,
                            JSONObject()
                                .put("type", "SUBSCRIBE_TABLE")
                                .put("table_id", table),
                            "SUBSCRIBE_TABLE"
                        )
                    }
                }
                pushLog("Connected to PvP table")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleWsMessage(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                trace("ws.failure", "message=${t.message ?: "unknown"} code=${response?.code ?: -1}")
                clearWebSocketIfCurrent(webSocket)
                stopHeartbeatLoop()
                if (shutdownRequested) {
                    return
                }
                markDisconnectedAndRetry("WS disconnected: ${t.message ?: "unknown"}")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                trace("ws.closed", "code=$code reason=$reason")
                clearWebSocketIfCurrent(webSocket)
                stopHeartbeatLoop()
                if (!shutdownRequested) {
                    markDisconnectedAndRetry("Connection closed")
                }
            }
        })
        }
    }

    private fun handleWsMessage(text: String) {
        Log.d("GAME_SOCKET", "RECV: $text")
        val json = runCatching { JSONObject(text) }.getOrNull() ?: return
        val type = json.optString("type").uppercase(Locale.ROOT)
        trace(
            "ws.in",
            "type=$type table_id=${json.optString("table_id")} has_payload=${json.has("payload")}"
        )
        when (type) {
            "WELCOME" -> {
                if (!validateProtocolVersionOrDisconnect(json, type)) return
                sessionId = json.optString("session_id").takeIf { it.isNotBlank() }
                persistSessionId()
                trace("ws.welcome", "session_id=${sessionId ?: "-"}")
            }
            "RESUME_OK" -> {
                if (!validateProtocolVersionOrDisconnect(json, type)) return
                // Session successfully resumed — re-subscribe on this socket to guarantee live updates.
                sessionId = json.optString("session_id").takeIf { it.isNotBlank() } ?: sessionId
                persistSessionId()
                val payload = json.optJSONObject("payload")
                val resumedTables = payload?.optJSONArray("tables")
                val targets = linkedSetOf<String>()
                (tableId ?: persistedResumeTableId)?.takeIf { it.isNotBlank() }?.let { targets += it }
                if (resumedTables != null) {
                    for (i in 0 until resumedTables.length()) {
                        resumedTables.optString(i).takeIf { it.isNotBlank() }?.let { targets += it }
                    }
                }
                trace("ws.resume_ok", "session_id=${sessionId ?: "-"} tables=${targets.joinToString(",").ifBlank { "-" }}")
                _state.update { it.copy(isResumingSession = false, isReconnectingSession = false, reconnectAttempt = 0, reconnectDeadlineEpochMs = null) }
                val ws = webSocket
                if (ws != null) {
                    targets.forEach { subscribeTableWs(ws, it) }
                }
            }
            "TABLE_SNAPSHOT" -> {
                _state.update { it.copy(isResumingSession = false, isReconnectingSession = false, reconnectAttempt = 0, reconnectDeadlineEpochMs = null) }
                json.optJSONObject("payload")?.let { applySnapshot(it) }
            }
            "ACTION_RESULT" -> {
                val payload = json.optJSONObject("payload")
                val action = payload?.optString("action", "")?.takeIf { it.isNotBlank() }
                    ?: lastSentActionLabel.orEmpty()
                val accepted = payload?.optBoolean("accepted", true) ?: true
                val reason = payload?.optString("reason", "").orEmpty()
                trace("ws.action_result", "action=$action accepted=$accepted reason=$reason")
                if (!accepted && reason.isNotBlank()) {
                    pushLogDeduped("Action rejected: $reason")
                }
                if (accepted && action.equals("SEE", ignoreCase = true)) {
                    val actionHandId = payload?.optString("hand_id")?.takeIf { it.isNotBlank() } ?: currentHandId
                    if (!actionHandId.isNullOrBlank()) {
                        localSeenOverrideHandId = actionHandId
                    }
                    val tableSnapshotId = tableId
                    val session = sessionId
                    if (!tableSnapshotId.isNullOrBlank() &&
                        !actionHandId.isNullOrBlank() &&
                        !session.isNullOrBlank() &&
                        myPrivateCards.isEmpty() &&
                        privateCardsFetchForHand != actionHandId
                    ) {
                        privateCardsFetchForHand = actionHandId
                        scope.launch {
                            fetchPrivateCardsRest(tableSnapshotId, actionHandId, session)
                        }
                    }
                }
                val tableObj = payload?.optJSONObject("table")
                if (tableObj != null) applySnapshot(tableObj)
            }
            "GIFT_RESULT" -> {
                val payload = json.optJSONObject("payload")
                val accepted = payload?.optBoolean("accepted", false) ?: false
                val duplicate = payload?.optBoolean("duplicate", false) ?: false
                val reason = payload?.optString("reason", "").orEmpty()
                val giftId = payload?.optString("gift_id", "").orEmpty()
                trace("ws.gift_result", "gift_id=$giftId accepted=$accepted duplicate=$duplicate reason=$reason")
                if (!accepted) {
                    val msg = when (reason.lowercase(Locale.ROOT)) {
                        "insufficient_chips" -> "Not enough chips for gift. Open shop to buy chips."
                        "no_target_players" -> "No valid target for this gift."
                        "gift_not_found" -> "Gift is unavailable right now."
                        "stale_client_seq" -> "Gift request is stale. Try again."
                        "client_seq_conflict" -> "Gift request conflict. Try again."
                        else -> if (reason.isNotBlank()) "Gift failed: $reason" else "Gift failed"
                    }
                    pushLogDeduped(msg)
                } else if (!duplicate) {
                    pushLogDeduped("Gift sent.")
                }
                val tableObj = payload?.optJSONObject("table")
                if (tableObj != null) applySnapshot(tableObj)
            }
            "GIFT_EVENT" -> {
                val payload = json.optJSONObject("payload")
                val event = parseGiftFlightEvent(payload)
                if (event != null) {
                    _state.update { cur ->
                        val existing = cur.giftFlights.any { it.eventId == event.eventId }
                        if (existing) {
                            cur
                        } else {
                            val mySeat = cur.mySeatIndex
                            if (mySeat != null && event.fromSeatIndex == mySeat) {
                                cur // already animated locally; skip echo
                            } else {
                                cur.copy(giftFlights = (cur.giftFlights + event).takeLast(MAX_GIFT_FLIGHT_EVENTS))
                            }
                        }
                    }
                    pushLogDeduped(
                        "${event.displayName} sent to ${event.targetSeatIndexes.size} player" +
                            if (event.targetSeatIndexes.size == 1) "" else "s"
                    )
                }
            }
            "REACTION_EVENT" -> {
                val payload = json.optJSONObject("payload")
                val event = parseReactionEvent(payload)
                if (event != null) {
                    _state.update { cur ->
                        val existing = cur.reactionEvents.any { it.eventId == event.eventId }
                        if (existing) cur
                        else cur.copy(reactionEvents = (cur.reactionEvents + event).takeLast(MAX_REACTION_EVENTS))
                    }
                    pushLogDeduped("${event.fromName} reacted: ${event.emoji}")
                }
            }
            "QUICK_MSG_EVENT" -> {
                val payload = json.optJSONObject("payload")
                val event = parseQuickMessageEvent(payload)
                if (event != null) {
                    _state.update { cur ->
                        val existing = cur.quickMessages.any { it.eventId == event.eventId }
                        if (existing) cur
                        else cur.copy(quickMessages = (cur.quickMessages + event).takeLast(MAX_QUICK_MESSAGES))
                    }
                    pushLogDeduped("${event.fromName}: ${event.messageText}")
                }
            }
            "DEALER_TIP_EVENT" -> {
                val payload = json.optJSONObject("payload") ?: return
                val eventId = payload.optString("eventId", "").takeIf { it.isNotBlank() } ?: return
                val event = com.apnagames.teenpatti.domain.model.DealerTipEvent(
                    eventId       = eventId,
                    fromUserId    = payload.optString("fromUserId", ""),
                    fromSeat      = payload.optInt("fromSeat", -1),
                    fromName      = payload.optString("fromName", ""),
                    dealerId      = payload.optString("dealerId", ""),
                    chipCost      = payload.optLong("chipCost", 0L),
                    sentAtEpochMs = payload.optLong("sentAt", System.currentTimeMillis())
                )
                _state.update { cur ->
                    if (cur.dealerTipEvents.any { it.eventId == eventId }) cur
                    else cur.copy(dealerTipEvents = (cur.dealerTipEvents + event).takeLast(20))
                }
            }
            "DEALER_SWITCHED_EVENT" -> {
                val payload = json.optJSONObject("payload") ?: return
                val eventId = payload.optString("eventId", "").takeIf { it.isNotBlank() } ?: return
                val switched = com.apnagames.teenpatti.domain.model.DealerSwitchedEvent(
                    eventId         = eventId,
                    fromUserId      = payload.optString("fromUserId", ""),
                    fromSeat        = payload.optInt("fromSeat", -1),
                    fromName        = payload.optString("fromName", ""),
                    dealerId        = payload.optString("dealerId", ""),
                    displayName     = payload.optString("displayName", ""),
                    avatarKey       = payload.optString("avatarKey", ""),
                    switchCostChips = payload.optLong("switchCostChips", 0L)
                )
                _state.update { cur ->
                    cur.copy(activeDealerId = switched.dealerId, dealerSwitchedEvent = switched)
                }
            }
            "PRIVATE_CARDS" -> {
                val payload = json.optJSONObject("payload") ?: return
                currentHandId = payload.optString("hand_id", currentHandId ?: "")
                myPrivateCards = parseCards(payload.optJSONArray("cards"))
                privateCardsFetchForHand = currentHandId
                if (privateCardsFallbackForHand == currentHandId) {
                    privateCardsFallbackJob?.cancel()
                    privateCardsFallbackJob = null
                    privateCardsFallbackForHand = null
                }
                trace(
                    "ws.private_cards",
                    "hand_id=${currentHandId ?: "-"} count=${myPrivateCards.size}"
                )
                // Re-apply last snapshot so my hand gets updated instantly.
                lastSnapshot?.let { applySnapshot(it) }
            }
            "SESSION_TAKEN_OVER" -> {
                val payload = json.optJSONObject("payload")
                val reason = payload?.optString("reason").orEmpty()
                handleSessionTakenOver(reason)
            }
            "ERROR" -> {
                val error = json.optString("error", "unknown")
                val code = json.optJSONObject("payload")?.optString("code").orEmpty()
                trace("ws.error", "error=$error")
                if (
                    code.equals("SESSION_NOT_ACTIVE", ignoreCase = true) ||
                    error.contains("session_not_active", ignoreCase = true)
                ) {
                    handleSessionTakenOver("logged_in_elsewhere")
                    return
                }
                // Session-expired error during RESUME: clear the stale session and
                // fall back to a fresh HELLO + SUBSCRIBE_TABLE.
                if (error.contains("session", ignoreCase = true)) {
                    sessionId = null
                    PvpSessionStore.clearSession(baseHttpUrl, userId)
                    val ws = webSocket ?: return
                    sendWs(ws, JSONObject().put("type", "HELLO"), "HELLO")
                    val table = tableId
                    if (!table.isNullOrBlank()) {
                        subscribeTableWs(ws, table)
                    }
                } else {
                    pushLogDeduped("Server error: $error")
                }
            }
            else -> Unit
        }
    }

    private fun handleSessionTakenOver(reason: String) {
        val message = when {
            reason.equals("logged_in_elsewhere", ignoreCase = true) -> SESSION_TAKEN_OVER_MESSAGE
            reason.isBlank() -> SESSION_TAKEN_OVER_MESSAGE
            else -> "$SESSION_TAKEN_OVER_MESSAGE ($reason)"
        }
        trace("ws.session_taken_over", "reason=${reason.ifBlank { "-" }}")
        pushLogDeduped(message, windowMs = 500L)
        shutdownRequested = true
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempt = 0
        reconnectGraceDeadlineMs = null
        stopHeartbeatLoop()
        takeAndClearWebSocket()?.close(1008, "session taken over")
        sessionId = null
        persistedResumeVersion = 0L
        persistedResumeTableId = null
        PvpSessionStore.clearSession(baseHttpUrl, userId)
        PvpSessionStore.clearTableMeta(baseHttpUrl, userId)
        _state.update {
            it.copy(
                connectionStatus = ConnectionStatus.ERROR,
                isResumingSession = false,
                isReconnectingSession = false,
                reconnectAttempt = 0,
                reconnectDeadlineEpochMs = null,
                sessionTakenOver = true,
                sessionTakenOverMessage = message,
                lastActionText = message,
                actionLog = actionLog.toList()
            )
        }
    }

    private fun validateProtocolVersionOrDisconnect(json: JSONObject, messageType: String): Boolean {
        val serverVersion = json.optInt("protocol_version", -1)
        if (serverVersion == SUPPORTED_WS_PROTOCOL_VERSION) return true
        val msg = if (serverVersion <= 0) {
            "Incompatible server protocol (missing version). Please update server."
        } else {
            "Incompatible server protocol v$serverVersion (client supports v$SUPPORTED_WS_PROTOCOL_VERSION)."
        }
        trace("ws.protocol_mismatch", "type=$messageType server_version=$serverVersion client_version=$SUPPORTED_WS_PROTOCOL_VERSION")
        pushLogDeduped(msg, windowMs = 5_000L)
        failState(msg, ConnectionStatus.ERROR)
        shutdownRequested = true
        webSocket?.close(1002, "protocol version mismatch")
        webSocket = null
        return false
    }

    private suspend fun sendPlayerAction(action: PlayerAction) {
        val table = tableId ?: return
        val hand = currentHandId
        val mapped = mapAction(action)
        if (mapped == null) return
        if (action is PlayerAction.Raise) {
            val exactOptions = _state.value.serverExactBetOptions
                .filter { it > 0 }
                .sorted()
            if (exactOptions.isNotEmpty()) {
                if (mapped.second !in exactOptions) {
                    pushLogDeduped("Bet amount ₹${mapped.second} is no longer valid. Please bet again.")
                    return
                }
                if (mapped.second != action.amount) {
                    pushLogDeduped("Bet adjusted to ₹${mapped.second}")
                }
            }
        }
        val actionKey = "${hand ?: "-"}:${mapped.first}:${mapped.second}"
        val nowMs = System.currentTimeMillis()
        if (lastSentActionKey == actionKey && (nowMs - lastSentActionAtMs) < 700L) {
            pushLogDeduped("Action already sent")
            return
        }
        lastSentActionKey = actionKey
        lastSentActionAtMs = nowMs
        lastSentActionLabel = mapped.first

        val ws = webSocket
        if (ws != null) {
            val msg = JSONObject()
                .put("type", "PLAYER_ACTION")
                .put("table_id", table)
                .put("hand_id", hand ?: "")
                .put("action", mapped.first)
                .put("amount", mapped.second)
                .put("client_seq", nextClientSeq())
            sendWs(
                ws,
                msg,
                "PLAYER_ACTION action=${mapped.first} amount=${mapped.second} hand_id=${hand ?: "-"}"
            )
            return
        }

        // REST fallback when ws is not available.
        val req = JSONObject()
            .put("user_id", userId)
            .put("hand_id", hand ?: "")
            .put("action", mapped.first)
            .put("amount", mapped.second)
            .put("client_seq", nextClientSeq())

        runCatching {
            trace("rest.action.request", "table_id=$table hand_id=${hand ?: "-"} action=${mapped.first} amount=${mapped.second}")
            val body = withContext(Dispatchers.IO) {
                postJson("$baseHttpUrl/v1/tables/$table/action", req)
            }
            val root = JSONObject(body)
            val tableObj = root.optJSONObject("table")
                ?: root.optJSONObject("payload")?.optJSONObject("table")
            if (tableObj != null) applySnapshot(tableObj)
        }.onFailure {
            trace("rest.action.error", it.message ?: it::class.java.simpleName)
            pushLog("Action failed: ${it.message ?: "unknown"}")
        }
    }

    private suspend fun sendGiftAction(action: PlayerAction.SendGift) {
        val table = tableId ?: return
        val giftId = action.giftId.trim().lowercase(Locale.ROOT)
        if (giftId.isBlank()) return
        val actionKey = "gift:${giftId}:${action.targetSeat ?: -1}:${action.targetAll}"
        val nowMs = System.currentTimeMillis()
        if (lastSentActionKey == actionKey && (nowMs - lastSentActionAtMs) < 700L) {
            pushLogDeduped("Gift already sent")
            return
        }
        lastSentActionKey = actionKey
        lastSentActionAtMs = nowMs
        lastSentActionLabel = "GIFT"

        // ── Optimistic sender-side animation ─────────────────────────────
        val mySeatIdx = _state.value.mySeatIndex ?: -1
        if (mySeatIdx >= 0) {
            val targetSeats: List<Int> = when {
                action.targetAll -> _state.value.players
                    .filter { it.seatIndex >= 0 && it.seatIndex != mySeatIdx }
                    .map { it.seatIndex }
                action.targetSeat != null && action.targetSeat >= 0 ->
                    listOf(action.targetSeat)
                else -> emptyList()
            }
            if (targetSeats.isNotEmpty()) {
                val localEvent = GiftFlightEvent(
                    eventId           = "local:${action.giftId}:$nowMs",
                    fromSeatIndex     = mySeatIdx,
                    targetSeatIndexes = targetSeats,
                    giftId            = action.giftId,
                    displayName       = action.displayName,
                    animationKey      = action.animationKey,
                    targetAll         = action.targetAll,
                    totalCost         = action.chipCost * targetSeats.size,
                    sentAtEpochMs     = nowMs
                )
                _state.update { cur ->
                    cur.copy(giftFlights = (cur.giftFlights + localEvent).takeLast(MAX_GIFT_FLIGHT_EVENTS))
                }
            }
        }

        val ws = webSocket
        if (ws != null) {
            val msg = JSONObject()
                .put("type", "PLAYER_GIFT")
                .put("table_id", table)
                .put("gift_id", giftId)
                .put("target_all", action.targetAll)
                .put("client_seq", nextClientSeq())
            if (action.targetSeat != null) {
                msg.put("target_seat", action.targetSeat)
            }
            sendWs(
                ws,
                msg,
                "PLAYER_GIFT gift_id=$giftId target_all=${action.targetAll} target_seat=${action.targetSeat ?: "-"}"
            )
            return
        }

        val req = JSONObject()
            .put("user_id", userId)
            .put("gift_id", giftId)
            .put("target_all", action.targetAll)
            .put("client_seq", nextClientSeq())
        if (action.targetSeat != null) {
            req.put("target_seat", action.targetSeat)
        }

        runCatching {
            trace(
                "rest.gift.request",
                "table_id=$table gift_id=$giftId target_all=${action.targetAll} target_seat=${action.targetSeat ?: "-"}"
            )
            val body = withContext(Dispatchers.IO) {
                postJson("$baseHttpUrl/v1/tables/$table/gift", req)
            }
            val root = JSONObject(body)
            val accepted = root.optBoolean("accepted", false)
            val reason = root.optString("reason", "")
            if (!accepted) {
                val msg = when (reason.lowercase(Locale.ROOT)) {
                    "insufficient_chips" -> "Not enough chips for gift. Open shop to buy chips."
                    "no_target_players" -> "No valid target for this gift."
                    else -> if (reason.isNotBlank()) "Gift failed: $reason" else "Gift failed"
                }
                pushLogDeduped(msg)
            } else {
                pushLogDeduped("Gift sent.")
            }
            root.optJSONObject("table")
                ?.let { applySnapshot(it) }
        }.onFailure {
            trace("rest.gift.error", it.message ?: it::class.java.simpleName)
            pushLog("Gift failed: ${it.message ?: "unknown"}")
        }
    }

    private suspend fun startHand() {
        val table = tableId ?: return
        runCatching {
            trace("rest.start_hand.request", "table_id=$table")
            val body = withContext(Dispatchers.IO) {
                postJson("$baseHttpUrl/v1/tables/$table/start-hand", JSONObject())
            }
            val root = JSONObject(body)
            root.optJSONObject("table")?.let { applySnapshot(it) }
        }.onFailure {
            trace("rest.start_hand.error", it.message ?: it::class.java.simpleName)
            pushLog("Start hand failed: ${it.message ?: "unknown"}")
        }
    }

    private fun mapAction(action: PlayerAction): Pair<String, Long>? {
        val s = _state.value
        val me = s.players.firstOrNull { it.id == userId }
            ?: s.mySeatIndex?.let { mySeat -> s.players.firstOrNull { it.seatIndex == mySeat } }
            ?: s.players.firstOrNull()
        val localCallAmount = if (me?.isSeen == true) {
            s.currentBet * s.config.seenMultiplier
        } else {
            s.currentBet
        }.coerceAtLeast(s.config.blindBet)
        val callAmount = s.serverCallAmount.takeIf { s.serverActionHintsAvailable && it > 0 } ?: localCallAmount
        val minRaise = s.serverMinRaiseAmount.takeIf { s.serverActionHintsAvailable && it > 0 }
            ?: s.config.blindBet
        val maxRaise = s.serverMaxRaiseAmount.takeIf { s.serverActionHintsAvailable && it > 0 }
            ?: s.config.maxBet
        val exactBetOptions = s.serverExactBetOptions
            .filter { it > 0 }
            .sorted()
        val callActionType = when {
            s.serverActionHintsAvailable && s.serverPrimaryCallLabel.equals("CHAAL", ignoreCase = true) -> "CHAAL"
            s.serverActionHintsAvailable && s.serverPrimaryCallLabel.equals("BLIND", ignoreCase = true) -> "BLIND"
            me?.isSeen == true -> "CHAAL"
            else -> "BLIND"
        }

        return when (action) {
            PlayerAction.Pack -> "PACK" to 0L
            PlayerAction.Call -> callActionType to callAmount
            is PlayerAction.Raise -> {
                val amt = if (s.serverActionHintsAvailable && exactBetOptions.isNotEmpty()) {
                    // Pass the exact amount the user selected — do NOT snap to nearest option.
                    // Snapping can silently convert a 2× bet to 1× when the game state updates
                    // between the tap and this dispatch (race condition). The downstream
                    // validation in sendPlayerAction() will reject a stale amount cleanly.
                    action.amount
                } else {
                    action.amount.coerceIn(minRaise, maxRaise.coerceAtLeast(minRaise))
                }
                callActionType to amt
            }
            PlayerAction.Show -> "SHOW" to (s.serverShowAmount.takeIf { it > 0 } ?: callAmount)
            PlayerAction.SeeCards -> "SEE" to 0L
            PlayerAction.SideShowRequest -> "SIDESHOW" to (s.serverSideShowAmount.takeIf { it > 0 } ?: callAmount)
            PlayerAction.SideShowAccept -> "SIDESHOW_ACCEPT" to 0L
            PlayerAction.SideShowReject -> "SIDESHOW_REJECT" to 0L
            is PlayerAction.TipDealer -> "TIP" to action.amount
            else -> null
        }
    }

    private fun applySnapshot(snapshot: JSONObject) {
        lastSnapshot = snapshot
        val prevState = _state.value

        val tableFromSnapshot = snapshot.optString("table_id").takeIf { it.isNotBlank() }
            ?: snapshot.optString("id").takeIf { it.isNotBlank() }
        if (tableFromSnapshot != null) tableId = tableFromSnapshot
        if (tableFromSnapshot != null) {
            persistedResumeTableId = tableFromSnapshot
        }

        val stakes = snapshot.optLong("stakes", TableTiers.byId(tierId).blindBet)
        val rules = snapshot.optJSONObject("teen_patti_rules")
        val boot = rules?.optLong("boot_amount", stakes) ?: stakes
        val handObj = snapshot.optJSONObject("hand")
        val handPlayersJson = handObj?.optJSONArray("players")
        val potLimits = handObj?.optJSONObject("pot_limits")
        val nowMs = System.currentTimeMillis()
        val showdownRevealUntil = handObj?.optLong("showdown_reveal_until")?.takeIf { it > 0 }
        val phaseTimestamps = handObj?.optJSONObject("phase_timestamps")
        val dealingStartedAt = phaseTimestamps
            ?.optLong("dealing_started_at")
            ?.takeIf { it > 0 && it > (nowMs - MAX_PHASE_AGE_MS) }
        val actionStartedAt = phaseTimestamps
            ?.optLong("action_started_at")
            ?.takeIf { it > 0 && it > (nowMs - MAX_PHASE_AGE_MS) }
        val settlementStartedAt = phaseTimestamps
            ?.optLong("settlement_started_at")
            ?.takeIf { it > 0 && it > (nowMs - MAX_PHASE_AGE_MS) }
        val revealedCardsBySeat = parseSeatCardsMap(handObj?.optJSONObject("revealed_cards_by_seat"))
        val handRankLabelsBySeat = parseSeatStringMap(handObj?.optJSONObject("hand_rank_labels_by_seat"))
        val forcedShowReason = handObj?.optString("forced_show_reason")?.takeIf { it.isNotBlank() }
        val maxBet = potLimits?.optLong("max_bet_amount", rules?.optLong("max_bet_amount", boot * 64L) ?: (boot * 64L))
            ?: (rules?.optLong("max_bet_amount", boot * 64L) ?: (boot * 64L))
        val potLimit = potLimits?.optLong("max_pot_amount", boot * 512L) ?: (boot * 512L)
        val seenMultiplier = potLimits?.optInt("seen_multiplier", 2) ?: 2
        val maxBlindCount = rules?.optInt("max_blind_count", 4) ?: 4
        val tableConfig = TableConfig(
            tierName = "PvP",
            blindBet = boot,
            maxBet = maxBet,
            potLimit = potLimit,
            seenMultiplier = seenMultiplier,
            maxBlindCount = maxBlindCount
        )

        // FIX #8 — `is_seen`, `is_packed`, `contribution` live in hand.players[], not seats[]
        // Build a lookup map keyed by seat_index before parsing seats.
        val handPlayersBySeat: Map<Int, HandPlayerParsed> = buildHandPlayersMap(
            handPlayersJson
        )

        val seatsJson = snapshot.optJSONArray("seats") ?: JSONArray()
        val snapshotSeatCount = snapshot.optInt("seat_count", 0)
            .takeIf { it in 1..6 }
            ?: seatsJson.length().takeIf { it in 1..6 }
            ?: 5
        val parsedSeats = parseSeats(seatsJson)

        val orderedSeats = parsedSeats
            .sortedWith(compareBy<SeatParsed>({ if (it.userId == userId) 0 else 1 }, { it.seatIndex }))
        val hasMySeatInSnapshot = orderedSeats.any { it.userId == userId }

        val handId = handObj?.optString("hand_id")?.takeIf { it.isNotBlank() }
            ?: handObj?.optString("id")?.takeIf { it.isNotBlank() }
        if (!handId.isNullOrBlank()) {
            if (currentHandId != handId) {
                myPrivateCards = emptyList()
                privateCardsFetchForHand = null
                privateCardsFallbackForHand = null
                privateCardsFallbackJob?.cancel()
                privateCardsFallbackJob = null
                localSeenOverrideHandId = null
                lastForcedShowReasonKey = null
            }
            currentHandId = handId
        }
        val snapshotVersion = snapshot.optLong("version", 0L)
        if (!tableFromSnapshot.isNullOrBlank() && snapshotVersion > 0L) {
            persistedResumeVersion = snapshotVersion
            PvpSessionStore.saveTableSnapshotMeta(
                baseHttpUrl = baseHttpUrl,
                userId = userId,
                tableId = tableFromSnapshot,
                version = snapshotVersion,
                handId = handId
            )
        }
        maybeCompleteResumeBootstrap(tableFromSnapshot, hasMySeatInSnapshot, snapshotVersion)

        val phase = mapPhase(handObj?.optString("phase").orEmpty())

        val activeSeat = when {
            handObj == null -> -1
            handObj.has("active_seat") -> handObj.optInt("active_seat", -1)
            else -> handObj.optInt("current_turn_seat", -1)
        }
        val mySeatIndex = orderedSeats.firstOrNull { it.userId == userId }?.seatIndex
        val legalActionsBySeat = handObj?.optJSONObject("legal_actions_by_seat")
        val mySeatLegal = mySeatIndex?.let { seat ->
            legalActionsBySeat?.optJSONObject(seat.toString())
        }?.let { parseSeatLegalActions(it) }
        val pendingSideShowObj = handObj?.optJSONObject("pending_sideshow")
        val seatIndexToListIndex = orderedSeats
            .mapIndexed { idx, seat -> seat.seatIndex to idx }
            .toMap()
        val pendingSideShowFromIndex = pendingSideShowObj
            ?.optInt("requester_seat", -1)
            ?.takeIf { it >= 0 }
            ?.let { seatIndexToListIndex[it] }
        val pendingSideShowToIndex = pendingSideShowObj
            ?.optInt("target_seat", -1)
            ?.takeIf { it >= 0 }
            ?.let { seatIndexToListIndex[it] }
        val showdownWinnerSeat = handObj
            ?.optInt("showdown_winner_seat", -1)
            ?.takeIf { it >= 0 }
        val activePlayerIndex = orderedSeats.indexOfFirst { it.seatIndex == activeSeat }.let { idx ->
            if (idx >= 0) idx else -1  // -1 = no active player; avoids falsely marking local player active
        }
        val localDisplayName = AppPreferences.displayName().trim().ifBlank { shortName(userId) }
        val players = orderedSeats.map { seat ->
            val isMe = seat.userId == userId
            val handCards = if (isMe) myPrivateCards else emptyList()
            val hp = handPlayersBySeat[seat.seatIndex]
            // Per-hand seat state is authoritative from hand.players[] when present.
            // Current server snapshots do not send hand.players[], so seats[] values are used.
            val isPacked = hp?.folded ?: seat.isPacked
            val seenByServer = hp?.seen ?: seat.isSeen
            val isSeen = if (isMe && !currentHandId.isNullOrBlank() && localSeenOverrideHandId == currentHandId) {
                true
            } else {
                seenByServer
            }
            val currentBetForSeat = hp?.contribution ?: seat.currentBet
            PlayerState(
                id = seat.userId,
                name = if (isMe) {
                    localDisplayName
                } else {
                    seat.displayName.takeIf { it.isNotBlank() } ?: shortName(seat.userId)
                },
                avatarKey = seat.avatarUrl.takeIf { it.isNotBlank() },
                isBot = false,
                chips = seat.stack,
                // Supports both "status" (current backend) and "state" (alternate schema).
                isEliminated = seat.state != "playing" && seat.state != "sitting_out" && seat.stack <= 0,
                isPacked = isPacked,
                isSeen = isSeen,
                currentBet = currentBetForSeat,
                hand = handCards,
                tableHandsWon = seat.tableHandsWon,
                tableChipNet = seat.tableChipNet,
                seatIndex = seat.seatIndex,
                activeGift = seat.activeGift
            )
        }

        val currentBet = players.maxOfOrNull { it.currentBet }?.coerceAtLeast(boot) ?: boot
        val myChips = players.firstOrNull { it.id == userId }?.chips
            ?: mySeatIndex?.let { mySeat -> players.firstOrNull { it.seatIndex == mySeat }?.chips }
            ?: 0L

        val lastAction = handObj?.optString("last_action")
            ?.takeIf { it.isNotBlank() }
            ?: snapshot.optJSONObject("last_event")
                ?.optString("message")
                ?.takeIf { it.isNotBlank() }

        if (!lastAction.isNullOrBlank() && lastAction != lastLoggedAction) {
            pushLog(lastAction)
            lastLoggedAction = lastAction
        }
        if (!forcedShowReason.isNullOrBlank()) {
            val forcedKey = "${currentHandId ?: "-"}:$forcedShowReason"
            if (lastForcedShowReasonKey != forcedKey) {
                lastForcedShowReasonKey = forcedKey
                val prettyReason = forcedShowReason
                    .replace('_', ' ')
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                pushLogDeduped("Forced show: $prettyReason")
            }
        }

        val actorId = lastAction?.substringBefore(' ')
        val lastActorIndex = players.indexOfFirst { it.id == actorId }.takeIf { it >= 0 }

        val winnerIndex = showdownWinnerSeat
            ?.let { winnerSeat -> players.indexOfFirst { it.seatIndex == winnerSeat }.takeIf { it >= 0 } }
            ?: parseWinnerIndex(lastAction, players)
        val winAmount = handObj?.optLong("showdown_win_amount", 0L)?.takeIf { it > 0L }
            ?: parseWinnerAmount(lastAction)

        if (phase == GamePhase.ROUND_SETTLEMENT && !handId.isNullOrBlank() && winnerIndex != null &&
            handId != lastPersistedSettlementHandId
        ) {
            val winnerPlayer = players.getOrNull(winnerIndex)
            val meWon = winnerPlayer?.id == userId
            val title = if (meWon) "You won the last hand" else "You lost the last hand"
            val message = if (meWon && winAmount > 0L) {
                "You won ₹$winAmount in $handId."
            } else {
                "Result for $handId is ready. ${winnerPlayer?.name ?: "Opponent"} won."
            }
            PvpSessionStore.savePendingLastMatchResult(
                baseHttpUrl = baseHttpUrl,
                userId = userId,
                handId = handId,
                title = title,
                message = message
            )
            lastPersistedSettlementHandId = handId
            WalletRepository.requestRefresh()
            // Record mission + progression events (fire-and-forget).
            val capturedHandId = handId
            val capturedMeWon = meWon
            scope.launch {
                try {
                    MissionsApi.recordEvent("game_played")
                    if (privateTableId == null) {
                        ProgressionApi.recordEvent("game_played", capturedHandId)
                    }
                    if (capturedMeWon) {
                        MissionsApi.recordEvent("game_won")
                        if (privateTableId == null) {
                            ProgressionApi.recordEvent("game_won", "$capturedHandId-won")
                        }
                        DailyChallengesStore.recordWin()
                    }
                } catch (_: Exception) { /* server unreachable — syncs on next session */ }
            }
        }
        if (phase == GamePhase.WAITING_FOR_PLAYERS && handObj == null && lastPersistedSettlementHandId != null) {
            persistedResumeTableId = null
            persistedResumeVersion = 0L
            PvpSessionStore.clearTableMeta(baseHttpUrl, userId)
        }

        val roundNum = parseRoundFromHandId(currentHandId)

        val normalizedTurnDeadline = handObj?.optLong("turn_deadline")
            ?.takeIf { it > 0 }
            ?.let { raw -> maxOf(raw, System.currentTimeMillis()) }

        _state.value = GameState(
            tableId = tableId ?: "remote-table",
            seatCount = snapshotSeatCount,
            handId = currentHandId,
            phase = phase,
            pot = handObj?.optLong("pot", 0L) ?: 0L,
            myChips = myChips,
            activePlayerIndex = activePlayerIndex,
            activePlayerSeatIndex = activeSeat.takeIf { it >= 0 },
            mySeatIndex = mySeatIndex,
            players = players,
            lastActionText = lastAction,
            actionLog = actionLog.toList(),
            config = tableConfig,
            currentBet = currentBet,
            turnDeadlineEpochMs = normalizedTurnDeadline,
            turnTimeSeconds = handObj?.optInt("turn_time_seconds")?.takeIf { it > 0 }
                ?: rules?.optInt("turn_time_seconds")?.takeIf { it > 0 },
            showdownRevealUntilEpochMs = showdownRevealUntil,
            dealingStartedAtEpochMs = dealingStartedAt,
            actionStartedAtEpochMs = actionStartedAt,
            settlementStartedAtEpochMs = settlementStartedAt,
            revealedCardsBySeat = revealedCardsBySeat,
            handRankLabelsBySeat = handRankLabelsBySeat,
            serverActionHintsAvailable = legalActionsBySeat != null,
            serverHasSeatActionHints = mySeatLegal != null,
            canPackServer = mySeatLegal?.canPack ?: false,
            canSeeServer = mySeatLegal?.canSee ?: false,
            canCallServer = mySeatLegal?.canChaal ?: false,
            canRaiseServer = mySeatLegal?.canChaal ?: false,
            canShowServer = mySeatLegal?.canShow ?: false,
            canSideShowServer = mySeatLegal?.canSideShow ?: false,
            canSideShowAcceptServer = mySeatLegal?.canSideShowAccept ?: false,
            canSideShowRejectServer = mySeatLegal?.canSideShowReject ?: false,
            serverCallAmount = mySeatLegal?.callAmount ?: 0L,
            serverCurrentStakeAmount = mySeatLegal?.currentStakeAmount ?: 0L,
            serverExactBetOptions = mySeatLegal?.exactBetOptions ?: emptyList(),
            serverSecondaryBetAmount = mySeatLegal?.secondaryBetAmount ?: 0L,
            serverMinRaiseAmount = mySeatLegal?.minRaiseAmount ?: 0L,
            serverMaxRaiseAmount = mySeatLegal?.maxRaiseAmount ?: 0L,
            serverRaiseStepAmount = mySeatLegal?.raiseStepAmount ?: 0L,
            serverSupportedRaiseAmounts = mySeatLegal?.supportedRaiseAmounts ?: emptyList(),
            serverShowAmount = mySeatLegal?.showAmount ?: 0L,
            serverSideShowAmount = mySeatLegal?.sideShowAmount ?: 0L,
            serverPrimaryCallLabel = mySeatLegal?.primaryCallLabel,
            serverAmountUnitLabel = mySeatLegal?.amountUnitLabel,
            serverContextAction = mySeatLegal?.contextAction,
            serverDisabledReasons = mySeatLegal?.disabledReasons ?: emptyMap(),
            pendingSideShowFromIndex = pendingSideShowFromIndex,
            pendingSideShowToIndex = pendingSideShowToIndex,
            lastWinnerIndex = winnerIndex,
            lastWinAmount = winAmount,
            roundNumber = roundNum,
            roundSeed = 0L,
            matchSeed = 0L,
            actionCounter = clientSeq,
            terminationReason = null,
            connectionStatus = ConnectionStatus.CONNECTED,
            isResumingSession = false,
            isReconnectingSession = false,
            reconnectAttempt = 0,
            reconnectDeadlineEpochMs = null,
            lastActorIndex = lastActorIndex,
            giftFlights = prevState.giftFlights,
            isPrivateTable = snapshot.optBoolean("is_private", privateTableId != null),
            joinCode = snapshot.optString("join_code", "").ifBlank {
                if (privateTableId != null) prevState.joinCode else ""
            },
            hostUserId = snapshot.optString("host_user_id", "").ifBlank { prevState.hostUserId },
            privateStarted = snapshot.optBoolean("private_started",
                if (privateTableId != null) prevState.privateStarted else false),
            activeDealerId = snapshot.optString("active_dealer_id", prevState.activeDealerId),
            dealerTipEvents = prevState.dealerTipEvents,
            dealerSwitchedEvent = prevState.dealerSwitchedEvent,
            variation = GameVariation.fromId(snapshot.optString("variation", "classic")),
            wildJokerRanks = run {
                val variationId = snapshot.optString("variation", "classic")
                val gameVariation = GameVariation.fromId(variationId)
                if (gameVariation == GameVariation.AK47) {
                    val arr = rules?.optJSONArray("wildcard_ranks")
                    if (arr != null) {
                        (0 until arr.length()).map { arr.getInt(it) }.toSet()
                    } else {
                        setOf(14, 13, 4, 7) // AK47 default fallback: Ace, King, 4, 7
                    }
                } else emptySet()
            }
        )
        trace(
            "snapshot.apply",
            "table_id=${tableId ?: "-"} version=${snapshot.optLong("version", 0L)} hand_id=${currentHandId ?: "-"} phase=${phase.name} players=${players.size} active_index=$activePlayerIndex me_seen=${players.firstOrNull { it.id == userId }?.isSeen ?: (mySeatIndex?.let { mySeat -> players.firstOrNull { it.seatIndex == mySeat }?.isSeen } ?: false)} private_cards=${myPrivateCards.size} has_legal=${mySeatLegal != null} call=${mySeatLegal?.callAmount ?: 0L} raise=${mySeatLegal?.minRaiseAmount ?: 0L}-${mySeatLegal?.maxRaiseAmount ?: 0L} showdown_reveal=${showdownRevealUntil != null} revealed_seats=${revealedCardsBySeat.size} phase_ts=${listOfNotNull(dealingStartedAt, actionStartedAt, settlementStartedAt).size}"
        )

        val meSeen = players.firstOrNull { it.id == userId }?.isSeen
            ?: mySeatIndex?.let { mySeat -> players.firstOrNull { it.seatIndex == mySeat }?.isSeen }
            ?: false
        val session = sessionId
        val tableSnapshotId = tableId
        val handSnapshotId = currentHandId
        if (meSeen &&
            myPrivateCards.isEmpty() &&
            !session.isNullOrBlank() &&
            !tableSnapshotId.isNullOrBlank() &&
            !handSnapshotId.isNullOrBlank() &&
            privateCardsFetchForHand != handSnapshotId &&
            privateCardsFallbackForHand != handSnapshotId
        ) {
            privateCardsFallbackForHand = handSnapshotId
            privateCardsFallbackJob?.cancel()
            privateCardsFallbackJob = scope.launch {
                // Prefer WS PRIVATE_CARDS; use REST only as delayed fallback.
                delay(350)
                if (currentHandId != handSnapshotId) return@launch
                if (myPrivateCards.isNotEmpty()) return@launch
                if (privateCardsFetchForHand == handSnapshotId) return@launch
                privateCardsFetchForHand = handSnapshotId
                fetchPrivateCardsRest(tableSnapshotId, handSnapshotId, session)
                if (privateCardsFallbackForHand == handSnapshotId) {
                    privateCardsFallbackForHand = null
                }
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Build a map of seat_index → [HandPlayerParsed] from the hand.players JSON array.
     * FIX #6 #7 #8: folded/seen/contribution are per-hand-player, not per-seat.
     */
    private fun buildHandPlayersMap(players: JSONArray?): Map<Int, HandPlayerParsed> {
        if (players == null) return emptyMap()
        val map = mutableMapOf<Int, HandPlayerParsed>()
        for (i in 0 until players.length()) {
            val p = players.optJSONObject(i) ?: continue
            val seatIdx = p.optInt("seat_index", -1)
            if (seatIdx < 0) continue
            map[seatIdx] = HandPlayerParsed(
                folded       = p.optBoolean("folded", false),
                seen         = p.optBoolean("seen", false),
                contribution = p.optLong("contribution", 0L)
            )
        }
        return map
    }

    private fun parseWinnerIndex(lastAction: String?, players: List<PlayerState>): Int? {
        if (lastAction.isNullOrBlank()) return null
        if (!lastAction.contains(" won ", ignoreCase = true)) return null
        val winnerToken = lastAction.substringBefore(" won ").trim()
        return players.indexOfFirst { it.id == winnerToken || it.name.equals(winnerToken, ignoreCase = true) }
            .takeIf { it >= 0 }
    }

    private fun parseWinnerAmount(lastAction: String?): Long {
        if (lastAction.isNullOrBlank()) return 0L
        val amountToken = lastAction.substringAfterLast(' ', "0")
        return amountToken.toLongOrNull() ?: 0L
    }

    private fun formatChips(value: Long): String =
        NumberFormat.getIntegerInstance(Locale.US).format(value)

    private fun mapPhase(raw: String): GamePhase {
        return when (raw.lowercase(Locale.ROOT)) {
            "boot"       -> GamePhase.ROUND_BOOT_COLLECTION
            "dealing"    -> GamePhase.ROUND_DEALING
            "action"     -> GamePhase.ROUND_BETTING
            "showdown"   -> GamePhase.ROUND_SHOWDOWN
            "settlement" -> GamePhase.ROUND_SETTLEMENT
            "ended"      -> GamePhase.ROUND_WINNER_CELEBRATION
            else         -> GamePhase.WAITING_FOR_PLAYERS
        }
    }

    // Supports both current backend seat schema (seat_index/status/is_seen/is_packed/current_bet)
    // and alternate schema variants (index/state/...).
    private fun parseSeats(seats: JSONArray): List<SeatParsed> {
        val out = mutableListOf<SeatParsed>()
        for (i in 0 until seats.length()) {
            val item = seats.optJSONObject(i) ?: continue
            val user = item.optString("user_id")
            if (user.isBlank()) continue
            out += SeatParsed(
                seatIndex = if (item.has("seat_index")) item.optInt("seat_index", i) else item.optInt("index", i),
                userId    = user,
                displayName = item.optString("display_name"),
                avatarUrl = item.optString("avatar_url"),
                stack     = item.optLong("stack", 0L),
                state     = item.optString("status").takeIf { it.isNotBlank() }
                    ?: item.optString("state", "playing"),
                isSeen    = item.optBoolean("is_seen", false),
                isPacked  = item.optBoolean("is_packed", false),
                currentBet = item.optLong("current_bet", 0L),
                tableHandsWon = item.optInt("table_hands_won", 0),
                tableChipNet = item.optLong("table_chip_net", 0L),
                activeGift = parseActiveGift(item.optJSONObject("active_gift"))
            )
        }
        return out
    }

    private fun parseCards(cards: JSONArray?): List<Card> {
        if (cards == null) return emptyList()
        val out = mutableListOf<Card>()
        for (i in 0 until cards.length()) {
            val c = cards.optJSONObject(i) ?: continue
            val rank = c.optInt("rank", 2)
            val suit = c.optInt("suit", 1)
            val model = Card(
                rank = Rank.entries.firstOrNull { it.value == rank } ?: Rank.TWO,
                suit = when (suit) {
                    1    -> Suit.SPADES
                    2    -> Suit.HEARTS
                    3    -> Suit.DIAMONDS
                    4    -> Suit.CLUBS
                    else -> Suit.SPADES
                }
            )
            out += model
        }
        return out
    }

    private fun parseSeatCardsMap(obj: JSONObject?): Map<Int, List<Card>> {
        if (obj == null) return emptyMap()
        val out = mutableMapOf<Int, List<Card>>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val seat = k.toIntOrNull() ?: continue
            out[seat] = parseCards(obj.optJSONArray(k))
        }
        return out
    }

    private fun parseSeatStringMap(obj: JSONObject?): Map<Int, String> {
        if (obj == null) return emptyMap()
        val out = mutableMapOf<Int, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val seat = k.toIntOrNull() ?: continue
            val v = obj.optString(k)
            if (v.isNotBlank()) out[seat] = v
        }
        return out
    }

    private fun parseActiveGift(obj: JSONObject?): ActiveGift? {
        if (obj == null) return null
        val giftId = obj.optString("giftId").trim().ifBlank { return null }
        return ActiveGift(
            giftId = giftId,
            displayName = obj.optString("displayName").trim().ifBlank { giftId },
            animationKey = obj.optString("animationKey").trim(),
            chipCost = obj.optLong("chipCost", 0L),
            fromUserId = obj.optString("fromUserId").trim(),
            sentAtEpochMs = obj.optLong("sentAt", 0L)
        )
    }

    private fun parseGiftFlightEvent(payload: JSONObject?): GiftFlightEvent? {
        if (payload == null) return null
        val eventId = payload.optString("event_id").trim()
        if (eventId.isBlank()) return null
        val giftObj = payload.optJSONObject("gift")
        val giftId = giftObj?.optString("giftId")?.trim().orEmpty()
        if (giftId.isBlank()) return null
        val targetSeats = buildList {
            val arr = payload.optJSONArray("target_seats") ?: return@buildList
            for (i in 0 until arr.length()) {
                val seat = arr.optInt(i, -1)
                if (seat >= 0) add(seat)
            }
        }
        return GiftFlightEvent(
            eventId = eventId,
            fromSeatIndex = payload.optInt("from_seat", -1),
            targetSeatIndexes = targetSeats,
            giftId = giftId,
            displayName = giftObj?.optString("displayName")?.trim().orEmpty().ifBlank { giftId },
            animationKey = giftObj?.optString("animationKey")?.trim().orEmpty(),
            targetAll = payload.optBoolean("target_all", false),
            totalCost = payload.optLong("total_cost", 0L),
            sentAtEpochMs = payload.optLong("sent_at", 0L)
        )
    }

    private fun parseReactionEvent(payload: JSONObject?): ReactionEvent? {
        if (payload == null) return null
        val eventId = payload.optString("event_id").trim()
        if (eventId.isBlank()) return null
        val reactionId = payload.optString("reaction_id").trim()
        if (reactionId.isBlank()) return null
        return ReactionEvent(
            eventId = eventId,
            fromUserId = payload.optString("from_user_id").trim(),
            fromSeat = payload.optInt("from_seat", -1),
            fromName = payload.optString("from_name").trim(),
            reactionId = reactionId,
            emoji = payload.optString("emoji").trim().ifBlank { reactionId },
            displayName = payload.optString("display_name").trim().ifBlank { reactionId },
            sentAtEpochMs = payload.optLong("sent_at", 0L)
        )
    }

    private fun parseQuickMessageEvent(payload: JSONObject?): QuickMessageEvent? {
        if (payload == null) return null
        val eventId = payload.optString("event_id").trim()
        if (eventId.isBlank()) return null
        val messageText = payload.optString("message_text").trim()
        if (messageText.isBlank()) return null
        return QuickMessageEvent(
            eventId = eventId,
            fromUserId = payload.optString("from_user_id").trim(),
            fromSeat = payload.optInt("from_seat", -1),
            fromName = payload.optString("from_name").trim(),
            messageId = payload.optLong("message_id", 0L),
            messageText = messageText,
            sentAtEpochMs = payload.optLong("sent_at", 0L)
        )
    }

    private fun parseStringStringMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val out = mutableMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.optString(key)
            if (value.isNotBlank()) out[key] = value
        }
        return out
    }

    private fun parseSeatLegalActions(obj: JSONObject): SeatLegalActionsParsed {
        val supportedRaiseAmounts = buildList {
            val arr = obj.optJSONArray("supported_raise_amounts") ?: return@buildList
            for (i in 0 until arr.length()) {
                val v = arr.optLong(i, Long.MIN_VALUE)
                if (v != Long.MIN_VALUE) add(v)
            }
        }
        return SeatLegalActionsParsed(
            canPack = obj.optBoolean("can_pack", false),
            canSee = obj.optBoolean("can_see", false),
            canChaal = obj.optBoolean("can_chaal", false),
            canShow = obj.optBoolean("can_show", false),
            canSideShow = obj.optBoolean("can_sideshow", false),
            canSideShowAccept = obj.optBoolean("can_sideshow_accept", false),
            canSideShowReject = obj.optBoolean("can_sideshow_reject", false),
            callAmount = obj.optLong("call_amount", 0L),
            currentStakeAmount = obj.optLong("current_stake_amount", 0L),
            exactBetOptions = buildList {
                val arr = obj.optJSONArray("exact_bet_options") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val v = arr.optLong(i, Long.MIN_VALUE)
                    if (v != Long.MIN_VALUE) add(v)
                }
            },
            secondaryBetAmount = obj.optLong("secondary_bet_amount", 0L),
            minRaiseAmount = obj.optLong("min_raise_amount", 0L),
            maxRaiseAmount = obj.optLong("max_raise_amount", 0L),
            raiseStepAmount = obj.optLong("raise_step_amount", 0L),
            supportedRaiseAmounts = supportedRaiseAmounts,
            showAmount = obj.optLong("show_amount", 0L),
            sideShowAmount = obj.optLong("sideshow_amount", 0L),
            primaryCallLabel = obj.optString("call_action_type").takeIf { it.isNotBlank() }
                ?: obj.optString("primary_call_label").takeIf { it.isNotBlank() },
            amountUnitLabel = obj.optString("amount_unit_label").takeIf { it.isNotBlank() },
            contextAction = obj.optString("context_action").takeIf { it.isNotBlank() }?.lowercase(),
            disabledReasons = parseStringStringMap(obj.optJSONObject("disabled_reasons"))
        )
    }

    private fun parseRoundFromHandId(handId: String?): Int {
        if (handId.isNullOrBlank()) return 1
        return handId.substringAfterLast('_').toIntOrNull() ?: 1
    }

    private fun shortName(userId: String): String {
        // Prefer the MVP profile label if available, else truncate
        return PlayerIdentity.allProfiles.firstOrNull { it.id == userId }?.label
            ?: userId.take(8)
    }

    private fun nextClientSeq(): Long {
        if (clientSeq <= 0L || clientSeq == Long.MAX_VALUE) {
            clientSeq = 1L
        }
        return clientSeq++
    }

    private fun pushLog(line: String) {
        if (line.isBlank()) return
        actionLog.removeAll { it == line }
        actionLog.addFirst(line)
        while (actionLog.size > MAX_ACTION_LOG_ENTRIES) actionLog.removeLast()
        _state.update { it.copy(lastActionText = line, actionLog = actionLog.toList()) }
    }

    private fun pushLogDeduped(line: String, windowMs: Long = 1200L) {
        if (line.isBlank()) return
        val now = System.currentTimeMillis()
        if (lastUiMessage == line && (now - lastUiMessageAtMs) < windowMs) return
        lastUiMessage = line
        lastUiMessageAtMs = now
        pushLog(line)
    }

    private fun markDisconnectedAndRetry(message: String) {
        val now = System.currentTimeMillis()
        if (reconnectGraceDeadlineMs == null || now > (reconnectGraceDeadlineMs ?: 0L)) {
            reconnectGraceDeadlineMs = now + RECONNECT_GRACE_MS
        }
        val withinGrace = now <= (reconnectGraceDeadlineMs ?: 0L)
        val status = if (withinGrace) ConnectionStatus.DISCONNECTED else ConnectionStatus.DESYNCED
        pushLogDeduped(message, windowMs = 2_500L)
        _state.update {
            it.copy(
                connectionStatus = status,
                isResumingSession = false,
                isReconnectingSession = true,
                reconnectAttempt = reconnectAttempt,
                reconnectDeadlineEpochMs = reconnectGraceDeadlineMs,
                sessionTakenOver = false,
                sessionTakenOverMessage = null
            )
        }
        if (reconnectJob?.isActive == true) return
        reconnectJob = scope.launch {
            while (isActive && !shutdownRequested) {
                if (reconnectAttempt >= RECONNECT_MAX_AUTO_ATTEMPTS) {
                    _state.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.DESYNCED,
                            isResumingSession = false,
                            isReconnectingSession = false,
                            reconnectAttempt = reconnectAttempt,
                            reconnectDeadlineEpochMs = reconnectGraceDeadlineMs,
                            sessionTakenOver = false,
                            sessionTakenOverMessage = null
                        )
                    }
                    return@launch
                }
                val delayMs = ((reconnectAttempt + 1) * 1_000L).coerceAtMost(RECONNECT_RETRY_MAX_DELAY_MS)
                reconnectAttempt += 1
                delay(delayMs)
                if (shutdownRequested) return@launch
                if (webSocket != null) return@launch
                val loopNow = System.currentTimeMillis()
                val graceActive = loopNow <= (reconnectGraceDeadlineMs ?: 0L)
                _state.update {
                    it.copy(
                        connectionStatus = if (graceActive) ConnectionStatus.CONNECTING else ConnectionStatus.DESYNCED,
                        isResumingSession = false,
                        isReconnectingSession = true,
                        reconnectAttempt = reconnectAttempt,
                        reconnectDeadlineEpochMs = reconnectGraceDeadlineMs,
                        sessionTakenOver = false,
                        sessionTakenOverMessage = null
                    )
                }
                connectWebSocket()
                delay(1_200L)
                if (_state.value.connectionStatus == ConnectionStatus.CONNECTED) return@launch
            }
        }
    }

    private fun failState(message: String, status: ConnectionStatus = ConnectionStatus.ERROR) {
        pushLog(message)
        _state.update {
            it.copy(
                phase = GamePhase.WAITING_FOR_PLAYERS,
                connectionStatus = status,
                isResumingSession = false,
                isReconnectingSession = false,
                reconnectAttempt = 0,
                reconnectDeadlineEpochMs = null,
                sessionTakenOver = false,
                sessionTakenOverMessage = null,
                lastActionText = message,
                actionLog = actionLog.toList()
            )
        }
    }

    private fun fetchPrivateCardsRest(table: String, hand: String, session: String) {
        runCatching {
            trace("rest.private_cards.request", "table_id=$table hand_id=$hand session_id=${session.take(8)}")
            val reqBody = JSONObject().put("hand_id", hand)
            val request = requestBuilderWithAuth("$baseHttpUrl/v1/tables/$table/private-cards")
                .header("X-Session-ID", session)
                .post(reqBody.toString().toRequestBody(jsonMedia))
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("private-cards HTTP ${resp.code}")
                }
                val root = JSONObject(resp.body?.string().orEmpty())
                myPrivateCards = parseCards(root.optJSONArray("cards"))
                trace("rest.private_cards.response", "table_id=$table hand_id=$hand count=${myPrivateCards.size}")
            }
            lastSnapshot?.let { applySnapshot(it) }
        }.onFailure {
            trace("rest.private_cards.error", "table_id=$table hand_id=$hand message=${it.message ?: "unknown"}")
            if (privateCardsFetchForHand == hand) {
                privateCardsFetchForHand = null
            }
            // Keep silent; ws PRIVATE_CARDS may still arrive.
        }
    }

    private fun postJson(url: String, payload: JSONObject): String {
        val body = payload.toString().toRequestBody(jsonMedia)
        val req = requestBuilderWithAuth(url).post(body).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("${resp.code}: ${resp.body?.string().orEmpty()}")
            }
            return resp.body?.string().orEmpty()
        }
    }

    private fun requestBuilderWithAuth(url: String): Request.Builder {
        val builder = Request.Builder().url(url)
        val jwt = AuthTokenStore.jwt?.takeIf { it.isNotBlank() }
        if (!jwt.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $jwt")
        } else {
            // Local-dev fallback when token is unavailable; server only accepts this in dev mode.
            builder.header("X-Debug-User-Id", userId)
        }
        return builder
    }

    /**
     * Explicit user-exit path: release the server seat, then close WebSocket/session state.
     */
    suspend fun leaveAndClose(): Boolean {
        shutdownRequested = true
        val table = tableId
        trace("engine.leave_and_close", "table_id=${table ?: "-"}")
        // Notify server immediately via WS so other players see the seat removed without
        // waiting for the HTTP /leave round-trip.
        if (!table.isNullOrBlank()) {
            val ws = webSocket
            if (ws != null) {
                sendWs(ws, JSONObject().put("type", "PLAYER_LEAVE").put("table_id", table), "PLAYER_LEAVE")
            }
        }
        val leaveSucceeded = if (!table.isNullOrBlank()) leaveWithRetry(table) else true
        clearRuntimeAndPersistedSessionState()
        WalletRepository.requestRefresh()
        return leaveSucceeded
    }

    private suspend fun leaveWithRetry(table: String): Boolean {
        val maxAttempts = 3
        for (attempt in 1..maxAttempts) {
            val ok = runCatching {
                postJson(
                    "$baseHttpUrl/v1/tables/$table/leave",
                    JSONObject().put("user_id", userId)
                )
                true
            }.onFailure { err ->
                trace(
                    "engine.leave.error",
                    "attempt=$attempt/$maxAttempts message=${err.message ?: "unknown"}"
                )
            }.getOrElse { false }
            if (ok) return true
            if (attempt < maxAttempts) {
                val backoffMs = (attempt * 500L).coerceAtMost(1_500L)
                delay(backoffMs)
            }
        }
        return false
    }

    fun close() {
        trace("engine.close", "table_id=${tableId ?: "-"}")
        scope.launch { leaveAndClose() }
    }

    /**
     * Stand Up (immediate): calls /leave so the server packs the player and frees their seat,
     * but keeps the WebSocket open so the client can watch the remaining hand as a spectator.
     * Resume is disabled (session metadata cleared). Wallet is refreshed.
     */
    suspend fun standUpAndWatch(): Boolean {
        val table = tableId ?: return false
        trace("engine.stand_up_and_watch", "table_id=$table")
        // Notify server immediately via WS so other players see the seat removed without
        // waiting for the HTTP /leave round-trip.
        val ws = webSocket
        if (ws != null) {
            sendWs(ws, JSONObject().put("type", "PLAYER_LEAVE").put("table_id", table), "PLAYER_LEAVE")
        }
        val ok = leaveWithRetry(table)
        // Clear session/table metadata to disable resume, but do NOT close the WebSocket.
        // The open WebSocket keeps the client subscribed to table snapshots for spectator mode.
        sessionId = null
        persistedResumeVersion = 0L
        persistedResumeTableId = null
        PvpSessionStore.clearSession(baseHttpUrl, userId)
        PvpSessionStore.clearTableMeta(baseHttpUrl, userId)
        privateCardsFallbackJob?.cancel()
        privateCardsFallbackJob = null
        WalletRepository.requestRefresh()
        _state.update { it.copy(isSpectating = true) }
        return ok
    }

    /**
     * Stand Up Next Round: marks the server seat with WantsToLeaveAfterHand=true.
     * The player finishes the current hand normally; after it settles the server calls
     * /leave automatically, which the client receives as a snapshot update → spectator mode.
     */
    suspend fun markStandUpNextRound(): Boolean {
        val table = tableId ?: return false
        trace("engine.stand_up_next_round", "table_id=$table")
        return runCatching {
            withContext(Dispatchers.IO) {
                postJson(
                    "$baseHttpUrl/v1/tables/$table/stand-up-next-round",
                    JSONObject().put("user_id", userId)
                )
            }
            true
        }.onFailure { err ->
            trace("engine.stand_up_next_round.error", "message=${err.message ?: "unknown"}")
        }.getOrElse { false }
    }

    /**
     * Local-only shutdown path used when another device takes over this account session.
     * Does not call /leave so the active device keeps seat ownership and game continuity.
     */
    suspend fun closeAfterSessionTakeover() {
        shutdownRequested = true
        trace("engine.close_after_takeover", "table_id=${tableId ?: "-"}")
        clearRuntimeAndPersistedSessionState()
    }

    private fun clearRuntimeAndPersistedSessionState() {
        takeAndClearWebSocket()?.close(1000, "client closed")
        stopHeartbeatLoop()
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempt = 0
        reconnectGraceDeadlineMs = null
        resumeBootstrapJoinFallbackJob?.cancel()
        resumeBootstrapJoinFallbackJob = null
        resumeBootstrapInProgress = false
        resumeBootstrapTargetTableId = null
        resumeBootstrapRecoveredSeat = false
        sessionId = null
        persistedResumeVersion = 0L
        persistedResumeTableId = null
        PvpSessionStore.clearSession(baseHttpUrl, userId)
        PvpSessionStore.clearTableMeta(baseHttpUrl, userId)
        privateCardsFallbackJob?.cancel()
        privateCardsFallbackJob = null
    }

    /**
     * Temporary disconnect for lifecycle teardown. Preserves persisted session/table metadata
     * so the next engine instance can attempt RESUME bootstrap.
     */
    fun disconnectForLifecycle() {
        shutdownRequested = true
        trace("engine.disconnect_lifecycle", "table_id=${tableId ?: "-"}")
        takeAndClearWebSocket()?.close(1000, "lifecycle disconnect")
        stopHeartbeatLoop()
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempt = 0
        reconnectGraceDeadlineMs = null
        resumeBootstrapJoinFallbackJob?.cancel()
        resumeBootstrapJoinFallbackJob = null
        resumeBootstrapInProgress = false
        resumeBootstrapTargetTableId = null
        resumeBootstrapRecoveredSeat = false
        privateCardsFallbackJob?.cancel()
        privateCardsFallbackJob = null
        _state.update {
            it.copy(
                connectionStatus = ConnectionStatus.DISCONNECTED,
                reconnectAttempt = 0,
                reconnectDeadlineEpochMs = null,
                sessionTakenOver = false,
                sessionTakenOverMessage = null
            )
        }
    }

    /**
     * Reconnect path paired with [disconnectForLifecycle].
     * Uses persisted session/table metadata so table resume is attempted first.
     */
    fun reconnectForLifecycle() {
        if (!shutdownRequested && (webSocket != null || reconnectJob?.isActive == true || resumeBootstrapInProgress)) {
            return
        }
        shutdownRequested = false
        val shouldResume = shouldAttemptDirectResumeBootstrap()
        _state.update {
            it.copy(
                connectionStatus = ConnectionStatus.CONNECTING,
                isResumingSession = shouldResume,
                isReconnectingSession = !shouldResume,
                reconnectAttempt = 0,
                reconnectDeadlineEpochMs = null,
                sessionTakenOver = false,
                sessionTakenOverMessage = null
            )
        }
        scope.launch {
            if (shouldAttemptDirectResumeBootstrap()) {
                attemptDirectResumeBootstrap()
            } else {
                joinTableAndConnect()
            }
        }
    }

    private fun sendWs(webSocket: WebSocket, json: JSONObject, label: String) {
        val payload = json.toString()
        Log.d("GAME_SOCKET", "SEND: $payload")
        trace("ws.out", "$label payload=$payload")
        webSocket.send(payload)
    }

    private fun clearWebSocketIfCurrent(candidate: WebSocket) {
        synchronized(webSocketLock) {
            if (webSocket === candidate) {
                webSocket = null
            }
        }
    }

    private fun takeAndClearWebSocket(): WebSocket? {
        synchronized(webSocketLock) {
            val ws = webSocket
            webSocket = null
            return ws
        }
    }

    private fun startHeartbeatLoop(socket: WebSocket) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && !shutdownRequested) {
                delay(HEARTBEAT_INTERVAL_MS)
                val activeSocket = synchronized(webSocketLock) {
                    if (webSocket === socket) webSocket else null
                } ?: break
                // Transport-level keepalive used by server to track seat liveness.
                activeSocket.send(JSONObject().put("type", "PING").toString())
            }
        }
    }

    private fun stopHeartbeatLoop() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    private fun subscribeTableWs(webSocket: WebSocket, table: String) {
        if (table.isBlank()) return
        sendWs(
            webSocket,
            JSONObject()
                .put("type", "SUBSCRIBE_TABLE")
                .put("table_id", table),
            "SUBSCRIBE_TABLE"
        )
    }

    private fun trace(event: String, msg: String) {
        Log.d(TAG, "$event | $msg")
    }

    private fun restorePersistedSessionState() {
        val persisted = PvpSessionStore.load(baseHttpUrl, userId)
        sessionId = persisted.sessionId
        persistedResumeTableId = persisted.lastTableId
        persistedResumeVersion = persisted.lastTableVersion
        if (!persisted.sessionId.isNullOrBlank() || !persisted.lastTableId.isNullOrBlank()) {
            trace(
                "session.restore",
                "session_id=${persisted.sessionId?.take(12) ?: "-"} table_id=${persisted.lastTableId ?: "-"} version=${persisted.lastTableVersion}"
            )
        }
    }

    private fun persistSessionId() {
        PvpSessionStore.saveSessionId(baseHttpUrl, userId, sessionId)
    }

    private fun maybeCompleteResumeBootstrap(
        snapshotTableId: String?,
        hasMySeat: Boolean,
        snapshotVersion: Long
    ) {
        if (!resumeBootstrapInProgress) return
        val target = resumeBootstrapTargetTableId ?: return
        if (snapshotTableId != target) return
        if (!hasMySeat) {
            trace(
                "resume.bootstrap_snapshot",
                "table_id=$target version=$snapshotVersion has_my_seat=false"
            )
            return
        }
        resumeBootstrapRecoveredSeat = true
        resumeBootstrapInProgress = false
        resumeBootstrapJoinFallbackJob?.cancel()
        resumeBootstrapJoinFallbackJob = null
        _state.update { it.copy(isResumingSession = false, isReconnectingSession = false, reconnectAttempt = 0, reconnectDeadlineEpochMs = null) }
        trace(
            "resume.bootstrap_success",
            "table_id=$target version=$snapshotVersion"
        )
    }

    // ── Internal data models ──────────────────────────────────────────────────

    private data class SeatParsed(
        val seatIndex: Int,
        val userId: String,
        val displayName: String,
        val avatarUrl: String,
        val stack: Long,
        val state: String,   // "playing" | "sitting_out" | "reserved" | "empty"
        val isSeen: Boolean,
        val isPacked: Boolean,
        val currentBet: Long,
        val tableHandsWon: Int,
        val tableChipNet: Long,
        val activeGift: ActiveGift?
    )

    /** Per-hand per-player data from hand.players[] — keyed separately from seats. */
    private data class HandPlayerParsed(
        val folded: Boolean,
        val seen: Boolean,
        val contribution: Long
    )

    private data class SeatLegalActionsParsed(
        val canPack: Boolean,
        val canSee: Boolean,
        val canChaal: Boolean,
        val canShow: Boolean,
        val canSideShow: Boolean,
        val canSideShowAccept: Boolean,
        val canSideShowReject: Boolean,
        val callAmount: Long,
        val currentStakeAmount: Long,
        val exactBetOptions: List<Long>,
        val secondaryBetAmount: Long,
        val minRaiseAmount: Long,
        val maxRaiseAmount: Long,
        val raiseStepAmount: Long,
        val supportedRaiseAmounts: List<Long>,
        val showAmount: Long,
        val sideShowAmount: Long,
        val primaryCallLabel: String?,
        val amountUnitLabel: String?,
        val contextAction: String?,
        val disabledReasons: Map<String, String>
    )
}
