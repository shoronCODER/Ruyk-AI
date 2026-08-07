package com.example

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TtsManager(
    private val context: Context,
    private val onInitSuccess: () -> Unit = {}
) {

    private val settingsManager = SettingsManager(context)
    private val elevenLabsService = ElevenLabsService(context)
    private val mainScope = CoroutineScope(Dispatchers.Main)

    init {
        // Since we are not using Native TTS anymore, we immediately trigger onInitSuccess
        onInitSuccess()
    }

    fun speak(text: String, languageCode: String, rate: Float, pitch: Float, onDone: () -> Unit = {}) {
        // Stop any current ElevenLabs/Custom Intro playback
        stop()

        if (settingsManager.elevenLabsApiKey.isNotEmpty()) {
            mainScope.launch {
                elevenLabsService.speak(
                    text = text,
                    apiKey = settingsManager.elevenLabsApiKey,
                    voiceId = settingsManager.elevenLabsVoiceId,
                    modelId = settingsManager.elevenLabsModel,
                    onDone = onDone,
                    onError = { error ->
                        Log.e("TtsManager", "ElevenLabs TTS failed: $error")
                        onDone()
                    }
                )
            }
        } else {
            Log.e("TtsManager", "ElevenLabs API Key is missing. Cannot speak!")
            mainScope.launch {
                android.widget.Toast.makeText(context, "ElevenLabs API Key is missing! Configure it in Settings.", android.widget.Toast.LENGTH_LONG).show()
            }
            onDone()
        }
    }

    private var customIntroPlayer: android.media.MediaPlayer? = null

    fun playCustomIntro(filePath: String, onDone: () -> Unit = {}) {
        stop()
        try {
            val file = java.io.File(filePath)
            if (file.exists()) {
                customIntroPlayer = android.media.MediaPlayer().apply {
                    setDataSource(filePath)
                    prepareAsync()
                    setOnPreparedListener {
                        start()
                    }
                    setOnCompletionListener {
                        it.release()
                        if (customIntroPlayer == it) {
                            customIntroPlayer = null
                        }
                        onDone()
                    }
                    setOnErrorListener { mp, what, extra ->
                        Log.e("TtsManager", "Custom intro player error: what=$what, extra=$extra")
                        mp.release()
                        if (customIntroPlayer == mp) {
                            customIntroPlayer = null
                        }
                        onDone()
                        true
                    }
                }
            } else {
                Log.e("TtsManager", "Custom intro file not found: $filePath")
            }
        } catch (e: Exception) {
            Log.e("TtsManager", "Error playing custom intro", e)
        }
    }

    fun stop() {
        elevenLabsService.stop()
        try {
            customIntroPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            Log.e("TtsManager", "Error stopping custom intro player", e)
        } finally {
            customIntroPlayer = null
        }
    }

    fun shutdown() {
        elevenLabsService.stop()
        try {
            customIntroPlayer?.release()
        } catch (e: Exception) {}
        customIntroPlayer = null
    }
}
