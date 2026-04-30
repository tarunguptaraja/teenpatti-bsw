package com.apnagames.teenpatti.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import com.apnagames.teenpatti.presentation.profile.ProfileUiAction
import com.apnagames.teenpatti.presentation.profile.ProfileUiState
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.utils.montserrat
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

@Composable
fun SettingsPopup(
    state: ProfileUiState, onAction: (ProfileUiAction) -> Unit, onDismiss: () -> Unit
) {

    BackHandler {
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onDismiss)
            .zIndex(10f), contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.sdp)
                .padding(horizontal = 24.sdp)
                .clickable(enabled = false) { /* Consume outside clicks */ },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Title pill
                Box(
                    modifier = Modifier
                        .zIndex(1f)
                        .offset(y = 14.sdp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.sdp))
                            .background(Color(0xFF3253FF))
                            .border(2.sdp, Color(0xFFF9EA6E), RoundedCornerShape(10.sdp))
                            .padding(horizontal = 28.sdp, vertical = 6.sdp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedShadowText(
                            text = "SETTINGS", shadowColor = Color(0xFF220F5E), fontSize = 18.ssp
                        )
                    }
                }

                // Main card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.sdp))
                        .background(Color(0xFF0D1D82)) // Deep blue card
                        .border(
                            width = 2.sdp,
                            color = Color(0xFFF9EA6E),
                            shape = RoundedCornerShape(12.sdp)
                        )
                        .padding(start = 24.sdp, end = 24.sdp, top = 40.sdp, bottom = 32.sdp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(24.sdp)
                    ) {
                        // Sound Effects
                        SettingsToggleRow(
                            label = "Sound Effects",
                            checked = state.soundEnabled,
                            onToggle = { onAction(ProfileUiAction.SetSound(it)) })

                        // Haptic Feedback
                        SettingsToggleRow(
                            label = "Haptic Feedback",
                            checked = state.hapticEnabled,
                            onToggle = { onAction(ProfileUiAction.SetHaptic(it)) })

                        // Notifications
                        SettingsToggleRow(
                            label = "Notifications",
                            checked = state.notificationsEnabled,
                            onToggle = { onAction(ProfileUiAction.SetNotifications(it)) })

                        // Language
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Language", style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold, fontFamily = montserrat
                                ), color = Color.White
                            )
                            LanguageDropdown(
                                selectedLanguage = state.language,
                                onLanguageSelected = { onAction(ProfileUiAction.SetLanguage(it)) })
                        }
                    }
                }
            }

            /*// Close button inside the Box bounds but aligned TopEnd on the card
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.sdp, y = 6.sdp)
                    .zIndex(2f)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.sdp)
                        .clip(CircleShape)
                        .background(Color(0xFF0D1D82))
                        .border(1.sdp, Color.White, CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(16.sdp)
                    )
                }
            }*/
        }
    }
}

@Composable
fun SettingsToggleRow(
    label: String, checked: Boolean, onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label, style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold, fontFamily = montserrat
            ), color = Color.White
        )
        CustomToggle(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
fun CustomToggle(
    checked: Boolean, onCheckedChange: (Boolean) -> Unit
) {
    val trackColor = if (checked) Color(0xFF4CAF50) else Color(0xFF070D3D)
    val thumbColor = Color.White
    Box(
        modifier = Modifier
            .width(42.sdp)
            .height(24.sdp)
            .clip(RoundedCornerShape(12.sdp))
            .background(trackColor)
            .clickable { onCheckedChange(!checked) }
            .padding(2.sdp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(
            modifier = Modifier
                .size(20.sdp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
fun LanguageDropdown(
    selectedLanguage: String, onLanguageSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val languages = listOf(
        "en" to "English", "hi" to "हिन्दी", "gu" to "ગુજ.", "es" to "Español", "ur" to "اردو"
    )
    val selectedLabel = languages.find { it.first == selectedLanguage }?.second ?: "English"

    Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.sdp))
                .background(Color(0xFF070D3D))
                .clickable { expanded = true }
                .padding(horizontal = 12.sdp, vertical = 6.sdp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(selectedLabel, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.width(8.sdp))
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color.White)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color(0xFF0D1D82)) // Adjust popup background
        ) {
            languages.forEach { (code, label) ->
                DropdownMenuItem(text = {
                    Text(
                        label,
                        color = Color.White,
                        fontFamily = montserrat,
                        fontWeight = FontWeight.SemiBold
                    )
                }, onClick = {
                    onLanguageSelected(code)
                    expanded = false
                })
            }
        }
    }
}
