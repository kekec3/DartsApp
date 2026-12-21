package com.example.darts.ui.screens.score_entry

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darts.engine.DartThrow
import com.example.darts.engine.Multiplier
import com.example.darts.ui.theme.LimePrimary
import com.example.darts.ui.theme.TextSecondary

// ── Local palette ─────────────────────────────────────────────────────────────
private val BtnSurface   = Color(0xFF1E2420)
private val BtnText      = Color(0xFFEEF2EE)
private val MissColor    = BtnSurface
private val BullColor    = TripleRed
private val OuterColor   = LimePrimary
private val UndoBg       = Color(0xFF18201B)

// ─────────────────────────────────────────────────────────────────────────────
// Board Buttons Entry
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun BoardButtonsEntry(
    dartsEntered: Int,
    onDartAdded: (DartThrow) -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var multiplier by remember { mutableStateOf(Multiplier.SINGLE) }

    fun addAndReset(dart: DartThrow) {
        onDartAdded(dart)
        multiplier = Multiplier.SINGLE
    }

    Column(
        modifier            = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DartProgressDots(dartsEntered = dartsEntered)

        MultiplierSelector(
            selected = multiplier,
            onSelect = { multiplier = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        )

        // Number grid 1–20 (Weighted rows fill remaining vertical height)
        (1..20).chunked(5).forEach { row ->
            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { num ->
                    NumberButton(
                        number     = num,
                        multiplier = multiplier,
                        onClick    = { addAndReset(DartThrow(num, multiplier)) },
                        modifier   = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        // Special + Undo row
        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SpecialDartButton(
                label    = "25",
                sublabel = "OUTER",
                color    = OuterColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick  = { addAndReset(DartThrow(DartThrow.BULL, Multiplier.SINGLE)) }
            )
            SpecialDartButton(
                label    = "50",
                sublabel = "BULL",
                color    = BullColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick  = { addAndReset(DartThrow(DartThrow.BULL, Multiplier.DOUBLE)) }
            )
            SpecialDartButton(
                label    = "0",
                sublabel = "MISS",
                color    = MissColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick  = { addAndReset(DartThrow.MISS) }
            )
            UndoButton(
                onClick  = onUndo,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Number button
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun NumberButton(
    number: Int,
    multiplier: Multiplier,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isModified  = multiplier != Multiplier.SINGLE
    val computedVal = number * multiplier.mul
    val accentColor = if (multiplier == Multiplier.TRIPLE) Color(0xFFFF5336) else LimePrimary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isModified) accentColor.copy(alpha = 0.15f) else BtnSurface)
            .then(
                if (isModified) Modifier.border(
                    width = 1.5.dp,
                    color = accentColor,
                    shape = RoundedCornerShape(10.dp)
                ) else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (!isModified) {
            Text(
                text       = number.toString(),
                color      = BtnText,
                fontSize   = 20.sp,
                fontWeight = FontWeight.Black
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text       = number.toString(),
                    color      = accentColor,
                    fontSize   = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text       = "=$computedVal",
                    color      = accentColor.copy(alpha = 0.9f),
                    fontSize   = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Special dart button (25 / BULL / MISS)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SpecialDartButton(
    label: String,
    sublabel: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isNeutral = color == BtnSurface || color == Color.Transparent
    val bg = if (isNeutral) BtnSurface else color.copy(alpha = 0.14f)
    val textColor = if (isNeutral) BtnText else color
    val subLabelColor = if (isNeutral) TextSecondary else color.copy(alpha = 0.75f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .then(
                if (!isNeutral) Modifier.border(
                    width = 1.dp,
                    color = color.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp)
                ) else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text       = label,
                color      = textColor,
                fontSize   = 18.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text          = sublabel,
                color         = subLabelColor,
                fontSize      = 9.sp,
                fontWeight    = FontWeight.Bold,
                letterSpacing = 0.3.sp
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Undo button
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun UndoButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(UndoBg)
            .border(1.dp, Color(0xFF2A3530), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector        = Icons.AutoMirrored.Filled.Undo,
                contentDescription = "Undo",
                tint               = TextSecondary,
                modifier           = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text       = "UNDO",
                color      = TextSecondary,
                fontSize   = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
