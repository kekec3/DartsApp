package com.example.darts.ui.screens.score_entry

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darts.R
import com.example.darts.engine.Multiplier
import com.example.darts.ui.theme.BlackPrimary
import com.example.darts.ui.theme.LimePrimary
import com.example.darts.ui.theme.TextSecondary

// Controls shared by the board-buttons and cricket entry panels.

internal val TripleRed = Color(0xFFFF5336)

private val MultiplierBg = Color(0xFF141A15)

// ── Dart progress dots (fixed height so the layout does not shift) ──────────

@Composable
fun DartProgressDots(dartsEntered: Int) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .height(32.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        repeat(3) { idx ->
            val filled = idx < dartsEntered
            val scale by animateFloatAsState(
                targetValue   = if (filled) 1.15f else 1f,
                animationSpec = tween(150),
                label         = "dot_scale_$idx"
            )

            Box(
                modifier         = Modifier
                    .size(24.dp)
                    .scale(scale),
                contentAlignment = Alignment.Center
            ) {
                if (filled) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_dart),
                        contentDescription = "Dart thrown",
                        tint = LimePrimary,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF2E3830))
                    )
                }
            }
            if (idx < 2) Spacer(Modifier.width(16.dp))
        }
    }
}

// ── Multiplier selector ──────────────────────────────────────────────────────

@Composable
fun MultiplierSelector(
    selected: Multiplier,
    onSelect: (Multiplier) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape    = RoundedCornerShape(12.dp),
        color    = MultiplierBg
    ) {
        Row(
            modifier              = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Multiplier.SINGLE to "SINGLE",
                Multiplier.DOUBLE to "DOUBLE",
                Multiplier.TRIPLE to "TRIPLE"
            ).forEach { (mult, label) ->
                val isSelected = selected == mult
                val activeColor = if (mult == Multiplier.TRIPLE) TripleRed else LimePrimary
                val bgColor by animateColorAsState(
                    targetValue   = if (isSelected) activeColor else Color.Transparent,
                    animationSpec = tween(180),
                    label         = "mult_bg_$label"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .background(bgColor)
                        .clickable { onSelect(mult) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text          = label,
                        color         = if (isSelected) BlackPrimary else TextSecondary,
                        fontSize      = 12.sp,
                        fontWeight    = if (isSelected) FontWeight.Black else FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}

