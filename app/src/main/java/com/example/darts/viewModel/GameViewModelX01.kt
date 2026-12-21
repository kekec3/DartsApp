package com.example.darts.viewModel

import com.example.darts.db.entities.Player
import com.example.darts.db.entities.PlayerLegStats
import com.example.darts.db.repositories.BattleRepository
import com.example.darts.db.repositories.GameRepository
import com.example.darts.db.repositories.MomentRepository
import com.example.darts.db.repositories.SettingsRepository
import com.example.darts.db.repositories.StatRepository
import com.example.darts.di.ApplicationScope
import com.example.darts.engine.DartRecommendationEngine
import com.example.darts.engine.DartTarget
import com.example.darts.engine.DartThrow
import com.example.darts.engine.GameEngineX01
import com.example.darts.engine.GameState
import com.example.darts.engine.Multiplier
import com.example.darts.engine.PlayerStateX01
import com.example.darts.engine.Turn
import com.example.darts.ui.screens.score_entry.EntryMethod
import com.example.darts.utils.SoundManager
import com.example.darts.viewModel.states.PlayerDisplayState
import com.example.darts.viewModel.states.StatRow
import com.example.darts.viewModel.states.TurnDisplayState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class GameViewModelX01 @Inject constructor(
    gameRepository: GameRepository,
    battleRepository: BattleRepository,
    momentRepository: MomentRepository,
    statRepository: StatRepository,
    @ApplicationScope applicationScope: CoroutineScope,
    private val soundManager: SoundManager,
    private val settingsRepository: SettingsRepository,
) : BaseGameViewModel<PlayerStateX01, GameEngineX01>(
    gameRepository, battleRepository, momentRepository, statRepository, applicationScope
) {

    override val supportedEntryMethods = listOf(
        EntryMethod.BoardButtons,
        EntryMethod.ScoreInput,
        EntryMethod.Voice,
        EntryMethod.Camera
    )

    override val updatesCareerStats = true

    override fun createEngine(players: List<Player>, targetLegs: Int, config: GameConfig): GameEngineX01 {
        val cfg = config as X01Config
        return GameEngineX01(
            players = players.map { PlayerStateX01(it) },
            target = cfg.target,
            doubleOut = cfg.doubleOut,
            masterIn = cfg.masterIn,
            targetLegs = targetLegs,
        )
    }

    override suspend fun onGameStarted() {
        if (settingsRepository.isSoundEffects()) {
            delay(600.milliseconds)
            soundManager.playGameOn()
        }
    }

    override fun onDartAdded(dart: DartThrow) {
        val remaining = currentPlayerScore() - currentDarts.sumOf { it.score() }
        if (currentDarts.size == Turn.DARTS_PER_TURN || remaining <= 0 || isBust(remaining, dart)) {
            commitTurn()
        } else {
            refresh()
        }
    }

    /** A checkout ends the visit early, so only the darts actually thrown count. */
    override fun buildTurn(darts: List<DartThrow>): Turn {
        val remaining = currentPlayerScore() - darts.sumOf { it.score() }
        val isCheckout = darts.isNotEmpty() && remaining == 0 && !isBust(remaining, darts.last())
        return if (isCheckout) Turn(darts) else Turn.padded(darts)
    }

    override fun submitVisitTotal(total: Int): Boolean {
        if (!isReady || displayState.value.isFinished) return false
        val darts = dartsForVisitTotal(total, currentPlayerScore()) ?: return false
        currentDarts.clear()
        currentDarts.addAll(darts)
        commitTurn()
        return true
    }

    override fun onTurnCommitted(
        before: GameState<PlayerStateX01>,
        turn: Turn,
        after: GameState<PlayerStateX01>,
    ) {
        if (!settingsRepository.isSoundEffects()) return
        if (after.isFinished) {
            soundManager.playGameShot()
        } else {
            // lastScore is what actually counted: 0 on a bust, master-in aware.
            soundManager.playScore(after.playerStates[before.currPlayer].lastScore)
        }
    }

    override fun summarizeTurn(
        turnNumber: Int,
        before: GameState<PlayerStateX01>,
        turn: Turn,
        after: GameState<PlayerStateX01>,
    ): TurnSummary {
        val wonLeg = after.legJustCompleted && after.completedLegWinnerIndex == before.currPlayer
        return super.summarizeTurn(turnNumber, before, turn, after).copy(
            remainingAfter = if (wonLeg) 0 else after.playerStates[before.currPlayer].score
        )
    }

    override fun buildTurnDisplay(state: GameState<PlayerStateX01>, currentPlayer: PlayerStateX01?): TurnDisplayState {
        val currentScore = currentPlayer?.score ?: 0
        val turnTotal = currentDarts.sumOf { it.score() }
        val rawRemaining = currentScore - turnTotal
        val bust = currentDarts.isNotEmpty() && isBust(rawRemaining, currentDarts.last())

        return super.buildTurnDisplay(state, currentPlayer).copy(
            turnScore = if (bust) 0 else turnTotal,
            remaining = if (bust) currentScore else rawRemaining,
            isBust = bust,
        )
    }

    override fun mapPlayer(ps: PlayerStateX01, isCurrent: Boolean): PlayerDisplayState {
        val totalScored = engine.target - ps.score
        val avg = if (ps.dartsThrown > 0)
            "%.2f".format((totalScored.toFloat() / ps.dartsThrown) * 3)
        else "0.00"

        return PlayerDisplayState(
            id = ps.player.idPlayer.toString(),
            name = ps.player.username,
            primaryScore = ps.score.toString(),
            legsWon = ps.legsWon,
            stats = listOf(
                StatRow("3-dart avg.", avg),
                StatRow("Last score", if (ps.lastScore > 0) ps.lastScore.toString() else "-"),
                StatRow("Darts thrown", ps.dartsThrown.toString())
            ),
            isCurrent = isCurrent
        )
    }

    override fun toLegStats(ps: PlayerStateX01, legNumber: Int, won: Boolean) = PlayerLegStats(
        gameId = gameId,
        playerId = ps.player.idPlayer,
        legNumber = legNumber,
        won = won,
        dartsThrown = ps.legDartsThrown,
        totalScored = ps.legTotalScored,
        average = if (ps.legDartsThrown > 0) ps.legTotalScored.toFloat() / ps.legDartsThrown * 3f else 0f,
        checkoutAttempts = ps.legCheckoutAttempts,
        checkoutsHit = ps.legCheckoutsHit,
        highestCheckout = ps.legHighestCheckout,
        scores180 = ps.leg180s,
        scores140Plus = ps.leg140Plus,
        scores100Plus = ps.leg100Plus,
    )

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private fun currentPlayerScore(): Int {
        val state = engine.getState()
        return state.playerStates[state.currPlayer].score
    }

    /** Same bust rules as the engine: below zero, left on 1, or finished without a double. */
    private fun isBust(remaining: Int, lastDart: DartThrow): Boolean =
        remaining < 0 ||
            (engine.doubleOut && remaining == 1) ||
            (engine.doubleOut && remaining == 0 && !lastDart.isDouble())

    /**
     * Turns a visit total into three plausible darts so the engine can score it. A total
     * that checks out uses a real checkout route (ending on a double when double-out is on).
     * Returns null for totals that three darts cannot make (e.g. 179).
     */
    private fun dartsForVisitTotal(total: Int, currentScore: Int): List<DartThrow>? {
        if (total !in 0..180) return null

        if (total == currentScore) {
            DartRecommendationEngine.getBestCheckout(total)?.let { path ->
                return path.darts.map { it.toDartThrow() }
            }
            if (engine.doubleOut) return null
        }

        // Greedy: largest darts first, which also satisfies master-in when possible.
        val candidates = buildList {
            for (n in 20 downTo 1) add(DartThrow(n, Multiplier.TRIPLE))
            add(DartThrow(DartThrow.BULL, Multiplier.DOUBLE))
            for (n in 20 downTo 1) add(DartThrow(n, Multiplier.DOUBLE))
            add(DartThrow(DartThrow.BULL, Multiplier.SINGLE))
            for (n in 20 downTo 1) add(DartThrow(n, Multiplier.SINGLE))
        }.sortedByDescending { it.score() }

        fun search(left: Int, dartsLeft: Int): List<DartThrow>? {
            if (left == 0) return emptyList()
            if (dartsLeft == 0) return null
            for (dart in candidates) {
                if (dart.score() > left) continue
                search(left - dart.score(), dartsLeft - 1)?.let { return listOf(dart) + it }
            }
            return null
        }

        return search(total, Turn.DARTS_PER_TURN)
    }

    private fun DartTarget.toDartThrow(): DartThrow = when {
        name == "BULL" -> DartThrow(DartThrow.BULL, Multiplier.DOUBLE)
        name == "OUTER_BULL" -> DartThrow(DartThrow.BULL, Multiplier.SINGLE)
        isTriple -> DartThrow(score / 3, Multiplier.TRIPLE)
        isDouble -> DartThrow(score / 2, Multiplier.DOUBLE)
        else -> DartThrow(score, Multiplier.SINGLE)
    }
}
