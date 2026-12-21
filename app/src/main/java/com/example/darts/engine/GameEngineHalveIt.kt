package com.example.darts.engine

import kotlin.random.Random

class GameEngineHalveIt(
    players: List<PlayerStateSimple>,
    val legTarget: Int = 3,
    private val random: Random = Random.Default,
) : GameEngine<PlayerStateSimple>() {

    private var state = GameState(
        playerStates = players,
        legTarget = legTarget
    )

    private val legTargets = mutableListOf<Int>()

    fun getTarget(): Int = targetForLeg(state.leg)

    private fun targetForLeg(leg: Int): Int {
        while (legTargets.size < leg) legTargets.add(random.nextInt(MIN_TARGET, MAX_TARGET + 1))
        return legTargets[leg - 1]
    }

    override fun getState(): GameState<PlayerStateSimple> = state

    override fun processTurn(turn: Turn): GameState<PlayerStateSimple> {
        if (state.isFinished) return state

        val currState = state.playerStates.toMutableList()
        val curr = state.currPlayer
        val player = currState[curr]

        if (player.round > ROUNDS) {
            state = state.copy(
                currPlayer = (curr + 1) % currState.size,
                legJustCompleted = false
            )
            return state
        }

        val roundScore = scoreRound(player.round, turn)
        val newScore = when {
            roundScore != 0 -> player.score + roundScore
            player.score == 1 -> 1
            else -> player.score / 2
        }

        currState[curr] = player.copy(
            score = newScore,
            round = player.round + 1
        )

        val legFinished = currState.all { it.round > ROUNDS }
        if (!legFinished) {
            state = state.copy(
                playerStates = currState,
                currPlayer = (curr + 1) % currState.size,
                legJustCompleted = false,
                completedLegStats = emptyList(),
            )
            return state
        }

        val winnerIdx = currState.indices.maxByOrNull { currState[it].score } ?: 0
        currState[winnerIdx] = currState[winnerIdx].copy(legsWon = currState[winnerIdx].legsWon + 1)

        val matchWon = currState[winnerIdx].legsWon >= legTarget
        val snapshot = currState.toList()

        val nextStates = if (matchWon) {
            currState
        } else {
            currState.map { it.copy(round = 1, score = 0) }
        }

        state = GameState(
            playerStates = nextStates,
            legTarget = legTarget,
            isFinished = matchWon,
            leg = if (matchWon) state.leg else state.leg + 1,
            currPlayer = (curr + 1) % currState.size,
            legJustCompleted = true,
            completedLegNumber = state.leg,
            completedLegWinnerIndex = winnerIdx,
            completedLegStats = snapshot
        )
        return state
    }

    override fun resetGame() {
        state = GameState(
            playerStates = state.playerStates.map {
                it.copy(
                    round = 1,
                    score = 0,
                    legsWon = 0,
                )
            },
            legTarget = legTarget
        )
    }

    private fun scoreRound(round: Int, turn: Turn): Int {
        return when (round) {
            1 -> turn.scoreNumber(20)
            2 -> turn.scoreDouble()
            3 -> turn.scoreNumber(19)
            4 -> turn.scoreTriple()
            5 -> turn.scoreNumber(18)
            6 -> {
                val colors = turn.darts.mapNotNull { it.getColor() }.toSet()
                if (colors.size == 3) turn.totalScore() else 0
            }
            7 -> turn.scoreNumber(17)
            8 -> {
                val target = targetForLeg(state.leg)
                if (turn.totalScore() == target) target else 0
            }
            9 -> turn.scoreNumber(16)
            10 -> {
                val colors = turn.darts.map { it.getColor() }.toSet()
                if (colors.size == 1 && colors.first() != null) turn.totalScore() else 0
            }
            11 -> turn.scoreNumber(15)
            12 -> turn.scoreNumber(DartThrow.BULL)
            else -> 0
        }
    }

    companion object {
        const val ROUNDS = 12
        private const val MIN_TARGET = 1
        private const val MAX_TARGET = 119

        fun roundDescription(round: Int, target: Int): String = when (round) {
            1 -> "Hit 20"
            2 -> "Hit Double"
            3 -> "Hit 19"
            4 -> "Hit Triple"
            5 -> "Hit 18"
            6 -> "Hit Different Colours"
            7 -> "Hit 17"
            8 -> "Hit $target"
            9 -> "Hit 16"
            10 -> "Hit Same Colour"
            11 -> "Hit 15"
            12 -> "Hit Bull"
            else -> ""
        }
    }
}
