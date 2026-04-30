package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apnagames.teenpatti.data.QuickMessageApi
import com.apnagames.teenpatti.data.ReactionApi
import com.apnagames.teenpatti.presentation.table.QuickMessageEventUi
import com.apnagames.teenpatti.presentation.table.ReactionEventUi
import com.apnagames.teenpatti.presentation.table.TableUiAction
import kotlinx.coroutines.delay

private val panelBg = Color(0xCC1A1F2E)
private val buttonBg = Color(0x33FFFFFF)
private val buttonBgPressed = Color(0x66FFFFFF)

/**
 * Bottom-anchored reaction toolbar: emoji row + 💬 quick-message toggle.
 *
 * Usage: place this inside a Box(fillMaxSize) at BottomCenter.
 */
@Composable
fun ReactionBar(
    reactionCatalog: List<ReactionApi.ReactionItem>,
    quickMsgCatalog: List<QuickMessageApi.QuickMessage>,
    onAction: (TableUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var showQuickMessages by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // ── Quick message panel (shown above bar) ─────────────────────────────
        AnimatedVisibility(
            visible = showQuickMessages,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = panelBg,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickMessageGrid(
                    catalog = quickMsgCatalog,
                    onMessageClicked = { msgId ->
                        onAction(TableUiAction.SendQuickMessage(msgId))
                        showQuickMessages = false
                    }
                )
            }
        }

        // ── Emoji row + chat button ───────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = panelBg,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                reactionCatalog.forEach { item ->
                    EmojiButton(
                        emoji = item.emoji,
                        contentDesc = item.displayName,
                        onClick = { onAction(TableUiAction.SendReaction(item.reactionId)) }
                    )
                }
                // Chat / quick-message toggle
                EmojiButton(
                    emoji = if (showQuickMessages) "✕" else "💬",
                    contentDesc = "Quick messages",
                    onClick = { showQuickMessages = !showQuickMessages }
                )
            }
        }
    }
}

@Composable
private fun EmojiButton(emoji: String, contentDesc: String, onClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (pressed) buttonBgPressed else buttonBg)
            .clickable {
                pressed = true
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = emoji, fontSize = 18.sp, textAlign = TextAlign.Center)
    }
    // Reset pressed state after short delay
    LaunchedEffect(pressed) {
        if (pressed) {
            delay(200)
            pressed = false
        }
    }
}

@Composable
private fun QuickMessageGrid(
    catalog: List<QuickMessageApi.QuickMessage>,
    onMessageClicked: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        catalog.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row.forEach { msg ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = buttonBg,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onMessageClicked(msg.messageId) }
                    ) {
                        Text(
                            text = msg.messageText,
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                // If row has odd count, fill with spacer
                if (row.size == 1) {
                    Box(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// ── Floating bubbles shown above player seats ─────────────────────────────────

/**
 * Shows a floating emoji bubble above a player's seat when they send a reaction.
 * Auto-dismisses after [displayDurationMs].
 */
@Composable
fun SeatReactionBubble(
    event: ReactionEventUi,
    displayDurationMs: Long = 2500L,
    modifier: Modifier = Modifier
) {
    var visible by remember(event.eventId) { mutableStateOf(true) }

    LaunchedEffect(event.eventId) {
        delay(displayDurationMs)
        visible = false
    }

    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(animationSpec = tween(200)) + fadeIn(animationSpec = tween(200)),
        exit = scaleOut(animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = panelBg,
            shadowElevation = 2.dp
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(text = event.emoji, fontSize = 20.sp)
                if (event.fromName.isNotBlank()) {
                    Text(
                        text = event.fromName,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Shows a floating quick-message bubble above a player's seat.
 * Auto-dismisses after [displayDurationMs].
 */
@Composable
fun SeatQuickMessageBubble(
    event: QuickMessageEventUi,
    displayDurationMs: Long = 3500L,
    modifier: Modifier = Modifier
) {
    var visible by remember(event.eventId) { mutableStateOf(true) }

    LaunchedEffect(event.eventId) {
        delay(displayDurationMs)
        visible = false
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { -it / 2 } + fadeIn(animationSpec = tween(200)),
        exit = slideOutVertically { -it / 2 } + fadeOut(animationSpec = tween(300)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = panelBg,
            shadowElevation = 2.dp
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .wrapContentSize()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "\"${event.messageText}\"",
                    color = Color.White,
                    fontSize = 11.sp,
                    maxLines = 2
                )
                if (event.fromName.isNotBlank()) {
                    Text(
                        text = "— ${event.fromName}",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
