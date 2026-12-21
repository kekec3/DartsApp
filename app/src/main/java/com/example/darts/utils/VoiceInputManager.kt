package com.example.darts.utils

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

private const val TAG = "VoiceInputManager"

data class VoiceUiState(
    val status: VoiceStatus = VoiceStatus.IDLE,
    val transcript: String = "",
    val feedback: String = "",
    val isError: Boolean = false,
)

enum class VoiceStatus { IDLE, LISTENING, PROCESSING }

class VoiceInputManager(
    private val context: Context,
    private val parser: CommandParser = CommandParser(),
    private val onCommand: (CommandParser.VoiceCommand) -> Unit,
) {
    var uiState by mutableStateOf(VoiceUiState())
        private set

    private var recognizer: SpeechRecognizer? = null
    private var autoRestart = true
    private val handler = Handler(Looper.getMainLooper())
    private val restartRunnable = Runnable { if (autoRestart) buildAndStart() }

    fun start() {
        autoRestart = true
        handler.removeCallbacks(restartRunnable)
        buildAndStart()
    }

    fun stop() {
        autoRestart = false
        handler.removeCallbacks(restartRunnable)
        recognizer?.stopListening()
        recognizer?.destroy()
        recognizer = null
        uiState = uiState.copy(status = VoiceStatus.IDLE)
    }

    fun destroy() {
        autoRestart = false
        handler.removeCallbacks(restartRunnable)
        recognizer?.destroy()
        recognizer = null
    }

    private fun buildAndStart() {
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(listener)
            startListening(recognizerIntent())
        }
        uiState = uiState.copy(status = VoiceStatus.LISTENING, isError = false)
    }

    private fun recognizerIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)

        val defaultLocale = Locale.getDefault().toString()
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, defaultLocale)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, defaultLocale)

        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 10)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 200L)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            uiState = uiState.copy(status = VoiceStatus.LISTENING, transcript = "")
        }

        override fun onBeginningOfSpeech() {
            uiState = uiState.copy(transcript = "…")
        }

        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}

        override fun onResults(results: Bundle) {
            uiState = uiState.copy(status = VoiceStatus.PROCESSING)

            val candidates = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: emptyList()
            Log.d(TAG, "Recognition candidates: $candidates")

            val heard = candidates.firstOrNull() ?: ""
            val command = parser.parse(candidates)

            val feedback = when (command) {
                is CommandParser.VoiceCommand.Throw -> "${command.dart.displayString()}  →  ${command.dart.score()} pts"
                is CommandParser.VoiceCommand.Undo -> "↩ Undo"
                is CommandParser.VoiceCommand.Submit -> "✓ Submit"
                is CommandParser.VoiceCommand.Unknown -> "? \"$heard\""
            }

            uiState = uiState.copy(
                transcript = heard,
                feedback = feedback,
                isError = command is CommandParser.VoiceCommand.Unknown,
            )

            if (command !is CommandParser.VoiceCommand.Unknown) {
                onCommand(command)
            }

            restartIfNeeded()
        }

        override fun onError(error: Int) {
            // No match / timeout just mean silence: restart quietly without flagging an error.
            val isSilence = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            if (!isSilence) {
                Log.w(TAG, "Speech recognizer error: $error")
                uiState = uiState.copy(isError = true)
            }
            restartIfNeeded()
        }

        override fun onPartialResults(partial: Bundle?) {}

        override fun onEvent(type: Int, params: Bundle?) {}
    }

    private fun restartIfNeeded() {
        if (autoRestart) {
            handler.removeCallbacks(restartRunnable)
            handler.postDelayed(restartRunnable, 500L)
        }
    }
}
