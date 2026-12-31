package com.example

import com.example.domain.ApartmentVerdictKey
import com.example.domain.DeskTipKey
import com.example.domain.PraxisAdvisor
import com.example.domain.SolarEngine
import com.example.domain.SolarTipKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SolarEngineTest {

    @Test
    fun solarNoonInBerlinPointsSouth() {
        val pos = SolarEngine.calculateSolarPosition(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            dayOfYear = 172, // June 21
            minutesFromMidnight = 13 * 60 + 10, // ~13:10 CEST solar noon
            utcOffsetHours = 2.0
        )
        assertTrue("Expected near South (180 deg), got ${pos.azimuthDeg}", pos.azimuthDeg in 168.0..192.0)
        assertTrue("Expected high summer elevation > 55 deg, got ${pos.elevationDeg}", pos.elevationDeg > 55.0)
    }

    @Test
    fun southWindowReceivesMoreSunThanNorthWindow() {
        val south = SolarEngine.analyzeWindowDay(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            dayOfYear = 80, // Equinox
            utcOffsetHours = 1.0,
            windowAzimuthDeg = 180.0,
            horizonObstructionDeg = 10.0
        )
        val north = SolarEngine.analyzeWindowDay(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            dayOfYear = 80,
            utcOffsetHours = 1.0,
            windowAzimuthDeg = 0.0,
            horizonObstructionDeg = 10.0
        )
        assertTrue("South should get > 6h sun on equinox", south.directSunHours > 6.0f)
        assertEquals(0f, north.directSunHours, 0.01f)
    }

    @Test
    fun highHorizonObstructionBlocksWinterSun() {
        val openSouth = SolarEngine.analyzeFullYear(52.52, 13.40, 180.0, 5.0)
        val courtyardSouth = SolarEngine.analyzeFullYear(52.52, 13.40, 180.0, 35.0)
        assertTrue(
            "Open horizon winter sun (${openSouth.winterAvgHoursPerDay}) should exceed steep courtyard (${courtyardSouth.winterAvgHoursPerDay})",
            openSouth.winterAvgHoursPerDay > courtyardSouth.winterAvgHoursPerDay + 1.5f
        )

        val verdict = PraxisAdvisor.evaluateApartment(180.0, 42.0, courtyardSouth)
        assertEquals(ApartmentVerdictKey.COURTYARD, verdict.verdictKey)
    }

    @Test
    fun formatMinuteWrapsAndUsesAsciiDigits() {
        assertEquals("00:00", SolarEngine.formatMinute(0))
        assertEquals("00:00", SolarEngine.formatMinute(1440))
        assertEquals("23:45", SolarEngine.formatMinute(-15))
        assertEquals("13:05", SolarEngine.formatMinute(13 * 60 + 5))
    }

    @Test
    fun skylineProfileInterpolatesAcrossNorthWrap() {
        val profile = listOf(
            com.example.domain.SkylinePoint(350.0, 20.0),
            com.example.domain.SkylinePoint(10.0, 40.0)
        )
        val atZero = SolarEngine.effectiveHorizonAt(0.0, 10.0, profile)
        assertEquals(30.0, atZero, 0.01)

        val atTen = SolarEngine.effectiveHorizonAt(10.0, 10.0, profile)
        assertEquals(40.0, atTen, 0.01)
    }

    @Test
    fun extremeLatitudesRemainFiniteAndSane() {
        val equator = SolarEngine.calculateSolarPosition(0.0, 0.0, 80, 12 * 60, 0.0)
        assertTrue(equator.elevationDeg.isFinite() && equator.azimuthDeg.isFinite())
        assertTrue("Equinox solar noon at equator should be near zenith", equator.elevationDeg > 80.0)

        val arcticSummer = SolarEngine.analyzeWindowDay(
            latitudeDeg = 68.5,
            longitudeDeg = 18.0,
            dayOfYear = 172,
            utcOffsetHours = 2.0,
            windowAzimuthDeg = 180.0,
            horizonObstructionDeg = 0.0
        )
        assertTrue(arcticSummer.peakElevationDeg > 40.0)
        assertTrue(arcticSummer.directSunMinutes > 0)
    }

    @Test
    fun balconySolarScalesWithWattageTiltAndPrice() {
        val annual = SolarEngine.analyzeFullYear(52.52, 13.40, 180.0, 10.0)
        val base = PraxisAdvisor.evaluateBalconySolar(
            180.0,
            10.0,
            annual,
            com.example.domain.SolarSystemConfig(wattPeak = 800, tiltDeg = 32, priceEuroPerKwh = 0.35)
        )
        val doubled = PraxisAdvisor.evaluateBalconySolar(
            180.0,
            10.0,
            annual,
            com.example.domain.SolarSystemConfig(wattPeak = 1600, tiltDeg = 32, priceEuroPerKwh = 0.35)
        )
        assertTrue("1600 Wp should roughly double 800 Wp yield", doubled.estimatedKwhYear > base.estimatedKwhYear * 1.8)
        assertTrue(doubled.estimatedSavingsEuroPerYear > base.estimatedSavingsEuroPerYear)
    }

    @Test
    fun southernHemisphereNorthWindowBeatsSouthAndSeasonsInvert() {
        val north = SolarEngine.analyzeFullYear(
            latitudeDeg = -33.87,
            longitudeDeg = 151.21,
            windowAzimuthDeg = 0.0,
            horizonObstructionDeg = 10.0,
            baseUtcOffsetHours = 10.0,
            observesDst = true
        )
        val south = SolarEngine.analyzeFullYear(
            latitudeDeg = -33.87,
            longitudeDeg = 151.21,
            windowAzimuthDeg = 180.0,
            horizonObstructionDeg = 10.0,
            baseUtcOffsetHours = 10.0,
            observesDst = true
        )
        assertTrue(
            "In Sydney, North window (${north.totalAnnualDirectHours}h) should beat South (${south.totalAnnualDirectHours}h)",
            north.totalAnnualDirectHours > south.totalAnnualDirectHours + 500
        )
        assertTrue(
            "In Sydney, Dec peak elevation (${north.months[11].peakElevationDeg}) should exceed Jun (${north.months[5].peakElevationDeg})",
            north.months[11].peakElevationDeg > north.months[5].peakElevationDeg + 30.0
        )
        val verdict = PraxisAdvisor.evaluateApartment(0.0, 10.0, north, isSouthernHemisphere = true)
        assertEquals(ApartmentVerdictKey.SOUTH_YEAR, verdict.verdictKey)
    }

    @Test
    fun longitudeShiftsSolarNoonAndWindowEndExceedsStart() {
        val berlin = SolarEngine.analyzeWindowDay(
            latitudeDeg = 51.5,
            longitudeDeg = 13.40,
            dayOfYear = 80,
            utcOffsetHours = 1.0,
            windowAzimuthDeg = 180.0,
            horizonObstructionDeg = 10.0
        )
        val cologne = SolarEngine.analyzeWindowDay(
            latitudeDeg = 51.5,
            longitudeDeg = 6.96,
            dayOfYear = 80,
            utcOffsetHours = 1.0,
            windowAzimuthDeg = 180.0,
            horizonObstructionDeg = 10.0
        )
        val berlinFirst = requireNotNull(berlin.firstWindowSunMinute)
        val berlinLast = requireNotNull(berlin.lastWindowSunMinute)
        val cologneFirst = requireNotNull(cologne.firstWindowSunMinute)
        val cologneLast = requireNotNull(cologne.lastWindowSunMinute)
        val berlinMid = (berlinFirst + berlinLast) / 2
        val cologneMid = (cologneFirst + cologneLast) / 2
        val shiftMin = cologneMid - berlinMid
        assertTrue("Expected ~26 min later solar noon in Cologne vs Berlin, got $shiftMin min", shiftMin in 15..40)
        assertTrue("End minute should always exceed start minute when direct sun > 0", berlinLast > berlinFirst)
    }

    @Test
    fun utcOffsetForDayRespectsHemisphereAndDstFlag() {
        assertEquals(2.0, SolarEngine.utcOffsetForDay(1.0, true, 52.52, 172), 0.01) // Berlin Jun (CEST)
        assertEquals(1.0, SolarEngine.utcOffsetForDay(1.0, true, 52.52, 355), 0.01) // Berlin Dec (CET)
        assertEquals(10.0, SolarEngine.utcOffsetForDay(10.0, true, -33.87, 172), 0.01) // Sydney Jun (AEST)
        assertEquals(11.0, SolarEngine.utcOffsetForDay(10.0, true, -33.87, 355), 0.01) // Sydney Dec (AEDT)
        assertEquals(9.0, SolarEngine.utcOffsetForDay(9.0, false, 35.68, 172), 0.01) // Tokyo Jun (no DST)
    }

    @Test
    fun exactZoneIdHandlesDstTransitionsAndTimezones() {
        // Europe/Berlin: winter (Jan 15 -> +1), DST summer (Jul 1 -> +2)
        assertEquals(1.0, SolarEngine.utcOffsetForDay(1.0, true, 52.52, 15, "Europe/Berlin"), 0.01)
        assertEquals(2.0, SolarEngine.utcOffsetForDay(1.0, true, 52.52, 182, "Europe/Berlin"), 0.01)
        // America/New_York: EST (-5) vs EDT (-4)
        assertEquals(-5.0, SolarEngine.utcOffsetForDay(-5.0, true, 40.71, 15, "America/New_York"), 0.01)
        assertEquals(-4.0, SolarEngine.utcOffsetForDay(-5.0, true, 40.71, 182, "America/New_York"), 0.01)
        // Australia/Sydney: AEST (+10 in Jun) vs AEDT (+11 in Dec)
        assertEquals(10.0, SolarEngine.utcOffsetForDay(10.0, true, -33.87, 172, "Australia/Sydney"), 0.01)
        assertEquals(11.0, SolarEngine.utcOffsetForDay(10.0, true, -33.87, 355, "Australia/Sydney"), 0.01)
        // Asia/Tokyo: constant +9 year-round
        assertEquals(9.0, SolarEngine.utcOffsetForDay(9.0, false, 35.68, 182, "Asia/Tokyo"), 0.01)
    }

    @Test
    fun balconyOverhangBlocksSteepSummerMiddaySunWhileKeepingWinterSun() {
        val openSummer = SolarEngine.analyzeWindowDay(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            dayOfYear = 172, // June 21 (~60.9° peak in Berlin)
            utcOffsetHours = 2.0,
            windowAzimuthDeg = 180.0,
            horizonObstructionDeg = 10.0,
            overhangElevationDeg = 90.0
        )
        val coveredSummer = SolarEngine.analyzeWindowDay(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            dayOfYear = 172,
            utcOffsetHours = 2.0,
            windowAzimuthDeg = 180.0,
            horizonObstructionDeg = 10.0,
            overhangElevationDeg = 50.0
        )
        assertTrue(
            "Overhang at 50° should reduce June direct sun (${coveredSummer.directSunMinutes} < ${openSummer.directSunMinutes})",
            coveredSummer.directSunMinutes < openSummer.directSunMinutes
        )
        assertTrue(
            "Overhang at 50° should still allow lower morning/afternoon June sun",
            coveredSummer.directSunMinutes > 0
        )

        val openWinter = SolarEngine.analyzeWindowDay(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            dayOfYear = 355, // Dec 21 (~14° peak in Berlin)
            utcOffsetHours = 1.0,
            windowAzimuthDeg = 180.0,
            horizonObstructionDeg = 5.0,
            overhangElevationDeg = 90.0
        )
        val coveredWinter = SolarEngine.analyzeWindowDay(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            dayOfYear = 355,
            utcOffsetHours = 1.0,
            windowAzimuthDeg = 180.0,
            horizonObstructionDeg = 5.0,
            overhangElevationDeg = 50.0
        )
        assertEquals(
            "Overhang at 50° should not block low ~14° Dec sun",
            openWinter.directSunMinutes,
            coveredWinter.directSunMinutes
        )
    }

    @Test
    fun edgeCaseInputsStayFiniteAndSafe() {
        val pos = SolarEngine.calculateSolarPosition(
            latitudeDeg = Double.NaN,
            longitudeDeg = Double.POSITIVE_INFINITY,
            dayOfYear = 172,
            minutesFromMidnight = 720,
            utcOffsetHours = Double.NaN
        )
        assertTrue(pos.azimuthDeg.isFinite() && pos.elevationDeg.isFinite())

        val day = SolarEngine.analyzeWindowDay(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            dayOfYear = 172,
            utcOffsetHours = 2.0,
            windowAzimuthDeg = Double.NaN,
            horizonObstructionDeg = Double.POSITIVE_INFINITY,
            overhangElevationDeg = Double.NaN,
            stepMinutes = 0 // must not infinite-loop
        )
        assertTrue(day.directSunHours.isFinite())
        assertEquals("0m", SolarEngine.formatHours(Float.NaN))
        assertEquals("0m", SolarEngine.formatHours(Float.POSITIVE_INFINITY))
        assertEquals("0m", SolarEngine.formatHours(-3.5f))
        assertEquals("24:00", SolarEngine.formatRangeEndMinute(1440))
        assertEquals(0.0, SolarEngine.angleDifferenceDeg(Double.NaN, 180.0), 0.001)
        assertEquals(-20.0, SolarEngine.angleDifferenceDeg(350.0, 10.0), 0.001)
        assertEquals(20.0, SolarEngine.angleDifferenceDeg(10.0, 350.0), 0.001)
    }

    @Test
    fun praxisAdvisorHandlesEmptyMonthsZeroYieldAndDuplicatePlantIds() {
        val today = SolarEngine.analyzeWindowDay(52.52, 13.40, 172, 2.0, 180.0, 10.0)
        val emptyAnnual = com.example.domain.AnnualSunSummary(
            months = emptyList(),
            totalAnnualDirectHours = 0,
            winterAvgHoursPerDay = 0f,
            summerAvgHoursPerDay = 0f,
            peakGlareMonths = emptyList(),
            relativeSolarYieldPercent = 0
        )
        val glare = PraxisAdvisor.evaluateDeskGlare(180.0, today, emptyAnnual)
        assertEquals(DeskTipKey.EQUATOR, glare.tipKey)
        assertTrue(glare.riskTier in 0..3)

        val fullyBlocked = SolarEngine.analyzeFullYear(52.52, 13.40, 0.0, 65.0)
        val solar = PraxisAdvisor.evaluateBalconySolar(0.0, 65.0, fullyBlocked)
        assertEquals(0, solar.yieldPercent)
        assertEquals(0, solar.estimatedKwhYear)
        assertEquals(0, solar.estimatedSavingsEuroPerYear)

        val southHemiSolar = PraxisAdvisor.evaluateBalconySolar(
            180.0,
            10.0,
            emptyAnnual,
            isSouthernHemisphere = true
        )
        assertEquals(SolarTipKey.LOW_RETURN, southHemiSolar.tipKey)

        val dupA = com.example.domain.PlantProfile(
            name = "A",
            botanical = "",
            minSunHours = 1f,
            maxSunHours = 3f,
            prefersDirectSun = false,
            indoorHint = "",
            id = "dup"
        )
        val dupB = com.example.domain.PlantProfile(
            name = "B",
            botanical = "",
            minSunHours = 1f,
            maxSunHours = 3f,
            prefersDirectSun = false,
            indoorHint = "",
            id = "dup"
        )
        val evals = PraxisAdvisor.evaluatePlants(fullyBlocked, today, 10.0, listOf(dupA, dupB))
        assertEquals(evals.size, evals.map { it.plant.id }.toSet().size)
    }

    @Test
    fun overhangCreatesSplitSunIntervalsAndFormatIntervalsJoinsThem() {
        val coveredSummer = SolarEngine.analyzeWindowDay(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            dayOfYear = 172,
            utcOffsetHours = 2.0,
            windowAzimuthDeg = 180.0,
            horizonObstructionDeg = 10.0,
            overhangElevationDeg = 50.0
        )
        assertTrue(
            "Expected split morning/afternoon sun intervals with 50° overhang, got ${coveredSummer.sunIntervals}",
            coveredSummer.sunIntervals.size >= 2
        )
        val formatted = SolarEngine.formatIntervals(coveredSummer.sunIntervals)
        assertTrue("Expected comma-separated intervals, got '$formatted'", formatted.contains(", "))
        assertTrue(coveredSummer.firstWindowSunMinute == coveredSummer.sunIntervals.first().startMinute)
        assertTrue(coveredSummer.lastWindowSunMinute == coveredSummer.sunIntervals.last().endMinute)
    }

    @Test
    fun openHorizonRelativeYieldNeverExceeds100Percent() {
        val openSouth = SolarEngine.analyzeFullYear(52.52, 13.40, 180.0, 0.0)
        assertTrue(
            "Expected relativeSolarYieldPercent in 0..100, got ${openSouth.relativeSolarYieldPercent}",
            openSouth.relativeSolarYieldPercent in 0..100
        )
    }

    @Test
    fun singleSkylinePointBlendsOverThirtyDegreesInsteadOfAllDirections() {
        val profile = listOf(com.example.domain.SkylinePoint(180.0, 40.0))
        assertEquals(40.0, SolarEngine.effectiveHorizonAt(180.0, 10.0, profile), 0.01)
        val atEdge = SolarEngine.effectiveHorizonAt(195.0, 10.0, profile)
        assertTrue("Expected blended horizon between 10° and 40° at +15°, got $atEdge", atEdge > 10.0 && atEdge < 40.0)
        assertEquals(10.0, SolarEngine.effectiveHorizonAt(0.0, 10.0, profile), 0.01)
    }

    @Test
    fun balconySolarReflectsTiltAndLatitudeAndSnapshotKeepsSkyline() {
        val annual = SolarEngine.analyzeFullYear(52.52, 13.40, 180.0, 10.0)
        val optimalTilt = PraxisAdvisor.evaluateBalconySolar(
            windowAzimuthDeg = 180.0,
            horizonDeg = 10.0,
            annualSummary = annual,
            systemConfig = com.example.domain.SolarSystemConfig(wattPeak = 800, tiltDeg = 32, priceEuroPerKwh = 0.35),
            latitudeDeg = 52.52
        )
        val verticalTilt = PraxisAdvisor.evaluateBalconySolar(
            windowAzimuthDeg = 180.0,
            horizonDeg = 10.0,
            annualSummary = annual,
            systemConfig = com.example.domain.SolarSystemConfig(wattPeak = 800, tiltDeg = 90, priceEuroPerKwh = 0.35),
            latitudeDeg = 52.52
        )
        assertTrue(
            "Vertical 90° yield% (${verticalTilt.yieldPercent}) should be below optimal 32° (${optimalTilt.yieldPercent})",
            verticalTilt.yieldPercent < optimalTilt.yieldPercent
        )

        val mediterranean = PraxisAdvisor.evaluateBalconySolar(
            windowAzimuthDeg = 180.0,
            horizonDeg = 10.0,
            annualSummary = annual,
            systemConfig = com.example.domain.SolarSystemConfig(wattPeak = 800, tiltDeg = 32, priceEuroPerKwh = 0.35),
            latitudeDeg = 35.0
        )
        assertTrue(
            "Lower latitude kWh (${mediterranean.estimatedKwhYear}) should exceed higher latitude (${optimalTilt.estimatedKwhYear})",
            mediterranean.estimatedKwhYear > optimalTilt.estimatedKwhYear
        )

        val sky = listOf(com.example.domain.SkylinePoint(170.0, 22.0), com.example.domain.SkylinePoint(190.0, 28.0))
        val record = com.example.domain.SavedSpotRecord(
            id = "s1",
            label = "Loggia",
            azimuthDeg = 180.0,
            horizonDeg = 12.0,
            skylineProfile = sky
        )
        assertEquals(sky, record.toSnapshot("A").skylineProfile)
    }

    @Test
    fun timezoneAwareNowHelpersReturnValidRanges() {
        val doy = SolarEngine.currentDayOfYear("Asia/Tokyo")
        val min = SolarEngine.currentMinuteOfDay("America/New_York")
        assertTrue("dayOfYear out of range: $doy", doy in 1..366)
        assertTrue("minuteOfDay out of range: $min", min in 0..1439)
    }

    @Test
    fun clearSkyIrradianceAndIncidenceCosMatchSolarGeometry() {
        val night = SolarEngine.calculateClearSkyIrradiance(-5.0, 172)
        assertEquals(0.0, night.dniWm2, 0.001)
        assertEquals(0.0, night.dhiWm2, 0.001)
        assertEquals(0.0, night.ghiWm2, 0.001)

        val lowSun = SolarEngine.calculateClearSkyIrradiance(10.0, 172)
        val highSun = SolarEngine.calculateClearSkyIrradiance(60.0, 172)
        assertTrue("High sun DNI (${highSun.dniWm2}) should exceed low sun (${lowSun.dniWm2})", highSun.dniWm2 > lowSun.dniWm2)
        assertTrue("High sun GHI (${highSun.ghiWm2}) should exceed low sun (${lowSun.ghiWm2})", highSun.ghiWm2 > lowSun.ghiWm2)
        assertTrue(highSun.ghiWm2 in 600.0..1200.0)

        // Sun directly perpendicular to south-facing 30° tilted panel (sun elev = 60°, az = 180°)
        val normalCos = SolarEngine.calculateIncidenceCos(180.0, 60.0, 180.0, 30.0)
        assertEquals(1.0, normalCos, 0.01)

        // Sun behind a vertical south-facing wall (sun at north, az = 0°)
        val behindCos = SolarEngine.calculateIncidenceCos(0.0, 30.0, 180.0, 90.0)
        assertTrue("Expected negative incidence cosine behind wall, got $behindCos", behindCos < 0.0)
    }

    @Test
    fun annualPanelYieldProducesRealisticBerlinSouthCurveAndBeatsNorthOrVertical() {
        val southOpt = SolarEngine.calculateAnnualPanelYield(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            panelAzimuthDeg = 180.0,
            panelTiltDeg = 35,
            horizonObstructionDeg = 5.0,
            baseUtcOffsetHours = 1.0,
            observesDst = true,
            zoneId = "Europe/Berlin"
        )
        val southVert = SolarEngine.calculateAnnualPanelYield(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            panelAzimuthDeg = 180.0,
            panelTiltDeg = 90,
            horizonObstructionDeg = 5.0,
            baseUtcOffsetHours = 1.0,
            observesDst = true,
            zoneId = "Europe/Berlin"
        )
        val northOpt = SolarEngine.calculateAnnualPanelYield(
            latitudeDeg = 52.52,
            longitudeDeg = 13.40,
            panelAzimuthDeg = 0.0,
            panelTiltDeg = 35,
            horizonObstructionDeg = 5.0,
            baseUtcOffsetHours = 1.0,
            observesDst = true,
            zoneId = "Europe/Berlin"
        )

        assertEquals(12, southOpt.monthlyKwhPerKwp.size)
        assertTrue(
            "Expected Berlin south 35° yield in 700..1250 kWh/kWp, got ${southOpt.annualKwhPerKwp}",
            southOpt.annualKwhPerKwp in 700.0..1250.0
        )
        assertTrue("Optimal south should exceed vertical 90°", southOpt.annualKwhPerKwp > southVert.annualKwhPerKwp)
        assertTrue("South should substantially exceed north", southOpt.annualKwhPerKwp > northOpt.annualKwhPerKwp * 1.4)
        assertTrue("Summer month should exceed winter month", southOpt.monthlyKwhPerKwp[5] > southOpt.monthlyKwhPerKwp[11] * 2f)
        assertTrue("Direct share should be 40..95%", southOpt.directSharePercent in 40..95)
    }
}
