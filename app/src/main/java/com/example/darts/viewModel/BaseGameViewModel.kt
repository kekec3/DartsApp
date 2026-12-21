package com.example.darts.viewModel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.darts.db.entities.Moment
import com.example.darts.db.entities.MomentType
import com.example.darts.db.entities.Player
import com.example.darts.db.entities.PlayerLegStats
import com.example.darts.db.repositories.BattleRepository
import com.example.darts.db.repositories.GameRepository
import com.example.darts.db.repositories.MomentRepository
import com.example.darts.db.repositories.StatRepository
import com.example.darts.engine.DartThrow
import com.example.darts.engine.GameEngine
import com.example.darts.engine.GameState
import com.example.darts.engine.PlayerState
import com.example.darts.engine.Turn
import com.example.darts.ui.screens.score_entry.EntryMethod
import com.example.darts.viewModel.states.DartSlotState
import com.example.darts.viewModel.states.GameDisplayState
import com.example.darts.viewModel.states.PlayerDisplayState
import com.example.darts.viewModel.states.TurnDisplayState
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface GameNavigationEvent {
    data class LegSummary(
        val gameId: Int,
        val legNumber: Int
    ) : GameNavigationEvent

    data class MatchSummary(
        val gameId: Int
    ) : GameNavigationEvent
}

data class TurnSummary(
    val turnNumber: Int,
    val playerName: String,
    val dartDisplays: List<String>,
    val turnScore: Int,
    val remainingAfter: Int? = null
)

/**
 * Everything the three game modes share: loading the players, collecting the darts of
 * the current visit, undo, turn history, moments, and persisting stats at the end of a leg.
 * Subclasses provide the engine and the mode-specific projections.
 */
