package com.example.darts.ui.navigation

import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object BattlesRoute
@Serializable object SettingsRoute
@Serializable object StatsRoute
@Serializable object MomentsGalleryRoute
@Serializable object GameSharingRoute
@Serializable object GameImportRoute

/** Routes of the three game screens. */
sealed interface GameRoute

@Serializable
data class X01GameRoute(
    val gameId: Int,
    val targetLegs: Int,
    val target: Int = 501,
    val doubleOut: Boolean = false,
    val masterIn: Boolean = false,
    val startingPlayerId: Int = -1
) : GameRoute

@Serializable
data class MapRoute(
    val battleId: Int? = null
)

@Serializable
data class CricketGameRoute(
    val gameId: Int,
    val targetLegs: Int,
    val cutThroat: Boolean = false,
    val startingPlayerId: Int = -1,
    /** Play Tactics (10–20 + bull) instead of Cricket (15–20 + bull). */
    val tactics: Boolean = false,
) : GameRoute

@Serializable
data class HalveItGameRoute(
    val gameId: Int,
    val targetLegs: Int,
    val startingPlayerId: Int = -1
) : GameRoute

@Serializable data class GameSettingsRoute(val battleId: Int)
@Serializable data class BattleLobbyRoute(val battleId: Int)
@Serializable data class LegSummaryRoute(val gameId: Int, val legNumber: Int)
@Serializable data class MatchSummaryRoute(val gameId: Int)
@Serializable data class BattleSummaryRoute(val battleId: Int)
@Serializable data class PlayersRoute(val isSelection: Boolean = false)
@Serializable data class PlayerStatsRoute(val playerId: Int, val playerName: String)
@Serializable data class GameTimelineRoute(val gameId: Int)
@Serializable data object QuickPlaySettingsRoute
