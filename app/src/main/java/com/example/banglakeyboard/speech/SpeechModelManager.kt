package com.example.banglakeyboard.speech

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Manages offline Sherpa-ONNX Bengali ASR model lifecycle:
 * - Detects optional APK-bundled models in assets/speech_models/<extractedDirName>/
 * - Downloads verified .tar.bz2 archive over OkHttp with progress reporting
 * - Extracts securely (path-traversal protected) via Apache Commons Compress
 * - Verifies all required ONNX/token files are present and non-empty
 * - Deletes installed model files to free device storage
 */
class SpeechModelManager(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val modelsRootDir: File
        get() = File(context.filesDir, "speech_models").apply { mkdirs() }

    private val _states = MutableStateFlow<Map<String, ModelInstallState>>(emptyMap())
    val states: StateFlow<Map<String, ModelInstallState>> = _states.asStateFlow()

    private val activeJobs = mutableMapOf<String, Job>()

    init {
        refreshAllStates()
    }

    fun refreshAllStates() {
        val updated = mutableMapOf<String, ModelInstallState>()
        for (spec in SpeechModelCatalog.ALL_MODELS) {
            // Preserve in-flight download/extraction states
            val existing = _states.value[spec.id]
            if (existing is ModelInstallState.Downloading || existing is ModelInstallState.Extracting) {
                updated[spec.id] = existing
                continue
            }
            updated[spec.id] = inspectModelOnDisk(spec)
        }
        _states.value = updated
    }

    fun getInstalledModelDir(spec: SpeechModelSpec = SpeechModelCatalog.BENGALI_STREAMING_ZIPFORMER): File? {
        val dir = File(modelsRootDir, spec.extractedDirName)
        return if (hasValidModelFiles(dir, spec)) dir else null
    }

    fun hasBundledModelInAssets(spec: SpeechModelSpec): Boolean {
        return try {
            val entries = context.assets.list("speech_models/${spec.extractedDirName}") ?: return false
            spec.requiredFiles.all { required -> entries.contains(required) }
        } catch (_: Exception) {
            false
        }
    }

    private fun inspectModelOnDisk(spec: SpeechModelSpec): ModelInstallState {
        val dir = File(modelsRootDir, spec.extractedDirName)
        if (hasValidModelFiles(dir, spec)) {
            return ModelInstallState.Installed(
                directoryPath = dir.absolutePath,
                sizeBytes = computeDirectorySize(dir),
                source = InstallSource.DOWNLOADED
            )
        }
        if (hasBundledModelInAssets(spec)) {
            return ModelInstallState.Installed(
                directoryPath = "assets://speech_models/${spec.extractedDirName}",
                sizeBytes = spec.approxSizeMb.toLong() * 1024L * 1024L,
                source = InstallSource.BUNDLED
            )
        }
        return ModelInstallState.NotInstalled
    }

    /**
     * Copies a bundled model from APK assets to internal filesDir if present, so Sherpa-ONNX
     * can load it from direct filesystem paths.
     */
    suspend fun ensureBundledExtractedIfNeeded(spec: SpeechModelSpec): File? = withContext(Dispatchers.IO) {
        getInstalledModelDir(spec)?.let { return@withContext it }
        if (!hasBundledModelInAssets(spec)) return@withContext null

        val targetDir = File(modelsRootDir, spec.extractedDirName).apply { mkdirs() }
        val assetBase = "speech_models/${spec.extractedDirName}"
        val assetList = context.assets.list(assetBase) ?: return@withContext null
        for (name in assetList) {
            val outFile = File(targetDir, name)
            context.assets.open("$assetBase/$name").use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
        }
        refreshAllStates()
        if (hasValidModelFiles(targetDir, spec)) targetDir else null
    }

    fun startDownload(spec: SpeechModelSpec = SpeechModelCatalog.BENGALI_STREAMING_ZIPFORMER) {
        if (activeJobs[spec.id]?.isActive == true) return
        val job = scope.launch {
            downloadAndExtract(spec)
        }
        activeJobs[spec.id] = job
    }

    fun cancelDownload(specId: String) {
        activeJobs[specId]?.cancel()
        activeJobs.remove(specId)
        val spec = SpeechModelCatalog.findById(specId)
        cleanupTempFiles(spec)
        setState(specId, inspectModelOnDisk(spec))
    }

    suspend fun deleteModel(spec: SpeechModelSpec) = withContext(Dispatchers.IO) {
        cancelDownload(spec.id)
        val dir = File(modelsRootDir, spec.extractedDirName)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        cleanupTempFiles(spec)
        setState(spec.id, inspectModelOnDisk(spec))
    }

    private suspend fun downloadAndExtract(spec: SpeechModelSpec) {
        val tempArchive = File(context.cacheDir, "${spec.id}.tar.bz2.part")
        val tempExtractDir = File(modelsRootDir, "${spec.extractedDirName}.extracting")
        val finalDir = File(modelsRootDir, spec.extractedDirName)

        try {
            setState(spec.id, ModelInstallState.Downloading(0f, 0L, spec.approxSizeMb.toLong() * 1024L * 1024L))

            val request = Request.Builder()
                .url(spec.downloadUrl)
                .header("User-Agent", "SoumyajitKhanKeyboard-Android/1.0")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    setState(spec.id, ModelInstallState.Error("Download failed (HTTP ${response.code}). Check internet and retry."))
                    return
                }
                val body = response.body ?: run {
                    setState(spec.id, ModelInstallState.Error("Empty response from model release server."))
                    return
                }
                val totalBytes = body.contentLength().takeIf { it > 0 }
                    ?: (spec.approxSizeMb.toLong() * 1024L * 1024L)

                var downloaded = 0L
                var lastReportTime = 0L
                body.byteStream().use { input ->
                    FileOutputStream(tempArchive).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (scope.isActive) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportTime > 120L || downloaded >= totalBytes) {
                                lastReportTime = now
                                val progress = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
                                setState(spec.id, ModelInstallState.Downloading(progress, downloaded, totalBytes))
                            }
                        }
                    }
                }
            }

            if (tempExtractDir.exists()) tempExtractDir.deleteRecursively()
            tempExtractDir.mkdirs()

            setState(spec.id, ModelInstallState.Extracting("Unpacking model archive..."))
            extractTarBz2(tempArchive, tempExtractDir, spec.id)

            // Archives typically contain a single top-level directory matching spec.extractedDirName
            val candidateDir = File(tempExtractDir, spec.extractedDirName).takeIf { it.isDirectory }
                ?: tempExtractDir.listFiles()?.firstOrNull { it.isDirectory && hasValidModelFiles(it, spec) }
                ?: tempExtractDir

            if (!hasValidModelFiles(candidateDir, spec)) {
                tempExtractDir.deleteRecursively()
                tempArchive.delete()
                setState(spec.id, ModelInstallState.Error("Downloaded archive is missing required ONNX model files."))
                return
            }

            if (finalDir.exists()) finalDir.deleteRecursively()
            val moved = candidateDir.renameTo(finalDir)
            if (!moved) {
                candidateDir.copyRecursively(finalDir, overwrite = true)
            }
            tempExtractDir.deleteRecursively()
            tempArchive.delete()

            val sizeBytes = computeDirectorySize(finalDir)
            setState(
                spec.id,
                ModelInstallState.Installed(
                    directoryPath = finalDir.absolutePath,
                    sizeBytes = sizeBytes,
                    source = InstallSource.DOWNLOADED
                )
            )
        } catch (ce: CancellationException) {
            cleanupTempFiles(spec)
            setState(spec.id, inspectModelOnDisk(spec))
            throw ce
        } catch (e: Exception) {
            cleanupTempFiles(spec)
            setState(
                spec.id,
                ModelInstallState.Error("Could not install model: ${e.message ?: "network or storage error"}")
            )
        } finally {
            activeJobs.remove(spec.id)
        }
    }

    private fun extractTarBz2(archive: File, destDir: File, specId: String) {
        val canonicalDest = destDir.canonicalPath + File.separator
        BufferedInputStream(FileInputStream(archive), 64 * 1024).use { bis ->
            BZip2CompressorInputStream(bis).use { bzis ->
                TarArchiveInputStream(bzis).use { tis ->
                    var entry = tis.nextEntry
                    val buffer = ByteArray(32 * 1024)
                    while (entry != null) {
                        val outFile = File(destDir, entry.name)
                        // Guard against Zip/Tar path traversal
                        if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                            throw SecurityException("Blocked unsafe archive entry: ${entry.name}")
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            setState(specId, ModelInstallState.Extracting(outFile.name))
                            FileOutputStream(outFile).use { fos ->
                                while (true) {
                                    val count = tis.read(buffer)
                                    if (count == -1) break
                                    fos.write(buffer, 0, count)
                                }
                            }
                        }
                        entry = tis.nextEntry
                    }
                }
            }
        }
    }

    private fun cleanupTempFiles(spec: SpeechModelSpec) {
        runCatching { File(context.cacheDir, "${spec.id}.tar.bz2.part").delete() }
        runCatching { File(modelsRootDir, "${spec.extractedDirName}.extracting").deleteRecursively() }
    }

    private fun hasValidModelFiles(dir: File, spec: SpeechModelSpec): Boolean {
        if (!dir.isDirectory) return false
        return spec.requiredFiles.all { filename ->
            val file = File(dir, filename)
            file.isFile && file.length() > 1024L
        }
    }

    private fun computeDirectorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun setState(id: String, state: ModelInstallState) {
        _states.value = _states.value.toMutableMap().apply { put(id, state) }
    }
}
