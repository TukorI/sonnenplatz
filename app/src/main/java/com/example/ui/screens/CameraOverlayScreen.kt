package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ArSnapshotManager
import com.example.domain.SolarEngine
import com.example.domain.SolarSlot
import com.example.ui.SonnenPlatzUiState
import com.example.ui.localizedSeasonLabel
import com.example.ui.theme.SolarAmberGlow
import com.example.ui.theme.SolarGlareAlert
import com.example.ui.theme.SolarSkyBottom
import com.example.ui.theme.SolarSkyTop
import com.example.ui.theme.SolarSummerPath
import com.example.ui.theme.SolarWinterPath
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CameraOverlayScreen(
    state: SonnenPlatzUiState,
    onApplyAim: (azimuthDeg: Double, horizonDeg: Double) -> Unit,
    onAddSkylinePoint: (azimuthDeg: Double, elevationDeg: Double) -> Unit,
    onAttachArSnapshot: (String) -> Unit = {},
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
    var permissionDeniedOnce by remember { mutableStateOf(false) }
    var useSkySimulator by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            permissionDeniedOnce = true
        }
    }

    val hasHardwareCamera = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    val showCameraPrompt = !hasCameraPermission && hasHardwareCamera && !useSkySimulator

    var useSensorAim by remember { mutableStateOf(state.liveSensor.hasOrientationSensor) }
    var isFrozen by remember { mutableStateOf(false) }
    var frozenAzimuth by remember { mutableDoubleStateOf(state.windowAzimuthDeg) }
    var frozenPitch by remember { mutableDoubleStateOf(state.horizonDeg.coerceIn(0.0, 65.0)) }
    var manualCamAzimuth by remember { mutableDoubleStateOf(state.windowAzimuthDeg) }
    var manualCamPitch by remember { mutableDoubleStateOf(state.horizonDeg.coerceIn(0.0, 65.0)) }
    var detectedShortFov by remember { mutableDoubleStateOf(58.0) }
    var detectedLongFov by remember { mutableDoubleStateOf(76.0) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var isCapturingSnapshot by remember { mutableStateOf(false) }
    var capturedSnapshotFile by remember { mutableStateOf<File?>(null) }
    val scope = rememberCoroutineScope()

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

    val isLonCustom = abs(state.customLongitude - state.selectedCity.longitude) > 7.5
    val effectiveZoneId = if (isLonCustom) null else state.selectedCity.zoneId
    val effectiveBaseUtcOffset = if (isLonCustom) {
        (state.customLongitude / 15.0).roundToInt().toDouble().coerceIn(-12.0, 14.0)
    } else {
        state.selectedCity.baseUtcOffset
    }
    val effectiveObservesDst = if (isLonCustom) abs(state.customLatitude) >= 20.0 else state.selectedCity.observesDst

    val summerSlots = remember(
        state.customLatitude,
        state.customLongitude,
        effectiveBaseUtcOffset,
        effectiveObservesDst,
        effectiveZoneId,
        calcAzimuth,
        calcPitch,
        state.overhangDeg,
        state.skylineProfile
    ) {
        SolarEngine.analyzeWindowDay(
            latitudeDeg = state.customLatitude,
            longitudeDeg = state.customLongitude,
            dayOfYear = 172,
            utcOffsetHours = SolarEngine.utcOffsetForDay(
                baseUtcOffsetHours = effectiveBaseUtcOffset,
                observesDst = effectiveObservesDst,
                latitudeDeg = state.customLatitude,
                dayOfYear = 172,
                zoneId = effectiveZoneId
            ),
            windowAzimuthDeg = calcAzimuth,
            horizonObstructionDeg = calcPitch,
            horizonProfile = state.skylineProfile,
            overhangElevationDeg = state.overhangDeg
        ).slots
    }
    val winterSlots = remember(
        state.customLatitude,
        state.customLongitude,
        effectiveBaseUtcOffset,
        effectiveObservesDst,
        effectiveZoneId,
        calcAzimuth,
        calcPitch,
        state.overhangDeg,
        state.skylineProfile
    ) {
        SolarEngine.analyzeWindowDay(
            latitudeDeg = state.customLatitude,
            longitudeDeg = state.customLongitude,
            dayOfYear = 355,
            utcOffsetHours = SolarEngine.utcOffsetForDay(
                baseUtcOffsetHours = effectiveBaseUtcOffset,
                observesDst = effectiveObservesDst,
                latitudeDeg = state.customLatitude,
                dayOfYear = 355,
                zoneId = effectiveZoneId
            ),
            windowAzimuthDeg = calcAzimuth,
            horizonObstructionDeg = calcPitch,
            horizonProfile = state.skylineProfile,
            overhangElevationDeg = state.overhangDeg
        ).slots
    }
    val liveAimDay = remember(
        state.customLatitude,
        state.customLongitude,
        effectiveBaseUtcOffset,
        effectiveObservesDst,
        effectiveZoneId,
        state.selectedSeason,
        calcAzimuth,
        calcPitch,
        state.overhangDeg,
        state.skylineProfile
    ) {
        val doy = state.selectedSeason.dayOfYear ?: SolarEngine.currentDayOfYear(effectiveZoneId)
        val offset = SolarEngine.utcOffsetForDay(
            baseUtcOffsetHours = effectiveBaseUtcOffset,
            observesDst = effectiveObservesDst,
            latitudeDeg = state.customLatitude,
            dayOfYear = doy,
            zoneId = effectiveZoneId
        )
        SolarEngine.analyzeWindowDay(
            latitudeDeg = state.customLatitude,
            longitudeDeg = state.customLongitude,
            dayOfYear = doy,
            utcOffsetHours = offset,
            windowAzimuthDeg = calcAzimuth,
            horizonObstructionDeg = calcPitch,
            horizonProfile = state.skylineProfile,
            overhangElevationDeg = state.overhangDeg
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(SolarSkyTop, SolarSkyBottom)))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val isPortrait = maxHeight >= maxWidth
        val baseShortFov = if (hasCameraPermission && hasHardwareCamera) detectedShortFov else 58.0
        val baseLongFov = if (hasCameraPermission && hasHardwareCamera) detectedLongFov else 76.0
        val activeHFov = if (isPortrait) baseShortFov else baseLongFov
        val activeVFov = if (isPortrait) baseLongFov else baseShortFov

        // 1. Live Camera Feed (when permitted & available)
        if (hasCameraPermission && hasHardwareCamera) {
            CameraPreviewBackground(
                onFovDetected = { shortFov, longFov ->
                    detectedShortFov = shortFov
                    detectedLongFov = longFov
                },
                onPreviewViewReady = { previewViewRef = it },
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. AR Sun-Arc & Horizon Canvas Overlay (also active in Sky Simulator mode)
        if (hasCameraPermission || !hasHardwareCamera || useSkySimulator) {
            val textMeasurer = rememberTextMeasurer()
            val rooflineLabel = stringResource(R.string.camera_roofline_label, viewPitch.roundToInt())
            val overhangLabel = if (state.overhangDeg < 89.5) {
                stringResource(R.string.camera_overhang_label, state.overhangDeg.roundToInt())
            } else null

            val latestViewAzimuth by rememberUpdatedState(viewAzimuth)
            val latestViewPitch by rememberUpdatedState(viewPitch)
            val latestUseSensorAim by rememberUpdatedState(useSensorAim)
            val latestIsFrozen by rememberUpdatedState(isFrozen)

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                if (latestUseSensorAim || latestIsFrozen) {
                                    manualCamAzimuth = latestViewAzimuth
                                    manualCamPitch = latestViewPitch.coerceIn(0.0, 65.0)
                                    isFrozen = false
                                    useSensorAim = false
                                }
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            manualCamAzimuth = ((manualCamAzimuth - dragAmount.x * 0.14) % 360.0 + 360.0) % 360.0
                            manualCamPitch = (manualCamPitch + dragAmount.y * 0.12).coerceIn(0.0, 65.0)
                        }
                    }
            ) {
                fun projectSky(az: Double, elev: Double): Offset? {
                    val dAz = SolarEngine.angleDifferenceDeg(az, viewAzimuth)
                    val dElev = elev - viewPitch
                    if (abs(dAz) > activeHFov * 1.05 || abs(dElev) > activeVFov * 1.05) return null
                    val x = size.width / 2f + (dAz / activeHFov).toFloat() * size.width
                    val y = size.height / 2f - (dElev / activeVFov).toFloat() * size.height
                    return Offset(x, y)
                }

                // Horizon obstruction shading below center pitch line (roofline guide)
                val horizonY = size.height / 2f
                drawRect(
                    color = Color.Black.copy(alpha = 0.24f),
                    topLeft = Offset(0f, horizonY),
                    size = Size(size.width, size.height - horizonY)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.78f),
                    start = Offset(0f, horizonY),
                    end = Offset(size.width, horizonY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                )

                // Optional upper balcony overhang boundary line
                if (state.overhangDeg < 89.5) {
                    val overhangY = size.height / 2f - ((state.overhangDeg - viewPitch) / activeVFov).toFloat() * size.height
                    if (overhangY > 0f) {
                        drawRect(
                            color = Color.Black.copy(alpha = 0.22f),
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width, overhangY.coerceAtMost(size.height))
                        )
                    }
                    if (overhangY in 0f..size.height) {
                        drawLine(
                            color = Color(0xFFFFD180).copy(alpha = 0.8f),
                            start = Offset(0f, overhangY),
                            end = Offset(size.width, overhangY),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                        if (overhangLabel != null) {
                            val ovText = textMeasurer.measure(
                                text = overhangLabel,
                                style = TextStyle(color = Color(0xFFFFD180), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            )
                            val labelY = (overhangY + 6.dp.toPx()).coerceAtMost(size.height - ovText.size.height - 4.dp.toPx())
                            drawText(
                                textLayoutResult = ovText,
                                topLeft = Offset(16.dp.toPx(), labelY)
                            )
                        }
                    }
                }

                // Saved skyline profile points projected onto AR view (sorted relative to viewAzimuth to avoid North wrap glitches)
                if (state.skylineProfile.isNotEmpty()) {
                    val sortedSkyline = state.skylineProfile.sortedBy {
                        SolarEngine.angleDifferenceDeg(it.azimuthDeg, viewAzimuth)
                    }
                    var prevSkyPt: Offset? = null
                    var prevAzimuth: Double? = null
                    sortedSkyline.forEach { pt ->
                        val projected = projectSky(pt.azimuthDeg, pt.elevationDeg)
                        if (projected != null) {
                            val prev = prevSkyPt
                            val prevAz = prevAzimuth
                            if (prev != null && prevAz != null &&
                                abs(SolarEngine.angleDifferenceDeg(pt.azimuthDeg, prevAz)) <= 90.0
                            ) {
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
                        prevAzimuth = if (projected != null) pt.azimuthDeg else null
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
                    style = Stroke(width = 2.dp.toPx())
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
                                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(pt.x - measured.size.width / 2f, pt.y - 20.dp.toPx())
                            )
                        }
                    }
                }

                drawArcSlots(summerSlots, SolarSummerPath, null, 2.5f, dashed = true, drawHours = false)
                drawArcSlots(winterSlots, SolarWinterPath, null, 2.5f, dashed = true, drawHours = false)
                drawArcSlots(liveAimDay.slots, SolarAmberGlow, SolarGlareAlert, 5f, dashed = false, drawHours = true)

                if (state.currentSunPosition.elevationDeg > 0.0) {
                    projectSky(
                        state.currentSunPosition.azimuthDeg,
                        state.currentSunPosition.elevationDeg
                    )?.let { sunPt ->
                        drawCircle(color = SolarAmberGlow.copy(alpha = 0.35f), radius = 20.dp.toPx(), center = sunPt)
                        drawCircle(color = SolarAmberGlow, radius = 9.dp.toPx(), center = sunPt)
                        drawCircle(color = Color.White, radius = 4.dp.toPx(), center = sunPt)
                    }
                }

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

        // 3. Top HUD Bar
        CameraOverlayTopHud(
            viewAzimuth = viewAzimuth,
            viewPitch = viewPitch,
            horizontalFovDeg = activeHFov,
            verticalFovDeg = activeVFov,
            selectedSeason = state.selectedSeason,
            liveAimDay = liveAimDay,
            onClose = onClose,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // 4. Center Permission Prompt (if camera permission not granted yet)
        if (showCameraPrompt) {
            CameraPermissionCard(
                showSettingsHint = permissionDeniedOnce,
                onClose = onClose,
                onUseSimulator = { useSkySimulator = true },
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // 5. Bottom Control Dock
        val seasonLabelText = localizedSeasonLabel(state.selectedSeason)
        val rooflineLabelText = stringResource(R.string.camera_roofline_label, viewPitch.roundToInt())
        val overhangLabelText = if (state.overhangDeg < 89.5) {
            stringResource(R.string.camera_overhang_label, state.overhangDeg.roundToInt())
        } else null
        val sunWinText = if (liveAimDay.sunIntervals.isNotEmpty()) {
            SolarEngine.formatIntervals(liveAimDay.sunIntervals)
        } else {
            stringResource(R.string.scanner_no_direct_light)
        }
        val glareWinText = if (liveAimDay.glareIntervals.isNotEmpty()) {
            SolarEngine.formatIntervals(liveAimDay.glareIntervals)
        } else {
            stringResource(R.string.camera_glare_free)
        }
        val snapshotErrorText = stringResource(R.string.camera_snapshot_error)

        if (!showCameraPrompt) {
            CameraBottomDock(
                useSensorAim = useSensorAim,
                hasOrientationSensor = state.liveSensor.hasOrientationSensor,
                isFrozen = isFrozen,
                manualCamAzimuth = manualCamAzimuth,
                manualCamPitch = manualCamPitch,
                viewAzimuth = viewAzimuth,
                viewPitch = viewPitch,
                skylineCount = state.skylineProfile.size,
                isCapturingSnapshot = isCapturingSnapshot,
                onManualAzimuthChange = { newAz ->
                    manualCamAzimuth = newAz
                    if (isFrozen) {
                        frozenAzimuth = newAz
                    }
                },
                onToggleFreeze = {
                    if (!isFrozen) {
                        frozenAzimuth = viewAzimuth
                        frozenPitch = viewPitch
                        isFrozen = true
                    } else {
                        isFrozen = false
                    }
                },
                onAddSkylinePoint = onAddSkylinePoint,
                onCaptureSnapshot = {
                    if (isCapturingSnapshot) return@CameraBottomDock
                    isCapturingSnapshot = true
                    // Capture PreviewView bitmap on the main thread before hopping to IO
                    val rawFrame = if (hasCameraPermission && hasHardwareCamera && !useSkySimulator) {
                        runCatching { previewViewRef?.bitmap }.getOrNull()
                    } else null
                    val outW = if (isPortrait) 1080 else 1440
                    val outH = if (isPortrait) 1920 else 1080
                    scope.launch {
                        try {
                            val file = ArSnapshotManager.captureAndSaveSnapshot(
                                context = context,
                                cameraBitmap = rawFrame,
                                width = outW,
                                height = outH,
                                viewAzimuth = viewAzimuth,
                                viewPitch = viewPitch,
                                horizontalFovDeg = activeHFov,
                                verticalFovDeg = activeVFov,
                                overhangDeg = state.overhangDeg,
                                skylineProfile = state.skylineProfile,
                                summerSlots = summerSlots,
                                winterSlots = winterSlots,
                                activeSlots = liveAimDay.slots,
                                currentSunPosition = state.currentSunPosition,
                                cityName = state.selectedCity.name,
                                seasonLabel = seasonLabelText,
                                sunWindowText = sunWinText,
                                glareWindowText = glareWinText,
                                rooflineLabel = rooflineLabelText,
                                overhangLabel = overhangLabelText,
                                keepPath = state.attachedArSnapshotPath
                            )
                            capturedSnapshotFile = file
                        } catch (_: Exception) {
                            android.widget.Toast.makeText(
                                context,
                                snapshotErrorText,
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } finally {
                            isCapturingSnapshot = false
                        }
                    }
                },
                onToggleSensorAim = {
                    if (useSensorAim || isFrozen) {
                        manualCamAzimuth = viewAzimuth
                        manualCamPitch = viewPitch.coerceIn(0.0, 65.0)
                    }
                    isFrozen = false
                    useSensorAim = !useSensorAim
                },
                onApplyAim = onApplyAim,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        capturedSnapshotFile?.let { file ->
            SnapshotPreviewDialog(
                snapshotFile = file,
                isAttachedToReport = state.attachedArSnapshotPath == file.absolutePath,
                onShare = {
                    ArSnapshotManager.shareSnapshot(context, file, state.selectedCity.name)
                },
                onAttachToReport = {
                    onAttachArSnapshot(file.absolutePath)
                },
                onDismiss = {
                    capturedSnapshotFile = null
                }
            )
        }
    }
}
