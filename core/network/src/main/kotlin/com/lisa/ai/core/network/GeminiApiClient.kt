package com.lisa.ai.core.network

import com.lisa.ai.core.common.ChatMessage
import com.lisa.ai.core.common.ConnectionTestResult
import com.lisa.ai.core.common.GeminiModelInfo
import com.lisa.ai.core.common.MessageRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class GeminiImagePart(
    val mimeType: String,
    val base64Data: String
)

data class GeminiRequest(
    val apiKey: String,
    val model: String,
    val systemPrompt: String,
    val history: List<ChatMessage>,
    val userMessage: String,
    val temperature: Float = 0.7f,
    val maxOutputTokens: Int = 1024,
    val imagePart: GeminiImagePart? = null
)

class GeminiApiClient(
    private val httpClient: OkHttpClient = defaultClient()
) {
    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        internal fun buildGeneratePayload(request: GeminiRequest): String {
            val root = JSONObject()
            if (request.systemPrompt.isNotBlank()) {
                root.put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", request.systemPrompt))
                    )
                )
            }

            val contents = JSONArray()
            request.history.takeLast(16).forEach { msg ->
                if (msg.role == MessageRole.SYSTEM || msg.isError) return@forEach
                val apiRole = if (msg.role == MessageRole.USER) "user" else "model"
                contents.put(
                    JSONObject()
                        .put("role", apiRole)
                        .put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
                )
            }

            val userParts = JSONArray()
            if (request.imagePart != null) {
                userParts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", request.imagePart.mimeType)
                            .put("data", request.imagePart.base64Data)
                    )
                )
            }
            userParts.put(JSONObject().put("text", request.userMessage))

            contents.put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", userParts)
            )
            root.put("contents", contents)

            val genConfig = JSONObject().put("maxOutputTokens", request.maxOutputTokens)
            val normalizedModel = request.model.removePrefix("models/").lowercase()
            val isModernDefaultSampling = normalizedModel.startsWith("gemini-3") ||
                normalizedModel.startsWith("gemini-4") ||
                normalizedModel.startsWith("gemini-helium")
            if (!isModernDefaultSampling) {
                genConfig.put("temperature", request.temperature.toDouble())
            }
            root.put("generationConfig", genConfig)
            return root.toString()
        }

        internal fun parseGenerateResponse(body: String): Result<String> = runCatching {
            val root = JSONObject(body)
            val candidates = root.optJSONArray("candidates")
                ?: throw IOException("No response candidates returned by Gemini.")
            if (candidates.length() == 0) {
                val feedback = root.optJSONObject("promptFeedback")?.optString("blockReason")
                throw IOException(
                    if (!feedback.isNullOrBlank()) "Blocked by Gemini safety filter: $feedback"
                    else "Gemini returned an empty response."
                )
            }
            val content = candidates.getJSONObject(0).optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val text = buildString {
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val partText = parts.getJSONObject(i).optString("text", "")
                        if (partText.isNotEmpty()) append(partText)
                    }
                }
            }.trim()
            if (text.isEmpty()) {
                val finishReason = candidates.getJSONObject(0).optString("finishReason", "UNKNOWN")
                throw IOException("Gemini returned empty text (reason: $finishReason).")
            }
            text
        }

        internal fun parseModelsResponse(body: String): List<GeminiModelInfo> {
            val root = JSONObject(body)
            val models = root.optJSONArray("models") ?: return emptyList()
            val result = mutableListOf<GeminiModelInfo>()
            val excludedFragments = listOf("tts", "embedding", "imagen", "veo", "audio", "transcribe", "live", "lyria", "robotics", "computer-use", "banana")
            for (i in 0 until models.length()) {
                val obj = models.getJSONObject(i)
                val fullName = obj.optString("name", "")
                val id = fullName.removePrefix("models/")
                val lowerId = id.lowercase()
                val methods = obj.optJSONArray("supportedGenerationMethods")
                val supportsGenerate = buildList {
                    if (methods != null) {
                        for (j in 0 until methods.length()) add(methods.getString(j))
                    }
                }.contains("generateContent")
                val isDeprecated = lowerId in com.lisa.ai.core.common.LisaSettings.LEGACY_DEPRECATED_MODELS
                val isSpecialized = excludedFragments.any { lowerId.contains(it) }
                if (supportsGenerate && lowerId.startsWith("gemini-") && !isDeprecated && !isSpecialized) {
                    result.add(
                        GeminiModelInfo(
                            id = id,
                            displayName = obj.optString("displayName", id),
                            description = obj.optString("description", "").take(100),
                            supportsVision = true
                        )
                    )
                }
            }
            val priority = mapOf(
                "gemini-3.5-flash-lite" to 100,
                "gemini-3.8-flash" to 95,
                "gemini-3.6-flash" to 90,
                "gemini-helium" to 88,
                "gemini-4-hydrogen" to 85
            )
            return result.sortedWith(
                compareByDescending<GeminiModelInfo> { priority[it.id] ?: 0 }
                    .thenByDescending { it.id }
            )
        }

        internal fun extractApiError(code: Int, rawBody: String): String {
            val parsed = runCatching {
                JSONObject(rawBody).optJSONObject("error")?.optString("message", "")
            }.getOrNull().orEmpty()
            return when (code) {
                400 -> if (parsed.isNotBlank()) "Bad request: ${parsed.take(300)}" else "Invalid API request or key format."
                401, 403 -> "Authentication failed ($code). Check your Gemini API key in Settings. ${parsed.take(260)}"
                404 -> "Selected model was not found ($code). Refresh models in Settings. ${parsed.take(300)}"
                429 -> "Rate limit or quota exceeded (429). Please wait or check your Gemini quota."
                in 500..599 -> "Gemini service error ($code). Try again shortly."
                else -> "API error ($code): ${parsed.ifBlank { rawBody.take(240) }}"
            }.trim()
        }

        internal fun isModelUnavailableError(code: Int, rawBody: String): Boolean {
            if (code == 404) return true
            val lower = rawBody.lowercase()
            return lower.contains("no longer available") || lower.contains("not found") || lower.contains("deprecated")
        }

        internal fun buildFallbackChain(requestedModel: String): List<String> {
            val clean = requestedModel.removePrefix("models/").trim()
                .ifEmpty { com.lisa.ai.core.common.LisaSettings.DEFAULT_GEMINI_MODEL }
            val defaults = com.lisa.ai.core.common.LisaSettings.FALLBACK_MODELS.map { it.id }
            return buildList {
                if (clean !in com.lisa.ai.core.common.LisaSettings.LEGACY_DEPRECATED_MODELS) {
                    add(clean)
                }
                defaults.forEach { if (it !in this) add(it) }
            }
        }
    }

    suspend fun generateReply(
        request: GeminiRequest,
        onModelResolved: ((String) -> Unit)? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        if (request.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Gemini API key is not configured. Add it in Settings → Gemini API."))
        }
        val candidates = buildFallbackChain(request.model)
        var lastError: Throwable? = null

        for (modelId in candidates) {
            val attemptReq = request.copy(model = modelId)
            val url = "$BASE_URL/models/$modelId:generateContent"
            val payload = buildGeneratePayload(attemptReq)

            val httpRequest = Request.Builder()
                .url(url)
                .addHeader("x-goog-api-key", request.apiKey.trim())
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            try {
                val reply = httpClient.newCall(httpRequest).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        if (isModelUnavailableError(response.code, body)) {
                            lastError = IOException(extractApiError(response.code, body))
                            return@use null
                        }
                        throw IOException(extractApiError(response.code, body))
                    }
                    parseGenerateResponse(body).getOrThrow()
                }
                if (reply != null) {
                    if (modelId != request.model.removePrefix("models/").trim()) {
                        onModelResolved?.invoke(modelId)
                    }
                    return@withContext Result.success(reply)
                }
            } catch (err: Throwable) {
                return@withContext Result.failure(mapNetworkError(err))
            }
        }

        Result.failure(lastError ?: IOException("No available Gemini model responded. Refresh models in Settings."))
    }

    suspend fun listModels(apiKey: String): Result<List<GeminiModelInfo>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Enter your Gemini API key first."))
        }
        val httpRequest = Request.Builder()
            .url("$BASE_URL/models")
            .addHeader("x-goog-api-key", apiKey.trim())
            .get()
            .build()

        runCatching {
            httpClient.newCall(httpRequest).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException(extractApiError(response.code, body))
                }
                parseModelsResponse(body)
            }
        }.recoverCatching { err ->
            throw mapNetworkError(err)
        }
    }

    suspend fun testConnection(
        apiKey: String,
        model: String,
        onModelResolved: ((String) -> Unit)? = null
    ): ConnectionTestResult {
        if (apiKey.isBlank()) {
            return ConnectionTestResult(false, "API key is empty. Paste a Google AI Studio key and save it first.")
        }
        var usedModel = model
        val start = System.currentTimeMillis()
        val result = generateReply(
            GeminiRequest(
                apiKey = apiKey,
                model = model,
                systemPrompt = "Reply with only: Connected.",
                history = emptyList(),
                userMessage = "Ping",
                temperature = 0.0f,
                maxOutputTokens = 32
            ),
            onModelResolved = { resolved ->
                usedModel = resolved
                onModelResolved?.invoke(resolved)
            }
        )
        val latency = System.currentTimeMillis() - start
        return result.fold(
            onSuccess = { reply ->
                val modelNote = if (usedModel != model) " [auto-switched to $usedModel]" else " [$usedModel]"
                ConnectionTestResult(
                    success = true,
                    message = "Connected (${latency} ms)$modelNote: ${reply.take(40)}",
                    latencyMs = latency,
                    modelUsed = usedModel
                )
            },
            onFailure = { err ->
                ConnectionTestResult(
                    success = false,
                    message = err.message ?: "Connection failed",
                    latencyMs = latency,
                    modelUsed = usedModel
                )
            }
        )
    }

    private fun mapNetworkError(err: Throwable): Throwable = when (err) {
        is UnknownHostException -> IOException("No internet connection or cannot reach Gemini servers.")
        is SocketTimeoutException -> IOException("Request timed out waiting for Gemini. Check your network.")
        else -> err
    }
}
