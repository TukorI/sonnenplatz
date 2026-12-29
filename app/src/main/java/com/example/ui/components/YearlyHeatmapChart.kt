package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AnnualSunSummary
import com.example.domain.LuxCategory
import com.example.domain.SolarEngine
import com.example.ui.localizedLuxDescription
import com.example.ui.localizedLuxLabel
import com.example.ui.localizedMonthShort
import com.example.ui.localizedSunWindowText
import com.example.ui.theme.BotanicalIdeal
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SolarAmberGlow
import com.example.ui.theme.SolarGlareAlert
import com.example.ui.theme.SolarGold
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun YearlyHeatmapChart(
    annualSummary: AnnualSunSummary,
    selectedMonthIndex: Int,
    onSelectMonth: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxHours = max(8f, annualSummary.months.maxOfOrNull { it.directHours } ?: 8f)
    val selectedMonth = annualSummary.months.getOrNull(selectedMonthIndex)
        ?: annualSummary.months.firstOrNull()
        ?: return

    Surface(
        modifier = modifier.fillMaxWidth(),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.heatmap_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.heatmap_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.heatmap_annual_badge, annualSummary.totalAnnualDirectHours),
                        style = MonoMetricSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                annualSummary.months.forEach { month ->
                    val isSelected = month.monthIndex == selectedMonthIndex
                    val barHeightRatio = (month.directHours / maxHours).coerceIn(0.04f, 1f)
                    val glareRatio = if (month.directHours > 0f) {
                        (month.glareHours / maxHours).coerceIn(0f, barHeightRatio)
                    } else 0f

                    val monthShort = localizedMonthShort(month.monthIndex)
                    val monthCd = stringResource(
                        R.string.cd_heatmap_month,
                        monthShort,
                        SolarEngine.formatHours(month.directHours),
                        SolarEngine.formatHours(month.glareHours)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .semantics(mergeDescendants = true) { contentDescription = monthCd }
                            .clickable { onSelectMonth(month.monthIndex) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .height(104.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 3.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            val trackColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                            }
                            Canvas(modifier = Modifier.fillMaxWidth().height(104.dp)) {
                                drawRoundRect(
                                    color = trackColor,
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                                val hTotal = size.height * barHeightRatio
                                val topTotal = size.height - hTotal
                                drawRoundRect(
                                    color = if (month.directHours < 0.25f) {
                                        trackColor
                                    } else if (isSelected) {
                                        SolarGold
                                    } else {
                                        SolarAmberGlow.copy(alpha = 0.85f)
                                    },
                                    topLeft = Offset(0f, topTotal),
                                    size = Size(size.width, hTotal),
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                                if (glareRatio > 0.02f) {
                                    val hGlare = size.height * glareRatio
                                    drawRoundRect(
                                        color = SolarGlareAlert.copy(alpha = 0.85f),
                                        topLeft = Offset(0f, size.height - hGlare),
                                        size = Size(size.width, hGlare),
                                        cornerRadius = CornerRadius(6.dp.toPx())
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = localizedMonthShort(month.monthIndex),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            softWrap = false,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Selected month inspection callout
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.heatmap_month_window, localizedMonthShort(selectedMonth.monthIndex)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = localizedSunWindowText(selectedMonth.sunWindowText),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = SolarEngine.formatHours(selectedMonth.directHours),
                            style = MonoMetricMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.heatmap_glare_value, SolarEngine.formatHours(selectedMonth.glareHours)),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedMonth.glareHours >= 1.5f) SolarGlareAlert else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LuxMeterCard(
    lux: Float?,
    hasSensor: Boolean,
    luxCategory: LuxCategory?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LightMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.lux_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (luxCategory != null) {
                                localizedLuxLabel(luxCategory)
                            } else if (hasSensor) {
                                stringResource(R.string.lux_waiting)
                            } else {
                                stringResource(R.string.lux_no_sensor)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Text(
                    text = if (lux != null && lux.isFinite() && lux >= 0f) {
                        stringResource(R.string.lux_value, lux.roundToInt())
                    } else {
                        stringResource(R.string.lux_placeholder)
                    },
                    style = MonoMetricMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Logarithmic bar (10 lx -> 50,000 lx)
            val progress = if (lux != null && lux > 1f) {
                ((ln(lux.toDouble()) - ln(10.0)) / (ln(50000.0) - ln(10.0)))
                    .toFloat()
                    .coerceIn(0.04f, 1f)
            } else {
                0.04f
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.tertiary,
                                    BotanicalIdeal,
                                    SolarGold,
                                    SolarGlareAlert
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (luxCategory != null) {
                    localizedLuxDescription(luxCategory)
                } else {
                    stringResource(R.string.lux_hint_default)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
