package com.example.darts.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.darts.engine.GameMode
import com.example.darts.ui.screens.BattleLobbyScreen
import com.example.darts.ui.screens.BattleSummaryScreen
import com.example.darts.ui.screens.BattlesScreen
import com.example.darts.ui.screens.GameImportScreen
import com.example.darts.ui.screens.GameScreen
import com.example.darts.ui.screens.GameSettingsScreen
import com.example.darts.ui.screens.GameSharingScreen
import com.example.darts.ui.screens.GameTimelineScreen
import com.example.darts.ui.screens.HomeScreen
import com.example.darts.ui.screens.LegSummaryScreen
import com.example.darts.ui.screens.MapScreen
import com.example.darts.ui.screens.MatchSummaryScreen
import com.example.darts.ui.screens.MomentsGalleryScreen
import com.example.darts.ui.screens.PlayersScreen
import com.example.darts.ui.screens.QuickPlaySettingsScreen
import com.example.darts.ui.screens.SettingsScreen
import com.example.darts.ui.screens.StatisticsOverviewScreen
import com.example.darts.viewModel.BaseGameViewModel
import com.example.darts.viewModel.CricketConfig
import com.example.darts.viewModel.GameConfig
import com.example.darts.viewModel.GameImportViewModel
import com.example.darts.viewModel.GameViewModelCricket
import com.example.darts.viewModel.GameViewModelHalveIt
import com.example.darts.viewModel.GameViewModelX01
import com.example.darts.viewModel.MapViewModel
import com.example.darts.viewModel.QuickPlayViewModel
import com.example.darts.viewModel.SimpleConfig
import com.example.darts.viewModel.StartingPlayer
import com.example.darts.viewModel.X01Config

