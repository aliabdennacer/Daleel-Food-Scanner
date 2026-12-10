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
import java.util.concurrent.TimeUnit

sealed interface AiOutcome {
    data class Success(val result: AiResult) : AiOutcome
    data object InvalidKey : AiOutcome
    data object RateLimited : AiOutcome
    data object Failed : AiOutcome
}

/** Sends a product photo to Google Gemini (free tier with the user's own key) and parses the answer. */
class GeminiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun analyse(apiKey: String, jpegBase64: String, kind: ProductKind, barcode: String): AiOutcome =
        withContext(Dispatchers.IO) {
            val body = buildJsonObject {
                putJsonArray("contents") {
                    addJsonObject {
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

            // The first model is Google's "latest Flash" alias; the others are fallbacks if it isn't available.
            for (model in MODELS) {
                val request = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
                    .header("x-goog-api-key", apiKey)
                    .post(body.toRequestBody("application/json".toMediaType()))
                    .build()
                try {
                    client.newCall(request).execute().use { response ->
                        val text = response.body?.string().orEmpty()
                        when (response.code) {
                            200 -> {
                                val answer = extractText(text) ?: return@withContext AiOutcome.Failed
                                val parsed = AiProductParser.parse(answer, barcode, kind) ?: return@withContext AiOutcome.Failed
                                return@withContext AiOutcome.Success(parsed)
                            }
                            400 -> if (text.contains("API_KEY_INVALID") || text.contains("API key not valid")) {
                                return@withContext AiOutcome.InvalidKey
                            } else {
                                return@withContext AiOutcome.Failed
                            }
                            401, 403 -> return@withContext AiOutcome.InvalidKey
                            429 -> return@withContext AiOutcome.RateLimited
                            404 -> Unit // model not available for this key: try the next one
                            else -> return@withContext AiOutcome.Failed
                        }
                    }
                } catch (e: IOException) {
                    return@withContext AiOutcome.Failed
                }
            }
            AiOutcome.Failed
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
        val MODELS = listOf("gemini-flash-latest", "gemini-2.5-flash", "gemini-2.0-flash")
    }
}
