package com.example

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

class ElevenLabsService(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private var mediaPlayer: MediaPlayer? = null

    /**
     * Sends a text-to-speech request to ElevenLabs, streams/downloads the audio response,
     * saves it to a cache file, and plays it back using Android MediaPlayer.
     */
    suspend fun speak(
        text: String,
        apiKey: String,
        voiceId: String,
        modelId: String,
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        withContext(Dispatchers.IO) {
            try {
                // Stop any current playback first
                stop()

                val url = "https://api.elevenlabs.io/v1/text-to-speech/$voiceId/stream"
                
                // Build JSON payload
                val jsonPayload = JSONObject().apply {
                    put("text", text)
                    put("model_id", modelId)
                    
                    val voiceSettings = JSONObject().apply {
                        put("stability", 0.45)
                        put("similarity_boost", 0.85)
                        put("style", 0.15)
                        put("use_speaker_boost", true)
                    }
                    put("voice_settings", voiceSettings)
                }

                val mediaType = "application/json; charset=utf-8".toMediaType()
                val body = jsonPayload.toString().toRequestBody(mediaType)

                val request = Request.Builder()
                    .url(url)
                    .addHeader("xi-api-key", apiKey)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("accept", "audio/mpeg")
                    .post(body)
                    .build()

                val response = client.newCall(request).execute()
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    val code = response.code
                    throw IOException("ElevenLabs API call failed with code $code: $errBody")
                }

                val responseBody = response.body ?: throw IOException("Empty response body from ElevenLabs")
                
                // Write stream to a temporary mp3 file in cache directory
                val tempFile = File.createTempFile("elevenlabs_temp", ".mp3", context.cacheDir)
                tempFile.deleteOnExit()

                FileOutputStream(tempFile).use { outputStream ->
                    responseBody.byteStream().use { inputStream ->
                        val buffer = ByteArray(16 * 1024)
                        var bytesRead: Int
                        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                            outputStream.write(buffer, 0, bytesRead)
                        }
                    }
                }

                // Play the temporary file using MediaPlayer on the Main Thread
                withContext(Dispatchers.Main) {
                    playAudioFile(tempFile, onDone, onError)
                }

            } catch (e: Exception) {
                Log.e("ElevenLabsService", "Error during ElevenLabs TTS", e)
                withContext(Dispatchers.Main) {
                    onError(e.localizedMessage ?: e.message ?: "Unknown error")
                }
            }
        }
    }

    private fun playAudioFile(file: File, onDone: () -> Unit, onError: (String) -> Unit) {
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepareAsync()
                setOnPreparedListener {
                    start()
                }
                setOnCompletionListener {
                    stop()
                    onDone()
                    try { file.delete() } catch (e: Exception) {}
                }
                setOnErrorListener { mp, what, extra ->
                    Log.e("ElevenLabsService", "MediaPlayer error: what=$what, extra=$extra")
                    stop()
                    onError("MediaPlayer error: what=$what, extra=$extra")
                    try { file.delete() } catch (e: Exception) {}
                    true
                }
            }
        } catch (e: Exception) {
            Log.e("ElevenLabsService", "Error preparing MediaPlayer", e)
            onError(e.localizedMessage ?: "Failed to prepare audio player")
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            Log.e("ElevenLabsService", "Error stopping MediaPlayer", e)
        } finally {
            mediaPlayer = null
        }
    }
}
