package com.example.darts.engine

import com.example.darts.db.entities.Player

interface PlayerState {
    val player: Player
    val legsWon: Int
}
