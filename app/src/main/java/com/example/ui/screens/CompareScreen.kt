package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ExportFormat
import com.example.data.InspectionExporter
import com.example.domain.PendingProAction
import com.example.domain.ProFeatures
import com.example.domain.ReportCustomization
import com.example.domain.SavedSpotRecord
import com.example.domain.SolarEngine
import com.example.domain.SpotSnapshot
import com.example.ui.SonnenPlatzUiState
import com.example.ui.localizedApartmentTitle
import com.example.ui.localizedSpotLabel
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun CompareScreen(
    state: SonnenPlatzUiState,
    onCaptureSpot: (Boolean) -> Unit,
    onClearSpot: (Boolean) -> Unit,
    onRequestSaveSpotToVault: () -> Unit,
    onSaveSpotToVault: (label: String, note: String, dry: Boolean, power: Boolean, quiet: Boolean) -> Unit,
    onDeleteSavedSpot: (String) -> Unit,
    onLoadSavedSpot: (SavedSpotRecord, Boolean) -> Unit,
    onRequestExportReport: (Boolean) -> Unit,
    onRequestCustomizeReport: () -> Unit,
    onUpdateReportCustomization: (ReportCustomization) -> Unit,
    onOpenSpotLimitPaywall: () -> Unit,
    onConsumeReadyProAction: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sun_hero)
    } else {
        null
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 720.dp

        Column(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Editorial Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp
            ) {
                Column {
                    AsyncImage(
                        model = R.drawable.img_sun_hero,
                        contentDescription = stringResource(R.string.cd_hero_illustration),
                        placeholder = previewPainter,
                        error = previewPainter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(MaterialTheme.shapes.large),
                        contentScale = ContentScale.Crop
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.compare_hero_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.compare_hero_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onOpenGuide,
                            modifier = Modifier.testTag("open_guide_from_compare_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.HelpOutline, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.compare_guide_button))
                        }
                    }
                }
            }

            val spotATitle = stringResource(R.string.compare_spot_a)
            val spotBTitle = stringResource(R.string.compare_spot_b)
            val isSouthern = state.customLatitude < 0.0

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SpotSlotCard(
                        slotTitle = spotATitle,
                        slotKey = "spot_a",
                        spot = state.spotA,
                        isSouthernHemisphere = isSouthern,
                        onCapture = { onCaptureSpot(true) },
                        onClear = { onClearSpot(true) },
                        modifier = Modifier.weight(1f)
                    )
                    SpotSlotCard(
                        slotTitle = spotBTitle,
                        slotKey = "spot_b",
                        spot = state.spotB,
                        isSouthernHemisphere = isSouthern,
                        onCapture = { onCaptureSpot(false) },
                        onClear = { onClearSpot(false) },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                SpotSlotCard(
                    slotTitle = spotATitle,
                    slotKey = "spot_a",
                    spot = state.spotA,
                    isSouthernHemisphere = isSouthern,
                    onCapture = { onCaptureSpot(true) },
                    onClear = { onClearSpot(true) }
                )
                SpotSlotCard(
                    slotTitle = spotBTitle,
                    slotKey = "spot_b",
                    spot = state.spotB,
                    isSouthernHemisphere = isSouthern,
                    onCapture = { onCaptureSpot(false) },
                    onClear = { onClearSpot(false) }
                )
            }

            if (state.spotA != null && state.spotB != null) {
                ComparisonVerdictCard(spotA = state.spotA, spotB = state.spotB)
            }

            SavedSpotsVaultCard(
                spots = state.savedSpots,
                isUnlimitedPro = state.proFeatures.unlimitedSpotVault,
                readyProAction = state.readyProAction,
                onRequestSaveSpot = onRequestSaveSpotToVault,
                onSaveCurrent = onSaveSpotToVault,
                onDelete = onDeleteSavedSpot,
                onLoad = onLoadSavedSpot,
                onOpenSpotLimitPaywall = onOpenSpotLimitPaywall,
                onConsumeReadyProAction = onConsumeReadyProAction
            )

            ExportReportCard(
                state = state,
                onRequestExportReport = onRequestExportReport,
                onRequestCustomizeReport = onRequestCustomizeReport,
                onUpdateReportCustomization = onUpdateReportCustomization,
                onConsumeReadyProAction = onConsumeReadyProAction
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SpotSlotCard(
    slotTitle: String,
    slotKey: String,
    spot: SpotSnapshot?,
    isSouthernHemisphere: Boolean,
    onCapture: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        if (spot == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.CompareArrows,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.compare_spot_empty_title, slotTitle),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.compare_spot_empty_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = onCapture,
                    modifier = Modifier.testTag("capture_in_compare_$slotKey")
                ) {
                    Icon(imageVector = Icons.Rounded.BookmarkAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.compare_spot_capture_button, slotTitle))
                }
            }
        } else {
            val localizedVerdict = localizedApartmentTitle(
                azimuthDeg = spot.azimuthDeg,
                horizonDeg = spot.horizonDeg,
                winterAvg = spot.winterSunHours,
                summerAvg = spot.summerSunHours,
                isSouthernHemisphere = isSouthernHemisphere
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = localizedSpotLabel(spot),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.compare_spot_subtitle, localizedVerdict, spot.horizonDeg.roundToInt()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("clear_${slotKey}_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_clear_spot, slotTitle)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricBox(
                        label = stringResource(R.string.compare_metric_annual),
                        value = "${spot.annualDirectHours} h",
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = stringResource(R.string.compare_metric_winter),
                        value = SolarEngine.formatHours(spot.winterSunHours),
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = stringResource(R.string.compare_metric_summer),
                        value = SolarEngine.formatHours(spot.summerSunHours),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (spot.measuredLux != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.compare_measured_lux, spot.measuredLux.roundToInt()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MonoMetricSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ComparisonVerdictCard(spotA: SpotSnapshot, spotB: SpotSnapshot) {
    val diffHours = spotA.annualDirectHours - spotB.annualDirectHours
    val sunWinner = when {
        diffHours > 40 -> stringResource(R.string.compare_verdict_a_wins, diffHours)
        diffHours < -40 -> stringResource(R.string.compare_verdict_b_wins, -diffHours)
        else -> stringResource(R.string.compare_verdict_tie)
    }

    val deskWinner = when {
        spotA.glareHoursToday + 0.5f < spotB.glareHoursToday -> stringResource(R.string.compare_desk_a_wins)
        spotB.glareHoursToday + 0.5f < spotA.glareHoursToday -> stringResource(R.string.compare_desk_b_wins)
        else -> stringResource(R.string.compare_desk_tie)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.compare_verdict_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$sunWinner $deskWinner",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    R.string.compare_diff,
                    if (diffHours >= 0) "+$diffHours" else "$diffHours"
                ),
                style = MonoMetricMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun ExportReportCard(
    state: SonnenPlatzUiState,
    onRequestExportReport: (Boolean) -> Unit,
    onRequestCustomizeReport: () -> Unit,
    onUpdateReportCustomization: (ReportCustomization) -> Unit,
    onConsumeReadyProAction: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }
    var exportErrorState by remember { mutableStateOf<Pair<Int, String?>?>(null) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    val hasExportPro = state.proFeatures.reportExport

    fun runExport(format: ExportFormat) {
        if (isExporting) return
        isExporting = true
        exportErrorState = null
        scope.launch {
            try {
                InspectionExporter.exportAndShare(context, state, format)
            } catch (e: Exception) {
                val errRes = if (format == ExportFormat.PDF) R.string.export_pdf_error else R.string.export_image_error
                exportErrorState = errRes to e.localizedMessage
            } finally {
                isExporting = false
            }
        }
    }

    LaunchedEffect(state.readyProAction, hasExportPro) {
        when (state.readyProAction) {
            PendingProAction.ExportPdf -> {
                onConsumeReadyProAction()
                if (hasExportPro) runExport(ExportFormat.PDF)
            }
            PendingProAction.ExportPng -> {
                onConsumeReadyProAction()
                if (hasExportPro) runExport(ExportFormat.PNG)
            }
            PendingProAction.OpenReportCustomizeDialog -> {
                onConsumeReadyProAction()
                if (state.proFeatures.customReportHeader) showCustomizeDialog = true
            }
            else -> Unit
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.export_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!hasExportPro) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.export_pro_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onRequestCustomizeReport,
                    modifier = Modifier.testTag("customize_report_button")
                ) {
                    Icon(
                        imageVector = if (state.proFeatures.customReportHeader) Icons.Rounded.EditNote else Icons.Rounded.Lock,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.export_customize_button))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (!hasExportPro) {
                    stringResource(R.string.export_pro_hint)
                } else if (state.spotA != null && state.spotB != null) {
                    stringResource(R.string.export_body_both)
                } else {
                    stringResource(R.string.export_body_single)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            exportErrorState?.let { (errRes, rawDetail) ->
                val detail = rawDetail ?: stringResource(R.string.export_unknown_error)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(errRes, detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onRequestExportReport(true) },
                    enabled = !isExporting,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_pdf_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(18.dp).width(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = if (hasExportPro) Icons.Rounded.PictureAsPdf else Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.cd_export_pdf)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.export_pdf_button))
                }

                FilledTonalButton(
                    onClick = { onRequestExportReport(false) },
                    enabled = !isExporting,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_image_button")
                ) {
                    Icon(
                        imageVector = if (hasExportPro) Icons.Rounded.Image else Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.cd_export_image)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.export_image_button))
                }
            }
        }
    }

    if (showCustomizeDialog) {
        ReportCustomizationDialog(
            current = state.reportCustomization,
            onSave = {
                onUpdateReportCustomization(it)
                showCustomizeDialog = false
            },
            onDismiss = { showCustomizeDialog = false }
        )
    }
}

