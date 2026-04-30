package com.apnagames.teenpatti.ui.spinwheel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.SpinWheelApi
import com.apnagames.teenpatti.presentation.spinwheel.SpinPhase
import com.apnagames.teenpatti.presentation.spinwheel.SpinWheelUiState
import kotlin.math.cos
import kotlin.math.sin

// ── Design tokens ─────────────────────────────────────────────────────────────
private val BgTop  = Color(0xFF0A0520)
private val BgMid  = Color(0xFF160B40)
private val BgBot  = Color(0xFF0D0829)
private val Gold   = Color(0xFFFFC400)
private val Purple = Color(0xFF8B5CF6)
private val Pink   = Color(0xFFFF468D)

@Composable
fun SpinWheelScreen(
    state: SpinWheelUiState,
    onBack: () -> Unit,
    onFreeSpin: () -> Unit,
    onWatchAdForSpin: () -> Unit,
    onPurchaseAndSpin: () -> Unit,
    onAnimationDone: () -> Unit,
    onDismissResult: () -> Unit,
    onDismissSnack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(state.snackMessage) {
        state.snackMessage?.let {
            snackbarHost.showSnackbar(it)
            onDismissSnack()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgMid, BgBot)))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Top bar ───────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "🎡 Spin the Wheel",
                    color = Gold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            // ── Quota hint ────────────────────────────────────────────────────
            QuotaRow(state = state)

            Spacer(modifier = Modifier.height(12.dp))

            // ── Wheel area — now receives segments for label drawing ──────────
            WheelArea(
                phase              = state.phase,
                targetSegmentIndex = state.targetSegmentIndex,
                segments           = state.segments,
                onAnimationDone    = onAnimationDone
            )

            Spacer(modifier = Modifier.weight(1f))

            // ── Action buttons ────────────────────────────────────────────────
            val isSpinning = state.phase == SpinPhase.Spinning
            val isLoading  = state.isLoading

            SpinActionButton(
                state          = state,
                isSpinning     = isSpinning,
                isLoading      = isLoading,
                onFreeSpin     = onFreeSpin,
                onWatchAd      = onWatchAdForSpin,
                onPurchase     = onPurchaseAndSpin
            )

            if (isLoading) {
                CircularProgressIndicator(color = Gold, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // ── Prize result dialog ────────────────────────────────────────────────
        if (state.phase == SpinPhase.Result) {
            PrizeDialog(
                label      = state.wonLabel,
                prizeType  = state.wonPrizeType,
                chips      = state.wonChips,
                multiplier = state.wonMultiplier,
                onDismiss  = onDismissResult
            )
        }

        SnackbarHost(
            hostState = snackbarHost,
            modifier  = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        ) { data ->
            Snackbar(snackbarData = data, containerColor = Color(0xFF2A1971), contentColor = Color.White)
        }
    }
}

// ── Wheel with animation + radial labels ──────────────────────────────────────

@Composable
private fun WheelArea(
    phase: SpinPhase,
    targetSegmentIndex: Int,
    segments: List<SpinWheelApi.Segment>,
    onAnimationDone: () -> Unit
) {
    val rotation      = remember { Animatable(0f) }
    var extraRotations by remember { mutableIntStateOf(4) }

    LaunchedEffect(phase, targetSegmentIndex) {
        when {
            phase == SpinPhase.Spinning && targetSegmentIndex < 0 -> {
                // Server hasn't answered yet — free-spin 2 turns so wheel looks alive.
                rotation.animateTo(
                    targetValue   = rotation.value + 720f,
                    animationSpec = tween(durationMillis = 1200, easing = LinearEasing)
                )
            }
            phase == SpinPhase.Spinning && targetSegmentIndex >= 0 -> {
                // Server answered — decelerate to correct segment.
                // Segment 0 is at top (12 o'clock). Each segment = 22.5°.
                val segmentDeg  = targetSegmentIndex * 22.5f
                val current     = rotation.value
                val currentMod  = ((current % 360f) + 360f) % 360f
                val delta       = ((360f - currentMod) + (360f - segmentDeg)) % 360f
                extraRotations  = (4..6).random()
                val targetAngle = current + extraRotations * 360f + delta

                rotation.animateTo(
                    targetValue   = targetAngle,
                    animationSpec = tween(durationMillis = 4500, easing = FastOutSlowInEasing)
                )
                onAnimationDone()
            }
            phase == SpinPhase.Idle -> { /* keep last visual position */ }
            else -> {}
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier         = Modifier.size(300.dp)
    ) {
        // ── Rotating group: wheel image + labels ──────────────────────────────
        Box(
            modifier         = Modifier
                .size(300.dp)
                .graphicsLayer { rotationZ = rotation.value },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter            = painterResource(R.drawable.spin_wheel_big_square),
                contentDescription = "Spin Wheel",
                modifier           = Modifier.fillMaxSize()
            )
            // Radial prize labels drawn on top of the wheel image
            if (segments.isNotEmpty()) {
                SegmentLabels(segments = segments, modifier = Modifier.fillMaxSize())
            }
        }

        // ── Highlight overlay (shown after spin, not rotating with wheel) ─────
        if (phase == SpinPhase.Result && targetSegmentIndex >= 0) {
            Image(
                painter            = painterResource(R.drawable.spin_reward_highlighter),
                contentDescription = null,
                modifier           = Modifier
                    .size(300.dp)
                    .graphicsLayer { rotationZ = targetSegmentIndex * 22.5f }
                    .alpha(0.8f)
            )
        }

        // ── Fixed pointer at top (never rotates) ─────────────────────────────
        Image(
            painter            = painterResource(R.drawable.spin_wheel_arrow),
            contentDescription = "Pointer",
            modifier           = Modifier
                .size(44.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-4).dp)
        )

        // ── Centre button (decorative — spin is triggered by buttons below) ──
        Image(
            painter            = painterResource(R.drawable.spin_red_circle),
            contentDescription = null,
            modifier           = Modifier
                .size(64.dp)
                .clip(CircleShape)
        )
    }
}

