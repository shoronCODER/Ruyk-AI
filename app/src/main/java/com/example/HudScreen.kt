package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.speech.RecognizerIntent
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.ImageCapture
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HudScreen(
    settingsManager: SettingsManager,
    geminiService: GeminiService,
    ttsManager: TtsManager,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current

    // Dimensions for coordinate scaling
    val screenWidthPx = remember { configuration.screenWidthDp * context.resources.displayMetrics.density }
    val screenHeightPx = remember { configuration.screenHeightDp * context.resources.displayMetrics.density }

    // Camera State
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    var cameraInstance: Camera? by remember { mutableStateOf(null) }
    var cameraReady by remember { mutableStateOf(false) }

    // Drawing States
    var drawActions by remember { mutableStateOf(emptyList<DrawAction>()) }
    var currentPoints by remember { mutableStateOf(emptyList<androidx.compose.ui.geometry.Offset>()) }
    var activeDrawColor by remember { mutableStateOf(NeonCyan) }
    var isBoundingMode by remember { mutableStateOf(settingsManager.defaultDrawMode == "Bounding Box") }

    // Telemetry Simulation / Query
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val isBatterySaverActive = remember { powerManager.isPowerSaveMode }
    var liveFps by remember { mutableIntStateOf(60) }
    var liveLat by remember { mutableIntStateOf(24) }
    var apiStatus by remember { mutableStateOf("ONLINE") }

    // Response states
    var textPromptInput by remember { mutableStateOf("") }
    var geminiOutput by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var isTtsSpeaking by remember { mutableStateOf(false) }
    var sheetExpanded by remember { mutableStateOf(false) }

    // Real-time FPS & Latency flickering simulation for futuristic look
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(800)
            liveFps = (58..60).random()
            liveLat = (21..26).random()
        }
    }

    // Startup speech greeting (runs once when camera is ready)
    LaunchedEffect(cameraReady) {
        if (cameraReady && settingsManager.isStartupIntroEnabled && !SettingsManager.isIntroPlayedThisSession) {
            SettingsManager.isIntroPlayedThisSession = true
            if (settingsManager.useCustomIntroFile) {
                if (settingsManager.customIntroPath.isNotEmpty()) {
                    ttsManager.playCustomIntro(settingsManager.customIntroPath)
                } else {
                    Log.w("HudScreen", "Custom intro file is enabled but path is empty. Skipping intro.")
                }
            } else {
                val welcomeText = if (settingsManager.ttsLanguage.startsWith("bn")) {
                    "হ্যালো স্যার, আমি রুইক, বস শোরন এর তৈরি একটি কৃত্রিম বুদ্ধিমত্তা।"
                } else {
                    "Hello sir, I am Ruyk, an AI developed by boss SHORON."
                }
                ttsManager.speak(
                    text = welcomeText,
                    languageCode = settingsManager.ttsLanguage,
                    rate = settingsManager.speechRate,
                    pitch = settingsManager.speechPitch
                )
            }
        }
    }

    // STT Launcher using Native Intent for 100% stable transcription
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = results?.firstOrNull() ?: ""
            if (spokenText.isNotEmpty()) {
                textPromptInput = spokenText
                Toast.makeText(context, "Voice input: $spokenText", Toast.LENGTH_SHORT).show()
                // Auto trigger Gemini search after speaking
                triggerVisionAnalysis(
                    context = context,
                    imageCapture = imageCapture,
                    drawActions = drawActions,
                    screenWidth = screenWidthPx,
                    screenHeight = screenHeightPx,
                    prompt = spokenText,
                    geminiService = geminiService,
                    ttsManager = ttsManager,
                    settingsManager = settingsManager,
                    onStatusUpdate = { apiStatus = it },
                    onStart = {
                        isGenerating = true
                        geminiOutput = ""
                        sheetExpanded = true
                    },
                    onChunk = { geminiOutput += it },
                    onComplete = {
                        isGenerating = false
                        apiStatus = "ONLINE"
                    },
                    onError = { err ->
                        isGenerating = false
                        apiStatus = "ONLINE"
                        geminiOutput = "Error: $err"
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(BackgroundDark)) {
        
        // 1. Full screen camera view
        CameraPreview(
            modifier = Modifier.fillMaxSize(),
            flashlightEnabled = settingsManager.isFlashlightEnabled,
            onCameraInitialized = { imgCap, cam ->
                imageCapture = imgCap
                cameraInstance = cam
                cameraReady = true
            }
        )

        // Scanning Grid Overlay from Design Specs
        ScanningGridOverlay(modifier = Modifier.fillMaxSize())

        // 2. Neon Interactive Drawing Canvas Overlay
        InteractiveDrawingCanvas(
            modifier = Modifier.fillMaxSize(),
            drawActions = drawActions,
            currentPoints = currentPoints,
            isBoundingMode = isBoundingMode,
            strokeColor = activeDrawColor,
            strokeThickness = settingsManager.strokeThickness,
            glowIntensity = settingsManager.glowIntensity,
            onDrawActionsUpdated = { drawActions = it },
            onCurrentPointsUpdated = { currentPoints = it }
        )

        // 3. Futuristic Status Bar Overlay (Top)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Logo + Title Info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Glass Logo container with "R"
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x0DFFFFFF))
                        .border(1.dp, GlassStroke, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "R",
                        color = NeonCyan,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }

                Column {
                    Text(
                        text = "Ruyk AI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = TextPrimary.copy(alpha = 0.6f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val infiniteTransition = rememberInfiniteTransition()
                        val pulseAlpha by infiniteTransition.animateFloat(
                            initialValue = 0.4f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(800, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            )
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (apiStatus == "STREAMING") ElectricPurple.copy(pulseAlpha)
                                    else NeonCyan.copy(pulseAlpha)
                                )
                        )
                        Text(
                            text = if (apiStatus == "STREAMING") "LIVE TRANSCRIBING" else "LIVE VISION CONNECTED",
                            color = if (apiStatus == "STREAMING") ElectricPurple else NeonCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                }
            }

            // Right Status Capsule (FPS, Latency, Battery saver)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0x0DFFFFFF))
                    .border(1.dp, GlassStroke, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // FPS Telemetry
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "FPS",
                        fontSize = 7.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$liveFps.0",
                        fontSize = 10.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(16.dp)
                        .background(GlassStroke)
                )

                // Latency Telemetry
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "LAT",
                        fontSize = 7.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${liveLat}ms",
                        fontSize = 10.sp,
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }

                if (isBatterySaverActive) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(16.dp)
                            .background(GlassStroke)
                    )
                    Icon(
                        imageVector = Icons.Default.BatterySaver,
                        contentDescription = "Battery Saver",
                        tint = Color.Yellow,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        // 4. Floating bottom control panel (Layered HUD controls)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (sheetExpanded) 220.dp else 24.dp) // Offset when sheet is visible
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Text Quick Prompt Input Bar (Glassmorphic)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xDD0A0C14))
                    .border(1.dp, GlassStroke, RoundedCornerShape(30.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = textPromptInput,
                    onValueChange = { textPromptInput = it },
                    placeholder = { Text("Enter prompt or use voice...", color = TextSecondary, fontSize = 13.sp) },
                    modifier = Modifier.weight(1f),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    singleLine = true
                )

                // Voice mic button
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, settingsManager.ttsLanguage)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Instruct Ruyk AI...")
                        }
                        try {
                            speechLauncher.launch(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Speech recognition is not available on this device", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ElectricPurple)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice Input",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Quick Floating bottom toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xDD0A0C14))
                    .border(1.dp, GlassStroke, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Clear Canvas
                IconButton(onClick = { drawActions = emptyList() }) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear Drawings",
                        tint = if (drawActions.isNotEmpty()) Color.Red else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Draw Mode (Freehand vs Bounding)
                IconButton(onClick = { isBoundingMode = !isBoundingMode }) {
                    Icon(
                        imageVector = if (isBoundingMode) Icons.Default.CropFree else Icons.Default.Gesture,
                        contentDescription = "Draw Mode",
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Color Selection (Cyan vs Purple)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(activeDrawColor)
                        .border(1.5.dp, Color.White, CircleShape)
                        .clickable {
                            activeDrawColor = if (activeDrawColor == NeonCyan) ElectricPurple else NeonCyan
                        }
                )

                // Flashlight toggle
                IconButton(onClick = {
                    val nextFlash = !settingsManager.isFlashlightEnabled
                    settingsManager.isFlashlightEnabled = nextFlash
                    cameraInstance?.cameraControl?.enableTorch(nextFlash)
                }) {
                    Icon(
                        imageVector = if (settingsManager.isFlashlightEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Toggle Flashlight",
                        tint = if (settingsManager.isFlashlightEnabled) Color.Yellow else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Settings Screen gear icon
                IconButton(onClick = onNavigateToSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Open Settings",
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // TRIGGER AI ACTION
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(listOf(NeonCyan, ElectricPurple))
                        )
                        .clickable {
                            val prompt = textPromptInput.ifEmpty { "Analyze this image and explain in detail." }
                            triggerVisionAnalysis(
                                context = context,
                                imageCapture = imageCapture,
                                drawActions = drawActions,
                                screenWidth = screenWidthPx,
                                screenHeight = screenHeightPx,
                                prompt = prompt,
                                geminiService = geminiService,
                                ttsManager = ttsManager,
                                settingsManager = settingsManager,
                                onStatusUpdate = { apiStatus = it },
                                onStart = {
                                    isGenerating = true
                                    geminiOutput = ""
                                    sheetExpanded = true
                                },
                                onChunk = { geminiOutput += it },
                                onComplete = {
                                    isGenerating = false
                                    apiStatus = "ONLINE"
                                },
                                onError = { err ->
                                    isGenerating = false
                                    apiStatus = "ONLINE"
                                    geminiOutput = "Error: $err"
                                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    } else {
                        Icon(Icons.Default.Send, contentDescription = "Trigger AI Analysis", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // 5. Collapsible Streaming Response Pane (Lower Sheet)
        AnimatedVisibility(
            visible = sheetExpanded,
            enter = fadeIn(animationSpec = tween(300)),
            exit = fadeOut(animationSpec = tween(300)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(Color(0xE60A0C14))
                    .border(1.dp, GlassStroke, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Drag-Style Indicator
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0x33FFFFFF))
                            .align(Alignment.CenterHorizontally)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Gradient Avatar with Pulsing Breathing Core
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        colors = listOf(ElectricPurple, NeonCyan)
                                    )
                                )
                                .padding(1.5.dp)
                                .clip(CircleShape)
                                .background(BackgroundDark),
                            contentAlignment = Alignment.Center
                        ) {
                            val infiniteTransition = rememberInfiniteTransition()
                            val pulseAlpha by infiniteTransition.animateFloat(
                                initialValue = 0.3f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(800, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = pulseAlpha))
                            )
                        }

                        // Response Text & Header Column
                        Column(modifier = Modifier.weight(1f)) {
                            // Sub-header Row with controls
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "GEMINI 1.5 FLASH",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // TTS Toggle play/stop
                                    IconButton(
                                        onClick = {
                                            if (isTtsSpeaking) {
                                                ttsManager.stop()
                                                isTtsSpeaking = false
                                            } else {
                                                isTtsSpeaking = true
                                                ttsManager.speak(
                                                    text = geminiOutput,
                                                    languageCode = settingsManager.ttsLanguage,
                                                    rate = settingsManager.speechRate,
                                                    pitch = settingsManager.speechPitch,
                                                    onDone = { isTtsSpeaking = false }
                                                )
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isTtsSpeaking) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                            contentDescription = "TTS Voice",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    // Close Sheet
                                    IconButton(onClick = { sheetExpanded = false }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Close Response", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            // Response Output Text (Scrollable with blinking cursor indicator)
                            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                androidx.compose.foundation.lazy.LazyColumn(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    item {
                                        val cursorSymbol = if (isGenerating) " ▍" else ""
                                        Text(
                                            text = geminiOutput.ifEmpty { "Awaiting instruction..." } + cursorSymbol,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Executes taking snapshot, scaling drawn graphics, sending payload to Gemini API,
 * and reading back generated streaming text.
 */
private fun triggerVisionAnalysis(
    context: Context,
    imageCapture: ImageCapture?,
    drawActions: List<DrawAction>,
    screenWidth: Float,
    screenHeight: Float,
    prompt: String,
    geminiService: GeminiService,
    ttsManager: TtsManager,
    settingsManager: SettingsManager,
    onStatusUpdate: (String) -> Unit,
    onStart: () -> Unit,
    onChunk: (String) -> Unit,
    onComplete: () -> Unit,
    onError: (String) -> Unit
) {
    if (imageCapture == null) {
        onError("Camera is not fully initialized yet. Try again in a moment.")
        return
    }

    onStart()
    onStatusUpdate("STREAMING")

    // Capture frame & overlay drawing
    captureAndProcessFrame(
        context = context,
        imageCapture = imageCapture,
        drawActions = drawActions,
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        onSuccess = { base64Image ->
            // Trigger Gemini Multi-modal streaming API
            val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main)
            scope.launch {
                var speechAccumulator = ""
                geminiService.streamResponse(prompt, base64Image)
                    .catch { err ->
                        onError(err.localizedMessage ?: "Network/API error")
                    }
                    .onCompletion {
                        onComplete()
                        // Auto-Read Voice Output
                        if (settingsManager.isAutoReadEnabled && speechAccumulator.isNotEmpty()) {
                            ttsManager.speak(
                                text = speechAccumulator,
                                languageCode = settingsManager.ttsLanguage,
                                rate = settingsManager.speechRate,
                                pitch = settingsManager.speechPitch
                            )
                        }
                    }
                    .collect { chunk ->
                        onChunk(chunk)
                        speechAccumulator += chunk
                    }
            }
        },
        onError = { err ->
            onError("Snapshot process failed: $err")
        }
    )
}

/**
 * Scanning Grid Overlay Composable matching the Elegant Dark theme specs.
 * Draws high-precision 24dp cyan neon dots over the camera viewport.
 */
@Composable
fun ScanningGridOverlay(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val dotRadius = 1.dp.toPx()
        val spacing = 24.dp.toPx()
        val dotColor = NeonCyan.copy(alpha = 0.15f)

        var x = spacing / 2
        while (x < size.width) {
            var y = spacing / 2
            while (y < size.height) {
                drawCircle(
                    color = dotColor,
                    radius = dotRadius,
                    center = androidx.compose.ui.geometry.Offset(x, y)
                )
                y += spacing
            }
            x += spacing
        }
    }
}
