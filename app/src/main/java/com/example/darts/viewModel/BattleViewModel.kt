package com.example.darts.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.darts.db.entities.Battle
import com.example.darts.db.entities.Player
import com.example.darts.db.repositories.BattleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BattleViewModel @Inject constructor(
    private val repository: BattleRepository,
) : ViewModel() {

    private val _battleName = MutableStateFlow("")
    val battleName = _battleName.asStateFlow()
    private val _existingBattle = MutableStateFlow<Battle?>(null)
    val existingBattle = _existingBattle.asStateFlow()

    val allBattles: StateFlow<List<Battle>> = repository.getAllBattles().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _selectedPlayerIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedPlayerIds = _selectedPlayerIds.asStateFlow()

    val availablePlayers: StateFlow<List<Player>> = repository.getAllPlayers()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    fun onNameChange(name: String) {
        _battleName.value = name
    }

    fun addNewPlayer(username: String, avatar: String) {
        viewModelScope.launch {
            val playerToInsert = Player(username = username, avatar = avatar)
            val newPlayerId = repository.insertPlayer(playerToInsert)
            val newPlayerIntId = newPlayerId.toInt()
            togglePlayer(newPlayerIntId)
        }
    }

    fun togglePlayer(playerId: Int) {
        _selectedPlayerIds.update { current ->
            if (current.contains(playerId)) current - playerId else current + playerId
        }
    }

    fun saveBattle(
        onSuccess: (Int) -> Unit,
        onDuplicateFound: (Battle) -> Unit,
    ) {
        viewModelScope.launch {
            val currentSelection = _selectedPlayerIds.value.sorted()
            var matchedBattle: Battle? = null

            val allBattlesList = repository.getAllBattles().first()

            for (b in allBattlesList) {
                val players = repository.getPlayersOfBattle(b.idBattle)
                    .map { it.idPlayer }
                    .sorted()

                if (players == currentSelection) {
                    matchedBattle = b
                    break
                }
            }

            if (matchedBattle != null) {
                onDuplicateFound(matchedBattle)
            } else {
                onSuccess(
                    repository.createBattleWithPlayers(
                        _battleName.value,
                        _selectedPlayerIds.value.toList(),
                    ),
                )
            }
        }
    }

    fun createNewBattle(onSuccess: (Int) -> Unit) {
        viewModelScope.launch {
            val battleId = repository.createBattleWithPlayers(
                _battleName.value,
                _selectedPlayerIds.value.toList(),
            )
            onSuccess(battleId)
        }
    }
}
