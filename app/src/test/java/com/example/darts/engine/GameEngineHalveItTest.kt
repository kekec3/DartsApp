package com.example.darts.engine

import com.example.darts.db.entities.Player
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class GameEngineHalveItTest {

    private val players = listOf(
        PlayerStateSimple(Player(1, "Alice")),
        PlayerStateSimple(Player(2, "Bob")),
    )

    private fun dart(value: Int, multiplier: Multiplier = Multiplier.SINGLE) = DartThrow(value, multiplier)

    /** Plays both players through rounds 1..[rounds] throwing [turn] every time. */
    private fun GameEngineHalveIt.playRounds(rounds: Int, turn: Turn) {
        repeat(rounds * 2) { submitTurn(turn) }
    }

    @Test
    fun `round 8 target survives undo`() {
        val engine = GameEngineHalveIt(players, random = Random(42))
        val target = engine.getTarget()

        engine.submitTurn(Turn(listOf(dart(20))))
        engine.undoTurn()

        assertEquals(target, engine.getTarget())
    }

    @Test
    fun `missing a round halves the score`() {
        val engine = GameEngineHalveIt(players)
        engine.submitTurn(Turn(listOf(dart(20), dart(20), dart(20)))) // Alice: 60
        engine.submitTurn(Turn.padded(emptyList()))                    // Bob: 0
        engine.submitTurn(Turn.padded(emptyList()))                    // Alice misses round 2

        assertEquals(30, engine.getState().playerStates[0].score)
    }

    @Test
    fun `colour round ignores misses`() {
        val engine = GameEngineHalveIt(players)
        engine.playRounds(5, Turn(listOf(dart(20, Multiplier.TRIPLE))))
        val before = engine.getState().playerStates[0].score

        // Round 6 needs three different colours; a miss has no colour, so this scores nothing.
        engine.submitTurn(Turn(listOf(dart(20, Multiplier.DOUBLE), dart(25), DartThrow.MISS)))

        assertEquals(before / 2, engine.getState().playerStates[0].score)
    }

    @Test
    fun `colour round scores three different colours`() {
        val engine = GameEngineHalveIt(players)
        engine.playRounds(5, Turn(listOf(dart(20, Multiplier.TRIPLE))))
        val before = engine.getState().playerStates[0].score

        // red (D20), green (outer bull), black (single 20)
        engine.submitTurn(Turn(listOf(dart(20, Multiplier.DOUBLE), dart(25), dart(20))))

        assertEquals(before + 40 + 25 + 20, engine.getState().playerStates[0].score)
    }
}
