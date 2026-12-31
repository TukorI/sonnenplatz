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
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import java.io.File
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.DaySunAnalysis
import com.example.domain.SeasonPreset
import com.example.domain.SolarEngine
import com.example.ui.localizedCardinalFull
import com.example.ui.localizedSeasonLabel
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
    onPreviewViewReady: (PreviewView) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    DisposableEffect(previewView) {
        onPreviewViewReady(previewView)
        onDispose { }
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
    selectedSeason: SeasonPreset,
    liveAimDay: DaySunAnalysis,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayAzimuth = ((viewAzimuth.roundToInt() % 360) + 360) % 360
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
                                displayAzimuth,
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

                val sunWin = if (liveAimDay.sunIntervals.isNotEmpty()) {
                    SolarEngine.formatIntervals(liveAimDay.sunIntervals)
                } else {
                    stringResource(R.string.scanner_no_direct_light)
                }
                val hasGlare = liveAimDay.glareIntervals.isNotEmpty()
                val glareWin = if (hasGlare) {
                    SolarEngine.formatIntervals(liveAimDay.glareIntervals)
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
                            tint = if (hasGlare) SolarGlareAlert else Color(0xFF7BE0AD)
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
                                color = if (hasGlare) Color(0xFFFFB4A2) else Color.White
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
                            stringResource(R.string.camera_legend_today, localizedSeasonLabel(selectedSeason)),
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
    isCapturingSnapshot: Boolean = false,
    onManualAzimuthChange: (Double) -> Unit,
    onToggleFreeze: () -> Unit,
    onAddSkylinePoint: (Double, Double) -> Unit,
    onCaptureSnapshot: () -> Unit = {},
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
                val sliderAz = ((viewAzimuth.roundToInt() % 360) + 360) % 360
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
                        text = "${sliderAz}° / ${viewPitch.roundToInt()}°",
                        style = MonoMetricSmall,
                        color = SolarAmberGlow
                    )
                }
                Slider(
                    value = viewAzimuth.toFloat().coerceIn(0f, 359f),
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
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("camera_freeze_button")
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
                        .heightIn(min = 48.dp)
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
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("toggle_ar_sensor_button")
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

                OutlinedButton(
                    onClick = onCaptureSnapshot,
                    enabled = !isCapturingSnapshot,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("camera_snapshot_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = stringResource(R.string.cd_camera_snapshot),
                        tint = SolarAmberGlow
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.camera_snapshot_button),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FilledTonalButton(
                onClick = { onApplyAim(viewAzimuth, viewPitch) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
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

@Composable
internal fun SnapshotPreviewDialog(
    snapshotFile: File,
    isAttachedToReport: Boolean,
    onShare: () -> Unit,
    onAttachToReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val previewBitmap = remember(snapshotFile.absolutePath, snapshotFile.lastModified()) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(snapshotFile.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 960 || bounds.outHeight / sample > 960) {
                sample *= 2
            }
            BitmapFactory.decodeFile(
                snapshotFile.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }.getOrNull()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.camera_snapshot_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                previewBitmap?.let { bmp ->
                    val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.45f, 1.8f)
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_camera_snapshot_preview),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(ratio)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }
                if (isAttachedToReport) {
                    Text(
                        text = stringResource(R.string.camera_snapshot_attached_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onShare,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("snapshot_share_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.camera_snapshot_share))
                    }
                    FilledTonalButton(
                        onClick = onAttachToReport,
                        enabled = !isAttachedToReport,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("snapshot_attach_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.AttachFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.camera_snapshot_attach),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("snapshot_close_button")
            ) {
                Text(stringResource(R.string.common_close))
            }
        }
    )
}
