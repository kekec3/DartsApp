package com.example.darts.db.repositories

import com.example.darts.db.daos.StatDao
import com.example.darts.db.entities.PlayerCareerStats
import com.example.darts.db.entities.PlayerLegStats
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StatRepository @Inject constructor(
    private val statDao: StatDao,
) {
    // ── Leg stats ─────────────────────────────────────────────────────────

    /** Saves the rows of one leg, replacing any rows saved earlier for the same leg. */
    suspend fun saveLegStats(rows: List<PlayerLegStats>): List<PlayerLegStats> {
        rows.groupBy { it.gameId to it.legNumber }.forEach { (key, legRows) ->
            statDao.replaceLegStats(key.first, key.second, legRows)
        }
        return rows
    }

    /** Removes a leg's rows, e.g. when the leg is undone and is in progress again. */
    suspend fun deleteLegStats(gameId: Int, legNumber: Int) =
        statDao.deleteLegStats(gameId, legNumber)

    suspend fun getLegStats(gameId: Int, legNumber: Int): List<PlayerLegStats> =
        statDao.getLegStats(gameId, legNumber)

    suspend fun getMatchStats(gameId: Int): List<PlayerLegStats> =
        statDao.getAllLegStatsForGame(gameId)

    fun observeX01LegStatsForPlayer(playerId: Int): Flow<List<PlayerLegStats>> =
        statDao.observeX01LegStatsForPlayer(playerId)

    // ── Career stats ──────────────────────────────────────────────────────

    /**
     * Adds legs to the players' career totals. When [isMatchEnd] is true, each player is
     * also counted once as having played (and maybe won) the match, however many of their
     * legs are in [legStats].
     */
    suspend fun updateCareerStats(
        legStats: List<PlayerLegStats>,
        isMatchEnd: Boolean,
        matchWinnerId: Int? = null,
    ) {
        val matchCounted = mutableSetOf<Int>()
        legStats.forEach { leg ->
            val countMatch = isMatchEnd && matchCounted.add(leg.playerId)
            val isMatchWinner = countMatch && leg.playerId == matchWinnerId
            statDao.upsertCareerStats(leg.playerId) { existing ->
                existing.copy(
                    matchesPlayed = existing.matchesPlayed + if (countMatch) 1 else 0,
                    matchesWon = existing.matchesWon + if (isMatchWinner) 1 else 0,
                    legsPlayed = existing.legsPlayed + 1,
                    legsWon = existing.legsWon + if (leg.won) 1 else 0,
                    totalDartsThrown = existing.totalDartsThrown + leg.dartsThrown,
                    totalScored = existing.totalScored + leg.totalScored,
                    checkoutsAttempted = existing.checkoutsAttempted + leg.checkoutAttempts,
                    checkoutsHit = existing.checkoutsHit + leg.checkoutsHit,
                    highestCheckout = maxOf(existing.highestCheckout, leg.highestCheckout),
                    scores180 = existing.scores180 + leg.scores180,
                    scores140Plus = existing.scores140Plus + leg.scores140Plus,
                    scores100Plus = existing.scores100Plus + leg.scores100Plus,
                )
            }
        }
    }

    fun observeCareerStats(playerId: Int): Flow<PlayerCareerStats?> =
        statDao.observeCareerStats(playerId)
}