package com.wusper.code.core.llm

import com.wusper.code.data.model.ApiProtocol
import com.wusper.code.data.model.AppSettings
import com.wusper.code.data.model.ThinkingEffort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class LlmMessage(
    val role: String,
    val content: String
)

class LlmClient {

    private val json = Json { ignoreUnknownKeys = true }

    private fun buildHttpClient(timeoutSeconds: Int): OkHttpClient {
        val sec = timeoutSeconds.coerceIn(15, 600).toLong()
        return OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(sec, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private fun normalizedBaseUrl(raw: String): String {
        return raw.trim().trimEnd('/')
    }

    private fun parseCustomHeaders(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val map = mutableMapOf<String, String>()
        raw.lines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                val k = line.substring(0, idx).trim()
                val v = line.substring(idx + 1).trim()
                if (k.isNotEmpty() && v.isNotEmpty()) map[k] = v
            }
        }
        return map
    }

    /**
     * Automatically fetches the model list from the active provider's /models endpoint.
     */
    suspend fun fetchModels(settings: AppSettings): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizedBaseUrl(settings.apiBaseUrl)
            require(base.startsWith("http://") || base.startsWith("https://")) {
                "Invalid API Base URL"
            }
            val url = "$base/models"
            val reqBuilder = Request.Builder().url(url).get()

            if (settings.apiProtocol == ApiProtocol.ANTHROPIC) {
                reqBuilder.addHeader("x-api-key", settings.apiKey.trim())
                reqBuilder.addHeader("anthropic-version", "2023-06-01")
            } else if (settings.apiKey.isNotBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer ${settings.apiKey.trim()}")
            }
            parseCustomHeaders(settings.customHeadersRaw).forEach { (k, v) ->
                reqBuilder.addHeader(k, v)
            }

