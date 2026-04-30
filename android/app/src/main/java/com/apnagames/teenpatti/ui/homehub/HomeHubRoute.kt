package com.apnagames.teenpatti.ui.homehub

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.AppPreferences
import com.apnagames.teenpatti.data.InboxApi
import com.apnagames.teenpatti.data.PlayerIdentity
import com.apnagames.teenpatti.data.auth.AuthTokenStore
import com.apnagames.teenpatti.presentation.dailychallenges.DailyChallengesViewModel
import com.apnagames.teenpatti.presentation.dailyreward.DailyRewardViewModel
import com.apnagames.teenpatti.presentation.gullak.GullakViewModel
import com.apnagames.teenpatti.presentation.leaderboard.LeaderboardViewModel
import com.apnagames.teenpatti.presentation.offers.OfferQueueViewModel
import com.apnagames.teenpatti.presentation.profile.ProfileUiAction
import com.apnagames.teenpatti.presentation.profile.ProfileViewModel
import com.apnagames.teenpatti.presentation.progression.ProgressionUiState
import com.apnagames.teenpatti.presentation.progression.ProgressionViewModel
import com.apnagames.teenpatti.presentation.referral.ReferralUiState
import com.apnagames.teenpatti.presentation.referral.ReferralViewModel
import com.apnagames.teenpatti.presentation.shop.ShopViewModel
import com.apnagames.teenpatti.presentation.wallet.WalletUiState
import com.apnagames.teenpatti.presentation.wallet.WalletViewModel
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.ui.inbox.InboxViewModel
import com.apnagames.teenpatti.ui.offers.OfferQueueOverlay
import com.apnagames.teenpatti.ui.persona.PersonaViewModel
import com.apnagames.teenpatti.utils.montserrat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

