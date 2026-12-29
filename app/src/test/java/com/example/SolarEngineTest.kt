package com.example

import com.example.domain.PraxisAdvisor
import com.example.domain.SolarEngine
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
        assertTrue(verdict.title.contains("Schatten", ignoreCase = true))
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
    fun proFeatureFlagsStayHiddenInReleaseByDefaultAndRespectStoreEntitlement() {
        val releaseDefault = com.example.domain.ProFeatures.resolve(
            entitledByStore = false,
            buildFlagEnabled = false,
            isDebugBuild = false,
            debugPreviewEnabled = true
        )
        assertTrue(!releaseDefault.anyEnabled)

        val releaseEntitled = com.example.domain.ProFeatures.resolve(
            entitledByStore = true,
            buildFlagEnabled = false,
            isDebugBuild = false,
            debugPreviewEnabled = false
        )
        assertTrue(releaseEntitled.isPro && releaseEntitled.unlimitedSpotVault && releaseEntitled.reportExport)

        val debugEnabled = com.example.domain.ProFeatures.resolve(
            entitledByStore = false,
            buildFlagEnabled = false,
            isDebugBuild = true,
            debugPreviewEnabled = true
        )
        assertTrue(debugEnabled.anyEnabled)
        assertTrue(debugEnabled.customSolarCalculator && debugEnabled.customReportHeader)

        val releaseWithFlag = com.example.domain.ProFeatures.resolve(
            entitledByStore = false,
            buildFlagEnabled = true,
            isDebugBuild = false,
            debugPreviewEnabled = false
        )
        assertTrue(releaseWithFlag.anyEnabled)
    }

    @Test
    fun annualSavingsPercentOnlyShowsMeaningfulDiscounts() {
        assertEquals(
            null,
            com.example.data.SubscriptionPricingMath.computeAnnualSavingsPercent(
                monthlyMicros = 0L,
                annualMicros = 19_990_000L
            )
        )
        assertEquals(
            null,
            com.example.data.SubscriptionPricingMath.computeAnnualSavingsPercent(
                monthlyMicros = 2_000_000L,
                annualMicros = 23_500_000L // ~2% discount -> omitted (<5%)
            )
        )
        assertEquals(
            30,
            com.example.data.SubscriptionPricingMath.computeAnnualSavingsPercent(
                monthlyMicros = 3_000_000L,
                annualMicros = 25_200_000L // 30% discount vs 36M
            )
        )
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
        assertEquals("Ganzjahres-Sonnenplatz", verdict.title)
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
        assertTrue(glare.advice.isNotBlank())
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
        assertTrue(southHemiSolar.tip.contains("Nordwinkel"))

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
}
