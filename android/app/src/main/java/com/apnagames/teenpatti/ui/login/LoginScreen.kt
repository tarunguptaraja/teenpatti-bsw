package com.apnagames.teenpatti.ui.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.BackendConfig
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.utils.montserrat
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LoginScreen(
    connectionStatus: String,
    isLoading: Boolean = false,
    loginError: String? = null,
    showNoInternetPopup: Boolean = false,
    referralCode: String = "",
    onReferralCodeChange: (String) -> Unit = {},
    onRetryLogin: () -> Unit = {},
    onLoginPlayGames: () -> Unit = {},
    onLoginFacebook: () -> Unit,
    onContinueGuest: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF090C22), Color(0xFF101B44), Color(0xFF060A1C))
                )
            )
    ) {
        val context = LocalContext.current
        val buildLabel = remember {
            runCatching {
                val pm = context.packageManager
                val pkg = pm.getPackageInfo(context.packageName, 0)
                val versionName = pkg.versionName ?: "0"

                @Suppress("DEPRECATION") val versionCode =
                    if (android.os.Build.VERSION.SDK_INT >= 28) pkg.longVersionCode else pkg.versionCode.toLong()
                "v$versionName ($versionCode)"
            }.getOrDefault("v1.0")
        }
        var showServerDialog by remember { mutableStateOf(false) }
        var serverUrlInput by remember { mutableStateOf(BackendConfig.httpUrl()) }

        // mascot background
        Box(
            modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.login_bg),
                contentDescription = "Background",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillHeight
            )/*Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xFF090C22), Color(0xFF090C22))
                        )
                    )
            )*/
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.sdp, vertical = 12.sdp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.img_logo_teenpatti),
                    contentDescription = "Apna Teen Patti logo",
                    modifier = Modifier
                        .width(150.sdp)
                        .aspectRatio(1.5f),
                    contentScale = ContentScale.Fit
                )
            }

            IncentiveBanner()

            Spacer(Modifier.weight(0.6f))

            LoginButtons(
                isLoading = isLoading,
                loginError = loginError,
                onLoginPlayGames = onLoginPlayGames,
                onLoginFacebook = onLoginFacebook,
                onContinueGuest = onContinueGuest,
                referralCode = referralCode,
                onReferralCodeChange = onReferralCodeChange
            )

            Spacer(Modifier.weight(0.4f))

            val legal = remember {
                buildAnnotatedString {
                    append("By signing in you accept our ")
                    pushStringAnnotation("terms", "terms")
                    withStyle(
                        SpanStyle(
                            textDecoration = TextDecoration.Underline, color = Color(0xFFFFE39A)
                        )
                    ) {
                        append("Terms and Conditions")
                    }
                    pop()
                    append(" and ")
                    pushStringAnnotation("privacy", "privacy")
                    withStyle(
                        SpanStyle(
                            textDecoration = TextDecoration.Underline, color = Color(0xFFFFE39A)
                        )
                    ) {
                        append("Privacy Policy")
                    }
                    pop()
                }
            }
            ClickableText(
                text = legal, modifier = Modifier.fillMaxWidth(), style = TextStyle(
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 8.ssp,
                    textAlign = TextAlign.Start,
                    lineHeight = 12.ssp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = montserrat,
                ), onClick = {})

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = connectionStatus,
                    color = Color.White.copy(alpha = 0.72f),
                    style = TextStyle(fontSize = 9.ssp),
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = montserrat,
                )
                Text(
                    text = buildLabel,
                    color = Color.White.copy(alpha = 0.68f),
                    style = TextStyle(fontSize = 9.ssp),
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = montserrat,
                    modifier = Modifier.combinedClickable(onClick = {}, onLongClick = {
                        serverUrlInput = BackendConfig.httpUrl()
                        showServerDialog = true
                    })
                )
            }
        }

        if (showNoInternetPopup) {
            NoInternetPopup(onRetryLogin = onRetryLogin)
        }

        if (showServerDialog) {
            AlertDialog(
                onDismissRequest = { showServerDialog = false },
                title = { Text("Server URL") },
                text = {
                    OutlinedTextField(
                        value = serverUrlInput,
                        onValueChange = { serverUrlInput = it },
                        label = { Text("Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        BackendConfig.updateHttpUrl(serverUrlInput)
                        showServerDialog = false
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { showServerDialog = false }) { Text("Cancel") }
                })
        }
    }
}

@Composable
private fun IncentiveBanner() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.img_chips),
            contentDescription = "chips",
            modifier = Modifier
                .size(28.dp)
                .aspectRatio(1.5f)
        )
        Text(
            text = "1,20,000 Chips Free!",
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontFamily = montserrat,
            style = TextStyle(fontSize = 12.ssp)
        )
    }
}

