package com.example.darts.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.darts.engine.GameMode
import com.example.darts.ui.components.GradientActionButton
import com.example.darts.ui.components.SettingsDivider
import com.example.darts.ui.components.SettingsDropdownRow
import com.example.darts.ui.components.SettingsSwitchRow
import com.example.darts.ui.components.settingsMenuItemColors
import com.example.darts.ui.theme.AccentGreen
import com.example.darts.viewModel.GameCreationViewModel
import com.example.darts.viewModel.GameOptions
import com.example.darts.viewModel.GameSettings
import com.example.darts.viewModel.StartingPlayer
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

private val RowPadding = 16.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun GameSettingsScreen(
    battleId: Int,
    viewModel: GameCreationViewModel,
    onBack: () -> Unit,
    onStartMatch: (gameId: Int, settings: GameSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(battleId) {
        viewModel.loadBattle(battleId)
    }

    val config by viewModel.gameSettings.collectAsStateWithLifecycle()
    val isCreating by viewModel.isCreatingGame.collectAsStateWithLifecycle()
    val players by viewModel.battlePlayers.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    val locationPermissionState = rememberPermissionState(
        Manifest.permission.ACCESS_FINE_LOCATION
    )

    fun isGpsEnabled() = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    var gpsStatus by remember { mutableStateOf(isGpsEnabled()) }


    var expandedType by remember { mutableStateOf(false) }
    var expandedScore by remember { mutableStateOf(false) }
    var expandedLegs by remember { mutableStateOf(false) }
    var expandedStartingPlayer by remember { mutableStateOf(false) }

    val menuItemColors = settingsMenuItemColors()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) gpsStatus = isGpsEnabled()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        TopAppBar(
            title = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "GAME SETTINGS",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(20.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.border(1.dp, Color.DarkGray.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Column {
                    SettingsDropdownRow(
                        label = "Game Type",
                        value = config.mode.displayName,
                        expanded = expandedType,
                        onExpandedChange = { expandedType = it },
                        horizontalPadding = RowPadding
                    ) {
                        GameMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.displayName) },
                                colors = menuItemColors,
                                onClick = {
                                    viewModel.updateSettings(config.copy(mode = mode))
                                    expandedType = false
                                }
                            )
                        }
                    }

                    SettingsDivider(RowPadding)

                    if (config.mode == GameMode.X01) {
                        SettingsDropdownRow(
                            label = "Starting Score",
                            value = config.startingScore,
                            expanded = expandedScore,
                            onExpandedChange = { expandedScore = it },
                            horizontalPadding = RowPadding
                        ) {
                            GameOptions.STARTING_SCORES.forEach { score ->
                                DropdownMenuItem(
                                    text = { Text(score) },
                                    colors = menuItemColors,
                                    onClick = {
                                        viewModel.updateSettings(config.copy(startingScore = score))
                                        expandedScore = false
                                    }
                                )
                            }
                        }
                        SettingsDivider(RowPadding)
                    }

                    SettingsDropdownRow(
                        label = "Legs",
                        value = GameOptions.legsLabel(config.legs),
                        expanded = expandedLegs,
                        onExpandedChange = { expandedLegs = it },
                        horizontalPadding = RowPadding
                    ) {
                        GameOptions.LEGS.forEach { legCount ->
                            DropdownMenuItem(
                                text = { Text(GameOptions.legsLabel(legCount)) },
                                colors = menuItemColors,
                                onClick = {
                                    viewModel.updateSettings(config.copy(legs = legCount))
                                    expandedLegs = false
                                }
                            )
                        }
                    }

                    SettingsDivider(RowPadding)

                    val startingPlayerLabel = when (config.startingPlayerId) {
                        StartingPlayer.RANDOM -> "Random"
                        StartingPlayer.DEFAULT_ORDER -> "Default (First)"
                        else -> players.find { it.idPlayer == config.startingPlayerId }?.username ?: "Default (First)"
                    }

                    SettingsDropdownRow(
                        label = "Starting Player",
                        value = startingPlayerLabel,
                        expanded = expandedStartingPlayer,
                        onExpandedChange = { expandedStartingPlayer = it },
                        horizontalPadding = RowPadding
                    ) {
                        DropdownMenuItem(
                            text = { Text("Random") },
                            colors = menuItemColors,
                            onClick = {
                                viewModel.updateSettings(config.copy(startingPlayerId = StartingPlayer.RANDOM))
                                expandedStartingPlayer = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Default (First)") },
                            colors = menuItemColors,
                            onClick = {
                                viewModel.updateSettings(config.copy(startingPlayerId = StartingPlayer.DEFAULT_ORDER))
                                expandedStartingPlayer = false
                            }
                        )
                        players.forEach { player ->
                            DropdownMenuItem(
                                text = { Text(player.username) },
                                colors = menuItemColors,
                                onClick = {
                                    viewModel.updateSettings(config.copy(startingPlayerId = player.idPlayer))
                                    expandedStartingPlayer = false
                                }
                            )
                        }
                    }

                    SettingsDivider(RowPadding)

                    when (config.mode) {
                        GameMode.X01 -> {
                            SettingsSwitchRow("Double Out", config.doubleOut, RowPadding) {
                                viewModel.updateSettings(config.copy(doubleOut = it))
                            }
                            SettingsDivider(RowPadding)
                            SettingsSwitchRow("Master In", config.masterIn, RowPadding) {
                                viewModel.updateSettings(config.copy(masterIn = it))
                            }
                            SettingsDivider(RowPadding)
                        }
                        GameMode.CRICKET, GameMode.TACTICS -> {
                            SettingsSwitchRow("Cut-Throat", config.cutThroat, RowPadding) {
                                viewModel.updateSettings(config.copy(cutThroat = it))
                            }
                            SettingsDivider(RowPadding)
                        }
                        GameMode.HALVE_IT -> Unit
                    }

                    SettingsSwitchRow("Show Suggestions", config.showSuggestions, RowPadding) {
                        viewModel.updateSettings(config.copy(showSuggestions = it))
                    }

                    SettingsDivider(RowPadding)

                    SettingsSwitchRow("Track Match Location", config.trackLocation, RowPadding) { enabled ->
                        viewModel.updateSettings(config.copy(trackLocation = enabled))
                        if (enabled && !locationPermissionState.status.isGranted) {
                            locationPermissionState.launchPermissionRequest()
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LocationStatusBox(
                trackLocation = config.trackLocation,
                isGranted = locationPermissionState.status.isGranted,
                gpsStatus = gpsStatus
            )

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(
                onClick = { viewModel.resetToDefaults() },
                colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "RESET DEFAULTS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        GradientActionButton(
            text = "START MATCH",
            icon = Icons.Default.PlayArrow,
            loading = isCreating,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            onClick = {
                when {
                    !config.trackLocation -> runGameCreation(battleId, config, viewModel, onStartMatch, context)
                    !locationPermissionState.status.isGranted -> locationPermissionState.launchPermissionRequest()
                    !isGpsEnabled() -> context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    else -> runGameCreation(battleId, config, viewModel, onStartMatch, context)
                }
            }
        )
    }
}

@Composable
private fun LocationStatusBox(
    trackLocation: Boolean,
    isGranted: Boolean,
    gpsStatus: Boolean
) {
    if (trackLocation) {
        val (statusText, statusColor) = when {
            !isGranted -> "Location Permission Denied" to Color.Red
            !gpsStatus -> "GPS is Disabled" to Color.Yellow
            else -> "Location tracking active (GPS)" to AccentGreen
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            Text(
                text = statusText,
                color = statusColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun runGameCreation(
    battleId: Int,
    config: GameSettings,
    viewModel: GameCreationViewModel,
    onStartMatch: (Int, GameSettings) -> Unit,
    context: Context
) {
    viewModel.saveAndStartGame(
        battleId = battleId,
        onComplete = { gameId ->
            onStartMatch(gameId, config)
        },
        onError = { errorMsg ->
            Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
        }
    )
}