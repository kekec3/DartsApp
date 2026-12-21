package com.example.darts.viewModel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.darts.db.entities.Moment
import com.example.darts.db.repositories.GameRepository
import com.example.darts.db.repositories.MomentRepository
import com.example.darts.viewModel.states.TimelineEvent
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Interleaves the stored turn history of a game with the moments captured during it. */
@HiltViewModel
class GameTimelineViewModel @Inject constructor(
    private val momentRepository: MomentRepository,
    private val gameRepository: GameRepository,
) : ViewModel() {

    private val gameId = MutableStateFlow<Int?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val timeline: StateFlow<List<TimelineEvent>> = gameId
        .filterNotNull()
        .flatMapLatest { id ->
            val turns = loadTurnHistory(id)
            momentRepository.getMomentsForGame(id).map { moments -> buildTimeline(turns, moments) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setGameId(id: Int) {
        gameId.value = id
    }

    /** The turn history saved at the end of the game; empty when missing or unreadable. */
    private suspend fun loadTurnHistory(gameId: Int): List<TurnSummary> {
        val json = gameRepository.getGameById(gameId)?.history ?: return emptyList()
        return withContext(Dispatchers.Default) {
            try {
                val type = object : TypeToken<List<TurnSummary>>() {}.type
                Gson().fromJson<List<TurnSummary>>(json, type).orEmpty()
            } catch (e: JsonParseException) {
                Log.w(TAG, "Unreadable turn history of game $gameId", e)
                emptyList()
            }
        }
    }

    private companion object {
        const val TAG = "GameTimeline"
    }
}

/**
 * Places each moment right after the turn it was captured after: a moment's turnNumber is the
 * number of turns already played (0 = before the first turn). Moments recorded beyond the last
 * stored turn, or without any history at all, go at the end; none are dropped.
 */
internal fun buildTimeline(turns: List<TurnSummary>, moments: List<Moment>): List<TimelineEvent> {
    val pending = ArrayDeque(moments.sortedWith(compareBy({ it.turnNumber }, { it.idMoment })))
    val events = mutableListOf<TimelineEvent>()

    turns.sortedBy { it.turnNumber }.forEachIndexed { position, turn ->
        while (pending.isNotEmpty() && pending.first().turnNumber < turn.turnNumber) {
            events += TimelineEvent.MatchMoment(pending.removeFirst())
        }
        events += TimelineEvent.Turn(turn, position)
    }
    pending.forEach { events += TimelineEvent.MatchMoment(it) }
    return events
}