@Composable
fun HomeHubRoute(
    onOpenTeenPatti: () -> Unit,
    onOpenDailyReward: () -> Unit = {},
    onOpenGoolak: () -> Unit = {},
    onOpenMissions: () -> Unit = {},
    onOpenLuckyCards: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
    onOpenWalletTx: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenReferral: () -> Unit = {},
    onOpenShop: () -> Unit = {},
    onOpenStreak: () -> Unit = {},
    onOpenPersona: () -> Unit = {},
    onOpenInbox: () -> Unit = {},
    onOpenSocial: () -> Unit = {},
    onOpenSpinWheel: () -> Unit = {},
    onOpenFreeChips: () -> Unit = {},
    initialPopup: String = ""
) {
    val progressionVm: ProgressionViewModel = viewModel()
    val progressionState by progressionVm.uiState.collectAsStateWithLifecycle()

    val walletVm: WalletViewModel = viewModel()
    val walletState by walletVm.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { walletVm.refresh() }

    val dailyRewardVm: DailyRewardViewModel = viewModel()

    val missionsVm: DailyChallengesViewModel = viewModel()

    val referralVm: ReferralViewModel = viewModel()
    val referralState by referralVm.uiState.collectAsStateWithLifecycle()

    val gullakVm: GullakViewModel = viewModel()

    val leaderboardVm: LeaderboardViewModel = viewModel()

    val shopVm: ShopViewModel = viewModel()

    val inboxVm: InboxViewModel = viewModel()

    val profileVm: ProfileViewModel = viewModel()
    LaunchedEffect(Unit) {
        profileVm.onAction(ProfileUiAction.RefreshReferral)
    }

    val personaVm: PersonaViewModel = viewModel()
    val personaState by personaVm.uiState.collectAsStateWithLifecycle()
    val hasPendingPersonaTransition = personaState.pendingTransition != null

    var inboxUnreadCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        inboxUnreadCount = withContext(Dispatchers.IO) {
            runCatching { InboxApi.fetchUnreadCount() }.getOrDefault(0)
        }
    }

    val offerVm: OfferQueueViewModel = viewModel()
    val offerState by offerVm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        offerVm.loadOffers(
            trigger = "home_hub_open", level = progressionState.level
        )
    }
    var showDailyBonusPopup by remember { mutableStateOf(false) }
    var popupHandled by remember(initialPopup) { mutableStateOf(false) }
    LaunchedEffect(initialPopup, progressionState.level) {
        if (popupHandled) return@LaunchedEffect
        when (initialPopup.trim().lowercase()) {
            "free_chips" -> onOpenFreeChips()
            "offers", "offer" -> offerVm.loadOffers(
                trigger = "deeplink_popup", level = progressionState.level
            )

            "daily_reward", "daily_bonus" -> {
                // Show as in-place popup rather than navigating to a separate screen.
                // (The old behavior can still be used via deep links to `daily_reward` route.)
                // Note: handled only once because of `popupHandled`.
                // This is intentionally a no-op for guest users if server state is not ready yet.
                showDailyBonusPopup = true
            }

            else -> Unit
        }
        popupHandled = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeHubScreen(
            onOpenTeenPatti = onOpenTeenPatti,
            onOpenDailyReward = { showDailyBonusPopup = true },
            onOpenStreak = onOpenStreak,
            onOpenPersona = onOpenPersona,
            hasPendingPersonaTransition = hasPendingPersonaTransition,
            onFreeChipsClick = onOpenFreeChips,
            onOpenGoolak = onOpenGoolak,
            onOpenMissions = onOpenMissions,
            onOpenLuckyCards = onOpenLuckyCards,
            onOpenLeaderboard = onOpenLeaderboard,
            onOpenWalletTx = onOpenWalletTx,
            onOpenProfile = onOpenProfile,
            onOpenReferral = onOpenReferral,
            onOpenShop = onOpenShop,
            onOpenInbox = onOpenInbox,
            onOpenSocial = onOpenSocial,
            onOpenSpinWheel = onOpenSpinWheel,
            inboxUnreadCount = inboxUnreadCount,
            progressionState = progressionState,
            walletState = walletState,
            referralState = referralState
        )

        offerState.currentOffer?.let { offer ->
            LaunchedEffect(offer.id) {
                offerVm.onOfferDisplayed(offer.id)
            }
            OfferQueueOverlay(
                offer = offer,
                countdownRemainingMs = offerState.countdownRemainingMs,
                onCta = {
                    offerVm.onCtaClicked()
                    onOpenShop()
                },
                onDismiss = { offerVm.dismissCurrent() },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showDailyBonusPopup) {
            DailyBonusPopup(
                vm = dailyRewardVm,
                onDismiss = { showDailyBonusPopup = false },
                onWalletRefresh = { walletVm.refresh() },
            )
        }
    }
}

