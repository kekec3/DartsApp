package com.example.darts.utils

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "SoundManager"

@Singleton
class SoundManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private var mediaPlayer: MediaPlayer? = null

    fun playScore(score: Int) = play("an_$score")

    fun playGameShot() = play("gsm")

    fun playGameOn() = play("game_on")

    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
    }

    // Resources are looked up by name because there is one file per possible score.
    @SuppressLint("DiscouragedApi")
    private fun play(resName: String) {
        val resId = context.resources.getIdentifier(resName, "raw", context.packageName)
        if (resId == 0) {
            Log.w(TAG, "Sound '$resName' not found")
            return
        }
        release()
        mediaPlayer = MediaPlayer.create(context, resId)?.apply {
            setOnCompletionListener { player ->
                player.release()
                if (mediaPlayer === player) mediaPlayer = null
            }
            start()
        }
    }
}
