package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.encodeToString
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean

enum class AiGatewayErrorCategory {
    INVALID_KEY,
    PROVIDER_ERROR,
    TIMEOUT,
    CANCELLED,
    NETWORK_ERROR,
    UNSAFE_URL,
    RESPONSE_TOO_LARGE
}

sealed class AiGatewayTransportResult {
    data class Success(
        val replyText: String,
        val latencyMs: Long,
        val protocolUsed: String,
        val modelUsed: String
    ) : AiGatewayTransportResult()

    data class Failure(
        val category: AiGatewayErrorCategory,
        val safeMessage: String
    ) : AiGatewayTransportResult()
}

/**
 * Isolated, text-only HTTP transport for the bounded AI Gateway.
 *
 * Hard rules enforced here:
 * - Only https:// public hosts (or http:// localhost/10.0.2.2 loopback fixtures for tests).
 * - API key travels only in a request header; it is never placed in a URL, body or any error message.
 * - Redirects are blocked; response bodies are capped at MAX_RESPONSE_BYTES; headers are control-char safe.
 * - Every surfaced error string is redacted and truncated so credentials can never leak into UI or logs.
 */
object AiGatewayTransport {

    const val MAX_RESPONSE_BYTES = 256 * 1024
    const val MAX_PROMPT_BYTES = 96 * 1024
    private val HEADER_CONTROL_CHAR_REGEX = Regex("[\\r\\n\\u0000-\\u001F\\u007F]")

    fun buildGeminiUrl(baseUrl: String, modelId: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        return "$cleanBase/v1beta/models/$modelId:generateContent"
    }

    fun buildAnthropicUrl(baseUrl: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        return if (cleanBase.endsWith("/v1/messages")) cleanBase else "$cleanBase/v1/messages"
    }

    fun buildOpenAiCompatibleUrl(baseUrl: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        return if (cleanBase.endsWith("/chat/completions")) cleanBase else "$cleanBase/chat/completions"
    }

    internal fun validateHeaderMap(headers: Map<String, String>) {
        headers.forEach { (key, value) ->
            if (key.isBlank() || HEADER_CONTROL_CHAR_REGEX.containsMatchIn(key)) {
                throw SecurityException("Invalid request header name.")
            }
            if (value.length > 8_192 || HEADER_CONTROL_CHAR_REGEX.containsMatchIn(value)) {
                throw SecurityException("Invalid request header value.")
            }
        }
    }

