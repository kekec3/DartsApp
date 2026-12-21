package com.example.darts.engine

/** One visit to the board: up to three darts. */
data class Turn(
    val darts: List<DartThrow> = emptyList()
) {
    fun totalScore(): Int = darts.sumOf { it.score() }

    fun scoreNumber(number: Int): Int = darts.filter { it.value == number }.sumOf { it.score() }

    fun scoreDouble(): Int = darts.filter { it.isDouble() }.sumOf { it.score() }

    fun scoreTriple(): Int = darts.filter { it.isTriple() }.sumOf { it.score() }

    companion object {
        const val DARTS_PER_TURN = 3

        fun padded(darts: List<DartThrow>): Turn =
            Turn(darts + List((DARTS_PER_TURN - darts.size).coerceAtLeast(0)) { DartThrow.MISS })
    }
}
