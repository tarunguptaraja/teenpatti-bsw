package com.apnagames.teenpatti.ui.shop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.zIndex
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.ShopCatalogService
import com.apnagames.teenpatti.data.ShopHeroCard
import com.apnagames.teenpatti.data.ShopProduct
import com.apnagames.teenpatti.data.ShopPromoCard
import com.apnagames.teenpatti.data.ShopTab
import com.apnagames.teenpatti.presentation.shop.ShopPurchaseState
import com.apnagames.teenpatti.presentation.shop.ShopUiState
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.ui.theme.TeenpattiTheme
import com.apnagames.teenpatti.utils.montserrat
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

// ── Palette (matches HomeHub / Profile dark-purple theme) ────────────────────
private val BgDeep = Color(0xFF0A0B1E)
private val BgCard = Color(0xFF13152E)
private val BgCardAlt = Color(0xFF1A1D3A)
private val Accent = Color(0xFFFFD700)   // gold
private val AccentSub = Color(0xFFBDB7E7)
private val GreenOk = Color(0xFF4CAF50)
private val RedErr = Color(0xFFEF5350)

// Matches the main shop screen gradient (also used for the top bar).
private val ShopGradient = Brush.horizontalGradient(
    listOf(
        Color(0xFF15266F), Color(0xFF1661C4), Color(0xFF15266F)
    )
)

// Tab/card accent colours by tab type
private val ChipAccent = Color(0xFF5C3B8A)   // purple – chips
private val GemAccent = Color(0xFF8A145C)   // magenta – gems
private val GoldAccent = Color(0xFFAA7B1A)   // dark gold – gold pass

