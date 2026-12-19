package com.example.ar

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs

data class DeviceOrientation(
    val yawDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val hasHardwareSensor: Boolean = false,
)

@Composable
fun rememberArMotionOrientation(): State<DeviceOrientation> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(DeviceOrientation()) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        if (sensorManager == null || rotationSensor == null) {
            onDispose { }
        } else {
            val rotationMatrix = FloatArray(9)
            val orientationAngles = FloatArray(3)
            var originYaw: Float? = null
            var originPitch: Float? = null
            var lastYaw = 0f
            var lastPitch = 0f

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    val remapped = FloatArray(9)
                    SensorManager.remapCoordinateSystem(
                        rotationMatrix,
                        SensorManager.AXIS_X,
                        SensorManager.AXIS_Z,
                        remapped,
                    )
                    SensorManager.getOrientation(remapped, orientationAngles)
                    val rawYaw = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                    val rawPitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()

                    if (originYaw == null) {
                        originYaw = rawYaw
                        originPitch = rawPitch
                    }
                    var dYaw = rawYaw - (originYaw ?: 0f)
                    if (dYaw > 180f) dYaw -= 360f
                    if (dYaw < -180f) dYaw += 360f
                    val dPitch = (rawPitch - (originPitch ?: 0f)).coerceIn(-55f, 55f)

                    if (abs(dYaw - lastYaw) > 0.25f || abs(dPitch - lastPitch) > 0.25f) {
                        lastYaw = dYaw
                        lastPitch = dPitch
                        state.value = DeviceOrientation(
                            yawDeg = dYaw,
                            pitchDeg = dPitch,
                            hasHardwareSensor = true,
                        )
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }
    return state
}
