package com.apnagames.teenpatti.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.MvpProfile
import com.apnagames.teenpatti.data.PlayerIdentity
import com.apnagames.teenpatti.presentation.profile.ProfileUiAction
import com.apnagames.teenpatti.presentation.profile.ProfileUiState
import com.apnagames.teenpatti.presentation.profile.ReferralTimelineUi
import com.apnagames.teenpatti.presentation.wallet.WalletUiState
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.utils.formatChips
import com.apnagames.teenpatti.utils.montserrat
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

// ── Palette (matches HomeHub dark-purple theme) ───────────────────────────────
private val BgDeep = Color(0xFF0A0B1E)
private val BgCard = Color(0xFF0D1D82)
private val BgCardAlt = Color(0xFF1669CE)
private val Accent = Color(0xFFFFD700)
private val AccentSub = Color(0xFFBDB7E7)
private val GreenOk = Color(0xFF4CAF50)
private val RedErr = Color(0xFFEF5350)

// ── Language options ──────────────────────────────────────────────────────────
private val LANGUAGES = listOf(
    "en" to "English", "hi" to "हिन्दी", "gu" to "ગુજ.", "es" to "Español", "ur" to "اردو"
)
private val bgGradient = Brush.horizontalGradient(
    listOf(
        Color(0xFF15266F), Color(0xFF1661C4), Color(0xFF15266F)
    )
)

// ── Helper: avatar res ID from player ID ─────────────────────────────────────
private fun avatarResIdFor(playerId: String): Int {
    return PlayerIdentity.avatarResIdForUserId(playerId)
}

