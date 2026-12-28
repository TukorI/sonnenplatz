package com.example.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt

data class LiveSensorState(
    val liveAzimuthDeg: Double = 180.0,
    val liveHorizonDeg: Double = 15.0,
    val liveLux: Float? = null,
    val hasOrientationSensor: Boolean = false,
    val hasLightSensor: Boolean = false,
    val isAimingUpright: Boolean = false
)

class SensorTelemetryManager(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    private val rotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val _state = MutableStateFlow(
        LiveSensorState(
            hasOrientationSensor = rotationSensor != null || (accelSensor != null && magSensor != null),
            hasLightSensor = lightSensor != null
        )
    )
    val state: StateFlow<LiveSensorState> = _state.asStateFlow()

    private val rotationMatrix = FloatArray(9)
    private val accelReading = FloatArray(3)
    private val magReading = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false

    private var smoothedSinAz = 0.0
    private var smoothedCosAz = -1.0 // starts at 180° South
    private var smoothedHorizon = 15.0
    private var initializedOrientation = false

    fun start() {
        if (rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            magSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        }
        lightSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                updateOrientationFromMatrix(rotationMatrix)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, accelReading, 0, 3)
                hasAccel = true
                if (hasMag && rotationSensor == null) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
                        updateOrientationFromMatrix(rotationMatrix)
                    }
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, magReading, 0, 3)
                hasMag = true
                if (hasAccel && rotationSensor == null) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
                        updateOrientationFromMatrix(rotationMatrix)
                    }
                }
            }
            Sensor.TYPE_LIGHT -> {
                val rawLux = event.values.firstOrNull()
                    ?.takeIf { it.isFinite() }
                    ?.coerceAtLeast(0f)
                    ?: return
                _state.update { it.copy(liveLux = rawLux, hasLightSensor = true) }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun updateOrientationFromMatrix(r: FloatArray) {
        if (r.any { !it.isFinite() }) return

        val displayRotation =
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

        // World ENU vector of the device's back-camera ray (0, 0, -1)
        val backE = -r[2].toDouble()
        val backN = -r[5].toDouble()
        val backU = -r[8].toDouble()

        // Device top-edge vector (0, 1, 0) adjusted for DisplayManager rotation when phone lies flat
        val (topE, topN) = when (displayRotation) {
            Surface.ROTATION_90 -> Pair(r[0].toDouble(), r[3].toDouble())
            Surface.ROTATION_180 -> Pair(-r[1].toDouble(), -r[4].toDouble())
            Surface.ROTATION_270 -> Pair(-r[0].toDouble(), -r[3].toDouble())
            else -> Pair(r[1].toDouble(), r[4].toDouble())
        }

        // If device is held roughly upright (aiming out a window), use back-camera vector;
        // if lying flat on a windowsill/table, use top-edge compass vector.
        val isUpright = abs(backU) < 0.88
        val dirE = if (isUpright) backE else topE
        val dirN = if (isUpright) backN else topN

        val horizontalMag = sqrt(dirE * dirE + dirN * dirN)
        if (horizontalMag < 0.05) return

        val rawAzimuthRad = atan2(dirE, dirN)
        val rawHorizonDeg = if (isUpright) {
            Math.toDegrees(asin(backU.coerceIn(-1.0, 1.0))).coerceIn(0.0, 65.0)
        } else {
            _state.value.liveHorizonDeg
        }

        val alpha = 0.22
        if (!initializedOrientation) {
            smoothedSinAz = kotlin.math.sin(rawAzimuthRad)
            smoothedCosAz = kotlin.math.cos(rawAzimuthRad)
            smoothedHorizon = rawHorizonDeg
            initializedOrientation = true
        } else {
            smoothedSinAz = smoothedSinAz * (1.0 - alpha) + kotlin.math.sin(rawAzimuthRad) * alpha
            smoothedCosAz = smoothedCosAz * (1.0 - alpha) + kotlin.math.cos(rawAzimuthRad) * alpha
            smoothedHorizon = smoothedHorizon * (1.0 - alpha) + rawHorizonDeg * alpha
        }

        var deg = Math.toDegrees(atan2(smoothedSinAz, smoothedCosAz))
        deg = ((deg % 360.0) + 360.0) % 360.0

        _state.update {
            it.copy(
                liveAzimuthDeg = deg,
                liveHorizonDeg = smoothedHorizon.coerceIn(0.0, 65.0),
                isAimingUpright = isUpright,
                hasOrientationSensor = true
            )
        }
    }
}
