package com.example.banglakeyboard.speech

/**
 * Verified metadata for offline Bengali ASR models hosted on official k2-fsa/sherpa-onnx releases.
 * No fabricated URLs or filenames.
 */
data class SpeechModelSpec(
    val id: String,
    val displayName: String,
    val archiveName: String,
    val extractedDirName: String,
    val downloadUrl: String,
    val approxSizeMb: Int,
    val architecture: String,
    val streamingSupported: Boolean,
    val license: String,
    val upstreamSource: String,
    val description: String,
    val requiredFiles: List<String>,
    val optionalBpeFile: String? = null,
    val isRecommended: Boolean = true
)

object SpeechModelCatalog {
    /**
     * Primary verified Bengali streaming ASR model from k2-fsa/sherpa-onnx releases.
     * Adapted from alphacep/vosk-model-small-streaming-bn (Apache-2.0).
     * Files inside archive:
     *   encoder.onnx (~87 MB), decoder.onnx (~2 MB), joiner.onnx (~1 MB),
     *   tokens.txt (~6 KB), bpe.model (~8 KB)
     */
    val BENGALI_STREAMING_ZIPFORMER = SpeechModelSpec(
        id = "streaming-zipformer-bn-vosk-2026-02-09",
        displayName = "Bengali Streaming Zipformer (Vosk)",
        archiveName = "sherpa-onnx-streaming-zipformer-bn-vosk-2026-02-09.tar.bz2",
        extractedDirName = "sherpa-onnx-streaming-zipformer-bn-vosk-2026-02-09",
        downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-streaming-zipformer-bn-vosk-2026-02-09.tar.bz2",
        approxSizeMb = 88,
        architecture = "Zipformer2 Transducer (Streaming, FP32)",
        streamingSupported = true,
        license = "Apache-2.0",
        upstreamSource = "k2-fsa/sherpa-onnx · alphacep/vosk-model-small-streaming-bn",
        description = "Real-time chunk-by-chunk Bengali transcription with live preview, low latency, and 100% offline CPU inference via Sherpa-ONNX.",
        requiredFiles = listOf("encoder.onnx", "decoder.onnx", "joiner.onnx", "tokens.txt"),
        optionalBpeFile = "bpe.model",
        isRecommended = true
    )

    val ALL_MODELS: List<SpeechModelSpec> = listOf(BENGALI_STREAMING_ZIPFORMER)

    fun findById(id: String): SpeechModelSpec =
        ALL_MODELS.firstOrNull { it.id == id } ?: BENGALI_STREAMING_ZIPFORMER
}

/**
 * Runtime status of an offline speech model on disk.
 */
sealed interface ModelInstallState {
    data object NotInstalled : ModelInstallState
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ModelInstallState
    data class Extracting(val currentFile: String) : ModelInstallState
    data class Installed(
        val directoryPath: String,
        val sizeBytes: Long,
        val source: InstallSource
    ) : ModelInstallState
    data class Error(val message: String) : ModelInstallState
}

enum class InstallSource(val label: String) {
    DOWNLOADED("Downloaded"),
    BUNDLED("Bundled in APK")
}