@Composable
private fun LoginButtons(
    isLoading: Boolean,
    loginError: String?,
    onLoginPlayGames: () -> Unit,
    onLoginFacebook: () -> Unit,
    onContinueGuest: () -> Unit,
    onReferralCodeChange: (String) -> Unit,
    referralCode: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.sdp)
    ) {
        // ── Play Games button ────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.sdp, vertical = 6.sdp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.sdp)
                    .clip(RoundedCornerShape(6.sdp))
                    .border(
                        width = 1.sdp, color = Color(0xFF9BFF3A), shape = RoundedCornerShape(6.sdp)
                    )
                    .background(Color(0xFF2ECD1D))
                    .then(if (!isLoading) Modifier.clickable { onLoginPlayGames() } else Modifier),
            ) {
                OutlinedShadowText(
                    text = "Sign in with Play Games",
                    shadowColor = Color(0xFF0F3D0F),
                    fontSize = 14.ssp
                )
                Text(
                    text = "New account (Synced across devices)",
                    color = Color(0xFF236901),
                    fontFamily = montserrat,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 8.ssp,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(
                            includeFontPadding = false
                        )
                    )
                )
            }
        }/*Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (isLoading) Color(0xFF1A3D1A) else Color(0xFF1B5E20),
                            if (isLoading) Color(0xFF0E2A0E) else Color(0xFF2E7D32)
                        )
                    )
                )
                .then(if (!isLoading) Modifier.clickable { onLoginPlayGames() } else Modifier),
            contentAlignment = Alignment.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        text = "Sign in with Play Games",
                        color = Color.White.copy(alpha = if (isLoading) 0.5f else 1f),
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(fontSize = 18.sp)
                    )
                    Text(
                        text = "New account · Synced across devices",
                        color = Color.White.copy(alpha = if (isLoading) 0.3f else 0.65f),
                        style = TextStyle(fontSize = 12.sp)
                    )
                }
            }
        }

        // ── Facebook button ──────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (isLoading) Color(0xFF2A4AAA) else Color(0xFF3E66FF),
                            if (isLoading) Color(0xFF163490) else Color(0xFF214ECF)
                        )
                    )
                )
                .then(if (!isLoading) Modifier.clickable { onLoginFacebook() } else Modifier),
            contentAlignment = Alignment.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Face,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "Login using Facebook",
                    color = Color.White.copy(alpha = if (isLoading) 0.5f else 1f),
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(fontSize = 18.sp)
                )
            }
        }*/

        Box(
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .height(30.sdp)
                .clip(RoundedCornerShape(6.sdp))
                .background(Color(0xFF1C245B))
                .border(1.sdp, Color(0xFF45B2FF), RoundedCornerShape(6.sdp))
                .then(if (!isLoading) Modifier.clickable { onContinueGuest() } else Modifier)
                .padding(horizontal = 12.sdp), contentAlignment = Alignment.Center) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Continue as Guest",
                        color = Color(0xFF5EB4FF),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.ssp,
                        fontFamily = montserrat,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .clip(RoundedCornerShape(20.sdp))
                .background(Color(0x4DFFFFFF))
                .padding(vertical = 6.sdp),
            contentAlignment = Alignment.Center
        ) {

            BasicTextField(
                value = referralCode,
                onValueChange = onReferralCodeChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black,
                    fontFamily = montserrat,
                    fontSize = 9.ssp,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center
                    ) {
                        // Hint
                        if (referralCode.isEmpty()) {
                            Text(
                                text = "Referral Code (Optional)",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.Black.copy(alpha = 0.8f),
                                    fontFamily = montserrat,
                                    fontSize = 9.ssp,
                                    textAlign = TextAlign.Center
                                )
                            )
                        }
                        // Actual text field
                        innerTextField()
                    }
                })
        }

        /*OutlinedTextField(
            value = referralCode,
            onValueChange = onReferralCodeChange,
            label = { Text("Referral Code (Optional)") },
            singleLine = true,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )*/

        AnimatedVisibility(
            visible = loginError != null, enter = fadeIn(), exit = fadeOut()
        ) {
            Text(
                text = loginError ?: "", color = Color(0xFFFF6B6B), style = TextStyle(
                    fontSize = 10.ssp,
                    textAlign = TextAlign.Center,
                    fontFamily = montserrat,
                    fontWeight = FontWeight.SemiBold
                ), modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun NoInternetPopup(
    onRetryLogin: () -> Unit
) {
    Dialog(
        onDismissRequest = {}, properties = DialogProperties(
            dismissOnBackPress = false, dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0E142D),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1D2957)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = Color(0xFFFFD369),
                        modifier = Modifier.size(46.dp)
                    )
                }
                Text(
                    text = "No Internet Connection",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(fontSize = 24.sp),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Check your network and retry login.",
                    color = Color.White.copy(alpha = 0.82f),
                    style = TextStyle(fontSize = 15.sp),
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRetryLogin,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "Retry Login",
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontSize = 17.sp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0D1117)
@Composable
fun LoginScreenPreview() {
    LoginScreen(
        connectionStatus = "Connected to Server",
        isLoading = false,
        loginError = null,
        showNoInternetPopup = false,
        onLoginFacebook = {},
        onContinueGuest = {})
}

//@Preview(showBackground = true, backgroundColor = 0xFF0D1117, name = "Login Loading")
//@Composable
//fun LoginScreenLoadingPreview() {
//    LoginScreen(
//        connectionStatus = "Connecting...",
//        isLoading = true,
//        loginError = null,
//        showNoInternetPopup = false,
//        onLoginFacebook = {},
//        onContinueGuest = {}
//    )
//}
//
//@Preview(showBackground = true, backgroundColor = 0xFF0D1117, name = "Login Error")
//@Composable
//fun LoginScreenErrorPreview() {
//    LoginScreen(
//        connectionStatus = "Connected",
//        isLoading = false,
//        loginError = "Authentication failed. Please try again.",
//        showNoInternetPopup = false,
//        onLoginFacebook = {},
//        onContinueGuest = {}
//    )
//}

