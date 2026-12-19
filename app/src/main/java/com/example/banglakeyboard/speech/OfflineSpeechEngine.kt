package com.example.banglakeyboard.speech

import kotlinx.coroutines.flow.StateFlow

sealed interface SpeechState {
    data object Idle : SpeechState
    data object LoadingModel : SpeechState
    data class Listening(val partialText: String) : SpeechState
    data object Processing : SpeechState
    data class FinalResult(val text: String) : SpeechState
    data class ModelMissing(val modelName: String) : SpeechState
    data object PermissionRequired : SpeechState
    data class Error(val message: String) : SpeechState
}

/**
 * Abstraction for strictly local, offline Bengali speech-to-text recognition.
 * Never falls back silently to online cloud recognition services.
 */
interface OfflineSpeechEngine {
    val state: StateFlow<SpeechState>
    val amplitude: StateFlow<Float>

    fun isReadyToListen(): Boolean
    suspend fun startListening(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit
    )
    fun stopListening()
    fun release()
}