@Composable
private fun HomeHubScreen(
    onOpenTeenPatti: () -> Unit,
    onOpenDailyReward: () -> Unit = {},
    onOpenStreak: () -> Unit = {},
    onOpenPersona: () -> Unit = {},
    hasPendingPersonaTransition: Boolean = false,
    onFreeChipsClick: () -> Unit = {},
    onOpenGoolak: () -> Unit = {},
    onOpenMissions: () -> Unit = {},
    onOpenLuckyCards: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
    onOpenWalletTx: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenReferral: () -> Unit = {},
    onOpenShop: () -> Unit = {},
    onOpenInbox: () -> Unit = {},
    onOpenSocial: () -> Unit = {},
    onOpenSpinWheel: () -> Unit = {},
    inboxUnreadCount: Int = 0,
    progressionState: ProgressionUiState = ProgressionUiState(),
    walletState: WalletUiState = WalletUiState(),
    referralState: ReferralUiState = ReferralUiState()
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF15266F), Color(0xFF1661C4), Color(0xFF15266F)
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NewTopBar(
                progressionState = progressionState,
                walletState = walletState,
                onOpenProfile = onOpenProfile,
                onOpenInbox = onOpenInbox,
                inboxUnreadCount = inboxUnreadCount,
                onOpenShop = onOpenShop
            )
            HorizontalDivider(
                color = Color("#28AEF0".toColorInt()), thickness = 1.sdp
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center
                ) {
                    Column(
                        modifier = Modifier.padding(top = 8.sdp),
                        verticalArrangement = Arrangement.spacedBy(8.sdp)
                    ) {
                        SideFeatureButton(R.drawable.icon_freechips, "Free Chips", onFreeChipsClick)
                        SideFeatureButton(
                            R.drawable.icon_daily_bonus, "Daily Bonus", onOpenDailyReward
                        )
                        SideFeatureButton(R.drawable.icon_gullak, "Gullak", onOpenGoolak)
                    }

                    // Center: Welcome Offer (compact, just below top bar) then Logo, Play
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .wrapContentWidth(Alignment.CenterHorizontally)
                            .widthIn(max = 360.sdp)
                            .padding(horizontal = 6.sdp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_welcomebanner),
                            contentDescription = "Welcome Offer",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenShop),
                            contentScale = ContentScale.FillWidth
                        )

                        Spacer(modifier = Modifier.height(26.sdp))

                        Image(
                            painter = painterResource(id = R.drawable.img_logo_teenpatti),
                            contentDescription = "Apna Teen Patti Logo",
                            modifier = Modifier.width(136.sdp),
                            contentScale = ContentScale.FillWidth
                        )
                    }

                    // Right Side Buttons — aligned to top
                    Column(
                        modifier = Modifier.padding(top = 8.sdp),
                        verticalArrangement = Arrangement.spacedBy(8.sdp)
                    ) {
                        SideFeatureButton(
                            R.drawable.icon_referearn,
                            "Refer & Earn",
                            onOpenReferral,
                            bgResId = R.drawable.btn_sidemenu_right
                        )/*SideFeatureButton(
                            R.drawable.icon_luckycards,
                            "Lucky Cards",
                            onOpenLuckyCards,
                            bgResId = R.drawable.btn_sidemenu_right
                        )*/
                        SideFeatureButton(
                            R.drawable.icon_cart,
                            "Shop",
                            onOpenShop,
                            bgResId = R.drawable.btn_sidemenu_right
                        )/*SideFeatureButton(
                            R.drawable.icon_spin_wheel,
                            "Spin Wheel",
                            onOpenSpinWheel,
                            bgResId = R.drawable.btn_sidemenu_right
                        )*/
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = 50.sdp)
                ) {
                    PlayButton(onClick = onOpenTeenPatti)
                }

                // Bottom Panel: Missions & Leaderboard (icon + label)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 20.sdp),
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Spacer(modifier = Modifier.width(30.sdp))
                        BottomFeatureButton(R.drawable.icon_missions, "Missions", onOpenMissions)
                        BottomFeatureButton(
                            R.drawable.img_leaderboard, "Leaderboard", onOpenLeaderboard
                        )
                        Spacer(modifier = Modifier.width(30.sdp))
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 8.sdp, vertical = 4.sdp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clickable(onClick = onOpenInbox)
                                .size(30.sdp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.icon_container),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.size(30.sdp)
                            )
                            Image(
                                painter = painterResource(id = R.drawable.icon_message),
                                contentDescription = "Inbox",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.sdp),
                                contentScale = ContentScale.Fit
                            )
                            if (inboxUnreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.sdp)
                                        .clip(CircleShape)
                                        .background(Color.Red)
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.sdp, y = (-4).sdp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clickable(onClick = onOpenShop)
                                .size(30.sdp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(30.sdp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.icon_container),
                                    contentDescription = null,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.size(30.sdp)
                                )
                                Image(
                                    painter = painterResource(id = R.drawable.icon_shop),
                                    contentDescription = "Shop",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.sdp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Banner Ad Space Placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.sdp),
                contentAlignment = Alignment.Center
            ) {}
        }
    }
}

@Composable
private fun ImageButton(resId: Int, onClick: () -> Unit, widthDp: Int = 72) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = null,
        modifier = Modifier
            .width(widthDp.sdp)
            .clickable(onClick = onClick),
        contentScale = ContentScale.FillWidth
    )
}

