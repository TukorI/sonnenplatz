package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DaySunAnalysis
import com.example.domain.SkylinePoint
import com.example.domain.SolarEngine
import com.example.domain.SolarPosition
import com.example.ui.localizedCardinalFull
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SolarAmberGlow
import com.example.ui.theme.SolarGlareAlert
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SolarHorizonWall
import com.example.ui.theme.SolarSkyBottom
import com.example.ui.theme.SolarSkyTop
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive 2-in-1 Architectural Sun Dome + Window Azimuth Sight Canvas.
 * Left/Main polar sky dome shows:
 * - Cardinal directions rotated so the selected window points UP ("Fensterblick")
 * - Window acceptance cone (+-75 deg)
 * - Neighboring building obstruction ring (inner radius corresponds to horizon obstruction deg)
 * - Today's sun path colored by direct sun vs. glare vs. obstructed/behind window
 * - Glowing current sun orb at the scrubbed minute of day
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SolarDomeCanvas(
    windowAzimuthDeg: Double,
    horizonDeg: Double,
    overhangDeg: Double = 90.0,
    dayAnalysis: DaySunAnalysis,
    currentSunPosition: SolarPosition,
    scrubbedMinute: Int,
    skylineProfile: List<SkylinePoint> = emptyList(),
    isSouthernHemisphere: Boolean = false,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val cardBg = MaterialTheme.colorScheme.surfaceContainerLow
    val cardinalN = stringResource(R.string.cardinal_n_short)
    val cardinalE = stringResource(R.string.cardinal_e_short)
    val cardinalS = stringResource(R.string.cardinal_s_short)
    val cardinalW = stringResource(R.string.cardinal_w_short)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = cardBg,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.dome_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = onSurface
                    )
                    Text(
                        text = stringResource(R.string.dome_subtitle, localizedCardinalFull(windowAzimuthDeg)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = SolarEngine.formatMinute(scrubbedMinute),
                        style = MonoMetricSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = min(size.width, size.height) * 0.43f
                    if (radius <= 1f) return@Canvas
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // 1. Night/Day sky dome gradient circle
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(SolarSkyBottom, SolarSkyTop),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    // 2. Window Acceptance Cone (+-75 deg centered at top = -90 deg on Canvas)
                    // Canvas 0 deg is 3 o'clock; -90 deg is 12 o'clock (top)
                    drawArc(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SolarGold.copy(alpha = 0.28f),
                                SolarGold.copy(alpha = 0.08f)
                            ),
                            center = center,
                            radius = radius
                        ),
                        startAngle = -90f - 75f,
                        sweepAngle = 150f,
                        useCenter = true,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f)
                    )

                    // 3. Elevation rings (30 deg, 60 deg)
                    listOf(30f, 60f).forEach { elev ->
                        val rRing = radius * ((90f - elev) / 90f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.14f),
                            radius = rRing,
                            center = center,
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                            )
                        )
                    }

                    // 4. Opposite building / roof obstruction shading band near horizon (outer rim)
                    if (horizonDeg > 1.0) {
                        val clearRadius = radius * ((90f - horizonDeg.toFloat()) / 90f)
                        val bandThickness = radius - clearRadius
                        drawCircle(
                            color = SolarHorizonWall.copy(alpha = 0.62f),
                            radius = clearRadius + bandThickness / 2f,
                            center = center,
                            style = Stroke(width = bandThickness)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f),
                            radius = clearRadius,
                            center = center,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }

                    // 4a. Custom measured skyline contour (matches effectiveHorizonAt math)
                    if (skylineProfile.isNotEmpty()) {
                        val sortedSky = skylineProfile.sortedBy { it.azimuthDeg }
                        val skyPath = Path()
                        var started = false
                        sortedSky.forEach { pt ->
                            val projected = projectPolar(center, radius, pt.azimuthDeg, pt.elevationDeg, windowAzimuthDeg)
                            if (!started) {
                                skyPath.moveTo(projected.x, projected.y)
                                started = true
                            } else {
                                skyPath.lineTo(projected.x, projected.y)
                            }
                        }
                        if (sortedSky.size >= 3) {
                            skyPath.close()
                        }
                        if (sortedSky.size >= 2) {
                            drawPath(
                                path = skyPath,
                                color = Color(0xFF7BE0AD),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        sortedSky.forEach { pt ->
                            val projected = projectPolar(center, radius, pt.azimuthDeg, pt.elevationDeg, windowAzimuthDeg)
                            drawCircle(
                                color = Color(0xFF7BE0AD),
                                radius = 3.5.dp.toPx(),
                                center = projected
                            )
                        }
                    }

                    // 4b. Upper balcony / loggia overhang shading near zenith (inner center circle)
                    if (overhangDeg < 89.5) {
                        val overhangRadius = radius * ((90f - overhangDeg.toFloat().coerceIn(40f, 90f)) / 90f)
                        drawCircle(
                            color = SolarHorizonWall.copy(alpha = 0.56f),
                            radius = overhangRadius,
                            center = center
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.5f),
                            radius = overhangRadius,
                            center = center,
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                            )
                        )
                    }

                    // 5. Outer rim border
                    drawCircle(
                        color = outlineColor.copy(alpha = 0.6f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // 6. Cardinal Labels rotated relative to windowAzimuthDeg
                    val cardinals = listOf(
                        0.0 to cardinalN,
                        90.0 to cardinalE,
                        180.0 to cardinalS,
                        270.0 to cardinalW
                    )
                    val sunSideAz = if (isSouthernHemisphere) 0.0 else 180.0
                    cardinals.forEach { (az, label) ->
                        val relRad = Math.toRadians(az - windowAzimuthDeg - 90.0)
                        val labelDist = radius + 16.dp.toPx()
                        val lx = center.x + (cos(relRad) * labelDist).toFloat()
                        val ly = center.y + (sin(relRad) * labelDist).toFloat()
                        val isSunSide = az == sunSideAz
                        drawCenteredText(
                            textMeasurer = textMeasurer,
                            text = label,
                            center = Offset(lx, ly),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = if (isSunSide) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSunSide) primaryColor else onSurface.copy(alpha = 0.78f)
                            )
                        )
                    }

                    // 7. Window view axis arrow at top
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = center,
                        end = Offset(center.x, center.y - radius),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )

                    // 8. Solar Path curve segments for the day
                    val aboveSlots = dayAnalysis.slots.filter { it.isAboveHorizon }
                    for (i in 0 until aboveSlots.size - 1) {
                        val s1 = aboveSlots[i]
                        val s2 = aboveSlots[i + 1]
                        if (abs(s2.minuteOfDay - s1.minuteOfDay) > 30) continue
                        val p1 = projectPolar(center, radius, s1.azimuthDeg, s1.elevationDeg, windowAzimuthDeg)
                        val p2 = projectPolar(center, radius, s2.azimuthDeg, s2.elevationDeg, windowAzimuthDeg)
                        val segColor = when {
                            s1.causesGlare || s2.causesGlare -> SolarGlareAlert
                            s1.hitsWindow || s2.hitsWindow -> SolarAmberGlow
                            else -> Color.White.copy(alpha = 0.35f)
                        }
                        val segWidth = if (s1.hitsWindow || s2.hitsWindow) 4.dp.toPx() else 2.dp.toPx()
                        drawLine(
                            color = segColor,
                            start = p1,
                            end = p2,
                            strokeWidth = segWidth,
                            cap = StrokeCap.Round
                        )
                    }

                    // 9. Glowing Current Sun Position Orb (at scrubbedMinute)
                    if (currentSunPosition.elevationDeg > 0.0) {
                        val sunPt = projectPolar(
                            center = center,
                            maxRadius = radius,
                            azimuthDeg = currentSunPosition.azimuthDeg,
                            elevationDeg = currentSunPosition.elevationDeg,
                            referenceAzimuthDeg = windowAzimuthDeg
                        )
                        val azDiff = abs(SolarEngine.angleDifferenceDeg(currentSunPosition.azimuthDeg, windowAzimuthDeg))
                        val effectiveHor = SolarEngine.effectiveHorizonAt(
                            currentSunPosition.azimuthDeg,
                            horizonDeg,
                            skylineProfile
                        )
                        val clearsOverhang = overhangDeg >= 89.5 || currentSunPosition.elevationDeg <= overhangDeg
                        val isHitting = currentSunPosition.elevationDeg > kotlin.math.max(0.5, effectiveHor) &&
                            clearsOverhang &&
                            azDiff <= 75.0
                        val orbColor = if (isHitting) SolarAmberGlow else Color(0xFFB4C5D9)

                        drawCircle(
                            color = orbColor.copy(alpha = 0.32f),
                            radius = 15.dp.toPx(),
                            center = sunPt
                        )
                        drawCircle(
                            color = orbColor,
                            radius = 7.dp.toPx(),
                            center = sunPt
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 3.dp.toPx(),
                            center = sunPt
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Legend row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendDot(color = SolarAmberGlow, label = stringResource(R.string.dome_legend_direct))
                LegendDot(color = SolarGlareAlert, label = stringResource(R.string.dome_legend_glare))
                LegendDot(
                    color = SolarHorizonWall,
                    label = if (overhangDeg < 89.5) {
                        stringResource(R.string.dome_legend_overhang, overhangDeg.roundToInt())
                    } else {
                        stringResource(R.string.dome_legend_blocked, horizonDeg.roundToInt())
                    }
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.height(10.dp).width(10.dp)) {
            drawCircle(color = color)
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun projectPolar(
    center: Offset,
    maxRadius: Float,
    azimuthDeg: Double,
    elevationDeg: Double,
    referenceAzimuthDeg: Double
): Offset {
    val clampedElev = elevationDeg.coerceIn(0.0, 90.0)
    val r = maxRadius * ((90.0 - clampedElev) / 90.0).toFloat()
    val angleRad = Math.toRadians(azimuthDeg - referenceAzimuthDeg - 90.0)
    return Offset(
        x = center.x + (cos(angleRad) * r).toFloat(),
        y = center.y + (sin(angleRad) * r).toFloat()
    )
}

private fun DrawScope.drawCenteredText(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    style: TextStyle
) {
    val result = textMeasurer.measure(text = text, style = style)
    drawText(
        textLayoutResult = result,
        topLeft = Offset(
            x = center.x - result.size.width / 2f,
            y = center.y - result.size.height / 2f
        )
    )
}
