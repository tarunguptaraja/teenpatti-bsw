package com.apnagames.teenpatti.ui.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.utils.montserrat
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

@Composable
fun SplashScreen() {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        this
        Image(
            painter = painterResource(R.drawable.login_bg),
            contentDescription = "Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillHeight
        )
        // Mascot layer matches login screen positioning so both screens feel consistent.
//        Box(
//            modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
//        ) {
//            MascotSection()
//        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.sdp, vertical = 12.sdp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.img_logo_teenpatti),
                    contentDescription = "Apna Teen Patti logo",
                    modifier = Modifier
                        .width(150.sdp)
                        .aspectRatio(1.5f),
                    contentScale = ContentScale.Fit
                )
            }
            Spacer(
                modifier = Modifier.weight(0.8f)
            )

            Column(
                modifier = Modifier.weight(0.4f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
//                LogoWithGlow(modifier = Modifier.weight(0.16f))

                // Disclaimer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.sdp)
                ) {
                    Text(
                        text = "Game is intended solely for entertainment. It does not offer real money rewards and does not provide cash withdrawal.",
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        lineHeight = 11.ssp,
                        fontFamily = montserrat,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontSize = 10.ssp, fontWeight = FontWeight.Normal)
                    )
                }

                SplashLoadingStatus(modifier = Modifier.weight(0.25f))

                // Bottom legal text
                val legal = remember {
                    buildAnnotatedString {
                        append("By signing in you accept our ")
                        pushStringAnnotation("terms", "terms")
                        withStyle(
                            SpanStyle(
                                textDecoration = TextDecoration.Underline, color = Color(0xFFFFE3A0)
                            )
                        ) {
                            append("Terms and Conditions")
                        }
                        pop()
                        append(" and ")
                        pushStringAnnotation("privacy", "privacy")
                        withStyle(
                            SpanStyle(
                                textDecoration = TextDecoration.Underline, color = Color(0xFFFFE3A0)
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
                        textAlign = TextAlign.Center,
                        lineHeight = 11.ssp,
                        fontFamily = montserrat,
                    ), onClick = {})

                Spacer(modifier = Modifier.height(2.sdp))
            }
        }
    }
}

@Composable
private fun LogoWithGlow(modifier: Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Image(
            painter = painterResource(R.drawable.img_logo_teenpatti),
            contentDescription = "Apna Teen Patti logo",
            modifier = Modifier.aspectRatio(1.5f),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun MascotSection() {
    val mascotPainter = painterResource(R.drawable.mascot)

    Box(
        modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .offset(x = 22.dp, y = 24.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = mascotPainter,
                contentDescription = "Dealer mascot",
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.Fit
            )

            SplashLoadingStatus(modifier = Modifier)
        }

    }
}

@Composable
private fun SplashLoadingStatus(modifier: Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        CardShuffleLoader()
        Spacer(modifier = Modifier.height(8.sdp))
        Text(
            text = "Shuffling Cards...", color = Color(0xFFFFE7A3), style = TextStyle(
                fontSize = 12.ssp, fontWeight = FontWeight.Medium, fontFamily = montserrat
            )
        )
    }
}

@Composable
private fun CardShuffleLoader() {
    val transition = rememberInfiniteTransition(label = "shuffle")
    val phase = transition.animateFloat(
        initialValue = 0f, targetValue = 1f, animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing), repeatMode = RepeatMode.Restart
        ), label = "phase"
    ).value

    Box(
        modifier = Modifier
            .width(86.sdp)
            .height(52.sdp), contentAlignment = Alignment.Center
    ) {
        repeat(3) { index ->
            val p = ((phase + index * 0.18f) % 1f)
            val x = when (index) {
                0 -> lerpFloat(-12f, 12f, p)
                1 -> lerpFloat(0f, -8f, p)
                else -> lerpFloat(12f, -12f, p)
            }
            val rot = when (index) {
                0 -> lerpFloat(-10f, 10f, p)
                1 -> lerpFloat(6f, -6f, p)
                else -> lerpFloat(10f, -10f, p)
            }
            val scale = if (index == 1) lerpFloat(0.96f, 1.04f, p) else lerpFloat(0.9f, 1f, p)
            val cardAlpha = if (index == 1) 1f else 0.85f
            Image(
                painter = painterResource(R.drawable.img_card_back),
                contentDescription = null,
                modifier = Modifier
                    .size(width = 28.sdp, height = 40.sdp)
                    .graphicsLayer {
                        translationX = x
                        rotationZ = rot
                        scaleX = scale
                        scaleY = scale
                        this.alpha = cardAlpha
                    },
                contentScale = ContentScale.Fit
            )
        }
    }
}

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float {
    val eased = FastOutSlowInEasing.transform(fraction.coerceIn(0f, 1f))
    return start + (end - start) * eased
}

@Preview(showBackground = true, backgroundColor = 0xFF0D1117)
@Composable
fun SplashScreenPreview() {
    SplashScreen()
}