// ═════════════════════════════════════════════════════════════════════════════
// ProfileScreen
// ═════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    walletState: WalletUiState = WalletUiState(),
    onBack: () -> Unit,
    onAction: (ProfileUiAction) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var showSettingsPopup by remember { mutableStateOf(false) }
    var serverDraft by remember { mutableStateOf(state.serverUrl) }
    val latestUrl by rememberUpdatedState(state.serverUrl)
    LaunchedEffect(latestUrl) { serverDraft = latestUrl }

    var nameDraft by remember { mutableStateOf(state.displayName) }
    val latestName by rememberUpdatedState(state.displayName)
    LaunchedEffect(latestName) { nameDraft = latestName }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.sdp, vertical = 8.sdp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onBack)
                ) {
                    Image(
                        painter = painterResource(R.drawable.icon_arrow_left),
                        contentDescription = "Button Back",
                        modifier = Modifier.size(24.sdp)
                    )
                    Text(
                        text = "Profile ",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.ssp,
                        fontFamily = montserrat
                    )
                }
                Box(modifier = Modifier
                    .clickable { showSettingsPopup = true }
                    .size(30.sdp)) {
                    Box(
                        contentAlignment = Alignment.Center, modifier = Modifier.size(30.sdp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.icon_container),
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.size(30.sdp)
                        )
                        Image(
                            painter = painterResource(id = R.drawable.icon_settings),
                            contentDescription = "Settings",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.sdp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.sdp, vertical = 6.sdp),
                verticalArrangement = Arrangement.spacedBy(12.sdp)
            ) {

                // ── Hero visual preview (bg + table felt + avatar) ─────────────────
                HeroPreview(state = state, walletState = walletState, onAction, clipboardManager)

                // ── Wallet balance card ────────────────────────────────────────────
//                WalletBalanceCard(walletState = walletState)

                // ── Identity card ─────────────────────────────────────────────────
                SectionCard(icon = Icons.Default.Person, title = "Identity") {

                    // Persona tier badge (only shown once loaded from server)
//                    if (state.personaType.isNotBlank()) {
//                        Spacer(Modifier.height(6.dp))
//                        PersonaTierBadge(
//                            personaType = state.personaType,
//                            rewardMultiplier = state.personaRewardMultiplier
//                        )
//                    }
//
//                    Spacer(Modifier.height(10.dp))
//                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
//                    Spacer(Modifier.height(10.dp))
//
//                    // Display name editor
//                    Text(
//                        "Display Name",
//                        style = MaterialTheme.typography.labelMedium,
//                        color = AccentSub
//                    )
//                    Spacer(Modifier.height(6.dp))
//                    Row(
//                        horizontalArrangement = Arrangement.spacedBy(8.dp),
//                        verticalAlignment = Alignment.CenterVertically,
//                        modifier = Modifier.fillMaxWidth()
//                    ) {
//                        OutlinedTextField(
//                            value = nameDraft,
//                            onValueChange = { nameDraft = it },
//                            placeholder = {
//                                Text(
//                                    state.selectedPlayerLabel,
//                                    color = Color.White.copy(alpha = 0.3f)
//                                )
//                            },
//                            singleLine = true,
//                            modifier = Modifier.weight(1f),
//                            colors = OutlinedTextFieldDefaults.colors(
//                                focusedBorderColor = Accent,
//                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
//                                focusedTextColor = Color.White,
//                                unfocusedTextColor = Color.White
//                            )
//                        )
//                        Button(
//                            onClick = { onAction(ProfileUiAction.SetDisplayName(nameDraft)) },
//                            shape = RoundedCornerShape(10.dp),
//                            colors = ButtonDefaults.buttonColors(
//                                containerColor = Accent, contentColor = Color.Black
//                            ),
//                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
//                        ) {
//                            Icon(
//                                Icons.Default.Edit,
//                                contentDescription = "Save name",
//                                modifier = Modifier.size(16.dp)
//                            )
//                        }
//                    }
//
//                    Spacer(Modifier.height(12.dp))
//                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
//                    Spacer(Modifier.height(10.dp))
//
//                    // Playing-as label
//                    Row(
//                        modifier = Modifier.fillMaxWidth(),
//                        horizontalArrangement = Arrangement.SpaceBetween,
//                        verticalAlignment = Alignment.CenterVertically
//                    ) {
//                        Text(
//                            "Playing as",
//                            style = MaterialTheme.typography.labelMedium,
//                            color = AccentSub
//                        )
//                        Text(
//                            text = state.selectedPlayerLabel,
//                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
//                            color = Accent
//                        )
//                    }
//
//                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Choose Avatar:",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0x80F5F5F5),
                        fontFamily = montserrat,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.ssp
                    )
                    Spacer(Modifier.height(6.sdp))
                    // Avatar chip grid (2 rows × 5)
                    val rows = state.profiles.chunked(5)
                    rows.forEachIndexed { rowIdx, row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            row.forEach { profile ->
                                AvatarChip(
                                    profile = profile,
                                    isSelected = profile.id == state.selectedPlayerId,
                                    avatarResId = avatarResIdFor(profile.id),
                                    onClick = { onAction(ProfileUiAction.SelectPlayer(profile.id)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            // Fill trailing blank slots in last row
                            repeat(5 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                        if (rowIdx < rows.lastIndex) Spacer(Modifier.height(6.dp))
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.sdp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.sdp)
                ) {
                    Box(
                        modifier = Modifier
                            .height(1.sdp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0x00FFFFFF), Color(0xFFFFFFFF))
                                )
                            )
                            .weight(1f)
                    )

                    Text(
                        text = "Refer & Earn",
                        fontFamily = montserrat,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        fontSize = 9.ssp
                    )

                    Box(
                        modifier = Modifier
                            .height(1.sdp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFFFFFFF), Color(0x00FFFFFF))
                                )
                            )
                            .weight(1f)
                    )
                }

                // ── Referral card ────────────────────────────────────────────────
                SectionCard(icon = Icons.Default.Link, title = "Refer & Earn") {
//                    Text(
//                        text = "Invite friends. Earn ${formatAmount(state.referralRewardPerFriendChips)} chips for each signup using your code.",
//                        style = MaterialTheme.typography.bodySmall,
//                        color = Color.White.copy(alpha = 0.78f)
//                    )

//                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Your Code",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0x80F5F5F5),
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = montserrat,
                                fontSize = 9.ssp
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = state.referralCode.ifBlank { "—" },
                                color = Accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                maxLines = 1,
                                fontFamily = montserrat
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clickable(
                                    onClick = {
                                        if (state.referralCode.isNotBlank()) {
                                            clipboardManager.setText(AnnotatedString(state.referralCode))
                                        }
                                    })
                                .clip(RoundedCornerShape(6.sdp))
                                .background(Color(0xFF2ECD1D))
                                .border(
                                    width = 1.sdp,
                                    color = Color(0xFF9BFF3A),
                                    shape = RoundedCornerShape(6.sdp)
                                )
                                .padding(horizontal = 12.sdp, vertical = 6.sdp)
                        ) {
                            OutlinedShadowText(
                                text = "Copy", shadowColor = Color(0xFF0E4104), fontSize = 12.ssp
                            )
                        }
                    }
                    Spacer(Modifier.height(4.sdp))
                    Text(
                        text = "Invite friends. Earn ${state.referralRewardPerFriendChips.formatChips()} chips for each signup using your code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFF5F5F5).copy(alpha = 0.75f),
                        fontFamily = montserrat,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.ssp
                    )

                    Spacer(Modifier.height(8.sdp))
