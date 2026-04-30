package com.apnagames.teenpatti.ui.table

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.ui.theme.TeenPattiPalette
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.ui.sound.GameSoundManager
import com.apnagames.teenpatti.presentation.table.TableUiAction
import com.apnagames.teenpatti.presentation.table.TableUiState
import com.apnagames.teenpatti.ui.table.components.ActionBar
import com.apnagames.teenpatti.ui.table.components.ChaalControl
import com.apnagames.teenpatti.ui.table.components.TableScene

// Landscape/generic TableScreen - commented out; app uses PortraitTableScreen only.
/*
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TableScreen(
    state: TableUiState,
    onAction: (TableUiAction) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showReplayDialog by remember { mutableStateOf(false) }
    var seedInput by rememberSaveable { mutableStateOf("") }
    var actionToast by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val soundManager = remember { GameSoundManager(context) }

    LaunchedEffect(actionToast) {
        actionToast?.let { delay(1500); actionToast = null }
    }
    val wrappedOnAction: (TableUiAction) -> Unit = { action ->
        actionToast = when (action) {
            TableUiAction.CallClicked -> "Called!"
            TableUiAction.PackClicked -> "Packed!"
            TableUiAction.SeeClicked -> "Seen!"
            TableUiAction.ShowClicked -> "Show!"
            is TableUiAction.RaiseClicked -> "Chaal!"
            else -> null
        }
        onAction(action)
    }
    DisposableEffect(Unit) {
        onDispose { soundManager.release() }
    }

    val minRaise = 100L
    val maxRaise = state.myChips.coerceAtLeast(minRaise)
    var raiseAmount by remember { mutableStateOf(minRaise) }

    LaunchedEffect(state.myChips, maxRaise) {
        raiseAmount = raiseAmount.coerceIn(minRaise, maxRaise)
    }

    if (showReplayDialog) {
        AlertDialog(
            onDismissRequest = { showReplayDialog = false },
            title = { Text("Replay deal by seed") },
            text = {
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    Text("Paste a seed value to reproduce a deal.")
                    OutlinedTextField(
                        value = seedInput,
                        onValueChange = { seedInput = it },
                        singleLine = true,
                        label = { Text("Seed") }
                    )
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
                    }
                ) { Text("Replay") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showReplayDialog = false }) { Text("Cancel") }
            }
        )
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
            }
        )
    }

    Scaffold(
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.7f),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.1f)
                ) {
                    TableScene(
                        state = state,
                        onAction = wrappedOnAction,
                        modifier = Modifier.fillMaxSize(),
                        soundManager = soundManager
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onAction(TableUiAction.ExitClicked) }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }

                    Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = { onAction(TableUiAction.NewRoundClicked) }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "New round")
                        }

                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More")
                            }

                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Replay seed") },
                                    onClick = {
                                        showMenu = false
                                        showReplayDialog = true
                                        seedInput = state.actionLog.firstOrNull { it.contains("seed=") }
                                            ?.substringAfter("seed=")
                                            ?.takeWhile { it.isDigit() || it == '-' }
                                            ?: ""
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.3f)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                LiveActionLog(
                    lastActionText = state.lastActionText,
                    actionLog = state.actionLog,
                    moveTimeRemaining = state.moveTimeRemaining
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                ChaalControl(
                    amount = raiseAmount,
                    minRaise = minRaise,
                    maxRaise = maxRaise,
                    enabled = state.canCall || state.canRaise,
                    onDecrement = { raiseAmount = (raiseAmount - 100).coerceAtLeast(minRaise) },
                    onIncrement = { raiseAmount = (raiseAmount + 100).coerceAtMost(maxRaise) },
                    onConfirm = {
                        if (state.canCall || state.canRaise) {
                            val amt = raiseAmount.coerceIn(state.minRaiseAmount, state.maxRaiseAmount)
                            when {
                                amt == state.callAmount -> wrappedOnAction(TableUiAction.CallClicked)
                                amt in state.minRaiseAmount..state.maxRaiseAmount -> wrappedOnAction(TableUiAction.RaiseClicked(amt))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(0.25f)
                )
                ActionBar(
                    state = state,
                    onAction = wrappedOnAction,
                    onRaise = { raiseAmount = raiseAmount.coerceIn(minRaise, maxRaise) },
                    modifier = Modifier.weight(1f)
                )
                }
            }
        }
            if (actionToast != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = TeenPattiPalette.goldLight.copy(alpha = 0.95f),
                        tonalElevation = 8.dp
                    ) {
                        Text(
                            text = actionToast!!,
                            style = MaterialTheme.typography.titleMedium,
                            color = TeenPattiPalette.maroon,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveActionLog(
    lastActionText: String?,
    actionLog: List<String>,
    moveTimeRemaining: Int?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(TeenPattiPalette.maroon.copy(alpha = 0.12f), MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(max = 44.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            lastActionText?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TeenPattiPalette.maroon
                )
            }
            actionLog.drop(1).take(3).forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = TeenPattiPalette.maroon.copy(alpha = 0.8f)
                )
            }
            if (lastActionText == null && actionLog.isEmpty()) {
                Text(
                    text = "—",
                    style = MaterialTheme.typography.bodySmall,
                    color = TeenPattiPalette.maroon.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 960, heightDp = 540)
@Composable
private fun TableScreenPreview() {
    TableScreen(
        state = TableUiState(
            title = "Teen Patti Table",
            phaseText = "BETTING",
            pot = 1200,
            myChips = 9800,
            activePlayerName = "You",
            actionLog = listOf("Welcome to Teen Patti"),
            players = emptyList()
        ),
        onAction = {}
    )
}
*/
