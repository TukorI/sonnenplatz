package com.example.data

import android.content.Context
import android.hardware.GeomagneticField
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
    val rollDeg: Float = 0f,
    val compassUnstable: Boolean = false,
    val magneticDeclinationDeg: Double = 0.0,
    val liveLux: Float? = null,
    val hasOrientationSensor: Boolean = false,
    val hasLightSensor: Boolean = false,
    val isAimingUpright: Boolean = false
)

class SensorTelemetryManager(private val context: Context) : SensorEventListener {

    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    private val rotationSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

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
    private var smoothedRoll = 0.0
    private var lastRawAzimuthDeg: Double? = null
    private var jitterScore = 0.0
    private var sensorAccuracyLow = false
    private var initializedOrientation = false
    @Volatile
    private var magneticDeclinationDeg: Double = 0.0

    /**
     * Computes offline magnetic declination for the user's selected city/coordinates via Android's
     * built-in WMM [GeomagneticField] (zero permissions, 100% offline), converting magnetic north
     * to true geographic north so compass & Camera AR sun arcs stay accurate worldwide.
     */
    fun updateLocation(latitudeDeg: Double, longitudeDeg: Double) {
        if (!latitudeDeg.isFinite() || !longitudeDeg.isFinite()) return
        val clampedLat = latitudeDeg.coerceIn(-89.5, 89.5).toFloat()
        val clampedLon = longitudeDeg.coerceIn(-180.0, 180.0).toFloat()
        val decl = runCatching {
            GeomagneticField(clampedLat, clampedLon, 0f, System.currentTimeMillis()).declination.toDouble()
        }.getOrDefault(0.0).takeIf { it.isFinite() } ?: 0.0
        magneticDeclinationDeg = decl
        _state.update { it.copy(magneticDeclinationDeg = decl) }
    }

    fun start() {
        val manager = sensorManager ?: return
        if (rotationSensor != null) {
            manager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            magSensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        }
        lightSensor?.let {
            manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        hasAccel = false
        hasMag = false
        lastRawAzimuthDeg = null
        jitterScore = 0.0
        sensorAccuracyLow = false
        initializedOrientation = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                if (event.values.size < 3 || event.values.any { !it.isFinite() }) return
                try {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    updateOrientationFromMatrix(rotationMatrix)
                } catch (_: IllegalArgumentException) {
                    // Ignore malformed OEM rotation vectors safely
                }
            }
            Sensor.TYPE_ACCELEROMETER -> {
                if (event.values.size < 3 || !event.values[0].isFinite() || !event.values[1].isFinite() || !event.values[2].isFinite()) return
                System.arraycopy(event.values, 0, accelReading, 0, 3)
                hasAccel = true
                if (hasMag && rotationSensor == null) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
                        updateOrientationFromMatrix(rotationMatrix)
                    }
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                if (event.values.size < 3 || !event.values[0].isFinite() || !event.values[1].isFinite() || !event.values[2].isFinite()) return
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

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        val type = sensor?.type ?: return
        if (type == Sensor.TYPE_ROTATION_VECTOR || type == Sensor.TYPE_MAGNETIC_FIELD) {
            sensorAccuracyLow = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
            _state.update { it.copy(compassUnstable = jitterScore >= 4.0 || sensorAccuracyLow) }
        }
    }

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

        // If device is held upright up to ~72° pitch (covering the full 0°..65° horizon range),
        // use the back-camera ray directly. Beyond ~72°:
        // - lying screen-up on a table (backU < 0): top edge points forward (+topE, +topN)
        // - tilted steeply upward toward zenith (backU > 0): top edge points backward, so negate (-topE, -topN)
        val isUpright = abs(backU) < 0.95
        val dirE = when {
            isUpright -> backE
            backU > 0.0 -> -topE
            else -> topE
        }
        val dirN = when {
            isUpright -> backN
            backU > 0.0 -> -topN
            else -> topN
        }

        val horizontalMag = sqrt(dirE * dirE + dirN * dirN)
        if (horizontalMag < 0.05) return

        val rawAzimuthRad = atan2(dirE, dirN)
        val rawHorizonDeg = when {
            isUpright -> Math.toDegrees(asin(backU.coerceIn(-1.0, 1.0))).coerceIn(0.0, 65.0)
            backU > 0.0 -> 65.0
            else -> _state.value.liveHorizonDeg
        }

        // Roll angle of the display right edge vertical component (rotation-aware for landscape tablets/phones)
        val rightU = when (displayRotation) {
            Surface.ROTATION_90 -> -r[7].toDouble()
            Surface.ROTATION_180 -> -r[6].toDouble()
            Surface.ROTATION_270 -> r[7].toDouble()
            else -> r[6].toDouble()
        }.coerceIn(-1.0, 1.0)
        val rawRollDeg = Math.toDegrees(asin(rightU)).coerceIn(-45.0, 45.0)
        val rawAzDegNormalized = ((Math.toDegrees(rawAzimuthRad) % 360.0) + 360.0) % 360.0

        val prevAz = lastRawAzimuthDeg
        if (prevAz != null && isUpright) {
            val delta = abs(com.example.domain.SolarEngine.angleDifferenceDeg(rawAzDegNormalized, prevAz))
            jitterScore = if (delta in 14.0..120.0) {
                (jitterScore + 1.0).coerceAtMost(8.0)
            } else {
                (jitterScore - 0.35).coerceAtLeast(0.0)
            }
        }
        lastRawAzimuthDeg = rawAzDegNormalized

        val alpha = 0.22
        if (!initializedOrientation) {
            smoothedSinAz = kotlin.math.sin(rawAzimuthRad)
            smoothedCosAz = kotlin.math.cos(rawAzimuthRad)
            smoothedHorizon = rawHorizonDeg
            smoothedRoll = rawRollDeg
            initializedOrientation = true
        } else {
            smoothedSinAz = smoothedSinAz * (1.0 - alpha) + kotlin.math.sin(rawAzimuthRad) * alpha
            smoothedCosAz = smoothedCosAz * (1.0 - alpha) + kotlin.math.cos(rawAzimuthRad) * alpha
            smoothedHorizon = smoothedHorizon * (1.0 - alpha) + rawHorizonDeg * alpha
            smoothedRoll = smoothedRoll * (1.0 - alpha) + rawRollDeg * alpha
        }

        var magneticDeg = Math.toDegrees(atan2(smoothedSinAz, smoothedCosAz))
        magneticDeg = ((magneticDeg % 360.0) + 360.0) % 360.0
        val trueNorthDeg = ((magneticDeg + magneticDeclinationDeg) % 360.0 + 360.0) % 360.0

        _state.update {
            it.copy(
                liveAzimuthDeg = trueNorthDeg,
                liveHorizonDeg = smoothedHorizon.coerceIn(0.0, 65.0),
                rollDeg = smoothedRoll.toFloat(),
                compassUnstable = jitterScore >= 4.0 || sensorAccuracyLow,
                magneticDeclinationDeg = magneticDeclinationDeg,
                isAimingUpright = isUpright,
                hasOrientationSensor = true
            )
        }
    }
}
