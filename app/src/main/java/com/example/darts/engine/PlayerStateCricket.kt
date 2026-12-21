package com.example.darts.engine

import com.example.darts.db.entities.Player

data class CricketNumber(
    val marks: Int = 0
)

val CRICKET_NUMBERS: List<Int> = listOf(15, 16, 17, 18, 19, 20, DartThrow.BULL)

fun emptyCricketBoard(): Map<Int, CricketNumber> = CRICKET_NUMBERS.associateWith { CricketNumber() }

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
