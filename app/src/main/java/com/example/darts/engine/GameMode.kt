package com.example.darts.engine


enum class GameMode(val typeKey: String, val displayName: String) {
    X01("x01", "X01"),
    CRICKET("cricket", "Cricket"),
    TACTICS("tactics", "Tactics"),
    HALVE_IT("halve_it", "Halve It");

    companion object {
        fun fromType(type: String?): GameMode =
            entries.firstOrNull { it.typeKey.equals(type, ignoreCase = true) } ?: X01
    }
}
