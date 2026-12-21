package com.example.darts.engine

/** Cricket rules; with [boardNumbers] = [TACTICS_NUMBERS] this plays Tactics. */
class GameEngineCricket(
    players: List<PlayerStateCricket>,
    val cutThroat: Boolean = false,
    val targetLegs: Int = 3,
    val boardNumbers: List<Int> = CRICKET_NUMBERS,
) : GameEngine<PlayerStateCricket>() {

    private var state = GameState(
        playerStates = players.map { it.copy(numbers = emptyCricketBoard(boardNumbers)) },
        legTarget = targetLegs,
    )

    override fun getState(): GameState<PlayerStateCricket> = state

    /** Whether [darts], thrown by the current player, would win the leg. Changes nothing. */
    fun wouldWinLeg(darts: List<DartThrow>): Boolean {
        if (state.isFinished) return false
        return isLegWon(applyDarts(darts), state.currPlayer)
    }

    override fun processTurn(turn: Turn): GameState<PlayerStateCricket> {
        if (state.isFinished) return state

        val curr = state.currPlayer
        val newPlayerStates = applyDarts(turn.darts).toMutableList()
        val legFinished = isLegWon(newPlayerStates, curr)

        if (!legFinished) {
            state = state.copy(
                playerStates = newPlayerStates,
                currPlayer = (curr + 1) % newPlayerStates.size,
                legJustCompleted = false,
                completedLegStats = emptyList(),
            )
            return state
        }

        newPlayerStates[curr] = newPlayerStates[curr].copy(
            legsWon = newPlayerStates[curr].legsWon + 1,
        )

        val matchWon = newPlayerStates[curr].legsWon >= targetLegs

        val snapshot = newPlayerStates.toList()

        val nextStates = if (matchWon) {
            newPlayerStates
        } else {
            newPlayerStates.map { it.resetForNewLeg() }
        }

        state = GameState(
            playerStates = nextStates,
            legTarget = targetLegs,
            isFinished = matchWon,
            leg = if (matchWon) state.leg else state.leg + 1,
            currPlayer = (curr + 1) % newPlayerStates.size,
            legJustCompleted = true,
            completedLegNumber = state.leg,
            completedLegWinnerIndex = curr,
            completedLegStats = snapshot,
        )

        return state
    }

    override fun resetGame() {
        state = GameState(
            playerStates = state.playerStates.map {
                it.resetForNewLeg().copy(legsWon = 0, dartsThrown = 0)
            },
            legTarget = targetLegs,
        )
    }

    /** The players' states after the current player throws [darts]. */
    private fun applyDarts(darts: List<DartThrow>): List<PlayerStateCricket> {
        val curr = state.currPlayer
        var newPlayerStates = state.playerStates.toMutableList()

        for (dart in darts) {
            val number = dart.value

            newPlayerStates[curr] = newPlayerStates[curr].copy(
                dartsThrown = newPlayerStates[curr].dartsThrown + 1,
                legDartsThrown = newPlayerStates[curr].legDartsThrown + 1,
            )

            if (number !in newPlayerStates[curr].numbers) continue

            val hits = newPlayerStates[curr].numbers[number]?.marks ?: 0
            val newHits = hits + dart.multiplier.mul

            val anyOtherPlayerNotClosed = newPlayerStates.indices.any { index ->
                (index != curr) && ((newPlayerStates[index].numbers[number]?.marks ?: 0) < 3)
            }

            val overflow = (newHits - 3).coerceAtLeast(0)
            val scoringMarks = if (anyOtherPlayerNotClosed) overflow else 0
            val closingMarks = newHits.coerceAtMost(3) - hits

            if (scoringMarks > 0) {
                val points = scoringMarks * number
                if (cutThroat) {
                    newPlayerStates = newPlayerStates.mapIndexed { index, playerState ->
                        if ((index != curr) && ((playerState.numbers[number]?.marks ?: 0) < 3)) {
                            playerState.copy(score = playerState.score + points)
                        } else {
                            playerState
                        }
                    }.toMutableList()
                } else {
                    newPlayerStates[curr] = newPlayerStates[curr].copy(
                        score = newPlayerStates[curr].score + points,
                    )
                }
            }

            newPlayerStates[curr] = newPlayerStates[curr].copy(
                numbers = newPlayerStates[curr].numbers + (number to CricketNumber(newHits.coerceAtMost(3))),
                legMarks = newPlayerStates[curr].legMarks + closingMarks, // scoring marks are not counted
            )
        }
        return newPlayerStates
    }

    /** All numbers closed by [curr], and no opponent ahead on points (behind, in cut-throat). */
    private fun isLegWon(players: List<PlayerStateCricket>, curr: Int): Boolean {
        val currScore = players[curr].score
        val currHasClosedAll = players[curr].numbers.values.all { it.marks >= 3 }
        return currHasClosedAll && if (cutThroat) {
            players.all { it.score >= currScore } // lowest score wins
        } else {
            players.all { it.score <= currScore } // highest score wins
        }
    }

    private fun PlayerStateCricket.resetForNewLeg() = copy(
        numbers = emptyCricketBoard(boardNumbers),
        score = 0,
        legDartsThrown = 0,
        legMarks = 0,
    )
}