// ── Radial segment labels drawn on Canvas ─────────────────────────────────────

@Composable
private fun SegmentLabels(
    segments: List<SpinWheelApi.Segment>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx         = size.width  / 2f
        val cy         = size.height / 2f
        val radius     = minOf(cx, cy)
        val segCount   = segments.size.coerceAtLeast(1)
        val segAngleDeg = 360f / segCount          // 22.5° per segment
        // Draw text at ~60 % of the radius from centre
        val textRadius = radius * 0.60f

        segments.forEach { seg ->
            // Mid-angle of this segment, clockwise from 12 o'clock.
            // Segment 0 centre = 0 * 22.5 + 11.25 = 11.25° from top
            val midFromTopDeg  = seg.segmentIndex * segAngleDeg + segAngleDeg / 2f
            // Convert to standard math angle (0 = right, counter-clockwise positive)
            // In Android Canvas: 0 = right, clockwise positive (y-down)
            // "from top clockwise" → subtract 90° for standard
            val midAngleDeg    = midFromTopDeg - 90f
            val midAngleRad    = Math.toRadians(midAngleDeg.toDouble())

            val tx = cx + (textRadius * cos(midAngleRad)).toFloat()
            val ty = cy + (textRadius * sin(midAngleRad)).toFloat()

            // Short label that fits in the narrow segment wedge
            val shortLabel = abbreviateChips(seg.chipsAmount)
            // Split "₹1.5L" into ["₹1.5", "Lakh"] or keep as 1-2 char lines
            val lines = splitLabelLines(shortLabel)

            drawContext.canvas.nativeCanvas.apply {
                save()
                // Rotate text so it reads radially (bottom toward centre, top outward).
                // Rotation = midFromTopDeg (clockwise from top), text's own +y points outward.
                rotate(midFromTopDeg + 90f, tx, ty)

                val textSizePx = size.width * 0.040f
                val paint = android.graphics.Paint().apply {
                    color       = android.graphics.Color.WHITE
                    textSize    = textSizePx
                    isFakeBoldText = true
                    textAlign   = android.graphics.Paint.Align.CENTER
                    isAntiAlias = true
                    setShadowLayer(3f, 0f, 1.5f, android.graphics.Color.argb(180, 0, 0, 0))
                }

                val lineH   = textSizePx * 1.25f
                val totalH  = lineH * lines.size
                val yStart  = ty - totalH / 2f + lineH * 0.8f   // baseline of first line

                lines.forEachIndexed { idx, line ->
                    drawText(line, tx, yStart + idx * lineH, paint)
                }
                restore()
            }
        }
    }
}

// ── Label helpers ─────────────────────────────────────────────────────────────

/** Short form: ₹50K, ₹1L, ₹10L, ₹1Cr */
private fun abbreviateChips(chips: Long): String = when {
    chips >= 10_000_000L -> "₹${chips / 10_000_000}Cr"
    chips >= 100_000L    -> {
        val lakhs = chips / 100_000
        val half  = (chips % 100_000) / 50_000   // 1 if there's a .5
        if (half == 1L) "₹${lakhs}.5L" else "₹${lakhs}L"
    }
    chips >= 1_000L      -> {
        val k    = chips / 1_000
        val half = (chips % 1_000) / 500
        if (half == 1L) "₹${k}.5K" else "₹${k}K"
    }
    else                 -> "₹$chips"
}

/** Split into ≤ 2 lines so the label fits in a 22.5° wedge. */
private fun splitLabelLines(label: String): List<String> {
    // e.g. "₹1.5L" stays as one line; "₹10L" stays as one line
    // For Crore add "Cr" on second line if it's long
    return if (label.length <= 5) listOf(label) else {
        val idx = label.indexOfFirst { it.isLetter() }
        if (idx > 0) listOf(label.substring(0, idx), label.substring(idx))
        else listOf(label)
    }
}