            val client = buildHttpClient(30)
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException("HTTP ${resp.code}: ${bodyStr.take(300)}")
                }
                val root = json.parseToJsonElement(bodyStr).jsonObject
                val dataArr = root["data"]?.jsonArray ?: root["models"]?.jsonArray
                    ?: throw IOException("Unexpected /models response format")
                val ids = dataArr.mapNotNull { elem ->
                    elem.jsonObject["id"]?.jsonPrimitive?.contentOrNull
                        ?: elem.jsonObject["name"]?.jsonPrimitive?.contentOrNull
                }.distinct().sorted()
                ids
            }
        }
    }

    /**
     * Streams a chat completion response token-by-token (SSE) with cancellation support.
     */
    suspend fun streamChat(
        settings: AppSettings,
        modelOverride: String? = null,
        messages: List<LlmMessage>,
        onReasoningDelta: (String) -> Unit,
        onContentDelta: (String) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizedBaseUrl(settings.apiBaseUrl)
            val model = (modelOverride?.takeIf { it.isNotBlank() } ?: settings.selectedModel).trim()
            require(model.isNotEmpty()) { "No model selected" }

            val client = buildHttpClient(settings.requestTimeoutSeconds)
            val request = if (settings.apiProtocol == ApiProtocol.ANTHROPIC) {
                buildAnthropicRequest(base, settings, model, messages)
            } else {
                buildOpenAiRequest(base, settings, model, messages)
            }

            executeStreamingCall(
                client = client,
                request = request,
                protocol = settings.apiProtocol,
                onReasoningDelta = onReasoningDelta,
                onContentDelta = onContentDelta
            )
        }
    }

    private fun buildOpenAiRequest(
        base: String,
        settings: AppSettings,
        model: String,
        messages: List<LlmMessage>
    ): Request {
        val url = "$base/chat/completions"
        val payload = buildJsonObject {
            put("model", model)
            put("stream", true)
            put("max_tokens", settings.maxOutputTokens)
            if (settings.thinkingEffort == ThinkingEffort.OFF || !model.contains("o1") && !model.contains("o3")) {
                put("temperature", settings.temperature.toDouble())
                put("top_p", settings.topP.toDouble())
            }
            if (settings.thinkingEffort != ThinkingEffort.OFF) {
                // Supported by OpenAI reasoning models, OpenRouter, Gemini OpenAI-compat, etc.
                val effort = when (settings.thinkingEffort) {
                    ThinkingEffort.LOW -> "low"
                    ThinkingEffort.MEDIUM -> "medium"
                    ThinkingEffort.HIGH, ThinkingEffort.MAX -> "high"
                    ThinkingEffort.OFF -> "none"
                }
                if (settings.providerId in setOf("openai", "openrouter", "gemini", "xai")) {
                    put("reasoning_effort", effort)
                }
            }
            putJsonArray("messages") {
                messages.forEach { msg ->
                    addJsonObject {
                        put("role", msg.role)
                        put("content", msg.content)
                    }
                }
            }
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .addHeader("Accept", "text/event-stream")

        if (settings.apiKey.isNotBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer ${settings.apiKey.trim()}")
        }
        parseCustomHeaders(settings.customHeadersRaw).forEach { (k, v) ->
            reqBuilder.addHeader(k, v)
        }
        return reqBuilder.build()
    }

    private fun buildAnthropicRequest(
        base: String,
        settings: AppSettings,
        model: String,
        messages: List<LlmMessage>
    ): Request {
        val url = "$base/messages"
        val systemText = messages.filter { it.role == "system" }.joinToString("\n\n") { it.content }
        val nonSystem = messages.filter { it.role != "system" }

        val payload = buildJsonObject {
            put("model", model)
            put("stream", true)
            put("max_tokens", settings.maxOutputTokens)
            if (systemText.isNotBlank()) {
                put("system", systemText)
            }
            if (settings.thinkingEffort != ThinkingEffort.OFF) {
                val budget = when (settings.thinkingEffort) {
                    ThinkingEffort.LOW -> 1024
                    ThinkingEffort.MEDIUM -> 4096
                    ThinkingEffort.HIGH -> 10000
                    ThinkingEffort.MAX -> 20000
                    ThinkingEffort.OFF -> 0
                }
                if (budget > 0 && settings.maxOutputTokens > budget) {
                    putJsonObject("thinking") {
                        put("type", "enabled")
                        put("budget_tokens", budget)
                    }
                }
            } else {
                put("temperature", settings.temperature.toDouble())
            }
            putJsonArray("messages") {
                nonSystem.forEach { msg ->
                    addJsonObject {
                        put("role", if (msg.role == "assistant") "assistant" else "user")
                        put("content", msg.content)
                    }
                }
            }
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .addHeader("x-api-key", settings.apiKey.trim())
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Accept", "text/event-stream")

        parseCustomHeaders(settings.customHeadersRaw).forEach { (k, v) ->
            reqBuilder.addHeader(k, v)
        }
        return reqBuilder.build()
    }

    private suspend fun executeStreamingCall(
        client: OkHttpClient,
        request: Request,
        protocol: ApiProtocol,
        onReasoningDelta: (String) -> Unit,
        onContentDelta: (String) -> Unit
    ) = suspendCancellableCoroutine { cont ->
        val call = client.newCall(request)
        cont.invokeOnCancellation {
            call.cancel()
        }

        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { resp ->
                    if (!resp.isSuccessful) {
                        val err = resp.body?.string().orEmpty().take(500)
                        if (cont.isActive) {
                            cont.resumeWithException(IOException("API Error ${resp.code}: $err"))
                        }
                        return
                    }
                    val body = resp.body
                    if (body == null) {
                        if (cont.isActive) cont.resume(Unit)
                        return
                    }

                    try {
                        BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                            var line: String?
                            while (reader.readLine().also { line = it } != null) {
                                if (!cont.isActive) break
                                val raw = line?.trim().orEmpty()
                                if (!raw.startsWith("data:")) continue
                                val data = raw.removePrefix("data:").trim()
                                if (data.isEmpty() || data == "[DONE]") continue

                                parseSseChunk(data, protocol, onReasoningDelta, onContentDelta)
                            }
                        }
                        if (cont.isActive) cont.resume(Unit)
                    } catch (e: Exception) {
                        if (cont.isActive) cont.resumeWithException(e)
                    }
                }
            }
        })
    }

    private fun parseSseChunk(
        data: String,
        protocol: ApiProtocol,
        onReasoningDelta: (String) -> Unit,
        onContentDelta: (String) -> Unit
    ) {
        val obj = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull() ?: return
        if (protocol == ApiProtocol.ANTHROPIC) {
            val type = obj["type"]?.jsonPrimitive?.contentOrNull
            if (type == "content_block_delta") {
                val delta = obj["delta"]?.jsonObject ?: return
                val deltaType = delta["type"]?.jsonPrimitive?.contentOrNull
                when (deltaType) {
                    "thinking_delta" -> delta["thinking"]?.jsonPrimitive?.contentOrNull?.let(onReasoningDelta)
                    "text_delta" -> delta["text"]?.jsonPrimitive?.contentOrNull?.let(onContentDelta)
                }
            }
            return
        }

        // OpenAI-compatible SSE chunk
        val choices = obj["choices"]?.jsonArray ?: return
        if (choices.isEmpty()) return
        val delta = choices[0].jsonObject["delta"]?.jsonObject ?: return

        val reasoning = delta["reasoning_content"]?.jsonPrimitive?.contentOrNull
            ?: delta["reasoning"]?.jsonPrimitive?.contentOrNull
        if (!reasoning.isNullOrEmpty()) {
            onReasoningDelta(reasoning)
        }

        val content = delta["content"]?.jsonPrimitive?.contentOrNull
        if (!content.isNullOrEmpty()) {
            onContentDelta(content)
        }
    }
}
