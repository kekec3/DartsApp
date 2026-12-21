package com.example.darts.viewModel

import com.example.darts.engine.GameMode

/** Special values of `startingPlayerId`; any positive value is a player id. */
object StartingPlayer {
    const val RANDOM = -1
    const val DEFAULT_ORDER = -2
}

/**
 * Flat UI-level settings collected on the Game Settings screen, converted into a
 * game route by NavGraph when the match starts.
 */
data class GameSettings(
    val mode: GameMode = GameMode.X01,
    val startingScore: String = "501",
    val legs: Int = 3,
    val doubleOut: Boolean = false,
    val masterIn: Boolean = false,
    val cutThroat: Boolean = false,
    val showSuggestions: Boolean = true,
    val trackLocation: Boolean = false,
    val startingPlayerId: Int = StartingPlayer.RANDOM,
)

sealed interface GameConfig {
    val startingPlayerId: Int
}

data class X01Config(
    val target: Int = 501,
    val doubleOut: Boolean = false,
    val masterIn: Boolean = false,
    override val startingPlayerId: Int = StartingPlayer.RANDOM,
) : GameConfig

/** Cricket or, with [tactics], Tactics. */
data class CricketConfig(
    val cutThroat: Boolean = false,
    val tactics: Boolean = false,
    override val startingPlayerId: Int = StartingPlayer.RANDOM,
) : GameConfig

data class SimpleConfig(
    override val startingPlayerId: Int = StartingPlayer.RANDOM,
) : GameConfig

/** Choices offered on the Settings and Game Settings screens. */
object GameOptions {
    val STARTING_SCORES = listOf("301", "501", "701")

    /** Legs needed to win the match ("first to N"). */
    val LEGS = listOf(1, 2, 3, 4, 5, 7, 9)

    fun legsLabel(legs: Int) = "First to $legs"
}
