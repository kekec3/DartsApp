package com.example.darts.ui.screens.score_entry

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darts.engine.DartThrow
import com.example.darts.engine.Multiplier
import com.example.darts.ui.theme.LimePrimary
import com.example.darts.ui.theme.TextSecondary
import com.example.darts.engine.CricketNumber
import com.example.darts.engine.PlayerStateCricket
import com.example.darts.ui.theme.BlackSurface
import com.example.darts.viewModel.states.CricketUiState

private val BtnSurface  = Color(0xFF252B26)
private val BtnText     = Color(0xFFEEF2EE)
private val StrikeColor = Color(0xFF888888)

/** Boards with more numbers than this (Tactics) use the compact layout. */
private const val COMPACT_ROW_THRESHOLD = 8

@Composable
fun CricketEntry(
    cricketState: CricketUiState,
    dartsEntered: Int,
    onDartAdded: (DartThrow) -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var multiplier by remember { mutableStateOf(Multiplier.SINGLE) }

    // Board as it will look once the darts of the visit in progress are committed.
    val previewPlayerStates = remember(cricketState) { cricketState.withPendingMarks() }

    // Rows top to bottom: highest number first, bull last (Cricket 20–15, Tactics 20–10).
    val boardNumbers = cricketState.playerStates.firstOrNull()?.numbers?.keys.orEmpty()
    val rowOrder = remember(boardNumbers) {
        boardNumbers.filter { it != DartThrow.BULL }.sortedDescending() +
            boardNumbers.filter { it == DartThrow.BULL }
    }

    fun addAndReset(dart: DartThrow) {
        onDartAdded(dart)
        multiplier = Multiplier.SINGLE
    }

    // Tactics has 12 rows: free up height by dropping the progress dots (the dart slots bar
    // already shows them) and putting MISS / UNDO next to the multiplier selector.
    val compact = rowOrder.size > COMPACT_ROW_THRESHOLD

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
    ) {
        if (!compact) DartProgressDots(dartsEntered = dartsEntered)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MultiplierSelector(
                selected = multiplier,
                onSelect = { multiplier = it },
                modifier = Modifier
                    .weight(3f)
                    .fillMaxHeight()
            )
            if (compact) {
                MissButton(onClick = { addAndReset(DartThrow.MISS) }, modifier = Modifier.weight(0.8f).fillMaxHeight())
                UndoButton(onClick = onUndo, modifier = Modifier.weight(0.8f).fillMaxHeight())
            }
        }

        rowOrder.forEach { num ->
            CricketRow(
                number = num,
                multiplier = multiplier,
                players = previewPlayerStates,
                currentPlayerIndex = cricketState.currentPlayerIndex,
                compact = compact,
                onNumberClick = { n, m ->
                    // There is no triple bull; the most a bull dart can be is a double.
                    val safeMultiplier = if (n == DartThrow.BULL && m == Multiplier.TRIPLE) Multiplier.DOUBLE else m
                    addAndReset(DartThrow(n, safeMultiplier))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }

        if (!compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MissButton(onClick = { addAndReset(DartThrow.MISS) }, modifier = Modifier.weight(1.5f).fillMaxHeight())
                UndoButton(onClick = onUndo, modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun MissButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BtnSurface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "0",
                color = BtnText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 16.sp
            )
            Text(
                text = "MISS",
                color = TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 9.sp
            )
        }
    }
}

@Composable
private fun UndoButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BtnSurface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Undo,
            contentDescription = "Undo",
            tint = BtnText,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun CricketRow(
    number: Int,
    multiplier: Multiplier,
    players: List<PlayerStateCricket>,
    currentPlayerIndex: Int,
    compact: Boolean,
    onNumberClick: (Int, Multiplier) -> Unit,
    modifier: Modifier = Modifier
) {
    val isClosedByAll = players.isNotEmpty() && players.all { (it.numbers[number]?.marks ?: 0) >= 3 }

    val midPoint = (players.size + 1) / 2
    val leftPlayers  = players.take(midPoint)
    val rightPlayers = players.drop(midPoint)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
            leftPlayers.forEachIndexed { index, player ->
                val isCurrent = index == currentPlayerIndex
                CricketMarkCanvas(
                    marks = player.numbers[number]?.marks ?: 0,
                    color = if (isCurrent) LimePrimary else TextSecondary,
                    modifier = Modifier.size(if (compact) 18.dp else 24.dp)
                )
            }
        }

        val bgColor  = if (isClosedByAll) BlackSurface else BtnSurface
        val txtColor = if (isClosedByAll) TextSecondary.copy(alpha = 0.4f) else BtnText

        Box(
            modifier = Modifier
                .weight(1.5f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor)
                .clickable(enabled = !isClosedByAll) { onNumberClick(number, multiplier) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (number == DartThrow.BULL) "BULL" else number.toString(),
                color = txtColor,
                fontSize = if (compact) 16.sp else 20.sp,
                fontWeight = FontWeight.Bold
            )
            if (isClosedByAll) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                        color = StrikeColor.copy(alpha = 0.7f),
                        start = Offset(10f, size.height / 2),
                        end   = Offset(size.width - 10f, size.height / 2),
                        strokeWidth = 3.dp.toPx()
                    )
                }
            }
        }

        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
            rightPlayers.forEachIndexed { index, player ->
                val actualIndex = index + midPoint
                val isCurrent   = actualIndex == currentPlayerIndex
                CricketMarkCanvas(
                    marks = player.numbers[number]?.marks ?: 0,
                    color = if (isCurrent) LimePrimary else TextSecondary,
                    modifier = Modifier.size(if (compact) 18.dp else 24.dp)
                )
            }
        }
    }
}

@Composable
fun CricketMarkCanvas(marks: Int, color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val stroke = 2.5.dp.toPx()

        if (marks >= 1) {
            drawLine(
                color = color,
                start = Offset(0f, 0f),
                end   = Offset(size.width, size.height),
                strokeWidth = stroke
            )
        }
        if (marks >= 2) {
            drawLine(
                color = color,
                start = Offset(size.width, 0f),
                end   = Offset(0f, size.height),
                strokeWidth = stroke
            )
        }
        if (marks >= 3) {
            drawCircle(
                color  = color,
                radius = size.width / 2.2f,
                center = Offset(size.width / 2f, size.height / 2f),
                style  = Stroke(width = stroke)
            )
        }
    }
}

private fun CricketUiState.withPendingMarks(): List<PlayerStateCricket> {
    val curr = currentPlayerIndex
    if (curr !in playerStates.indices) return playerStates
    var player = playerStates[curr]
    for (dart in pendingDarts) {
        val marks = player.numbers[dart.value]?.marks ?: continue
        if (marks >= 3) continue
        player = player.copy(
            numbers = player.numbers + (dart.value to CricketNumber((marks + dart.multiplier.mul).coerceAtMost(3)))
        )
    }
    return playerStates.toMutableList().also { it[curr] = player }
}