// ═════════════════════════════════════════════════════════════════════════════
// ShopScreen
// ═════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopScreen(
    state: ShopUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onBuyProduct: (String) -> Unit = {},
    onDismissPurchaseState: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ShopGradient)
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
                        text = "Shop",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.ssp,
                        fontFamily = montserrat
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {

//                // ── Tab row ───────────────────────────────────────────────
//                ShopTabRow(
//                    tabs          = state.tabs,
//                    selectedIndex = state.selectedTabIndex,
//                    onSelectTab   = onSelectTab
//                )
//
//                // ── Non-blocking notice strip ─────────────────────────────
//                if (state.nonBlockingNotice != null || state.isRefreshing) {
//                    ShopStatusStrip(
//                        text        = state.nonBlockingNotice ?: "Refreshing catalog...",
//                        isRefreshing = state.isRefreshing
//                    )
//                }

                    // ── Tab content ───────────────────────────────────────────
                    val selectedTab = state.selectedTab
                    when {
                        state.isLoading -> ShopLoadingState()
                        state.error != null -> ShopErrorState(
                            error = state.error, onRetry = onRetry
                        )

                        selectedTab != null -> AnimatedContent(
                            targetState = selectedTab, transitionSpec = {
                                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(
                                    animationSpec = tween(
                                        140
                                    )
                                )
                            }, label = "shop_tab_switch"
                        ) { tab ->
                            ShopTabContent(tab = tab, onBuyProduct = onBuyProduct)
                        }

                        else -> ShopErrorState(
                            error = "Shop catalog is empty", onRetry = onRetry
                        )
                    }
                }

                // ── Purchase overlays (stacked above content) ─────────────────
                val ps = state.purchaseState

                // In-progress scrim
                if (ps is ShopPurchaseState.InProgress) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.60f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = Accent)
                            Text(
                                "Processing purchase...",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                // Success toast banner
                if (ps is ShopPurchaseState.Success) {
                    LaunchedEffect(ps) {
                        kotlinx.coroutines.delay(2500)
                        onDismissPurchaseState()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(GreenOk)
                                .border(
                                    1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    "Purchase Successful!",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Your wallet has been updated.",
                                    color = Color.White.copy(alpha = 0.9f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                // Error dialog
                if (ps is ShopPurchaseState.Error) {
                    AlertDialog(
                        onDismissRequest = onDismissPurchaseState,
                        title = { Text("Purchase Failed") },
                        text = { Text(ps.message) },
                        confirmButton = {
                            TextButton(onClick = onDismissPurchaseState) { Text("OK") }
                        })
                }
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Tab row
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun ShopTabRow(
    tabs: List<ShopTab>, selectedIndex: Int, onSelectTab: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            val bgColor by animateColorAsState(
                targetValue = if (selected) Accent.copy(alpha = 0.15f) else BgCard,
                animationSpec = tween(200),
                label = "shop_tab_bg_$index"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) Accent else Color.White.copy(alpha = 0.12f),
                animationSpec = tween(200),
                label = "shop_tab_border_$index"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectTab(index) }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = tab.title,
                        color = if (selected) Accent else Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                    tab.badge?.takeIf { it.isNotBlank() }?.let {
                        ShopBadgePill(text = it, bgColor = RedErr)
                    }
                }
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Status strip
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun ShopStatusStrip(text: String, isRefreshing: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BgCard)
            .border(
                1.dp,
                if (isRefreshing) Accent.copy(alpha = 0.35f) else AccentSub.copy(alpha = 0.25f),
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isRefreshing) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Accent
            )
        }
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Tab content dispatcher
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun ShopTabContent(tab: ShopTab, onBuyProduct: (String) -> Unit = {}) {
    val isEffectivelyEmpty = tab.hero == null && tab.leftPromo == null && tab.items.isEmpty()
    if (isEffectivelyEmpty) {
        ShopEmptyState(tab.title); return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        this
        val isLandscape = maxWidth > maxHeight
        when (tab.id) {
            "gold_pass" -> {
//                GoldPassContent(tab = tab, isLandscape = isLandscape)
            }

            else -> ProductGridContent(
                tab = tab,
                isLandscape = isLandscape,
                maxWidthDp = maxWidth,
                onBuyProduct = onBuyProduct
            )
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Product grid content (Chips / Gems)
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun ProductGridContent(
    tab: ShopTab, isLandscape: Boolean, maxWidthDp: Dp, onBuyProduct: (String) -> Unit = {}
) {
    val spacing = if (isLandscape) 12.dp else 6.dp
    if (isLandscape) {
        val promoWidth = min(240.dp, maxWidthDp * 0.24f)
        val columns = when {
            tab.id == "gems" && maxWidthDp >= 900.dp -> 4
            tab.id == "gems" -> 3
            maxWidthDp >= 980.dp -> 4
            else -> 3
        }
        Row(
            modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            tab.leftPromo?.let {
                PromoPanelCard(
                    promo = it,
                    compact = false,
                    modifier = Modifier
                        .width(promoWidth)
                        .fillMaxHeight()
                )
            }
            ProductGrid(
                items = tab.items,
                columns = columns,
                spacing = spacing,
                onBuyProduct = onBuyProduct,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    } else {
        val columns = when {
            tab.id == "gems" && maxWidthDp >= 520.dp -> 3
            else -> 2
        }
        Column(
            modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
//            tab.leftPromo?.let {
//                PromoPanelCard(
//                    promo = it, compact = true, modifier = Modifier
//                        .fillMaxWidth()
//                        .height(152.dp)
//                )
//            }
            ProductGrid(
                items = tab.items,
                columns = 3,
                spacing = spacing,
                onBuyProduct = onBuyProduct,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ProductGrid(
    items: List<ShopProduct>,
    columns: Int,
    spacing: Dp,
    onBuyProduct: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns.coerceAtLeast(1)),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        items(items, key = { it.id }) { item ->
            ShopProductCard(item = item, onBuyProduct = onBuyProduct)
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Promo panel (left panel / top panel depending on orientation)
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun PromoPanelCard(
    promo: ShopPromoCard, compact: Boolean = false, modifier: Modifier = Modifier
) {
    val imageRes = rememberShopImageRes(promo.imageKey)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(BgCard)
            .border(1.5.dp, Accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        // Ribbon tag (top-left)
        promo.ribbonKey?.let {
            ShopRibbon(
                text = promo.accentText ?: it.uppercase(),
                bgColor = ribbonColor(it),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
        }

        if (compact) {
            // Horizontal layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Image
                Box(
                    modifier = Modifier
                        .width(90.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgCardAlt), contentAlignment = Alignment.Center
                ) {
                    if (imageRes != null) {
                        Image(
                            painter = painterResource(imageRes),
                            contentDescription = promo.title,
                            modifier = Modifier.size(66.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Icon(
                            Icons.Default.EmojiEvents,
                            null,
                            tint = Accent,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                // Text + CTA
                Column(
                    modifier = Modifier.weight(1f), verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            promo.title,
                            color = Accent,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            promo.subtitle,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ShopBuyButton(
                        text = promo.ctaLabel, modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            // Vertical layout (landscape side panel)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgCardAlt),
                        contentAlignment = Alignment.Center
                    ) {
                        if (imageRes != null) {
                            Image(
                                painter = painterResource(imageRes),
                                contentDescription = promo.title,
                                modifier = Modifier.size(64.dp),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Icon(
                                Icons.Default.EmojiEvents,
                                null,
                                tint = Accent,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                    Text(
                        promo.title,
                        color = Accent,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    Text(
                        promo.subtitle,
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ShopBuyButton(
                    text = promo.ctaLabel, modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Product card
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun ShopProductCard(item: ShopProduct, onBuyProduct: (String) -> Unit = {}) {
    val imageRes = rememberShopImageRes(item.imageKey)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var entered by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(item.id) { entered = true }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = tween(90),
        label = "shop_card_press"
    )
    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.97f,
        animationSpec = tween(220),
        label = "shop_card_enter_scale"
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(220),
        label = "shop_card_enter_alpha"
    )
    val enterOffset by animateDpAsState(
        targetValue = if (entered) 0.dp else 8.dp,
        animationSpec = tween(220),
        label = "shop_card_enter_offset"
    )

    val cardAccent = when (item.theme) {
        "offer" -> Color(0xFF6B1040)
        "gems" -> Color(0xFF5C0E48)
        "highlight" -> Color(0xFFECBA13)
        else -> Color(0xFF5AB5FF)
    }
    val borderAccent = when (item.theme) {
        "offer" -> Color(0xFFE8406A)
        "gems" -> Color(0xFFCC44AA)
        "highlight" -> Color(0xFF143a71)
        else -> Color(0xFF143a71)
    }

    Box(
        modifier = Modifier
//            .offset(y = enterOffset)
//            .alpha(enterAlpha)
//            .scale(pressScale * enterScale)
            .fillMaxWidth()
            .height(124.sdp)
            .clickable(
                interactionSource = interactionSource, indication = null
            ) { onBuyProduct(item.id) }) {
        // Badge ribbon
        item.strikePrice?.takeIf { it.isNotBlank() }?.let { badge ->
            ShopRibbon(
                text = badge,
                bgColor = RedErr,
                modifier = Modifier
                    .height(16.sdp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.sdp)
                    .zIndex(1f)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = 8.sdp)
                .clip(RoundedCornerShape(6.sdp))
                .background(cardAccent)
                .border(
                    1.sdp, brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFEF73F),
                            Color.White,
                            Color(0xFFFECA0F),
                            Color(0xFFFFE587),
                            Color(0xFFF38B14)
                        )
                    ), RoundedCornerShape(6.sdp)
                )
        ) {
            // Upper body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Strike price + quantity
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OutlinedShadowText(
                            text = item.quantity, shadowColor = Color(0xFF220F5E), fontSize = 16.ssp
                        )
                        item.badge?.takeIf { it.isNotBlank() }?.let { badge ->
                            Text(
                                text = badge,
                                fontFamily = montserrat,
                                color = if (item.theme == "highlight") Color(0xFF8A1D1D) else Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.ssp
                            )
                        }
                    }
                    // Product image
                    if (imageRes != null) {
                        Image(
                            painter = painterResource(imageRes),
                            contentDescription = item.quantity,
                            modifier = Modifier.size(46.sdp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Diamond,
                            contentDescription = null,
                            tint = borderAccent,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }
            }
            // Price bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.sdp)
                    .background(Color(0xFF2ECD1D)),
                contentAlignment = Alignment.Center
            ) {
                OutlinedShadowText(
                    text = item.price, shadowColor = Color(0xFF0E4104), fontSize = 14.ssp
                )
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Gold Pass content
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun GoldPassContent(tab: ShopTab, isLandscape: Boolean) {
    val hero = tab.hero
    if (hero == null) {
        ShopErrorState(error = "Gold Pass config missing", onRetry = null); return
    }

    if (isLandscape) {
        Row(
            modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GoldPassHeroCard(
                hero = hero, modifier = Modifier
                    .weight(1.35f)
                    .fillMaxHeight()
            )
            GoldPassBenefitsCard(
                hero = hero, isLandscape = true, modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GoldPassHeroCard(
                hero = hero, modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.15f)
            )
            GoldPassBenefitsCard(
                hero = hero, isLandscape = false, modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.85f)
            )
        }
    }
}

@Composable
private fun GoldPassHeroCard(hero: ShopHeroCard, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2C1A00), Color(0xFF1A0E00), BgCard)
                )
            )
            .border(2.dp, Accent, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Title banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFB8420A), Color(0xFFFF6B35), Color(0xFFB8420A))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = hero.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    maxLines = 2
                )
            }

            // Chip value + GP badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFFD32929), Color(0xFF7A0A0A))
                            )
                        )
                        .border(3.dp, Accent, CircleShape), contentAlignment = Alignment.Center
                ) {
                    Text(
                        "GP",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Text(
                    text = hero.chipValue,
                    color = Accent,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Black
                )
            }

            // Stats
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BgCardAlt)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoldPassStatLine("Collect Now", hero.collectNow)
                    GoldPassStatLine("Gold Bonus", hero.goldBonus)
                }
            }

            Spacer(Modifier.weight(1f))

            // Price button
            ShopBuyButton(
                text = buildString {
                    hero.strikeLabel?.takeIf { it.isNotBlank() }?.let { append("$it  ") }
                    append(hero.priceLabel)
                }, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GoldPassBenefitsCard(
    hero: ShopHeroCard, isLandscape: Boolean, modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(BgCard)
            .border(2.dp, Accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Benefits",
                    color = Accent,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallIconPill(icon = Icons.Default.Info, label = "Info")
                    hero.helpLabel?.let { SmallTextPill(it) }
                }
            }

            if (isLandscape && hero.benefits.size >= 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BenefitTile(text = hero.benefits[0], modifier = Modifier.weight(1f))
                    BenefitTile(text = hero.benefits[1], modifier = Modifier.weight(1f))
                }
                BenefitTile(text = hero.benefits[2], modifier = Modifier.fillMaxWidth())
                hero.benefits.drop(3).forEach { b ->
                    BenefitTile(text = b, modifier = Modifier.fillMaxWidth())
                }
            } else {
                hero.benefits.forEach { b ->
                    BenefitTile(text = b, modifier = Modifier.fillMaxWidth())
                }
            }

            Spacer(Modifier.weight(1f))
            Text(
                text = "Valid for 30 days",
                color = AccentSub,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun BenefitTile(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BgCardAlt)
            .border(1.dp, Accent.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Accent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Stars,
                contentDescription = null,
                tint = Accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Shared small composables
// ═════════════════════════════════════════════════════════════════════════════

/** Primary action button — gold gradient, dark text. */
@Composable
private fun ShopBuyButton(
    text: String, modifier: Modifier = Modifier, enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.97f else 1f,
        animationSpec = tween(90),
        label = "shop_btn_scale"
    )
    Box(
        modifier = modifier
            .scale(scale)
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (enabled) Brush.horizontalGradient(
                    listOf(
                        Color(0xFFD4940A), Accent, Color(0xFFD4940A)
                    )
                )
                else Brush.horizontalGradient(listOf(BgCardAlt, BgCardAlt))
            )
            .clickable(
                enabled = enabled, interactionSource = interactionSource, indication = null
            ) {}, contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) Color(0xFF1A0A00) else Color.White.copy(alpha = 0.4f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
    }
}

/** Coloured pill label (for ribbons on cards / tabs). */
@Composable
private fun ShopRibbon(
    text: String, bgColor: Color, modifier: Modifier = Modifier
) {
    var visible by remember(text) { mutableStateOf(false) }
    LaunchedEffect(text) { visible = true }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.9f, animationSpec = tween(200), label = "ribbon_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f, animationSpec = tween(200), label = "ribbon_alpha"
    )
    Box(
        modifier = modifier
            .alpha(alpha)
            .clip(RoundedCornerShape(6.sdp))
            .paint(
                painterResource(id = R.drawable.img_tag_blue),
                contentScale = ContentScale.FillBounds
            )
            .padding(bottom = 2.sdp), contentAlignment = Alignment.Center
    ) {
        OutlinedShadowText(
            text = "Popular", shadowColor = Color(0xFF220F5E), fontSize = 7.ssp
        )
    }
}

/** Small coloured pill for tab badges (e.g. "HOT"). */
@Composable
private fun ShopBadgePill(text: String, bgColor: Color) {
    Text(
        text = text,
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Black,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    )
}

@Composable
private fun SmallTextPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Accent)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text,
            color = Color(0xFF1A0A00),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun SmallIconPill(icon: ImageVector, label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(AccentSub.copy(alpha = 0.18f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon, contentDescription = label, tint = AccentSub, modifier = Modifier.size(14.dp)
            )
            Text(
                label,
                color = AccentSub,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun GoldPassStatLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = AccentSub, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            color = Accent,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Loading / Error / Empty states
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun ShopLoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(color = Accent)
            Text("Loading shop...", color = AccentSub)
        }
    }
}

@Composable
private fun ShopErrorState(error: String, onRetry: (() -> Unit)?) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(20.dp)
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = RedErr,
                modifier = Modifier.size(36.dp)
            )
            Text(error, color = Color.White, textAlign = TextAlign.Center)
            if (onRetry != null) {
                ShopBuyButton(text = "Retry", modifier = Modifier.width(140.dp))
            }
        }
    }
}

@Composable
private fun ShopEmptyState(tabTitle: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp), contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(BgCard)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                tabTitle,
                color = Accent,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Offers will appear here shortly.",
                color = AccentSub,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Image resource helpers (unchanged)
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun rememberShopImageRes(imageKey: String): Int? {
    val context = LocalContext.current
    return remember(imageKey) {
        when (imageKey) {
            "chips_red", "chips_purple", "gold_pass" -> R.drawable.img_chips_shop

            "chips_stack_1" -> drawableIdByName(
                context, "coin_pile_01", "coin_pile_00", "chip_stack"
            ) ?: R.drawable.chip_stack

            "chips_stack_2" -> drawableIdByName(
                context, "coin_pile_02", "coin_pile_00", "chip_stack"
            ) ?: R.drawable.chip_stack

            "chips_stack_3" -> drawableIdByName(
                context, "coin_pile_03", "coin_pile_00", "chip_stack"
            ) ?: R.drawable.chip_stack

            "chips_stack_4" -> drawableIdByName(context, "coins", "coin_pile_00", "chip_stack")
                ?: R.drawable.chip_stack

            "gems_s" -> drawableIdByName(context, "gems_pile_01")
            "gems_m" -> drawableIdByName(context, "gems_pile_02")
            "gems_l" -> drawableIdByName(context, "gems_pile_04")
            "gems_pile_01" -> drawableIdByName(context, "gems_pile_01")
            "gems_pile_02" -> drawableIdByName(context, "gems_pile_02")
            "gems_pile_03" -> drawableIdByName(context, "gems_pile_03")
            "gems_pile_04" -> drawableIdByName(context, "gems_pile_04")
            "gems_frames", "gems_promo" -> drawableIdByName(context, "d_icon", "gems_pile_01")
            else -> null
        }
    }
}

private fun drawableIdByName(context: android.content.Context, vararg names: String): Int? {
    val res = context.resources
    val pkg = context.packageName
    for (name in names) {
        val id = res.getIdentifier(name, "drawable", pkg)
        if (id != 0) return id
    }
    return null
}

private fun ribbonColor(key: String): Color = when (key.lowercase()) {
    "red" -> RedErr
    "blue" -> Color(0xFF2D80FF)
    "magenta" -> Color(0xFFC029A7)
    "purple" -> Color(0xFF7240D2)
    else -> GreenOk
}

// ──────────────────────────────────────────────────────────────────────────────
// Previews
// ──────────────────────────────────────────────────────────────────────────────

@Preview(name = "Shop - Chips", showBackground = true, backgroundColor = 0xFF0A0B1E)
@Composable
fun ShopScreenPreview_Chips() {
    val catalog = ShopCatalogService.localFallbackCatalog()
    val state = ShopUiState(
        isLoading = false,
        isRefreshing = false,
        error = null,
        nonBlockingNotice = "Limited-time deals!",
        catalog = catalog,
        selectedTabIndex = 0,
        purchaseState = ShopPurchaseState.Idle
    )

    TeenpattiTheme(darkTheme = true, dynamicColor = false) {
        ShopScreen(state = state, onBack = {}, onRetry = {}, onSelectTab = {}, onBuyProduct = {})
    }
}
