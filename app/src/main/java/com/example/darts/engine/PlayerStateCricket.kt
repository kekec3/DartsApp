package com.example.darts.engine

import com.example.darts.db.entities.Player

data class CricketNumber(
    val marks: Int = 0
)

/** Numbers played in Cricket (25 = bull). */
val CRICKET_NUMBERS: List<Int> = (15..20).toList() + DartThrow.BULL

/** Numbers played in Tactics: Cricket extended down to 10. */
val TACTICS_NUMBERS: List<Int> = (10..20).toList() + DartThrow.BULL

fun emptyCricketBoard(numbers: List<Int> = CRICKET_NUMBERS): Map<Int, CricketNumber> =
    numbers.associateWith { CricketNumber() }

data class PlayerStateCricket(
    override val player: Player,
    val numbers: Map<Int, CricketNumber> = emptyCricketBoard(),
    val score: Int = 0,
    override val legsWon: Int = 0,
    val dartsThrown: Int = 0,
    val legDartsThrown: Int = 0,
    val legMarks: Int = 0,
) : PlayerState {

    val legMpr: Float
        get() = if (legDartsThrown > 0) legMarks.toFloat() / legDartsThrown * Turn.DARTS_PER_TURN else 0f
}
