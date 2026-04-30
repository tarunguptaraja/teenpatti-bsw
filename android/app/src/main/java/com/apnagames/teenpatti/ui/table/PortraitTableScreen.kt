package com.apnagames.teenpatti.ui.table

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.NinePatchDrawable
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.core.graphics.toColorInt
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.DealerCatalogApi
import com.apnagames.teenpatti.data.DealerCatalogApi.TipPreset
import com.apnagames.teenpatti.data.GiftCatalogApi
import com.apnagames.teenpatti.data.TableVisualConfig
import com.apnagames.teenpatti.data.computePlayerTagLocally
import com.apnagames.teenpatti.presentation.table.ConnectionUiMode
import com.apnagames.teenpatti.presentation.table.PlayerUi
import com.apnagames.teenpatti.presentation.table.TableUiAction
import com.apnagames.teenpatti.presentation.table.TableUiState
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.ui.sound.GameHapticsManager
import com.apnagames.teenpatti.ui.sound.GameSoundManager
import com.apnagames.teenpatti.ui.table.components.PortraitTableScene
import com.apnagames.teenpatti.ui.theme.TeenPattiPalette
import com.apnagames.teenpatti.ui.theme.TeenpattiTheme
import com.apnagames.teenpatti.utils.montserrat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

@Composable
private fun TiledBackground(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bgResId = remember { TableVisualConfig.selectedBgResId() }
    val tileBitmap = remember(context, bgResId) {
        val full = BitmapFactory.decodeResource(context.resources, bgResId) ?: return@remember null
        val w = (full.width / 8).coerceAtLeast(1)
        val h = (full.height / 8).coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(full, w, h, true)
        if (full != scaled) full.recycle()
        scaled.asImageBitmap()
    }
    Box(modifier = modifier) {
        if (tileBitmap != null && false) {
            val tiledBrush = remember(tileBitmap) {
                ShaderBrush(
                    ImageShader(
                        image = tileBitmap,
                        tileModeX = TileMode.Repeated,
                        tileModeY = TileMode.Repeated
                    )
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(brush = tiledBrush)
            )
        } else {
            Image(
                painter = painterResource(id = bgResId),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortraitTableScreen(
    state: TableUiState, onAction: (TableUiAction) -> Unit, onOpenShop: () -> Unit = {}
) {
    var showMenu by remember { mutableStateOf(false) }
    var showSlideMenu by remember { mutableStateOf(false) }
    var showReplayDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showAk47RulesDialog by remember { mutableStateOf(false) }
    var showMuflisRulesDialog by remember { mutableStateOf(false) }
    var tipAnimationTrigger by remember { mutableStateOf<Long?>(null) }
    var showSwitchDealerSheet by remember { mutableStateOf(false) }
    var dealerCatalog by remember { mutableStateOf(DealerCatalogApi.currentCatalog()) }
    var showActionMessages by rememberSaveable { mutableStateOf(true) }
    var seedInput by rememberSaveable { mutableStateOf("") }
    var actionToast by remember { mutableStateOf<String?>(null) }
    var infoToast by remember { mutableStateOf<String?>(null) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    // Tracks which menu option triggered the leave-confirm dialog so "Yes" dispatches the right action.
    var pendingLeaveAction by remember { mutableStateOf<TableUiAction>(TableUiAction.ExitClicked) }
    var selectedProfilePlayerId by remember { mutableStateOf<String?>(null) }
    var lastGameplayTapAtMs by remember { mutableStateOf(0L) }
    var showGiftStoreSheet by remember { mutableStateOf(false) }
    var showEmojiSheet by remember { mutableStateOf(false) }
    var giftTargetPlayer by remember { mutableStateOf<PlayerUi?>(null) }
    var sendGiftToAll by remember { mutableStateOf(false) }
    var pendingActionToast by remember { mutableStateOf<String?>(null) }
    var giftSheetDismissedUntilMs by remember { mutableStateOf(0L) }
    var giftCatalog by remember { mutableStateOf(GiftCatalogApi.currentCatalog()) }
    var giftCatalogLoading by remember { mutableStateOf(false) }
    var giftCatalogError by remember { mutableStateOf<String?>(null) }
    val giftSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedProfilePlayer = selectedProfilePlayerId?.let { id ->
        state.players.firstOrNull { it.id == id }
    }

    // Check if we are in Preview mode to avoid initializing sound systems that might crash
    val isPreview = LocalInspectionMode.current
    val soundManager =
        remember(context, isPreview) { if (isPreview) null else GameSoundManager(context) }
    val hapticsManager =
        remember(context, isPreview) { if (isPreview) null else GameHapticsManager(context) }

    fun loadGiftCatalog() {
        if (giftCatalogLoading) return
        scope.launch {
            giftCatalogLoading = true
            giftCatalogError = null
            val result = runCatching {
                withContext(Dispatchers.IO) { GiftCatalogApi.fetchCatalog() }
            }
            result.onSuccess {
                giftCatalog = it
            }.onFailure { e ->
                giftCatalog = GiftCatalogApi.currentCatalog()
                giftCatalogError = e.message ?: "Failed to load gift catalog"
            }
            giftCatalogLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadGiftCatalog()
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { DealerCatalogApi.fetchCatalog() } }.onSuccess {
                dealerCatalog = it
            }
        }
    }

    LaunchedEffect(actionToast) {
        actionToast?.let { delay(1500); actionToast = null }
    }
    LaunchedEffect(showGiftStoreSheet, pendingActionToast) {
        if (!showGiftStoreSheet && !pendingActionToast.isNullOrBlank()) {
            actionToast = pendingActionToast
            pendingActionToast = null
        }
    }
    LaunchedEffect(infoToast) {
        infoToast?.let { delay(5000); infoToast = null }
    }
    LaunchedEffect(state.isConnectionResuming, state.isConnectionReconnecting) {
        if (state.isConnectionResuming || state.isConnectionReconnecting) {
            actionToast = null
        }
    }

    // Return to home if player is alone in WAITING phase for too long.
    // Restarts (and cancels) automatically when someone joins.
    val isAloneWaiting =
        state.phaseText == "WAITING" && state.players.size <= 1 && state.isConnectionLive
    LaunchedEffect(isAloneWaiting) {
        if (!isAloneWaiting) return@LaunchedEffect
        val totalSecs = 20
        for (remaining in totalSecs downTo 1) {
            if (remaining <= 10) {
                actionToast = "No players found. Returning to home in $remaining..."
            }
            delay(1000)
        }
        actionToast = null
        onAction(TableUiAction.ExitClicked)
    }
    fun isGameplayTapAction(action: TableUiAction): Boolean = when (action) {
        TableUiAction.CallClicked, TableUiAction.PackClicked, TableUiAction.ShowClicked, TableUiAction.SideShowClicked, TableUiAction.SideShowAcceptClicked, TableUiAction.SideShowRejectClicked -> true

        is TableUiAction.RaiseClicked -> true
        is TableUiAction.SendGiftClicked -> true
        else -> false
    }

    val wrappedOnAction: (TableUiAction) -> Unit = { action: TableUiAction ->
        var blocked = false
        if (isGameplayTapAction(action)) {
            val now = System.currentTimeMillis()
            if (now - lastGameplayTapAtMs < 220L) {
                blocked = true
            } else {
                lastGameplayTapAtMs = now
            }
        }
        if (!blocked) {
            if (isGameplayTapAction(action)) {
                when (action) {
                    TableUiAction.ShowClicked, TableUiAction.SideShowClicked, TableUiAction.SideShowAcceptClicked -> hapticsManager?.performTapPrimary()

                    TableUiAction.SideShowRejectClicked -> hapticsManager?.performTapSecondary()
                    else -> hapticsManager?.performTapPrimary()
                }
            }
            if (isGameplayTapAction(action)) {
                soundManager?.stopTimerTick()
            }/*actionToast = when (action) {
                TableUiAction.CallClicked -> "Called!"
                TableUiAction.PackClicked -> "Packed!"
                TableUiAction.SeeClicked -> "Seen!"
                TableUiAction.ShowClicked -> "Show!"
                is TableUiAction.RaiseClicked -> "Chaal!"
                is TableUiAction.SendGiftClicked -> "Sending gift..."
                else -> null
            }*/
            onAction(action)
        }
    }
    fun dismissGiftSheet() {
        showGiftStoreSheet = false
        giftTargetPlayer = null
        giftSheetDismissedUntilMs = System.currentTimeMillis() + 400L
        scope.launch { runCatching { giftSheetState.hide() } }
    }
    DisposableEffect(soundManager, hapticsManager) {
        onDispose {
            soundManager?.release()
            hapticsManager?.release()
        }
    }

    val minRaise = state.minRaiseAmount.coerceAtLeast(1L)
    val maxRaise = state.maxRaiseAmount.coerceAtLeast(minRaise)
    val exactBetOptions = state.exactBetOptions.filter { it > 0 }.sorted()
    var raiseAmount by remember { mutableStateOf(minRaise) }

    LaunchedEffect(minRaise, maxRaise, exactBetOptions) {
        raiseAmount = if (exactBetOptions.isNotEmpty()) {
            exactBetOptions.minByOrNull { kotlin.math.abs(it - raiseAmount) }
                ?: exactBetOptions.first()
        } else {
            raiseAmount.coerceIn(minRaise, maxRaise)
        }
    }

    if (showReplayDialog) {
        AlertDialog(
            onDismissRequest = { showReplayDialog = false },
            title = { Text("Replay deal by seed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste a seed value to reproduce a deal.")
                    OutlinedTextField(
                        value = seedInput,
                        onValueChange = { seedInput = it },
                        singleLine = true,
                        label = { Text("Seed") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val seed = seedInput.toLongOrNull()
                        if (seed != null) {
                            onAction(TableUiAction.ReplaySeedClicked(seed))
                            showReplayDialog = false
                        }
                    }) { Text("Replay") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showReplayDialog = false }) { Text("Cancel") }
            })
    }

    if (showLeaveConfirm) {
        val (dialogText, showCancel) = when (pendingLeaveAction) {
            TableUiAction.StandUpNextRoundClicked -> "You will be removed from your seat after this hand ends. You can watch as a spectator until then. Continue?" to true

            TableUiAction.SwitchTableClicked -> "You will lose your current hand and be moved to a new table. Continue?" to true

            TableUiAction.StandUpClicked -> "You will lose your current hand and your seat will be freed. You can watch the other players. Continue?" to true

            else -> "If you exit right now, you will lose the current hand. Do you want to continue?" to true
        }
        Dialog(
            onDismissRequest = { if (showCancel) showLeaveConfirm = false }) {
            Surface(
                shape = RoundedCornerShape(16.sdp),
                color = Color(0xFF1A1F3D),
                tonalElevation = 0.sdp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.sdp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.sdp)
                ) {
                    Text(
                        text = "Exit Game?",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFF9EA6E),
                        fontFamily = montserrat,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = dialogText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        fontFamily = montserrat
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.sdp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (showCancel) {
                            Surface(
                                shape = RoundedCornerShape(8.sdp),
                                color = Color(0xFF253597),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showLeaveConfirm = false },
                            ) {
                                Text(
                                    text = "No",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontFamily = montserrat,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.sdp),
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.sdp),
                            color = Color(0xFFF9EA6E),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    showLeaveConfirm = false
                                    onAction(pendingLeaveAction)
                                },
                        ) {
                            Text(
                                text = "Yes",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF1A1F3D),
                                fontFamily = montserrat,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.sdp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAk47RulesDialog) {
        AlertDialog(
            onDismissRequest = { showAk47RulesDialog = false },
            title = { Text("AK47 Rules") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Cards A, K, 4 and 7 are Wild Jokers. A Joker can replace any card to form the best possible hand. Jokers can complete Pure Sequences.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Hand Ranks (High to Low):",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFFD700)
                    )
                    Text(
                        "Trail > Pure Sequence > Sequence > Color > Pair > High Card",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showAk47RulesDialog = false }) { Text("Got it") }
            })
    }

    if (showMuflisRulesDialog) {
        AlertDialog(
            onDismissRequest = { showMuflisRulesDialog = false },
            title = { Text("Muflis Rules") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "In Muflis, the lowest hand wins! Hand rankings are completely reversed.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Hand Ranks (Best to Worst in Muflis):",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF66BB6A)
                    )
                    Text(
                        "High Card > Pair > Color > Sequence > Pure Sequence > Trail",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Within the same category, lower card values also beat higher ones.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showMuflisRulesDialog = false }) { Text("Got it") }
            })
    }


    if (selectedProfilePlayer != null) {
        OpponentProfileDialog(
            player = selectedProfilePlayer, onDismiss = { selectedProfilePlayerId = null })
    }

    // Spectator overlay — shown after Stand Up while the player watches the remaining hand.
    if (state.isSpectating) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .zIndex(10f), contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Watching",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "You stood up from the table.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Button(onClick = { onAction(TableUiAction.ExitClicked) }) {
                    Text("New Game")
                }
            }
        }
    }

    // ── Private table: invite-code dialog ────────────────────────────────────
    if (state.showInviteDialog) {
        AlertDialog(
            onDismissRequest = { onAction(TableUiAction.SeatInviteTapped(-1)) },
            title = { Text("Invite to Table") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Share this code with your friends:")
                    Text(
                        text = state.joinCode.ifBlank { "—" },
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color(0xFFFFD700)
                    )
                }
            },
            confirmButton = {
                Button(onClick = { onAction(TableUiAction.ShareTableCode) }) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { onAction(TableUiAction.SeatInviteTapped(-1)) }) {
                    Text("Close")
                }
            })
    }

    BackHandler(enabled = !showLeaveConfirm) {
        if (state.isSpectating) {
            onAction(TableUiAction.ExitClicked)
        } else {
            pendingLeaveAction = TableUiAction.ExitClicked
            showLeaveConfirm = true
        }
    }

    if (state.isSideShowIncoming) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Side-show request") },
            text = { Text("${state.sideShowFromName ?: "Player"} wants a side-show") },
            confirmButton = {
                Button(
                    onClick = { onAction(TableUiAction.SideShowAcceptClicked) },
                    enabled = state.canSideShowAccept
                ) { Text("Accept") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { onAction(TableUiAction.SideShowRejectClicked) },
                    enabled = state.canSideShowReject
                ) { Text("Reject") }
            })
    }

    Box(modifier = Modifier.fillMaxSize()) {
        TiledBackground(modifier = Modifier.fillMaxSize())
        val tableResId = remember { TableVisualConfig.selectedTableResId() }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
        ) {
            val scope = this
            val screenWidth = maxWidth
            val screenHeight = maxHeight
            val tableScale = 0.765f
            val innerModifier = Modifier
                .size(screenWidth, screenHeight)
                .graphicsLayer(scaleX = tableScale, scaleY = tableScale)
            Box(
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = tableResId),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            PortraitTableScene(
                state = state,
                onAction = wrappedOnAction,
                onSeatProfileClick = { player ->
                    hapticsManager?.performProfileOpen()
                    selectedProfilePlayerId = player.id
                },
                onGiftBadgeClick = { player ->
                    if (System.currentTimeMillis() < giftSheetDismissedUntilMs) return@PortraitTableScene
                    giftTargetPlayer = player
                    sendGiftToAll = false
                    showGiftStoreSheet = true
                    if (giftCatalog.isEmpty() || giftCatalogError != null) {
                        loadGiftCatalog()
                    }
                },
                onSwitchDealerClick = { showSwitchDealerSheet = true },
                onEmojiBadgeClick = { showEmojiSheet = true },
                tipPresets = dealerCatalog.firstOrNull { it.dealerId == state.activeDealerId }?.tipPresets
                    ?: listOf(TipPreset("10", 10L), TipPreset("50", 50L), TipPreset("100", 100L)),
                modifier = innerModifier,
                soundManager = soundManager,
                hapticsManager = hapticsManager
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    TopBar(
                        phaseText = state.phaseText,
                        connectionText = state.connectionText,
                        isConnectionLive = state.isConnectionLive,
                        isConnectionResuming = state.isConnectionResuming,
                        isConnectionReconnecting = state.isConnectionReconnecting,
                        isAk47Variation = state.variation == com.apnagames.teenpatti.domain.model.GameVariation.AK47,
                        isMuflisVariation = state.variation == com.apnagames.teenpatti.domain.model.GameVariation.MUFLIS,
                        onBack = { showLeaveConfirm = true },
                        onMenu = { showSlideMenu = true },
                        onNewRound = { onAction(TableUiAction.StartNewRoundCountdown) },
                        onShop = onOpenShop,
                        onInfo = {
                            val fmt = { n: Long -> "%,d".format(n) }
                            val pot = if (state.potLimit > 0) fmt(state.potLimit) else "No Limit"
                            infoToast =
                                "Boot: ${fmt(state.bootValue)}\n" + "Max Blind: ${state.maxBlindCount} turns\n" + "Chaal Limit: ${
                                    fmt(state.maxBetDisplay)
                                }\n" + "Pot Limit: $pot"
                        },
                        onAk47Rules = { showAk47RulesDialog = true },
                        onMuflisRules = { showMuflisRulesDialog = true })
                    TurnStatusBar(
                        phaseText = state.phaseText,
                        activePlayerName = state.activePlayerName,
                        isMyTurn = state.isMyTurn,
                        isBootCollectionInProgress = state.isBootCollectionInProgress
                    )
                    DealerSection(phaseText = state.phaseText)
                    ConnectionPhaseBanner(
                        connectionMode = state.connectionMode,
                        reconnectAttempt = state.reconnectAttempt,
                        reconnectDeadlineEpochMs = state.reconnectDeadlineEpochMs,
                        messageOverride = state.sessionTakenOverMessage
                    )
                }
                Column(modifier = Modifier.align(Alignment.BottomCenter)) {
                    /*Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        if (showActionMessages) {
                            LiveActionLogPortrait(
                                lastActionText = if (state.phaseText == "SETTLEMENT") null else state.lastActionText,
                                actionLog = state.actionLog,
                                moveTimeRemaining = state.moveTimeRemaining
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }*/
                    // Action buttons visible only when:
                    //  • it is the human player's turn (authoritative from game rules via TableUiState.isMyTurn)
                    //  • we are in the BETTING phase
                    //  • the card-deal animation has completed (isCardDealInProgress = false)
                    val isMyTurn =
                        state.isMyTurn && state.phaseText == "BETTING" && !state.isCardDealInProgress && state.isConnectionLive
                    AnimatedContent(
                        targetState = isMyTurn, transitionSpec = {
                            (slideInVertically { h -> -h } + fadeIn()).togetherWith(
                                slideOutVertically { h -> h } + fadeOut())
                        }, label = "footerOrButtons"
                    ) { showButtons ->
                        if (showButtons) {
                            AnimatedContent(
                                targetState = state.isMyCardsSeenByServer, transitionSpec = {
                                    if (!initialState && targetState) {
                                        (slideInHorizontally { w -> w / 2 } + fadeIn()).togetherWith(
                                            slideOutHorizontally { w -> -w / 2 } + fadeOut())
                                    } else {
                                        (slideInHorizontally { w -> -w / 2 } + fadeIn()).togetherWith(
                                            slideOutHorizontally { w -> w / 2 } + fadeOut())
                                    }
                                }, label = "blindSeenActionPanel"
                            ) {
                                val isSeenByServer = it
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    PortraitActionBarButtons(
                                        state = state,
                                        raiseAmount = raiseAmount,
                                        onAction = wrappedOnAction,
                                        onRaiseAmount = { newAmount: Long ->
                                            raiseAmount = if (exactBetOptions.isNotEmpty()) {
                                                exactBetOptions.minByOrNull { kotlin.math.abs(it - newAmount) }
                                                    ?: exactBetOptions.first()
                                            } else {
                                                newAmount.coerceIn(minRaise, maxRaise)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            FooterInfo(
                                bootValue = state.bootValue,
                                potLimit = state.potLimit,
                                maxBet = state.maxBetDisplay
                            )
                        }
                    }
                }
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    this
                    ConnectionStatusSideIcon(
                        isConnectionLive = state.isConnectionLive,
                        isConnectionResuming = state.isConnectionResuming,
                        isConnectionReconnecting = state.isConnectionReconnecting,
                        isConnectionDesynced = state.isConnectionDesynced,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(y = maxHeight * 0.125f)
                    )
                }
                ConnectionBlockingOverlay(
                    isConnectionLive = state.isConnectionLive,
                    connectionMode = state.connectionMode,
                    reconnectAttempt = state.reconnectAttempt,
                    reconnectDeadlineEpochMs = state.reconnectDeadlineEpochMs,
                    canRetry = state.canRetryConnection,
                    messageOverride = state.sessionTakenOverMessage,
                    onRetry = { wrappedOnAction(TableUiAction.RetryConnectionClicked) },
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // ── Private table overlays ────────────────────────────────────────────
        if (state.isPrivateTable) {
            val seatedCount = state.players.size

            // "Waiting for host" overlay for non-host when game hasn't started yet.
            if (!state.isPrivateHost && !state.privateStarted) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 100.dp)
                        .background(Color.Black.copy(alpha = 0.70f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Waiting for host to start...",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // "Start Game" button for host when game hasn't started and >= 2 players seated.
            if (state.isPrivateHost && !state.privateStarted && seatedCount >= 2) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 100.dp)
                ) {
                    Button(
                        onClick = { onAction(TableUiAction.StartPrivateGame) },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4CAF50)
                        )
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Game")
                    }
                }
            }

            // Share FAB — shows join code, triggers share on click.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .navigationBarsPadding()
            ) {
                androidx.compose.material3.FloatingActionButton(
                    onClick = { onAction(TableUiAction.ShareTableCode) },
                    containerColor = Color(0xFF1A237E)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "Share code",
                            tint = Color.White
                        )
                        if (state.joinCode.isNotBlank()) {
                            Text(
                                text = state.joinCode,
                                color = Color(0xFFFFD700),
                                fontSize = 10.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Debug badge — table ID shown top-right for easy session identification
        if (state.tableId.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 22.dp, end = 64.dp)
                    .background(Color(0xFF1A1A1A), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "tbl: ${state.tableId}", color = Color(0xFFFFD54F), fontSize = 10.sp
                )
            }
        }

        AnimatedVisibility(
            visible = showActionMessages && actionToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    color = Color(0xFF111111),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                    shadowElevation = 0.dp
                ) {
                    Text(
                        text = actionToast ?: "",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = infoToast != null,
            enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 24.sdp)
                .zIndex(100f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = (-1).sdp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { infoToast = null },
            ) {
                Box() {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 160.sdp)
                            .clip(RoundedCornerShape(topEnd = 8.sdp, bottomEnd = 8.sdp))
                            .background(Color(0xFF0D1D82))
                            .border(
                                1.sdp,
                                Color(0xFFF9EA6E),
                                RoundedCornerShape(topEnd = 8.sdp, bottomEnd = 8.sdp)
                            )
                            .padding(bottom = 12.sdp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.sdp)
                        ) {
                            // Header centered inside the card with white title and light background
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.15f))
                                    .padding(vertical = 6.sdp),
                            ) {
                                Text(
                                    text = "TABLE INFO",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = montserrat,
                                        fontSize = 12.ssp
                                    ),
                                    color = Color.White
                                )
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 14.sdp),
                                verticalArrangement = Arrangement.spacedBy(10.sdp)
                            ) {
                                infoToast?.split("\n")?.forEach { line ->
                                    val parts = line.split(":", limit = 2)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = parts.getOrNull(0) ?: "",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = montserrat
                                            ),
                                            fontSize = 10.ssp,
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                        Text(
                                            text = parts.getOrNull(1)?.trim() ?: "",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = montserrat
                                            ),
                                            fontSize = 10.ssp,
                                            color = Color(0xFFF9EA6E)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Close button X at top right (partially outside)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 8.sdp, y = 8.sdp)
                            .size(20.sdp)
                            .clip(CircleShape)
                            .background(Color(0xFF0D1D82))
                            .border(1.sdp, Color(0xFFF9EA6E), CircleShape)
                            .clickable { infoToast = null },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(14.sdp)
                        )
                    }
                }
            }
        }

        // --- Dim Background Fade ---
        AnimatedVisibility(
            visible = showSlideMenu || infoToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xB2000000))
            )
        }

        // --- Slide Menu Content ---
        AnimatedVisibility(
            visible = showSlideMenu,
            enter = slideInHorizontally(initialOffsetX = { -it }),
            exit = slideOutHorizontally(targetOffsetX = { -it }),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(101f)
        ) {
            SlideMenu(onDismiss = { showSlideMenu = false }, onExitGame = {
                pendingLeaveAction = TableUiAction.ExitClicked
                showSlideMenu = false
                showLeaveConfirm = true
            }, onStandUp = {
                pendingLeaveAction = TableUiAction.StandUpClicked
                showSlideMenu = false
                showLeaveConfirm = true
            }, onStandUpNextRound = {
                pendingLeaveAction = TableUiAction.StandUpNextRoundClicked
                showSlideMenu = false
                showLeaveConfirm = true
            }, onSwitchTable = {
                pendingLeaveAction = TableUiAction.SwitchTableClicked
                showSlideMenu = false
                showLeaveConfirm = true
            }, onReplaySeed = {
                showSlideMenu = false
                showReplayDialog = true
                seedInput =
                    state.actionLog.firstOrNull { it.contains("seed=") }?.substringAfter("seed=")
                        ?.takeWhile { it.isDigit() || it == '-' } ?: ""
            }, onSettings = {
                showSlideMenu = false
                showSettingsSheet = true
            }, onInfo = {
                val fmt = { n: Long -> "%,d".format(n) }
                val pot = if (state.potLimit > 0) fmt(state.potLimit) else "No Limit"
                infoToast =
                    "Boot: ${fmt(state.bootValue)}\n" + "Max Blind: ${state.maxBlindCount} turns\n" + "Chaal Limit: ${
                        fmt(state.maxBetDisplay)
                    }\n" + "Pot Limit: $pot"
                showSlideMenu = false
            })
        }

        if (showSettingsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSettingsSheet = false },
                containerColor = Color(0xFF191A24),
                contentColor = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Table Settings",
                        style = MaterialTheme.typography.titleMedium,
                        color = TeenPattiPalette.goldLight
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Show Action Messages",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Shows the action log above buttons and action toast popup.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                        Switch(
                            checked = showActionMessages,
                            onCheckedChange = { showActionMessages = it })
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        if (showGiftStoreSheet) {
            ModalBottomSheet(
                onDismissRequest = { dismissGiftSheet() },
                containerColor = Color("#00000000".toColorInt()),
                contentColor = Color.White,
                dragHandle = null,
                shape = RectangleShape,
                sheetState = giftSheetState
            ) {
                GiftStoreSheet(
                    targetPlayerName = giftTargetPlayer?.name,
                    gifts = giftCatalog,
                    sendToAll = sendGiftToAll,
                    loading = giftCatalogLoading,
                    error = giftCatalogError,
                    onSendToAllChanged = { sendGiftToAll = it },
                    onRetry = { loadGiftCatalog() },
                    onSend = { gift ->
                        val targetSeat = giftTargetPlayer?.seatIndex?.takeIf { it >= 0 }
                        val targetCount = if (sendGiftToAll) {
                            state.players.count { !it.isMe && it.seatIndex >= 0 }
                        } else {
                            if (targetSeat != null) 1 else 0
                        }
                        if (targetCount <= 0) {
                            dismissGiftSheet()
                            pendingActionToast = "No valid target for this gift."
                            return@GiftStoreSheet
                        }
                        val totalCost = gift.chipCost * targetCount
                        if (state.myChips < totalCost) {
                            dismissGiftSheet()
                            pendingActionToast = "Not enough chips for gift. Open shop to buy chips."
                            return@GiftStoreSheet
                        }
                        wrappedOnAction(
                            TableUiAction.SendGiftClicked(
                                giftId = gift.giftId,
                                targetSeat = targetSeat,
                                targetAll = sendGiftToAll,
                                chipCost = gift.chipCost,
                                displayName = gift.displayName,
                                animationKey = gift.animationKey
                            )
                        )
                        dismissGiftSheet()
                        pendingActionToast = "Sent ${gift.displayName} (${gift.chipCost} chips)."
                    })
            }
        }
        // Switch Dealer sheet
        if (showSwitchDealerSheet) {
            ModalBottomSheet(onDismissRequest = { showSwitchDealerSheet = false }) {
                SwitchDealerSheet(
                    dealers = dealerCatalog,
                    activeDealerId = state.activeDealerId,
                    myChips = state.myChips,
                    onSwitch = { dealer ->
                        wrappedOnAction(
                            TableUiAction.SwitchDealer(
                                dealer.dealerId, dealer.switchCostChips
                            )
                        )
                        showSwitchDealerSheet = false
                        actionToast =
                            if (dealer.switchCostChips > 0) "Switched to ${dealer.displayName} for ${dealer.switchCostChips} chips!"
                            else "Switched to ${dealer.displayName}!"
                    },
                    onDismiss = { showSwitchDealerSheet = false })
            }
        }

        if (showEmojiSheet) {
            ModalBottomSheet(
                onDismissRequest = { showEmojiSheet = false },
                containerColor = Color("#00000000".toColorInt()),
                contentColor = Color.White,
                dragHandle = null,
                shape = RectangleShape
            ) {
                EmojiStoreSheet(
                    onSend = { textOrKey, isEmoji ->
                        wrappedOnAction(TableUiAction.SendEmojiClicked(textOrKey, isEmoji))
                        showEmojiSheet = false
                    })
            }
        }
    }
}

