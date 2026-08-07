package com.example

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

class GeminiService(private val settingsManager: SettingsManager) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Resolves user-facing model name to the actual functional Gemini model.
     */
    private fun resolveModel(modelName: String): String {
        return when (modelName) {
            "gemini-1.5-flash" -> "gemini-3.5-flash"
            "gemini-1.5-pro" -> "gemini-3.1-pro-preview"
            else -> "gemini-3.5-flash" // Safe default
        }
    }

    /**
     * Sends a multimodal request to the Gemini API and streams the text response.
     * Accepts:
     * - userPrompt: Text or voice query
     * - imageBase64: Optional base64 encoded snapshot
     */
    fun streamResponse(userPrompt: String, imageBase64: String?): Flow<String> = flow {
        val customKey = settingsManager.apiKey.trim()
        val apiKey = if (customKey.isNotEmpty()) customKey else BuildConfig.GEMINI_API_KEY
        
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            emit("Error: No Gemini API Key provided. Please set your key in Settings or the Secrets panel.")
            return@flow
        }

        val modelSelected = resolveModel(settingsManager.model)
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelSelected:streamGenerateContent?key=$apiKey"

        // Build Payload using native org.json for zero-dependency safety
        val requestJson = JSONObject()
        
        // Contents
        val contentsArray = JSONArray()
        val contentObj = JSONObject()
        val partsArray = JSONArray()

        // 1. User Text Prompt Part
        val textPart = JSONObject()
        textPart.put("text", userPrompt)
        partsArray.put(textPart)

        // 2. Image Part (if present)
        if (!imageBase64.isNullOrEmpty()) {
            val imagePart = JSONObject()
            val inlineData = JSONObject()
            inlineData.put("mimeType", "image/jpeg")
            inlineData.put("data", imageBase64)
            imagePart.put("inlineData", inlineData)
            partsArray.put(imagePart)
        }

        contentObj.put("parts", partsArray)
        contentsArray.put(contentObj)
        requestJson.put("contents", contentsArray)

        // System Instruction Part
        val sysPromptText = settingsManager.systemPrompt
        if (sysPromptText.isNotEmpty()) {
            val sysInstruction = JSONObject()
            val sysPartsArray = JSONArray()
            val sysTextPart = JSONObject()
            sysTextPart.put("text", sysPromptText)
            sysPartsArray.put(sysTextPart)
            sysInstruction.put("parts", sysPartsArray)
            requestJson.put("systemInstruction", sysInstruction)
        }

        // Generation Config Part
        val genConfig = JSONObject()
        genConfig.put("temperature", settingsManager.temperature.toDouble())
        genConfig.put("maxOutputTokens", settingsManager.maxTokens)
        requestJson.put("generationConfig", genConfig)

        val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    emit("API Error (${response.code}): $errBody")
                    return@flow
                }

                val bodyStream = response.body?.byteStream()
                if (bodyStream == null) {
                    emit("Error: Response body is null")
                    return@flow
                }

                BufferedReader(InputStreamReader(bodyStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val cleanedLine = line!!.trim()
                        if (cleanedLine.isEmpty()) continue

                        // Try to extract text chunk
                        val textChunk = parseChunk(cleanedLine)
                        if (textChunk != null) {
                            emit(textChunk)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            emit("Error connecting to Gemini API: ${e.localizedMessage}")
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Parses a single streaming line which is wrapped in array structures.
     */
    private fun parseChunk(line: String): String? {
        var clean = line
        // Remove leading stream array characters
        if (clean.startsWith("[")) {
            clean = clean.substring(1)
        }
        if (clean.startsWith(",")) {
            clean = clean.substring(1)
        }
        if (clean.endsWith("]")) {
            clean = clean.substring(0, clean.length - 1)
        }
        clean = clean.trim()
        if (clean.isEmpty()) return null

        try {
            val json = JSONObject(clean)
            val candidates = json.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val candidate = candidates.getJSONObject(0)
                val content = candidate.optJSONObject("content")
                if (content != null) {
                    val parts = content.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        val part = parts.getJSONObject(0)
                        return part.optString("text", null)
                    }
                }
            }
        } catch (e: Exception) {
            // Regex fallback for stream array anomalies or split chunks
            try {
                val textRegex = "\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"".toRegex()
                val match = textRegex.find(clean)
                if (match != null) {
                    val escapedText = match.groupValues[1]
                    // Basic unescape
                    return escapedText
                        .replace("\\n", "\n")
                        .replace("\\t", "\t")
                        .replace("\\\"", "\"")
                }
            } catch (ex: Exception) {
                Log.e("GeminiService", "Regex chunk parse failure", ex)
            }
        }
        return null
    }
}
