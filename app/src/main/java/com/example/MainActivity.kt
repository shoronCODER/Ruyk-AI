package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.GlassWhite
import com.example.ui.theme.GlassStroke
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState

class MainActivity : ComponentActivity() {

    private lateinit var settingsManager: SettingsManager
    private lateinit var geminiService: GeminiService
    private lateinit var ttsManager: TtsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Core Managers Initialization
        settingsManager = SettingsManager(this)
        geminiService = GeminiService(settingsManager)
        ttsManager = TtsManager(this)

        setContent {
            MyApplicationTheme {
                MainAppLayout(
                    settingsManager = settingsManager,
                    geminiService = geminiService,
                    ttsManager = ttsManager
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsManager.shutdown()
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MainAppLayout(
    settingsManager: SettingsManager,
    geminiService: GeminiService,
    ttsManager: TtsManager
) {
    // Permission State
    val permissionState = rememberMultiplePermissionsState(
        permissions = listOf(
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.RECORD_AUDIO
        )
    )

    // Simple Route State: "hud" or "settings"
    var currentRoute by remember { mutableStateOf("hud") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = BackgroundDark
    ) {
        if (permissionState.allPermissionsGranted) {
            // Permission approved -> App workflow
            AnimatedContent(
                targetState = currentRoute,
                label = "Navigation"
            ) { route ->
                when (route) {
                    "hud" -> {
                        HudScreen(
                            settingsManager = settingsManager,
                            geminiService = geminiService,
                            ttsManager = ttsManager,
                            onNavigateToSettings = { currentRoute = "settings" }
                        )
                    }
                    "settings" -> {
                        SettingsScreen(
                            settingsManager = settingsManager,
                            ttsManager = ttsManager,
                            onBack = { currentRoute = "hud" }
                        )
                    }
                }
            }
        } else {
            // Futuristic Permission Onboarding Screen
            PermissionOnboardingScreen(
                onRequestPermissions = {
                    permissionState.launchMultiplePermissionRequest()
                }
            )
        }
    }
}

@Composable
fun PermissionOnboardingScreen(
    onRequestPermissions: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Glowing Security Shield Accent
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(NeonCyan.copy(0.1f), ElectricPurple.copy(0.1f))))
                .border(2.dp, NeonCyan, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "RUYK AI - SECURE PORT",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "To enable live viewfinder scanning and voice control, Ruyk requires Camera and Microphone access permissions.",
            fontSize = 13.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(30.dp))

        // Onboarding Glass Card explanation
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(GlassWhite)
                .border(1.dp, GlassStroke, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Real-time Video Scan", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Enables video streams for frame snapping", color = TextSecondary, fontSize = 11.sp)
                    }
                }
                
                Divider(color = GlassStroke)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Voice Assistant Link", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Enables Bengali and English STT/TTS loop", color = TextSecondary, fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onRequestPermissions,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .border(1.5.dp, NeonCyan, RoundedCornerShape(25.dp)),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent
            )
        ) {
            Text(
                "INITIALIZE ACCESS PROTOCOL",
                color = NeonCyan,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontSize = 12.sp
            )
        }
    }
}