// ── Quota row — shows FREE chip + whichever secondary is configured ───────────

@Composable
private fun QuotaRow(state: SpinWheelUiState) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Always show FREE status
        QuotaChip(
            label     = "FREE SPIN",
            value     = if (state.freeSpinAvailable) "Ready" else "Used",
            available = state.freeSpinAvailable,
            modifier  = Modifier.weight(1f)
        )
        // Show secondary option chip based on server config
        when (state.secondarySpinType) {
            "ad" -> QuotaChip(
                label     = "AD SPINS",
                value     = "${state.adSpinsRemaining}/${state.maxAdSpinsPerDay}",
                available = state.adSpinsRemaining > 0,
                modifier  = Modifier.weight(1f)
            )
            "iap" -> QuotaChip(
                label     = "BUY A SPIN",
                value     = formatChips(state.purchaseCostChips),
                available = state.canPurchase,
                modifier  = Modifier.weight(1f)
            )
            // "none" — show nothing
        }
    }
}

// ── Single action button — one CTA at a time ──────────────────────────────────

@Composable
private fun SpinActionButton(
    state      : SpinWheelUiState,
    isSpinning : Boolean,
    isLoading  : Boolean,
    onFreeSpin : () -> Unit,
    onWatchAd  : () -> Unit,
    onPurchase : () -> Unit,
) {
    val busy = isSpinning || isLoading
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        when {
            // 1️⃣ Free spin is available — show gold FREE SPIN button
            state.freeSpinAvailable -> {
                Button(
                    onClick  = onFreeSpin,
                    enabled  = !busy,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = Gold),
                    shape    = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text       = "🎁  Spin Free",
                        color      = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize   = 17.sp
                    )
                }
            }

            // 2️⃣ Free spin used + server says show Ad option
            state.secondarySpinType == "ad" -> {
                OutlinedButton(
                    onClick  = onWatchAd,
                    enabled  = state.adSpinsRemaining > 0 && !busy,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    border   = BorderStroke(1.5.dp, Color(0xFF27C1FF)),
                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF27C1FF)),
                    shape    = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (state.adSpinsRemaining > 0)
                            "▶  Watch Ad to Spin  (${state.adSpinsRemaining} left)"
                        else
                            "No Ads Left Today",
                        fontWeight = FontWeight.Bold,
                        fontSize   = 16.sp
                    )
                }
            }

            // 3️⃣ Free spin used + server says show IAP option
            state.secondarySpinType == "iap" -> {
                OutlinedButton(
                    onClick  = onPurchase,
                    enabled  = state.canPurchase && !busy,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    border   = BorderStroke(1.5.dp, Color(0xFFFF69B4)),
                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF69B4)),
                    shape    = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text       = "💰  Buy a Spin",
                        fontWeight = FontWeight.Bold,
                        fontSize   = 16.sp
                    )
                }
            }

            // 4️⃣ No secondary option — come back tomorrow
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(Color(0xFF1A0D40), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text      = "🌙  Come back tomorrow",
                        color     = Color(0xFF7B6AB0),
                        fontSize  = 15.sp,
                        fontWeight= FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun QuotaChip(label: String, value: String, available: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(if (available) Color(0xFF1D0D50) else Color(0xFF120826), RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = Color(0xFF9B8EC4), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(value, color = if (available) Gold else Color(0xFF666666), fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

// ── Prize dialog ──────────────────────────────────────────────────────────────

@Composable
private fun PrizeDialog(
    label: String,
    prizeType: String,
    chips: Long,
    multiplier: Double,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF1A0D4E), Color(0xFF0D0829))), RoundedCornerShape(20.dp))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val emoji = when (prizeType) { "chips" -> "🎉"; "multiplier" -> "⚡"; "miss" -> "😅"; else -> "🎁" }
            Text(emoji, fontSize = 48.sp)
            Text(label, color = Gold, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            when (prizeType) {
                "chips"      -> Text("+${formatChips(chips)} Chips", color = Color(0xFF4ADE80), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                "multiplier" -> Text("Your next win pays ${multiplier}×!", color = Color(0xFF60A5FA), fontSize = 15.sp, textAlign = TextAlign.Center)
                "miss"       -> Text("Better luck next spin!", color = Color(0xFF9CA3AF), fontSize = 15.sp)
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick  = onDismiss,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = Gold),
                shape    = RoundedCornerShape(12.dp)
            ) {
                Text("Collect!", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

// ── Number formatter ──────────────────────────────────────────────────────────

private fun formatChips(n: Long): String = when {
    n >= 1_000_000L -> "${n / 1_000_000}M"
    n >= 1_000L     -> "${n / 1_000}K"
    else            -> n.toString()
}
