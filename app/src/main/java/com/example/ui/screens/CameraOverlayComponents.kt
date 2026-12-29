package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.Settings
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.DaySunAnalysis
import com.example.domain.SolarEngine
import com.example.ui.localizedCardinalFull
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SolarAmberGlow
import com.example.ui.theme.SolarGlareAlert
import com.example.ui.theme.SolarSummerPath
import com.example.ui.theme.SolarWinterPath
import kotlin.math.atan
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun CameraPreviewBackground(
    onFovDetected: (shortSideFovDeg: Double, longSideFovDeg: Double) -> Unit,
    modifier: Modifier = Modifier
) {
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
                    val camera = camProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview
                    )
                    val (shortFov, longFov) = extractCameraSensorFov(context, camera.cameraInfo)
                    onFovDetected(shortFov, longFov)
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

@OptIn(ExperimentalCamera2Interop::class)
private fun extractCameraSensorFov(
    context: Context,
    cameraInfo: CameraInfo
): Pair<Double, Double> {
    val fallback = 58.0 to 76.0
    return runCatching {
        val cameraId = Camera2CameraInfo.from(cameraInfo).cameraId
        val manager = context.getSystemService(CameraManager::class.java) ?: return fallback
        val chars = manager.getCameraCharacteristics(cameraId)
        val focalLengths = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
        val sensorSize = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
        if (focalLengths == null || focalLengths.isEmpty() || sensorSize == null ||
            sensorSize.width <= 0f || sensorSize.height <= 0f
        ) {
            return fallback
        }
        val focal = focalLengths[0].toDouble()
        if (!focal.isFinite() || focal <= 0.1) return fallback
        val sensorLong = max(sensorSize.width, sensorSize.height).toDouble()
        val sensorShort = min(sensorSize.width, sensorSize.height).toDouble()
        val fovLong = Math.toDegrees(2.0 * atan(sensorLong / (2.0 * focal))).coerceIn(38.0, 120.0)
        val fovShort = Math.toDegrees(2.0 * atan(sensorShort / (2.0 * focal))).coerceIn(30.0, 105.0)
        fovShort to fovLong
    }.getOrDefault(fallback)
}

@Composable
internal fun CameraOverlayTopHud(
    viewAzimuth: Double,
    viewPitch: Double,
    horizontalFovDeg: Double,
    verticalFovDeg: Double,
    liveAimDay: DaySunAnalysis,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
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
                    "${SolarEngine.formatMinute(liveAimDay.firstWindowSunMinute)}–${SolarEngine.formatRangeEndMinute(liveAimDay.lastWindowSunMinute)}"
                } else {
                    stringResource(R.string.scanner_no_direct_light)
                }
                val glareMinutes = liveAimDay.slots.filter { it.causesGlare }.map { it.minuteOfDay }
                val glareWin = if (glareMinutes.isNotEmpty()) {
                    "${SolarEngine.formatMinute(glareMinutes.first())}–${SolarEngine.formatRangeEndMinute((glareMinutes.last() + 15).coerceAtMost(1440))}"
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
                            Text(
                                stringResource(R.string.camera_sun_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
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
                            Text(
                                stringResource(R.string.camera_glare_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                glareWin,
                                style = MonoMetricSmall,
                                color = if (glareMinutes.isNotEmpty()) Color(0xFFFFB4A2) else Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Text(
                        text = stringResource(
                            R.string.camera_fov_badge,
                            horizontalFovDeg.roundToInt(),
                            verticalFovDeg.roundToInt()
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun CameraPermissionCard(
    showSettingsHint: Boolean,
    onClose: () -> Unit,
    onUseSimulator: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier.padding(24.dp),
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
                    onClick = onRequestPermission,
                    modifier = Modifier.testTag("grant_camera_button")
                ) {
                    Text(stringResource(R.string.camera_perm_grant))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onUseSimulator,
                    modifier = Modifier.testTag("camera_use_simulator_button")
                ) {
                    Text(stringResource(R.string.camera_perm_skip))
                }
                if (showSettingsHint) {
                    TextButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            }
                        },
                        modifier = Modifier.testTag("camera_open_settings_button")
                    ) {
                        Text(stringResource(R.string.camera_perm_settings))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CameraBottomDock(
    useSensorAim: Boolean,
    hasOrientationSensor: Boolean,
    isFrozen: Boolean,
    manualCamAzimuth: Double,
    manualCamPitch: Double,
    viewAzimuth: Double,
    viewPitch: Double,
    skylineCount: Int,
    onManualAzimuthChange: (Double) -> Unit,
    onToggleFreeze: () -> Unit,
    onAddSkylinePoint: (Double, Double) -> Unit,
    onToggleSensorAim: () -> Unit,
    onApplyAim: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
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
                    value = manualCamAzimuth.toFloat().coerceIn(0f, 359f),
                    onValueChange = { onManualAzimuthChange(it.toDouble()) },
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
                    onClick = onToggleFreeze,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
                        color = if (isFrozen) SolarAmberGlow else Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { onAddSkylinePoint(viewAzimuth, viewPitch) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
                        text = stringResource(R.string.camera_add_skyline_point, skylineCount),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasOrientationSensor) {
                    OutlinedButton(
                        onClick = onToggleSensorAim,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("toggle_ar_sensor_button")
                    ) {
                        Icon(
                            imageVector = if (useSensorAim) Icons.Rounded.Explore else Icons.Rounded.Sensors,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (useSensorAim) stringResource(R.string.scanner_manual) else stringResource(R.string.camera_sensor_label),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalButton(
                    onClick = { onApplyAim(viewAzimuth, viewPitch) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("camera_lock_aim_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.camera_apply_aim),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