@Composable
private fun GiftStoreSheet(
    targetPlayerName: String?,
    gifts: List<GiftCatalogApi.GiftItem>,
    sendToAll: Boolean,
    loading: Boolean,
    error: String?,
    onSendToAllChanged: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onSend: (GiftCatalogApi.GiftItem) -> Unit
) {
    val tabs = listOf("Emojis", "Stickers", "Flags", "Text")
    var selectedTab by remember { mutableStateOf(1) }

    val visibleGifts = remember(selectedTab, gifts) {
        gifts.filter {
            it.category.equals(tabs[selectedTab], ignoreCase = true)
        }.ifEmpty { gifts }
    }

    class RightCutShape : Shape {
        override fun createOutline(
            size: Size, layoutDirection: LayoutDirection, density: Density
        ): Outline {
            val path = Path().apply {
                moveTo(50f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            return Outline.Generic(path)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd
        ) {
            Row(modifier = Modifier
                .clip(RightCutShape())
                .background(Color(0xFF253597))
                .drawBehind {
                    val strokeWidth = 1.dp.toPx()
                    val color = Color(0xFF1669CE)
                    drawLine(
                        color = color,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = strokeWidth
                    )
                    drawLine(
                        color = color,
                        start = Offset(0f, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = strokeWidth
                    )
                }
                .padding(start = 18.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Send to all",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    fontFamily = montserrat,
                    modifier = Modifier.padding(start = 8.dp)
                )
                Switch(
                    checked = sendToAll,
                    onCheckedChange = onSendToAllChanged,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF25B62A),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFF3A3A5C)
                    )
                )
            }
        }

        // ── Pill tab row ──────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            tabs.forEachIndexed { index, label ->
                val isSelected = index == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (isSelected) Color(0xFF1669CE)
                            else Color(0xFF1c2455)
                        )
                        .clickable { selectedTab = index }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.45f)
                    )
                }
            }
        }
        Divider(
            modifier = Modifier.fillMaxWidth(), thickness = 1.dp, color = Color(0xFF1669ce)
        )

        Box(modifier = Modifier.background(Color(0xFF253597))) {
            Spacer(modifier = Modifier.height(6.dp))

            // ── Body ──────────────────────────────────────────────────────
            when {
                loading && gifts.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF253597))
                    }
                }

                error != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFB4B4),
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = onRetry,
                            border = BorderStroke(1.dp, Color(0xFFFFD700)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(
                                    0xFFFFD700
                                )
                            )
                        ) {
                            Text("Retry")
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(
                            start = 12.dp, end = 12.dp, top = 0.dp, bottom = 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visibleGifts) { gift ->
                            GiftGridCard(gift = gift, onSend = onSend)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GiftGridCard(
    gift: GiftCatalogApi.GiftItem, onSend: (GiftCatalogApi.GiftItem) -> Unit
) {
    val context = LocalContext.current

    val resId = remember(gift.animationKey) {
        context.resources.getIdentifier(
            gift.animationKey, "raw", context.packageName
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.5f) // ← tighter, less dead space
            .clickable { onSend(gift) }, contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {}) {
            if (resId != 0) {
                val composition by rememberLottieComposition(
                    LottieCompositionSpec.RawRes(resId)
                )
                val progress by animateLottieCompositionAsState(
                    composition = composition, iterations = LottieConstants.IterateForever
                )
                LottieAnimation(
                    composition = composition,
                    progress = { progress },
                    modifier = Modifier
                        .size(96.dp)
                        .pointerInput(Unit) {})
            } else {
                Text(
                    text = "🎁",
                    fontSize = 64.sp,
                    modifier = Modifier.size(96.dp),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = gift.displayName,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.35f),
                border = BorderStroke(0.5.dp, Color(0xFFFFD700).copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(text = "🪙", fontSize = 10.sp)
                    Text(
                        text = "%,d".format(gift.chipCost),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFFFD700)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmojiStoreSheet(
    onSend: (String, Boolean) -> Unit
) {
    val tabs = listOf("Emojis", "Text")
    var selectedTab by remember { mutableStateOf(0) }

    val emojis = listOf("cry", "sleepy", "thinking", "laugh", "tongue")
    val textMessages = listOf(
        "Hello everyone!", "Well played!", "Better luck next time!", "Oops, my bad!", "Nice Chaal!"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.45f)
            .navigationBarsPadding()
    ) {
        // Pill tab row
        Row(
            modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            tabs.forEachIndexed { index, label ->
                val isSelected = index == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (isSelected) Color(0xFF1669CE)
                            else Color(0xFF1c2455)
                        )
                        .clickable { selectedTab = index }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.45f)
                    )
                }
            }
        }
        Divider(
            modifier = Modifier.fillMaxWidth(), thickness = 1.dp, color = Color(0xFF1669ce)
        )

        Box(
            modifier = Modifier
                .background(Color(0xFF253597))
                .fillMaxSize()
        ) {
            if (selectedTab == 0) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 24.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(emojis) { emojiKey ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clickable { onSend(emojiKey, true) },
                            contentAlignment = Alignment.Center
                        ) {
                            val context = LocalContext.current
                            val resId = remember(emojiKey) {
                                context.resources.getIdentifier(
                                    emojiKey.lowercase(), "drawable", context.packageName
                                ).takeIf { it != 0 } ?: R.drawable.icon_emoji
                            }
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = emojiKey,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(0.8f)
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(textMessages) { msg ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1669CE).copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, Color(0xFF1669CE)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSend(msg, false) }) {
                            Text(
                                text = msg,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OpponentProfileDialog(
    player: PlayerUi, onDismiss: () -> Unit
) {
    // Derived values
    val playerTag = computePlayerTagLocally(player.id)
    val chipNetSign = if (player.tableChipNet >= 0) "+" else "-"
    val chipNetAbs = "%,d".format(kotlin.math.abs(player.tableChipNet))
    val chipNetColor = when {
        player.tableChipNet > 0 -> Color(0xFF7CFF8D)
        player.tableChipNet < 0 -> Color(0xFFFF8A80)
        else -> Color.White.copy(alpha = 0.6f)
    }
    val statusLabel = when {
        player.isPacked -> "PACKED"
        player.isSeen -> "SEEN"
        else -> "BLIND"
    }
    val statusColor = when {
        player.isPacked -> Color(0xFFFF8A80)
        player.isSeen -> Color(0xFF80D8FF)
        else -> Color(0xFFFFD54F)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF012E25),
            border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFFB300)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── Dismiss button row ────────────────────────────────────
                Box(modifier = Modifier.fillMaxWidth()) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(36.dp)
                            .background(Color(0xFF0E5B4C), RoundedCornerShape(18.dp))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                // ── Avatar ────────────────────────────────────────────────
                Surface(
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = Color(0xFF125B4C),
                    border = androidx.compose.foundation.BorderStroke(3.dp, Color(0xFFFFB74D)),
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                // ── Name + player tag ─────────────────────────────────────
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    // Player tag pill — gold monospace badge
                    Surface(
                        color = Color(0xFF403208),
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB300))
                    ) {
                        Text(
                            text = playerTag,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = Color(0xFFFFD54F),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    // Hand status pill
                    Surface(
                        color = Color(0xFF1E2A2A),
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                // ── Divider ───────────────────────────────────────────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0xFF3A4A4A))
                )

                // ── 3-tile stat row: Stack / Net / Hands Won ──────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Stack tile
                    OpponentStatTile(
                        label = "Stack",
                        value = "%,d".format(player.chips),
                        valueColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    // Chip net tile
                    OpponentStatTile(
                        label = if (player.tableChipNet >= 0) "Chips Won" else "Chips Lost",
                        value = "$chipNetSign$chipNetAbs",
                        valueColor = chipNetColor,
                        modifier = Modifier.weight(1f)
                    )
                    // Hands won tile
                    OpponentStatTile(
                        label = "Hands Won",
                        value = player.tableHandsWon.toString(),
                        valueColor = if (player.tableHandsWon > 0) Color(0xFFE7F6FF) else Color.White.copy(
                            alpha = 0.7f
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Single stat tile used inside OpponentProfileDialog. */
@Composable
private fun OpponentStatTile(
    label: String, value: String, valueColor: Color, modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF14352E),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2A4F46)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f),
                maxLines = 1
            )
            Text(
                text = value, style = MaterialTheme.typography.titleSmall, color = valueColor
            )
        }
    }
}

@Composable
fun TopBar(
    phaseText: String,
    connectionText: String,
    isConnectionLive: Boolean,
    isConnectionResuming: Boolean,
    isConnectionReconnecting: Boolean,
    isAk47Variation: Boolean = false,
    isMuflisVariation: Boolean = false,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    onNewRound: () -> Unit,
    onShop: () -> Unit,
    onInfo: () -> Unit = {},
    onAk47Rules: () -> Unit = {},
    onMuflisRules: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
//            TopBarIconChip(
//                iconRes = R.drawable.back_button, contentDescription = "Back", onClick = onBack
//            )
            TopBarIconChip(
                iconRes = R.drawable.icon_menu, contentDescription = "Menu", onClick = onMenu
            )
//            TopBarIconChip(
//                iconRes = R.drawable.refresh,
//                contentDescription = "New round",
//                onClick = onNewRound
//            )
            if (isAk47Variation) {
                Box(
                    modifier = Modifier
                        .background(Color(0xFFFFB300), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        "AK47",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onAk47Rules, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "AK47 Rules",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (isMuflisVariation) {
                Box(
                    modifier = Modifier
                        .background(Color(0xFF66BB6A), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        "MUFLIS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                }
                IconButton(onClick = onMuflisRules, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "Muflis Rules",
                        tint = Color(0xFF66BB6A),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
//            TopBarIconChip(
//                imageVector = Icons.Filled.Info, contentDescription = "Table info", onClick = onInfo
//            )
            TopBarIconChip(
                iconRes = R.drawable.icon_shop, contentDescription = "Shop", onClick = onShop
            )
        }
    }
}

@Composable
fun TopBarIconChip(
    iconRes: Int, contentDescription: String, onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clickable(onClick = onClick)
            .size(38.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.icon_container),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.size(38.dp)
            )
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                modifier = Modifier
                    .size(28.dp)
                    .padding(3.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun ConnectionStatusSideIcon(
    isConnectionLive: Boolean,
    isConnectionResuming: Boolean,
    isConnectionReconnecting: Boolean,
    isConnectionDesynced: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = when {
        isConnectionDesynced -> Color(0xFF6A1B9A)
        isConnectionResuming -> Color(0xFF1565C0)
        isConnectionReconnecting -> Color(0xFFEF6C00)
        isConnectionLive -> Color(0xFF1B5E20)
        else -> Color(0xFFB71C1C)
    }
    val icon = when {
        isConnectionDesynced -> Icons.Filled.WifiOff
        isConnectionResuming || isConnectionReconnecting -> Icons.Filled.Refresh
        isConnectionLive -> Icons.Filled.Wifi
        else -> Icons.Filled.WifiOff
    }
    val desc = when {
        isConnectionDesynced -> "Connection unstable"
        isConnectionResuming -> "Resuming"
        isConnectionReconnecting -> "Reconnecting"
        isConnectionLive -> "Connected"
        else -> "Disconnected"
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        shadowElevation = 0.dp,
        modifier = modifier.size(width = 44.dp, height = 50.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SlideMenu(
    onDismiss: () -> Unit,
    onExitGame: () -> Unit,
    onStandUp: () -> Unit,
    onStandUpNextRound: () -> Unit,
    onSwitchTable: () -> Unit,
    onReplaySeed: () -> Unit,
    onSettings: () -> Unit,
    onInfo: () -> Unit
) {
    val menuWidthScale = 0.55f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null
            ) { onDismiss() }) {
        // --- The Menu Box ---
        Box(
            modifier = Modifier
                .offset(x = (-1).dp)
                .clickable(enabled = false) {}) {
            Box(
                modifier = Modifier
                    .widthIn(min = 160.sdp)
                    .fillMaxWidth(menuWidthScale)
                    .padding(top = 24.sdp)
                    .clip(RoundedCornerShape(topEnd = 8.sdp, bottomEnd = 8.sdp))
                    .background(Color(0xFF253597))
                    .border(
                        1.sdp,
                        Color(0xFFF9EA6E),
                        RoundedCornerShape(topEnd = 8.sdp, bottomEnd = 8.sdp)
                    ),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.sdp),
                    modifier = Modifier.padding(top = 12.sdp, bottom = 12.sdp, end = 1.sdp)
                ) {
                    SlideMenuItem("Exit Game", onClick = onExitGame)
                    //SlideMenuItem("Replay Seed", onClick = onReplaySeed)
                    SlideMenuItem("Stand-up", onClick = onStandUp)
                    SlideMenuItem("Stand-up (Next Round)", onClick = onStandUpNextRound)
                    SlideMenuItem("Switch Table", onClick = onSwitchTable)
                    SlideMenuItem("Table Info", onClick = onInfo)
                    SlideMenuItem("Settings", onClick = onSettings)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 8.sdp, y = 8.sdp)
                    .size(20.sdp)
                    .clip(CircleShape)
                    .background(Color(0xFF0D1D82))
                    .border(1.sdp, Color(0xFFF9EA6E), CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(14.sdp)
                )
            }
        }
    }
}

@Composable
fun SlideMenuItem(text: String, onClick: () -> Unit) {
    Surface(
        color = Color(0xFF223FA2), modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = montserrat,
            fontSize = 10.ssp,
            modifier = Modifier.padding(top = 6.sdp, start = 12.sdp, bottom = 6.sdp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TurnStatusBar(
    phaseText: String,
    activePlayerName: String,
    isMyTurn: Boolean = false,
    isBootCollectionInProgress: Boolean = false
) {
    val isWaiting = phaseText == "DEALING" || phaseText == "SETTLEMENT" || phaseText == "SHOWDOWN"
    val turnText = when {
        isBootCollectionInProgress -> "Collecting Boot..."
        isWaiting -> "WAIT"
        isMyTurn -> "BETTING"
        else -> "Waiting for $activePlayerName…"
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 8.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF2E1619), Color(0xFF3A1F23), Color(0xFF2E1619)
                    )
                ), RoundedCornerShape(12.dp)
            )
            .border(1.dp, TeenPattiPalette.goldAccent.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
            .padding(vertical = 2.dp), contentAlignment = Alignment.Center
    ) {
        Text(
            text = turnText,
            style = MaterialTheme.typography.titleMedium,
            color = TeenPattiPalette.goldLight,
            fontSize = 12.sp
        )
    }
}

@Composable
fun ConnectionPhaseBanner(
    connectionMode: ConnectionUiMode,
    reconnectAttempt: Int,
    reconnectDeadlineEpochMs: Long?,
    messageOverride: String? = null
) {
    val visible = connectionMode != ConnectionUiMode.LIVE
    val nowMs by produceState(
        initialValue = System.currentTimeMillis(), visible, reconnectDeadlineEpochMs
    ) {
        if (!visible || reconnectDeadlineEpochMs == null) return@produceState
        while (true) {
            value = System.currentTimeMillis()
            delay(250)
        }
    }
    val reconnectSeconds = reconnectDeadlineEpochMs?.let { deadline ->
        (((deadline - nowMs).coerceAtLeast(0L) + 999L) / 1000L).toInt()
    }
    val text = messageOverride?.takeIf { it.isNotBlank() } ?: when (connectionMode) {
        ConnectionUiMode.CONNECTING -> "Connecting to table..."
        ConnectionUiMode.PAUSED -> "Connection paused while app was in background"
        ConnectionUiMode.RESUMING -> "Resuming your table..."
        ConnectionUiMode.RECONNECTING -> if (reconnectSeconds != null) "Reconnecting to live table... ${reconnectSeconds}s (try ${reconnectAttempt + 1})"
        else "Reconnecting to live table... (try ${reconnectAttempt + 1})"

        ConnectionUiMode.DESYNCED -> "Live sync delayed. Trying to recover table state..."
        ConnectionUiMode.ERROR -> "Connection error. Retry to continue."
        ConnectionUiMode.LIVE -> ""
    }
    val bg = when (connectionMode) {
        ConnectionUiMode.CONNECTING -> Color(0xFF455A64)
        ConnectionUiMode.PAUSED -> Color(0xFF37474F)
        ConnectionUiMode.RESUMING -> Color(0xFF0D47A1)
        ConnectionUiMode.RECONNECTING -> Color(0xFFBF360C)
        ConnectionUiMode.DESYNCED -> Color(0xFF4A148C)
        ConnectionUiMode.ERROR -> Color(0xFFB71C1C)
        ConnectionUiMode.LIVE -> Color.Transparent
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 }) {
        Surface(
            color = bg,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp, Color.White.copy(alpha = 0.18f)
            ),
            shadowElevation = 0.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun ConnectionBlockingOverlay(
    isConnectionLive: Boolean,
    connectionMode: ConnectionUiMode,
    reconnectAttempt: Int,
    reconnectDeadlineEpochMs: Long?,
    canRetry: Boolean,
    messageOverride: String? = null,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = !isConnectionLive && connectionMode != ConnectionUiMode.LIVE
    if (!visible) return
    val nowMs by produceState(initialValue = System.currentTimeMillis(), reconnectDeadlineEpochMs) {
        if (reconnectDeadlineEpochMs == null) return@produceState
        while (true) {
            value = System.currentTimeMillis()
            delay(250)
        }
    }
    val reconnectSeconds = reconnectDeadlineEpochMs?.let { deadline ->
        (((deadline - nowMs).coerceAtLeast(0L) + 999L) / 1000L).toInt()
    }
    val title = when (connectionMode) {
        ConnectionUiMode.CONNECTING -> "Connecting"
        ConnectionUiMode.PAUSED -> "Connection paused"
        ConnectionUiMode.RESUMING -> "Restoring your table"
        ConnectionUiMode.RECONNECTING -> "Network reconnect in progress"
        ConnectionUiMode.DESYNCED -> "Connection out of sync"
        ConnectionUiMode.ERROR -> "Connection error"
        ConnectionUiMode.LIVE -> "Connected"
    }
    val message = messageOverride?.takeIf { it.isNotBlank() } ?: when (connectionMode) {
        ConnectionUiMode.CONNECTING -> "Establishing a secure table connection."
        ConnectionUiMode.PAUSED -> "App moved to background. Rejoin starts automatically when app returns."
        ConnectionUiMode.RESUMING -> "Please wait while your seat session resumes."
        ConnectionUiMode.RECONNECTING -> if (reconnectSeconds != null) "Trying to reconnect (${reconnectSeconds}s grace window, attempt ${reconnectAttempt + 1})."
        else "Trying to reconnect to server (attempt ${reconnectAttempt + 1})."

        ConnectionUiMode.DESYNCED -> "Auto-retries exhausted. Tap Retry or leave and rejoin."
        ConnectionUiMode.ERROR -> "An unrecoverable connection error occurred."
        ConnectionUiMode.LIVE -> "Connected."
    }
    Surface(
        color = Color(0xE6221214),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = title, style = MaterialTheme.typography.titleMedium, color = Color.White
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f)
            )
            Text(
                text = "Actions are paused until connection is restored.",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFFFE082)
            )
            if (canRetry) {
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .align(Alignment.Start)
                ) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
fun DealerSection(phaseText: String) {
    if (phaseText != "SHOWDOWN") return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 16.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF261013), Color(0xFF0F3C31), Color(0xFF261013)
                    )
                ), RoundedCornerShape(14.dp)
            )
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Showdown",
            style = MaterialTheme.typography.titleMedium,
            color = TeenPattiPalette.goldLight
        )
    }
}

/*@Composable
fun LiveActionLogPortrait(
    lastActionText: String?,
    actionLog: List<String>,
    moveTimeRemaining: Int?
) {
    val dedupedLog = remember(actionLog) {
        actionLog.fold(mutableListOf<String>()) { acc, line ->
            if (line.isNotBlank() && (acc.isEmpty() || acc.last() != line)) acc.add(line)
            acc
        }
    }
    val displayLastAction = lastActionText?.takeIf { it.isNotBlank() && dedupedLog.firstOrNull() != it }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF181818),
                        Color(0xFF2A1A1A),
                        Color(0xFF181818)
                    )
                ),
                RoundedCornerShape(12.dp)
            )
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(max = 36.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            displayLastAction?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
            dedupedLog.take(2).forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}*/

fun formatAmount(amount: Long): String = "%,d".format(amount)

fun formatChipCompact(amount: Long): String {
    val abs = kotlin.math.abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
        abs >= 1_000_000L -> sign + String.format("%.1fM", abs / 1_000_000f)
        abs >= 100_000L -> sign + String.format("%.1fK", abs / 1_000f)
        else -> sign + "%,d".format(abs)
    }
}

/**
 * Loads any drawable resource — including 9-patch (.9.png) — as a Compose [Painter].
 * [painterResource] only handles BitmapDrawable and crashes on NinePatchDrawable.
 */
@Composable
private fun ninePatchPainter(@DrawableRes resId: Int): Painter {
    val context = LocalContext.current
    return remember(resId) {
        val drawable = context.getDrawable(resId) as NinePatchDrawable
        object : Painter() {
            override val intrinsicSize = Size.Unspecified
            override fun DrawScope.onDraw() {
                drawIntoCanvas { canvas ->
                    drawable.setBounds(
                        0, 0, size.width.toInt(), size.height.toInt()
                    )
                    drawable.draw(canvas.nativeCanvas)
                }
            }
        }
    }
}

/** Static width for each of the four action buttons. */
val ActionButtonWidth = 100.dp
val ActionButtonHeight = 46.dp

/** Larger top row button (e.g. Chaal 2x). */
val ActionButtonTopWidth = 120.dp
val ActionButtonTopHeight = 52.dp

/** Shared shape and press logic for action buttons. */
@Composable
private fun ActionButtonSurface(
    enabled: Boolean,
    onClick: () -> Unit,
    borderColor: Color = Color(0xFF1A0A1A),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.97f else 1f,
        animationSpec = tween<Float>(durationMillis = 90),
        label = "actionScale"
    )
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(
                enabled = enabled,
                onClick = onClick,
                interactionSource = interactionSource,
                indication = null
            ), contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** 3D layered button: top fill + darker bottom band (for two-line content: amount + label). */
@Composable
private fun LayeredActionButton(
    topColor: Color,
    bottomColor: Color,
    borderColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    ActionButtonSurface(enabled = enabled, onClick = onClick, borderColor, modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.55f)
                    .background(topColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.45f)
                    .background(bottomColor)
            )
        }
        content()
    }
}

