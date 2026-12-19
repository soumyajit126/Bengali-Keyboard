package com.example.banglakeyboard.speech

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * Captures 16 kHz mono PCM16 audio directly from Android microphone APIs,
 * converts frames to normalized float samples [-1f, 1f] for Sherpa-ONNX,
 * and exposes live RMS amplitude for the keyboard soundwave visualizer.
 */
class AudioRecorder(private val context: Context) {

    companion object {
        const val SAMPLE_RATE = 16_000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val CHUNK_SAMPLES = 1_600 // 100 ms chunks at 16 kHz
    }

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    @Volatile
    private var audioRecord: AudioRecord? = null

    fun hasMicrophonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Suspends while recording and delivers normalized float chunks to [onSamples].
     * Stops cleanly when the calling coroutine is cancelled or [stop] is invoked.
     */
    suspend fun recordLoop(
        onSamples: (samples: FloatArray, sampleRate: Int) -> Unit,
        onError: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!hasMicrophonePermission()) {
            onError("Microphone permission is required for offline voice typing.")
            return@withContext
        }

        val minBufBytes = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        if (minBufBytes <= 0) {
            onError("AudioRecord is not supported on this device configuration.")
            return@withContext
        }
        val bufferSizeBytes = maxOf(minBufBytes * 2, CHUNK_SAMPLES * 2 * 4)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSizeBytes
            )
        } catch (se: SecurityException) {
            onError("Microphone access denied by system.")
            return@withContext
        } catch (e: Exception) {
            onError("Unable to open microphone: ${e.message ?: "unknown error"}")
            return@withContext
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            onError("Microphone failed to initialize.")
            return@withContext
        }

        audioRecord = recorder
        val shortBuffer = ShortArray(CHUNK_SAMPLES)
        val floatBuffer = FloatArray(CHUNK_SAMPLES)

        try {
            recorder.startRecording()
            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                onError("Could not start recording audio.")
                return@withContext
            }

            while (currentCoroutineContext().isActive && audioRecord != null) {
                val readCount = recorder.read(shortBuffer, 0, shortBuffer.size)
                if (readCount > 0) {
                    var sumSquares = 0.0
                    for (i in 0 until readCount) {
                        val normalized = shortBuffer[i] / 32768.0f
                        floatBuffer[i] = normalized
                        sumSquares += (normalized * normalized).toDouble()
                    }
                    val rms = sqrt(sumSquares / readCount).toFloat()
                    _amplitude.value = (rms * 4.5f).coerceIn(0f, 1f)

                    val chunk = if (readCount == floatBuffer.size) {
                        floatBuffer.copyOf()
                    } else {
                        floatBuffer.copyOf(readCount)
                    }
                    onSamples(chunk, SAMPLE_RATE)
                } else if (readCount == AudioRecord.ERROR_INVALID_OPERATION ||
                    readCount == AudioRecord.ERROR_BAD_VALUE ||
                    readCount == AudioRecord.ERROR_DEAD_OBJECT
                ) {
                    onError("Audio stream interrupted (code $readCount).")
                    break
                }
            }
        } catch (e: Exception) {
            if (currentCoroutineContext().isActive) {
                onError("Microphone error: ${e.message ?: "unexpected failure"}")
            }
        } finally {
            _amplitude.value = 0f
            releaseRecorder(recorder)
        }
    }

    fun stop() {
        val current = audioRecord
        audioRecord = null
        if (current != null) {
            releaseRecorder(current)
        }
        _amplitude.value = 0f
    }

    private fun releaseRecorder(recorder: AudioRecord) {
        try {
            if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                recorder.stop()
            }
        } catch (_: IllegalStateException) {
            // Already stopped
        }
        try {
            recorder.release()
        } catch (_: Exception) {
            // Safe cleanup
        }
        if (audioRecord === recorder) {
            audioRecord = null
        }
    }
}
