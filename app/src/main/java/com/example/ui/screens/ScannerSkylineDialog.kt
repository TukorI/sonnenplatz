package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.SkylinePoint
import com.example.ui.localizedCardinalFull
import com.example.ui.theme.MonoMetricSmall
import kotlin.math.roundToInt

@Composable
internal fun ScannerSkylineDialog(
    points: List<SkylinePoint>,
    currentAzimuthDeg: Double,
    currentHorizonDeg: Double,
    onAddPoint: (azimuthDeg: Double, elevationDeg: Double) -> Unit,
    onUpdatePointElevation: (azimuthDeg: Double, newElevationDeg: Double) -> Unit,
    onRemovePoint: (azimuthDeg: Double) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.skyline_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (points.isEmpty()) {
                    Text(
                        text = stringResource(R.string.skyline_dialog_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    points.sortedBy { it.azimuthDeg }.forEach { pt ->
                        key(pt.azimuthDeg) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.skyline_dialog_point_label,
                                                pt.azimuthDeg.roundToInt(),
                                                localizedCardinalFull(pt.azimuthDeg),
                                                pt.elevationDeg.roundToInt()
                                            ),
                                            style = MonoMetricSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onRemovePoint(pt.azimuthDeg) },
                                            modifier = Modifier.testTag("skyline_delete_${pt.azimuthDeg.roundToInt()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(
                                                    R.string.cd_skyline_delete_point,
                                                    pt.azimuthDeg.roundToInt()
                                                )
                                            )
                                        }
                                    }
                                    Slider(
                                        value = pt.elevationDeg.toFloat(),
                                        onValueChange = { onUpdatePointElevation(pt.azimuthDeg, it.toDouble()) },
                                        valueRange = 0f..65f,
                                        modifier = Modifier.testTag("skyline_slider_${pt.azimuthDeg.roundToInt()}")
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                FilledTonalButton(
                    onClick = { onAddPoint(currentAzimuthDeg, currentHorizonDeg) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("skyline_add_current_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            R.string.skyline_dialog_add_current,
                            currentAzimuthDeg.roundToInt(),
                            currentHorizonDeg.roundToInt()
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("skyline_dialog_close_button")
            ) {
                Text(stringResource(R.string.common_close))
            }
        },
        dismissButton = {
            if (points.isNotEmpty()) {
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.testTag("skyline_dialog_clear_all_button")
                ) {
                    Text(
                        text = stringResource(R.string.scanner_skyline_clear),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    )
}
