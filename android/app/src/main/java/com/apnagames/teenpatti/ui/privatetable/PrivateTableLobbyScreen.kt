package com.apnagames.teenpatti.ui.privatetable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apnagames.teenpatti.data.PrivateTableApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BOOT_OPTIONS = listOf(100L, 500L, 2000L, 5000L, 20000L, 100000L)

private fun Long.formatChips(): String = when {
    this >= 1_000_000L -> "%.1fM".format(this / 1_000_000.0).replace(".0M", "M")
    this >= 1_000L -> "%.1fK".format(this / 1_000.0).replace(".0K", "K")
    else -> this.toString()
}

/**
 * Lobby screen for creating or joining a private (invite-only) Teen Patti table.
 *
 * @param playerChips  Current chip balance of the local player (for affordability check).
 * @param onNavigateToTable  Called with (tableId, joinCode, isHost) when the player enters a table.
 * @param onBack  Called when the back button is tapped.
 */
@Composable
fun PrivateTableLobbyRoute(
    playerChips: Long = Long.MAX_VALUE,
    onNavigateToTable: (tableId: String, joinCode: String, isHost: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    // ── Create section state ──────────────────────────────────────────────────
    var selectedBoot by remember { mutableLongStateOf(BOOT_OPTIONS.first()) }
    var createLoading by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf<String?>(null) }

    // ── Join section state ────────────────────────────────────────────────────
    var joinCode by remember { mutableStateOf("") }
    var joinLoading by remember { mutableStateOf(false) }
    var joinError by remember { mutableStateOf<String?>(null) }

    Scaffold(containerColor = Color(0xFF0A1628)) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ── Header ────────────────────────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Private Table",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD700)
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

            // ── Section 1: Create ─────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Create a Private Table",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = "Boot Amount",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BOOT_OPTIONS.forEach { boot ->
                        val canAfford = playerChips >= boot * 100L
                        val isSelected = selectedBoot == boot
                        if (isSelected || canAfford) {
                            Button(
                                onClick = { if (canAfford) selectedBoot = boot },
                                enabled = canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) Color(0xFFFF277A) else Color(0xFF1B2F50),
                                    contentColor = if (isSelected) Color.White else Color.White.copy(alpha = 0.8f),
                                    disabledContainerColor = Color(0xFF1A1A2E),
                                    disabledContentColor = Color.White.copy(alpha = 0.3f)
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("₹${boot.formatChips()}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        } else {
                            OutlinedButton(
                                onClick = {},
                                enabled = false,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White.copy(alpha = 0.3f)
                                )
                            ) {
                                Text("₹${boot.formatChips()}", fontSize = 13.sp)
                            }
                        }
                    }
                }

                createError?.let { err ->
                    Text(text = err, color = Color(0xFFEF9A9A), fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        if (createLoading) return@Button
                        createLoading = true
                        createError = null
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    PrivateTableApi.createTable(selectedBoot)
                                }
                            }.onSuccess { result ->
                                createLoading = false
                                onNavigateToTable(result.tableId, result.joinCode, true)
                            }.onFailure { t ->
                                createLoading = false
                                createError = t.message ?: "Failed to create table"
                            }
                        }
                    },
                    enabled = !createLoading,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50),
                        contentColor = Color.White
                    )
                ) {
                    if (createLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Create Table", fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

            // ── Section 2: Join ───────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Join with Code",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )

                OutlinedTextField(
                    value = joinCode,
                    onValueChange = { input ->
                        joinCode = input.uppercase().take(6)
                    },
                    label = { Text("6-character code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                joinError?.let { err ->
                    Text(text = err, color = Color(0xFFEF9A9A), fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        if (joinLoading) return@Button
                        if (joinCode.length < 6) {
                            joinError = "Please enter a 6-character code"
                            return@Button
                        }
                        joinLoading = true
                        joinError = null
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    PrivateTableApi.joinByCode(joinCode)
                                }
                            }.onSuccess { result ->
                                joinLoading = false
                                onNavigateToTable(result.tableId, result.joinCode, false)
                            }.onFailure { t ->
                                joinLoading = false
                                joinError = t.message ?: "Failed to join table"
                            }
                        }
                    },
                    enabled = !joinLoading && joinCode.length == 6,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1565C0),
                        contentColor = Color.White
                    )
                ) {
                    if (joinLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Join", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
