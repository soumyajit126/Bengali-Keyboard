package com.example.banglakeyboard.speech

import android.content.Context
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Production offline Bengali speech recognition engine backed by Sherpa-ONNX OnlineRecognizer
 * (Streaming Zipformer2 Transducer). Runs 100% locally on CPU with live partial hypotheses
 * and continuous endpointing. Never transmits audio or falls back to online speech APIs.
 */
class SherpaSpeechEngine(
    private val context: Context,
    private val modelManager: SpeechModelManager
) : OfflineSpeechEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val audioRecorder = AudioRecorder(context)
    private val recognizerMutex = Mutex()

    private val _state = MutableStateFlow<SpeechState>(SpeechState.Idle)
    override val state: StateFlow<SpeechState> = _state.asStateFlow()
    override val amplitude: StateFlow<Float> = audioRecorder.amplitude

    @Volatile
    private var recognizer: OnlineRecognizer? = null

    @Volatile
    private var loadedModelDir: String? = null

    @Volatile
    private var activeListeningJob: Job? = null

    private var activeModelSpec: SpeechModelSpec = SpeechModelCatalog.BENGALI_STREAMING_ZIPFORMER

    var autoPunctuation: Boolean = true
    var addTrailingDanda: Boolean = false

    fun setModelSpec(spec: SpeechModelSpec) {
        if (activeModelSpec.id != spec.id) {
            activeModelSpec = spec
            loadedModelDir = null
        }
    }

    override fun isReadyToListen(): Boolean {
        return audioRecorder.hasMicrophonePermission() &&
            (modelManager.getInstalledModelDir(activeModelSpec) != null ||
                modelManager.hasBundledModelInAssets(activeModelSpec))
    }

    private suspend fun ensureRecognizerLoaded(): Result<OnlineRecognizer> = recognizerMutex.withLock {
        val modelDir = modelManager.getInstalledModelDir(activeModelSpec)
            ?: modelManager.ensureBundledExtractedIfNeeded(activeModelSpec)
            ?: return@withLock Result.failure(ModelNotInstalledException(activeModelSpec.displayName))

        val current = recognizer
        if (current != null && loadedModelDir == modelDir.absolutePath) {
            return@withLock Result.success(current)
        }

        // Release stale recognizer if model changed
        current?.let { runCatching { it.release() } }
        recognizer = null

        return@withLock withContext(Dispatchers.Default) {
            try {
                val encoderFile = File(modelDir, "encoder.onnx")
                val decoderFile = File(modelDir, "decoder.onnx")
                val joinerFile = File(modelDir, "joiner.onnx")
                val tokensFile = File(modelDir, "tokens.txt")
                val bpeFile = activeModelSpec.optionalBpeFile?.let { File(modelDir, it) }
                    ?.takeIf { it.isFile && it.length() > 0L }

                val numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

                val transducerConfig = OnlineTransducerModelConfig(
                    encoder = encoderFile.absolutePath,
                    decoder = decoderFile.absolutePath,
                    joiner = joinerFile.absolutePath
                )

                val modelConfig = OnlineModelConfig(
                    transducer = transducerConfig,
                    tokens = tokensFile.absolutePath,
                    numThreads = numThreads,
                    debug = false,
                    provider = "cpu",
                    modelType = "zipformer2",
                    modelingUnit = if (bpeFile != null) "bpe" else "",
                    bpeVocab = bpeFile?.absolutePath ?: ""
                )

                val featConfig = FeatureConfig(
                    sampleRate = AudioRecorder.SAMPLE_RATE,
                    featureDim = 80
                )

                val config = OnlineRecognizerConfig(
                    featConfig = featConfig,
                    modelConfig = modelConfig
                )

                val created = OnlineRecognizer(assetManager = null, config = config)
                recognizer = created
                loadedModelDir = modelDir.absolutePath
                Result.success(created)
            } catch (ule: UnsatisfiedLinkError) {
                Result.failure(
                    IllegalStateException(
                        "Sherpa-ONNX native library is unavailable for this device ABI (${android.os.Build.SUPPORTED_ABIS.joinToString()})."
                    )
                )
            } catch (t: Throwable) {
                Result.failure(
                    IllegalStateException("Failed to initialize offline Bengali model: ${t.message ?: "unknown error"}")
                )
            }
        }
    }

    override suspend fun startListening(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit
    ) {
        if (!audioRecorder.hasMicrophonePermission()) {
            _state.value = SpeechState.PermissionRequired
            return
        }

        stopListening()
        _state.value = SpeechState.LoadingModel

        val loaded = ensureRecognizerLoaded()
        val activeRecognizer = loaded.getOrElse { error ->
            _state.value = if (error is ModelNotInstalledException) {
                SpeechState.ModelMissing(error.modelName)
            } else {
                SpeechState.Error(error.message ?: "Could not load offline speech engine.")
            }
            return
        }

        val stream = try {
            activeRecognizer.createStream()
        } catch (t: Throwable) {
            _state.value = SpeechState.Error("Failed to create audio recognition stream: ${t.message}")
            return
        }

        val committedSegments = StringBuilder()
        var lastPartial = ""
        _state.value = SpeechState.Listening("")

        val currentJob = kotlinx.coroutines.currentCoroutineContext()[Job]
        activeListeningJob = currentJob
        var recordingError: String? = null

        withContext(Dispatchers.IO) {
            try {
                audioRecorder.recordLoop(
                    onSamples = { samples, sampleRate ->
                        stream.acceptWaveform(samples, sampleRate)
                        while (activeRecognizer.isReady(stream)) {
                            activeRecognizer.decode(stream)
                        }
                        val currentText = activeRecognizer.getResult(stream).text
                        val formattedCurrent = BengaliTextPostProcessor.formatPartial(currentText)

                        if (activeRecognizer.isEndpoint(stream)) {
                            if (formattedCurrent.isNotBlank()) {
                                val finalSeg = BengaliTextPostProcessor.formatFinal(
                                    raw = formattedCurrent,
                                    autoPunctuation = autoPunctuation,
                                    addTrailingDanda = addTrailingDanda
                                )
                                if (finalSeg.isNotEmpty()) {
                                    if (committedSegments.isNotEmpty()) committedSegments.append(' ')
                                    committedSegments.append(finalSeg)
                                    onFinalResult(finalSeg)
                                }
                                lastPartial = ""
                                _state.value = SpeechState.Listening("")
                            }
                            activeRecognizer.reset(stream)
                        } else if (formattedCurrent != lastPartial) {
                            lastPartial = formattedCurrent
                            _state.value = SpeechState.Listening(formattedCurrent)
                            onPartialResult(formattedCurrent)
                        }
                    },
                    onError = { err ->
                        recordingError = err
                    }
                )
            } catch (_: CancellationException) {
                // Clean stop requested by user
            } finally {
                _state.value = SpeechState.Processing
                try {
                    stream.inputFinished()
                    while (activeRecognizer.isReady(stream)) {
                        activeRecognizer.decode(stream)
                    }
                    val tail = activeRecognizer.getResult(stream).text
                    val finalTail = BengaliTextPostProcessor.formatFinal(
                        raw = tail,
                        autoPunctuation = autoPunctuation,
                        addTrailingDanda = addTrailingDanda
                    )
                    if (finalTail.isNotEmpty()) {
                        onFinalResult(finalTail)
                        _state.value = SpeechState.FinalResult(finalTail)
                    } else if (recordingError != null) {
                        _state.value = SpeechState.Error(recordingError!!)
                    } else {
                        _state.value = SpeechState.Idle
                    }
                } catch (_: Throwable) {
                    _state.value = if (recordingError != null) {
                        SpeechState.Error(recordingError!!)
                    } else {
                        SpeechState.Idle
                    }
                } finally {
                    if (activeListeningJob === currentJob) {
                        activeListeningJob = null
                    }
                    runCatching { stream.release() }
                }
            }
        }
    }

    override fun stopListening() {
        audioRecorder.stop()
        activeListeningJob?.cancel()
        activeListeningJob = null
    }

    override fun release() {
        stopListening()
        recognizer?.let { runCatching { it.release() } }
        recognizer = null
        loadedModelDir = null
        _state.value = SpeechState.Idle
    }

    private class ModelNotInstalledException(val modelName: String) : Exception("Model not installed: $modelName")
}
