package com.apnagames.teenpatti.utils

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.apnagames.teenpatti.R
import java.text.DecimalFormat


val montserrat = FontFamily(
    Font(R.font.montserrat_thin, FontWeight.Thin),
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
    Font(R.font.montserrat_extrabold, FontWeight.ExtraBold)
)

private val chipFormatter = DecimalFormat("#.##")

fun Long.formatChips(): String {
    if (this < 1000) return toString()

    val (value, suffix) = when {
        this >= 1_000_000_000 -> this / 1_000_000_000.0 to "B"
        this >= 1_000_000 -> this / 1_000_000.0 to "M"
        else -> this / 1_000.0 to "K"
    }

    return "${chipFormatter.format(value)}$suffix"
}