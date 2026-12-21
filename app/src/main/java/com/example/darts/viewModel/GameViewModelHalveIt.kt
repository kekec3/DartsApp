package com.example.darts.viewModel

import com.example.darts.db.entities.Player
import com.example.darts.db.entities.PlayerLegStats
import com.example.darts.db.repositories.BattleRepository
import com.example.darts.db.repositories.GameRepository
import com.example.darts.db.repositories.MomentRepository
import com.example.darts.db.repositories.StatRepository
import com.example.darts.di.ApplicationScope
import com.example.darts.engine.GameEngineHalveIt
import com.example.darts.engine.PlayerStateSimple
import com.example.darts.ui.screens.score_entry.EntryMethod
import com.example.darts.viewModel.states.PlayerDisplayState
import com.example.darts.viewModel.states.StatRow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import javax.inject.Inject

@HiltViewModel
class GameViewModelHalveIt @Inject constructor(
    gameRepository: GameRepository,
    battleRepository: BattleRepository,
    momentRepository: MomentRepository,
    statRepository: StatRepository,
    @ApplicationScope applicationScope: CoroutineScope,
) : BaseGameViewModel<PlayerStateSimple, GameEngineHalveIt>(
    gameRepository, battleRepository, momentRepository, statRepository, applicationScope
) {

    // Score Input is not offered: a visit total can't tell which segments were hit.
    override val supportedEntryMethods = listOf(
        EntryMethod.BoardButtons,
        EntryMethod.Voice
    )

    override fun createEngine(players: List<Player>, targetLegs: Int, config: GameConfig) =
        GameEngineHalveIt(
            players = players.map { PlayerStateSimple(it) },
            legTarget = targetLegs,
        )

    override fun mapPlayer(ps: PlayerStateSimple, isCurrent: Boolean): PlayerDisplayState =
        PlayerDisplayState(
            id = ps.player.idPlayer.toString(),
            name = ps.player.username,
            primaryScore = ps.score.toString(),
            legsWon = ps.legsWon,
            stats = listOf(
                StatRow(
                    "Round ${ps.round.coerceAtMost(GameEngineHalveIt.ROUNDS)}",
                    GameEngineHalveIt.roundDescription(ps.round, engine.getTarget())
                )
            ),
            isCurrent = isCurrent
        )

    override fun toLegStats(ps: PlayerStateSimple, legNumber: Int, won: Boolean) = PlayerLegStats(
        gameId = gameId,
        playerId = ps.player.idPlayer,
        legNumber = legNumber,
        won = won,
        dartsThrown = 0,
        totalScored = ps.score,
        average = 0f,
        checkoutAttempts = 0,
        checkoutsHit = 0,
        highestCheckout = 0,
        scores180 = 0,
        scores140Plus = 0,
        scores100Plus = 0,
    )
}
