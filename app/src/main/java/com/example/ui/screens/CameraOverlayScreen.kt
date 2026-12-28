package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.SeasonPreset
import com.example.domain.SolarEngine
import com.example.domain.SolarSlot
import com.example.ui.SonnenPlatzUiState
import com.example.ui.localizedCardinalFull
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SolarAmberGlow
import com.example.ui.theme.SolarGlareAlert
import com.example.ui.theme.SolarSkyBottom
import com.example.ui.theme.SolarSkyTop
import com.example.ui.theme.SolarSummerPath
import com.example.ui.theme.SolarWinterPath
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CameraOverlayScreen(
    state: SonnenPlatzUiState,
    onApplyAim: (azimuthDeg: Double, horizonDeg: Double) -> Unit,
    onAddSkylinePoint: (azimuthDeg: Double, elevationDeg: Double) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val hasHardwareCamera = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    var useSensorAim by remember { mutableStateOf(state.liveSensor.hasOrientationSensor) }
    var isFrozen by remember { mutableStateOf(false) }
    var frozenAzimuth by remember { mutableDoubleStateOf(state.windowAzimuthDeg) }
    var frozenPitch by remember { mutableDoubleStateOf(state.horizonDeg.coerceIn(5.0, 45.0)) }
    var manualCamAzimuth by remember { mutableDoubleStateOf(state.windowAzimuthDeg) }
    var manualCamPitch by remember { mutableDoubleStateOf(state.horizonDeg.coerceIn(5.0, 45.0)) }

    val viewAzimuth = when {
        isFrozen -> frozenAzimuth
        useSensorAim && state.liveSensor.hasOrientationSensor -> state.liveSensor.liveAzimuthDeg
        else -> manualCamAzimuth
    }
    val viewPitch = when {
        isFrozen -> frozenPitch
        useSensorAim && state.liveSensor.hasOrientationSensor && state.liveSensor.isAimingUpright -> state.liveSensor.liveHorizonDeg
        else -> manualCamPitch
    }

    // Quantize to 1 deg so live sensor jitter doesn't recompute 288 trig evaluations per frame
    val calcAzimuth = viewAzimuth.roundToInt().toDouble()
    val calcPitch = viewPitch.roundToInt().toDouble()

    // Compute Summer & Winter solstice arcs for reference in AR view
    val summerSlots = remember(
        state.customLatitude,
        state.customLongitude,
        state.selectedCity.baseUtcOffset,
        state.selectedCity.observesDst,
        calcAzimuth,
        calcPitch,
        state.skylineProfile
    ) {
        SolarEngine.analyzeWindowDay(
            latitudeDeg = state.customLatitude,
            longitudeDeg = state.customLongitude,
            dayOfYear = 172,
            utcOffsetHours = SolarEngine.utcOffsetForDay(
                baseUtcOffsetHours = state.selectedCity.baseUtcOffset,
                observesDst = state.selectedCity.observesDst,
                latitudeDeg = state.customLatitude,
                dayOfYear = 172
            ),
            windowAzimuthDeg = calcAzimuth,
            horizonObstructionDeg = calcPitch,
            horizonProfile = state.skylineProfile
        ).slots
    }
    val winterSlots = remember(
        state.customLatitude,
        state.customLongitude,
        state.selectedCity.baseUtcOffset,
        state.selectedCity.observesDst,
        calcAzimuth,
        calcPitch,
        state.skylineProfile
    ) {
        SolarEngine.analyzeWindowDay(
            latitudeDeg = state.customLatitude,
            longitudeDeg = state.customLongitude,
            dayOfYear = 355,
            utcOffsetHours = SolarEngine.utcOffsetForDay(
                baseUtcOffsetHours = state.selectedCity.baseUtcOffset,
                observesDst = state.selectedCity.observesDst,
                latitudeDeg = state.customLatitude,
                dayOfYear = 355
            ),
            windowAzimuthDeg = calcAzimuth,
            horizonObstructionDeg = calcPitch,
            horizonProfile = state.skylineProfile
        ).slots
    }
    val liveAimDay = remember(
        state.customLatitude,
        state.customLongitude,
        state.selectedCity.baseUtcOffset,
        state.selectedCity.observesDst,
        state.selectedSeason,
        calcAzimuth,
        calcPitch,
        state.skylineProfile
    ) {
        val doy = state.selectedSeason.dayOfYear ?: SolarEngine.currentDayOfYear()
        val offset = SolarEngine.utcOffsetForDay(
            baseUtcOffsetHours = state.selectedCity.baseUtcOffset,
            observesDst = state.selectedCity.observesDst,
            latitudeDeg = state.customLatitude,
            dayOfYear = doy
        )
        SolarEngine.analyzeWindowDay(
            latitudeDeg = state.customLatitude,
            longitudeDeg = state.customLongitude,
            dayOfYear = doy,
            utcOffsetHours = offset,
            windowAzimuthDeg = calcAzimuth,
            horizonObstructionDeg = calcPitch,
            horizonProfile = state.skylineProfile
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SolarSkyTop, SolarSkyBottom)
                )
            )
            // Consume backdrop taps so controls underneath cannot be triggered accidentally
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        // 1. Live Camera Feed (when permitted & available)
        if (hasCameraPermission && hasHardwareCamera) {
            CameraPreviewBackground(modifier = Modifier.fillMaxSize())
        }

        // 2. AR Sun-Arc & Horizon Canvas Overlay
        if (hasCameraPermission || !hasHardwareCamera) {
            val textMeasurer = rememberTextMeasurer()
            val rooflineLabel = stringResource(R.string.camera_roofline_label, viewPitch.roundToInt())

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(useSensorAim) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            useSensorAim = false
                            manualCamAzimuth = ((manualCamAzimuth - dragAmount.x * 0.14) % 360.0 + 360.0) % 360.0
                            manualCamPitch = (manualCamPitch + dragAmount.y * 0.12).coerceIn(0.0, 65.0)
                        }
                    }
            ) {
                val hFov = 62.0
                val vFov = 78.0

                fun projectSky(az: Double, elev: Double): Offset? {
                    val dAz = SolarEngine.angleDifferenceDeg(az, viewAzimuth)
                    val dElev = elev - viewPitch
                    if (abs(dAz) > hFov * 1.05 || abs(dElev) > vFov * 1.05) return null
                    val x = size.width / 2f + (dAz / hFov).toFloat() * size.width
                    val y = size.height / 2f - (dElev / vFov).toFloat() * size.height
                    return Offset(x, y)
                }

                // Horizon obstruction shading below center pitch line (roofline guide)
                val horizonY = size.height / 2f
                drawRect(
                    color = Color.Black.copy(alpha = 0.24f),
                    topLeft = Offset(0f, horizonY),
                    size = androidx.compose.ui.geometry.Size(size.width, size.height - horizonY)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.78f),
                    start = Offset(0f, horizonY),
                    end = Offset(size.width, horizonY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                )

                // Saved skyline profile points projected onto AR view
                if (state.skylineProfile.isNotEmpty()) {
                    var prevSkyPt: Offset? = null
                    state.skylineProfile.sortedBy { it.azimuthDeg }.forEach { pt ->
                        val projected = projectSky(pt.azimuthDeg, pt.elevationDeg)
                        if (projected != null) {
                            prevSkyPt?.let { prev ->
                                drawLine(
                                    color = Color(0xFF7BE0AD),
                                    start = prev,
                                    end = projected,
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            drawCircle(
                                color = Color(0xFF7BE0AD),
                                radius = 5.dp.toPx(),
                                center = projected
                            )
                        }
                        prevSkyPt = projected
                    }
                }

                // Center aiming reticle with roll level bubble indicator
                val cx = size.width / 2f
                val cy = size.height / 2f
                val rollDeg = state.liveSensor.rollDeg
                val isLevel = abs(rollDeg) <= 3.5f
                val levelColor = if (isLevel) Color(0xFF7BE0AD) else SolarAmberGlow
                val bubbleOffsetX = (rollDeg.coerceIn(-25f, 25f) / 25f) * 22.dp.toPx()

                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = 18.dp.toPx(),
                    center = Offset(cx, cy),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )
                drawLine(
                    color = levelColor,
                    start = Offset(cx - 26.dp.toPx(), cy),
                    end = Offset(cx + 26.dp.toPx(), cy),
                    strokeWidth = 2.dp.toPx()
                )
                if (useSensorAim && !isFrozen && state.liveSensor.hasOrientationSensor) {
                    drawCircle(
                        color = levelColor,
                        radius = 4.dp.toPx(),
                        center = Offset(cx + bubbleOffsetX, cy)
                    )
                }
                drawLine(
                    color = SolarAmberGlow,
                    start = Offset(cx, cy - 26.dp.toPx()),
                    end = Offset(cx, cy + 26.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )

                // Helper to draw seasonal sun arcs
                fun drawArcSlots(
                    slots: List<SolarSlot>,
                    defaultColor: Color,
                    glareColor: Color?,
                    strokeDp: Float,
                    dashed: Boolean,
                    drawHours: Boolean
                ) {
                    val visible = slots.filter { it.elevationDeg > -2.0 }
                    val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                    for (i in 0 until visible.size - 1) {
                        val s1 = visible[i]
                        val s2 = visible[i + 1]
                        if (abs(s2.minuteOfDay - s1.minuteOfDay) > 30) continue
                        val p1 = projectSky(s1.azimuthDeg, s1.elevationDeg) ?: continue
                        val p2 = projectSky(s2.azimuthDeg, s2.elevationDeg) ?: continue
                        val segColor = when {
                            glareColor != null && (s1.causesGlare || s2.causesGlare) -> glareColor
                            s1.hitsWindow || s2.hitsWindow -> defaultColor
                            else -> defaultColor.copy(alpha = 0.45f)
                        }
                        drawLine(
                            color = segColor,
                            start = p1,
                            end = p2,
                            strokeWidth = strokeDp.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = effect
                        )
                    }

                    if (drawHours) {
                        visible.filter { it.minuteOfDay % 120 == 0 }.forEach { slot ->
                            val pt = projectSky(slot.azimuthDeg, slot.elevationDeg) ?: return@forEach
                            val dotColor = if (slot.causesGlare) SolarGlareAlert else SolarAmberGlow
                            drawCircle(color = dotColor, radius = 5.dp.toPx(), center = pt)
                            val label = "${slot.minuteOfDay / 60}h"
                            val measured = textMeasurer.measure(
                                text = label,
                                style = TextStyle(
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(pt.x - measured.size.width / 2f, pt.y - 20.dp.toPx())
                            )
                        }
                    }
                }

                // Draw Summer & Winter solstice curves + Current Day active curve
                drawArcSlots(summerSlots, SolarSummerPath, null, 2.5f, dashed = true, drawHours = false)
                drawArcSlots(winterSlots, SolarWinterPath, null, 2.5f, dashed = true, drawHours = false)
                drawArcSlots(liveAimDay.slots, SolarAmberGlow, SolarGlareAlert, 5f, dashed = false, drawHours = true)

                // Draw scrubbed sun orb in sky
                if (state.currentSunPosition.elevationDeg > 0.0) {
                    projectSky(
                        state.currentSunPosition.azimuthDeg,
                        state.currentSunPosition.elevationDeg
                    )?.let { sunPt ->
                        drawCircle(
                            color = SolarAmberGlow.copy(alpha = 0.35f),
                            radius = 20.dp.toPx(),
                            center = sunPt
                        )
                        drawCircle(
                            color = SolarAmberGlow,
                            radius = 9.dp.toPx(),
                            center = sunPt
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 4.dp.toPx(),
                            center = sunPt
                        )
                    }
                }

                // Roofline label at left edge
                val roofText = textMeasurer.measure(
                    text = rooflineLabel,
                    style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                )
                drawText(
                    textLayoutResult = roofText,
                    topLeft = Offset(16.dp.toPx(), horizonY + 8.dp.toPx())
                )
            }
        }

        // 3. Top HUD Bar (Safe StatusBar Insets)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color.Black.copy(alpha = 0.68f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.camera_header_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(
                                    R.string.camera_header_sub,
                                    viewAzimuth.roundToInt(),
                                    localizedCardinalFull(viewAzimuth),
                                    viewPitch.roundToInt()
                                ),
                                style = MonoMetricSmall,
                                color = SolarAmberGlow
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("close_camera_ar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_camera_ar_close),
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val sunWin = if (liveAimDay.firstWindowSunMinute != null && liveAimDay.lastWindowSunMinute != null) {
                        "${SolarEngine.formatMinute(liveAimDay.firstWindowSunMinute)}–${SolarEngine.formatMinute(liveAimDay.lastWindowSunMinute)}"
                    } else {
                        stringResource(R.string.scanner_no_direct_light)
                    }
                    val glareMinutes = liveAimDay.slots.filter { it.causesGlare }.map { it.minuteOfDay }
                    val glareWin = if (glareMinutes.isNotEmpty()) {
                        "${SolarEngine.formatMinute(glareMinutes.first())}–${SolarEngine.formatMinute(glareMinutes.last() + 15)}"
                    } else {
                        stringResource(R.string.camera_glare_free)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = SolarAmberGlow
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(stringResource(R.string.camera_sun_label), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                                Text(sunWin, style = MonoMetricSmall, color = Color.White)
                            }
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (glareMinutes.isNotEmpty()) SolarGlareAlert else Color(0xFF7BE0AD)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(stringResource(R.string.camera_glare_label), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                                Text(
                                    glareWin,
                                    style = MonoMetricSmall,
                                    color = if (glareMinutes.isNotEmpty()) Color(0xFFFFB4A2) else Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            stringResource(R.string.camera_legend_today, stringResource(R.string.season_today)),
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarAmberGlow
                        )
                        Text(
                            stringResource(R.string.camera_legend_dashed, stringResource(R.string.season_summer_short)),
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarSummerPath
                        )
                        Text(
                            stringResource(R.string.camera_legend_dashed, stringResource(R.string.season_winter_short)),
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarWinterPath
                        )
                    }
                }
            }
        }

        // 4. Center Permission Prompt (if camera permission not granted yet)
        if (!hasCameraPermission && hasHardwareCamera) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.camera_perm_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.camera_perm_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onClose) {
                            Text(stringResource(R.string.camera_perm_cancel))
                        }
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.testTag("grant_camera_button")
                        ) {
                            Text(stringResource(R.string.camera_perm_grant))
                        }
                    }
                }
            }
        }

        // 5. Bottom Control Dock (Safe NavigationBars Insets)
        if (hasCameraPermission || !hasHardwareCamera) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.large,
                color = Color.Black.copy(alpha = 0.72f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (!useSensorAim) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.camera_pan_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "${manualCamAzimuth.roundToInt()}° / ${manualCamPitch.roundToInt()}°",
                                style = MonoMetricSmall,
                                color = SolarAmberGlow
                            )
                        }
                        Slider(
                            value = manualCamAzimuth.toFloat(),
                            onValueChange = { manualCamAzimuth = it.toDouble() },
                            valueRange = 0f..359f
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.camera_aim_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!isFrozen) {
                                    frozenAzimuth = viewAzimuth
                                    frozenPitch = viewPitch
                                    isFrozen = true
                                } else {
                                    isFrozen = false
                                }
                            },
                            modifier = Modifier.testTag("camera_freeze_button")
                        ) {
                            Icon(
                                imageVector = if (isFrozen) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = stringResource(R.string.cd_camera_freeze),
                                tint = if (isFrozen) SolarAmberGlow else Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isFrozen) stringResource(R.string.camera_resume) else stringResource(R.string.camera_freeze),
                                color = if (isFrozen) SolarAmberGlow else Color.White
                            )
                        }

                        OutlinedButton(
                            onClick = { onAddSkylinePoint(viewAzimuth, viewPitch) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("camera_add_skyline_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddLocationAlt,
                                contentDescription = null,
                                tint = Color(0xFF7BE0AD)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.camera_add_skyline_point, state.skylineProfile.size),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.liveSensor.hasOrientationSensor) {
                            OutlinedButton(
                                onClick = {
                                    isFrozen = false
                                    useSensorAim = !useSensorAim
                                },
                                modifier = Modifier.testTag("toggle_ar_sensor_button")
                            ) {
                                Icon(
                                    imageVector = if (useSensorAim) Icons.Rounded.Explore else Icons.Rounded.Sensors,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (useSensorAim) stringResource(R.string.scanner_manual) else stringResource(R.string.camera_sensor_label),
                                    color = Color.White
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { onApplyAim(viewAzimuth, viewPitch) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("camera_lock_aim_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.camera_apply_aim))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPreviewBackground(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var provider: ProcessCameraProvider? = null
        var isDisposed = false

        cameraProviderFuture.addListener(
            {
                if (isDisposed) return@addListener
                try {
                    val camProvider = cameraProviderFuture.get()
                    if (isDisposed) return@addListener
                    provider = camProvider
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    camProvider.unbindAll()
                    camProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview
                    )
                } catch (_: Exception) {
                    // Gracefully keep gradient backdrop on camera-less/restricted devices
                }
            },
            executor
        )

        onDispose {
            isDisposed = true
            try {
                provider?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
