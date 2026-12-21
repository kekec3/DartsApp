package com.example.darts.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File

fun isImageAvatar(avatar: String): Boolean =
    avatar.startsWith("/") || avatar.startsWith("content://") || avatar.startsWith("file://")


@Composable
fun PlayerAvatar(
    avatar: String,
    fallbackName: String,
    modifier: Modifier = Modifier,
    size: Dp = 50.dp,
    fontSize: TextUnit = 22.sp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF2A2A2A)),
        contentAlignment = Alignment.Center
    ) {
        if (isImageAvatar(avatar)) {
            AsyncImage(
                model = if (avatar.startsWith("/")) File(avatar) else avatar,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = avatar.ifEmpty { fallbackName.take(1).uppercase() },
                fontSize = fontSize,
                color = Color.White
            )
        }
    }
}