@Composable
private fun SideFeatureButton(
    iconResId: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bgResId: Int = R.drawable.btn_sidemenu
) {
    Box(
        modifier = modifier
            .clickable(onClick = onClick)
            .width(64.sdp)
    ) {
        Image(
            painter = painterResource(id = bgResId),
            contentDescription = "background",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .width(64.sdp)
                .aspectRatio(2.2f),
            contentScale = ContentScale.FillBounds,
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.sdp)
        ) {
            Image(
                painter = painterResource(id = iconResId),
                contentDescription = label,
                modifier = Modifier
                    .size(36.sdp)
                    .padding(bottom = 2.sdp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 8.ssp,
                fontFamily = montserrat,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(
                        includeFontPadding = false
                    )
                ),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BottomFeatureButton(
    iconResId: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clickable(onClick = onClick)
            .width(90.sdp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.btn_container_bottom),
            contentDescription = "background",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .width(90.sdp)
                .height(44.sdp),
            contentScale = ContentScale.FillBounds,
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 9.sdp)
        ) {
            Image(
                painter = painterResource(id = iconResId),
                contentDescription = label,
                modifier = Modifier.size(66.sdp),
                contentScale = ContentScale.Fit
            )
            OutlinedShadowText(
                text = label, shadowColor = Color("#220F5E".toColorInt()), fontSize = 10.ssp
            )
        }
    }
}

