package com.example.darts.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.darts.db.entities.Game
import com.example.darts.db.repositories.BattleRepository
import com.example.darts.db.repositories.GameRepository
import com.example.darts.db.repositories.SettingsRepository
import com.example.darts.engine.GameMode
import com.example.darts.utils.formatDateTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A freshly created quick-play game plus the rules (from Settings) to play it with. */
data class QuickMatch(
    val gameId: Int,
    val mode: GameMode,
    val legs: Int,
    val target: Int,
    val doubleOut: Boolean,
    val masterIn: Boolean,
    val cutThroat: Boolean,
)

@HiltViewModel
class QuickPlayViewModel @Inject constructor(
    private val battleRepository: BattleRepository,
    private val gameRepository: GameRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    fun launchQuickMatch(playerCount: Int, mode: GameMode, onSuccess: (QuickMatch) -> Unit) {
        viewModelScope.launch {
            val battleId = battleRepository.getQuickPlayBattleId(playerCount)

            val gameId = gameRepository.createNewGame(
                Game(
                    idBattle = battleId,
                    date = formatDateTime(),
                    location = "",
                    duration = 0L,
                    type = mode.typeKey,
                )
            )

            onSuccess(
                QuickMatch(
                    gameId = gameId,
                    mode = mode,
                    legs = settingsRepository.getLegs(),
                    target = settingsRepository.getStartingScore().toIntOrNull() ?: 501,
                    doubleOut = settingsRepository.isDoubleOut(),
                    masterIn = settingsRepository.isMasterIn(),
                    cutThroat = settingsRepository.isCutThroat(),
                )
            )
        }
    }
}