@Composable
fun DartsNavGraph(
    navController: NavHostController = rememberNavController(),
    importViewModel: GameImportViewModel
) {
    val importState by importViewModel.uiState.collectAsState()

    LaunchedEffect(importState.parsedPayloadText) {
        if (importState.parsedPayloadText != null) {
            navController.navigate(GameImportRoute) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = HomeRoute
    ) {
        // ── Home & quick play ─────────────────────────────────────────────
        composable<HomeRoute> {
            HomeScreen(
                onStartGame = { navController.navigate(QuickPlaySettingsRoute) },
                onViewBattles = { navController.navigate(BattlesRoute) },
                onViewMoments = { navController.navigate(MomentsGalleryRoute) },
                onViewPlayers = { navController.navigate(PlayersRoute(isSelection = false)) },
                onViewStats = { navController.navigate(StatsRoute) },
                onViewSettings = { navController.navigate(SettingsRoute) },
                onViewMap = { navController.navigate(MapRoute(null)) }
            )
        }

        composable<QuickPlaySettingsRoute> {
            val viewModel: QuickPlayViewModel = hiltViewModel()

            QuickPlaySettingsScreen(
                onBack = { navController.popBackStack() },
                onStartGame = { playerCount, mode ->
                    viewModel.launchQuickMatch(playerCount, mode) { match ->
                        navController.navigate(
                            gameRoute(
                                mode = match.mode,
                                gameId = match.gameId,
                                legs = match.legs,
                                target = match.target,
                                doubleOut = match.doubleOut,
                                masterIn = match.masterIn,
                                cutThroat = match.cutThroat,
                            )
                        )
                    }
                }
            )
        }

        // ── Battles ───────────────────────────────────────────────────────
        composable<BattlesRoute> {
            BattlesScreen(
                battleViewModel = hiltViewModel(),
                onBattleClick = { id -> navController.navigate(BattleLobbyRoute(battleId = id)) },
                addBattle = { navController.navigate(PlayersRoute(isSelection = true)) }
            )
        }

        composable<BattleLobbyRoute> { backStackEntry ->
            val args: BattleLobbyRoute = backStackEntry.toRoute()
            BattleLobbyScreen(
                battleId = args.battleId,
                viewModel = hiltViewModel(),
                onNewGame = { navController.navigate(GameSettingsRoute(battleId = args.battleId)) },
                onBattleSummary = { battleId -> navController.navigate(BattleSummaryRoute(battleId = battleId)) },
                onMatchSummary = { gameId -> navController.navigate(MatchSummaryRoute(gameId)) },
                onMomentsTimeline = { gameId -> navController.navigate(GameTimelineRoute(gameId = gameId)) },
                onBack = { navController.popBackStack() }
            )
        }

        composable<GameSettingsRoute> { backStackEntry ->
            val args: GameSettingsRoute = backStackEntry.toRoute()
            GameSettingsScreen(
                battleId = args.battleId,
                viewModel = hiltViewModel(),
                onBack = { navController.popBackStack() },
                onStartMatch = { gameId, settings ->
                    navController.navigate(
                        gameRoute(
                            mode = settings.mode,
                            gameId = gameId,
                            legs = settings.legs,
                            target = settings.startingScore.toIntOrNull() ?: 501,
                            doubleOut = settings.doubleOut,
                            masterIn = settings.masterIn,
                            cutThroat = settings.cutThroat,
                            startingPlayerId = settings.startingPlayerId,
                        )
                    )
                }
            )
        }

        composable<BattleSummaryRoute> { backStackEntry ->
            val args: BattleSummaryRoute = backStackEntry.toRoute()
            BattleSummaryScreen(
                battleId = args.battleId,
                onNavigateHome = { navController.popBackStack<HomeRoute>(inclusive = false) },
                onBack = { navController.popBackStack() }
            )
        }

        // ── Players & stats ───────────────────────────────────────────────
        composable<PlayersRoute> { backStackEntry ->
            val args: PlayersRoute = backStackEntry.toRoute()
            PlayersScreen(
                isSelectionMode = args.isSelection,
                battleViewModel = hiltViewModel(),
                onPlayerClick = { player ->
                    navController.navigate(PlayerStatsRoute(playerId = player.idPlayer, playerName = player.username))
                },
                onBattleCreated = { id -> navController.navigate(BattleLobbyRoute(battleId = id)) }
            )
        }

        composable<PlayerStatsRoute> { backStackEntry ->
            val args: PlayerStatsRoute = backStackEntry.toRoute()
            StatisticsOverviewScreen(
                playerId = args.playerId,
                playerName = args.playerName,
                onBack = { navController.popBackStack() }
            )
        }

        // Global statistics, no player preselected
        composable<StatsRoute> {
            StatisticsOverviewScreen(onBack = { navController.popBackStack() })
        }

        // ── Games ─────────────────────────────────────────────────────────
        composable<X01GameRoute> { backStackEntry ->
            val args: X01GameRoute = backStackEntry.toRoute()
            GameRouteContent(
                navController = navController,
                backStackEntry = backStackEntry,
                viewModel = hiltViewModel<GameViewModelX01>(),
                gameId = args.gameId,
                targetLegs = args.targetLegs,
                config = X01Config(
                    target = args.target,
                    doubleOut = args.doubleOut,
                    masterIn = args.masterIn,
                    startingPlayerId = args.startingPlayerId
                ),
            )
        }

        composable<CricketGameRoute> { backStackEntry ->
            val args: CricketGameRoute = backStackEntry.toRoute()
            GameRouteContent(
                navController = navController,
                backStackEntry = backStackEntry,
                viewModel = hiltViewModel<GameViewModelCricket>(),
                gameId = args.gameId,
                targetLegs = args.targetLegs,
                config = CricketConfig(
                    cutThroat = args.cutThroat,
                    tactics = args.tactics,
                    startingPlayerId = args.startingPlayerId,
                ),
            )
        }

        composable<HalveItGameRoute> { backStackEntry ->
            val args: HalveItGameRoute = backStackEntry.toRoute()
            GameRouteContent(
                navController = navController,
                backStackEntry = backStackEntry,
                viewModel = hiltViewModel<GameViewModelHalveIt>(),
                gameId = args.gameId,
                targetLegs = args.targetLegs,
                config = SimpleConfig(startingPlayerId = args.startingPlayerId),
            )
        }

        // ── Summaries ─────────────────────────────────────────────────────
        composable<LegSummaryRoute> { backStackEntry ->
            val args: LegSummaryRoute = backStackEntry.toRoute()
            LegSummaryScreen(
                gameId = args.gameId,
                legNumber = args.legNumber,
                onBack = { navController.popBackStack() },
                onContinue = { navController.popBackStack() }
            )
        }

        composable<MatchSummaryRoute> { backStackEntry ->
            val args: MatchSummaryRoute = backStackEntry.toRoute()
            MatchSummaryScreen(
                gameId = args.gameId,
                onBack = {
                    // Back to the battle lobby when the match was started from one.
                    val poppedToLobby = navController.popBackStack<BattleLobbyRoute>(inclusive = false)
                    if (!poppedToLobby) navController.popBackStack()
                },
                onNavigateHome = { navController.popBackStack<HomeRoute>(inclusive = false) }
            )
        }

        // ── Moments & map ─────────────────────────────────────────────────
        composable<MomentsGalleryRoute> {
            MomentsGalleryScreen(onBack = { navController.popBackStack() })
        }

        composable<GameTimelineRoute> { backStackEntry ->
            val args: GameTimelineRoute = backStackEntry.toRoute()
            GameTimelineScreen(gameId = args.gameId, onBack = { navController.popBackStack() })
        }

        composable<MapRoute> {
            val viewModel: MapViewModel = hiltViewModel()
            val games by viewModel.games.collectAsState()
            MapScreen(games = games)
        }

        // ── Settings & sharing ────────────────────────────────────────────
        composable<SettingsRoute> {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onImportData = { navController.navigate(GameImportRoute) }
            )
        }

        composable<GameSharingRoute> {
            GameSharingScreen(
                onBack = { navController.popBackStack() },
                onImportData = { navController.navigate(GameImportRoute) },
                viewModel = hiltViewModel()
            )
        }

        composable<GameImportRoute> {
            GameImportScreen(
                onBack = { navController.popBackStack() },
                viewModel = importViewModel
            )
        }
    }
}

