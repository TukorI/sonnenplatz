package com.example.domain

import java.time.LocalDate
import java.time.Year
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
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

data class MinuteInterval(
    val startMinute: Int,
    val endMinute: Int
)

data class SolarSlot(
    val minuteOfDay: Int,
    val azimuthDeg: Double,
    val elevationDeg: Double,
    val isAboveHorizon: Boolean,
    val hitsWindow: Boolean,
    val causesGlare: Boolean,
    val windowIrradianceWm2: Double = 0.0
)

data class ClearSkyIrradiance(
    val dniWm2: Double,
    val dhiWm2: Double,
    val ghiWm2: Double
)

data class AnnualPanelYield(
    val annualKwhPerKwp: Double,
    val yieldPercentOfOptimal: Int,
    val optimalTiltDeg: Int,
    val directSharePercent: Int,
    val monthlyKwhPerKwp: List<Float>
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
    val slots: List<SolarSlot>,
    val sunIntervals: List<MinuteInterval> = emptyList(),
    val glareIntervals: List<MinuteInterval> = emptyList(),
    val peakWindowWm2: Int = 0,
    val dailyWindowKwhM2: Float = 0f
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
    val peakElevationDeg: Double,
    val monthlyKwhM2: Float = 0f
)

data class AnnualSunSummary(
    val months: List<MonthlySunProfile>,
    val totalAnnualDirectHours: Int,
    val winterAvgHoursPerDay: Float,
    val summerAvgHoursPerDay: Float,
    val peakGlareMonths: List<String>,
    val relativeSolarYieldPercent: Int,
    val annualWindowKwhM2: Float = 0f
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

    private fun resolveZone(zoneId: String?): ZoneId =
        if (!zoneId.isNullOrBlank()) {
            runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.systemDefault() }
        } else {
            ZoneId.systemDefault()
        }

    fun currentDayOfYear(zoneId: String? = null): Int =
        ZonedDateTime.now(resolveZone(zoneId)).dayOfYear

    fun currentMinuteOfDay(zoneId: String? = null): Int {
        val now = ZonedDateTime.now(resolveZone(zoneId))
        return now.hour * 60 + now.minute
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
        val sunIntervals = mutableListOf<MinuteInterval>()
        val glareIntervals = mutableListOf<MinuteInterval>()
        var currentSunStart: Int? = null
        var currentGlareStart: Int? = null
        var directMinutes = 0
        var glareMinutes = 0
        var sunriseMin: Int? = null
        var sunsetMin: Int? = null
        var peakElevation = -90.0
        var peakWindowWm2 = 0.0
        var dailyWindowWhM2 = 0.0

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

            val slotWm2 = if (aboveAstronomical) {
                val sky = calculateClearSkyIrradiance(pos.elevationDeg, dayOfYear)
                val cosInc = calculateIncidenceCos(pos.azimuthDeg, pos.elevationDeg, safeAz, 90.0)
                val directWm2 = if (clearsHorizon && clearsOverhang && cosInc > 0.0) sky.dniWm2 * cosInc else 0.0
                val diffuseWm2 = sky.dhiWm2 * 0.5 + sky.ghiWm2 * 0.10
                (directWm2 + diffuseWm2).coerceAtLeast(0.0)
            } else {
                0.0
            }
            if (slotWm2 > peakWindowWm2) peakWindowWm2 = slotWm2
            dailyWindowWhM2 += slotWm2 * (safeStep / 60.0)

            if (hitsWindow) {
                directMinutes += safeStep
                if (currentSunStart == null) currentSunStart = min
            } else if (currentSunStart != null) {
                sunIntervals += MinuteInterval(currentSunStart, min.coerceAtMost(1440))
                currentSunStart = null
            }

            if (causesGlare) {
                glareMinutes += safeStep
                if (currentGlareStart == null) currentGlareStart = min
            } else if (currentGlareStart != null) {
                glareIntervals += MinuteInterval(currentGlareStart, min.coerceAtMost(1440))
                currentGlareStart = null
            }

            slots += SolarSlot(
                minuteOfDay = min,
                azimuthDeg = pos.azimuthDeg,
                elevationDeg = pos.elevationDeg,
                isAboveHorizon = aboveAstronomical,
                hitsWindow = hitsWindow,
                causesGlare = causesGlare,
                windowIrradianceWm2 = slotWm2
            )
            min += safeStep
        }

        if (currentSunStart != null) {
            sunIntervals += MinuteInterval(currentSunStart, 1440)
        }
        if (currentGlareStart != null) {
            glareIntervals += MinuteInterval(currentGlareStart, 1440)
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
            firstWindowSunMinute = sunIntervals.firstOrNull()?.startMinute,
            lastWindowSunMinute = sunIntervals.lastOrNull()?.endMinute,
            peakElevationDeg = peakElevation,
            slots = slots,
            sunIntervals = sunIntervals,
            glareIntervals = glareIntervals,
            peakWindowWm2 = peakWindowWm2.roundToInt(),
            dailyWindowKwhM2 = (dailyWindowWhM2 / 1000.0).toFloat()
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
        var totalAnnualKwhM2 = 0.0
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
            val sunText = if (day.sunIntervals.isNotEmpty()) {
                formatIntervals(day.sunIntervals)
            } else {
                "Keine direkte Sonne"
            }
            if (day.glareHours >= 1.5f) {
                glareMonths += monthLabels[i]
            }
            val monthKwhM2 = day.dailyWindowKwhM2 * daysInMonth[i]
            totalAnnualHours += day.directSunHours * daysInMonth[i]
            totalAnnualKwhM2 += monthKwhM2
            months += MonthlySunProfile(
                monthIndex = i,
                monthShort = monthLabels[i],
                directHours = day.directSunHours,
                glareHours = day.glareHours,
                sunWindowText = sunText,
                peakElevationDeg = day.peakElevationDeg,
                monthlyKwhM2 = monthKwhM2
            )
        }

        // Unshaded equator-facing reference (180° South in North, 0° North in South, 0° horizon) for relative yield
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
                horizonObstructionDeg = 0.0,
                stepMinutes = 15
            )
            referenceMinutes += refDay.directSunMinutes * daysInMonth[i]
            actualWeightedMinutes += months[i].directHours * 60.0 * daysInMonth[i]
        }

        val relativeYield = if (referenceMinutes > 0) {
            ((actualWeightedMinutes / referenceMinutes) * 100.0).roundToInt().coerceIn(0, 100)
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
            relativeSolarYieldPercent = relativeYield,
            annualWindowKwhM2 = totalAnnualKwhM2.toFloat()
        )
    }

    /**
     * Clear-sky solar irradiance model (Kasten-Young air mass + Meinel direct transmittance + isotropic diffuse sky).
     */
    fun calculateClearSkyIrradiance(elevationDeg: Double, dayOfYear: Int): ClearSkyIrradiance {
        if (!elevationDeg.isFinite() || elevationDeg <= 0.0) {
            return ClearSkyIrradiance(0.0, 0.0, 0.0)
        }
        val elev = elevationDeg.coerceIn(0.05, 90.0)
        val elevRad = Math.toRadians(elev)
        val sinElev = sin(elevRad).coerceAtLeast(1e-4)
        val g0 = 1361.0 * (1.0 + 0.033 * cos(2.0 * PI * dayOfYear.coerceIn(1, 366) / 365.0))
        val airMass = (1.0 / (sinElev + 0.50572 * (elev + 6.07995).pow(-1.6364))).coerceIn(1.0, 38.0)
        val dni = (g0 * 0.7.pow(airMass.pow(0.678))).coerceIn(0.0, 1100.0)
        val dhi = (0.14 * g0 * sinElev.pow(0.7)).coerceIn(0.0, 260.0)
        val ghi = dni * sinElev + dhi
        return ClearSkyIrradiance(dniWm2 = dni, dhiWm2 = dhi, ghiWm2 = ghi)
    }

    /**
     * Cosine of the angle of incidence between the sun ray and a surface normal tilted by [surfaceTiltDeg]
     * from horizontal (0° = flat roof, 90° = vertical wall/window) facing [surfaceAzDeg].
     */
    fun calculateIncidenceCos(
        sunAzDeg: Double,
        sunElevDeg: Double,
        surfaceAzDeg: Double,
        surfaceTiltDeg: Double
    ): Double {
        if (!sunAzDeg.isFinite() || !sunElevDeg.isFinite() || !surfaceAzDeg.isFinite() || !surfaceTiltDeg.isFinite()) {
            return 0.0
        }
        val elevRad = Math.toRadians(sunElevDeg.coerceIn(0.0, 90.0))
        val tiltRad = Math.toRadians(surfaceTiltDeg.coerceIn(0.0, 90.0))
        val azDiffRad = Math.toRadians(angleDifferenceDeg(sunAzDeg, surfaceAzDeg))
        return (sin(elevRad) * cos(tiltRad) + cos(elevRad) * sin(tiltRad) * cos(azDiffRad)).coerceIn(-1.0, 1.0)
    }

    /**
     * Plane-of-array irradiance simulation over all 12 months for a PV module with [panelAzimuthDeg] and [panelTiltDeg],
     * factoring in horizon profile, upper balcony overhang, clearness/weather factor, and system performance ratio.
     */
    fun calculateAnnualPanelYield(
        latitudeDeg: Double,
        longitudeDeg: Double,
        panelAzimuthDeg: Double,
        panelTiltDeg: Int,
        horizonObstructionDeg: Double,
        horizonProfile: List<SkylinePoint> = emptyList(),
        overhangElevationDeg: Double = 90.0,
        baseUtcOffsetHours: Double = 1.0,
        observesDst: Boolean = true,
        zoneId: String? = null,
        performanceRatio: Double = 0.78,
        weatherClearnessFactor: Double = 0.58
    ): AnnualPanelYield {
        val safeLat = if (latitudeDeg.isFinite()) latitudeDeg.coerceIn(-89.9, 89.9) else 51.0
        val safeAz = if (panelAzimuthDeg.isFinite()) ((panelAzimuthDeg % 360.0) + 360.0) % 360.0 else 180.0
        val safeTilt = panelTiltDeg.coerceIn(0, 90).toDouble()
        val safeHor = if (horizonObstructionDeg.isFinite()) horizonObstructionDeg.coerceIn(0.0, 65.0) else 14.0
        val safeOverhang = if (overhangElevationDeg.isFinite()) overhangElevationDeg.coerceIn(40.0, 90.0) else 90.0

        val isSouthern = safeLat < 0.0
        val optimalAz = if (isSouthern) 0.0 else 180.0
        val optimalTilt = (abs(safeLat) - 10.0).roundToInt().coerceIn(12, 48)
        // Simple latitude-sensitive atmospheric clearness (slightly cloudier in Northern Europe, sunnier in subtropics)
        val latClearness = (weatherClearnessFactor + (48.0 - abs(safeLat)) * 0.0045).coerceIn(0.45, 0.76)

        val cosTilt = cos(Math.toRadians(safeTilt))
        val cosOptTilt = cos(Math.toRadians(optimalTilt.toDouble()))
        val albedo = 0.20

        var actualDirectWhM2 = 0.0
        var actualDiffuseWhM2 = 0.0
        var optimalTotalWhM2 = 0.0
        val monthlyKwhPerKwp = MutableList(12) { 0f }

        val stepMin = 20
        val stepHours = stepMin / 60.0

        for (i in 0 until 12) {
            val doy = monthRepresentativeDays[i]
            val offset = utcOffsetForDay(baseUtcOffsetHours, observesDst, safeLat, doy, zoneId)
            var monthDirect = 0.0
            var monthDiffuse = 0.0
            var monthOpt = 0.0

            var min = 0
            while (min < 24 * 60) {
                val pos = calculateSolarPosition(safeLat, longitudeDeg, doy, min, offset)
                if (pos.elevationDeg > 0.0) {
                    val sky = calculateClearSkyIrradiance(pos.elevationDeg, doy)
                    val localHor = effectiveHorizonAt(pos.azimuthDeg, safeHor, horizonProfile)
                    val clearsHor = pos.elevationDeg > max(0.5, localHor)
                    val clearsOver = safeOverhang >= 89.5 || pos.elevationDeg <= safeOverhang

                    val cosInc = calculateIncidenceCos(pos.azimuthDeg, pos.elevationDeg, safeAz, safeTilt)
                    val dir = if (clearsHor && clearsOver && cosInc > 0.0) sky.dniWm2 * cosInc else 0.0
                    val diff = sky.dhiWm2 * (1.0 + cosTilt) * 0.5 + sky.ghiWm2 * albedo * (1.0 - cosTilt) * 0.5
                    monthDirect += dir * stepHours
                    monthDiffuse += diff * stepHours

                    val optCosInc = calculateIncidenceCos(pos.azimuthDeg, pos.elevationDeg, optimalAz, optimalTilt.toDouble())
                    val optDir = if (optCosInc > 0.0) sky.dniWm2 * optCosInc else 0.0
                    val optDiff = sky.dhiWm2 * (1.0 + cosOptTilt) * 0.5 + sky.ghiWm2 * albedo * (1.0 - cosOptTilt) * 0.5
                    monthOpt += (optDir + optDiff) * stepHours
                }
                min += stepMin
            }

            val days = daysInMonth[i]
            actualDirectWhM2 += monthDirect * days
            actualDiffuseWhM2 += monthDiffuse * days
            optimalTotalWhM2 += monthOpt * days
            val monthTotalKwhM2 = ((monthDirect + monthDiffuse) * days) / 1000.0
            monthlyKwhPerKwp[i] = (monthTotalKwhM2 * latClearness * performanceRatio).toFloat()
        }

        val actualTotalWhM2 = actualDirectWhM2 + actualDiffuseWhM2
        val annualKwhPerKwp = (actualTotalWhM2 / 1000.0) * latClearness * performanceRatio
        val yieldPct = if (optimalTotalWhM2 > 1.0) {
            ((actualTotalWhM2 / optimalTotalWhM2) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        val directShare = if (actualTotalWhM2 > 1.0) {
            ((actualDirectWhM2 / actualTotalWhM2) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        return AnnualPanelYield(
            annualKwhPerKwp = annualKwhPerKwp,
            yieldPercentOfOptimal = yieldPct,
            optimalTiltDeg = optimalTilt,
            directSharePercent = directShare,
            monthlyKwhPerKwp = monthlyKwhPerKwp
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
        val safeFallback = fallbackHorizonDeg.coerceIn(0.0, 65.0)
        if (clean.isEmpty()) return safeFallback
        if (clean.size == 1) {
            // Blend a single measured obstacle smoothly into the baseline horizon over ±30°
            val pt = clean.first()
            val angularDist = abs(angleDifferenceDeg(azimuthDeg, pt.azimuthDeg))
            if (angularDist >= 30.0) return safeFallback
            val weight = 1.0 - (angularDist / 30.0)
            return (safeFallback + (pt.elevationDeg - safeFallback) * weight).coerceIn(0.0, 65.0)
        }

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

    fun formatIntervals(intervals: List<MinuteInterval>): String =
        intervals.joinToString(", ") { "${formatMinute(it.startMinute)}–${formatRangeEndMinute(it.endMinute)}" }

    fun formatHours(hours: Float): String {
        if (!hours.isFinite() || hours <= 0f) return "0m"
        val totalMin = (hours * 60f).roundToInt().coerceAtLeast(0)
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h == 0) "${m}m" else if (m == 0) "${h}h" else "${h}h ${m}m"
    }
}
