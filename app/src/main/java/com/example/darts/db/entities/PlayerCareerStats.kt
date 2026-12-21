package com.example.darts.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "player_career_stats",
    foreignKeys = [
        ForeignKey(
            entity = Player::class,
            parentColumns = ["idPlayer"],
            childColumns = ["playerId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PlayerCareerStats(
    @PrimaryKey
    val playerId: Int,

    // Match-level
    val matchesPlayed: Int = 0,
    val matchesWon: Int = 0,

    // Leg-level
    val legsPlayed: Int = 0,
    val legsWon: Int = 0,

    // Scoring
    val totalDartsThrown: Int = 0,
    val totalScored: Int = 0,

    // Checkout
    val checkoutsAttempted: Int = 0,
    val checkoutsHit: Int = 0,
    val highestCheckout: Int = 0,

    // Milestones
    val scores180: Int = 0,
    val scores140Plus: Int = 0,
    val scores100Plus: Int = 0,
) {
    // Derived values. Getters without a backing field, so Room doesn't store them as columns
    // and they are always recomputed from the current totals (also after copy()).
    val threeDartAverage: Float
        get() = if (totalDartsThrown > 0) totalScored.toFloat() / totalDartsThrown * 3 else 0f

    val winRatePercent: Float
        get() = if (matchesPlayed > 0) matchesWon * 100f / matchesPlayed else 0f

    val checkoutPercent: Float
        get() = if (checkoutsAttempted > 0) checkoutsHit * 100f / checkoutsAttempted else 0f
}