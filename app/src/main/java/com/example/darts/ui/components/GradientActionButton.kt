package com.example.darts.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darts.R
import com.example.darts.ui.theme.BlackPrimary

private val ButtonGreen = Color(0xFF8CDB00)
private val ButtonGreenDark = Color(0xFF5CA300)

@Composable
fun GradientActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 60.dp,
    fontSize: TextUnit = 18.sp,
    startColor: Color = ButtonGreen,
    loading: Boolean = false,
    showWatermark: Boolean = true,
) {
    val gradient = if (loading) {
        Brush.horizontalGradient(listOf(Color.Gray, Color.DarkGray))
    } else {
        Brush.horizontalGradient(listOf(startColor, ButtonGreenDark))
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(gradient)
            .clickable(enabled = !loading, onClick = onClick)
    ) {
        if (showWatermark) {
            Icon(
                painter = painterResource(id = R.drawable.ic_dart),
                contentDescription = null,
                tint = Color.Black.copy(alpha = 0.14f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 14.dp, y = 2.dp)
                    .size(110.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 8.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(BlackPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = startColor,
                        strokeWidth = 3.dp
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = startColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = text,
                color = BlackPrimary,
                fontSize = fontSize,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
        }
    }
}
