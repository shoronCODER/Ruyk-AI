package com.example

import android.content.Context
import android.content.SharedPreferences

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("ruyk_ai_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_API_KEY = "api_key"
        private const val KEY_MODEL = "model"
        private const val KEY_SYSTEM_PROMPT = "system_prompt"
        private const val KEY_TEMPERATURE = "temperature"
        private const val KEY_MAX_TOKENS = "max_tokens"
        
        private const val KEY_STARTUP_INTRO = "startup_intro"
        private const val KEY_TTS_LANGUAGE = "tts_language"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_SPEECH_PITCH = "speech_pitch"
        private const val KEY_AUTO_READ = "auto_read"
        
        private const val KEY_TTS_ENGINE = "tts_engine"
        private const val KEY_ELEVENLABS_API_KEY = "elevenlabs_api_key"
        private const val KEY_ELEVENLABS_VOICE_ID = "elevenlabs_voice_id"
        private const val KEY_ELEVENLABS_MODEL = "elevenlabs_model"
        
        private const val KEY_RESOLUTION = "camera_resolution"
        private const val KEY_DRAW_MODE = "draw_mode"
        private const val KEY_STROKE_THICKNESS = "stroke_thickness"
        private const val KEY_GLOW_INTENSITY = "glow_intensity"
        private const val KEY_FLASHLIGHT = "flashlight"
        
        private const val KEY_CUSTOM_INTRO_PATH = "custom_intro_path"
        private const val KEY_USE_CUSTOM_INTRO_FILE = "use_custom_intro_file"
        
        // Session-level tracker to play intro only once per app launch
        var isIntroPlayedThisSession = false
        
        const val DEFAULT_SYSTEM_PROMPT = "You are Ruyk, a smart AI vision assistant created by Boss SHORON. Analyze the image and user query, then respond in clear, polite, and fluent Bengali."
    }

    var apiKey: String
        get() = prefs.getString(KEY_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_API_KEY, value).apply()

    var model: String
        get() = prefs.getString(KEY_MODEL, "gemini-1.5-flash") ?: "gemini-1.5-flash"
        set(value) = prefs.edit().putString(KEY_MODEL, value).apply()

    var systemPrompt: String
        get() = prefs.getString(KEY_SYSTEM_PROMPT, DEFAULT_SYSTEM_PROMPT) ?: DEFAULT_SYSTEM_PROMPT
        set(value) = prefs.edit().putString(KEY_SYSTEM_PROMPT, value).apply()

    var temperature: Float
        get() = prefs.getFloat(KEY_TEMPERATURE, 0.4f)
        set(value) = prefs.edit().putFloat(KEY_TEMPERATURE, value).apply()

    var maxTokens: Int
        get() = prefs.getInt(KEY_MAX_TOKENS, 1024)
        set(value) = prefs.edit().putInt(KEY_MAX_TOKENS, value).apply()

    var isStartupIntroEnabled: Boolean
        get() = prefs.getBoolean(KEY_STARTUP_INTRO, true)
        set(value) = prefs.edit().putBoolean(KEY_STARTUP_INTRO, value).apply()

    var ttsLanguage: String
        get() = prefs.getString(KEY_TTS_LANGUAGE, "bn-BD") ?: "bn-BD"
        set(value) = prefs.edit().putString(KEY_TTS_LANGUAGE, value).apply()

    var speechRate: Float
        get() = prefs.getFloat(KEY_SPEECH_RATE, 0.8f)
        set(value) = prefs.edit().putFloat(KEY_SPEECH_RATE, value).apply()

    var speechPitch: Float
        get() = prefs.getFloat(KEY_SPEECH_PITCH, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_SPEECH_PITCH, value).apply()

    var isAutoReadEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_READ, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_READ, value).apply()

    var ttsEngine: String
        get() = prefs.getString(KEY_TTS_ENGINE, "ElevenLabs") ?: "ElevenLabs"
        set(value) = prefs.edit().putString(KEY_TTS_ENGINE, value).apply()

    var elevenLabsApiKey: String
        get() = prefs.getString(KEY_ELEVENLABS_API_KEY, "sk_b19f33a922547d4eaa1cdd505b37099067feee4840160ee3") ?: "sk_b19f33a922547d4eaa1cdd505b37099067feee4840160ee3"
        set(value) = prefs.edit().putString(KEY_ELEVENLABS_API_KEY, value).apply()

    var elevenLabsVoiceId: String
        get() = prefs.getString(KEY_ELEVENLABS_VOICE_ID, "biju_s_id_placeholder") ?: "biju_s_id_placeholder"
        set(value) = prefs.edit().putString(KEY_ELEVENLABS_VOICE_ID, value).apply()

    var elevenLabsModel: String
        get() = prefs.getString(KEY_ELEVENLABS_MODEL, "eleven_multilingual_v2") ?: "eleven_multilingual_v2"
        set(value) = prefs.edit().putString(KEY_ELEVENLABS_MODEL, value).apply()

    var cameraResolution: String
        get() = prefs.getString(KEY_RESOLUTION, "High") ?: "High"
        set(value) = prefs.edit().putString(KEY_RESOLUTION, value).apply()

    var defaultDrawMode: String
        get() = prefs.getString(KEY_DRAW_MODE, "Freehand") ?: "Freehand"
        set(value) = prefs.edit().putString(KEY_DRAW_MODE, value).apply()

    var strokeThickness: Float
        get() = prefs.getFloat(KEY_STROKE_THICKNESS, 8.0f)
        set(value) = prefs.edit().putFloat(KEY_STROKE_THICKNESS, value).apply()

    var glowIntensity: Float
        get() = prefs.getFloat(KEY_GLOW_INTENSITY, 4.0f)
        set(value) = prefs.edit().putFloat(KEY_GLOW_INTENSITY, value).apply()

    var isFlashlightEnabled: Boolean
        get() = prefs.getBoolean(KEY_FLASHLIGHT, false)
        set(value) = prefs.edit().putBoolean(KEY_FLASHLIGHT, value).apply()

    var customIntroPath: String
        get() = prefs.getString(KEY_CUSTOM_INTRO_PATH, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_INTRO_PATH, value).apply()

    var useCustomIntroFile: Boolean
        get() = prefs.getBoolean(KEY_USE_CUSTOM_INTRO_FILE, false)
        set(value) = prefs.edit().putBoolean(KEY_USE_CUSTOM_INTRO_FILE, value).apply()

    fun resetToDefault() {
        prefs.edit().clear().apply()
    }
}
