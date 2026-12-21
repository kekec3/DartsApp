package com.example.darts.engine

import com.example.darts.db.entities.Player

data class PlayerStateSimple(
    override val player: Player,
    val round: Int = 1,
    val score: Int = 0,
    override val legsWon: Int = 0
) : PlayerState