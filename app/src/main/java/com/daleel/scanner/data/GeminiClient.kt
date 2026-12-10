package com.daleel.scanner.data

import com.daleel.scanner.domain.AiProductParser
import com.daleel.scanner.domain.AiResult
import com.daleel.scanner.domain.ProductKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed interface AiOutcome {
    data class Success(val result: AiResult, val model: String) : AiOutcome
    data class InvalidKey(val detail: String) : AiOutcome
    data class RateLimited(val detail: String) : AiOutcome
    data object Offline : AiOutcome
    /** detail is a short technical reason (HTTP code and Google's message) to help fix problems. */
    data class Failed(val detail: String) : AiOutcome
}

sealed interface KeyCheck {
    data class Ok(val model: String) : KeyCheck
    data class Invalid(val detail: String) : KeyCheck
    data object Offline : KeyCheck
    data class Failed(val detail: String) : KeyCheck
}

/**
 * Sends a product photo to Google Gemini (free tier, the user's own key) and parses the answer.
 * It asks Google which models this key can use, then tries the best ones in turn, so a model
 * that is busy, renamed or outside the free tier doesn't stop the scan.
 */
class GeminiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var cachedModels: Pair<String, List<String>>? = null

    /** Checks the key with a free call that lists models, and returns the model Daleel would use. */
    suspend fun checkKey(apiKey: String): KeyCheck = withContext(Dispatchers.IO) {
        try {
            when (val r = listModels(apiKey)) {
                is ModelList.Ok -> KeyCheck.Ok(candidates(r.names).first())
                is ModelList.Invalid -> KeyCheck.Invalid(r.detail)
                is ModelList.Failed -> KeyCheck.Failed(r.detail)
            }
        } catch (e: UnknownHostException) {
            KeyCheck.Offline
        } catch (e: IOException) {
            KeyCheck.Failed(e.javaClass.simpleName + (e.message?.let { ": $it" } ?: ""))
        }
    }

    suspend fun analyse(apiKey: String, jpegBase64: String, kind: ProductKind, barcode: String): AiOutcome =
        withContext(Dispatchers.IO) {
            val models = try {
                when (val r = modelsFor(apiKey)) {
                    is ModelList.Ok -> candidates(r.names)
                    is ModelList.Invalid -> return@withContext AiOutcome.InvalidKey(r.detail)
                    is ModelList.Failed -> candidates(emptyList()) // still try the usual names
                }
            } catch (e: UnknownHostException) {
                return@withContext AiOutcome.Offline
            } catch (e: IOException) {
                candidates(emptyList())
            }

            val body = requestBody(jpegBase64, kind)
            var lastDetail = "no model answered"
            var rateLimited = false

            for (model in models.take(MAX_TRIES)) {
                val request = Request.Builder()
                    .url("$BASE/models/$model:generateContent")
                    .header("x-goog-api-key", apiKey)
                    .post(body.toRequestBody("application/json".toMediaType()))
                    .build()
                try {
                    client.newCall(request).execute().use { response ->
                        val text = response.body?.string().orEmpty()
                        val code = response.code
                        if (code == 200) {
                            val answer = extractText(text)
                            val parsed = answer?.let { AiProductParser.parse(it, barcode, kind) }
                            if (parsed != null) return@withContext AiOutcome.Success(parsed, model)
                            lastDetail = "$model: unreadable answer" + (blockReason(text)?.let { " ($it)" } ?: "")
                        } else {
                            val message = errorMessage(text)
                            lastDetail = "$model: HTTP $code" + (message?.let { " – $it" } ?: "")
                            if (isInvalidKey(code, text)) return@withContext AiOutcome.InvalidKey(lastDetail)
                            if (code == 429) rateLimited = true
                            // 404 / 400 not found, 429 no free quota on this model, 5xx busy: try the next model.
                        }
                    }
                } catch (e: UnknownHostException) {
                    return@withContext AiOutcome.Offline
                } catch (e: IOException) {
                    lastDetail = "$model: ${e.javaClass.simpleName}" + (e.message?.let { " – $it" } ?: "")
                }
            }
            if (rateLimited) AiOutcome.RateLimited(lastDetail) else AiOutcome.Failed(lastDetail)
        }

    private fun requestBody(jpegBase64: String, kind: ProductKind): String = buildJsonObject {
        putJsonArray("contents") {
            addJsonObject {
                put("role", "user")
                putJsonArray("parts") {
                    addJsonObject {
                        putJsonObject("inline_data") {
                            put("mime_type", "image/jpeg")
                            put("data", jpegBase64)
                        }
                    }
                    addJsonObject { put("text", AiProductParser.prompt(kind)) }
                }
            }
        }
        putJsonObject("generationConfig") {
            put("responseMimeType", "application/json")
            put("temperature", 0.2)
        }
    }.toString()

    private sealed interface ModelList {
        data class Ok(val names: List<String>) : ModelList
        data class Invalid(val detail: String) : ModelList
        data class Failed(val detail: String) : ModelList
    }

    private fun modelsFor(apiKey: String): ModelList {
        cachedModels?.let { (key, names) -> if (key == apiKey) return ModelList.Ok(names) }
        val result = listModels(apiKey)
        if (result is ModelList.Ok) cachedModels = apiKey to result.names
        return result
    }

    /** Names (without "models/") of the models this key can call generateContent on. */
    private fun listModels(apiKey: String): ModelList {
        val request = Request.Builder()
            .url("$BASE/models?pageSize=200")
            .header("x-goog-api-key", apiKey)
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (response.code != 200) {
                val detail = "HTTP ${response.code}" + (errorMessage(text)?.let { " – $it" } ?: "")
                return if (isInvalidKey(response.code, text)) ModelList.Invalid(detail) else ModelList.Failed(detail)
            }
            val models = try {
                (json.parseToJsonElement(text).jsonObject["models"] as? JsonArray).orEmpty()
            } catch (e: Exception) {
                emptyList()
            }
            val names = models.mapNotNull { m ->
                val o = m as? JsonObject ?: return@mapNotNull null
                val methods = (o["supportedGenerationMethods"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content }.orEmpty()
                val name = (o["name"] as? JsonPrimitive)?.content?.removePrefix("models/")
                if (name != null && "generateContent" in methods) name else null
            }
            return ModelList.Ok(names)
        }
    }

    /**
     * Best first: Google's "latest Flash" aliases, then stable Flash models (newest version first),
     * then Flash-Lite. When the key's model list is known, only models in it are used.
     */
    private fun candidates(available: List<String>): List<String> {
        val skip = Regex("image|tts|audio|live|embedding|thinking|exp|learnlm|gemma|veo|imagen", RegexOption.IGNORE_CASE)
        val preferred = listOf("gemini-flash-latest", "gemini-2.5-flash", "gemini-flash-lite-latest", "gemini-2.5-flash-lite", "gemini-2.0-flash")
        if (available.isEmpty()) return preferred
        val version = Regex("gemini-(\\d+(?:\\.\\d+)?)")
        val flash = available
            .filter { it.contains("flash") && !skip.containsMatchIn(it) }
            .sortedWith(
                compareBy<String> { it.contains("lite") }                 // full Flash before Lite
                    .thenBy { it.contains("preview") }                    // stable before preview
                    .thenByDescending { version.find(it)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0 }
            )
        val ordered = (preferred.filter { it in available } + flash).distinct()
        return ordered.ifEmpty { preferred }
    }

    private fun isInvalidKey(code: Int, text: String) =
        code == 401 || code == 403 && text.contains("API key", ignoreCase = true) ||
            text.contains("API_KEY_INVALID") || text.contains("API key not valid", ignoreCase = true)

    /** Google's error message, shortened, e.g. "The model is overloaded. Please try again later." */
    private fun errorMessage(text: String): String? = try {
        val err = json.parseToJsonElement(text).jsonObject["error"] as? JsonObject
        (err?.get("message") as? JsonPrimitive)?.content?.take(160)
    } catch (e: Exception) {
        text.take(120).takeIf { it.isNotBlank() }
    }

    /** Why Gemini returned no text, if it says (e.g. SAFETY). */
    private fun blockReason(text: String): String? = try {
        val root = json.parseToJsonElement(text).jsonObject
        val feedback = (root["promptFeedback"] as? JsonObject)?.get("blockReason") as? JsonPrimitive
        val finish = ((root["candidates"] as? JsonArray)?.firstOrNull() as? JsonObject)?.get("finishReason") as? JsonPrimitive
        feedback?.content ?: finish?.content
    } catch (e: Exception) {
        null
    }

    /** Joins the text parts of the first candidate, skipping any "thought" parts. */
    private fun extractText(responseJson: String): String? = try {
        val root = json.parseToJsonElement(responseJson).jsonObject
        val parts = ((root["candidates"] as? JsonArray)?.firstOrNull() as? JsonObject)
            ?.get("content")?.jsonObject?.get("parts") as? JsonArray
        parts?.mapNotNull { part ->
            val o = part as? JsonObject ?: return@mapNotNull null
            if ((o["thought"] as? JsonPrimitive)?.booleanOrNull == true) null
            else (o["text"] as? JsonPrimitive)?.content
        }?.joinToString("")?.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val BASE = "https://generativelanguage.googleapis.com/v1beta"
        const val MAX_TRIES = 4
    }
}