abstract class BaseGameViewModel<P : PlayerState, E : GameEngine<P>>(
    protected val gameRepository: GameRepository,
    private val battleRepository: BattleRepository,
    private val momentRepository: MomentRepository,
    protected val statRepository: StatRepository,
    private val applicationScope: CoroutineScope,
) : ViewModel() {

    // ── Exposed state ─────────────────────────────────────────────────────

    private val _displayState = MutableStateFlow(GameDisplayState())
    val displayState: StateFlow<GameDisplayState> = _displayState.asStateFlow()

    abstract val supportedEntryMethods: List<EntryMethod>

    private val _entryMethod by lazy { MutableStateFlow(supportedEntryMethods.first()) }
    val activeEntryMethod: StateFlow<EntryMethod> by lazy { _entryMethod.asStateFlow() }

    private val _turnHistory = MutableStateFlow<List<TurnSummary>>(emptyList())
    val turnHistory: StateFlow<List<TurnSummary>> = _turnHistory.asStateFlow()

    // Replays the last event so it is not lost if it fires while the screen is not collecting.
    private val _navigationEvents = MutableSharedFlow<GameNavigationEvent>(replay = 1)
    val navigationEvents: SharedFlow<GameNavigationEvent> = _navigationEvents.asSharedFlow()

    // ── Internal state ────────────────────────────────────────────────────

    protected lateinit var engine: E
    protected var gameId: Int = -1
        private set

    /** Darts of the visit in progress, not yet submitted to the engine. */
    protected val currentDarts = mutableListOf<DartThrow>()

    private var isInitialized = false

    /** Keeps leg-stat writes and deletes in the order they were issued. */
    private val statsMutex = Mutex()

    protected val isReady: Boolean
        get() = ::engine.isInitialized

    // ── Mode-specific hooks ───────────────────────────────────────────────

    /** Builds the engine for the given players, already in throwing order. */
    protected abstract fun createEngine(players: List<Player>, targetLegs: Int, config: GameConfig): E

    protected abstract fun mapPlayer(ps: P, isCurrent: Boolean): PlayerDisplayState

    /** Converts one player's end-of-leg snapshot into a stats row. */
    protected abstract fun toLegStats(ps: P, legNumber: Int, won: Boolean): PlayerLegStats

    /** Whether finished legs also count towards the players' career stats (X01 only). */
    protected open val updatesCareerStats: Boolean = false

    protected open fun buildTurnDisplay(state: GameState<P>, currentPlayer: P?): TurnDisplayState =
        TurnDisplayState(
            slots = dartSlots(),
            turnScore = currentDarts.sumOf { it.score() },
            currentPlayerName = currentPlayer?.player?.username ?: "",
            dartsEnteredCount = currentDarts.size,
        )

    protected open fun summarizeTurn(
        turnNumber: Int,
        before: GameState<P>,
        turn: Turn,
        after: GameState<P>,
    ): TurnSummary = TurnSummary(
        turnNumber = turnNumber,
        playerName = before.playerStates[before.currPlayer].player.username,
        dartDisplays = turn.darts.map { it.displayString() },
        turnScore = turn.totalScore(),
    )

    /** Turns the darts of the visit into the submitted turn; unthrown darts count as misses. */
    protected open fun buildTurn(darts: List<DartThrow>): Turn = Turn.padded(darts)

    /** Called after a dart was added to the current visit; commits once the visit is full. */
    protected open fun onDartAdded(dart: DartThrow) {
        if (currentDarts.size == Turn.DARTS_PER_TURN) commitTurn() else refresh()
    }

    protected open suspend fun onGameStarted() {}

    protected open fun onTurnCommitted(before: GameState<P>, turn: Turn, after: GameState<P>) {}

    protected open fun onRefreshed(state: GameState<P>) {}

    // ── Public API ────────────────────────────────────────────────────────

    fun loadGame(gameId: Int, targetLegs: Int, config: GameConfig) {
        if (isInitialized) return
        isInitialized = true
        this.gameId = gameId

        viewModelScope.launch {
            val game = gameRepository.getGameById(gameId) ?: return@launch
            val players = battleRepository.getPlayersOfBattle(game.idBattle)
            engine = createEngine(orderPlayers(players, config.startingPlayerId), targetLegs, config)
            refresh()
            onGameStarted()
        }
    }

    open fun addDart(dart: DartThrow) {
        if (!isReady || currentDarts.size >= Turn.DARTS_PER_TURN || _displayState.value.isFinished) return
        currentDarts.add(dart)
        onDartAdded(dart)
    }

    open fun undoLastDart() {
        if (!isReady) return
        if (currentDarts.isNotEmpty()) {
            currentDarts.removeAt(currentDarts.lastIndex)
        } else {
            val legBefore = engine.getState().leg
            val (after, lastTurn) = engine.undoTurn()
            // Re-open the undone visit with its last dart removed.
            currentDarts.addAll(lastTurn.darts.dropLast(1))
            _turnHistory.value = _turnHistory.value.dropLast(1)

            // Undoing the turn that ended a leg re-opens that leg: its saved stats are void.
            if (after.leg < legBefore) {
                val reopenedLeg = after.leg
                viewModelScope.launch {
                    statsMutex.withLock { statRepository.deleteLegStats(gameId, reopenedLeg) }
                }
            }
        }
        refresh()
    }

    open fun commitTurn() {
        if (!isReady || _displayState.value.isFinished) return

        val before = engine.getState()
        val turn = buildTurn(currentDarts.toList())
        val after = engine.submitTurn(turn)

        _turnHistory.value += summarizeTurn(_turnHistory.value.size + 1, before, turn, after)

        currentDarts.clear()
        refresh()

        if (after.legJustCompleted) persistLegStats(after)
        onTurnCommitted(before, turn, after)
    }

    /**
     * Submits a whole visit entered as a single total (Score Input).
     * Returns false if the mode doesn't support it or the total is impossible.
     */
    open fun submitVisitTotal(total: Int): Boolean = false

    fun setEntryMethod(method: EntryMethod) {
        _entryMethod.value = method
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun consumeNavigationEvent() {
        _navigationEvents.resetReplayCache()
    }

    fun captureGameMoment(type: MomentType, contentValue: String) {
        if (gameId == -1) {
            Log.e(TAG, "Game not loaded, could not save $type moment.")
            return
        }
        // Moments are attached to the turn that was just played.
        val turnNumber = _turnHistory.value.size
        viewModelScope.launch {
            momentRepository.saveMoment(
                Moment(idGame = gameId, type = type, contentValue = contentValue, turnNumber = turnNumber)
            )
        }
    }

    /** Deletes the unfinished game when the player leaves it. Outlives this ViewModel. */
    fun abandonGame() {
        applicationScope.launch { gameRepository.cleanupUnfinishedGames() }
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    protected fun dartSlots(): List<DartSlotState> =
        List(Turn.DARTS_PER_TURN) { i -> DartSlotState(currentDarts.getOrNull(i), i) }

    protected fun refresh() {
        val state = engine.getState()
        val currentPlayer = state.playerStates.getOrNull(state.currPlayer)

        _displayState.value = GameDisplayState(
            gameTitle = "LEG ${state.leg} · FIRST TO ${state.legTarget}",
            players = state.playerStates.mapIndexed { idx, ps -> mapPlayer(ps, idx == state.currPlayer) },
            turn = buildTurnDisplay(state, currentPlayer),
            isFinished = state.isFinished,
            winner = if (state.isFinished) state.matchWinner()?.player?.username else null,
        )
        onRefreshed(state)
    }

    private fun GameState<P>.matchWinner(): P? = playerStates.maxByOrNull { it.legsWon }

    private fun orderPlayers(players: List<Player>, startingPlayerId: Int): List<Player> = when {
        startingPlayerId == StartingPlayer.RANDOM -> players.shuffled()
        startingPlayerId > 0 -> {
            val startIndex = players.indexOfFirst { it.idPlayer == startingPlayerId }
            if (startIndex == -1) players
            else players.subList(startIndex, players.size) + players.subList(0, startIndex)
        }
        else -> players
    }

    private fun persistLegStats(state: GameState<P>) {
        viewModelScope.launch {
            val rows = state.completedLegStats.mapIndexed { index, ps ->
                toLegStats(ps, state.completedLegNumber, won = index == state.completedLegWinnerIndex)
            }

            statsMutex.withLock {
                statRepository.saveLegStats(rows)

                // Career totals are added once, at the end of the match, from the legs saved for
                // it. Adding them per leg would count a leg twice if it was undone and replayed.
                if (updatesCareerStats && state.isFinished) {
                    statRepository.updateCareerStats(
                        legStats = statRepository.getMatchStats(gameId),
                        isMatchEnd = true,
                        matchWinnerId = state.matchWinner()?.player?.idPlayer,
                    )
                }
            }

            if (state.isFinished) {
                gameRepository.saveGameHistory(gameId, Gson().toJson(_turnHistory.value))
                gameRepository.markGameFinished(gameId)
                _navigationEvents.emit(GameNavigationEvent.MatchSummary(gameId))
            } else {
                _navigationEvents.emit(GameNavigationEvent.LegSummary(gameId, state.completedLegNumber))
            }
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
    }
}
