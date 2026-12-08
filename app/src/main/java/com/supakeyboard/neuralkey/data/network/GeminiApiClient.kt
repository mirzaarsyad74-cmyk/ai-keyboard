package com.supakeyboard.neuralkey.data.network

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readUTF8Line
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

data class GeminiChatTurn(
    val role: String,
    val text: String,
    val base64Image: String? = null,
    val imageMimeType: String = "image/jpeg"
)

data class GeminiModelInfo(
    val id: String,
    val displayName: String,
    val description: String,
    val badge: String
)

class GeminiApiException(
    val statusCode: Int,
    val userFriendlyMessage: String,
    val isRetriableFallback: Boolean = statusCode == 404 || statusCode == 429 || statusCode in 500..599
) : IllegalStateException(userFriendlyMessage)

@Serializable
private data class GeminiGenerateRequest(
    @SerialName("system_instruction")
    val systemInstruction: GeminiContentDto? = null,
    val contents: List<GeminiContentDto>,
    val generationConfig: GeminiGenerationConfigDto? = null
)

@Serializable
private data class GeminiContentDto(
    val role: String? = null,
    val parts: List<GeminiPartDto>
)

@Serializable
private data class GeminiPartDto(
    val text: String? = null,
    val inlineData: GeminiInlineDataDto? = null
)

@Serializable
private data class GeminiInlineDataDto(
    val mimeType: String,
    val data: String
)

@Serializable
private data class GeminiGenerationConfigDto(
    val temperature: Double = 0.4
)

@Serializable
private data class GeminiGenerateResponseChunk(
    val candidates: List<GeminiCandidateDto> = emptyList(),
    val error: GeminiErrorBody? = null
)

@Serializable
private data class GeminiCandidateDto(
    val content: GeminiContentDto? = null
)

@Serializable
private data class GeminiErrorEnvelope(
    val error: GeminiErrorBody? = null
)

@Serializable
private data class GeminiErrorBody(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null
)

@Serializable
private data class GeminiModelsListResponse(
    val models: List<GeminiModelEntry> = emptyList()
)

@Serializable
private data class GeminiModelEntry(
    val name: String = "",
    val displayName: String = "",
    val supportedGenerationMethods: List<String> = emptyList()
)

/**
 * Direct client for Google's Generative Language (Gemini) API.
 * Supports both Google AI Studio API keys (`x-goog-api-key`) and OAuth 2.0 Bearer tokens.
 */
