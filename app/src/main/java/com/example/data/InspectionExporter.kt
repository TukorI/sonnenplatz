package com.example.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withSave
import com.example.R
import com.example.domain.MonthlySunProfile
import com.example.domain.SolarEngine
import com.example.domain.SpotSnapshot
import com.example.ui.SonnenPlatzUiState
import com.example.ui.localizedCardinalFull
import com.example.ui.localizedCardinalShort
import com.example.ui.localizedMonthShort
import com.example.ui.localizedSpotVerdict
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

enum class ExportFormat {
    PDF, PNG
}

object InspectionExporter {

    private const val MAX_EXPORT_AGE_MS = 60 * 60 * 1000L
    private const val MAX_CACHED_EXPORTS = 4

    suspend fun exportAndShare(
        context: Context,
        state: SonnenPlatzUiState,
        format: ExportFormat
    ) {
        val uri: Uri = withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            pruneOldExports(exportDir)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            when (format) {
                ExportFormat.PDF -> {
                    val pdfFile = File(exportDir, "SonnenPlatz_Report_$stamp.pdf")
                    renderPdfReport(context, pdfFile, state)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
                }
                ExportFormat.PNG -> {
                    val imgFile = File(exportDir, "SonnenPlatz_Report_$stamp.png")
                    renderPngReport(context, imgFile, state)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imgFile)
                }
            }
        }

        val mimeType = if (format == ExportFormat.PDF) "application/pdf" else "image/png"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(R.string.export_share_subject, state.selectedCity.name)
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, context.getString(R.string.export_share_chooser)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    internal fun pruneOldExports(exportDir: File, nowMs: Long = System.currentTimeMillis()) {
        val files = exportDir.listFiles()?.toList().orEmpty()
        val sortedNewestFirst = files.sortedByDescending { it.lastModified() }
        sortedNewestFirst.forEachIndexed { index, file ->
            val expired = (nowMs - file.lastModified()) > MAX_EXPORT_AGE_MS
            if (expired || index >= MAX_CACHED_EXPORTS) {
                file.delete()
            }
        }
    }

    internal fun renderPdfReport(context: Context, targetFile: File, state: SonnenPlatzUiState) {
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            drawReportOnCanvas(context, page.canvas, 595f, 842f, state)
            document.finishPage(page)

            val roomPages = if (state.savedSpots.isNotEmpty()) {
                buildSavedRoomsPages(context, 842f, state)
            } else {
                emptyList()
            }
            val photoBitmap = loadAttachedSnapshotBitmap(state.attachedArSnapshotPath)
            val totalPdfPages = 1 + roomPages.size + if (photoBitmap != null) 1 else 0

            try {
                roomPages.forEachIndexed { idx, items ->
                    val pageNumber = idx + 2
                    val roomPageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
                    val roomPage = document.startPage(roomPageInfo)
                    drawSavedRoomsPageCanvas(
                        context = context,
                        canvas = roomPage.canvas,
                        pageW = 595f,
                        pageH = 842f,
                        totalSpots = state.savedSpots.size,
                        pageNumber = pageNumber,
                        totalPages = totalPdfPages,
                        includeChecklist = state.reportCustomization.includeChecklist,
                        rows = items
                    )
                    document.finishPage(roomPage)
                }

                if (photoBitmap != null) {
                    val photoPageNumber = 1 + roomPages.size + 1
                    val photoPageInfo = PdfDocument.PageInfo.Builder(595, 842, photoPageNumber).create()
                    val photoPage = document.startPage(photoPageInfo)
                    drawPhotoAttachmentPage(
                        context = context,
                        canvas = photoPage.canvas,
                        pageW = 595f,
                        pageH = 842f,
                        bitmap = photoBitmap,
                        cityName = state.selectedCity.name,
                        pageNumber = photoPageNumber,
                        totalPages = totalPdfPages
                    )
                    document.finishPage(photoPage)
                }
            } finally {
                photoBitmap?.recycle()
            }

            FileOutputStream(targetFile).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }
    }

    internal fun loadAttachedSnapshotBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile || file.length() <= 0L) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val maxDim = 1440
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    internal fun renderPhotoAttachmentPagePng(
        context: Context,
        targetFile: File,
        state: SonnenPlatzUiState,
        pageNumber: Int = 2,
        totalPages: Int = 2
    ): Boolean {
        val photoBitmap = loadAttachedSnapshotBitmap(state.attachedArSnapshotPath) ?: return false
        val width = 1080
        val height = 1528
        val canvasBitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(canvasBitmap)
            canvas.withSave {
                val scale = width / 595f
                scale(scale, scale)
                drawPhotoAttachmentPage(
                    context = context,
                    canvas = this,
                    pageW = 595f,
                    pageH = 842f,
                    bitmap = photoBitmap,
                    cityName = state.selectedCity.name,
                    pageNumber = pageNumber,
                    totalPages = totalPages
                )
            }
            FileOutputStream(targetFile).use { out ->
                canvasBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        } finally {
            canvasBitmap.recycle()
            photoBitmap.recycle()
        }
        return true
    }

    private fun drawPhotoAttachmentPage(
        context: Context,
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        bitmap: Bitmap,
        cityName: String,
        pageNumber: Int,
        totalPages: Int
    ) {
        val bgPaint = Paint().apply { color = "#FAF7F0".toColorInt() }
        canvas.drawRect(0f, 0f, pageW, pageH, bgPaint)

        val margin = 32f
        val contentW = pageW - margin * 2
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#181C22".toColorInt()
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#545B66".toColorInt()
            textSize = 10.5f
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#D4CEC0".toColorInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }

        drawTextFitted(
            canvas,
            context.getString(R.string.export_photo_page_title),
            margin,
            48f,
            titlePaint,
            contentW
        )
        drawTextFitted(
            canvas,
            context.getString(R.string.export_photo_page_subtitle, cityName),
            margin,
            66f,
            subPaint,
            contentW
        )

        val availTop = 86f
        val availBottom = pageH - 54f
        val availH = availBottom - availTop
        val imgRatio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
        val boxRatio = contentW / availH
        val drawW: Float
        val drawH: Float
        if (imgRatio > boxRatio) {
            drawW = contentW
            drawH = contentW / imgRatio
        } else {
            drawH = availH
            drawW = availH * imgRatio
        }
        val left = margin + (contentW - drawW) / 2f
        val top = availTop + (availH - drawH) / 2f
        val dst = RectF(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(bitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.drawRect(dst, borderPaint)

        val footerBrand = context.getString(R.string.export_footer_brand)
        val pageFooter = context.getString(R.string.export_rooms_page_footer, pageNumber, totalPages)
        drawTextFitted(canvas, "$footerBrand · $pageFooter", margin, pageH - 28f, subPaint, contentW)
    }

    internal fun renderPngReport(context: Context, targetFile: File, state: SonnenPlatzUiState) {
        val width = 1080
        val height = 1528
        val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.withSave {
                val scale = width / 595f
                scale(scale, scale)
                drawReportOnCanvas(context, this, 595f, 842f, state)
            }
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        } finally {
            bitmap.recycle()
        }
    }

    internal fun renderRoomsSummaryPagePng(
        context: Context,
        targetFile: File,
        state: SonnenPlatzUiState,
        roomsPageIndex: Int = 0
    ): Int {
        val roomPages = buildSavedRoomsPages(context, 842f, state)
        if (roomPages.isEmpty()) return 0
        val clampedIdx = roomsPageIndex.coerceIn(0, roomPages.lastIndex)
        val width = 1080
        val height = 1528
        val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.withSave {
                val scale = width / 595f
                scale(scale, scale)
                drawSavedRoomsPageCanvas(
                    context = context,
                    canvas = this,
                    pageW = 595f,
                    pageH = 842f,
                    totalSpots = state.savedSpots.size,
                    pageNumber = clampedIdx + 2,
                    totalPages = 1 + roomPages.size,
                    includeChecklist = state.reportCustomization.includeChecklist,
                    rows = roomPages[clampedIdx]
                )
            }
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        } finally {
            bitmap.recycle()
        }
        return roomPages.size
    }

    private fun drawReportOnCanvas(
        context: Context,
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        state: SonnenPlatzUiState
    ) {
        val bgPaint = Paint().apply { color = "#FAF7F0".toColorInt() }
        canvas.drawRect(0f, 0f, pageW, pageH, bgPaint)

        val margin = 32f
        val contentW = pageW - margin * 2

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#181C22".toColorInt()
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#545B66".toColorInt()
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#181C22".toColorInt()
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#2A3038".toColorInt()
            textSize = 10.5f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#C85A00".toColorInt()
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#236B52".toColorInt()
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#F0EBE0".toColorInt()
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#D4CEC0".toColorInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }

        // Header
        val custom = state.reportCustomization
        val docTitle = custom.title.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.export_doc_title)
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        val now = Date()
        val datePart = DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(now)
        val timePart = DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(now)
        val dateStr = "$datePart · $timePart"
        drawTextFitted(canvas, docTitle, margin, 48f, titlePaint, contentW)

        val latDir = context.getString(if (state.customLatitude >= 0.0) R.string.cardinal_n_short else R.string.cardinal_s_short)
        val lonDir = context.getString(if (state.customLongitude >= 0.0) R.string.cardinal_e_short else R.string.cardinal_w_short)
        val metaBase = context.getString(
            R.string.export_doc_meta,
            state.selectedCity.name,
            abs(state.customLatitude),
            latDir,
            abs(state.customLongitude),
            lonDir,
            dateStr
        )
        val customAddress = custom.address.takeIf { it.isNotBlank() }
        val metaLine = if (customAddress != null) {
            "$customAddress · $metaBase"
        } else {
            metaBase
        }
        drawTextFitted(canvas, metaLine, margin, 66f, subtitlePaint, contentW)

        val dividerPaint = Paint().apply {
            color = "#E0D9CA".toColorInt()
            strokeWidth = 1.5f
        }
        var headerBottom = 80f
        val customNotes = custom.notes.takeIf { it.isNotBlank() }
        if (customNotes != null) {
            drawTextFitted(canvas, customNotes, margin, 83f, bodyPaint, contentW)
            headerBottom = 94f
        }
        canvas.drawLine(margin, headerBottom, pageW - margin, headerBottom, dividerPaint)

        // Spot A & Spot B (fallback to current live configuration if not captured yet)
        val liveDisplayAz = ((state.windowAzimuthDeg.roundToInt() % 360) + 360) % 360
        val spotA = state.spotA ?: SpotSnapshot(
            slotName = "A",
            label = context.getString(
                R.string.export_current_window,
                context.localizedCardinalShort(state.windowAzimuthDeg),
                liveDisplayAz
            ),
            azimuthDeg = state.windowAzimuthDeg,
            horizonDeg = state.horizonDeg,
            measuredLux = state.effectiveLux,
            todaySunHours = state.todayAnalysis.directSunHours,
            winterSunHours = state.annualSummary.winterAvgHoursPerDay,
            summerSunHours = state.annualSummary.summerAvgHoursPerDay,
            annualDirectHours = state.annualSummary.totalAnnualDirectHours,
            glareHoursToday = state.todayAnalysis.glareHours,
            verdictTitle = state.apartmentVerdict.verdictKey.name,
            overhangDeg = state.overhangDeg,
            skylineProfile = state.skylineProfile
        )
        val spotB = state.spotB

        val isSouthern = state.customLatitude < 0.0
        var cursorY = headerBottom + 20f
        if (spotB != null) {
            val colGap = 14f
            val colW = (contentW - colGap) / 2f
            drawSpotBox(context, canvas, margin, cursorY, colW, 178f, context.getString(R.string.export_badge_spot_a), spotA, isSouthern, cardPaint, borderPaint, sectionPaint, accentPaint, bodyPaint)
            drawSpotBox(context, canvas, margin + colW + colGap, cursorY, colW, 178f, context.getString(R.string.export_badge_spot_b), spotB, isSouthern, cardPaint, borderPaint, sectionPaint, sagePaint, bodyPaint)
            cursorY += 196f

            // Verdict Box
            val verdictRect = RectF(margin, cursorY, pageW - margin, cursorY + 86f)
            val verdictBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#CBEFE0".toColorInt() }
            canvas.drawRoundRect(verdictRect, 12f, 12f, verdictBg)
            drawTextFitted(canvas, context.getString(R.string.compare_verdict_title), margin + 14f, cursorY + 24f, sectionPaint, contentW - 28f)

            val diff = spotA.annualDirectHours - spotB.annualDirectHours
            val line1 = when {
                diff > 40 -> context.getString(R.string.export_verdict_a_wins, diff)
                diff < -40 -> context.getString(R.string.export_verdict_b_wins, -diff)
                else -> context.getString(R.string.export_verdict_tie)
            }
            val line2 = when {
                spotA.glareHoursToday + 0.5f < spotB.glareHoursToday -> context.getString(R.string.export_glare_a_wins)
                spotB.glareHoursToday + 0.5f < spotA.glareHoursToday -> context.getString(R.string.export_glare_b_wins)
                else -> context.getString(R.string.export_glare_tie)
            }
            val verdictWidth = contentW - 28f
            drawTextFitted(canvas, line1, margin + 14f, cursorY + 46f, bodyPaint, verdictWidth)
            drawTextFitted(canvas, line2, margin + 14f, cursorY + 64f, bodyPaint, verdictWidth)
            cursorY += 108f
        } else {
            drawSpotBox(context, canvas, margin, cursorY, contentW, 176f, context.getString(R.string.export_badge_single), spotA, isSouthern, cardPaint, borderPaint, sectionPaint, accentPaint, bodyPaint)
            cursorY += 196f
        }

        if (custom.includeChecklist && state.savedSpots.isNotEmpty()) {
            val topSpots = state.savedSpots.take(3)
            val checkLine = topSpots.joinToString(" | ") { s ->
                val done = listOf(s.checkDryAndMoldFree, s.checkPowerSocket, s.checkQuietSurroundings).count { it }
                "${s.label}: $done/3"
            }
            drawTextFitted(
                canvas,
                context.getString(R.string.export_checklist_summary, checkLine),
                margin,
                cursorY - 8f,
                subtitlePaint,
                contentW
            )
            cursorY += 8f
        }

        // 12-Month Chart Section
        drawTextFitted(canvas, context.getString(R.string.export_chart_title), margin, cursorY + 12f, sectionPaint, contentW)
        cursorY += 26f

        val chartRect = RectF(margin, cursorY, pageW - margin, cursorY + 272f)
        canvas.drawRoundRect(chartRect, 14f, 14f, cardPaint)
        canvas.drawRoundRect(chartRect, 14f, 14f, borderPaint)

        val isLonCustom = abs(state.customLongitude - state.selectedCity.longitude) > 7.5
        val effectiveZoneId = if (isLonCustom) null else state.selectedCity.zoneId
        val effectiveBaseUtcOffset = if (isLonCustom) {
            (state.customLongitude / 15.0).roundToInt().toDouble().coerceIn(-12.0, 14.0)
        } else {
            state.selectedCity.baseUtcOffset
        }
        val effectiveObservesDst = if (isLonCustom) abs(state.customLatitude) >= 20.0 else state.selectedCity.observesDst

        val spotAMonths = SolarEngine.analyzeFullYear(
            latitudeDeg = state.customLatitude,
            longitudeDeg = state.customLongitude,
            windowAzimuthDeg = spotA.azimuthDeg,
            horizonObstructionDeg = spotA.horizonDeg,
            baseUtcOffsetHours = effectiveBaseUtcOffset,
            horizonProfile = spotA.skylineProfile,
            observesDst = effectiveObservesDst,
            overhangElevationDeg = spotA.overhangDeg,
            zoneId = effectiveZoneId
        ).months

        val spotBMonths: List<MonthlySunProfile>? = spotB?.let {
            SolarEngine.analyzeFullYear(
                latitudeDeg = state.customLatitude,
                longitudeDeg = state.customLongitude,
                windowAzimuthDeg = it.azimuthDeg,
                horizonObstructionDeg = it.horizonDeg,
                baseUtcOffsetHours = effectiveBaseUtcOffset,
                horizonProfile = it.skylineProfile,
                observesDst = effectiveObservesDst,
                overhangElevationDeg = it.overhangDeg,
                zoneId = effectiveZoneId
            ).months
        }

        drawMonthlyChart(
            context = context,
            canvas = canvas,
            area = RectF(margin + 24f, cursorY + 24f, pageW - margin - 20f, cursorY + 214f),
            monthsA = spotAMonths,
            monthsB = spotBMonths
        )

        // Legend under chart
        val legendY = cursorY + 254f
        val barAPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#E87A14".toColorInt() }
        val barBPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#236B52".toColorInt() }
        val glarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#D94F30".toColorInt() }

        canvas.drawCircle(margin + 24f, legendY - 4f, 5f, barAPaint)
        drawTextFitted(
            canvas,
            if (spotB != null) context.getString(R.string.export_legend_spot_a)
            else context.getString(R.string.export_legend_single),
            margin + 34f,
            legendY,
            bodyPaint,
            132f
        )

        if (spotB != null) {
            canvas.drawCircle(margin + 175f, legendY - 4f, 5f, barBPaint)
            drawTextFitted(canvas, context.getString(R.string.export_legend_spot_b), margin + 185f, legendY, bodyPaint, contentW - 185f)
        } else {
            canvas.drawCircle(margin + 175f, legendY - 4f, 5f, glarePaint)
            drawTextFitted(canvas, context.getString(R.string.export_legend_glare), margin + 185f, legendY, bodyPaint, contentW - 185f)
        }

        // Footer
        drawTextFitted(
            canvas,
            context.getString(R.string.export_footer_disclaimer),
            margin,
            pageH - 44f,
            subtitlePaint,
            contentW
        )
        drawTextFitted(
            canvas,
            context.getString(R.string.export_footer_brand),
            margin,
            pageH - 28f,
            subtitlePaint,
            contentW
        )
    }

    private fun drawSpotBox(
        context: Context,
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        badge: String,
        spot: SpotSnapshot,
        isSouthernHemisphere: Boolean,
        bg: Paint,
        border: Paint,
        heading: Paint,
        highlight: Paint,
        body: Paint
    ) {
        val rect = RectF(x, y, x + w, y + h)
        canvas.drawRoundRect(rect, 14f, 14f, bg)
        canvas.drawRoundRect(rect, 14f, 14f, border)

        val pad = 14f
        val maxTextW = w - pad * 2
        drawTextFitted(canvas, badge, x + pad, y + 22f, highlight, maxTextW)
        drawTextFitted(canvas, context.localizedSpotVerdict(spot, isSouthernHemisphere), x + pad, y + 42f, heading, maxTextW)
        val displaySpotAz = ((spot.azimuthDeg.roundToInt() % 360) + 360) % 360
        drawTextFitted(
            canvas,
            context.getString(
                R.string.export_spot_orientation,
                displaySpotAz,
                context.localizedCardinalFull(spot.azimuthDeg)
            ),
            x + pad,
            y + 66f,
            body,
            maxTextW
        )
        val horOverhangText = if (spot.overhangDeg < 89.5) {
            context.getString(
                R.string.export_spot_horizon_overhang,
                spot.horizonDeg.roundToInt(),
                spot.overhangDeg.roundToInt()
            )
        } else {
            context.getString(R.string.export_spot_horizon, spot.horizonDeg.roundToInt())
        }
        drawTextFitted(canvas, horOverhangText, x + pad, y + 84f, body, maxTextW)
        drawTextFitted(canvas, context.getString(R.string.export_spot_annual, spot.annualDirectHours), x + pad, y + 104f, body, maxTextW)
        drawTextFitted(
            canvas,
            context.getString(
                R.string.export_spot_seasonal,
                SolarEngine.formatHours(spot.winterSunHours),
                SolarEngine.formatHours(spot.summerSunHours)
            ),
            x + pad,
            y + 122f,
            body,
            maxTextW
        )
        drawTextFitted(canvas, context.getString(R.string.export_spot_glare, SolarEngine.formatHours(spot.glareHoursToday)), x + pad, y + 140f, body, maxTextW)
        spot.measuredLux?.let {
            drawTextFitted(canvas, context.getString(R.string.export_spot_lux, it.roundToInt()), x + pad, y + 158f, body, maxTextW)
        }
    }

    internal sealed interface SavedRoomRow {
        data class GroupHeader(val title: String) : SavedRoomRow
        data class SpotEntry(val spot: SpotSnapshot, val note: String, val doneCount: Int) : SavedRoomRow
    }

    internal fun buildSavedRoomsPages(
        context: Context,
        pageH: Float,
        state: SonnenPlatzUiState
    ): List<List<SavedRoomRow>> {
        if (state.savedSpots.isEmpty()) return emptyList()
        val startY = 88f
        val maxBottomY = pageH - 56f
        val headerH = 22f
        val groupGap = 8f
        val pages = mutableListOf<List<SavedRoomRow>>()
        var currentRows = mutableListOf<SavedRoomRow>()
        var y = startY

        val grouped = state.savedSpots.groupBy {
            it.apartmentGroup.trim().ifBlank { context.getString(R.string.vault_group_unassigned) }
        }

        grouped.forEach { (groupName, spots) ->
            if (spots.isEmpty()) return@forEach
            val firstBoxH = if (spots.first().note.isNotBlank()) 56f else 42f
            if (currentRows.isNotEmpty() && y + headerH + firstBoxH > maxBottomY) {
                pages += currentRows
                currentRows = mutableListOf()
                y = startY
            }
            currentRows += SavedRoomRow.GroupHeader(groupName)
            y += headerH

            spots.forEach { spot ->
                val hasNote = spot.note.isNotBlank()
                val boxH = if (hasNote) 56f else 42f
                if (y + boxH > maxBottomY) {
                    pages += currentRows
                    currentRows = mutableListOf()
                    y = startY
                    currentRows += SavedRoomRow.GroupHeader(groupName)
                    y += headerH
                }
                val doneCount = listOf(spot.checkDryAndMoldFree, spot.checkPowerSocket, spot.checkQuietSurroundings).count { it }
                currentRows += SavedRoomRow.SpotEntry(
                    spot = spot.toSnapshot("S"),
                    note = spot.note,
                    doneCount = doneCount
                )
                y += boxH + 8f
            }
            y += groupGap
        }
        if (currentRows.isNotEmpty()) {
            pages += currentRows
        }
        return pages
    }

    private fun drawSavedRoomsPageCanvas(
        context: Context,
        canvas: Canvas,
        pageW: Float,
        pageH: Float,
        totalSpots: Int,
        pageNumber: Int,
        totalPages: Int,
        includeChecklist: Boolean,
        rows: List<SavedRoomRow>
    ) {
        val bgPaint = Paint().apply { color = "#FAF7F0".toColorInt() }
        canvas.drawRect(0f, 0f, pageW, pageH, bgPaint)

        val margin = 32f
        val contentW = pageW - margin * 2
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#181C22".toColorInt()
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val groupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#C85A00".toColorInt()
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#181C22".toColorInt()
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#2A3038".toColorInt()
            textSize = 10f
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#545B66".toColorInt()
            textSize = 10f
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#F0EBE0".toColorInt() }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#D4CEC0".toColorInt()
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        drawTextFitted(
            canvas,
            context.getString(R.string.export_rooms_page_title),
            margin,
            48f,
            titlePaint,
            contentW
        )
        drawTextFitted(
            canvas,
            context.getString(R.string.export_rooms_page_subtitle, totalSpots),
            margin,
            66f,
            subPaint,
            contentW
        )

        var y = 88f
        rows.forEachIndexed { idx, row ->
            when (row) {
                is SavedRoomRow.GroupHeader -> {
                    if (idx > 0) y += 8f
                    drawTextFitted(canvas, row.title, margin, y + 14f, groupPaint, contentW)
                    y += 22f
                }
                is SavedRoomRow.SpotEntry -> {
                    val spot = row.spot
                    val hasNote = row.note.isNotBlank()
                    val boxH = if (hasNote) 56f else 42f
                    val rect = RectF(margin, y, pageW - margin, y + boxH)
                    canvas.drawRoundRect(rect, 10f, 10f, cardPaint)
                    canvas.drawRoundRect(rect, 10f, 10f, borderPaint)

                    val dirShort = context.localizedCardinalShort(spot.azimuthDeg)
                    val displayAz = ((spot.azimuthDeg.roundToInt() % 360) + 360) % 360
                    val overhangSuffix = if (spot.overhangDeg < 89.5) " · ≤ ${spot.overhangDeg.roundToInt()}°" else ""
                    drawTextFitted(
                        canvas,
                        "${spot.label}  ($dirShort ${displayAz}° · ${spot.horizonDeg.roundToInt()}°$overhangSuffix)",
                        margin + 12f,
                        y + 16f,
                        rowTitlePaint,
                        contentW - 24f
                    )
                    val metricsText = if (includeChecklist) {
                        context.getString(
                            R.string.export_rooms_row_metrics,
                            spot.annualDirectHours,
                            SolarEngine.formatHours(spot.winterSunHours),
                            SolarEngine.formatHours(spot.summerSunHours),
                            row.doneCount
                        )
                    } else {
                        context.getString(
                            R.string.export_rooms_row_metrics_no_checklist,
                            spot.annualDirectHours,
                            SolarEngine.formatHours(spot.winterSunHours),
                            SolarEngine.formatHours(spot.summerSunHours)
                        )
                    }
                    drawTextFitted(
                        canvas,
                        metricsText,
                        margin + 12f,
                        y + 32f,
                        bodyPaint,
                        contentW - 24f
                    )
                    if (hasNote) {
                        drawTextFitted(canvas, row.note, margin + 12f, y + 47f, subPaint, contentW - 24f)
                    }
                    y += boxH + 8f
                }
            }
        }

        val footerBrand = context.getString(R.string.export_footer_brand)
        val pageFooter = context.getString(R.string.export_rooms_page_footer, pageNumber, totalPages)
        drawTextFitted(canvas, "$footerBrand · $pageFooter", margin, pageH - 28f, subPaint, contentW)
    }

    private fun drawTextFitted(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        paint: Paint,
        maxWidth: Float
    ) {
        val textPaint = TextPaint(paint)
        val fitted = TextUtils.ellipsize(text, textPaint, maxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(fitted, x, y, paint)
    }

    private fun drawMonthlyChart(
        context: Context,
        canvas: Canvas,
        area: RectF,
        monthsA: List<MonthlySunProfile>,
        monthsB: List<MonthlySunProfile>?
    ) {
        val maxVal = max(
            8f,
            max(
                monthsA.maxOfOrNull { it.directHours } ?: 8f,
                monthsB?.maxOfOrNull { it.directHours } ?: 0f
            )
        )
        val gridPaint = Paint().apply {
            color = "#DDD6C7".toColorInt()
            strokeWidth = 1f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#545B66".toColorInt()
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        val barAPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#E87A14".toColorInt() }
        val barBPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#236B52".toColorInt() }
        val glarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#D94F30".toColorInt() }

        // Horizontal grid lines (2h..12h)
        listOf(2f, 4f, 6f, 8f, 10f, 12f).forEach { h ->
            if (h <= maxVal) {
                val y = area.bottom - (h / maxVal) * area.height()
                canvas.drawLine(area.left, y, area.right, y, gridPaint)
                canvas.drawText("${h.toInt()}h", area.left - 12f, y + 3f, labelPaint)
            }
        }

        val slotW = area.width() / 12f
        monthsA.forEachIndexed { idx, mA ->
            val centerX = area.left + slotW * idx + slotW / 2f
            if (monthsB != null) {
                val mB = monthsB.getOrNull(idx)
                val barW = slotW * 0.32f
                val rawA = mA.directHours.takeIf { it.isFinite() } ?: 0f
                if (rawA > 0f) {
                    val hAPx = (rawA / maxVal).coerceIn(0.02f, 1f) * area.height()
                    canvas.drawRoundRect(
                        RectF(centerX - barW - 1.5f, area.bottom - hAPx, centerX - 1.5f, area.bottom),
                        4f,
                        4f,
                        barAPaint
                    )
                }
                if (mB != null) {
                    val rawB = mB.directHours.takeIf { it.isFinite() } ?: 0f
                    if (rawB > 0f) {
                        val hBPx = (rawB / maxVal).coerceIn(0.02f, 1f) * area.height()
                        canvas.drawRoundRect(
                            RectF(centerX + 1.5f, area.bottom - hBPx, centerX + barW + 1.5f, area.bottom),
                            4f,
                            4f,
                            barBPaint
                        )
                    }
                }
            } else {
                val barW = slotW * 0.52f
                val rawA = mA.directHours.takeIf { it.isFinite() } ?: 0f
                if (rawA > 0f) {
                    val hA = (rawA / maxVal).coerceIn(0.02f, 1f) * area.height()
                    canvas.drawRoundRect(
                        RectF(centerX - barW / 2f, area.bottom - hA, centerX + barW / 2f, area.bottom),
                        5f,
                        5f,
                        barAPaint
                    )
                }
                val hGlare = ((mA.glareHours.takeIf { it.isFinite() } ?: 0f) / maxVal).coerceIn(0f, 1f) * area.height()
                if (hGlare > 2f) {
                    canvas.drawRoundRect(
                        RectF(centerX - barW / 2f, area.bottom - hGlare, centerX + barW / 2f, area.bottom),
                        5f,
                        5f,
                        glarePaint
                    )
                }
            }
            canvas.drawText(context.localizedMonthShort(mA.monthIndex), centerX, area.bottom + 14f, labelPaint)
        }
    }
}
