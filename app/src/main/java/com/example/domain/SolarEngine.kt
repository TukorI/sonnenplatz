package com.example.domain

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class SolarPosition(
    val azimuthDeg: Double,
    val elevationDeg: Double
)

data class SolarSlot(
    val minuteOfDay: Int,
    val azimuthDeg: Double,
    val elevationDeg: Double,
    val isAboveHorizon: Boolean,
    val hitsWindow: Boolean,
    val causesGlare: Boolean
)

data class DaySunAnalysis(
    val dayOfYear: Int,
    val windowAzimuthDeg: Double,
    val horizonObstructionDeg: Double,
    val directSunMinutes: Int,
    val glareMinutes: Int,
    val sunriseMinute: Int?,
    val sunsetMinute: Int?,
    val firstWindowSunMinute: Int?,
    val lastWindowSunMinute: Int?,
    val peakElevationDeg: Double,
    val slots: List<SolarSlot>
) {
    val directSunHours: Float get() = directSunMinutes / 60f
    val glareHours: Float get() = glareMinutes / 60f
}

data class MonthlySunProfile(
    val monthIndex: Int, // 0..11
    val monthShort: String,
    val directHours: Float,
    val glareHours: Float,
    val sunWindowText: String,
    val peakElevationDeg: Double
)

data class AnnualSunSummary(
    val months: List<MonthlySunProfile>,
    val totalAnnualDirectHours: Int,
    val winterAvgHoursPerDay: Float,
    val summerAvgHoursPerDay: Float,
    val peakGlareMonths: List<String>,
    val relativeSolarYieldPercent: Int
)

enum class SeasonPreset(val label: String, val dayOfYear: Int?, val subtitle: String) {
    TODAY("Heute", null, "Aktuelles Datum"),
    SUMMER("21. Juni", 172, "Sommersonnenwende"),
    EQUINOX("21. März", 80, "Tagundnachtgleiche"),
    WINTER("21. Dez", 355, "Wintersonnenwende")
}

object SolarEngine {

    private const val WINDOW_HALF_ACCEPTANCE_DEG = 75.0
    private const val GLARE_MAX_ELEVATION_DEG = 32.0
    private const val GLARE_HALF_CONE_DEG = 55.0

    private val monthLabels = listOf(
        "Jan", "Feb", "Mär", "Apr", "Mai", "Jun",
        "Jul", "Aug", "Sep", "Okt", "Nov", "Dez"
    )
    private val monthRepresentativeDays = listOf(
        21, 52, 80, 111, 141, 172, 202, 233, 264, 294, 325, 355
    )
    private val daysInMonth = listOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