//                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
//                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "Stage ${state.referralCurrentStage}: ${state.referralCurrentStageProgress}/${state.referralStageSize}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontFamily = montserrat,
                        fontSize = 12.ssp
                    )
                    Text(
                        text = "Current timeline: ${state.referralCurrentStageStart}–${state.referralCurrentStageEnd} friends",
                        color = Color(0xFFF5F5F5).copy(alpha = 0.5f),
                        fontFamily = montserrat,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.ssp
                    )

                    Spacer(Modifier.height(8.sdp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val slots = state.referralTimeline.ifEmpty {
                            (0 until state.referralStageSize).map {
                                ReferralTimelineUi(slotNumber = state.referralCurrentStageStart + it)
                            }
                        }
                        slots.forEach { slot ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.sdp))
                                    .background(Color(0xFF1669CE))
                                    .border(
                                        1.sdp, Color(0xFF41C0FF), RoundedCornerShape(10.sdp)
                                    )
                                    .padding(horizontal = 4.sdp, vertical = 8.sdp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(3.sdp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1669CE))
                                        .border(1.sdp, Color(0xFF41C0FF), CircleShape)
                                ) {
                                    Image(
                                        painter = painterResource(
                                            if (slot.filled) {
                                                if (slot.avatarId != 0) slot.avatarId else R.drawable.avatar1
                                            } else R.drawable.person_add
                                        ),
                                        contentDescription = "Referral slot",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .padding(if (slot.filled) 1.sdp else 6.sdp)
                                    )
                                }
                                Spacer(Modifier.height(2.sdp))
                                Text(text = if (slot.filled) slot.friendUserId.ifBlank { "Joined" } else "Pending",
                                    color = Color(0xFFBDDAFF),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = montserrat,
                                    fontSize = 8.ssp,
                                    fontWeight = FontWeight.Bold)