/** Single-color button: one background behind the text (for single-label actions). */
@Composable
private fun SolidActionButton(
    backgroundColor: Color,
    borderColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    ActionButtonSurface(
        enabled = enabled, onClick = onClick, borderColor = borderColor, modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            content()
        }
    }
}

@Composable
fun PortraitActionBarButtons(
    state: TableUiState,
    raiseAmount: Long,
    onAction: (TableUiAction) -> Unit,
    onRaiseAmount: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val minR = state.minRaiseAmount
    val maxR = state.maxRaiseAmount
    val doubleCallAmount = when {
        state.secondaryBetAmount > 0 -> state.secondaryBetAmount
        state.exactBetOptions.size >= 2 -> state.exactBetOptions[1]
        else -> maxOf(state.callAmount * 2, minR).coerceIn(minR, maxR)
    }
    val hasSecondaryExactBet = state.secondaryBetAmount > 0 || state.exactBetOptions.size >= 2
    val buttonShape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    val callPrimaryLabel = if (state.callButtonLabel.isBlank()) "Chaal" else state.callButtonLabel
    val callSecondaryLabel =
        "${formatChipCompact(state.callAmount)} ${state.callAmountUnitLabel}".trim()
    val doubleLabel = "2x ${callPrimaryLabel.lowercase()}"
    val showContextAction = state.showShowAction
    val sideShowContextAction = !showContextAction && state.showSideShowAction

    // Colors for 3D layered style (from reference: green top, magenta Pack/Chaal, grey Side Show)
    val greenTop = Color(0xFF2ECD1D)
    val greenBottom = Color(0xFF26951b)
    val greenBorder = Color(0xFF9BFF3A)
    val greenText = Color(0xFF0B3703)
    val magentaTop = Color(0xFF1669CE)
    val magentaBottom = Color(0xFF0F45C2)
    val magentaBorder = Color(0xFF8EC1FF)
    val shadowMagenta = Color(0xFF220F5E)
    val greyTop = Color(0xFF9E9E9E)
    val greyBorder = Color(0xFFCBCBCB)
    val shadowGreen = Color(0xFF0E4104)


    @Composable
    fun AmountLine(amountText: String, shadowColor: Color) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                painter = painterResource(R.drawable.img_chip),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(10.sdp)
            )
            OutlinedShadowText(text = amountText, shadowColor = shadowColor, fontSize = 10.ssp)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Row 1: Chaal 2x — large green button with chip + amount, label "Chaal 2x"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val topSecondaryEnabled = state.canRaise && hasSecondaryExactBet
            LayeredActionButton(
                topColor = greenTop,
                bottomColor = greenBottom,
                borderColor = greenBorder,
                enabled = topSecondaryEnabled,
                onClick = {
                    onRaiseAmount(doubleCallAmount)
                    onAction(TableUiAction.RaiseClicked(doubleCallAmount))
                },
                modifier = Modifier
                    .width(ActionButtonTopWidth)
                    .height(ActionButtonTopHeight)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceAround,
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(top = 1.sdp)
                ) {
                    AmountLine(formatChipCompact(doubleCallAmount), shadowColor = shadowGreen)
                    Text(
                        text = doubleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = greenText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = montserrat
                    )
                }
            }
        }
        // Row 2: Pack | Chaal | Side Show / Show
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SolidActionButton(
                backgroundColor = magentaTop,
                borderColor = magentaBorder,
                enabled = state.canPack,
                onClick = { onAction(TableUiAction.PackClicked) },
                modifier = Modifier
                    .width(ActionButtonWidth)
                    .height(ActionButtonHeight)
            ) {
                Text(
                    text = "Pack",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = montserrat,
                    fontSize = 14.sp
                )
            }
            LayeredActionButton(
                topColor = magentaTop,
                bottomColor = magentaBottom,
                borderColor = magentaBorder,
                enabled = state.canCall,
                onClick = { onAction(TableUiAction.CallClicked) },
                modifier = Modifier
                    .width(ActionButtonWidth)
                    .height(ActionButtonHeight)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceAround,
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(top = 2.dp)
                ) {
                    AmountLine(formatChipCompact(state.callAmount), shadowColor = shadowMagenta)
                    Text(
                        text = callPrimaryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = montserrat
                    )
                }
            }
            if (showContextAction) {
                SolidActionButton(
                    backgroundColor = magentaTop,
                    borderColor = magentaBorder,
                    enabled = state.canShow,
                    onClick = { onAction(TableUiAction.ShowClicked) },
                    modifier = Modifier
                        .width(ActionButtonWidth)
                        .height(ActionButtonHeight)
                ) {
                    Text(
                        text = "Show",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = montserrat,
                        fontSize = 14.sp
                    )
                }
            } else if (sideShowContextAction) {
                SolidActionButton(
                    backgroundColor = magentaTop,
                    borderColor = magentaBorder,
                    enabled = state.canSideShowRequest,
                    onClick = { onAction(TableUiAction.SideShowClicked) },
                    modifier = Modifier
                        .width(ActionButtonWidth)
                        .height(ActionButtonHeight)
                ) {
                    Text(
                        text = "Side Show",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = montserrat,
                        fontSize = 14.sp
                    )
                }
            } else {
                SolidActionButton(
                    backgroundColor = magentaTop,
                    borderColor = magentaBorder,
                    enabled = false,
                    onClick = { onAction(TableUiAction.ShowClicked) },
                    modifier = Modifier
                        .width(ActionButtonWidth)
                        .height(ActionButtonHeight)
                ) {
                    Text(
                        text = "Show",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = montserrat,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun FooterInfo(
    bootValue: Long, potLimit: Long, maxBet: Long
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color("#4D000634".toColorInt())
            )
    ) {
//        Box(
//            modifier = Modifier
//                .align(Alignment.TopCenter)
//                .height(1.dp)
//                .fillMaxWidth()
//                .background(Color("#952081".toColorInt()))
//        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Boot Value
            FooterInfoItem(
                label = "BOOT VALUE",
                value = formatAmount(bootValue),
                modifier = Modifier.weight(1f)
            )

            // Divider
            VerticalDivider()

            // Pot Limit
            FooterInfoItem(
                label = "POT LIMIT", value = formatAmount(potLimit), modifier = Modifier.weight(1f)
            )

            // Divider
            VerticalDivider()

            // Max Bet
            FooterInfoItem(
                label = "MAX BET", value = formatAmount(maxBet), modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FooterInfoItem(
    label: String, value: String, modifier: Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        Text(
            text = label, style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = montserrat,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFEF73F), Color(0xFFFFA600))
                )
            )
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            fontWeight = FontWeight.SemiBold,
            fontFamily = montserrat,
            fontSize = 12.sp,
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
    }
}