    fun currentDayOfYear(): Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)

    fun currentMinuteOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun currentUtcOffsetHours(): Double {
        val tz = TimeZone.getDefault()
        return tz.getOffset(System.currentTimeMillis()) / 3_600_000.0
    }

    fun calculateSolarPosition(
        latitudeDeg: Double,
        longitudeDeg: Double,
        dayOfYear: Int,
        minutesFromMidnight: Int,
        utcOffsetHours: Double
    ): SolarPosition {
        val latRad = Math.toRadians(latitudeDeg.coerceIn(-89.9, 89.9))
        val hourDecimal = minutesFromMidnight / 60.0
        val gamma = (2.0 * PI / 365.0) * (dayOfYear - 1 + (hourDecimal - 12.0) / 24.0)

        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2.0 * gamma) -
                0.040849 * sin(2.0 * gamma)
            )

        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2.0 * gamma) +
            0.000907 * sin(2.0 * gamma) -
            0.002697 * cos(3.0 * gamma) +
            0.00148 * sin(3.0 * gamma)

        val timeOffset = eqTime + 4.0 * longitudeDeg - 60.0 * utcOffsetHours
        val trueSolarTime = minutesFromMidnight + timeOffset
        val hourAngleDeg = (trueSolarTime / 4.0) - 180.0
        val haRad = Math.toRadians(hourAngleDeg)

        val cosZenith = (sin(latRad) * sin(decl) + cos(latRad) * cos(decl) * cos(haRad))
            .coerceIn(-1.0, 1.0)
        val zenithRad = acos(cosZenith)
        val elevationDeg = 90.0 - Math.toDegrees(zenithRad)
        val elevRad = Math.toRadians(elevationDeg)

        val cosElev = cos(elevRad).let { if (abs(it) < 1e-6) 1e-6 else it }
        val cosLat = cos(latRad).let { if (abs(it) < 1e-6) 1e-6 else it }

        val sinAz = -(cos(decl) * sin(haRad)) / cosElev
        val cosAz = (sin(decl) - sin(latRad) * sin(elevRad)) / (cosLat * cosElev)
        var azimuthDeg = Math.toDegrees(atan2(sinAz, cosAz))
        azimuthDeg = ((azimuthDeg % 360.0) + 360.0) % 360.0

        return SolarPosition(azimuthDeg = azimuthDeg, elevationDeg = elevationDeg)
    }

    fun analyzeWindowDay(
        latitudeDeg: Double,
        longitudeDeg: Double,
        dayOfYear: Int,
        utcOffsetHours: Double,
        windowAzimuthDeg: Double,
        horizonObstructionDeg: Double,
        stepMinutes: Int = 15
    ): DaySunAnalysis {
        val slots = mutableListOf<SolarSlot>()
        var directMinutes = 0
        var glareMinutes = 0
        var sunriseMin: Int? = null
        var sunsetMin: Int? = null
        var firstWindowMin: Int? = null
        var lastWindowMin: Int? = null
        var peakElevation = -90.0

        var min = 0
        while (min < 24 * 60) {
            val pos = calculateSolarPosition(
                latitudeDeg = latitudeDeg,
                longitudeDeg = longitudeDeg,
                dayOfYear = dayOfYear,
                minutesFromMidnight = min,
                utcOffsetHours = utcOffsetHours
            )
            if (pos.elevationDeg > peakElevation) peakElevation = pos.elevationDeg
            val aboveAstronomical = pos.elevationDeg > 0.0
            if (aboveAstronomical) {
                if (sunriseMin == null) sunriseMin = min
                sunsetMin = min
            }
            val azDiff = abs(angleDifferenceDeg(pos.azimuthDeg, windowAzimuthDeg))
            val clearsHorizon = pos.elevationDeg > max(0.5, horizonObstructionDeg)
            val hitsWindow = clearsHorizon && azDiff <= WINDOW_HALF_ACCEPTANCE_DEG
            val causesGlare = hitsWindow &&
                pos.elevationDeg <= GLARE_MAX_ELEVATION_DEG &&
                azDiff <= GLARE_HALF_CONE_DEG

            if (hitsWindow) {
                directMinutes += stepMinutes
                if (firstWindowMin == null) firstWindowMin = min
                lastWindowMin = min
            }
            if (causesGlare) {
                glareMinutes += stepMinutes
            }

            slots += SolarSlot(
                minuteOfDay = min,
                azimuthDeg = pos.azimuthDeg,
                elevationDeg = pos.elevationDeg,
                isAboveHorizon = aboveAstronomical,
                hitsWindow = hitsWindow,
                causesGlare = causesGlare
            )
            min += stepMinutes
        }

        return DaySunAnalysis(
            dayOfYear = dayOfYear,
            windowAzimuthDeg = windowAzimuthDeg,
            horizonObstructionDeg = horizonObstructionDeg,
            directSunMinutes = directMinutes,
            glareMinutes = glareMinutes,
            sunriseMinute = sunriseMin,
            sunsetMinute = sunsetMin,
            firstWindowSunMinute = firstWindowMin,
            lastWindowSunMinute = lastWindowMin,
            peakElevationDeg = peakElevation,
            slots = slots
        )
    }

    fun analyzeFullYear(
        latitudeDeg: Double,
        longitudeDeg: Double,
        windowAzimuthDeg: Double,
        horizonObstructionDeg: Double,
        baseUtcOffsetHours: Double = 1.0
    ): AnnualSunSummary {
        val months = mutableListOf<MonthlySunProfile>()
        var totalAnnualHours = 0.0
        val glareMonths = mutableListOf<String>()

        for (i in 0 until 12) {
            // Central European DST approximation (Apr..Oct) for clean local clock times
            val dstOffset = if (i in 3..9) baseUtcOffsetHours + 1.0 else baseUtcOffsetHours
            val day = analyzeWindowDay(
                latitudeDeg = latitudeDeg,
                longitudeDeg = longitudeDeg,
                dayOfYear = monthRepresentativeDays[i],
                utcOffsetHours = dstOffset,
                windowAzimuthDeg = windowAzimuthDeg,
                horizonObstructionDeg = horizonObstructionDeg,
                stepMinutes = 15
            )
            val sunText = if (day.firstWindowSunMinute != null && day.lastWindowSunMinute != null) {
                "${formatMinute(day.firstWindowSunMinute)}–${formatMinute(day.lastWindowSunMinute)}"
            } else {
                "Keine direkte Sonne"
            }
            if (day.glareHours >= 1.5f) {
                glareMonths += monthLabels[i]
            }
            totalAnnualHours += day.directSunHours * daysInMonth[i]
            months += MonthlySunProfile(
                monthIndex = i,
                monthShort = monthLabels[i],
                directHours = day.directSunHours,
                glareHours = day.glareHours,
                sunWindowText = sunText,
                peakElevationDeg = day.peakElevationDeg
            )
        }

        // Unshaded 180° South reference at same location for relative balcony-solar comparison
        var referenceSouthMinutes = 0.0
        var actualWeightedMinutes = 0.0
        for (i in 0 until 12) {
            val dstOffset = if (i in 3..9) baseUtcOffsetHours + 1.0 else baseUtcOffsetHours
            val refDay = analyzeWindowDay(
                latitudeDeg = latitudeDeg,
                longitudeDeg = longitudeDeg,
                dayOfYear = monthRepresentativeDays[i],
                utcOffsetHours = dstOffset,
                windowAzimuthDeg = 180.0,
                horizonObstructionDeg = 5.0,
                stepMinutes = 30
            )
            referenceSouthMinutes += refDay.directSunMinutes * daysInMonth[i]
            actualWeightedMinutes += months[i].directHours * 60.0 * daysInMonth[i]
        }

        val relativeYield = if (referenceSouthMinutes > 0) {
            ((actualWeightedMinutes / referenceSouthMinutes) * 100.0).roundToInt().coerceIn(0, 105)
        } else {
            0
        }

        val winterAvg = listOf(months[11], months[0], months[1]).map { it.directHours }.average().toFloat()
        val summerAvg = listOf(months[5], months[6], months[7]).map { it.directHours }.average().toFloat()

        return AnnualSunSummary(
            months = months,
            totalAnnualDirectHours = totalAnnualHours.roundToInt(),
            winterAvgHoursPerDay = winterAvg,
            summerAvgHoursPerDay = summerAvg,
            peakGlareMonths = glareMonths,
            relativeSolarYieldPercent = relativeYield
        )
    }

    fun angleDifferenceDeg(a: Double, b: Double): Double {
        var diff = (a - b + 540.0) % 360.0 - 180.0
        if (diff < -180.0) diff += 360.0
        return diff
    }

    fun cardinalDirectionLabel(azimuthDeg: Double): String {
        val norm = ((azimuthDeg % 360.0) + 360.0) % 360.0
        return when {
            norm < 22.5 || norm >= 337.5 -> "N"
            norm < 67.5 -> "NO"
            norm < 112.5 -> "O"
            norm < 157.5 -> "SO"
            norm < 202.5 -> "S"
            norm < 247.5 -> "SW"
            norm < 292.5 -> "W"
            else -> "NW"
        }
    }

    fun cardinalDirectionFull(azimuthDeg: Double): String {
        return when (cardinalDirectionLabel(azimuthDeg)) {
            "N" -> "Nord"
            "NO" -> "Nordost"
            "O" -> "Ost"
            "SO" -> "Südost"
            "S" -> "Süd"
            "SW" -> "Südwest"
            "W" -> "West"
            else -> "Nordwest"
        }
    }

    fun formatMinute(minute: Int): String {
        val clamped = ((minute % 1440) + 1440) % 1440
        val h = clamped / 60
        val m = clamped % 60
        return "%02d:%02d".format(h, m)
    }

    fun formatHours(hours: Float): String {
        val totalMin = (hours * 60f).roundToInt()
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h == 0) "${m}m" else if (m == 0) "${h}h" else "${h}h ${m}m"
    }
}
