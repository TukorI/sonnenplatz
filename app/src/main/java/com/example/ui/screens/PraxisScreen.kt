package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PreferencesRepository
import com.example.domain.PlantEvaluation
import com.example.domain.PlantFitLevel
import com.example.domain.PlantProfile
import com.example.domain.PraxisMode
import com.example.domain.SolarEngine
import com.example.domain.SolarSystemConfig
import com.example.ui.SonnenPlatzUiState
import com.example.ui.components.YearlyHeatmapChart
import com.example.ui.localizedApartmentSummary
import com.example.ui.localizedApartmentTitle
import com.example.ui.localizedApartmentWinterNote
import com.example.ui.localizedCardinalFull
import com.example.ui.localizedDeskAdvice
import com.example.ui.localizedDeskRiskLabel
import com.example.ui.localizedDeskTip
import com.example.ui.localizedMonthShort
import com.example.ui.localizedPlantBotanical
import com.example.ui.localizedPlantFit
import com.example.ui.localizedPlantHint
import com.example.ui.localizedPlantName
import com.example.ui.localizedPlantPlacement
import com.example.ui.localizedPraxisModeShort
import com.example.ui.localizedSolarRating
import com.example.ui.localizedSolarTip
import com.example.ui.localizedWorstGlareMonths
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
    onUpdateSolarConfig: (SolarSystemConfig) -> Unit,
    onAddCustomPlant: (PlantProfile) -> Unit,
    onDeleteCustomPlant: (String) -> Unit,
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
                        label = { Text(localizedPraxisModeShort(mode)) },
                        modifier = Modifier.testTag("praxis_mode_${mode.name.lowercase()}")
                    )
                }
            }

            // Context Header Pill
            val displayAzimuth = ((state.windowAzimuthDeg.roundToInt() % 360) + 360) % 360
            Text(
                text = stringResource(
                    R.string.praxis_context_header,
                    displayAzimuth,
                    localizedCardinalFull(state.windowAzimuthDeg),
                    state.horizonDeg.roundToInt(),
                    state.selectedCity.name
                ),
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
                            PraxisMode.PLANTS -> PlantsSection(
                                state = state,
                                onAddCustomPlant = onAddCustomPlant,
                                onDeleteCustomPlant = onDeleteCustomPlant
                            )
                            PraxisMode.BALCONY_SOLAR -> BalconySolarSection(
                                state = state,
                                onUpdateSolarConfig = onUpdateSolarConfig
                            )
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
                    PraxisMode.PLANTS -> PlantsSection(
                        state = state,
                        onAddCustomPlant = onAddCustomPlant,
                        onDeleteCustomPlant = onDeleteCustomPlant
                    )
                    PraxisMode.BALCONY_SOLAR -> BalconySolarSection(
                        state = state,
                        onUpdateSolarConfig = onUpdateSolarConfig
                    )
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
                        text = stringResource(R.string.desk_card_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = localizedWorstGlareMonths(state.annualSummary),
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
                            text = localizedDeskRiskLabel(desk.riskTier),
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = localizedDeskAdvice(desk.riskTier),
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
                        text = localizedDeskTip(desk.tipKey),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun PlantsSection(
    state: SonnenPlatzUiState,
    onAddCustomPlant: (PlantProfile) -> Unit,
    onDeleteCustomPlant: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterPetSafe by remember { mutableStateOf(false) }
    var filterLowCare by remember { mutableStateOf(false) }
    var showAddPlantDialog by remember { mutableStateOf(false) }

    val q = searchQuery.trim()
    val evaluations: List<PlantEvaluation> = remember(
        state.plantEvaluations,
        q,
        filterPetSafe,
        filterLowCare,
        state.appLanguage
    ) {
        state.plantEvaluations.filter { item ->
            val matchesPet = !filterPetSafe || item.plant.isPetSafe
            val matchesCare = !filterLowCare || item.plant.lowMaintenance
            val displayName = if (item.plant.isCustom) item.plant.name else context.localizedPlantName(item.plant.name)
            val displayBotanical = if (item.plant.isCustom) item.plant.botanical else context.localizedPlantBotanical(item.plant.botanical)
            val matchesQuery = q.isEmpty() ||
                item.plant.name.contains(q, ignoreCase = true) ||
                displayName.contains(q, ignoreCase = true) ||
                item.plant.botanical.contains(q, ignoreCase = true) ||
                displayBotanical.contains(q, ignoreCase = true)
            matchesPet && matchesCare && matchesQuery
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
                        text = stringResource(R.string.plants_card_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.plants_card_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val atCustomPlantLimit = state.customPlants.size >= PreferencesRepository.MAX_CUSTOM_PLANTS
                FilledTonalButton(
                    onClick = { showAddPlantDialog = true },
                    enabled = !atCustomPlantLimit,
                    modifier = Modifier.testTag("add_custom_plant_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.plants_add_custom))
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.plants_search_hint)) },
                leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plants_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !filterPetSafe && !filterLowCare,
                    onClick = {
                        filterPetSafe = false
                        filterLowCare = false
                    },
                    label = { Text(stringResource(R.string.plants_filter_all)) },
                    modifier = Modifier.testTag("plants_filter_all")
                )
                FilterChip(
                    selected = filterPetSafe,
                    onClick = { filterPetSafe = !filterPetSafe },
                    label = { Text(stringResource(R.string.plants_filter_pet_safe)) },
                    modifier = Modifier.testTag("plants_filter_pet_safe")
                )
                FilterChip(
                    selected = filterLowCare,
                    onClick = { filterLowCare = !filterLowCare },
                    label = { Text(stringResource(R.string.plants_filter_easy)) },
                    modifier = Modifier.testTag("plants_filter_easy")
                )
            }

            if (evaluations.isEmpty()) {
                Text(
                    text = stringResource(R.string.plants_empty_filter),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            evaluations.forEach { item ->
                key(item.plant.id) {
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
                                    text = if (item.plant.isCustom) item.plant.name else localizedPlantName(item.plant.name),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (item.plant.isCustom) item.plant.botanical else localizedPlantBotanical(item.plant.botanical),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = badgeColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = localizedPlantFit(item.fit),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                if (item.plant.isCustom) {
                                    IconButton(
                                        onClick = { onDeleteCustomPlant(item.plant.id) },
                                        modifier = Modifier.testTag("delete_custom_plant_${item.plant.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_delete_plant, item.plant.name)
                                        )
                                    }
                                }
                            }
                        }
                        if (item.plant.isPetSafe || item.plant.lowMaintenance || item.plant.isCustom) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (item.plant.isPetSafe) {
                                    Text(
                                        text = stringResource(R.string.plants_badge_pet_safe),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BotanicalIdeal
                                    )
                                }
                                if (item.plant.lowMaintenance) {
                                    Text(
                                        text = stringResource(R.string.plants_badge_easy),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (item.plant.isCustom) {
                                    Text(
                                        text = stringResource(R.string.plants_badge_custom),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = localizedPlantPlacement(item),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (item.plant.isCustom) item.plant.indoorHint else localizedPlantHint(item.plant.name, item.plant.indoorHint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                }
            }
        }
    }

    if (showAddPlantDialog) {
        AddCustomPlantDialog(
            onSave = { plant ->
                onAddCustomPlant(plant)
                showAddPlantDialog = false
            },
            onDismiss = { showAddPlantDialog = false }
        )
    }
}

@Composable
private fun AddCustomPlantDialog(
    onSave: (PlantProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var minHours by remember { mutableFloatStateOf(1f) }
    var maxHours by remember { mutableFloatStateOf(5f) }
    var prefersDirect by remember { mutableStateOf(false) }
    var petSafe by remember { mutableStateOf(false) }
    var easyCare by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.plants_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text(stringResource(R.string.plants_dialog_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_plant_name_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(160) },
                    label = { Text(stringResource(R.string.plants_dialog_note)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.plants_dialog_hours, minHours.roundToInt(), maxHours.roundToInt()),
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = minHours,
                    onValueChange = {
                        minHours = it
                        if (maxHours < it + 1f) maxHours = (it + 1f).coerceAtMost(12f)
                    },
                    valueRange = 0f..8f
                )
                Slider(
                    value = maxHours,
                    onValueChange = { maxHours = it.coerceAtLeast(minHours + 1f) },
                    valueRange = 1f..12f
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = prefersDirect,
                            role = Role.Checkbox,
                            onValueChange = { prefersDirect = it }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(checked = prefersDirect, onCheckedChange = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.plants_dialog_direct))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = petSafe,
                            role = Role.Checkbox,
                            onValueChange = { petSafe = it }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(checked = petSafe, onCheckedChange = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.plants_filter_pet_safe))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = easyCare,
                            role = Role.Checkbox,
                            onValueChange = { easyCare = it }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(checked = easyCare, onCheckedChange = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.plants_filter_easy))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            PlantProfile(
                                name = name,
                                botanical = "",
                                minSunHours = minHours,
                                maxSunHours = maxHours,
                                prefersDirectSun = prefersDirect,
                                indoorHint = note,
                                isPetSafe = petSafe,
                                lowMaintenance = easyCare,
                                isCustom = true
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("custom_plant_save_button")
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

@Composable
private fun BalconySolarSection(
    state: SonnenPlatzUiState,
    onUpdateSolarConfig: (SolarSystemConfig) -> Unit
) {
    val solar = state.solarHarvest
    val cfg = state.solarConfig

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
                        text = stringResource(R.string.solar_card_title_custom, solar.wattPeak),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = localizedSolarRating(solar.ratingKey),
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
                        text = stringResource(
                            if (state.customLatitude < 0.0) R.string.solar_yield_subtitle_north
                            else R.string.solar_yield_subtitle,
                            solar.yieldPercent
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.solar_savings_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.solar_savings_value, solar.estimatedSavingsEuroPerYear),
                        style = MonoMetricMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        softWrap = false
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
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = stringResource(
                            R.string.solar_direct_share_badge,
                            solar.directSharePercent,
                            (100 - solar.directSharePercent).coerceIn(0, 100)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = stringResource(R.string.solar_optimal_tilt_note, solar.optimalTiltDeg),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (solar.monthlyKwh.size == 12) {
                Spacer(modifier = Modifier.height(12.dp))
                MonthlyPvSparkline(
                    monthlyKwh = solar.monthlyKwh,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = localizedSolarTip(
                    tipKey = solar.tipKey,
                    windowAzimuthDeg = state.windowAzimuthDeg,
                    horizonDeg = state.horizonDeg,
                    isSouthernHemisphere = state.customLatitude < 0.0
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (solar.usesIrradianceModel) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.solar_model_clear_sky_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.solar_wp_label),
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(400, 800, 1200, 2000).forEach { wp ->
                    FilterChip(
                        selected = cfg.wattPeak == wp,
                        onClick = { onUpdateSolarConfig(cfg.copy(wattPeak = wp)) },
                        label = { Text("$wp Wp") },
                        modifier = Modifier.testTag("solar_wp_$wp")
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.solar_tilt_label), style = MaterialTheme.typography.bodySmall)
                Text("${cfg.tiltDeg}°", style = MonoMetricSmall, color = MaterialTheme.colorScheme.primary)
            }
            Slider(
                value = cfg.tiltDeg.toFloat().coerceIn(0f, 90f),
                onValueChange = { onUpdateSolarConfig(cfg.copy(tiltDeg = it.roundToInt())) },
                valueRange = 0f..90f,
                modifier = Modifier.testTag("solar_tilt_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.solar_price_label), style = MaterialTheme.typography.bodySmall)
                Text(
                    stringResource(R.string.solar_price_value, cfg.priceEuroPerKwh),
                    style = MonoMetricSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = cfg.priceEuroPerKwh.toFloat().coerceIn(0.15f, 0.65f),
                onValueChange = { onUpdateSolarConfig(cfg.copy(priceEuroPerKwh = it.toDouble())) },
                valueRange = 0.15f..0.65f,
                modifier = Modifier.testTag("solar_price_slider")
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
                        text = stringResource(R.string.apt_card_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = localizedApartmentTitle(verdict.verdictKey),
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
                text = localizedApartmentSummary(verdict.verdictKey, state.horizonDeg),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SeasonStatMini(
                    label = stringResource(R.string.apt_winter_avg),
                    value = SolarEngine.formatHours(state.annualSummary.winterAvgHoursPerDay),
                    modifier = Modifier.weight(1f)
                )
                SeasonStatMini(
                    label = stringResource(R.string.apt_summer_avg),
                    value = SolarEngine.formatHours(state.annualSummary.summerAvgHoursPerDay),
                    modifier = Modifier.weight(1f)
                )
            }

            if (state.todayAnalysis.peakWindowWm2 > 0 || state.todayAnalysis.dailyWindowKwhM2 > 0f) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        R.string.apt_irradiance_summary,
                        state.todayAnalysis.peakWindowWm2,
                        state.todayAnalysis.dailyWindowKwhM2
                    ),
                    style = MonoMetricSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = localizedApartmentWinterNote(verdict.winterKey, state.annualSummary.winterAvgHoursPerDay),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonthlyPvSparkline(
    monthlyKwh: List<Float>,
    modifier: Modifier = Modifier
) {
    val maxVal = (monthlyKwh.maxOrNull() ?: 1f).coerceAtLeast(1f)
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.solar_monthly_kwh_title),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            val slotW = size.width / 12f
            val barW = slotW * 0.62f
            monthlyKwh.forEachIndexed { idx, value ->
                val x = idx * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                val frac = (value / maxVal).coerceIn(0f, 1f)
                val h = size.height * frac
                if (h > 1f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            monthlyKwh.indices.forEach { idx ->
                Text(
                    text = localizedMonthShort(idx).take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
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