    internal fun readStreamBounded(stream: InputStream?, maxBytes: Int = MAX_RESPONSE_BYTES): String {
        if (stream == null) return ""
        val buffer = ByteArray(8 * 1024)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) {
                throw IOException("AI response exceeded the ${maxBytes / 1024}KB safety limit.")
            }
            out.write(buffer, 0, read)
        }
        return out.toString("UTF-8")
    }

    fun buildGeminiPayload(systemPrompt: String, userPrompt: String): String {
        val payload = buildJsonObject {
            put("system_instruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", systemPrompt) })
                })
            })
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", userPrompt) })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", 0.3)
                put("maxOutputTokens", 1024)
                put("responseMimeType", "application/json")
            })
        }
        return SafeJsonSupport.json.encodeToString(payload)
    }

    fun buildOpenAiCompatiblePayload(
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        includeJsonResponseFormat: Boolean = true
    ): String {
        val payload = buildJsonObject {
            put("model", modelId)
            put("temperature", 0.3)
            if (includeJsonResponseFormat) {
                put("response_format", buildJsonObject { put("type", "json_object") })
            }
            put("messages", buildJsonArray {
                add(buildJsonObject { put("role", "system"); put("content", systemPrompt) })
                add(buildJsonObject { put("role", "user"); put("content", userPrompt) })
            })
        }
        return SafeJsonSupport.json.encodeToString(payload)
    }

    fun buildAnthropicPayload(modelId: String, systemPrompt: String, userPrompt: String): String {
        val payload = buildJsonObject {
            put("model", modelId)
            put("max_tokens", 1024)
            put("temperature", 0.3)
            put("system", systemPrompt + "\nRespond with a single JSON object only.")
            put("messages", buildJsonArray {
                add(buildJsonObject { put("role", "user"); put("content", userPrompt) })
            })
        }
        return SafeJsonSupport.json.encodeToString(payload)
    }

    internal fun parseAnthropicReply(rawJson: String): String {
        if (SafeJsonSupport.exceedsJsonNestingDepth(rawJson)) {
            throw IOException("Provider response exceeded safe JSON nesting depth.")
        }
        val root = SafeJsonSupport.json.parseToJsonElement(rawJson) as? JsonObject
            ?: throw IOException("Provider response was not a JSON object.")
        val blocks = root["content"] as? JsonArray
            ?: throw IOException("Provider returned no content blocks.")
        return blocks.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            if ((obj["type"] as? JsonPrimitive)?.contentOrNull != "text") return@mapNotNull null
            (obj["text"] as? JsonPrimitive)?.contentOrNull
        }.joinToString("\n").trim()
    }

    internal fun parseGeminiReply(rawJson: String): String {
        if (SafeJsonSupport.exceedsJsonNestingDepth(rawJson)) {
            throw IOException("Provider response exceeded safe JSON nesting depth.")
        }
        val root = SafeJsonSupport.json.parseToJsonElement(rawJson) as? JsonObject
            ?: throw IOException("Provider response was not a JSON object.")
        val candidate = (root["candidates"] as? JsonArray)?.firstOrNull() as? JsonObject
            ?: throw IOException("Provider returned no candidates.")
        val parts = ((candidate["content"] as? JsonObject)?.get("parts") as? JsonArray) ?: JsonArray(emptyList())
        return parts.mapNotNull { el ->
            ((el as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull
        }.joinToString("\n").trim()
    }

    internal fun parseOpenAiReply(rawJson: String): String {
        if (SafeJsonSupport.exceedsJsonNestingDepth(rawJson)) {
            throw IOException("Provider response exceeded safe JSON nesting depth.")
        }
        val root = SafeJsonSupport.json.parseToJsonElement(rawJson) as? JsonObject
            ?: throw IOException("Provider response was not a JSON object.")
        val message = ((root["choices"] as? JsonArray)?.firstOrNull() as? JsonObject)?.get("message") as? JsonObject
            ?: throw IOException("Provider returned no message choice.")
        return ((message["content"] as? JsonPrimitive)?.contentOrNull).orEmpty().trim()
    }

    internal fun extractErrorDetail(code: Int, raw: String): String {
        val parsedMsg = runCatching {
            val root = SafeJsonSupport.json.parseToJsonElement(raw) as? JsonObject ?: return@runCatching null
            val err = root["error"]
            when (err) {
                is JsonObject -> (err["message"] as? JsonPrimitive)?.contentOrNull
                is JsonPrimitive -> err.contentOrNull
                else -> null
            } ?: (root["message"] as? JsonPrimitive)?.contentOrNull
        }.getOrNull()
        val detail = SensitiveDataSanitizer.redactSensitiveText(parsedMsg ?: raw).take(200)
        return "HTTP $code: $detail"
    }

    fun dispatch(
        request: AiGatewayTransportRequest,
        cancelFlag: AtomicBoolean
    ): AiGatewayTransportResult {
        val startNs = System.nanoTime()
        val fail: (AiGatewayErrorCategory, String) -> AiGatewayTransportResult = { category, message ->
            AiGatewayTransportResult.Failure(category, SensitiveDataSanitizer.redactSensitiveText(message).take(240))
        }
        if (cancelFlag.get()) return fail(AiGatewayErrorCategory.CANCELLED, "Request cancelled before sending.")

        if (!SensitiveDataSanitizer.isSafeGatewayBaseUrl(request.baseUrl)) {
            return fail(AiGatewayErrorCategory.UNSAFE_URL, "Base URL must be https:// (public host) or localhost / 10.0.2.2.")
        }
        if (!AiGatewayEngine.SAFE_MODEL_ID_REGEX.matches(request.modelId)) {
            return fail(AiGatewayErrorCategory.UNSAFE_URL, "Model ID contains invalid characters.")
        }

        val isGemini = request.protocol == "google_gemini"
        val isAnthropic = request.protocol == "anthropic_messages"
        val urlStr = when {
            isGemini -> buildGeminiUrl(request.baseUrl, request.modelId)
            isAnthropic -> buildAnthropicUrl(request.baseUrl)
            else -> buildOpenAiCompatibleUrl(request.baseUrl)
        }
        if (!SensitiveDataSanitizer.isSafeGatewayBaseUrl(request.baseUrl)) {
            return fail(AiGatewayErrorCategory.UNSAFE_URL, "Provider URL rejected by safety check.")
        }
        if (!SensitiveDataSanitizer.isSafeGatewayBaseUrl(request.baseUrl)) {
            return fail(AiGatewayErrorCategory.UNSAFE_URL, "Base URL rejected by safety check.")
        }
        // No-key local providers never receive a credential header, even if a
        // legacy config still carries one.
        val sendCredential = request.credential.isNotBlank() && request.providerId != "ollama_local"
        val headers = buildMap {
            put("Content-Type", "application/json; charset=utf-8")
            put("Accept", "application/json")
            if (sendCredential) {
                when {
                    isGemini -> put("x-goog-api-key", request.credential)
                    isAnthropic -> {
                        put("x-api-key", request.credential)
                        put("anthropic-version", "2023-06-01")
                    }
                    else -> put("Authorization", "Bearer ${request.credential}")
                }
            } else if (isAnthropic) {
                put("anthropic-version", "2023-06-01")
            }
        }
        val bodyJson = when {
            isGemini -> buildGeminiPayload(request.systemPrompt, request.userPrompt)
            isAnthropic -> buildAnthropicPayload(request.modelId, request.systemPrompt, request.userPrompt)
            else -> buildOpenAiCompatiblePayload(
                request.modelId,
                request.systemPrompt,
                request.userPrompt,
                includeJsonResponseFormat = request.providerId != "ollama_local"
            )
        }
        if (bodyJson.toByteArray(StandardCharsets.UTF_8).size > MAX_PROMPT_BYTES) {
            return fail(AiGatewayErrorCategory.RESPONSE_TOO_LARGE, "Prompt package exceeds the ${MAX_PROMPT_BYTES / 1024}KB safety limit.")
        }

        return try {
            validateHeaderMap(headers)
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "POST"
                connectTimeout = request.timeoutSeconds.coerceIn(5, 120) * 1_000
                readTimeout = request.timeoutSeconds.coerceIn(5, 120) * 1_000
                doOutput = true
                doInput = true
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            // Blocking HttpURLConnection I/O cannot be interrupted by coroutine
            // cancellation or flag polling, so a watcher disconnects the live
            // connection as soon as the user cancels.
            val finished = AtomicBoolean(false)
            val watcher = Thread {
                while (!finished.get()) {
                    if (cancelFlag.get()) {
                        runCatching { conn.disconnect() }
                        break
                    }
                    java.util.concurrent.locks.LockSupport.parkNanos(50_000_000L)
                    if (Thread.currentThread().isInterrupted) break
                }
            }.apply { isDaemon = true; name = "cairn-ai-cancel-watcher"; start() }
            try {
                if (cancelFlag.get()) {
                    return fail(AiGatewayErrorCategory.CANCELLED, "Request cancelled before sending.")
                }
                conn.outputStream.use { os ->
                    os.write(bodyJson.toByteArray(StandardCharsets.UTF_8))
                    os.flush()
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    return fail(AiGatewayErrorCategory.UNSAFE_URL, "HTTP redirects are blocked for security (HTTP $code).")
                }
                val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
                val responseBody = readStreamBounded(stream, MAX_RESPONSE_BYTES)
                if (code in 200..299) {
                    val replyText = when {
                        isGemini -> parseGeminiReply(responseBody)
                        isAnthropic -> parseAnthropicReply(responseBody)
                        else -> parseOpenAiReply(responseBody)
                    }
                    if (replyText.isBlank()) {
                        fail(AiGatewayErrorCategory.PROVIDER_ERROR, "Provider returned an empty reply.")
                    } else {
                        AiGatewayTransportResult.Success(
                            replyText = replyText,
                            latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(0L),
                            protocolUsed = when {
                                isGemini -> "google_gemini_rest"
                                isAnthropic -> "anthropic_messages"
                                else -> "openai_compatible"
                            },
                            modelUsed = request.modelId
                        )
                    }
                } else {
                    val detail = extractErrorDetail(code, responseBody)
                    when (code) {
                        401, 403 -> fail(AiGatewayErrorCategory.INVALID_KEY, "Provider rejected the API key ($detail).")
                        408 -> fail(AiGatewayErrorCategory.TIMEOUT, "Provider timed out ($detail).")
                        429 -> fail(AiGatewayErrorCategory.PROVIDER_ERROR, "Provider rate limit reached ($detail).")
                        in 500..599 -> fail(AiGatewayErrorCategory.PROVIDER_ERROR, "Provider server error ($detail).")
                        else -> fail(AiGatewayErrorCategory.PROVIDER_ERROR, detail)
                    }
                }
            } finally {
                finished.set(true)
                watcher.interrupt()
                conn.disconnect()
            }
        } catch (err: SocketTimeoutException) {
            if (cancelFlag.get()) {
                fail(AiGatewayErrorCategory.CANCELLED, "Request cancelled.")
            } else {
                fail(AiGatewayErrorCategory.TIMEOUT, "Request timed out after ${request.timeoutSeconds}s.")
            }
        } catch (err: java.net.UnknownHostException) {
            fail(AiGatewayErrorCategory.NETWORK_ERROR, "Could not resolve the provider host (offline?).")
        } catch (err: IOException) {
            if (cancelFlag.get()) {
                fail(AiGatewayErrorCategory.CANCELLED, "Request cancelled.")
            } else {
                fail(AiGatewayErrorCategory.NETWORK_ERROR, err.message ?: "Network error.")
            }
        } catch (err: Exception) {
            fail(AiGatewayErrorCategory.NETWORK_ERROR, err::class.java.simpleName + ": ${err.message ?: "unexpected error"}")
        }
    }
}
