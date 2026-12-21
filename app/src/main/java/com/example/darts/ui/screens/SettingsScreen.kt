package com.example.darts.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.darts.engine.GameMode
import com.example.darts.ui.components.SettingsCategoryLabel
import com.example.darts.ui.components.SettingsDivider
import com.example.darts.ui.components.SettingsDropdownRow
import com.example.darts.ui.components.SettingsPlainRow
import com.example.darts.ui.components.SettingsSwitchRow
import com.example.darts.ui.components.settingsMenuItemColors
import com.example.darts.viewModel.GameOptions
import com.example.darts.viewModel.SettingsViewModel

/** App-wide defaults for new games, plus preferences. Also shown as an overlay in-game. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    onBack: () -> Unit = {},
    onImportData: () -> Unit
) {
    val gameMode by viewModel.gameMode.collectAsStateWithLifecycle()
    val startingScore by viewModel.startingScore.collectAsStateWithLifecycle()
    val legs by viewModel.legs.collectAsStateWithLifecycle()
    val doubleOut by viewModel.doubleOut.collectAsStateWithLifecycle()
    val masterIn by viewModel.masterIn.collectAsStateWithLifecycle()
    val cutThroat by viewModel.cutThroat.collectAsStateWithLifecycle()
    val showSuggestions by viewModel.showSuggestions.collectAsStateWithLifecycle()
    val trackLocation by viewModel.trackLocation.collectAsStateWithLifecycle()
    val startingPlayerDefault by viewModel.startingPlayerDefault.collectAsStateWithLifecycle()
    val soundEffects by viewModel.soundEffects.collectAsStateWithLifecycle()

    var expandedType by remember { mutableStateOf(false) }
    var expandedScore by remember { mutableStateOf(false) }
    var expandedLegs by remember { mutableStateOf(false) }
    var expandedStartingPlayer by remember { mutableStateOf(false) }

    val menuItemColors = settingsMenuItemColors()
    val context = LocalContext.current
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull().orEmpty()
    }
    val isRandomStart = startingPlayerDefault.equals("random", ignoreCase = true)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        TopAppBar(
            title = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Settings", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Back", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // ── Game defaults ─────────────────────────────────────────────
            SettingsCategoryLabel("GAME DEFAULTS")

            SettingsDropdownRow(
                label = "Game Type",
                value = gameMode.displayName,
                expanded = expandedType,
                onExpandedChange = { expandedType = it }
            ) {
                GameMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(mode.displayName) },
                        colors = menuItemColors,
                        onClick = {
                            viewModel.setGameMode(mode)
                            expandedType = false
                        }
                    )
                }
            }
            SettingsDivider()

            if (gameMode == GameMode.X01) {
                SettingsDropdownRow(
                    label = "Starting Score",
                    value = startingScore,
                    expanded = expandedScore,
                    onExpandedChange = { expandedScore = it }
                ) {
                    GameOptions.STARTING_SCORES.forEach { score ->
                        DropdownMenuItem(
                            text = { Text(score) },
                            colors = menuItemColors,
                            onClick = {
                                viewModel.setStartingScore(score)
                                expandedScore = false
                            }
                        )
                    }
                }
                SettingsDivider()
            }

            SettingsDropdownRow(
                label = "Match Format",
                value = GameOptions.legsLabel(legs),
                expanded = expandedLegs,
                onExpandedChange = { expandedLegs = it }
            ) {
                GameOptions.LEGS.forEach { legCount ->
                    DropdownMenuItem(
                        text = { Text(GameOptions.legsLabel(legCount)) },
                        colors = menuItemColors,
                        onClick = {
                            viewModel.setLegs(legCount)
                            expandedLegs = false
                        }
                    )
                }
            }
            SettingsDivider()

            SettingsDropdownRow(
                label = "Starting Player",
                value = if (isRandomStart) "Random" else "Default (First)",
                expanded = expandedStartingPlayer,
                onExpandedChange = { expandedStartingPlayer = it }
            ) {
                DropdownMenuItem(
                    text = { Text("Random") },
                    colors = menuItemColors,
                    onClick = {
                        viewModel.setStartingPlayerDefault("Random")
                        expandedStartingPlayer = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Default (First)") },
                    colors = menuItemColors,
                    onClick = {
                        viewModel.setStartingPlayerDefault("Default")
                        expandedStartingPlayer = false
                    }
                )
            }
            SettingsDivider()

            when (gameMode) {
                GameMode.X01 -> {
                    SettingsSwitchRow("Double Out", doubleOut) { viewModel.setDoubleOut(it) }
                    SettingsDivider()
                    SettingsSwitchRow("Master In", masterIn) { viewModel.setMasterIn(it) }
                    SettingsDivider()
                }
                GameMode.CRICKET, GameMode.TACTICS -> {
                    SettingsSwitchRow("Cut-Throat", cutThroat) { viewModel.setCutThroat(it) }
                    SettingsDivider()
                }
                GameMode.HALVE_IT -> Unit
            }

            SettingsSwitchRow("Show Suggestions", showSuggestions) { viewModel.setShowSuggestions(it) }
            SettingsDivider()
            SettingsSwitchRow("Track Match Location", trackLocation) { viewModel.setTrackLocation(it) }
            SettingsDivider()

            Spacer(modifier = Modifier.height(24.dp))

            // ── Preferences ───────────────────────────────────────────────
            SettingsCategoryLabel("PREFERENCES")
            SettingsSwitchRow("Sound Effects", soundEffects) { viewModel.setSoundEffects(it) }
            SettingsDivider()

            Spacer(modifier = Modifier.height(24.dp))

            // ── System ────────────────────────────────────────────────────
            SettingsCategoryLabel("SYSTEM")
            SettingsPlainRow("Import Data", ".darts file / QR", onClick = onImportData)
            SettingsDivider()
            SettingsPlainRow("Version", versionName)
            SettingsDivider()

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
