package com.example

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.util.Log
import android.widget.Toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsManager: SettingsManager,
    ttsManager: TtsManager,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // State bindings
    var apiKey by remember { mutableStateOf(settingsManager.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    
    var selectedModel by remember { mutableStateOf(settingsManager.model) }
    var systemPrompt by remember { mutableStateOf(settingsManager.systemPrompt) }
    var temperature by remember { mutableFloatStateOf(settingsManager.temperature) }
    var maxTokens by remember { mutableIntStateOf(settingsManager.maxTokens) }

    var startupIntroEnabled by remember { mutableStateOf(settingsManager.isStartupIntroEnabled) }
    var ttsLanguage by remember { mutableStateOf(settingsManager.ttsLanguage) }
    var speechRate by remember { mutableFloatStateOf(settingsManager.speechRate) }
    var speechPitch by remember { mutableFloatStateOf(settingsManager.speechPitch) }
    var autoReadEnabled by remember { mutableStateOf(settingsManager.isAutoReadEnabled) }

    var ttsEngine by remember { mutableStateOf("ElevenLabs") }
    var elevenLabsApiKey by remember { mutableStateOf(settingsManager.elevenLabsApiKey) }
    var showElevenLabsApiKey by remember { mutableStateOf(false) }
    var elevenLabsVoiceId by remember { mutableStateOf(settingsManager.elevenLabsVoiceId) }
    var elevenLabsModel by remember { mutableStateOf(settingsManager.elevenLabsModel) }

    var cameraResolution by remember { mutableStateOf(settingsManager.cameraResolution) }
    var defaultDrawMode by remember { mutableStateOf(settingsManager.defaultDrawMode) }
    var strokeThickness by remember { mutableFloatStateOf(settingsManager.strokeThickness) }
    var glowIntensity by remember { mutableFloatStateOf(settingsManager.glowIntensity) }
    var flashlightEnabled by remember { mutableStateOf(settingsManager.isFlashlightEnabled) }

    var customIntroPath by remember { mutableStateOf(settingsManager.customIntroPath) }
    var useCustomIntroFile by remember { mutableStateOf(settingsManager.useCustomIntroFile) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val destinationFile = java.io.File(context.filesDir, "custom_intro.mp3")
                inputStream?.use { input ->
                    destinationFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                customIntroPath = destinationFile.absolutePath
                Toast.makeText(context, "Intro voice clip uploaded successfully!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("SettingsScreen", "Error copying audio file", e)
                Toast.makeText(context, "Upload failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Save changes when modified
    fun saveAll() {
        settingsManager.apiKey = apiKey
        settingsManager.model = selectedModel
        settingsManager.systemPrompt = systemPrompt
        settingsManager.temperature = temperature
        settingsManager.maxTokens = maxTokens
        settingsManager.isStartupIntroEnabled = startupIntroEnabled
        settingsManager.ttsLanguage = ttsLanguage
        settingsManager.speechRate = speechRate
        settingsManager.speechPitch = speechPitch
        settingsManager.isAutoReadEnabled = autoReadEnabled
        settingsManager.ttsEngine = ttsEngine
        settingsManager.elevenLabsApiKey = elevenLabsApiKey
        settingsManager.elevenLabsVoiceId = elevenLabsVoiceId
        settingsManager.elevenLabsModel = elevenLabsModel
        settingsManager.cameraResolution = cameraResolution
        settingsManager.defaultDrawMode = defaultDrawMode
        settingsManager.strokeThickness = strokeThickness
        settingsManager.glowIntensity = glowIntensity
        settingsManager.isFlashlightEnabled = flashlightEnabled
        settingsManager.customIntroPath = customIntroPath
        settingsManager.useCustomIntroFile = useCustomIntroFile
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "RUYK SETTINGS",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            color = NeonCyan
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        saveAll()
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = NeonCyan
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = BackgroundDark
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    saveAll()
                    Toast.makeText(context, "Settings Saved Successfully!", Toast.LENGTH_SHORT).show()
                },
                containerColor = ElectricPurple,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Save, contentDescription = "Save Settings", tint = Color.White) },
                text = { Text("SAVE SETTINGS", fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
            )
        },
        containerColor = BackgroundDark
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // A. API & AI MODEL MANAGEMENT
            GlassCard(title = "AI Model Settings", icon = Icons.Default.SmartToy) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // API Key
                    Text("Google AI Studio Gemini API Key", color = TextSecondary, fontSize = 12.sp)
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Paste your API Key here...", color = TextSecondary) },
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle API Key Visibility",
                                    tint = NeonCyan
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = GlassStroke,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = Color(0x05FFFFFF),
                            unfocusedContainerColor = Color(0x05FFFFFF)
                        ),
                        singleLine = true
                    )

                    // Model Selector
                    Text("AI Engine Model", color = TextSecondary, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("gemini-1.5-flash", "gemini-1.5-pro").forEach { item ->
                            val isSelected = selectedModel == item
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) NeonCyan.copy(0.15f) else GlassWhite)
                                    .border(1.dp, if (isSelected) NeonCyan else GlassStroke, RoundedCornerShape(8.dp))
                                    .clickable { selectedModel = item }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (item == "gemini-1.5-flash") "1.5 Flash (Default)" else "1.5 Pro",
                                    color = if (isSelected) NeonCyan else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Personality System Prompt
                    Text("AI Personality (System Prompt)", color = TextSecondary, fontSize = 12.sp)
                    OutlinedTextField(
                        value = systemPrompt,
                        onValueChange = { systemPrompt = it },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = GlassStroke,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = Color(0x05FFFFFF),
                            unfocusedContainerColor = Color(0x05FFFFFF)
                        )
                    )

                    // Temperature Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Creativity / Temperature", color = TextSecondary, fontSize = 12.sp)
                        Text(String.format("%.1f", temperature), color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Slider(
                        value = temperature,
                        onValueChange = { temperature = it },
                        valueRange = 0.0f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = GlassStroke
                        )
                    )

                    // Max Tokens Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Max Generation Tokens", color = TextSecondary, fontSize = 12.sp)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(256, 512, 1024, 2048).forEach { tokenValue ->
                                val isSelected = maxTokens == tokenValue
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isSelected) ElectricPurple.copy(0.2f) else GlassWhite)
                                        .border(1.dp, if (isSelected) ElectricPurple else GlassStroke, RoundedCornerShape(4.dp))
                                        .clickable { maxTokens = tokenValue }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(tokenValue.toString(), color = if (isSelected) ElectricPurple else TextPrimary, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }

            // B. AUDIO & VOICE SETTINGS
            GlassCard(title = "Audio & Voice Settings", icon = Icons.Default.VolumeUp) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Startup Intro Speech Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Play Startup Greeting Voice", color = TextPrimary, fontSize = 14.sp)
                            Text("Greeting on Ruyk activation", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = startupIntroEnabled,
                            onCheckedChange = { startupIntroEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ElectricPurple,
                                checkedTrackColor = ElectricPurple.copy(0.4f),
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = GlassWhite
                            )
                        )
                    }

                    if (startupIntroEnabled) {
                        // Custom intro audio option
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Use Uploaded Audio Clip", color = TextPrimary, fontSize = 13.sp)
                                Text("Play local audio file instead of AI TTS voice", color = TextSecondary, fontSize = 10.sp)
                            }
                            Switch(
                                checked = useCustomIntroFile,
                                onCheckedChange = { useCustomIntroFile = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ElectricPurple,
                                    checkedTrackColor = ElectricPurple.copy(0.4f),
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = GlassWhite
                                )
                            )
                        }

                        if (useCustomIntroFile) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GlassWhite)
                                    .border(1.dp, GlassStroke, RoundedCornerShape(8.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (customIntroPath.isEmpty()) {
                                    Text(
                                        text = "No custom intro voice clip uploaded yet.",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Button(
                                        onClick = { audioPickerLauncher.launch("audio/*") },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                                    ) {
                                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Upload Voice Clip", fontSize = 12.sp, color = Color.White)
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Uploaded Clip:", color = TextSecondary, fontSize = 10.sp)
                                            Text(
                                                text = java.io.File(customIntroPath).name,
                                                color = TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            IconButton(
                                                onClick = { ttsManager.playCustomIntro(customIntroPath) }
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = "Play Intro Preview", tint = NeonCyan)
                                            }
                                            IconButton(
                                                onClick = { customIntroPath = "" }
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove Intro", tint = Color.Red.copy(0.7f))
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = { audioPickerLauncher.launch("audio/*") },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassStroke)
                                    ) {
                                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextPrimary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Change Voice Clip", fontSize = 12.sp, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }

                    // ElevenLabs Credentials Block (Locked to ElevenLabs)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        // API Key
                        Text("ElevenLabs API Key", color = TextSecondary, fontSize = 12.sp)
                        OutlinedTextField(
                            value = elevenLabsApiKey,
                            onValueChange = { elevenLabsApiKey = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter ElevenLabs API Key...", color = TextSecondary) },
                            visualTransformation = if (showElevenLabsApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showElevenLabsApiKey = !showElevenLabsApiKey }) {
                                    Icon(
                                        imageVector = if (showElevenLabsApiKey) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle API Key Visibility",
                                        tint = ElectricPurple
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricPurple,
                                unfocusedBorderColor = GlassStroke,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = Color(0x05FFFFFF),
                                unfocusedContainerColor = Color(0x05FFFFFF)
                            ),
                            singleLine = true
                        )

                        // Voice ID
                        Text("ElevenLabs Voice ID", color = TextSecondary, fontSize = 12.sp)
                        OutlinedTextField(
                            value = elevenLabsVoiceId,
                            onValueChange = { elevenLabsVoiceId = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Default: nPczCjzI2devNBz1zQrb (Brian)", color = TextSecondary) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricPurple,
                                unfocusedBorderColor = GlassStroke,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = Color(0x05FFFFFF),
                                unfocusedContainerColor = Color(0x05FFFFFF)
                            ),
                            singleLine = true
                        )

                        // Voice Presets list
                        Text("Highly Realistic humanlike Voice Preset", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val presetVoices = listOf(
                                Triple("Biju S", "biju_s_id_placeholder", "Causal Interactive Bengali (Cloned/Custom)")
                            )
                            presetVoices.forEach { (name, id, desc) ->
                                val isSelected = elevenLabsVoiceId == id || elevenLabsVoiceId == "biju_s_id_placeholder"
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) ElectricPurple.copy(0.15f) else GlassWhite)
                                        .border(1.dp, if (isSelected) ElectricPurple else GlassStroke, RoundedCornerShape(8.dp))
                                        .clickable { elevenLabsVoiceId = "biju_s_id_placeholder" }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = name,
                                        color = if (isSelected) ElectricPurple else TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = desc,
                                        color = TextSecondary,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }

                        Text(
                            text = "💡 Biju S is a custom/cloned Bengali voice. Please copy its Voice ID from your ElevenLabs dashboard and paste it into the Voice ID input box above to hear it!",
                            color = NeonCyan,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        // ElevenLabs Model Selector
                        Text("ElevenLabs Voice Model", color = TextSecondary, fontSize = 12.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("eleven_multilingual_v2", "eleven_flash_v2_5", "eleven_v3").forEach { modelOption ->
                                val isSelected = elevenLabsModel == modelOption
                                val label = when (modelOption) {
                                    "eleven_multilingual_v2" -> "Multilingual v2"
                                    "eleven_flash_v2_5" -> "Flash v2.5"
                                    else -> "Eleven v3 (Ultra)"
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) ElectricPurple.copy(0.15f) else GlassWhite)
                                        .border(1.dp, if (isSelected) ElectricPurple else GlassStroke, RoundedCornerShape(8.dp))
                                        .clickable { elevenLabsModel = modelOption }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) ElectricPurple else TextPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    // Language Selector
                    Text("Response Speaking Voice Language", color = TextSecondary, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("bn-BD", "bn-IN", "en-US").forEach { lang ->
                            val isSelected = ttsLanguage == lang
                            val label = when (lang) {
                                "bn-BD" -> "Bengali (BD)"
                                "bn-IN" -> "Bengali (IN)"
                                else -> "English (US)"
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) ElectricPurple.copy(0.15f) else GlassWhite)
                                    .border(1.dp, if (isSelected) ElectricPurple else GlassStroke, RoundedCornerShape(8.dp))
                                    .clickable { ttsLanguage = lang }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) ElectricPurple else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    // Voice tuning (Speech Rate)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Speech Rate", color = TextSecondary, fontSize = 12.sp)
                        Text(String.format("%.1fx", speechRate), color = ElectricPurple, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Slider(
                        value = speechRate,
                        onValueChange = { speechRate = it },
                        valueRange = 0.2f..1.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricPurple,
                            activeTrackColor = ElectricPurple,
                            inactiveTrackColor = GlassStroke
                        )
                    )

                    // Voice tuning (Pitch)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Voice Pitch", color = TextSecondary, fontSize = 12.sp)
                        Text(String.format("%.1fx", speechPitch), color = ElectricPurple, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Slider(
                        value = speechPitch,
                        onValueChange = { speechPitch = it },
                        valueRange = 0.5f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricPurple,
                            activeTrackColor = ElectricPurple,
                            inactiveTrackColor = GlassStroke
                        )
                    )

                    // Test Speech and Auto Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Read Output", color = TextPrimary, fontSize = 14.sp)
                            Text("Trigger voice readout instantly when generated", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = autoReadEnabled,
                            onCheckedChange = { autoReadEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ElectricPurple,
                                checkedTrackColor = ElectricPurple.copy(0.4f)
                            )
                        )
                    }

                    Button(
                        onClick = {
                            val sample = if (ttsLanguage.startsWith("bn")) {
                                "হ্যালো স্যার, আমি রুইক, বস শোরন এর তৈরি একটি কৃত্রিম বুদ্ধিমত্তা।"
                            } else {
                                "Hello sir, I am Ruyk, an AI developed by boss SHORON."
                            }
                            ttsManager.speak(sample, ttsLanguage, speechRate, speechPitch)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Test Speech", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("TEST VOICE READOUT")
                    }
                }
            }

            // C. CAMERA & CANVAS DRAW CONTROLS
            GlassCard(title = "Camera & Drawing Controls", icon = Icons.Default.CameraAlt) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Camera Resolution Selector
                    Text("Snapshot Resolution Quality", color = TextSecondary, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Low", "Medium", "High").forEach { res ->
                            val isSelected = cameraResolution == res
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) NeonCyan.copy(0.15f) else GlassWhite)
                                    .border(1.dp, if (isSelected) NeonCyan else GlassStroke, RoundedCornerShape(8.dp))
                                    .clickable { cameraResolution = res }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = res,
                                    color = if (isSelected) NeonCyan else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Default Draw Mode Selector
                    Text("Canvas Gesture Mode", color = TextSecondary, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Freehand", "Bounding Box").forEach { mode ->
                            val isSelected = defaultDrawMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) NeonCyan.copy(0.15f) else GlassWhite)
                                    .border(1.dp, if (isSelected) NeonCyan else GlassStroke, RoundedCornerShape(8.dp))
                                    .clickable { defaultDrawMode = mode }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode,
                                    color = if (isSelected) NeonCyan else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Stroke Thickness
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Neon Line Thickness", color = TextSecondary, fontSize = 12.sp)
                        Text(String.format("%.0f dp", strokeThickness), color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Slider(
                        value = strokeThickness,
                        onValueChange = { strokeThickness = it },
                        valueRange = 2.0f..24.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = GlassStroke
                        )
                    )

                    // Glow intensity
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Neon Glow Aura Blur", color = TextSecondary, fontSize = 12.sp)
                        Text(String.format("%.0f", glowIntensity), color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Slider(
                        value = glowIntensity,
                        onValueChange = { glowIntensity = it },
                        valueRange = 0.0f..15.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = GlassStroke
                        )
                    )

                    // Flashlight
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Default Flash Light Toggle", color = TextPrimary, fontSize = 14.sp)
                            Text("Automatic camera flashlight during viewport", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = flashlightEnabled,
                            onCheckedChange = { flashlightEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeonCyan,
                                checkedTrackColor = NeonCyan.copy(0.4f)
                            )
                        )
                    }
                }
            }

            // D. SYSTEM MAINTENANCE & BRANDING
            GlassCard(title = "App Information & Branding", icon = Icons.Default.Info) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "RUYK AI - LIVE VISION ASSISTANT",
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                    Text("Version: v1.0.0 Pro Edition", color = TextPrimary, fontSize = 12.sp)
                    Text("Engineered by Boss SHORON", color = ElectricPurple, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    
                    Divider(color = GlassStroke, modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        "Need a Gemini API Key? Get one securely from Google AI Studio:",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            // Clear Cache & Reset Settings
                            settingsManager.resetToDefault()
                            apiKey = ""
                            selectedModel = "gemini-1.5-flash"
                            systemPrompt = SettingsManager.DEFAULT_SYSTEM_PROMPT
                            temperature = 0.4f
                            maxTokens = 1024
                            startupIntroEnabled = true
                            ttsLanguage = "bn-BD"
                            speechRate = 0.8f
                            speechPitch = 1.0f
                            autoReadEnabled = true
                            ttsEngine = "ElevenLabs"
                            elevenLabsApiKey = "sk_b19f33a922547d4eaa1cdd505b37099067feee4840160ee3"
                            elevenLabsVoiceId = "biju_s_id_placeholder"
                            elevenLabsModel = "eleven_multilingual_v2"
                            cameraResolution = "High"
                            defaultDrawMode = "Freehand"
                            strokeThickness = 8.0f
                            glowIntensity = 4.0f
                            flashlightEnabled = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6B1A1A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Reset Settings", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("RESET TO DEFAULTS & WIPE CACHE")
                    }
                }
            }
        }
    }
}

@Composable
fun GlassCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GlassWhite)
            .border(1.dp, GlassStroke, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                )
            }
            content()
        }
    }
}