class GeminiApiClient(
    private val httpClient: HttpClient = createDefaultHttpClient()
) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
        coerceInputValues = true
    }

    private fun HttpRequestBuilder.applyGeminiAuth(credential: String) {
        val trimmed = credential.trim()
        if (trimmed.startsWith("ya29.") || trimmed.startsWith("Bearer ", ignoreCase = true)) {
            val token = trimmed.removePrefix("Bearer ").removePrefix("bearer ").trim()
            header(HttpHeaders.Authorization, "Bearer $token")
        } else {
            header("x-goog-api-key", trimmed)
        }
    }

    suspend fun validateApiKey(apiKey: String): Result<List<String>> = runCatching {
        val trimmed = apiKey.trim()
        require(trimmed.isNotBlank()) { "Gemini key is empty." }

        val response = httpClient.get("$BASE_URL/models") {
            applyGeminiAuth(trimmed)
        }
        val status = response.status.value
        val bodyText = runCatching { response.bodyAsText() }.getOrDefault("")
        if (status !in 200..299) {
            throw parseError(status, bodyText)
        }
        val parsed = runCatching { json.decodeFromString<GeminiModelsListResponse>(bodyText) }.getOrNull()
        val live = rankTextModels(parsed?.models.orEmpty())
        if (live.isNotEmpty()) live else CURATED_MODELS.map { it.id }
    }

    suspend fun discoverLiveTextModels(apiKey: String): List<String> {
        val trimmed = apiKey.trim()
        if (trimmed.isBlank()) return emptyList()
        return runCatching {
            val response = httpClient.get("$BASE_URL/models") {
                applyGeminiAuth(trimmed)
            }
            if (response.status.value !in 200..299) return emptyList()
            val bodyText = response.bodyAsText()
            val parsed = json.decodeFromString<GeminiModelsListResponse>(bodyText)
            rankTextModels(parsed.models)
        }.getOrDefault(emptyList())
    }

    private fun rankTextModels(entries: List<GeminiModelEntry>): List<String> {
        val candidates = entries
            .filter { entry ->
                val id = entry.name.removePrefix("models/").lowercase()
                val supportsGenerate = entry.supportedGenerationMethods.isEmpty() ||
                    entry.supportedGenerationMethods.any { it.equals("generateContent", ignoreCase = true) }
                supportsGenerate &&
                    id.contains("gemini") &&
                    !id.contains("embedding") &&
                    !id.contains("imagen") &&
                    !id.contains("veo") &&
                    !id.contains("tts") &&
                    !id.contains("robotics") &&
                    !id.contains("native-audio")
            }
            .map { it.name.removePrefix("models/") }
            .distinct()

        return candidates.sortedByDescending { id ->
            val lower = id.lowercase()
            var score = 0
            if (lower == "gemini-flash-latest") score += 100
            if (lower.contains("flash")) score += 50
            if (lower.contains("3.5") || lower.contains("3.0") || lower.contains("3-")) score += 30
            if (lower.contains("2.5")) score += 25
            if (lower.contains("2.0")) score += 10
            if (lower.contains("lite")) score -= 5
            if (lower.contains("pro")) score += 15
            if (lower.contains("exp") || lower.contains("preview")) score -= 3
            score
        }
    }

    fun streamTextCompletion(
        modelId: String,
        systemInstruction: String,
        userText: String,
        apiKey: String,
        temperature: Double = 0.4
    ): Flow<String> = flow {
        val trimmedKey = apiKey.trim()
        require(trimmedKey.isNotBlank()) {
            "Gemini AI is not connected yet. Open Keyboard Settings → Home to connect your free Google Gemini key."
        }
        require(userText.isNotBlank()) { "Type or select some text first." }

        val cleanModel = modelId.removePrefix("google/").removePrefix("models/").ifBlank { DEFAULT_MODEL_ID }
        val request = GeminiGenerateRequest(
            systemInstruction = systemInstruction.takeIf { it.isNotBlank() }?.let {
                GeminiContentDto(parts = listOf(GeminiPartDto(text = it)))
            },
            contents = listOf(
                GeminiContentDto(
                    role = "user",
                    parts = listOf(GeminiPartDto(text = userText))
                )
            ),
            generationConfig = GeminiGenerationConfigDto(temperature = temperature)
        )

        streamRequest(cleanModel, request, trimmedKey).collect { emit(it) }
    }.flowOn(Dispatchers.IO)

    fun streamAudioCompletion(
        modelId: String,
        base64AudioWav: String,
        systemInstruction: String,
        userPrompt: String,
        apiKey: String
    ): Flow<String> = flow {
        val trimmedKey = apiKey.trim()
        require(trimmedKey.isNotBlank()) {
            "Gemini AI is not connected yet. Open Keyboard Settings → Home to connect your free Google Gemini key."
        }
        require(base64AudioWav.isNotBlank()) { "Audio recording is empty." }

        val cleanModel = modelId.removePrefix("google/").removePrefix("models/").ifBlank { DEFAULT_MODEL_ID }
        val request = GeminiGenerateRequest(
            systemInstruction = systemInstruction.takeIf { it.isNotBlank() }?.let {
                GeminiContentDto(parts = listOf(GeminiPartDto(text = it)))
            },
            contents = listOf(
                GeminiContentDto(
                    role = "user",
                    parts = listOf(
                        GeminiPartDto(text = userPrompt),
                        GeminiPartDto(
                            inlineData = GeminiInlineDataDto(
                                mimeType = "audio/wav",
                                data = base64AudioWav
                            )
                        )
                    )
                )
            ),
            generationConfig = GeminiGenerationConfigDto(temperature = 0.2)
        )

        streamRequest(cleanModel, request, trimmedKey).collect { emit(it) }
    }.flowOn(Dispatchers.IO)

    fun streamMultimodalChat(
        modelId: String,
        history: List<GeminiChatTurn>,
        apiKey: String
    ): Flow<String> = flow {
        val trimmedKey = apiKey.trim()
        require(trimmedKey.isNotBlank()) {
            "Gemini AI is not connected yet. Connect your Google Gemini key on the Home tab."
        }
        require(history.isNotEmpty()) { "Message cannot be empty." }

        val cleanModel = modelId.removePrefix("google/").removePrefix("models/").ifBlank { DEFAULT_MODEL_ID }
        val contents = history.map { turn ->
            val parts = buildList {
                if (turn.text.isNotBlank()) {
                    add(GeminiPartDto(text = turn.text))
                }
                if (!turn.base64Image.isNullOrBlank()) {
                    add(
                        GeminiPartDto(
                            inlineData = GeminiInlineDataDto(
                                mimeType = turn.imageMimeType,
                                data = turn.base64Image
                            )
                        )
                    )
                }
            }
            GeminiContentDto(role = turn.role, parts = parts)
        }

        val request = GeminiGenerateRequest(
            contents = contents,
            generationConfig = GeminiGenerationConfigDto(temperature = 0.7)
        )
        streamRequest(cleanModel, request, trimmedKey).collect { emit(it) }
    }.flowOn(Dispatchers.IO)

    private fun streamRequest(
        modelId: String,
        request: GeminiGenerateRequest,
        apiKey: String
    ): Flow<String> = flow {
        val url = "$BASE_URL/models/$modelId:streamGenerateContent?alt=sse"
        httpClient.preparePost(url) {
            applyGeminiAuth(apiKey)
            contentType(ContentType.Application.Json)
            setBody(request)
        }.execute { response ->
            val status = response.status.value
            if (status !in 200..299) {
                val errBody = runCatching { response.bodyAsText() }.getOrDefault("")
                throw parseError(status, errBody)
            }

            val channel: ByteReadChannel = response.bodyAsChannel()
            while (!channel.isClosedForRead) {
                val line = channel.readUTF8Line() ?: break
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith(":")) continue

                if (trimmed.startsWith("data:")) {
                    val payload = trimmed.removePrefix("data:").trim()
                    if (payload == "[DONE]" || payload.isEmpty()) continue
                    try {
                        val chunk = json.decodeFromString<GeminiGenerateResponseChunk>(payload)
                        if (chunk.error != null) {
                            throw parseError(
                                chunk.error.code ?: 500,
                                chunk.error.message ?: "Gemini stream error"
                            )
                        }
                        val parts = chunk.candidates.firstOrNull()?.content?.parts.orEmpty()
                        for (part in parts) {
                            val txt = part.text
                            if (!txt.isNullOrEmpty()) emit(txt)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: GeminiApiException) {
                        throw e
                    } catch (e: Exception) {
                        Log.d(TAG, "Skipping unrecognized Gemini SSE frame: ${e.message}")
                    }
                }
            }
        }
    }

    private fun parseError(statusCode: Int, rawBody: String): GeminiApiException {
        val parsedMsg = runCatching {
            json.decodeFromString<GeminiErrorEnvelope>(rawBody).error?.message
        }.getOrNull()?.takeIf { it.isNotBlank() }

        val friendly = when (statusCode) {
            400 -> parsedMsg ?: "Invalid request sent to Gemini."
            401, 403 -> "Your Google Gemini key was rejected or expired. Reconnect it in Keyboard Settings → Home."
            404 -> parsedMsg ?: "Selected Gemini model wasn't found."
            429 -> "Gemini free tier rate limit reached for a moment. Try again in a few seconds."
            in 500..599 -> "Google Gemini servers are temporarily busy. Please try again."
            else -> parsedMsg ?: "Gemini request failed (HTTP $statusCode)."
        }
        return GeminiApiException(statusCode = statusCode, userFriendlyMessage = friendly)
    }

    companion object {
        private const val TAG = "GeminiApiClient"
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        const val DEFAULT_MODEL_ID = "gemini-2.5-flash"

        val FALLBACK_MODELS = listOf(
            "gemini-2.5-flash",
            "gemini-flash-latest",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash",
            "gemini-3-flash-preview"
        )

        val CURATED_MODELS = listOf(
            GeminiModelInfo(
                id = "gemini-2.5-flash",
                displayName = "Gemini 2.5 Flash",
                description = "Best all-around speed & accuracy for grammar and tone",
                badge = "Recommended"
            ),
            GeminiModelInfo(
                id = "gemini-2.5-flash-lite",
                displayName = "Gemini 2.5 Flash-Lite",
                description = "Ultra-fast responses for quick grammar fixes",
                badge = "Fastest"
            ),
            GeminiModelInfo(
                id = "gemini-2.5-pro",
                displayName = "Gemini 2.5 Pro",
                description = "Highest quality rewriting for important emails & essays",
                badge = "Pro Quality"
            )
        )

        fun looksLikeGoogleApiKey(value: String): Boolean {
            val t = value.trim()
            return t.startsWith("AIza") && t.length in 30..60 && !t.contains(" ")
        }

        fun createDefaultHttpClient(): HttpClient {
            return HttpClient(OkHttp) {
                engine {
                    config {
                        connectTimeout(15, TimeUnit.SECONDS)
                        readTimeout(60, TimeUnit.SECONDS)
                        writeTimeout(15, TimeUnit.SECONDS)
                    }
                }
                install(ContentNegotiation) {
                    json(Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                        encodeDefaults = false
                        coerceInputValues = true
                    })
                }
                install(HttpTimeout) {
                    requestTimeoutMillis = 60_000
                    connectTimeoutMillis = 15_000
                    socketTimeoutMillis = 60_000
                }
            }
        }
    }
}
