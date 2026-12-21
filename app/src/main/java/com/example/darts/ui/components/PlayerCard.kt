package com.example.darts.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darts.ui.theme.BlackSurface
import com.example.darts.ui.theme.LimePrimary
import com.example.darts.viewModel.states.PlayerDisplayState

@Composable
private fun ArrowIndicator(
    color: Color,
    size: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(this@Canvas.size.width, this@Canvas.size.height / 2f)
            lineTo(0f, this@Canvas.size.height)
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
fun PlayerCardMinimal(
    player: PlayerDisplayState,
    modifier: Modifier = Modifier
) {
    val isCurrent = player.isCurrent

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(BlackSurface)
            .then(
                if (isCurrent) Modifier.border(
                    width = 2.dp,
                    color = LimePrimary,
                    shape = RoundedCornerShape(16.dp)
                ) else Modifier
            )
            .padding(vertical = 14.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {

            // Name + arrow turn indicator
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isCurrent) {
                    ArrowIndicator(
                        color    = LimePrimary,
                        size     = 9.dp,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
                Text(
                    text          = player.name.uppercase(),
                    color         = Color.White,
                    fontWeight    = FontWeight.ExtraBold,
                    fontSize      = 14.sp,
                    letterSpacing = 0.5.sp
                )
            }

            Text(
                text       = "${player.legsWon} LEG${if (player.legsWon != 1) "S" else ""}",
                color      = Color.White.copy(alpha = if (isCurrent) 0.80f else 0.45f),
                fontSize   = 11.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text       = player.primaryScore,
                color      = Color.White,
                fontSize   = 42.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 44.sp
            )

            player.stats.take(2).forEach { stat ->
                Text(
                    text      = "${stat.label}: ${stat.value}",
                    color     = Color.White.copy(alpha = if (isCurrent) 0.65f else 0.35f),
                    fontSize  = 10.sp,
                    textAlign = TextAlign.Center,
                    maxLines  = 1
                )
            }
        }
    }
}
