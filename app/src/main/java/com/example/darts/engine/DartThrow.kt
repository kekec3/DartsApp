package com.example.darts.engine

enum class Multiplier(val mul: Int) {
    SINGLE(1),
    DOUBLE(2),
    TRIPLE(3)
}

enum class BoardColor {
    WHITE,
    BLACK,
    GREEN,
    RED
}

data class DartThrow(
    val value: Int,
    val multiplier: Multiplier
) {
    fun score(): Int = value * multiplier.mul

    fun isDouble(): Boolean = !isMiss() && multiplier == Multiplier.DOUBLE

    fun isTriple(): Boolean = !isMiss() && multiplier == Multiplier.TRIPLE

    fun isMiss(): Boolean = value == 0

    fun isBull(): Boolean = value == BULL

    fun getColor(): BoardColor? {
        val isRing = multiplier == Multiplier.DOUBLE || multiplier == Multiplier.TRIPLE
        return when (value) {
            BULL -> if (multiplier == Multiplier.DOUBLE) BoardColor.RED else BoardColor.GREEN
            in BLACK_SECTORS -> if (isRing) BoardColor.RED else BoardColor.BLACK
            in WHITE_SECTORS -> if (isRing) BoardColor.GREEN else BoardColor.WHITE
            else -> null
        }
    }

    fun displayString(): String = when {
        isMiss() -> "Miss"
        isBull() && multiplier == Multiplier.DOUBLE -> "Bull"
        isBull() -> "Outer"
        multiplier == Multiplier.DOUBLE -> "D$value"
        multiplier == Multiplier.TRIPLE -> "T$value"
        else -> "$value"
    }

    fun shortDisplay(): String = when {
        isMiss() -> "0"
        multiplier == Multiplier.DOUBLE -> "D$value"
        multiplier == Multiplier.TRIPLE -> "T$value"
        else -> "$value"
    }

    companion object {
        const val BULL = 25

        val MISS = DartThrow(0, Multiplier.SINGLE)

        private val BLACK_SECTORS = setOf(20, 18, 13, 10, 2, 3, 7, 8, 14, 12)

        private val WHITE_SECTORS = setOf(1, 4, 6, 15, 17, 19, 16, 11, 9, 5)
    }
}
