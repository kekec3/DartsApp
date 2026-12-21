package com.example.darts.ui.screens.score_entry

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darts.ui.theme.BlackSecondary
import com.example.darts.ui.theme.LimePrimary
import com.example.darts.ui.theme.TextSecondary

@Composable
fun EntryMethodBar(
    methods: List<EntryMethod>,
    selectedMethod: EntryMethod,
    onSelect: (EntryMethod) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color    = BlackSecondary,
        modifier = modifier
    ) {
        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            methods.forEach { method ->
                val isSelected = method == selectedMethod
                val bgColor by animateColorAsState(
                    targetValue   = if (isSelected) LimePrimary.copy(alpha = 0.15f) else Color.Transparent,
                    animationSpec = tween(200),
                    label         = "method_bg_${method.label}"
                )
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(bgColor)
                        .clickable { onSelect(method) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector        = methodIcon(method),
                        contentDescription = method.label,
                        tint               = if (isSelected) LimePrimary else TextSecondary,
                        modifier           = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text       = method.label,
                        color      = if (isSelected) LimePrimary else TextSecondary,
                        fontSize   = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
