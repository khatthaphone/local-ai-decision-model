package com.example.data

import android.content.Context
import android.os.SystemClock
import com.google.mediapipe.tasks.decision.BooleanResult
import com.google.mediapipe.tasks.decision.ChoiceQuestion
import com.google.mediapipe.tasks.decision.ChoiceResult
import com.google.mediapipe.tasks.decision.DecisionContext
import com.google.mediapipe.tasks.decision.DecisionMaker
import com.google.mediapipe.tasks.decision.DecisionMakerDelegate
import com.google.mediapipe.tasks.decision.DecisionMakerOptions
import com.google.mediapipe.tasks.decision.ScoreQuestion
import com.google.mediapipe.tasks.decision.ScoreResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface ModelState {
    data object Checking : ModelState
    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : ModelState {
        val progress: Float?
            get() = if (totalBytes > 0L) {
                (bytesDownloaded.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
            } else {
                null
            }
    }
    data object Loading : ModelState
    data object Ready : ModelState
    data class Error(
        val message: String,
        val isDownloadError: Boolean
    ) : ModelState
}

data class TimedResult<T>(
    val value: T,
    val inferenceMs: Long
)

class ModelManager(context: Context) {

    companion object {
        const val MODEL_URL =
            "https://huggingface.co/litert-community/embeddinggemma-2-text-vision-440m-litert-lm/resolve/main/embeddinggemma-2-text-vision-440m.litertlm"
        private const val MODEL_FILENAME = "embeddinggemma-2-text-vision-440m.litertlm"
        private const val MIN_VALID_MODEL_BYTES = 10L * 1024L * 1024L // 10 MB sanity floor
    }

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inferenceMutex = Mutex()
    private val initMutex = Mutex()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val modelsDir: File
        get() = File(appContext.filesDir, "models").apply { mkdirs() }

    private val modelFile: File
        get() = File(modelsDir, MODEL_FILENAME)

    private val partFile: File
        get() = File(modelsDir, "$MODEL_FILENAME.part")

    @Volatile
    private var decisionMaker: DecisionMaker? = null
    private var activeInitJob: Job? = null

    private val _modelState = MutableStateFlow<ModelState>(ModelState.Checking)
    val modelState: StateFlow<ModelState> = _modelState.asStateFlow()

    fun ensureModelReady() {
        if (decisionMaker != null && _modelState.value is ModelState.Ready) return
        if (activeInitJob?.isActive == true) return

        activeInitJob = scope.launch {
            initMutex.withLock {
                if (decisionMaker != null) {
                    _modelState.value = ModelState.Ready
                    return@withLock
                }

                _modelState.value = ModelState.Checking

                // 1. Download if model file is missing or incomplete
                if (!modelFile.exists() || modelFile.length() < MIN_VALID_MODEL_BYTES) {
                    if (modelFile.exists()) {
                        modelFile.delete()
                    }
                    try {
                        downloadModelFile()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _modelState.value = ModelState.Error(
                            message = e.message ?: "Failed to download on-device model. Check connection and retry.",
                            isDownloadError = true
                        )
                        return@withLock
                    }
                }

                // 2. Load DecisionMaker once off the main thread
                _modelState.value = ModelState.Loading
                try {
                    val loaded = loadDecisionMaker(modelFile.absolutePath)
                    decisionMaker = loaded
                    _modelState.value = ModelState.Ready
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    _modelState.value = ModelState.Error(
                        message = "Failed to load model: ${e.message ?: e.javaClass.simpleName}",
                        isDownloadError = false
                    )
                }
            }
        }
    }

    fun retry() {
        activeInitJob?.cancel()
        activeInitJob = null
        ensureModelReady()
    }

    private suspend fun downloadModelFile() = withContext(Dispatchers.IO) {
        _modelState.value = ModelState.Downloading(bytesDownloaded = 0L, totalBytes = -1L)

        val request = Request.Builder()
            .url(MODEL_URL)
            .header("User-Agent", "DecideOffline-Android/1.0")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Download failed (HTTP ${response.code}). Please retry.")
            }

            val body = response.body ?: throw IOException("Empty response body from model host.")
            val totalBytes = body.contentLength()

            if (partFile.exists()) {
                partFile.delete()
            }

            var downloaded = 0L
            var lastEmitTime = 0L

            body.byteStream().use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (!isActive) throw CancellationException("Download cancelled")
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = SystemClock.elapsedRealtime()
                        if (now - lastEmitTime >= 100L || (totalBytes > 0L && downloaded >= totalBytes)) {
                            lastEmitTime = now
                            _modelState.value = ModelState.Downloading(
                                bytesDownloaded = downloaded,
                                totalBytes = totalBytes
                            )
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded < MIN_VALID_MODEL_BYTES) {
                partFile.delete()
                throw IOException("Downloaded file was incomplete (${downloaded / 1024} KB). Please retry.")
            }

            if (modelFile.exists()) {
                modelFile.delete()
            }
            if (!partFile.renameTo(modelFile)) {
                throw IOException("Could not save downloaded model to app storage.")
            }
        }
    }

    private fun loadDecisionMaker(path: String): DecisionMaker {
        return try {
            DecisionMaker.createFromFile(appContext, path)
        } catch (_: Throwable) {
            val cpuOptions = DecisionMakerOptions(
                modelPath = path,
                delegate = DecisionMakerDelegate.CPU
            )
            DecisionMaker.createFromOptions(appContext, cpuOptions)
        }
    }

    private fun requireReadyMaker(): DecisionMaker {
        return decisionMaker ?: throw IllegalStateException(
            "Model is not ready yet. Wait for initialization to complete."
        )
    }

    suspend fun evaluateChoice(
        text: String,
        question: ChoiceQuestion
    ): TimedResult<ChoiceResult> = withContext(Dispatchers.Default) {
        inferenceMutex.withLock {
            val maker = requireReadyMaker()
            val start = SystemClock.elapsedRealtime()
            val result = maker.evaluate(text, question)
            val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            TimedResult(result, elapsed)
        }
    }

    suspend fun evaluateScore(
        text: String,
        question: ScoreQuestion
    ): TimedResult<ScoreResult> = withContext(Dispatchers.Default) {
        inferenceMutex.withLock {
            val maker = requireReadyMaker()
            val start = SystemClock.elapsedRealtime()
            val result = maker.evaluate(text, question)
            val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            TimedResult(result, elapsed)
        }
    }

    suspend fun evaluateScoreBatch(
        texts: List<String>,
        question: ScoreQuestion
    ): TimedResult<List<ScoreResult>> = withContext(Dispatchers.Default) {
        inferenceMutex.withLock {
            val maker = requireReadyMaker()
            val start = SystemClock.elapsedRealtime()
            val results = maker.evaluateBatch(texts, question)
            val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            TimedResult(results, elapsed)
        }
    }

    suspend fun evaluateImageChoice(
        image: PreparedRgbImage,
        options: List<String>,
        instructions: String
    ): TimedResult<ChoiceResult> = withContext(Dispatchers.Default) {
        require(options.size >= 2) { "Please provide at least 2 options to classify." }
        inferenceMutex.withLock {
            val maker = requireReadyMaker()
            val context = DecisionContext(
                imageRgb = image.rgbBytes,
                imageWidth = image.width,
                imageHeight = image.height,
                imageChannels = 3
            )

            val enumArray = JSONArray().apply {
                options.forEach { put(it) }
            }
            val propObj = JSONObject().apply {
                put("type", "string")
                put("description", instructions)
                put("enum", enumArray)
            }
            val requestJson = JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put("classification", propObj)
                })
            }.toString()

            val start = SystemClock.elapsedRealtime()
            val rawResponse = maker.evaluateJson(context, requestJson)
            val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            val parsed = parseChoiceFromJson(rawResponse, "classification", options)
            TimedResult(parsed, elapsed)
        }
    }

    suspend fun evaluateImageBoolean(
        image: PreparedRgbImage,
        statement: String
    ): TimedResult<BooleanResult> = withContext(Dispatchers.Default) {
        inferenceMutex.withLock {
            val maker = requireReadyMaker()
            val context = DecisionContext(
                imageRgb = image.rgbBytes,
                imageWidth = image.width,
                imageHeight = image.height,
                imageChannels = 3
            )

            val propObj = JSONObject().apply {
                put("type", "boolean")
                put("description", statement)
            }
            val requestJson = JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put("check", propObj)
                })
            }.toString()

            val start = SystemClock.elapsedRealtime()
            val rawResponse = maker.evaluateJson(context, requestJson)
            val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            val parsed = parseBooleanFromJson(rawResponse, "check")
            TimedResult(parsed, elapsed)
        }
    }

    private fun extractItemObject(root: JSONObject, questionId: String): JSONObject {
        if (root.has("error")) {
            throw IllegalStateException(root.optString("error", "Inference error"))
        }
        // Format 1: { "results": [ { "id": "...", ... } ] }
        val resultsArray = root.optJSONArray("results")
        if (resultsArray != null) {
            for (i in 0 until resultsArray.length()) {
                val item = resultsArray.optJSONObject(i) ?: continue
                if (item.optString("id") == questionId || resultsArray.length() == 1) {
                    return item.optJSONObject("choice_result")
                        ?: item.optJSONObject("boolean_result")
                        ?: item
                }
            }
        }
        // Format 2: { "results": { "<id>": { ... } } }
        val resultsObj = root.optJSONObject("results")
        if (resultsObj != null) {
            val byId = resultsObj.optJSONObject(questionId)
            if (byId != null) return byId
            val firstKey = resultsObj.keys().takeIf { it.hasNext() }?.next()
            if (firstKey != null) {
                resultsObj.optJSONObject(firstKey)?.let { return it }
            }
        }
        // Format 3: { "<id>": { ... } }
        root.optJSONObject(questionId)?.let { return it }
        // Format 4: flat result object at root
        return root
    }

    private fun parseChoiceFromJson(
        rawJson: String,
        questionId: String,
        options: List<String>
    ): ChoiceResult {
        val root = JSONObject(rawJson)
        val item = extractItemObject(root, questionId)

        val probMap = LinkedHashMap<String, Float>()
        val probsObj = item.optJSONObject("probabilities")
        val probsArr = item.optJSONArray("probabilities")

        when {
            probsObj != null -> {
                for (opt in options) {
                    if (probsObj.has(opt)) {
                        probMap[opt] = probsObj.optDouble(opt, 0.0).toFloat().coerceIn(0f, 1f)
                    }
                }
                val keys = probsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (!probMap.containsKey(key)) {
                        probMap[key] = probsObj.optDouble(key, 0.0).toFloat().coerceIn(0f, 1f)
                    }
                }
            }
            probsArr != null -> {
                for (i in 0 until minOf(probsArr.length(), options.size)) {
                    probMap[options[i]] = probsArr.optDouble(i, 0.0).toFloat().coerceIn(0f, 1f)
                }
            }
        }

        if (probMap.isEmpty()) {
            throw IllegalStateException("Unexpected image choice response: $rawJson")
        }

        val selectedKey = item.optString("selected_key", "").ifBlank {
            probMap.maxByOrNull { it.value }?.key ?: options.first()
        }
        val confidence = if (item.has("confidence")) {
            item.optDouble("confidence", 0.0).toFloat().coerceIn(0f, 1f)
        } else {
            probMap[selectedKey] ?: probMap.values.maxOrNull() ?: 0f
        }

        return ChoiceResult(
            selectedKey = selectedKey,
            probabilities = probMap,
            confidence = confidence
        )
    }

    private fun parseBooleanFromJson(
        rawJson: String,
        questionId: String
    ): BooleanResult {
        val root = JSONObject(rawJson)
        val item = extractItemObject(root, questionId)

        val probTrue = when {
            item.has("probability_true") -> item.optDouble("probability_true", 0.0)
            item.has("probabilityTrue") -> item.optDouble("probabilityTrue", 0.0)
            item.has("probability") -> item.optDouble("probability", 0.0)
            else -> throw IllegalStateException("Unexpected image boolean response: $rawJson")
        }.toFloat().coerceIn(0f, 1f)

        val isTrue = when {
            item.has("is_satisfied") -> item.optBoolean("is_satisfied", probTrue >= 0.5f)
            item.has("value") -> item.optBoolean("value", probTrue >= 0.5f)
            else -> probTrue >= 0.5f
        }

        val confidence = if (item.has("confidence")) {
            item.optDouble("confidence", 0.0).toFloat().coerceIn(0f, 1f)
        } else {
            maxOf(probTrue, 1f - probTrue)
        }

        return BooleanResult(
            value = isTrue,
            probabilityTrue = probTrue,
            confidence = confidence
        )
    }
}
