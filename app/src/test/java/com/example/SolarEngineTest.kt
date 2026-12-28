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
}