@Composable
private fun GameRouteContent(
    navController: NavHostController,
    backStackEntry: NavBackStackEntry,
    viewModel: BaseGameViewModel<*, *>,
    gameId: Int,
    targetLegs: Int,
    config: GameConfig,
) {
    LaunchedEffect(gameId) {
        viewModel.loadGame(gameId = gameId, targetLegs = targetLegs, config = config)
    }
    GameScreen(
        viewModel = viewModel,
        onLegSummary = { id, legNumber ->
            viewModel.consumeNavigationEvent()
            navController.navigate(LegSummaryRoute(gameId = id, legNumber = legNumber))
        },
        onMatchSummary = { id ->
            viewModel.consumeNavigationEvent()
            navController.navigate(MatchSummaryRoute(id)) {
                // The finished game must not be reachable with back.
                popUpTo(backStackEntry.destination.id) { inclusive = true }
            }
        },
        onNavigateBack = {
            viewModel.abandonGame()
            navController.popBackStack<HomeRoute>(inclusive = false)
        }
    )
}

private fun gameRoute(
    mode: GameMode,
    gameId: Int,
    legs: Int,
    target: Int,
    doubleOut: Boolean,
    masterIn: Boolean,
    cutThroat: Boolean,
    startingPlayerId: Int = StartingPlayer.RANDOM,
): GameRoute = when (mode) {
    GameMode.X01 -> X01GameRoute(
        gameId = gameId,
        targetLegs = legs,
        target = target,
        doubleOut = doubleOut,
        masterIn = masterIn,
        startingPlayerId = startingPlayerId,
    )
    GameMode.CRICKET, GameMode.TACTICS -> CricketGameRoute(
        gameId = gameId,
        targetLegs = legs,
        cutThroat = cutThroat,
        startingPlayerId = startingPlayerId,
        tactics = mode == GameMode.TACTICS,
    )
    GameMode.HALVE_IT -> HalveItGameRoute(
        gameId = gameId,
        targetLegs = legs,
        startingPlayerId = startingPlayerId,
    )
}
