package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.SeasonPreset
import com.example.domain.SolarEngine
import com.example.ui.SonnenPlatzUiState
import com.example.ui.cardinalShortRes
import com.example.ui.components.LuxMeterCard
import com.example.ui.components.SolarDomeCanvas
import com.example.ui.localizedCardinalFull
import com.example.ui.localizedCardinalShort
import com.example.ui.localizedSeasonLabel
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SolarGlareAlert
import kotlin.math.roundToInt

private val CardinalPresets = listOf(
    0.0 to "N",
    45.0 to "NO",
    90.0 to "O",
    135.0 to "SO",
    180.0 to "S",
    225.0 to "SW",
    270.0 to "W",
    315.0 to "NW"
)

@Composable
fun ScannerScreen(
    state: SonnenPlatzUiState,
    onToggleLiveSensor: () -> Unit,
    onLockLiveReading: () -> Unit,
    onAzimuthChange: (Double) -> Unit,
    onHorizonChange: (Double) -> Unit,
    onOverhangChange: (Double) -> Unit,
    onSelectSeason: (SeasonPreset) -> Unit,
    onScrubMinute: (Int) -> Unit,
    onCaptureSpot: (Boolean) -> Unit,
    onOpenCameraAr: () -> Unit,
    onAddSkylinePoint: (Double, Double) -> Unit,
    onUpdateSkylinePoint: (Double, Double) -> Unit,
    onRemoveSkylinePoint: (Double) -> Unit,
    onClearSkyline: () -> Unit,
    onDismissIntro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var showSkylineDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 760.dp

        Column(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedVisibility(visible = !state.hideIntroBanner) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.scanner_intro_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.scanner_intro_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                            )
                        }
                        IconButton(
                            onClick = onDismissIntro,
                            modifier = Modifier.testTag("dismiss_intro_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_dismiss_intro),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.liveSensor.compassUnstable) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.scanner_compass_warn_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = stringResource(R.string.scanner_compass_warn_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // Hero Telemetry Summary Strip
            TelemetrySummaryCard(
                state = state,
                onToggleLiveSensor = onToggleLiveSensor,
                onLockLiveReading = onLockLiveReading,
                onOpenCameraAr = onOpenCameraAr
            )

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DomeAndSeasonBlock(
                            state = state,
                            onSelectSeason = onSelectSeason,
                            onScrubMinute = onScrubMinute
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CalibrationControlsCard(
                            azimuthDeg = state.windowAzimuthDeg,
                            horizonDeg = state.horizonDeg,
                            overhangDeg = state.overhangDeg,
                            skylineCount = state.skylineProfile.size,
                            onAzimuthChange = onAzimuthChange,
                            onHorizonChange = onHorizonChange,
                            onOverhangChange = onOverhangChange,
                            onOpenSkylineEditor = { showSkylineDialog = true },
                            onClearSkyline = onClearSkyline
                        )
                        LuxMeterCard(
                            lux = state.effectiveLux,
                            hasSensor = state.liveSensor.hasLightSensor,
                            luxCategory = state.luxCategory
                        )
                        SpotQuickCaptureBar(
                            hasSpotA = state.spotA != null,
                            hasSpotB = state.spotB != null,
                            onCaptureSpot = onCaptureSpot
                        )
                    }
                }
            } else {
                DomeAndSeasonBlock(
                    state = state,
                    onSelectSeason = onSelectSeason,
                    onScrubMinute = onScrubMinute
                )
                CalibrationControlsCard(
                    azimuthDeg = state.windowAzimuthDeg,
                    horizonDeg = state.horizonDeg,
                    overhangDeg = state.overhangDeg,
                    skylineCount = state.skylineProfile.size,
                    onAzimuthChange = onAzimuthChange,
                    onHorizonChange = onHorizonChange,
                    onOverhangChange = onOverhangChange,
                    onOpenSkylineEditor = { showSkylineDialog = true },
                    onClearSkyline = onClearSkyline
                )
                LuxMeterCard(
                    lux = state.effectiveLux,
                    hasSensor = state.liveSensor.hasLightSensor,
                    luxCategory = state.luxCategory
                )
                SpotQuickCaptureBar(
                    hasSpotA = state.spotA != null,
                    hasSpotB = state.spotB != null,
                    onCaptureSpot = onCaptureSpot
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showSkylineDialog) {
        ScannerSkylineDialog(
            points = state.skylineProfile,
            currentAzimuthDeg = state.windowAzimuthDeg,
            currentHorizonDeg = state.horizonDeg,
            onAddPoint = onAddSkylinePoint,
            onUpdatePointElevation = onUpdateSkylinePoint,
            onRemovePoint = onRemoveSkylinePoint,
            onClearAll = onClearSkyline,
            onDismiss = { showSkylineDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TelemetrySummaryCard(
    state: SonnenPlatzUiState,
    onToggleLiveSensor: () -> Unit,
    onLockLiveReading: () -> Unit,
    onOpenCameraAr: () -> Unit
) {
    val dirShort = localizedCardinalShort(state.windowAzimuthDeg)
    val displayAzimuth = ((state.windowAzimuthDeg.roundToInt() % 360) + 360) % 360
    val sunWindow = if (state.dayAnalysis.sunIntervals.isNotEmpty()) {
        SolarEngine.formatIntervals(state.dayAnalysis.sunIntervals)
    } else {
        stringResource(R.string.scanner_no_direct_light)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.scanner_window_orientation),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${displayAzimuth}°",
                            style = MonoMetricLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.scanner_horizon_short, dirShort, state.horizonDeg.roundToInt()),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.scanner_sun_season, localizedSeasonLabel(state.selectedSeason)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = SolarEngine.formatHours(state.dayAnalysis.directSunHours),
                        style = MonoMetricLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.scanner_window_prefix, sunWindow),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (state.dayAnalysis.glareHours > 0.25f) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = SolarGlareAlert.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = stringResource(R.string.scanner_glare_badge, SolarEngine.formatHours(state.dayAnalysis.glareHours)),
                            style = MonoMetricSmall,
                            color = SolarGlareAlert,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (state.dayAnalysis.sunriseMinute != null && state.dayAnalysis.sunsetMinute != null) {
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.scanner_sun_times_peak,
                            SolarEngine.formatMinute(state.dayAnalysis.sunriseMinute),
                            SolarEngine.formatMinute(state.dayAnalysis.sunsetMinute),
                            state.dayAnalysis.peakElevationDeg.roundToInt()
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.liveSensor.hasOrientationSensor && kotlin.math.abs(state.liveSensor.magneticDeclinationDeg) >= 0.5) {
                        val sign = if (state.liveSensor.magneticDeclinationDeg >= 0.0) "+" else ""
                        Text(
                            text = stringResource(
                                R.string.scanner_true_north_declination,
                                "$sign${"%.1f".format(java.util.Locale.US, state.liveSensor.magneticDeclinationDeg)}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.isLiveSensorFollowing) {
                    Button(
                        onClick = onLockLiveReading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lock_sensor_button"),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Lock, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.scanner_lock_aim))
                    }
                    OutlinedButton(
                        onClick = onToggleLiveSensor,
                        modifier = Modifier.testTag("cancel_live_sensor_button"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(stringResource(R.string.scanner_manual))
                    }
                } else {
                    FilledTonalButton(
                        onClick = onToggleLiveSensor,
                        enabled = state.liveSensor.hasOrientationSensor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lock_sensor_button"),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (state.liveSensor.hasOrientationSensor) {
                                Icons.Rounded.Sensors
                            } else {
                                Icons.Rounded.Explore
                            },
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (state.liveSensor.hasOrientationSensor) {
                                stringResource(R.string.scanner_live_sensor)
                            } else {
                                stringResource(R.string.scanner_manual)
                            }
                        )
                    }
                    Button(
                        onClick = onOpenCameraAr,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_camera_ar_button"),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.scanner_camera_ar))
                    }
                }
            }
        }
    }
}

