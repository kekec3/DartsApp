package com.example.darts.ui.screens

import android.content.ActivityNotFoundException
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darts.db.entities.Player
import com.example.darts.ui.components.QrCodeImage
import com.example.darts.ui.theme.AccentGreen
import com.example.darts.viewModel.GameSharingViewModel
import com.example.darts.viewModel.ShareUiEvent
import com.example.darts.viewModel.ShareUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameSharingScreen(
    modifier: Modifier = Modifier,
    viewModel: GameSharingViewModel,
    onBack: () -> Unit = {},
    onImportData: () -> Unit = {}
) {
    val context = LocalContext.current
    val players by viewModel.players.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val screenState by viewModel.screenState.collectAsState()

    var selectedPlayer by remember { mutableStateOf<Player?>(null) }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is ShareUiEvent.ShowToast -> Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                is ShareUiEvent.LaunchSystemIntent -> try {
                    context.startActivity(event.intent)
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, "No app available to share with", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LaunchedEffect(uiState) {
        (uiState as? ShareUiState.Error)?.let { error ->
            Toast.makeText(context, error.message, Toast.LENGTH_LONG).show()
            viewModel.dismissError()
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopNearbySharing() }
    }

    val canShare = selectedPlayer != null && uiState !is ShareUiState.Loading

    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        TopAppBar(
            title = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Export Player History", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Back", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
        )

        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A1A1A), RoundedCornerShape(12.dp))
                    .clickable { isDropdownExpanded = true }
                    .padding(16.dp)
            ) {
                Text(
                    text = selectedPlayer?.username ?: "Select player",
                    color = if (selectedPlayer != null) Color.White else Color.DarkGray
                )
                DropdownMenu(expanded = isDropdownExpanded, onDismissRequest = { isDropdownExpanded = false }) {
                    players.forEach { player ->
                        DropdownMenuItem(
                            text = { Text(player.username) },
                            onClick = { selectedPlayer = player; isDropdownExpanded = false }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            selectedPlayer?.let { player ->
                LaunchedEffect(player) { viewModel.startNearbyAdvertising(context, player) }

                Card(
                    colors = CardDefaults.cardColors(Color(0xFF1A1A1A)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(player.username, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        if (screenState.isGeneratingQr) {
                            CircularProgressIndicator(color = AccentGreen)
                        } else {
                            screenState.qrPayload?.let { token ->
                                QrCodeImage(textToEncode = token)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text("Share", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                ShareOptionItem("WA File", Icons.Default.Share, Color(0xFF075E54), enabled = canShare) {
                    selectedPlayer?.let { viewModel.shareViaApplicationFile(context, it, "com.whatsapp") }
                }
                ShareOptionItem("Gmail", Icons.Default.Email, Color(0xFFEA4335), enabled = canShare) {
                    selectedPlayer?.let { viewModel.shareViaApplicationFile(context, it, "com.google.android.gm") }
                }
                ShareOptionItem("More", Icons.Default.MoreVert, Color.Gray, enabled = canShare) {
                    selectedPlayer?.let { viewModel.shareViaApplicationFile(context, it, null) }
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = onImportData,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = null,
                    tint = AccentGreen
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("IMPORT DATA", color = Color.White, fontWeight = FontWeight.Bold)
            }

            // Writing to the public Downloads collection needs MediaStore.Downloads (API 29+).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = { selectedPlayer?.let { viewModel.exportToPublicDownloads(context, it) } },
                    enabled = canShare,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(AccentGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("EXPORT TO DOWNLOADS", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ShareOptionItem(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(bgColor), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(label, color = Color.Gray, fontSize = 11.sp)
    }
}
