package com.example

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput

data class DrawAction(
    val points: List<Offset>,
    val isBoundingBox: Boolean,
    val color: Color,
    val thickness: Float,
    val glow: Float
)

@Composable
fun InteractiveDrawingCanvas(
    modifier: Modifier = Modifier,
    drawActions: List<DrawAction>,
    currentPoints: List<Offset>,
    isBoundingMode: Boolean,
    strokeColor: Color,
    strokeThickness: Float,
    glowIntensity: Float,
    onDrawActionsUpdated: (List<DrawAction>) -> Unit,
    onCurrentPointsUpdated: (List<Offset>) -> Unit
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isBoundingMode, strokeColor, strokeThickness, glowIntensity) {
                detectDragGestures(
                    onDragStart = { offset ->
                        onCurrentPointsUpdated(listOf(offset))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val newPoints = currentPoints + change.position
                        onCurrentPointsUpdated(newPoints)
                    },
                    onDragEnd = {
                        if (currentPoints.isNotEmpty()) {
                            val action = DrawAction(
                                points = currentPoints,
                                isBoundingBox = isBoundingMode,
                                color = strokeColor,
                                thickness = strokeThickness,
                                glow = glowIntensity
                            )
                            onDrawActionsUpdated(drawActions + action)
                            onCurrentPointsUpdated(emptyList())
                        }
                    },
                    onDragCancel = {
                        onCurrentPointsUpdated(emptyList())
                    }
                )
            }
    ) {
        // Draw saved drawings with NEON GLOW
        drawActions.forEach { action ->
            drawNeonAction(action)
        }

        // Draw active drawing in real-time
        if (currentPoints.isNotEmpty()) {
            val activeAction = DrawAction(
                points = currentPoints,
                isBoundingBox = isBoundingMode,
                color = strokeColor,
                thickness = strokeThickness,
                glow = glowIntensity
            )
            drawNeonAction(activeAction)
        }
    }
}

// Extension to draw Neon Glow paths using Native Canvas Shadow Layer
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNeonAction(action: DrawAction) {
    if (action.points.isEmpty()) return

    drawIntoCanvas { canvas ->
        // Native Paint is required to configure shadow layer for real neon glow!
        val paint = Paint().asFrameworkPaint().apply {
            color = action.color.toArgb()
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = action.thickness
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeJoin = android.graphics.Paint.Join.ROUND
            isAntiAlias = true
            
            // Apply gaussian blur to native paint for high-end neon glow!
            if (action.glow > 0f) {
                setShadowLayer(
                    action.glow * 1.5f, // radius
                    0f, 0f, // offsets
                    action.color.toArgb() // shadow color
                )
            }
        }

        if (action.isBoundingBox) {
            val start = action.points.first()
            val end = action.points.last()
            
            val left = minOf(start.x, end.x)
            val top = minOf(start.y, end.y)
            val right = maxOf(start.x, end.x)
            val bottom = maxOf(start.y, end.y)

            canvas.nativeCanvas.drawRect(left, top, right, bottom, paint)
        } else {
            val path = android.graphics.Path()
            path.moveTo(action.points.first().x, action.points.first().y)
            for (i in 1 until action.points.size) {
                path.lineTo(action.points[i].x, action.points[i].y)
            }
            canvas.nativeCanvas.drawPath(path, paint)
        }
    }
}