@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(30.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x00FFFFFF), // transparent
                        Color(0xFFFFFFFF), // white
                        Color(0x00FFFFFF)  // transparent
                    )
                )
            )
    )
}

@Preview(showBackground = true, name = "Portrait table screen", widthDp = 360)
@Composable
fun PortraitTableScreenPreview() {
    TeenpattiTheme {
        PortraitTableScreen(
            state = TableUiState(
                phaseText = "BETTING",
                pot = 100_000L,
                bootValue = 20_000L,
                roundNumber = 1,
                players = listOf(
                    PlayerUi(
                        "You",
                        341_000,
                        isPacked = false,
                        isSeen = true,
                        currentBet = 20_000,
                        isActive = true,
                        isMe = true,
                        handLabels = listOf("9S", "4H", "7C")
                    ), PlayerUi(
                        "Rohit",
                        250_000,
                        isPacked = false,
                        isSeen = false,
                        currentBet = 20_000,
                        isActive = false,
                        isMe = false,
                        handLabels = listOf("?", "?", "?")
                    ), PlayerUi(
                        "Guest",
                        180_000,
                        isPacked = false,
                        isSeen = false,
                        currentBet = 20_000,
                        isActive = false,
                        isMe = false,
                        handLabels = listOf("?", "?", "?")
                    ), PlayerUi(
                        "Baba",
                        200_000,
                        isPacked = true,
                        isSeen = false,
                        currentBet = 0,
                        isActive = false,
                        isMe = false,
                        handLabels = emptyList()
                    ), PlayerUi(
                        "Op",
                        150_000,
                        isPacked = false,
                        isSeen = false,
                        currentBet = 0,
                        isActive = false,
                        isMe = false,
                        handLabels = listOf("?", "?", "?")
                    )
                ),
                myHandLabel = "High Card",
                activePlayerName = "You",
                callAmount = 20_000L,
                minRaiseAmount = 40_000L,
                maxRaiseAmount = 500_000L
            ), onAction = {})
    }
}

