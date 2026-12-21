package com.example.darts.engine

abstract class GameEngine<T : PlayerState> {

    var turnHistory: List<Turn> = emptyList()
        private set

    fun submitTurn(turn: Turn): GameState<T> {
        turnHistory = turnHistory + turn
        return processTurn(turn)
    }

    fun undoTurn(): Pair<GameState<T>, Turn> {
        if (turnHistory.isEmpty()) return Pair(getState(), Turn())
        val lastTurn = turnHistory.last()
        turnHistory = turnHistory.dropLast(1)
        resetGame()
        for (turn in turnHistory) {
            processTurn(turn)
        }
        return Pair(getState(), lastTurn)
    }

    abstract fun processTurn(turn: Turn): GameState<T>

    abstract fun getState(): GameState<T>

    abstract fun resetGame()
}
