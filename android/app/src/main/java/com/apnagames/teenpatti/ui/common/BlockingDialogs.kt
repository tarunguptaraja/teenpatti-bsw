package com.apnagames.teenpatti.ui.common

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Non-dismissable dialog shown when the installed app version is below
 * [minVersionCode]. The only action is "Update Now" which opens the Play Store.
 */
@Composable
fun ForceUpgradeDialog(
    message: String,
    storeUrl: String
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = { /* non-dismissable */ },
        properties = DialogProperties(
            dismissOnBackPress    = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape         = RoundedCornerShape(24.dp),
            color         = Color(0xFF0E142D),
            tonalElevation  = 0.dp,
            shadowElevation = 0.dp,
            modifier      = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment   = Alignment.CenterHorizontally,
                verticalArrangement   = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier          = Modifier
                        .size(88.dp)
                        .background(Color(0xFF1A3A6E), CircleShape),
                    contentAlignment  = Alignment.Center
                ) {
                    Icon(
                        imageVector      = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint             = Color(0xFF5B9CF6),
                        modifier         = Modifier.size(44.dp)
                    )
                }

                Text(
                    text       = "Update Required",
                    color      = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize   = 22.sp,
                    textAlign  = TextAlign.Center
                )

                Text(
                    text      = message.ifBlank {
                        "A new version is required to continue playing. Please update the app."
                    },
                    color     = Color.White.copy(alpha = 0.80f),
                    fontSize  = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick  = {
                        val url = storeUrl.ifBlank {
                            "https://play.google.com/store/apps/details?id=com.apnagames.teenpatti"
                        }
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    shape    = RoundedCornerShape(14.dp),
                    colors   = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2563EB)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text       = "Update Now",
                        fontWeight = FontWeight.Bold,
                        fontSize   = 16.sp
                    )
                }
            }
        }
    }
}

/**
 * Non-dismissable dialog shown when the signed-in user's account has been banned.
 * The user cannot proceed to the app; they can only see the reason.
 */
@Composable
fun AccountBannedDialog(
    reason: String
) {
    Dialog(
        onDismissRequest = { /* non-dismissable */ },
        properties = DialogProperties(
            dismissOnBackPress    = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape           = RoundedCornerShape(24.dp),
            color           = Color(0xFF0E142D),
            tonalElevation  = 0.dp,
            shadowElevation = 0.dp,
            modifier        = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier            = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier         = Modifier
                        .size(88.dp)
                        .background(Color(0xFF3D1A1A), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector        = Icons.Default.Block,
                        contentDescription = null,
                        tint               = Color(0xFFFF6B6B),
                        modifier           = Modifier.size(44.dp)
                    )
                }

                Text(
                    text       = "Account Suspended",
                    color      = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize   = 22.sp,
                    textAlign  = TextAlign.Center
                )

                Text(
                    text      = "Your account has been suspended and cannot access the game.",
                    color     = Color.White.copy(alpha = 0.80f),
                    fontSize  = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                if (reason.isNotBlank()) {
                    Surface(
                        shape  = RoundedCornerShape(10.dp),
                        color  = Color(0xFF1A1A2E),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text      = "Reason",
                                color     = Color(0xFFFF6B6B),
                                fontWeight = FontWeight.SemiBold,
                                fontSize  = 12.sp
                            )
                            Text(
                                text    = reason,
                                color   = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                Text(
                    text      = "If you believe this is a mistake, please contact support.",
                    color     = Color.White.copy(alpha = 0.55f),
                    fontSize  = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

/**
 * Non-dismissable dialog shown when the server rejected the login because the
 * device failed the Google Play Integrity check (rooted device, modified system image,
 * sideloaded APK, or emulator without basic integrity). The user cannot proceed.
 */
@Composable
fun DeviceIntegrityFailedDialog() {
    Dialog(
        onDismissRequest = { /* non-dismissable */ },
        properties = DialogProperties(
            dismissOnBackPress    = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape           = RoundedCornerShape(24.dp),
            color           = Color(0xFF0E142D),
            tonalElevation  = 0.dp,
            shadowElevation = 0.dp,
            modifier        = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier            = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier         = Modifier
                        .size(88.dp)
                        .background(Color(0xFF3D2E00), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector        = Icons.Default.Security,
                        contentDescription = null,
                        tint               = Color(0xFFFFC107),
                        modifier           = Modifier.size(44.dp)
                    )
                }

                Text(
                    text       = "Device Not Supported",
                    color      = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize   = 22.sp,
                    textAlign  = TextAlign.Center
                )

                Text(
                    text      = "This game requires a genuine, unmodified device. Rooted devices, emulators, and sideloaded APKs are not supported.",
                    color     = Color.White.copy(alpha = 0.80f),
                    fontSize  = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Text(
                    text      = "Please play on an unmodified device installed via the Google Play Store.",
                    color     = Color.White.copy(alpha = 0.55f),
                    fontSize  = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
