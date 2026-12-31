package com.example.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.example.R
import com.example.domain.SkylinePoint
import com.example.domain.SolarEngine
import com.example.domain.SolarPosition
import com.example.domain.SolarSlot
import com.example.ui.localizedCardinalFull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object ArSnapshotManager {

    private const val SNAPSHOT_DIR_NAME = "snapshots"
    private const val MAX_SNAPSHOT_AGE_MS = 24L * 60L * 60L * 1000L
    private const val MAX_CACHED_SNAPSHOTS = 8
    private const val DEFAULT_WIDTH = 1080
    private const val DEFAULT_HEIGHT = 1920

    private val SKY_TOP = "#1B3B5C".toColorInt()
    private val SKY_BOTTOM = "#7DA4BE".toColorInt()
    private val AMBER_GLOW = "#FFBC42".toColorInt()
    private val GLARE_ALERT = "#FF6B4A".toColorInt()
    private val SUMMER_PATH = "#F4A261".toColorInt()
    private val WINTER_PATH = "#7FB8E6".toColorInt()
    private val SKYLINE_MINT = "#7BE0AD".toColorInt()
    private val OVERHANG_GOLD = "#FFD180".toColorInt()

    suspend fun captureAndSaveSnapshot(
        context: Context,
        cameraBitmap: Bitmap?,
        width: Int,
        height: Int,
        viewAzimuth: Double,
        viewPitch: Double,
        horizontalFovDeg: Double,
        verticalFovDeg: Double,
        overhangDeg: Double,
        skylineProfile: List<SkylinePoint>,
        summerSlots: List<SolarSlot>,
        winterSlots: List<SolarSlot>,
        activeSlots: List<SolarSlot>,
        currentSunPosition: SolarPosition,
        cityName: String,
        seasonLabel: String,
        sunWindowText: String,
        glareWindowText: String,
        rooflineLabel: String,
        overhangLabel: String?,
        keepPath: String? = null
    ): File = withContext(Dispatchers.IO) {
        val targetW = width.coerceIn(720, 1440)
        val targetH = height.coerceIn(720, 2560)
        val composite = renderCompositeBitmap(
            context = context,
            cameraBitmap = cameraBitmap,
            width = targetW,
            height = targetH,
            viewAzimuth = viewAzimuth,
            viewPitch = viewPitch,
            horizontalFovDeg = horizontalFovDeg,
            verticalFovDeg = verticalFovDeg,
            overhangDeg = overhangDeg,
            skylineProfile = skylineProfile,
            summerSlots = summerSlots,
            winterSlots = winterSlots,
            activeSlots = activeSlots,
            currentSunPosition = currentSunPosition,
            cityName = cityName,
            seasonLabel = seasonLabel,
            sunWindowText = sunWindowText,
            glareWindowText = glareWindowText,
            rooflineLabel = rooflineLabel,
            overhangLabel = overhangLabel
        )
        try {
            val dir = File(context.cacheDir, SNAPSHOT_DIR_NAME).apply { mkdirs() }
            pruneOldSnapshots(dir, keepPath = keepPath)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.ROOT).format(Date())
            val outFile = File(dir, "SonnenPlatz_AR_$stamp.jpg")
            FileOutputStream(outFile).use { out ->
                composite.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            outFile
        } finally {
            composite.recycle()
        }
    }

    internal fun renderCompositeBitmap(
        context: Context,
        cameraBitmap: Bitmap?,
        width: Int = DEFAULT_WIDTH,
        height: Int = DEFAULT_HEIGHT,
        viewAzimuth: Double,
        viewPitch: Double,
        horizontalFovDeg: Double,
        verticalFovDeg: Double,
        overhangDeg: Double,
        skylineProfile: List<SkylinePoint>,
        summerSlots: List<SolarSlot>,
        winterSlots: List<SolarSlot>,
        activeSlots: List<SolarSlot>,
        currentSunPosition: SolarPosition,
        cityName: String,
        seasonLabel: String,
        sunWindowText: String,
        glareWindowText: String,
        rooflineLabel: String,
        overhangLabel: String?
    ): Bitmap {
        val safeW = width.coerceAtLeast(320)
        val safeH = height.coerceAtLeast(320)
        val density = (max(safeW, safeH) / 960f).coerceIn(1.0f, 3.0f)

        val result = createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // 1. Background: Live camera frame (center-cropped) or sky simulator gradient
        if (cameraBitmap != null && !cameraBitmap.isRecycled && cameraBitmap.width > 0 && cameraBitmap.height > 0) {
            drawCenterCrop(canvas, cameraBitmap, safeW, safeH)
        } else {
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    0f,
                    safeH.toFloat(),
                    SKY_TOP,
                    SKY_BOTTOM,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, safeW.toFloat(), safeH.toFloat(), bgPaint)
        }

        val safeHFov = horizontalFovDeg.coerceIn(20.0, 140.0)
        val safeVFov = verticalFovDeg.coerceIn(20.0, 140.0)
        val cx = safeW / 2f
        val cy = safeH / 2f

        fun projectSky(az: Double, elev: Double): Pair<Float, Float>? {
            val dAz = SolarEngine.angleDifferenceDeg(az, viewAzimuth)
            val dElev = elev - viewPitch
            if (abs(dAz) > safeHFov * 1.05 || abs(dElev) > safeVFov * 1.05) return null
            val x = cx + (dAz / safeHFov).toFloat() * safeW
            val y = cy - (dElev / safeVFov).toFloat() * safeH
            return x to y
        }

        // 2. Horizon obstruction shading & dashed line
        val horizonShadePaint = Paint().apply { color = Color.argb(66, 0, 0, 0) }
        canvas.drawRect(0f, cy, safeW.toFloat(), safeH.toFloat(), horizonShadePaint)

        val horizonLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(204, 255, 255, 255)
            strokeWidth = 2.0f * density
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(12f * density, 8f * density), 0f)
        }
        canvas.drawLine(0f, cy, safeW.toFloat(), cy, horizonLinePaint)

        // 3. Optional overhang boundary
        if (overhangDeg < 89.5) {
            val overhangY = cy - ((overhangDeg - viewPitch) / safeVFov).toFloat() * safeH
            if (overhangY > 0f) {
                val ovShade = Paint().apply { color = Color.argb(56, 0, 0, 0) }
                canvas.drawRect(0f, 0f, safeW.toFloat(), overhangY.coerceAtMost(safeH.toFloat()), ovShade)
            }
            if (overhangY in 0f..safeH.toFloat()) {
                val ovLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = OVERHANG_GOLD
                    alpha = 204
                    strokeWidth = 2.0f * density
                    style = Paint.Style.STROKE
                    pathEffect = DashPathEffect(floatArrayOf(10f * density, 7f * density), 0f)
                }
                canvas.drawLine(0f, overhangY, safeW.toFloat(), overhangY, ovLine)
                if (!overhangLabel.isNullOrBlank()) {
                    val ovTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = OVERHANG_GOLD
                        textSize = 11.5f * density
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val labelY = (overhangY + 15f * density).coerceAtMost(safeH - 12f * density)
                    canvas.drawText(overhangLabel, 18f * density, labelY, ovTextPaint)
                }
            }
        }

        // 4. Skyline profile
        if (skylineProfile.isNotEmpty()) {
            val sortedSkyline = skylineProfile.sortedBy {
                SolarEngine.angleDifferenceDeg(it.azimuthDeg, viewAzimuth)
            }
            val skyLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = SKYLINE_MINT
                strokeWidth = 2.6f * density
                strokeCap = Paint.Cap.ROUND
            }
            val skyDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = SKYLINE_MINT
                style = Paint.Style.FILL
            }
            var prevPt: Pair<Float, Float>? = null
            var prevAz: Double? = null
            sortedSkyline.forEach { pt ->
                val proj = projectSky(pt.azimuthDeg, pt.elevationDeg)
                if (proj != null) {
                    val p = prevPt
                    val pAz = prevAz
                    if (p != null && pAz != null &&
                        abs(SolarEngine.angleDifferenceDeg(pt.azimuthDeg, pAz)) <= 90.0
                    ) {
                        canvas.drawLine(p.first, p.second, proj.first, proj.second, skyLinePaint)
                    }
                    canvas.drawCircle(proj.first, proj.second, 4.5f * density, skyDotPaint)
                }
                prevPt = proj
                prevAz = if (proj != null) pt.azimuthDeg else null
            }
        }

        // 5. Center reticle
        val reticleRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(216, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1.8f * density
        }
        val reticleH = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SKYLINE_MINT
            strokeWidth = 1.8f * density
        }
        val reticleV = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AMBER_GLOW
            strokeWidth = 1.8f * density
        }
        canvas.drawCircle(cx, cy, 16f * density, reticleRing)
        canvas.drawLine(cx - 24f * density, cy, cx + 24f * density, cy, reticleH)
        canvas.drawLine(cx, cy - 24f * density, cx, cy + 24f * density, reticleV)

        // 6. Sun arcs
        fun drawArc(
            slots: List<SolarSlot>,
            baseColor: Int,
            glareColor: Int?,
            strokeDp: Float,
            dashed: Boolean,
            drawHourLabels: Boolean
        ) {
            val visible = slots.filter { it.elevationDeg > -2.0 }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = strokeDp * density
                strokeCap = Paint.Cap.ROUND
                style = Paint.Style.STROKE
                if (dashed) {
                    pathEffect = DashPathEffect(floatArrayOf(9f * density, 7f * density), 0f)
                }
            }
            for (i in 0 until visible.size - 1) {
                val s1 = visible[i]
                val s2 = visible[i + 1]
                if (abs(s2.minuteOfDay - s1.minuteOfDay) > 30) continue
                val p1 = projectSky(s1.azimuthDeg, s1.elevationDeg) ?: continue
                val p2 = projectSky(s2.azimuthDeg, s2.elevationDeg) ?: continue
                linePaint.color = when {
                    glareColor != null && (s1.causesGlare || s2.causesGlare) -> glareColor
                    s1.hitsWindow || s2.hitsWindow -> baseColor
                    else -> Color.argb(120, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                }
                canvas.drawLine(p1.first, p1.second, p2.first, p2.second, linePaint)
            }

            if (drawHourLabels) {
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 11f * density
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(3f * density, 0f, 1f * density, Color.BLACK)
                }
                visible.filter { it.minuteOfDay % 120 == 0 }.forEach { slot ->
                    val pt = projectSky(slot.azimuthDeg, slot.elevationDeg) ?: return@forEach
                    dotPaint.color = if (slot.causesGlare) GLARE_ALERT else AMBER_GLOW
                    canvas.drawCircle(pt.first, pt.second, 4.5f * density, dotPaint)
                    canvas.drawText("${slot.minuteOfDay / 60}h", pt.first, pt.second - 9f * density, labelPaint)
                }
            }
        }

        drawArc(summerSlots, SUMMER_PATH, null, 2.2f, dashed = true, drawHourLabels = false)
        drawArc(winterSlots, WINTER_PATH, null, 2.2f, dashed = true, drawHourLabels = false)
        drawArc(activeSlots, AMBER_GLOW, GLARE_ALERT, 4.2f, dashed = false, drawHourLabels = true)

        // 7. Current sun position dot
        if (currentSunPosition.elevationDeg > 0.0) {
            projectSky(currentSunPosition.azimuthDeg, currentSunPosition.elevationDeg)?.let { (sx, sy) ->
                val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(95, Color.red(AMBER_GLOW), Color.green(AMBER_GLOW), Color.blue(AMBER_GLOW))
                }
                val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AMBER_GLOW }
                val center = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                canvas.drawCircle(sx, sy, 18f * density, halo)
                canvas.drawCircle(sx, sy, 8.5f * density, core)
                canvas.drawCircle(sx, sy, 3.8f * density, center)
            }
        }

        // 8. Roofline label
        val roofLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(3f * density, 0f, 1f * density, Color.BLACK)
        }
        canvas.drawText(rooflineLabel, 18f * density, cy + 16f * density, roofLabelPaint)

        // 9. Top metadata pill
        val padX = 18f * density
        val pillTop = 22f * density
        val pillPad = 14f * density
        val pillW = safeW - padX * 2f
        val pillH = 74f * density
        val pillRect = RectF(padX, pillTop, padX + pillW, pillTop + pillH)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(182, 16, 20, 26) }
        canvas.drawRoundRect(pillRect, 14f * density, 14f * density, pillBg)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AMBER_GLOW
            textSize = 11.5f * density
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 240, 242, 245)
            textSize = 10.5f * density
        }

        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        val now = Date()
        val timestamp = "${DateFormat.getDateInstance(DateFormat.SHORT, locale).format(now)} · " +
            DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(now)
        val displayAz = ((viewAzimuth.roundToInt() % 360) + 360) % 360
        val cardinal = context.localizedCardinalFull(viewAzimuth)
        val textMaxW = pillW - pillPad * 2f

        val line1 = TextUtils.ellipsize(
            "SonnenPlatz · $cityName · $timestamp",
            titlePaint,
            textMaxW,
            TextUtils.TruncateAt.END
        ).toString()
        val line2 = TextUtils.ellipsize(
            "$displayAz° $cardinal · ${context.getString(R.string.camera_roofline_label, viewPitch.roundToInt())} · $seasonLabel",
            metricPaint,
            textMaxW,
            TextUtils.TruncateAt.END
        ).toString()
        val line3 = TextUtils.ellipsize(
            "${context.getString(R.string.camera_sun_label)}: $sunWindowText · ${context.getString(R.string.camera_glare_label)}: $glareWindowText",
            subPaint,
            textMaxW,
            TextUtils.TruncateAt.END
        ).toString()

        canvas.drawText(line1, padX + pillPad, pillTop + 21f * density, titlePaint)
        canvas.drawText(line2, padX + pillPad, pillTop + 41f * density, metricPaint)
        canvas.drawText(line3, padX + pillPad, pillTop + 60f * density, subPaint)

        return result
    }

    fun shareSnapshot(context: Context, file: File, cityName: String) {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(R.string.camera_snapshot_share_subject, cityName)
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.camera_snapshot_share_chooser)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    internal fun pruneOldSnapshots(
        dir: File,
        keepPath: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val files = dir.listFiles()?.toList().orEmpty()
        val sortedNewestFirst = files.sortedByDescending { it.lastModified() }
        sortedNewestFirst.forEachIndexed { index, file ->
            if (keepPath != null && file.absolutePath == keepPath) return@forEachIndexed
            val expired = (nowMs - file.lastModified()) > MAX_SNAPSHOT_AGE_MS
            if (expired || index >= MAX_CACHED_SNAPSHOTS) {
                file.delete()
            }
        }
    }

    private fun drawCenterCrop(canvas: Canvas, bitmap: Bitmap, targetW: Int, targetH: Int) {
        val srcRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val dstRatio = targetW.toFloat() / targetH.toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bitmap.height * dstRatio).roundToInt().coerceIn(1, bitmap.width)
            val left = (bitmap.width - cropW) / 2
            Rect(left, 0, left + cropW, bitmap.height)
        } else {
            val cropH = (bitmap.width / dstRatio).roundToInt().coerceIn(1, bitmap.height)
            val top = (bitmap.height - cropH) / 2
            Rect(0, top, bitmap.width, top + cropH)
        }
        val dstRect = Rect(0, 0, targetW, targetH)
        canvas.drawBitmap(bitmap, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