@Composable
private fun SavedSpotsVaultCard(
    spots: List<SavedSpotRecord>,
    isUnlimitedPro: Boolean,
    readyProAction: PendingProAction?,
    onRequestSaveSpot: () -> Unit,
    onSaveCurrent: (label: String, note: String, dry: Boolean, power: Boolean, quiet: Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onLoad: (SavedSpotRecord, Boolean) -> Unit,
    onOpenSpotLimitPaywall: () -> Unit,
    onConsumeReadyProAction: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val freeLimitReached = !isUnlimitedPro && spots.size >= ProFeatures.FREE_SAVED_SPOTS_LIMIT

    LaunchedEffect(readyProAction) {
        if (readyProAction == PendingProAction.OpenSaveSpotDialog) {
            showAddDialog = true
            onConsumeReadyProAction()
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.vault_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (isUnlimitedPro) {
                            stringResource(R.string.vault_subtitle, spots.size)
                        } else {
                            stringResource(
                                R.string.vault_subtitle_free,
                                spots.size,
                                ProFeatures.FREE_SAVED_SPOTS_LIMIT
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onRequestSaveSpot,
                    modifier = Modifier.testTag("vault_add_spot_button")
                ) {
                    Icon(
                        imageVector = if (freeLimitReached) Icons.Rounded.Lock else Icons.Rounded.Add,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.vault_add_button))
                }
            }

            if (freeLimitReached) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClick = onOpenSpotLimitPaywall)
                        .testTag("vault_limit_banner")
                ) {
                    Text(
                        text = stringResource(R.string.vault_limit_banner, ProFeatures.FREE_SAVED_SPOTS_LIMIT),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            if (spots.isEmpty()) {
                Text(
                    text = stringResource(R.string.vault_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            spots.forEach { spot ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spot.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${spot.azimuthDeg.roundToInt()}° · ${spot.annualDirectHours} h/a",
                                    style = MonoMetricSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { onDelete(spot.id) },
                                modifier = Modifier.testTag("vault_delete_${spot.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_clear_spot, spot.label)
                                )
                            }
                        }
                        if (spot.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = spot.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val checks = listOfNotNull(
                            if (spot.checkDryAndMoldFree) stringResource(R.string.vault_check_dry) else null,
                            if (spot.checkPowerSocket) stringResource(R.string.vault_check_power) else null,
                            if (spot.checkQuietSurroundings) stringResource(R.string.vault_check_quiet) else null
                        )
                        if (checks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = checks.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onLoad(spot, true) }) {
                                Text(stringResource(R.string.vault_load_a))
                            }
                            OutlinedButton(onClick = { onLoad(spot, false) }) {
                                Text(stringResource(R.string.vault_load_b))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var label by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var checkDry by remember { mutableStateOf(false) }
        var checkPower by remember { mutableStateOf(false) }
        var checkQuiet by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.vault_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it.take(80) },
                        label = { Text(stringResource(R.string.vault_dialog_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vault_name_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(240) },
                        label = { Text(stringResource(R.string.vault_dialog_note)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.vault_checklist_title),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = checkDry, onCheckedChange = { checkDry = it })
                        Text(stringResource(R.string.vault_check_dry))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = checkPower, onCheckedChange = { checkPower = it })
                        Text(stringResource(R.string.vault_check_power))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = checkQuiet, onCheckedChange = { checkQuiet = it })
                        Text(stringResource(R.string.vault_check_quiet))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveCurrent(label, note, checkDry, checkPower, checkQuiet)
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("vault_save_button")
                ) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(stringResource(R.string.camera_perm_cancel))
                }
            }
        )
    }
}

@Composable
private fun ReportCustomizationDialog(
    current: ReportCustomization,
    onSave: (ReportCustomization) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(current.title) }
    var address by remember { mutableStateOf(current.address) }
    var notes by remember { mutableStateOf(current.notes) }
    var includeChecklist by remember { mutableStateOf(current.includeChecklist) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_customize_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text(stringResource(R.string.export_custom_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("report_title_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(120) },
                    label = { Text(stringResource(R.string.export_custom_address_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text(stringResource(R.string.export_custom_notes_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = includeChecklist,
                        onCheckedChange = { includeChecklist = it }
                    )
                    Text(stringResource(R.string.export_custom_include_checklist))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        ReportCustomization(
                            title = title,
                            address = address,
                            notes = notes,
                            includeChecklist = includeChecklist
                        )
                    )
                },
                modifier = Modifier.testTag("report_customize_save_button")
            ) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.camera_perm_cancel))
            }
        }
    )
}


