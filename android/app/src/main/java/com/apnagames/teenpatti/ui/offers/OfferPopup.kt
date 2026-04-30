package com.apnagames.teenpatti.ui.offers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.apnagames.teenpatti.data.OfferApi

// ── Palette (matches app-wide dark-purple theme) ──────────────────────────────
private val BgDeep    = Color(0xFF0A0B1E)
private val BgCard    = Color(0xFF13152E)
private val Accent    = Color(0xFFFFD700)
private val AccentSub = Color(0xFFBDB7E7)
private val RedErr    = Color(0xFFEF5350)

// ═════════════════════════════════════════════════════════════════════════════
// OfferQueueOverlay — fullscreen scrim + animated popup card
// ═════════════════════════════════════════════════════════════════════════════

/**
 * Full-screen overlay that shows the current offer from the queue.
 * Drop this directly inside the HomeHub's root [Box] — it stacks on top of everything.
 *
 * @param offer       The offer to display (pass [OfferQueueState.currentOffer]).
 * @param onCta       Called when the player taps the primary CTA button.
 *                    The parent should dismiss + navigate to Shop.
 * @param onDismiss   Called when the player taps "Maybe Later" or the close button.
 */
@Composable
fun OfferQueueOverlay(
    offer:     OfferApi.OfferItem,
    countdownRemainingMs: Long?,
    onCta:     () -> Unit,
    onDismiss: () -> Unit,
    modifier:  Modifier = Modifier
) {
    // Scrim
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication        = null,
                onClick           = onDismiss   // tap outside → dismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        // Popup card — stop touch propagation so tapping inside doesn't dismiss
        AnimatedVisibility(
            visible     = true,
            enter       = fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.88f),
            exit        = fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.88f)
        ) {
            OfferCard(
                offer = offer,
                countdownRemainingMs = countdownRemainingMs,
                onCta = onCta,
                onDismiss = onDismiss,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication        = null
                    ) { /* absorb — don't dismiss when tapping inside */ }
            )
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// OfferCard — the actual popup content
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun OfferCard(
    offer:     OfferApi.OfferItem,
    countdownRemainingMs: Long?,
    onCta:     () -> Unit,
    onDismiss: () -> Unit,
    modifier:  Modifier = Modifier
) {
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A1C3A), BgCard, Color(0xFF0D0F22))
                    )
                )
                .border(1.5.dp, Accent.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Image section ─────────────────────────────────────────────
            OfferImageSection(imageKey = offer.imageKey, badge = offer.badge)

            Spacer(Modifier.height(18.dp))

            // ── Title ─────────────────────────────────────────────────────
            Text(
                text       = offer.title,
                color      = Accent,
                style      = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign  = TextAlign.Center,
                modifier   = Modifier.padding(horizontal = 24.dp)
            )

            if (offer.subtitle.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text      = offer.subtitle,
                    color     = AccentSub,
                    style     = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier  = Modifier.padding(horizontal = 24.dp)
                )
            }

            countdownRemainingMs?.let { remainingMs ->
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Ends in ${formatOfferCountdown(remainingMs)}",
                    color = Accent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x20FFD700))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── CTA button ────────────────────────────────────────────────
            OfferCtaButton(
                label    = offer.ctaLabel,
                onClick  = onCta,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Spacer(Modifier.height(12.dp))

            // ── Dismiss link ──────────────────────────────────────────────
            Text(
                text      = offer.dismissLabel,
                color     = AccentSub.copy(alpha = 0.65f),
                style     = MaterialTheme.typography.bodySmall,
                modifier  = Modifier
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                textAlign = TextAlign.Center
            )
        }

        // ── Close ✕ button (top-right corner) ─────────────────────────────
        IconButton(
            onClick  = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Close",
                tint     = Color.White.copy(alpha = 0.80f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun formatOfferCountdown(remainingMs: Long): String {
    val totalSeconds = (remainingMs / 1000L).coerceAtLeast(0L)
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (days > 0) {
        "${days}d ${hours.toString().padStart(2, '0')}h ${minutes.toString().padStart(2, '0')}m"
    } else {
        "${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Image section — local drawable resolved from imageKey, fallback to icon
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun OfferImageSection(imageKey: String, badge: String?) {
    val imageRes = rememberOfferImageRes(imageKey)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2A1C5A), Color(0xFF1A1038))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageRes != null) {
            Image(
                painter            = painterResource(imageRes),
                contentDescription = null,
                contentScale       = ContentScale.Fit,
                modifier           = Modifier.size(130.dp)
            )
        } else {
            Icon(
                Icons.Default.LocalOffer,
                contentDescription = null,
                tint     = Accent,
                modifier = Modifier.size(72.dp)
            )
        }

        // Optional badge ribbon (top-left)
        badge?.takeIf { it.isNotBlank() }?.let {
            Text(
                text       = it,
                color      = Color.White,
                style      = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                modifier   = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(RedErr)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// CTA button (gold gradient, press animation)
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun OfferCtaButton(
    label:    String,
    onClick:  () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier = modifier
            .height(52.dp)
            .scale(if (isPressed) 0.97f else 1f)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFD4940A), Accent, Color(0xFFD4940A))
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication        = null,
                onClick           = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text       = label,
            color      = Color(0xFF1A0A00),
            style      = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            fontSize   = 17.sp
        )
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Image key resolver (same key space as shop images + offer-specific keys)
// ═════════════════════════════════════════════════════════════════════════════

@Composable
private fun rememberOfferImageRes(imageKey: String): Int? {
    val context = LocalContext.current
    return remember(imageKey) {
        if (imageKey.isBlank()) return@remember null
        // Try the exact drawable name first (handles any key the admin uses)
        val direct = context.resources.getIdentifier(imageKey, "drawable", context.packageName)
        if (direct != 0) return@remember direct
        // Common semantic aliases (same as shop)
        val alias = when (imageKey) {
            "chips_stack_1" -> "coin_pile_01"
            "chips_stack_2" -> "coin_pile_02"
            "chips_stack_3" -> "coin_pile_03"
            "chips_stack_4" -> "coins"
            "chips"         -> "chip_stack"
            "gold_pass"     -> "chip_stack"
            "gems_s"        -> "gems_pile_01"
            "gems_m"        -> "gems_pile_02"
            "gems_l"        -> "gems_pile_04"
            else            -> null
        } ?: return@remember null
        val aliased = context.resources.getIdentifier(alias, "drawable", context.packageName)
        if (aliased != 0) aliased else null
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Previews
// ═════════════════════════════════════════════════════════════════════════════

@Preview(showBackground = true, backgroundColor = 0xFF0A0B1E)
@Composable
private fun OfferPopupPreview() {
    val mockOffer = OfferApi.OfferItem(
        id = "flash_sale_001",
        imageKey = "coin_pile_03",
        title = "Flash Sale 🔥",
        subtitle = "Get 7 Cr chips at an incredible price — today only!",
        ctaLabel = "Buy Now",
        productId = "chips_7cr",
        dismissLabel = "Maybe Later",
        badge = "50% OFF",
        trigger = "on_home",
        priority = 1,
        startAt = null,
        endAt = null
    )

    OfferQueueOverlay(
        offer = mockOffer,
        countdownRemainingMs = 3600000L, // 1 hour
        onCta = {},
        onDismiss = {}
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0B1E)
@Composable
private fun OfferPopupNoBadgePreview() {
    val mockOffer = OfferApi.OfferItem(
        id = "gems_topup",
        imageKey = "gems_pile_04",
        title = "Gems Top-up 💎",
        subtitle = "Running low on gems? Get a refill and keep playing!",
        ctaLabel = "Get Gems",
        productId = "gems_pack_large",
        dismissLabel = "Close",
        badge = null,
        trigger = "on_out_of_gems",
        priority = 2,
        startAt = null,
        endAt = null
    )

    OfferQueueOverlay(
        offer = mockOffer,
        countdownRemainingMs = null,
        onCta = {},
        onDismiss = {}
    )
}
