package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.InspectionExporter
import com.example.data.PreferencesRepository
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
        composeRule.onNodeWithTag("tab_scanner").assertIsDisplayed()
        composeRule.onNodeWithTag("open_camera_ar_button").assertIsDisplayed()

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
        InspectionExporter.renderPngReport(pngFile, state)
        assertTrue("PNG should exist and be non-empty", pngFile.exists() && pngFile.length() > 1000)
        val pngMagic = pngFile.inputStream().use { it.readNBytes(4) }
        assertArrayEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47), pngMagic)
    }

    @Test
    fun preferencesRepositoryClampsOutOfRangeValues() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        repo.saveWindowGeometry(azimuthDeg = 725.0, horizonDeg = 99.0)
        val prefs = repo.preferences.first()
        assertEquals(5.0, prefs.windowAzimuthDeg, 0.01)
        assertEquals(65.0, prefs.horizonObstructionDeg, 0.01)
    }
}
