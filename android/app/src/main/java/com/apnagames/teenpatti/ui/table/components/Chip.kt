package com.apnagames.teenpatti.ui.table.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.apnagames.teenpatti.R

@Composable
fun Chip(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.img_chip),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}
