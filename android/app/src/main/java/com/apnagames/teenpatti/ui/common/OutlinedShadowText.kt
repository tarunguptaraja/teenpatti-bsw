package com.apnagames.teenpatti.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.apnagames.teenpatti.utils.montserrat
import network.chaintech.sdpcomposemultiplatform.ssp

@Composable
fun OutlinedShadowText(
    text: String,
    shadowColor: Color = Color(0xFF1A2E6E),
    fontSize: TextUnit = 10.ssp,
    textColor: Color = Color.White,
    useStroke: Boolean = true,
    maxLines: Int = 1,
    gradientList: List<Color> = listOf(Color.White, Color.White),
    boxModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = boxModifier.width(IntrinsicSize.Max), contentAlignment = Alignment.Center
    ) {

        val baseStyle = TextStyle(
            fontFamily = montserrat,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            lineHeight = fontSize * 1.25
        )

        // Stroke text
        Text(
            text = text, modifier = modifier, style = baseStyle.copy(
                drawStyle = if (useStroke) {
                    Stroke(width = 4f, join = StrokeJoin.Round)
                } else Fill, color = shadowColor, shadow = Shadow(
                    color = shadowColor, offset = Offset(0f, 3f), blurRadius = 0f
                ), platformStyle = PlatformTextStyle(
                    includeFontPadding = false
                )
            ), maxLines = maxLines, overflow = TextOverflow.Ellipsis
        )

        // Fill text
        Text(
            text = text, modifier = modifier, style = baseStyle.copy(
                brush = Brush.verticalGradient(gradientList),
                drawStyle = Fill,
                platformStyle = PlatformTextStyle(
                    includeFontPadding = false
                )
            ), maxLines = maxLines, overflow = TextOverflow.Ellipsis
        )
    }
}