//                                if (slot.filled && slot.rewardChips > 0) {
//                                    Spacer(Modifier.height(3.dp))
//                                    Text(
//                                        text = "+${(slot.rewardChips)}",
//                                        color = Color(0xFF89F0B3),
//                                        style = MaterialTheme.typography.labelSmall
//                                    )
//                                }
                            }
                        }
                    }

                    state.referralError?.let { err ->
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = RedErr,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(err, color = RedErr, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onAction(ProfileUiAction.RefreshReferral) },
                        modifier = Modifier.align(Alignment.End),
                        border = BorderStroke(1.sdp, Color(0xFFB6D0FF))
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = "Refresh",
                            modifier = Modifier.size(14.sdp)
                        )

                        Spacer(modifier = Modifier.width(3.sdp))

                        Text(
                            text = if (state.referralLoading) "Refreshing…" else "Refresh Referral",
                            color = Color(0xFFB6D0FF)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.sdp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.sdp)
                ) {
                    Box(
                        modifier = Modifier
                            .height(1.sdp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0x00FFFFFF), Color(0xFFFFFFFF))
                                )
                            )
                            .weight(1f)
                    )

                    Text(
                        text = "Table Appearance",
                        fontFamily = montserrat,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        fontSize = 9.ssp
                    )

                    Box(
                        modifier = Modifier
                            .height(1.sdp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFFFFFFF), Color(0x00FFFFFF))
                                )
                            )
                            .weight(1f)
                    )
                }

                // ── Appearance card ───────────────────────────────────────────────
                SectionCard(icon = Icons.Default.Tune, title = "Table Appearance") {
                    // Background selector
                    Text(
                        text = "Background",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0x80F5F5F5),
                        fontFamily = montserrat,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.ssp
                    )
                    Spacer(Modifier.height(6.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        (0 until 5).forEach { index ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = 5),
                                onClick = { onAction(ProfileUiAction.SetBackgroundTheme(index)) },
                                selected = state.selectedBgIndex == index,
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = Color(0xFF2ECD1D),
                                    activeContentColor = Color(0xFF0E4104),
                                    activeBorderColor = Color(0xFF2ECD1D),
                                    inactiveContainerColor = Color(0xFF111534),
                                    inactiveContentColor = Color(0xFF111534),
                                    inactiveBorderColor = Color(0xFF111534)
                                ),
                                label = {
                                    Text(
                                        "${index + 1}",
                                        color = if (state.selectedBgIndex == index) Color(0xFF0E4104)
                                        else Color.White
                                    )
                                })
                        }
                    }
                    // Live background preview strip
                    if (state.selectedBgResId != 0) {
                        Spacer(Modifier.height(8.dp))
                        Image(
                            painter = painterResource(state.selectedBgResId),
                            contentDescription = "Background preview",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.sdp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.sdp, Color(0xFF41C0FF), RoundedCornerShape(10.dp)
                                )
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Table felt selector
                    Text(
                        text = "Table",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0x80F5F5F5),
                        fontFamily = montserrat,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.ssp
                    )
                    Spacer(Modifier.height(6.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        (0 until 5).forEach { index ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = 5),
                                onClick = { onAction(ProfileUiAction.SetTableTheme(index)) },
                                selected = state.selectedTableIndex == index,
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = Color(0xFF2ECD1D),
                                    activeContentColor = Color(0xFF0E4104),
                                    activeBorderColor = Color(0xFF2ECD1D),
                                    inactiveContainerColor = Color(0xFF111534),
                                    inactiveContentColor = Color(0xFF111534),
                                    inactiveBorderColor = Color(0xFF111534)
                                ),
                                label = {
                                    Text(
                                        "${index + 1}",
                                        color = if (state.selectedTableIndex == index) Color(
                                            0xFF0E4104
                                        )
                                        else Color.White
                                    )
                                })
                        }
                    }
                    // Live table-felt preview strip
                    if (state.selectedTableResId != 0) {
                        Spacer(Modifier.height(8.dp))
                        Image(
                            painter = painterResource(state.selectedTableResId),
                            contentDescription = "Table felt preview",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.sdp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.sdp, Color(0xFF41C0FF), RoundedCornerShape(10.dp)
                                )
                        )
                    }
                }

                // Preferences moved to SettingsPopup

                // ── Backend server card ───────────────────────────────────────────
                /*SectionCard(icon = Icons.Default.Link, title = "Backend Server") {
                    OutlinedTextField(
                        value = serverDraft,
                        onValueChange = { serverDraft = it },
                        label = { Text("http://host:port", color = AccentSub) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Accent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Use 10.0.2.2 for emulator · LAN IP for physical device",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.4f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onAction(ProfileUiAction.SetServerUrl(serverDraft)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Accent, contentColor = Color.Black
                            )
                        ) {
                            Text("Save URL", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onAction(ProfileUiAction.TestServerConnection) },
                            enabled = !state.isTestingConnection,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                if (state.isTestingConnection) "Testing…" else "Test",
                                color = if (state.isTestingConnection) Color.White.copy(alpha = 0.4f)
                                else Color.White
                            )
                        }
                    }
                    state.connectionCheckMessage?.let { msg ->
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val (iconVec, tint) = when (state.connectionCheckOk) {
                                true -> Icons.Default.CheckCircle to GreenOk
                                false -> Icons.Default.Warning to RedErr
                                null -> Icons.Default.Info to AccentSub
                            }
                            Icon(
                                iconVec,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                msg, style = MaterialTheme.typography.labelSmall, color = tint
                            )
                        }
                    }
                }*/

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.sdp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.sdp)
                ) {
                    Box(
                        modifier = Modifier
                            .height(1.sdp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0x00FFFFFF), Color(0xFFFFFFFF))
                                )
                            )
                            .weight(1f)
                    )

                    Text(
                        text = "App Info",
                        fontFamily = montserrat,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        fontSize = 9.ssp
                    )

                    Box(
                        modifier = Modifier
                            .height(1.sdp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFFFFFFF), Color(0x00FFFFFF))
                                )
                            )
                            .weight(1f)
                    )
                }
                // ── App info card ─────────────────────────────────────────────────
                SectionCard(icon = Icons.Default.Info, title = "App Info") {
                    InfoRow("Version", state.appVersion)
                    InfoRow("Game", "Apna Teen Patti")
                    InfoRow("Engine", "PvP Online")
                }

                Spacer(Modifier.height(24.dp))
            }
        }

        if (showSettingsPopup) {
            SettingsPopup(
                state = state, onAction = onAction, onDismiss = { showSettingsPopup = false })
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Hero preview — background + table felt + avatar
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun HeroPreview(
    state: ProfileUiState,
    walletState: WalletUiState,
    onAction: (ProfileUiAction) -> Unit,
    clipboardManager: ClipboardManager
) {
    var name by remember {
        mutableStateOf(state.displayName.ifBlank { state.selectedPlayerLabel })
    }
    var isEditing by remember { mutableStateOf(false) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.sdp)
    ) {
        Box(
            modifier = Modifier.height(140.sdp), contentAlignment = Alignment.TopCenter
        ) {
            // Layer 3 — table felt + avatar, centred
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 26.sdp)
                    .clip(RoundedCornerShape(12.sdp))
                    .border(1.sdp, Color(0xFF1AABFF), RoundedCornerShape(12.sdp))
            ) {
                // Layer 1 — background
                if (state.selectedBgResId != 0) {
                    Image(
                        painter = painterResource(state.selectedBgResId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF1A1D3A))
                    )
                }
                // Table felt card
                if (state.selectedTableResId != 0) {
                    Image(
                        painter = painterResource(state.selectedTableResId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.sdp)
                    )
                }

                // Player label badge at bottom of felt
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .align(Alignment.BottomCenter)
                ) {
                    val chips = walletState.chipsFormatted.ifBlank { state.selectedPlayerLabel }
                    Image(
                        painter = painterResource(id = R.drawable.img_chip2),
                        contentDescription = "Chips",
                        modifier = Modifier.size(13.sdp),
                        contentScale = ContentScale.Fit
                    )
                    Text(
                        text = " Chips: ", style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            fontFamily = montserrat,
                            fontSize = 11.ssp
                        ), modifier = Modifier.padding(vertical = 4.sdp)
                    )
                    Text(
                        text = chips, style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.Yellow,
                            fontFamily = montserrat,
                            fontSize = 11.ssp
                        ), modifier = Modifier.padding(vertical = 4.sdp)
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Avatar circle on top of felt
                if (state.selectedAvatarResId != 0) {
                    Image(
                        painter = painterResource(state.selectedAvatarResId),
                        contentDescription = "Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(70.sdp)
                            .clip(CircleShape)
                            .border(1.sdp, Accent, CircleShape)
                    )
                } else {
                    // Fallback: initial letter circle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(70.sdp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(listOf(Color(0xFF4CAF50), Color(0xFF1B5E20)))
                            )
                            .border(1.sdp, Accent, CircleShape)
                    ) {
                        Text(
                            state.selectedPlayerLabel.firstOrNull()?.toString() ?: "A",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // Player label badge at bottom of felt

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.sdp),
                    modifier = Modifier.padding(top = 4.sdp)
                ) {
                    if (isEditing) {
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                fontFamily = montserrat,
                                fontSize = 10.ssp
                            ),
                            modifier = Modifier.wrapContentWidth()
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(16.sdp)
                                .clickable(
                                    onClick = {
                                        onAction(ProfileUiAction.SetDisplayName(name))
                                        isEditing = false
                                    })
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.icon_container),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.size(16.sdp)
                            )
                            Image(
                                painter = painterResource(id = R.drawable.icon_tick),
                                contentDescription = "Edit",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.sdp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    } else {
                        Text(
                            text = name, style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                fontFamily = montserrat,
                                fontSize = 10.ssp
                            )
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(16.sdp)
                                .clickable(onClick = { isEditing = true })
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.icon_container),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.size(16.sdp)
                            )
                            Image(
                                painter = painterResource(id = R.drawable.ic_edit),
                                contentDescription = "Edit",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.sdp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }
            }
        }
        val userId = state.userId.ifBlank { "—" }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.sdp),
            modifier = Modifier
                .align(Alignment.End)
                .clickable {
                    clipboardManager.setText(AnnotatedString(userId))
                }
                .padding(end = 6.sdp)) {
            Text(
                text = "Player ID :",
                color = Color(0x80F5F5F5),
                fontFamily = montserrat,
                fontWeight = FontWeight.Bold,
                fontSize = 8.ssp
            )
            Text(
                text = state.userId.ifBlank { "—" },
                color = Color(0xFFF5F5F5),
                fontFamily = montserrat,
                fontWeight = FontWeight.Bold,
                fontSize = 8.ssp
            )
            Image(
                painter = painterResource(R.drawable.ic_copy),
                contentDescription = "Copy User Id",
                modifier = Modifier.size(8.sdp)
            )
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Avatar chip (player A–J selector)
// ═════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AvatarChip(
    profile: MvpProfile,
    isSelected: Boolean,
    avatarResId: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) Accent else Color(0xFF41C0FF)
    val bgColor = if (isSelected) Accent.copy(alpha = 0.14f) else BgCardAlt

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .combinedClickable(onClick = onClick)
            .clip(RoundedCornerShape(6.sdp))
            .background(bgColor)
            .border(
                width = 1.sdp, color = borderColor, shape = RoundedCornerShape(6.sdp)
            )
            .padding(vertical = 4.sdp)
    ) {
        if (avatarResId != 0) {
            Image(
                painter = painterResource(avatarResId),
                contentDescription = profile.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(28.sdp)
                    .clip(CircleShape)
                    .border(1.sdp, if (isSelected) Accent else Color(0xFF41C0FF), CircleShape)
            )
        } else {
            // Fallback letter avatar
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) Brush.radialGradient(
                            listOf(
                                Color(0xFF4CAF50), Color(0xFF1B5E20)
                            )
                        )
                        else Brush.radialGradient(listOf(Color(0xFF2A3A5A), Color(0xFF111827)))
                    )
            ) {
                Text(
                    profile.initial,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Accent else Color.White.copy(alpha = 0.8f)
                )
            }
        }
        Spacer(Modifier.height(2.sdp))
        Text(
            text = profile.label.removePrefix("Player "),
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) Accent else Color(0xFFBDDAFF),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Shared sub-composables
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun SectionCard(
    icon: ImageVector, title: String, content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.sdp))
            .background(BgCard)
            .border(1.sdp, Color(0xFF1AABFF), RoundedCornerShape(12.sdp))
            .padding(horizontal = 12.sdp, vertical = 10.sdp)
    ) {
//        Row(verticalAlignment = Alignment.CenterVertically) {
//            Box(
//                contentAlignment = Alignment.Center,
//                modifier = Modifier
//                    .size(28.dp)
//                    .clip(CircleShape)
//                    .background(Accent.copy(alpha = 0.14f))
//            ) {
//                Icon(
//                    icon, contentDescription = null, tint = Accent, modifier = Modifier.size(15.dp)
//                )
//            }
//            Spacer(Modifier.width(10.dp))
//            Text(
//                title,
//                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
//                color = Color.White
//            )
//        }
//        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector, label: String, checked: Boolean, onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = AccentSub, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        }
        Switch(
            checked = checked, onCheckedChange = onToggle, colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Accent,
                uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.18f)
            )
        )
    }
}