@Composable
private fun DomeAndSeasonBlock(
    state: SonnenPlatzUiState,
    onSelectSeason: (SeasonPreset) -> Unit,
    onScrubMinute: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Season selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SeasonPreset.entries.forEach { preset ->
                FilterChip(
                    selected = state.selectedSeason == preset,
                    onClick = { onSelectSeason(preset) },
                    label = { Text(localizedSeasonLabel(preset)) },
                    modifier = Modifier.testTag("season_chip_${preset.name.lowercase()}")
                )
            }
        }

        SolarDomeCanvas(
            windowAzimuthDeg = state.windowAzimuthDeg,
            horizonDeg = state.horizonDeg,
            overhangDeg = state.overhangDeg,
            dayAnalysis = state.dayAnalysis,
            currentSunPosition = state.currentSunPosition,
            scrubbedMinute = state.scrubbedMinuteOfDay,
            skylineProfile = state.skylineProfile,
            isSouthernHemisphere = state.customLatitude < 0.0
        )

        // Time-of-day scrubber
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.scanner_time_sim),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = stringResource(
                            R.string.scanner_time_elev,
                            SolarEngine.formatMinute(state.scrubbedMinuteOfDay),
                            state.currentSunPosition.elevationDeg.roundToInt()
                        ),
                        style = MonoMetricSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = state.scrubbedMinuteOfDay.toFloat().coerceIn(240f, 1320f),
                    onValueChange = { onScrubMinute(it.roundToInt()) },
                    valueRange = 240f..1320f,
                    modifier = Modifier.testTag("time_scrubber_slider")
                )
            }
        }
    }
}

