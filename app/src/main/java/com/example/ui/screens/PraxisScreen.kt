package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.PlantEvaluation
import com.example.domain.PlantFitLevel
import com.example.domain.PraxisMode
import com.example.domain.SolarEngine
import com.example.ui.SonnenPlatzUiState
import com.example.ui.components.YearlyHeatmapChart
import com.example.ui.theme.BotanicalIdeal
import com.example.ui.theme.BotanicalWarn
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SolarGlareAlert
import kotlin.math.roundToInt

@Composable
fun PraxisScreen(
    state: SonnenPlatzUiState,
    onSelectMode: (PraxisMode) -> Unit,
    onSelectMonth: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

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
            // Mode Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PraxisMode.entries.forEach { mode ->
                    val icon = when (mode) {
                        PraxisMode.DESK_GLARE -> Icons.Rounded.Computer
                        PraxisMode.PLANTS -> Icons.Rounded.LocalFlorist
                        PraxisMode.BALCONY_SOLAR -> Icons.Rounded.SolarPower
                        PraxisMode.APARTMENT_CHECK -> Icons.Rounded.Apartment
                    }
                    FilterChip(
                        selected = state.praxisMode == mode,
                        onClick = { onSelectMode(mode) },
                        leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
                        label = { Text(mode.shortTitle) },
                        modifier = Modifier.testTag("praxis_mode_${mode.name.lowercase()}")
                    )
                }
            }

            // Context Header Pill
            Text(
                text = "Auswertung für ${state.windowAzimuthDeg.roundToInt()}° ${SolarEngine.cardinalDirectionFull(state.windowAzimuthDeg)} · Horizont ${state.horizonDeg.roundToInt()}° (${state.selectedCity.name})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        when (state.praxisMode) {
                            PraxisMode.DESK_GLARE -> DeskGlareSection(state)
                            PraxisMode.PLANTS -> PlantsSection(state.plantEvaluations)
                            PraxisMode.BALCONY_SOLAR -> BalconySolarSection(state)
                            PraxisMode.APARTMENT_CHECK -> ApartmentCheckSection(state)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        YearlyHeatmapChart(
                            annualSummary = state.annualSummary,
                            selectedMonthIndex = state.selectedMonthIndex,
                            onSelectMonth = onSelectMonth
                        )
                    }
                }
            } else {
                // Active Praxis Deep Dive
                when (state.praxisMode) {
                    PraxisMode.DESK_GLARE -> DeskGlareSection(state)
                    PraxisMode.PLANTS -> PlantsSection(state.plantEvaluations)
                    PraxisMode.BALCONY_SOLAR -> BalconySolarSection(state)
                    PraxisMode.APARTMENT_CHECK -> ApartmentCheckSection(state)
                }

                // Interactive 12-Month Sun Profile
                YearlyHeatmapChart(
                    annualSummary = state.annualSummary,
                    selectedMonthIndex = state.selectedMonthIndex,
                    onSelectMonth = onSelectMonth
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DeskGlareSection(state: SonnenPlatzUiState) {
    val desk = state.deskAssessment
    val badgeColor = when (desk.riskTier) {
        3 -> SolarGlareAlert
        2 -> BotanicalWarn
        1 -> MaterialTheme.colorScheme.primary
        else -> BotanicalIdeal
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
                        text = "Schreibtisch & Monitor",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = desk.worstMonthsText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = badgeColor.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (desk.riskTier >= 2) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = badgeColor
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = desk.riskLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = desk.advice,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TipsAndUpdates,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = desk.monitorOrientationTip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun PlantsSection(evaluations: List<PlantEvaluation>) {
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
            Text(
                text = "Pflanzen- & Abstands-Match",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Berechnet aus Sommer-/Winter-Sonnenstunden und Verschattungswinkel.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            evaluations.forEach { item ->
                val badgeColor = when (item.fit) {
                    PlantFitLevel.IDEAL -> BotanicalIdeal
                    PlantFitLevel.GOOD -> MaterialTheme.colorScheme.secondary
                    PlantFitLevel.MARGINAL -> BotanicalWarn
                    PlantFitLevel.UNSUITABLE -> SolarGlareAlert
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
                                Text(
                                    text = item.plant.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.plant.botanical,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = badgeColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = item.fit.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.placementAdvice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = item.plant.indoorHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalconySolarSection(state: SonnenPlatzUiState) {
    val solar = state.solarHarvest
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
                Column {
                    Text(
                        text = "Balkonkraftwerk (800 Wp)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = solar.ratingLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "~${solar.estimatedKwhYear} kWh",
                        style = MonoMetricLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "pro Jahr (${solar.yieldPercent}% von Süd-Optimum)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { (solar.yieldPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = solar.tip,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ApartmentCheckSection(state: SonnenPlatzUiState) {
    val verdict = state.apartmentVerdict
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
                        text = "Wohnungs-Lichturteil",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = verdict.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${verdict.scoreOutOf100}/100",
                        style = MonoMetricMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = verdict.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SeasonStatMini(
                    label = "Winter-Ø / Tag",
                    value = SolarEngine.formatHours(state.annualSummary.winterAvgHoursPerDay),
                    modifier = Modifier.weight(1f)
                )
                SeasonStatMini(
                    label = "Sommer-Ø / Tag",
                    value = SolarEngine.formatHours(state.annualSummary.summerAvgHoursPerDay),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = verdict.winterNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SeasonStatMini(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