// ── Dealer Sheets ─────────────────────────────────────────────────────────────

@Composable
private fun SwitchDealerSheet(
    dealers: List<DealerCatalogApi.DealerItem>,
    activeDealerId: String,
    myChips: Long,
    onSwitch: (DealerCatalogApi.DealerItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetBg = Color(0xFF131F2A)
    val gold = Color(0xFFFFD166)
    val muted = Color(0xFF9EB5C7)
    val activeBorder = Color(0xFF2FD29F)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(sheetBg)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Switch Dealer", style = MaterialTheme.typography.titleMedium, color = gold
        )
        dealers.forEach { dealer ->
            val isActive =
                dealer.dealerId == activeDealerId || (activeDealerId.isBlank() && dealers.firstOrNull() == dealer)
            val canAfford = myChips >= dealer.switchCostChips
            val borderColor = if (isActive) activeBorder else Color(0xFF2A4153)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF1E2F3D),
                border = BorderStroke(if (isActive) 2.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isActive && canAfford) { onSwitch(dealer) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            dealer.displayName,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (isActive) {
                            Text(
                                "Current dealer",
                                color = activeBorder,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    if (!isActive) {
                        Text(
                            text = if (dealer.switchCostChips == 0L) "Free" else "${dealer.switchCostChips} chips",
                            color = if (canAfford) gold else muted,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
        androidx.compose.material3.TextButton(
            onClick = onDismiss, modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cancel", color = muted)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
