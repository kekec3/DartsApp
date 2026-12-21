package com.example.darts.db.daos

import androidx.room.*
import com.example.darts.db.entities.PlayerCareerStats
import com.example.darts.db.entities.PlayerLegStats
import kotlinx.coroutines.flow.Flow

@Dao
abstract class StatDao {

    // ── Leg stats ─────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertLegStats(stats: List<PlayerLegStats>)

    @Query("DELETE FROM player_leg_stats WHERE gameId = :gameId AND legNumber = :legNumber")
    abstract suspend fun deleteLegStats(gameId: Int, legNumber: Int)

    /**
     * Writes one leg's rows, replacing any rows already saved for that leg. A leg can be
     * completed more than once when it is undone and replayed.
     */
    @Transaction
    open suspend fun replaceLegStats(gameId: Int, legNumber: Int, stats: List<PlayerLegStats>) {
        deleteLegStats(gameId, legNumber)
        insertLegStats(stats)
    }

    @Query("SELECT * FROM player_leg_stats WHERE gameId = :gameId AND legNumber = :legNumber")
    abstract suspend fun getLegStats(gameId: Int, legNumber: Int): List<PlayerLegStats>

    @Query("SELECT * FROM player_leg_stats WHERE gameId = :gameId ORDER BY legNumber ASC")
    abstract suspend fun getAllLegStatsForGame(gameId: Int): List<PlayerLegStats>

    @Query("""
        SELECT s.* FROM player_leg_stats s
        JOIN games g ON g.idGame = s.gameId
        WHERE s.playerId = :playerId AND LOWER(g.type) = 'x01'
        ORDER BY s.gameId ASC, s.legNumber ASC
    """)
    abstract fun observeX01LegStatsForPlayer(playerId: Int): Flow<List<PlayerLegStats>>

    // ── Career stats ──────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertOrReplaceCareerStats(stats: PlayerCareerStats)

    @Query("SELECT * FROM player_career_stats WHERE playerId = :playerId")
    abstract suspend fun getCareerStats(playerId: Int): PlayerCareerStats?

    @Query("SELECT * FROM player_career_stats WHERE playerId = :playerId")
    abstract fun observeCareerStats(playerId: Int): Flow<PlayerCareerStats?>

    @Transaction
    open suspend fun upsertCareerStats(
        playerId: Int,
        update: (PlayerCareerStats) -> PlayerCareerStats,
    ) {
        val existing = getCareerStats(playerId) ?: PlayerCareerStats(playerId = playerId)
        insertOrReplaceCareerStats(update(existing))
    }

    @Query("SELECT * FROM player_leg_stats WHERE gameId IN (:gameIds)")
    abstract suspend fun getLegStatsForGames(gameIds: List<Int>): List<PlayerLegStats>
}