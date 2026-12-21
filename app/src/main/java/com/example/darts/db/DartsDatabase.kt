package com.example.darts.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.darts.db.daos.StatDao
import com.example.darts.db.daos.BattleDAO
import com.example.darts.db.daos.GameDAO
import com.example.darts.db.daos.MomentDAO
import com.example.darts.db.daos.ParticipateDAO
import com.example.darts.db.daos.PlayerDAO
import com.example.darts.db.entities.Battle
import com.example.darts.db.entities.Game
import com.example.darts.db.entities.Moment
import com.example.darts.db.entities.Participate
import com.example.darts.db.entities.Player
import com.example.darts.db.entities.PlayerCareerStats
import com.example.darts.db.entities.PlayerLegStats

@Database(
    entities = [
        Player::class, Game::class, Participate::class, Moment::class, Battle::class,
        PlayerLegStats::class, PlayerCareerStats::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class DartsDatabase : RoomDatabase() {

    abstract fun playerDao(): PlayerDAO
    abstract fun gameDao(): GameDAO
    abstract fun participateDao(): ParticipateDAO
    abstract fun momentDao(): MomentDAO
    abstract fun battleDao(): BattleDAO
    abstract fun statDao(): StatDao

    companion object {

        @Volatile
        private var instance: DartsDatabase? = null

        fun getDatabase(context: Context): DartsDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DartsDatabase::class.java,
                    "dartsDatabase"
                ).fallbackToDestructiveMigration(false).build().also { instance = it }
            }
        }
    }
}