package com.example.darts.viewModel

import androidx.lifecycle.viewModelScope
import com.example.darts.db.entities.Player
import com.example.darts.db.entities.PlayerLegStats
import com.example.darts.db.repositories.BattleRepository
import com.example.darts.db.repositories.GameRepository
import com.example.darts.db.repositories.MomentRepository
import com.example.darts.db.repositories.StatRepository
import com.example.darts.di.ApplicationScope
import com.example.darts.engine.CRICKET_NUMBERS
import com.example.darts.engine.TACTICS_NUMBERS
import com.example.darts.engine.DartThrow
import com.example.darts.engine.GameEngineCricket
import com.example.darts.engine.GameState
import com.example.darts.engine.PlayerStateCricket
import com.example.darts.engine.Turn
import com.example.darts.ui.screens.score_entry.EntryMethod
import com.example.darts.viewModel.states.CricketUiState
import com.example.darts.viewModel.states.PlayerDisplayState
import com.example.darts.viewModel.states.StatRow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class GameViewModelCricket @Inject constructor(
    gameRepository: GameRepository,
    battleRepository: BattleRepository,
    momentRepository: MomentRepository,
    statRepository: StatRepository,
    @ApplicationScope applicationScope: CoroutineScope,
) : BaseGameViewModel<PlayerStateCricket, GameEngineCricket>(
    gameRepository, battleRepository, momentRepository, statRepository, applicationScope
) {

    override val supportedEntryMethods = listOf(
        EntryMethod.Cricket,
        EntryMethod.Voice
    )

    /** Cricket-specific projection for the mark grid. */
    private val _cricketUiState = MutableStateFlow(CricketUiState())
    val cricketUiState: StateFlow<CricketUiState> = _cricketUiState.asStateFlow()

    /** Delayed commit of a full visit; cancelled if the player undoes in the meantime. */
    private var pendingCommit: Job? = null

    override fun createEngine(players: List<Player>, targetLegs: Int, config: GameConfig): GameEngineCricket {
        val cfg = config as CricketConfig
        return GameEngineCricket(
            players = players.map { PlayerStateCricket(it) },
            cutThroat = cfg.cutThroat,
            boardNumbers = if (cfg.tactics) TACTICS_NUMBERS else CRICKET_NUMBERS,
            targetLegs = targetLegs,
        )
    }

    override fun addDart(dart: DartThrow) {
        // The visit is already decided and about to be committed.
        if (pendingCommit?.isActive == true) return
        super.addDart(dart)
    }

    override fun onDartAdded(dart: DartThrow) {
        refresh()
        // Commit when the visit is full, or as soon as a dart wins the leg (like a checkout in X01).
        if (currentDarts.size == Turn.DARTS_PER_TURN || engine.wouldWinLeg(currentDarts)) {
            // Small delay so the last dart's mark preview renders before the turn commits
            pendingCommit = viewModelScope.launch {
                delay(300.milliseconds)
                commitTurn()
            }
        }
    }

    /** A winning visit ends early, so only the darts actually thrown count (keeps MPR right). */
    override fun buildTurn(darts: List<DartThrow>): Turn =
        if (darts.isNotEmpty() && engine.wouldWinLeg(darts)) Turn(darts) else Turn.padded(darts)

    override fun undoLastDart() {
        pendingCommit?.cancel()
        pendingCommit = null
        super.undoLastDart()
    }

    override fun commitTurn() {
        pendingCommit?.cancel()
        pendingCommit = null
        super.commitTurn()
    }

    override fun summarizeTurn(
        turnNumber: Int,
        before: GameState<PlayerStateCricket>,
        turn: Turn,
        after: GameState<PlayerStateCricket>,
    ): TurnSummary = super.summarizeTurn(turnNumber, before, turn, after).copy(
        // Marks hit on cricket numbers; misses and other numbers count nothing.
        turnScore = turn.darts.filter { it.value in engine.boardNumbers }.sumOf { it.multiplier.mul },
    )

    override fun onRefreshed(state: GameState<PlayerStateCricket>) {
        _cricketUiState.value = CricketUiState(
            playerStates = state.playerStates,
            currentPlayerIndex = state.currPlayer,
            pendingDarts = currentDarts.toList(),
        )
    }

    override fun mapPlayer(ps: PlayerStateCricket, isCurrent: Boolean): PlayerDisplayState =
        PlayerDisplayState(
            id = ps.player.idPlayer.toString(),
            name = ps.player.username,
            primaryScore = ps.score.toString(),
            legsWon = ps.legsWon,
            stats = listOf(
                StatRow("MPR (Marks/Round)", "%.2f".format(ps.legMpr)),
                StatRow("Darts thrown", ps.dartsThrown.toString())
            ),
            isCurrent = isCurrent
        )

    override fun toLegStats(ps: PlayerStateCricket, legNumber: Int, won: Boolean) = PlayerLegStats(
        gameId = gameId,
        playerId = ps.player.idPlayer,
        legNumber = legNumber,
        won = won,
        dartsThrown = ps.legDartsThrown,
        totalScored = ps.score,
        average = ps.legMpr, // MPR is stored in the average column for cricket
        checkoutAttempts = 0,
        checkoutsHit = 0,
        highestCheckout = 0,
        scores180 = 0,
        scores140Plus = 0,
        scores100Plus = 0,
    )
}
