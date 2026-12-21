package com.example.darts.ui.screens

import com.example.darts.ui.theme.BlackSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darts.ui.theme.LimePrimary
import com.example.darts.engine.GameMode
import com.example.darts.ui.components.GradientActionButton
import com.example.darts.ui.theme.BlackPrimary

@Composable
fun QuickPlaySettingsScreen(
    onBack: () -> Unit,
    onStartGame: (playerCount: Int, mode: GameMode) -> Unit
) {
    var playerCount by remember { mutableIntStateOf(2) }
    var selectedMode by remember { mutableStateOf(GameMode.X01) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BlackPrimary)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = "Quick Play Setup",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Player Count Selection
            Text(
                text = "PLAYER COUNT",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf(2, 3, 4).forEach { count ->
                    val isSelected = playerCount == count
                    Button(
                        onClick = { playerCount = count },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) LimePrimary else BlackSurface,
                            contentColor = if (isSelected) Color.Black else Color.White
                        )
                    ) {
                        Text(
                            text = "$count",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Game Mode Selection
            Text(
                text = "GAME MODE",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GameMode.entries.forEach { mode ->
                    val isSelected = selectedMode == mode
                    Button(
                        onClick = { selectedMode = mode },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) LimePrimary else BlackSurface,
                            contentColor = if (isSelected) Color.Black else Color.White
                        ),
                        // Four modes share the row; the default 24dp padding would clip the names.
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Text(
                            text = mode.displayName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            GradientActionButton(
                text = "PLAY NOW",
                icon = Icons.Default.PlayArrow,
                height = 64.dp,
                fontSize = 19.sp,
                startColor = LimePrimary,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onStartGame(playerCount, selectedMode) }
            )
        }
    }
}