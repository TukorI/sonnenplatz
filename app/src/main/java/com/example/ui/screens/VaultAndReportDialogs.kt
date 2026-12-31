package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PreferencesRepository
import com.example.domain.ReportCustomization
import com.example.domain.SavedSpotRecord
import com.example.ui.theme.MonoMetricSmall
import kotlin.math.roundToInt

@Composable
internal fun SavedSpotsVaultCard(
    spots: List<SavedSpotRecord>,
    onSaveCurrent: (label: String, note: String, apartmentGroup: String, dry: Boolean, power: Boolean, quiet: Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onLoad: (SavedSpotRecord, Boolean) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedGroupFilter by remember { mutableStateOf<String?>(null) }
    val unassignedLabel = stringResource(R.string.vault_group_unassigned)

    val distinctGroups = remember(spots) {
        spots.map { it.apartmentGroup.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
    val hasUnassigned = remember(spots) { spots.any { it.apartmentGroup.isBlank() } }

    LaunchedEffect(distinctGroups, hasUnassigned) {
        val invalidGroup = selectedGroupFilter != null &&
            selectedGroupFilter != "" &&
            selectedGroupFilter !in distinctGroups
        val invalidUnassigned = selectedGroupFilter == "" && !hasUnassigned
        if (invalidGroup || invalidUnassigned) {
            selectedGroupFilter = null
        }
    }

    val filteredSpots = remember(spots, selectedGroupFilter) {
        when (selectedGroupFilter) {
            null -> spots
            "" -> spots.filter { it.apartmentGroup.isBlank() }
            else -> spots.filter { it.apartmentGroup.trim() == selectedGroupFilter }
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
                        text = stringResource(R.string.vault_subtitle, spots.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val atSpotLimit = spots.size >= PreferencesRepository.MAX_SAVED_SPOTS
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    enabled = !atSpotLimit,
                    modifier = Modifier.testTag("vault_add_spot_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.vault_add_button))
                }
            }

            if (distinctGroups.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedGroupFilter == null,
                        onClick = { selectedGroupFilter = null },
                        label = { Text(stringResource(R.string.vault_group_all)) },
                        modifier = Modifier.testTag("vault_filter_all")
                    )
                    distinctGroups.forEach { grp ->
                        FilterChip(
                            selected = selectedGroupFilter == grp,
                            onClick = { selectedGroupFilter = if (selectedGroupFilter == grp) null else grp },
                            label = { Text(grp) },
                            modifier = Modifier.testTag("vault_filter_group_$grp")
                        )
                    }
                    if (spots.any { it.apartmentGroup.isBlank() }) {
                        FilterChip(
                            selected = selectedGroupFilter == "",
                            onClick = { selectedGroupFilter = if (selectedGroupFilter == "") null else "" },
                            label = { Text(unassignedLabel) },
                            modifier = Modifier.testTag("vault_filter_unassigned")
                        )
                    }
                }
            }

            if (filteredSpots.isEmpty()) {
                Text(
                    text = stringResource(R.string.vault_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            filteredSpots.forEach { spot ->
                key(spot.id) {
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
                                    if (spot.apartmentGroup.isNotBlank()) {
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = spot.apartmentGroup,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                    Text(spot.label, style = MaterialTheme.typography.titleSmall)
                                    val displayAz = ((spot.azimuthDeg.roundToInt() % 360) + 360) % 360
                                    val overhangSuffix = if (spot.overhangDeg < 89.5) " · ≤ ${spot.overhangDeg.roundToInt()}°" else ""
                                    Text(
                                        text = "${displayAz}°$overhangSuffix · ${spot.annualDirectHours} h/a",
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
    }

    if (showAddDialog) {
        var label by remember { mutableStateOf("") }
        var apartmentGroup by remember { mutableStateOf(distinctGroups.firstOrNull().orEmpty()) }
        var note by remember { mutableStateOf("") }
        var checkDry by remember { mutableStateOf(false) }
        var checkPower by remember { mutableStateOf(false) }
        var checkQuiet by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.vault_dialog_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it.take(80) },
                        label = { Text(stringResource(R.string.vault_dialog_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vault_name_input")
                    )
                    OutlinedTextField(
                        value = apartmentGroup,
                        onValueChange = { apartmentGroup = it.take(60) },
                        label = { Text(stringResource(R.string.vault_dialog_apartment)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vault_apartment_input")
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = checkDry,
                                role = Role.Checkbox,
                                onValueChange = { checkDry = it }
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(checked = checkDry, onCheckedChange = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.vault_check_dry))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = checkPower,
                                role = Role.Checkbox,
                                onValueChange = { checkPower = it }
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(checked = checkPower, onCheckedChange = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.vault_check_power))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = checkQuiet,
                                role = Role.Checkbox,
                                onValueChange = { checkQuiet = it }
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(checked = checkQuiet, onCheckedChange = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.vault_check_quiet))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveCurrent(label, note, apartmentGroup, checkDry, checkPower, checkQuiet)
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
internal fun ReportCustomizationDialog(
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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = includeChecklist,
                            role = Role.Checkbox,
                            onValueChange = { includeChecklist = it }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = includeChecklist,
                        onCheckedChange = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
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
