package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ExportFormat
import com.example.data.InspectionExporter
import com.example.domain.SolarEngine
import com.example.domain.SpotSnapshot
import com.example.ui.SonnenPlatzUiState
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun CompareScreen(
    state: SonnenPlatzUiState,
    onCaptureSpot: (Boolean) -> Unit,
    onClearSpot: (Boolean) -> Unit,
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
                                text = "Zimmer- & Fenster-Vergleich",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Miss zwei Fenster oder Wohnungen direkt nacheinander und vergleiche Sonne, Winterlicht & Blendung.",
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
                            Text("Anleitung")
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SpotSlotCard(
                        slotTitle = "Spot A",
                        spot = state.spotA,
                        onCapture = { onCaptureSpot(true) },
                        onClear = { onClearSpot(true) },
                        modifier = Modifier.weight(1f)
                    )
                    SpotSlotCard(
                        slotTitle = "Spot B",
                        spot = state.spotB,
                        onCapture = { onCaptureSpot(false) },
                        onClear = { onClearSpot(false) },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                SpotSlotCard(
                    slotTitle = "Spot A",
                    spot = state.spotA,
                    onCapture = { onCaptureSpot(true) },
                    onClear = { onClearSpot(true) }
                )
                SpotSlotCard(
                    slotTitle = "Spot B",
                    spot = state.spotB,
                    onCapture = { onCaptureSpot(false) },
                    onClear = { onClearSpot(false) }
                )
            }

            if (state.spotA != null && state.spotB != null) {
                ComparisonVerdictCard(spotA = state.spotA, spotB = state.spotB)
            }

            ExportReportCard(state = state)

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SpotSlotCard(
    slotTitle: String,
    spot: SpotSnapshot?,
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
                    text = "$slotTitle noch frei",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Stelle im Tab „Peiler“ das erste Fenster ein oder übernimm die aktuelle Messung direkt hier.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = onCapture,
                    modifier = Modifier.testTag("capture_in_compare_${slotTitle.lowercase().replace(" ", "_")}")
                ) {
                    Icon(imageVector = Icons.Rounded.BookmarkAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Aktuelle Peilung als $slotTitle sichern")
                }
            }
        } else {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spot.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${spot.verdictTitle} · Horizont ${spot.horizonDeg.roundToInt()}°",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("clear_${slotTitle.lowercase().replace(" ", "_")}_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "$slotTitle löschen"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricBox(
                        label = "Jahressonne",
                        value = "${spot.annualDirectHours} h",
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "Winter-Ø",
                        value = SolarEngine.formatHours(spot.winterSunHours),
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "Sommer-Ø",
                        value = SolarEngine.formatHours(spot.summerSunHours),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (spot.measuredLux != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Gemessene Helligkeit vor Ort: ${spot.measuredLux.roundToInt()} lx",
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
        diffHours > 40 -> "Spot A erhält rund ${diffHours} h/Jahr mehr direkte Sonne — deutlich heller für sonnenhungrige Pflanzen & Winterlaune."
        diffHours < -40 -> "Spot B erhält rund ${-diffHours} h/Jahr mehr direkte Sonne — deutlich heller für sonnenhungrige Pflanzen & Winterlaune."
        else -> "Beide Plätze bieten übers Jahr fast identische Direkt-Sonnenstunden."
    }

    val deskWinner = when {
        spotA.glareHoursToday + 0.5f < spotB.glareHoursToday -> "Für einen Schreibtisch ist Spot A ruhiger und blendärmer."
        spotB.glareHoursToday + 0.5f < spotA.glareHoursToday -> "Für einen Schreibtisch ist Spot B ruhiger und blendärmer."
        else -> "Beim Monitor-Blendrisiko liegen beide Standorte ähnlich."
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Direkt-Vergleich Fazit",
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
                text = "Differenz: ${if (diffHours >= 0) "+$diffHours" else "$diffHours"} h/Jahr (A vs. B)",
                style = MonoMetricMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun ExportReportCard(state: SonnenPlatzUiState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Besichtigungs-Export",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (state.spotA != null && state.spotB != null) {
                    "Teile deinen Spot-A/B-Vergleich inklusive 12-Monats-Grafik als PDF oder Bild."
                } else {
                    "Exportiere die aktuelle Fenster-Auswertung (oder erst Spot A & B sichern) samt 12-Monats-Grafik."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (exportError != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = exportError!!,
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
                    onClick = {
                        if (!isExporting) {
                            isExporting = true
                            exportError = null
                            scope.launch {
                                try {
                                    InspectionExporter.exportAndShare(context, state, ExportFormat.PDF)
                                } catch (e: Exception) {
                                    exportError = "PDF-Export fehlgeschlagen: ${e.localizedMessage ?: "Unbekannter Fehler"}"
                                } finally {
                                    isExporting = false
                                }
                            }
                        }
                    },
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
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = stringResource(R.string.cd_export_pdf)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Als PDF teilen")
                }

                FilledTonalButton(
                    onClick = {
                        if (!isExporting) {
                            isExporting = true
                            exportError = null
                            scope.launch {
                                try {
                                    InspectionExporter.exportAndShare(context, state, ExportFormat.PNG)
                                } catch (e: Exception) {
                                    exportError = "Bild-Export fehlgeschlagen: ${e.localizedMessage ?: "Unbekannter Fehler"}"
                                } finally {
                                    isExporting = false
                                }
                            }
                        }
                    },
                    enabled = !isExporting,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = stringResource(R.string.cd_export_image)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Als Bild teilen")
                }
            }
        }
    }
}

