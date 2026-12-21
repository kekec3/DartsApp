package com.example.darts.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darts.R
import com.example.darts.ui.theme.AccentGreen
import com.example.darts.ui.theme.AppIcons
import com.example.darts.ui.theme.BlackPrimary

// -------------------- DATA --------------------

data class MenuItemData(
    val title: String,
    val subtitle: String,
    val icon: Painter,
    val onClick: () -> Unit
)

// -------------------- SCREEN --------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onStartGame: () -> Unit = {},
    onViewBattles: () -> Unit = {},
    onViewPlayers: () -> Unit = {},
    onViewStats: () -> Unit = {},
    onViewMoments: () -> Unit = {},
    onViewMap: () -> Unit = {},
    onViewSettings: () -> Unit = {}
) {
    val menuItems = listOf(
        MenuItemData("Battles", "Review your match history", AppIcons.Battles, onViewBattles),
        MenuItemData("Players", "Manage friends and rivals", AppIcons.Players, onViewPlayers),
        MenuItemData("Statistics", "Performance & trends", AppIcons.Statistics, onViewStats),
        MenuItemData("Moments", "Captured highlights", AppIcons.Moments, onViewMoments),
        MenuItemData("Map", "Where you've played", AppIcons.Map, onViewMap)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "DART SCORE",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp,
                    color = Color.White
                )
            },
            actions = {
                IconButton(onClick = onViewSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            PrimaryActionButton(
                text = "START GAME",
                subtitle = "New X01, Cricket or Halve It match",
                onClick = onStartGame
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "MAIN MENU",
                color = AccentGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
            )

            menuItems.forEach { item ->
                HomeMenuCard(item.title, item.subtitle, item.icon, item.onClick)
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// -------------------- COMPONENTS --------------------

@Composable
fun PrimaryActionButton(
    text: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF8CDB00),
                        Color(0xFF5CA300)
                    )
                )
            )
            .clickable(onClick = onClick)
    ) {
        // Watermark dart bleeding off the right edge
        Icon(
            painter = painterResource(id = R.drawable.ic_dart),
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.14f),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 16.dp, y = 4.dp)
                .size(130.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // High-contrast dark play badge
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(BlackPrimary, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF8CDB00),
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.width(18.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = text,
                    color = BlackPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = subtitle,
                    color = BlackPrimary.copy(alpha = 0.75f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun HomeMenuCard(
    title: String,
    subtitle: String,
    icon: Painter,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF1A1A1A))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Color(0xFF252525), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = icon,
                contentDescription = title,
                tint = AccentGreen,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(18.dp))

        Column {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
            Text(
                text = subtitle,
                color = Color.Gray,
                fontSize = 13.sp
            )
        }
    }
}