@Composable
private fun LanguageChip(
    label: String, isSelected: Boolean, onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clickable(onClick = onClick)
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) Accent.copy(alpha = 0.18f) else BgCardAlt)
            .border(
                1.dp,
                if (isSelected) Accent else Color.White.copy(alpha = 0.12f),
                RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) Accent else Color.White.copy(alpha = 0.7f),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.sdp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = AccentSub,
            fontWeight = FontWeight.SemiBold,
            fontFamily = montserrat
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontFamily = montserrat
        )
    }
}

@Composable
private fun PersonaTierBadge(personaType: String, rewardMultiplier: Double) {
    val tierColor = when (personaType.uppercase()) {
        "SILVER" -> Color(0xFFC0C0C0)
        "GOLD" -> Color(0xFFFFD700)
        "DIAMOND" -> Color(0xFF64B5F6)
        else -> Color(0xFFCD7F32) // BRONZE
    }
    Row(
        modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Persona",
            style = MaterialTheme.typography.bodySmall,
            color = AccentSub,
            modifier = Modifier.width(100.dp)
        )
        Box(
            modifier = Modifier
                .background(tierColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                .border(1.dp, tierColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                personaType.uppercase(),
                color = tierColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (rewardMultiplier > 1.0) {
            Spacer(Modifier.weight(1f))
            Text("${rewardMultiplier}× rewards", fontSize = 11.sp, color = AccentSub)
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Wallet balance card
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun WalletBalanceCard(walletState: WalletUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF13152E))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Chips
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1E1A0A))
                .border(1.dp, Color(0xFFFFA300).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.coins),
                contentDescription = "Chips",
                modifier = Modifier.size(20.dp),
                contentScale = ContentScale.Fit
            )
            Column {
                Text(
                    text = "Chips",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFA300).copy(alpha = 0.75f)
                )
                Text(
                    text = walletState.chipsFormatted,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFFA300)
                )
            }
        }

        // Gems
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF140E1E))
                .border(1.dp, Color(0xFF8D6BFF).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.gems_pile_01),
                contentDescription = "Gems",
                modifier = Modifier.size(20.dp),
                contentScale = ContentScale.Fit
            )
            Column {
                Text(
                    text = "Gems",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF8D6BFF).copy(alpha = 0.75f)
                )
                Text(
                    text = walletState.gemsFormatted,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF8D6BFF)
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0B1E)
@Composable
fun ProfileScreenPreview() {
    val mockProfiles = PlayerIdentity.allProfiles
    val state = ProfileUiState(
        userId = "player_a",
        playerTag = "#A3F291BC",
        selectedPlayerId = "player_a",
        selectedPlayerLabel = "Player A",
        profiles = mockProfiles,
        selectedBgIndex = 1,
        selectedTableIndex = 2,
        selectedBgResId = R.drawable.bg5,
        selectedTableResId = R.drawable.table5,
        selectedAvatarResId = R.drawable.avatar1,
        referralCode = "GOLDEN88",
        referralRewardPerFriendChips = 50000L,
        referralTimeline = listOf(
            ReferralTimelineUi(
                slotNumber = 1,
                filled = true,
                friendTag = "#USER1",
                rewardChips = 50000L,
                avatarId = R.drawable.avatar1
            ),
            ReferralTimelineUi(
                slotNumber = 2,
                filled = true,
                friendTag = "#USER2",
                rewardChips = 50000L,
                avatarId = R.drawable.avatar1
            ),
            ReferralTimelineUi(slotNumber = 3, filled = false),
            ReferralTimelineUi(slotNumber = 4, filled = false),
            ReferralTimelineUi(slotNumber = 5, filled = false)
        )
    )
    val walletState = WalletUiState(
        chips = 1250000L, gems = 450L, isLoaded = true
    )

    ProfileScreen(state = state, walletState = walletState, onBack = {}, onAction = {})
}