@Composable
private fun NewTopBar(
    progressionState: ProgressionUiState,
    walletState: WalletUiState,
    onOpenProfile: () -> Unit,
    onOpenInbox: () -> Unit,
    inboxUnreadCount: Int,
    onOpenShop: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E2C99))
            .padding(horizontal = 10.sdp), verticalAlignment = Alignment.CenterVertically
    ) {
        // Profile block — rectangular card with background
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.sdp))
                .clickable(onClick = onOpenProfile)
                .padding(vertical = 8.sdp), verticalAlignment = Alignment.CenterVertically
        ) {
            val avatarResId = PlayerIdentity.avatarResIdForUserId(PlayerIdentity.userId)
            Box(
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    contentAlignment = Alignment.Center, modifier = Modifier.size(34.sdp)
                ) {
                    Image(
                        painter = painterResource(id = avatarResId),
                        contentDescription = "Character",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.sdp)
                            .clip(RoundedCornerShape(4.sdp))
                    )

                    Image(
                        painter = painterResource(id = R.drawable.img_frame),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.padding(start = 4.sdp)
            ) {
                val userName: String = AppPreferences.displayName()
                    .ifEmpty { AuthTokenStore.userId ?: "user_name user_name" }
                Text(
                    text = userName,
                    color = Color.White,
                    fontSize = 8.ssp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = montserrat,
                    maxLines = 1,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(
                            includeFontPadding = false
                        )
                    ),
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .wrapContentWidth()
                        .widthIn(max = 80.sdp)
                        .padding(bottom = 1.sdp)
                )
                // Level badge + progress bar row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Level badge (shield-like rounded rect)
                    Box(
                        modifier = Modifier
                            .width(
                                when (progressionState.level.toString().length) {
                                    1, 2 -> 16.sdp
                                    3 -> 19.sdp
                                    else -> 22.sdp
                                }
                            )
                            .height(19.sdp)
                            .zIndex(1f), contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.icon_level),
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = progressionState.level.toString(),
                            color = Color.White,
                            fontSize = 6.ssp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = montserrat,
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(
                                    includeFontPadding = false
                                )
                            ),
                            modifier = Modifier
                                .wrapContentHeight(Alignment.CenterVertically)
                                .offset(y = (-1).sdp)
                        )
                    }
                    // Progress bar: track with green fill, text overlay
                    val totalForLevel = progressionState.nextLevelXPRequired
                        ?: (progressionState.currentLevelXP + progressionState.xpRemainingToNextLevel).coerceAtLeast(
                            1L
                        )
                    val progressText = "${progressionState.currentLevelXP} / $totalForLevel"
                    Box(
                        modifier = Modifier
                            .offset((-9).sdp)
                            .width(60.sdp)
                            .height(12.sdp)
                            .clip(RoundedCornerShape(6.sdp))
                            .background(Color(0xFF2C2C2C))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(
                                    progressionState.progressFraction.coerceIn(
                                        0f, 1f
                                    )
                                )
                                .fillMaxHeight()
                                .padding(1.sdp)
                                .clip(RoundedCornerShape(6.sdp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF58FE3F), Color(0xFF4ED51E), Color(0xFF19920C)
                                        )
                                    )
                                )
                        )
                        OutlinedShadowText(
                            text = progressText,
                            shadowColor = Color(0xFF121212),
                            fontSize = 6.ssp,
                            boxModifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Inbox — with popout background
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.sdp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            /*Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clickable(onClick = onOpenInbox)
                    .size(30.sdp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.icon_container),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.size(30.sdp)
                )
                Image(
                    painter = painterResource(id = R.drawable.icon_message),
                    contentDescription = "Inbox",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.sdp),
                    contentScale = ContentScale.Fit
                )
                if (inboxUnreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(8.sdp)
                            .clip(CircleShape)
                            .background(Color.Red)
                            .align(Alignment.TopEnd)
                            .offset(x = 4.sdp, y = (-4).sdp)
                    )
                }
            }*/

            // Wallet Pill
            Box(
                modifier = Modifier.wrapContentSize(), contentAlignment = Alignment.Center
            ) {
                // Pill — sits in center, padded on sides to reserve space for overflow elements
                Row(
                    modifier = Modifier
                        .padding(
                            start = 8.sdp, end = 6.sdp
                        )
                        .border(
                            width = 1.sdp,
                            color = Color(0xFF8EC1FF),
                            shape = RoundedCornerShape(14.sdp)
                        )
                        .height(22.sdp)
                        .clip(RoundedCornerShape(15.sdp))
                        .background(Color(0xFF0E1760))
                        .padding(start = 14.sdp, end = 10.sdp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedShadowText(
                        text = walletState.chipsFormatted,
                        shadowColor = Color(0xFF121212),
                        fontSize = 10.ssp,
                        boxModifier = Modifier.padding(horizontal = 7.sdp)
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.img_chip2),
                    contentDescription = "Chips",
                    modifier = Modifier
                        .size(26.sdp)
                        .align(Alignment.CenterStart),
                    contentScale = ContentScale.Fit
                )

                // Green button — 36dp so it also overflows pill top & bottom
                Box(
                    modifier = Modifier
                        .size(17.sdp)
                        .align(Alignment.CenterEnd)
                        .clip(RoundedCornerShape(7.sdp))
                        .border(
                            width = 1.sdp,
                            color = Color("#194800".toColorInt()),
                            shape = RoundedCornerShape(7.sdp)
                        )
                        .padding(1.sdp)
                        .background(Color("#6EFC23".toColorInt()))
                        .clickable(onClick = onOpenShop), contentAlignment = Alignment.Center
                ) {
                    Text(
                        "+",
                        color = Color("#194800".toColorInt()),
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = montserrat,
                        fontSize = 13.ssp,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(
                                includeFontPadding = false
                            )
                        )
                    )
                }
            }

            /*Box(
                modifier = Modifier
                    .clickable(onClick = onOpenShop)
                    .size(30.sdp)
            ) {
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
                        painter = painterResource(id = R.drawable.icon_shop),
                        contentDescription = "Shop",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.sdp),
                        contentScale = ContentScale.Fit
                    )
                }
            }*/
        }
    }
}

@Composable
private fun PlayButton(onClick: () -> Unit) {
    Image(
        painter = painterResource(id = R.drawable.card_teenpatti), // Exact image provided for Play Button
        contentDescription = "Play Button",
        modifier = Modifier
            .width(126.sdp)
            .height(180.sdp)
            .clickable(onClick = onClick),
        contentScale = ContentScale.FillBounds
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF521B48)
@Composable
private fun HomeHubScreenPreview() {
    HomeHubScreen(
        onOpenTeenPatti = {},
        onOpenDailyReward = {},
        onOpenStreak = {},
        onOpenPersona = {},
        onFreeChipsClick = {},
        onOpenGoolak = {},
        onOpenMissions = {},
        onOpenLuckyCards = {},
        onOpenLeaderboard = {},
        onOpenWalletTx = {},
        onOpenProfile = {},
        onOpenReferral = {},
        onOpenShop = {},
        onOpenInbox = {})
}