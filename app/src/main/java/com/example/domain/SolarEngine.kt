package com.example.domain

import java.time.LocalDate
import java.time.Year
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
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

data class SkylinePoint(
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
    val overhangElevationDeg: Double = 90.0,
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

    /**
     * Computes the local UTC offset (including exact IANA ZoneId DST when available, or hemisphere fallback)
     * for the given city/latitude and day of year, so international cities produce accurate local clock times.
     */
    fun utcOffsetForDay(
        baseUtcOffsetHours: Double,
        observesDst: Boolean,
        latitudeDeg: Double,
        dayOfYear: Int,
        zoneId: String? = null
    ): Double {
        if (!zoneId.isNullOrBlank()) {
            runCatching {
                val zone = ZoneId.of(zoneId)
                val refYear = LocalDate.now(zone).year
                val maxDays = if (Year.isLeap(refYear.toLong())) 366 else 365
                val safeDoy = dayOfYear.coerceIn(1, maxDays)
                val zdt = LocalDate.ofYearDay(refYear, safeDoy).atTime(12, 0).atZone(zone)
                return zdt.offset.totalSeconds / 3600.0
            }
        }
        if (!observesDst || abs(latitudeDeg) < 20.0) return baseUtcOffsetHours
        val doy = dayOfYear.coerceIn(1, 366)
        val isDst = if (latitudeDeg < 0.0) {
            // Southern Hemisphere DST (roughly Oct–Mar)
            doy !in 91..273
        } else {
            // Northern Hemisphere DST (roughly late Mar–late Oct)
            doy in 85..300
        }
        return if (isDst) baseUtcOffsetHours + 1.0 else baseUtcOffsetHours
    }

    fun calculateSolarPosition(
        latitudeDeg: Double,
        longitudeDeg: Double,
        dayOfYear: Int,
        minutesFromMidnight: Int,
        utcOffsetHours: Double
    ): SolarPosition {
        val safeLat = if (latitudeDeg.isFinite()) latitudeDeg.coerceIn(-89.9, 89.9) else 0.0
        val safeLon = if (longitudeDeg.isFinite()) longitudeDeg.coerceIn(-180.0, 180.0) else 0.0
        val safeUtcOffset = if (utcOffsetHours.isFinite()) utcOffsetHours.coerceIn(-14.0, 14.0) else 0.0
        val latRad = Math.toRadians(safeLat)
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

        val timeOffset = eqTime + 4.0 * safeLon - 60.0 * safeUtcOffset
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
        stepMinutes: Int = 15,
        horizonProfile: List<SkylinePoint> = emptyList(),
        overhangElevationDeg: Double = 90.0
    ): DaySunAnalysis {
        val safeStep = stepMinutes.coerceAtLeast(1)
        val safeAz = if (windowAzimuthDeg.isFinite()) ((windowAzimuthDeg % 360.0) + 360.0) % 360.0 else 180.0
        val safeHorizon = if (horizonObstructionDeg.isFinite()) horizonObstructionDeg.coerceIn(0.0, 65.0) else 14.0
        val safeOverhang = if (overhangElevationDeg.isFinite()) overhangElevationDeg.coerceIn(40.0, 90.0) else 90.0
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
            val azDiff = abs(angleDifferenceDeg(pos.azimuthDeg, safeAz))
            val localHorizon = effectiveHorizonAt(pos.azimuthDeg, safeHorizon, horizonProfile)
            val clearsHorizon = pos.elevationDeg > max(0.5, localHorizon)
            val clearsOverhang = safeOverhang >= 89.5 || pos.elevationDeg <= safeOverhang
            val hitsWindow = clearsHorizon && clearsOverhang && azDiff <= WINDOW_HALF_ACCEPTANCE_DEG
            val causesGlare = hitsWindow &&
                pos.elevationDeg <= GLARE_MAX_ELEVATION_DEG &&
                azDiff <= GLARE_HALF_CONE_DEG

            if (hitsWindow) {
                directMinutes += safeStep
                if (firstWindowMin == null) firstWindowMin = min
                lastWindowMin = (min + safeStep).coerceAtMost(1440)
            }
            if (causesGlare) {
                glareMinutes += safeStep
            }

            slots += SolarSlot(
                minuteOfDay = min,
                azimuthDeg = pos.azimuthDeg,
                elevationDeg = pos.elevationDeg,
                isAboveHorizon = aboveAstronomical,
                hitsWindow = hitsWindow,
                causesGlare = causesGlare
            )
            min += safeStep
        }

        return DaySunAnalysis(
            dayOfYear = dayOfYear,
            windowAzimuthDeg = safeAz,
            horizonObstructionDeg = safeHorizon,
            overhangElevationDeg = safeOverhang,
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
        baseUtcOffsetHours: Double = 1.0,
        horizonProfile: List<SkylinePoint> = emptyList(),
        observesDst: Boolean = true,
        overhangElevationDeg: Double = 90.0,
        zoneId: String? = null
    ): AnnualSunSummary {
        val months = mutableListOf<MonthlySunProfile>()
        var totalAnnualHours = 0.0
        val glareMonths = mutableListOf<String>()
        val isSouthernHemisphere = latitudeDeg < 0.0

        fun monthUtcOffset(monthIndex: Int): Double = utcOffsetForDay(
            baseUtcOffsetHours = baseUtcOffsetHours,
            observesDst = observesDst,
            latitudeDeg = latitudeDeg,
            dayOfYear = monthRepresentativeDays[monthIndex],
            zoneId = zoneId
        )

        for (i in 0 until 12) {
            val dstOffset = monthUtcOffset(i)
            val day = analyzeWindowDay(
                latitudeDeg = latitudeDeg,
                longitudeDeg = longitudeDeg,
                dayOfYear = monthRepresentativeDays[i],
                utcOffsetHours = dstOffset,
                windowAzimuthDeg = windowAzimuthDeg,
                horizonObstructionDeg = horizonObstructionDeg,
                stepMinutes = 15,
                horizonProfile = horizonProfile,
                overhangElevationDeg = overhangElevationDeg
            )
            val sunText = if (day.firstWindowSunMinute != null && day.lastWindowSunMinute != null) {
                "${formatMinute(day.firstWindowSunMinute)}–${formatRangeEndMinute(day.lastWindowSunMinute)}"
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

        // Unshaded equator-facing reference (180° South in North, 0° North in South) for relative yield
        val referenceAzimuth = if (isSouthernHemisphere) 0.0 else 180.0
        var referenceMinutes = 0.0
        var actualWeightedMinutes = 0.0
        for (i in 0 until 12) {
            val dstOffset = monthUtcOffset(i)
            val refDay = analyzeWindowDay(
                latitudeDeg = latitudeDeg,
                longitudeDeg = longitudeDeg,
                dayOfYear = monthRepresentativeDays[i],
                utcOffsetHours = dstOffset,
                windowAzimuthDeg = referenceAzimuth,
                horizonObstructionDeg = 5.0,
                stepMinutes = 15
            )
            referenceMinutes += refDay.directSunMinutes * daysInMonth[i]
            actualWeightedMinutes += months[i].directHours * 60.0 * daysInMonth[i]
        }

        val relativeYield = if (referenceMinutes > 0) {
            ((actualWeightedMinutes / referenceMinutes) * 100.0).roundToInt().coerceIn(0, 105)
        } else {
            0
        }

        val decJanFebAvg = listOf(months[11], months[0], months[1]).map { it.directHours }.average().toFloat()
        val junJulAugAvg = listOf(months[5], months[6], months[7]).map { it.directHours }.average().toFloat()
        val winterAvg = if (isSouthernHemisphere) junJulAugAvg else decJanFebAvg
        val summerAvg = if (isSouthernHemisphere) decJanFebAvg else junJulAugAvg

        return AnnualSunSummary(
            months = months,
            totalAnnualDirectHours = totalAnnualHours.roundToInt(),
            winterAvgHoursPerDay = winterAvg,
            summerAvgHoursPerDay = summerAvg,
            peakGlareMonths = glareMonths,
            relativeSolarYieldPercent = relativeYield
        )
    }

    /**
     * Returns the interpolated obstruction elevation angle at [azimuthDeg] using [profile].
     * Uses circular angular distance so profiles spanning 355°..5° interpolate seamlessly.
     */
    fun effectiveHorizonAt(
        azimuthDeg: Double,
        fallbackHorizonDeg: Double,
        profile: List<SkylinePoint>
    ): Double {
        if (profile.isEmpty()) return fallbackHorizonDeg.coerceIn(0.0, 65.0)
        val clean = profile
            .filter { it.azimuthDeg.isFinite() && it.elevationDeg.isFinite() }
            .map { SkylinePoint(((it.azimuthDeg % 360.0) + 360.0) % 360.0, it.elevationDeg.coerceIn(0.0, 65.0)) }
            .sortedBy { it.azimuthDeg }
        if (clean.isEmpty()) return fallbackHorizonDeg.coerceIn(0.0, 65.0)
        if (clean.size == 1) return clean.first().elevationDeg

        val target = ((azimuthDeg % 360.0) + 360.0) % 360.0
        for (i in clean.indices) {
            val a = clean[i]
            val b = clean[(i + 1) % clean.size]
            val span = if (i == clean.lastIndex) (b.azimuthDeg + 360.0 - a.azimuthDeg) else (b.azimuthDeg - a.azimuthDeg)
            val dist = if (target >= a.azimuthDeg) target - a.azimuthDeg else (target + 360.0 - a.azimuthDeg)
            if (span > 1e-6 && dist <= span + 1e-6) {
                val t = (dist / span).coerceIn(0.0, 1.0)
                return (a.elevationDeg + (b.elevationDeg - a.elevationDeg) * t).coerceIn(0.0, 65.0)
            }
        }
        return fallbackHorizonDeg.coerceIn(0.0, 65.0)
    }

    fun angleDifferenceDeg(a: Double, b: Double): Double {
        if (!a.isFinite() || !b.isFinite()) return 0.0
        return ((a - b + 540.0) % 360.0 + 360.0) % 360.0 - 180.0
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
        return "%02d:%02d".format(Locale.ROOT, h, m)
    }

    fun formatRangeEndMinute(minute: Int): String =
        if (minute == 1440) "24:00" else formatMinute(minute)

    fun formatHours(hours: Float): String {
        if (!hours.isFinite() || hours <= 0f) return "0m"
        val totalMin = (hours * 60f).roundToInt().coerceAtLeast(0)
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h == 0) "${m}m" else if (m == 0) "${h}h" else "${h}h ${m}m"
    }
}
