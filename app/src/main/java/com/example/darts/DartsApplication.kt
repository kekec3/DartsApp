package com.example.darts

import android.app.Application
import com.example.darts.db.repositories.GameRepository
import com.example.darts.di.ApplicationScope
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class DartsApplication : Application() {

    @Inject
    lateinit var gameRepository: GameRepository

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            gameRepository.cleanupUnfinishedGames()
        }
    }
}
