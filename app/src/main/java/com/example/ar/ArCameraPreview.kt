package com.example.ar

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.LaserCyan

@Composable
fun ArCameraBackdrop(
    hasCameraPermission: Boolean,
    yawOffset: Float,
    pitchOffset: Float,
    modifier: Modifier = Modifier,
) {
    if (hasCameraPermission) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val previewView = remember {
            PreviewView(context).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }
        val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

        DisposableEffect(lifecycleOwner) {
            val executor = ContextCompat.getMainExecutor(context)
            var provider: ProcessCameraProvider? = null
            cameraProviderFuture.addListener({
                try {
                    provider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    provider?.unbindAll()
                    provider?.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                    )
                } catch (_: Exception) {
                    // Gracefully keep arena grid backdrop visible if camera hardware missing
                }
            }, executor)

            onDispose {
                try {
                    provider?.unbindAll()
                } catch (_: Exception) {
                    // Safe cleanup
                }
            }
        }

        Box(modifier = modifier.fillMaxSize()) {
            TacticalArenaGridBackground(
                yawOffset = yawOffset,
                pitchOffset = pitchOffset,
                modifier = Modifier.fillMaxSize(),
            )
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle dark tactical vignette so HUD & holographic drones pop over any room lighting
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, ArenaVoid.copy(alpha = 0.45f))
                        )
                    )
            )
        }
    } else {
        TacticalArenaGridBackground(
            yawOffset = yawOffset,
            pitchOffset = pitchOffset,
            modifier = modifier.fillMaxSize(),
        )
    }
}

@Composable
fun TacticalArenaGridBackground(
    yawOffset: Float,
    pitchOffset: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.background(ArenaVoid)) {
        val w = size.width
        val h = size.height
        val horizonY = (h * 0.52f + pitchOffset * 3.5f).coerceIn(h * 0.25f, h * 0.78f)
        val shiftX = ((-yawOffset * 8f) % 80f)

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(ArenaVoid, ArenaDeep, Color(0xFF0A1D33), ArenaVoid),
                startY = 0f,
                endY = h,
            )
        )

        // Subtle horizon glow
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, LaserCyan.copy(alpha = 0.14f), Color.Transparent),
                startY = horizonY - 110f,
                endY = horizonY + 110f,
            )
        )

        // Perspective floor grid lines
        val rows = 9
        for (i in 1..rows) {
            val t = (i.toFloat() / rows.toFloat())
            val y = horizonY + (h - horizonY) * (t * t)
            drawLine(
                color = LaserCyan.copy(alpha = 0.08f + t * 0.16f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.5f,
            )
        }

        // Perspective vertical rays
        val cols = 10
        val centerX = w / 2f + shiftX
        for (i in -cols..cols) {
            val topX = centerX + i * 24f
            val bottomX = centerX + i * 110f
            drawLine(
                color = LaserCyan.copy(alpha = 0.12f),
                start = Offset(topX, horizonY),
                end = Offset(bottomX, h),
                strokeWidth = 1.5f,
            )
        }
    }
}