@Composable
private fun CalibrationControlsCard(
    azimuthDeg: Double,
    horizonDeg: Double,
    overhangDeg: Double,
    skylineCount: Int,
    onAzimuthChange: (Double) -> Unit,
    onHorizonChange: (Double) -> Unit,
    onOverhangChange: (Double) -> Unit,
    onOpenSkylineEditor: () -> Unit,
    onClearSkyline: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.scanner_calibration_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Quick Cardinal chips
            val activeCardinalKey = SolarEngine.cardinalDirectionLabel(azimuthDeg)
            val displayAzimuth = ((azimuthDeg.roundToInt() % 360) + 360) % 360
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CardinalPresets.forEach { (deg, internalKey) ->
                    val isNear = activeCardinalKey == internalKey
                    FilterChip(
                        selected = isNear,
                        onClick = { onAzimuthChange(deg) },
                        label = {
                            Text(
                                text = stringResource(cardinalShortRes(internalKey)),
                                fontWeight = if (isNear) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("cardinal_chip_$internalKey")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.scanner_compass_angle),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${displayAzimuth}° (${localizedCardinalFull(azimuthDeg)})",
                    style = MonoMetricSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = azimuthDeg.toFloat().coerceIn(0f, 359f),
                onValueChange = { onAzimuthChange(it.toDouble()) },
                valueRange = 0f..359f,
                modifier = Modifier.testTag("azimuth_slider")
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.scanner_horizon_label),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${horizonDeg.roundToInt()}°",
                    style = MonoMetricMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            Slider(
                value = horizonDeg.toFloat().coerceIn(0f, 65f),
                onValueChange = { onHorizonChange(it.toDouble()) },
                valueRange = 0f..65f,
                modifier = Modifier.testTag("horizon_slider")
            )
            Text(
                text = stringResource(R.string.scanner_horizon_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.scanner_overhang_label),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (overhangDeg >= 89.5) {
                        stringResource(R.string.scanner_overhang_open)
                    } else {
                        stringResource(R.string.scanner_overhang_value, overhangDeg.roundToInt())
                    },
                    style = MonoMetricSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Slider(
                value = overhangDeg.toFloat().coerceIn(40f, 90f),
                onValueChange = { onOverhangChange(it.toDouble()) },
                valueRange = 40f..90f,
                modifier = Modifier.testTag("overhang_slider")
            )
            Text(
                text = stringResource(R.string.scanner_overhang_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (skylineCount > 0) 0.65f else 0.35f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (skylineCount > 0) {
                            stringResource(R.string.scanner_skyline_active, skylineCount)
                        } else {
                            stringResource(R.string.scanner_skyline_empty_hint)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.TextButton(
                            onClick = onOpenSkylineEditor,
                            modifier = Modifier.testTag("edit_skyline_button")
                        ) {
                            Text(stringResource(R.string.scanner_skyline_edit, skylineCount))
                        }
                        if (skylineCount > 0) {
                            androidx.compose.material3.TextButton(
                                onClick = onClearSkyline,
                                modifier = Modifier.testTag("clear_skyline_button")
                            ) {
                                Text(stringResource(R.string.scanner_skyline_clear))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotQuickCaptureBar(
    hasSpotA: Boolean,
    hasSpotB: Boolean,
    onCaptureSpot: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.scanner_quick_capture_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = { onCaptureSpot(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("capture_spot_a_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = stringResource(R.string.cd_capture_spot_a)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (hasSpotA) stringResource(R.string.scanner_spot_a_update)
                        else stringResource(R.string.scanner_spot_a_save)
                    )
                }
                FilledTonalButton(
                    onClick = { onCaptureSpot(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("capture_spot_b_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = stringResource(R.string.cd_capture_spot_b)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (hasSpotB) stringResource(R.string.scanner_spot_b_update)
                        else stringResource(R.string.scanner_spot_b_save)
                    )
                }
            }
        }
    }
}
