package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.InspectionExporter
import com.example.data.PreferencesRepository
import com.example.domain.PlantProfile
import com.example.domain.ProFeatures
import com.example.domain.ReportCustomization
import com.example.domain.SavedSpotRecord
import com.example.domain.SkylinePoint
import com.example.domain.SpotSnapshot
import com.example.ui.SonnenPlatzUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SonnenPlatzRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainNavigationAndCaptureJourneyWorks() {
        composeRule.waitForIdle()
        // Dismiss first-launch onboarding if shown
        if (composeRule.onAllNodesWithTag("onboarding_skip_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("onboarding_skip_button").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag("tab_scanner").assertIsDisplayed()
        composeRule.onNodeWithTag("open_camera_ar_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_button").assertIsDisplayed()

        // Capture Spot A on scanner screen
        composeRule.onNodeWithTag("capture_spot_a_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Navigate to Praxis tab and switch modes
        composeRule.onNodeWithTag("tab_praxis").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("praxis_mode_plants").performClick()
        composeRule.waitForIdle()

        // Navigate to Compare tab and verify export buttons
        composeRule.onNodeWithTag("tab_compare").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_pdf_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("export_image_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun exporterGeneratesValidPngAndPrunesOldFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        exportDir.listFiles()?.forEach { it.delete() }

        // Create stale file older than 2 hours
        val staleFile = File(exportDir, "old_report.pdf").apply { writeText("old") }
        staleFile.setLastModified(System.currentTimeMillis() - 2 * 60 * 60 * 1000L)

        InspectionExporter.pruneOldExports(exportDir)
        assertTrue("Stale export file should be pruned", !staleFile.exists())

        val state = SonnenPlatzUiState()
        val pngFile = File(exportDir, "test_report.png")
        InspectionExporter.renderPngReport(context, pngFile, state)
        assertTrue("PNG should exist and be non-empty", pngFile.exists() && pngFile.length() > 1000)
        val pngMagic = pngFile.inputStream().use { it.readNBytes(4) }
        assertArrayEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47), pngMagic)
    }

    @Test
    @Config(sdk = [36], qualifiers = "en")
    fun englishLocalizationResolvesExpectedStrings() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Scanner", context.getString(R.string.tab_scanner))
        assertEquals("Analysis", context.getString(R.string.tab_praxis))
        assertEquals("Compare", context.getString(R.string.tab_compare))
        assertEquals("Share as PDF", context.getString(R.string.export_pdf_button))
        assertEquals("Live Camera Sun Arcs", context.getString(R.string.camera_header_title))
        assertEquals("Settings", context.getString(R.string.settings_title))
    }

    @Test
    fun preferencesRepositoryClampsOutOfRangeValues() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        repo.saveWindowGeometry(azimuthDeg = 725.0, horizonDeg = 99.0, overhangDeg = 15.0)
        val prefs = repo.preferences.first()
        assertEquals(5.0, prefs.windowAzimuthDeg, 0.01)
        assertEquals(65.0, prefs.horizonObstructionDeg, 0.01)
        assertEquals(40.0, prefs.overhangElevationDeg, 0.01)

        repo.saveWindowGeometry(
            azimuthDeg = Double.NaN,
            horizonDeg = Double.POSITIVE_INFINITY,
            overhangDeg = 120.0
        )
        val sanitized = repo.preferences.first()
        assertEquals(180.0, sanitized.windowAzimuthDeg, 0.01)
        assertEquals(14.0, sanitized.horizonObstructionDeg, 0.01)
        assertEquals(90.0, sanitized.overhangElevationDeg, 0.01)
    }

    @Test
    fun jsonRoundtripsPersistSkylineSpotsAndCustomPlants() {
        val skylineJson = PreferencesRepository.encodeSkyline(
            listOf(SkylinePoint(370.0, 80.0), SkylinePoint(Double.NaN, 12.0))
        )
        val skyline = PreferencesRepository.decodeSkyline(skylineJson)
        assertEquals(1, skyline.size)
        assertEquals(10.0, skyline.first().azimuthDeg, 0.01)
        assertEquals(65.0, skyline.first().elevationDeg, 0.01)

        val spotsJson = PreferencesRepository.encodeSavedSpots(
            listOf(
                SavedSpotRecord(
                    id = "s1",
                    label = "Wohnzimmer 3. OG",
                    apartmentGroup = "Hauptstraße 14",
                    note = "Südbalkon",
                    azimuthDeg = 185.0,
                    horizonDeg = 12.0,
                    overhangDeg = 64.0,
                    measuredLux = 4200f,
                    checkDryAndMoldFree = true,
                    checkPowerSocket = true
                )
            )
        )
        val spots = PreferencesRepository.decodeSavedSpots(spotsJson)
        assertEquals(1, spots.size)
        assertEquals("Wohnzimmer 3. OG", spots.first().label)
        assertEquals("Hauptstraße 14", spots.first().apartmentGroup)
        assertEquals(64.0, spots.first().overhangDeg, 0.01)
        assertTrue(spots.first().checkDryAndMoldFree && spots.first().checkPowerSocket)

        val plantsJson = PreferencesRepository.encodeCustomPlants(
            listOf(
                PlantProfile(
                    id = "p1",
                    name = "Pilea",
                    botanical = "Pilea peperomioides",
                    minSunHours = 1f,
                    maxSunHours = 4f,
                    prefersDirectSun = false,
                    indoorHint = "Heller Platz",
                    isPetSafe = true,
                    lowMaintenance = true,
                    isCustom = true
                )
            )
        )
        val plants = PreferencesRepository.decodeCustomPlants(plantsJson)
        assertEquals(1, plants.size)
        assertEquals("Pilea", plants.first().name)
        assertTrue(plants.first().isPetSafe && plants.first().isCustom)
    }

    @Test
    fun exporterHandlesSpotABComparisonAndCustomReportHeaderWithoutError() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val spotA = SpotSnapshot(
            slotName = "A",
            label = "Spot A",
            azimuthDeg = 180.0,
            horizonDeg = 10.0,
            overhangDeg = 65.0,
            measuredLux = 4500f,
            todaySunHours = 6.5f,
            winterSunHours = 2.8f,
            summerSunHours = 7.5f,
            annualDirectHours = 1950,
            glareHoursToday = 1.2f,
            verdictTitle = "Ganzjahres-Sonnenplatz"
        )
        val spotB = SpotSnapshot(
            slotName = "B",
            label = "Spot B",
            azimuthDeg = 270.0,
            horizonDeg = 42.0,
            measuredLux = 320f,
            todaySunHours = 0.5f,
            winterSunHours = 0.2f,
            summerSunHours = 2.6f,
            annualDirectHours = 540,
            glareHoursToday = 0.0f,
            verdictTitle = "Innenhof- / Schattenlage"
        )
        val saved = listOf(
            SavedSpotRecord(
                id = "s1",
                label = "Wohnzimmer",
                apartmentGroup = "Musterstraße 12",
                azimuthDeg = 180.0,
                horizonDeg = 10.0,
                overhangDeg = 65.0,
                checkDryAndMoldFree = true
            ),
            SavedSpotRecord(
                id = "s2",
                label = "Arbeitszimmer",
                apartmentGroup = "Musterstraße 12",
                azimuthDeg = 270.0,
                horizonDeg = 35.0
            )
        )
        val state = SonnenPlatzUiState(
            spotA = spotA,
            spotB = spotB,
            savedSpots = saved,
            proFeatures = ProFeatures.AllEnabled,
            reportCustomization = ReportCustomization(
                title = "Musterstraße 12 · Besichtigung",
                address = "3. OG links, Berlin",
                notes = "Sehr ruhiger Innenhof, Südseite frei",
                includeChecklist = true
            )
        )
        val pngFile = File(exportDir, "test_ab_report.png")
        InspectionExporter.renderPngReport(context, pngFile, state)
        assertTrue("A/B PNG should exist and be non-empty", pngFile.exists() && pngFile.length() > 1000)

        // Build a 20-spot multi-apartment vault to verify multi-page pagination and zero orphan group headers
        val manySpots = (1..20).map { idx ->
            SavedSpotRecord(
                id = "s$idx",
                label = "Zimmer $idx",
                apartmentGroup = when {
                    idx <= 7 -> "Musterstraße 12"
                    idx <= 14 -> "Lindenallee 5"
                    else -> ""
                },
                note = if (idx % 2 == 0) "Ruhiger Blick ins Grüne" else "",
                azimuthDeg = (150 + idx * 5).toDouble(),
                horizonDeg = 12.0,
                overhangDeg = if (idx == 1) 65.0 else 90.0,
                checkDryAndMoldFree = idx % 2 == 0
            )
        }
        val groupedState = state.copy(savedSpots = manySpots)
        val pages = InspectionExporter.buildSavedRoomsPages(context, 842f, groupedState)
        assertTrue("20 spots should paginate into >= 2 summary pages", pages.size >= 2)
        pages.forEach { pageRows ->
            assertTrue(
                "No page may end with an orphan group header",
                pageRows.last() !is InspectionExporter.SavedRoomRow.GroupHeader
            )
        }
        val renderedEntries = pages.flatten().count { it is InspectionExporter.SavedRoomRow.SpotEntry }
        assertEquals("All 20 saved spots must be included without truncation", 20, renderedEntries)

        val roomsPngFile = File(exportDir, "test_rooms_page2.png")
        val totalRoomPages = InspectionExporter.renderRoomsSummaryPagePng(context, roomsPngFile, groupedState, roomsPageIndex = 0)
        assertEquals(pages.size, totalRoomPages)
        assertTrue("Rooms summary PNG should exist and be non-empty", roomsPngFile.exists() && roomsPngFile.length() > 1000)
        val pngMagic = roomsPngFile.inputStream().use { it.readNBytes(4) }
        assertArrayEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47), pngMagic)
    }

    @Test
    fun paywallGatingAndUnlockFlowWorksForCurrentDistribution() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithTag("onboarding_skip_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("onboarding_skip_button").performClick()
            composeRule.waitForIdle()
        }

        // Navigate to Compare tab and tap gated PDF export as a Free user
        composeRule.onNodeWithTag("tab_compare").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_pdf_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pro_paywall_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("paywall_privacy_link").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("paywall_terms_link").performScrollTo().assertIsDisplayed()

        if (BuildConfig.FOSS_BUILD) {
            composeRule.onNodeWithTag("paywall_foss_unlock_card").assertIsDisplayed()
            composeRule.onNodeWithTag("paywall_foss_support_button").assertIsDisplayed()
            assertEquals(0, composeRule.onAllNodesWithTag("paywall_plan_annual").fetchSemanticsNodes().size)
            assertEquals(0, composeRule.onAllNodesWithTag("paywall_restore_button").fetchSemanticsNodes().size)
        } else {
            composeRule.onNodeWithTag("paywall_plan_annual").assertIsDisplayed()
            composeRule.onNodeWithTag("paywall_plan_monthly").assertIsDisplayed()
            composeRule.onNodeWithTag("paywall_restore_button").performScrollTo().assertIsDisplayed()
            assertEquals(0, composeRule.onAllNodesWithTag("paywall_foss_support_button").fetchSemanticsNodes().size)
        }

        // Purchase / one-time unlock activates Pro and dismisses Paywall
        composeRule.onNodeWithTag("paywall_purchase_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pro_paywall_sheet").fetchSemanticsNodes().isEmpty()
        }

        // Verify Pro status is active in Settings
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        if (BuildConfig.FOSS_BUILD) {
            composeRule.onNodeWithTag("settings_foss_relock_button").assertIsDisplayed()
        } else {
            composeRule.onNodeWithTag("settings_manage_subscription_button").assertIsDisplayed()
        }
    }

    @Test
    fun fossProUnlockPersistsInPreferencesAndResetsCleanly() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        repo.saveFossProUnlocked(true)
        assertTrue(repo.preferences.first().fossProUnlocked)

        repo.resetAllData()
        assertTrue(!repo.preferences.first().fossProUnlocked)
    }

    @Test
    fun preferencesCodecsSanitizeCorruptAndDuplicateEntries() {
        val skylineJson = """[{"az":359.8,"el":20.0},{"az":0.1,"el":25.0},{"az":180.0,"el":15.0}]"""
        val decodedSky = PreferencesRepository.decodeSkyline(skylineJson)
        assertEquals(2, decodedSky.size)

        val encodedPlants = PreferencesRepository.encodeCustomPlants(
            listOf(
                com.example.domain.PlantProfile(
                    id = "p1",
                    name = "Farn",
                    botanical = "",
                    minSunHours = Float.NaN,
                    maxSunHours = 0f,
                    prefersDirectSun = false,
                    indoorHint = "",
                    isCustom = true
                ),
                com.example.domain.PlantProfile(
                    id = "p1",
                    name = "Dup",
                    botanical = "",
                    minSunHours = 5f,
                    maxSunHours = 2f,
                    prefersDirectSun = true,
                    indoorHint = "",
                    isCustom = true
                )
            )
        )
        val decodedPlants = PreferencesRepository.decodeCustomPlants(encodedPlants)
        assertEquals(1, decodedPlants.size)
        assertTrue(decodedPlants.first().minSunHours.isFinite())
        assertTrue(decodedPlants.first().maxSunHours >= decodedPlants.first().minSunHours + 0.5f)

        val dupPlantsJson = """[{"id":"same","name":"A","min":6,"max":2},{"id":"same","name":"B","min":1,"max":4}]"""
        val decodedDupPlants = PreferencesRepository.decodeCustomPlants(dupPlantsJson)
        assertEquals(2, decodedDupPlants.size)
        assertEquals(2, decodedDupPlants.map { it.id }.toSet().size)
        assertTrue(decodedDupPlants[0].maxSunHours >= decodedDupPlants[0].minSunHours + 0.5f)

        val encodedSpots = PreferencesRepository.encodeSavedSpots(
            listOf(
                SavedSpotRecord(
                    id = "sp1",
                    label = "Test",
                    azimuthDeg = Double.NaN,
                    horizonDeg = 10.0,
                    todaySunHours = Float.NaN,
                    winterSunHours = -2f,
                    summerSunHours = Float.POSITIVE_INFINITY,
                    annualDirectHours = -50,
                    glareHoursToday = -1f
                ),
                SavedSpotRecord(id = "sp1", label = "Duplicate", azimuthDeg = 180.0, horizonDeg = 10.0)
            )
        )
        val decodedSpots = PreferencesRepository.decodeSavedSpots(encodedSpots)
        assertEquals(1, decodedSpots.size)
        assertEquals(0, decodedSpots.first().annualDirectHours)
        assertTrue(decodedSpots.first().todaySunHours >= 0f && decodedSpots.first().todaySunHours.isFinite())
        assertTrue(decodedSpots.first().winterSunHours >= 0f && decodedSpots.first().winterSunHours.isFinite())
        assertTrue(decodedSpots.first().summerSunHours >= 0f && decodedSpots.first().summerSunHours.isFinite())
        assertTrue(decodedSpots.first().glareHoursToday >= 0f && decodedSpots.first().glareHoursToday.isFinite())
    }
}
