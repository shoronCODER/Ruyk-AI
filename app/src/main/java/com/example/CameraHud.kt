package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.util.Base64
import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    flashlightEnabled: Boolean,
    onCameraInitialized: (ImageCapture, Camera) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember { PreviewView(context) }
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    val imageCapture = remember { ImageCapture.Builder().build() }
    
    // Maintain a state for the camera instance to toggle torch dynamically
    var cameraInstance by remember { mutableStateOf<Camera?>(null) }

    // Toggle flashlight dynamically when state changes, without re-binding use cases
    LaunchedEffect(flashlightEnabled, cameraInstance) {
        cameraInstance?.let { cam ->
            try {
                cam.cameraControl.enableTorch(flashlightEnabled)
            } catch (e: Exception) {
                Log.e("CameraPreview", "Failed to set torch state: $flashlightEnabled", e)
            }
        }
    }

    // Explicitly unbind all use cases when the view is removed from composition
    DisposableEffect(lifecycleOwner) {
        onDispose {
            try {
                if (cameraProviderFuture.isDone) {
                    val cameraProvider = cameraProviderFuture.get()
                    cameraProvider.unbindAll()
                }
            } catch (e: Exception) {
                Log.e("CameraPreview", "Error unbinding camera on dispose", e)
            }
        }
    }

    AndroidView(
        factory = {
            // Add listener to initialize and bind CameraX use cases exactly once in factory block
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = androidx.camera.core.Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageCapture
                    )

                    cameraInstance = camera
                    onCameraInitialized(imageCapture, camera)
                } catch (exc: Exception) {
                    Log.e("CameraPreview", "Use case binding failed during creation", exc)
                }
            }, ContextCompat.getMainExecutor(context))

            previewView
        },
        modifier = modifier.fillMaxSize()
    )
}

/**
 * Capture frame helper that takes a photo, draws the neon drawings on top,
 * and encodes the result to Base64 JPEG.
 */
fun captureAndProcessFrame(
    context: Context,
    imageCapture: ImageCapture,
    drawActions: List<DrawAction>,
    screenWidth: Float,
    screenHeight: Float,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit
) {
    val executor: ExecutorService = Executors.newSingleThreadExecutor()
    val tempFile = File(context.cacheDir, "ruyk_vision_snap.jpg")
    val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()

    imageCapture.takePicture(
        outputOptions,
        executor,
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                try {
                    // Read captured photo
                    val options = BitmapFactory.Options().apply {
                        inMutable = true
                    }
                    val originalBitmap = BitmapFactory.decodeFile(tempFile.absolutePath, options)
                    if (originalBitmap == null) {
                        onError("Failed to decode captured camera bitmap.")
                        return
                    }

                    val bitmapWidth = originalBitmap.width.toFloat()
                    val bitmapHeight = originalBitmap.height.toFloat()

                    // Setup Canvas to draw on top of photo
                    val canvas = Canvas(originalBitmap)

                    // Draw neon shapes scaled to the actual bitmap size
                    val scaleX = bitmapWidth / screenWidth
                    val scaleY = bitmapHeight / screenHeight

                    drawActions.forEach { action ->
                        val paint = Paint().apply {
                            color = action.color.toArgb()
                            style = Paint.Style.STROKE
                            strokeWidth = action.thickness * scaleX // Scale thickness
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                            isAntiAlias = true
                            
                            if (action.glow > 0f) {
                                setShadowLayer(
                                    action.glow * scaleX * 1.5f,
                                    0f, 0f,
                                    action.color.toArgb()
                                )
                            }
                        }

                        if (action.isBoundingBox) {
                            val start = action.points.first()
                            val end = action.points.last()

                            val left = minOf(start.x, end.x) * scaleX
                            val top = minOf(start.y, end.y) * scaleY
                            val right = maxOf(start.x, end.x) * scaleX
                            val bottom = maxOf(start.y, end.y) * scaleY

                            canvas.drawRect(left, top, right, bottom, paint)
                        } else {
                            val path = android.graphics.Path()
                            path.moveTo(action.points.first().x * scaleX, action.points.first().y * scaleY)
                            for (i in 1 until action.points.size) {
                                path.lineTo(action.points[i].x * scaleX, action.points[i].y * scaleY)
                            }
                            canvas.drawPath(path, paint)
                        }
                    }

                    // Compress Bitmap to Base64 JPEG
                    val outputStream = ByteArrayOutputStream()
                    originalBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                    val bytes = outputStream.toByteArray()
                    val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)

                    // Clean up
                    tempFile.delete()
                    originalBitmap.recycle()

                    onSuccess(base64)
                } catch (e: Exception) {
                    onError("Processing error: ${e.localizedMessage}")
                }
            }

            override fun onError(exception: ImageCaptureException) {
                onError("Camera capture error: ${exception.localizedMessage}")
            }
        }
    )
}
