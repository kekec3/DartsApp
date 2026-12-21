package com.example.darts.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.darts.db.entities.Battle
import com.example.darts.db.entities.Player
import com.example.darts.ui.components.PlayerAvatar
import com.example.darts.ui.theme.AccentGreen
import com.example.darts.utils.saveBitmapToInternalStorage
import com.example.darts.utils.saveUriToInternalStorage
import com.example.darts.viewModel.BattleViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayersScreen(
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    battleViewModel: BattleViewModel = hiltViewModel(),
    onPlayerClick: (Player) -> Unit = {},
    onBattleCreated: (Int) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddPlayerDialog by remember { mutableStateOf(false) }
    var showBattleNameDialog by remember { mutableStateOf(false) }
    var duplicateBattle by remember { mutableStateOf<Battle?>(null) }

    val players by battleViewModel.availablePlayers.collectAsState()
    val selectedIds by battleViewModel.selectedPlayerIds.collectAsState()
    val battleName by battleViewModel.battleName.collectAsState()

    if (showAddPlayerDialog) {
        AddPlayerDialog(
            onDismiss = { showAddPlayerDialog = false },
            onConfirm = { name, avatar ->
                battleViewModel.addNewPlayer(name, avatar)
                showAddPlayerDialog = false
            }
        )
    }

    if (showBattleNameDialog) {
        AlertDialog(
            onDismissRequest = { showBattleNameDialog = false },
            title = { Text("Start Battle", fontWeight = FontWeight.Bold, color = Color.White) },
            containerColor = Color(0xFF1E1E1E),
            text = {
                OutlinedTextField(
                    value = battleName,
                    onValueChange = { battleViewModel.onNameChange(it) },
                    label = { Text("Battle Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGreen,
                        unfocusedBorderColor = Color.Gray,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        battleViewModel.saveBattle(
                            onSuccess = { newId ->
                                showBattleNameDialog = false
                                onBattleCreated(newId)
                            },
                            onDuplicateFound = { existing ->
                                showBattleNameDialog = false
                                duplicateBattle = existing
                            }
                        )
                    },
                    enabled = battleName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                ) {
                    Text("Ready", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBattleNameDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    if (duplicateBattle != null) {
        AlertDialog(
            onDismissRequest = { duplicateBattle = null },
            containerColor = Color(0xFF1E1E1E),
            title = { Text("Battle Found", color = Color.White) },
            text = { Text("A battle already exists with these players.", color = Color.LightGray) },
            confirmButton = {
                Button(
                    onClick = {
                        val id = duplicateBattle?.idBattle
                        duplicateBattle = null
                        if (id != null) onBattleCreated(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                ) { Text("Use Existing", color = Color.Black) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        battleViewModel.createNewBattle { idNew ->
                            duplicateBattle = null
                            onBattleCreated(idNew)
                        }
                    }
                ) { Text("Create New", color = AccentGreen) }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize().background(Color.Black)) {
        TopAppBar(
            title = {
                Column {
                    Text("Players", fontWeight = FontWeight.Bold, color = Color.White)
                    if (isSelectionMode) {
                        Text(
                            text = if (selectedIds.size < 2) "Select 2-4" else "${selectedIds.size}/4 Selected",
                            fontSize = 12.sp,
                            color = if (selectedIds.size in 2..4) AccentGreen else Color.Gray
                        )
                    }
                }
            },
            actions = {
                IconButton(onClick = { showAddPlayerDialog = true }) {
                    Icon(Icons.Default.Add, null, tint = AccentGreen)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
        )

        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    placeholder = { Text("Search Players...") },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGreen,
                        unfocusedBorderColor = Color.DarkGray,
                        unfocusedContainerColor = Color(0xFF1A1A1A),
                        focusedContainerColor = Color(0xFF1A1A1A),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    items(
                        items = players.filter { it.username.contains(searchQuery, ignoreCase = true) },
                        key = { it.idPlayer }
                    ) { player ->
                        PlayerListItem(
                            player = player,
                            isSelected = isSelectionMode && selectedIds.contains(player.idPlayer),
                            onSelect = {
                                if (isSelectionMode) {
                                    battleViewModel.togglePlayer(player.idPlayer)
                                } else {
                                    onPlayerClick(player)
                                }
                            }
                        )
                    }
                }
            }

            if (isSelectionMode && selectedIds.size in 2..4) {
                ExtendedFloatingActionButton(
                    onClick = { showBattleNameDialog = true },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp),
                    containerColor = AccentGreen,
                    contentColor = Color.Black,
                    text = { Text("CONFIRM PLAYERS", fontWeight = FontWeight.ExtraBold) },
                    icon = { Icon(Icons.Default.Check, null) }
                )
            }
        }
    }
}

@Composable
fun AddPlayerDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var selectedAvatar by remember { mutableStateOf("🎯") }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var galleryUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val presets = listOf("🎯", "🔥", "🎲", "👤", "⚡", "🏆")

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            galleryUri = it
            selectedAvatar = it.toString()
            capturedBitmap = null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            capturedBitmap = bitmap
            galleryUri = null
            selectedAvatar = ""
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) cameraLauncher.launch()
        else Toast.makeText(context, "Camera permission required", Toast.LENGTH_SHORT).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = { Text("New Player", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bitmap = capturedBitmap
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        PlayerAvatar(avatar = selectedAvatar, fallbackName = name, size = 80.dp, fontSize = 40.sp)
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.background(Color(0xFF2A2A2A), CircleShape)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, null, tint = AccentGreen)
                        }
                        IconButton(
                            onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                    cameraLauncher.launch()
                                } else {
                                    permissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier.background(Color(0xFF2A2A2A), CircleShape)
                        ) {
                            Icon(Icons.Default.PhotoCamera, null, tint = AccentGreen)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Username") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentGreen,
                        unfocusedBorderColor = Color.Gray,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    presets.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (selectedAvatar == emoji) AccentGreen else Color(0xFF2A2A2A))
                                .clickable {
                                    selectedAvatar = emoji
                                    capturedBitmap = null
                                    galleryUri = null
                                },
                            contentAlignment = Alignment.Center
                        ) { Text(emoji, fontSize = 20.sp) }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    val bitmap = capturedBitmap
                    val uri = galleryUri
                    isSaving = true
                    scope.launch {
                        val finalAvatar = when {
                            bitmap != null -> saveBitmapToInternalStorage(context, bitmap, name)
                            uri != null -> saveUriToInternalStorage(context, uri, name)
                            else -> selectedAvatar
                        }
                        isSaving = false
                        if (finalAvatar == null) {
                            Toast.makeText(context, "Could not save the picture", Toast.LENGTH_SHORT).show()
                        } else {
                            onConfirm(name, finalAvatar)
                        }
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
            ) { Text("Add", color = Color.Black) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color.Gray) }
        }
    )
}

@Composable
fun PlayerListItem(player: Player, isSelected: Boolean, onSelect: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        border = if (isSelected) BorderStroke(2.dp, AccentGreen) else null,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatar(avatar = player.avatar, fallbackName = player.username)
            Spacer(modifier = Modifier.width(16.dp))
            Text(player.username, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.weight(1f))
            if (isSelected) {
                Icon(Icons.Default.Check, null, tint = AccentGreen)
            }
        }
    }
}