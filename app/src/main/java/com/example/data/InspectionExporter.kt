package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withSave
import com.example.domain.MonthlySunProfile
import com.example.domain.SolarEngine
import com.example.domain.SpotSnapshot
import com.example.ui.SonnenPlatzUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.GERMANY).format(Date())
            when (format) {
                ExportFormat.PDF -> {
                    val pdfFile = File(exportDir, "SonnenPlatz_Besichtigung_$stamp.pdf")
                    renderPdfReport(pdfFile, state)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
                }
                ExportFormat.PNG -> {
                    val imgFile = File(exportDir, "SonnenPlatz_Besichtigung_$stamp.png")
                    renderPngReport(imgFile, state)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imgFile)
                }
            }
        }

        val mimeType = if (format == ExportFormat.PDF) "application/pdf" else "image/png"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "SonnenPlatz Besichtigungs-Bericht (${state.selectedCity.name})"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Besichtigungs-Bericht teilen").apply {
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

    internal fun renderPdfReport(targetFile: File, state: SonnenPlatzUiState) {
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            drawReportOnCanvas(page.canvas, 595f, 842f, state)
            document.finishPage(page)
            FileOutputStream(targetFile).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }
    }

    internal fun renderPngReport(targetFile: File, state: SonnenPlatzUiState) {
        val width = 1080
        val height = 1528
        val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.withSave {
                val scale = width / 595f
                scale(scale, scale)
                drawReportOnCanvas(this, 595f, 842f, state)
            }
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun drawReportOnCanvas(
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
        val dateStr = SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.GERMANY).format(Date())
        canvas.drawText("SonnenPlatz · Besichtigungs-Bericht", margin, 48f, titlePaint)
        canvas.drawText(
            "Standort: ${state.selectedCity.name} (${"%.2f".format(state.customLatitude)}° N) · Erstellt am $dateStr",
            margin,
            66f,
            subtitlePaint
        )

        val dividerPaint = Paint().apply {
            color = "#E0D9CA".toColorInt()
            strokeWidth = 1.5f
        }
        canvas.drawLine(margin, 80f, pageW - margin, 80f, dividerPaint)

        // Spot A & Spot B (fallback to current live configuration if not captured yet)
        val spotA = state.spotA ?: SpotSnapshot(
            slotName = "A",
            label = "Aktuelles Fenster (${SolarEngine.cardinalDirectionLabel(state.windowAzimuthDeg)} · ${state.windowAzimuthDeg.roundToInt()}°)",
            azimuthDeg = state.windowAzimuthDeg,
            horizonDeg = state.horizonDeg,
            measuredLux = state.effectiveLux,
            todaySunHours = state.dayAnalysis.directSunHours,
            winterSunHours = state.annualSummary.winterAvgHoursPerDay,
            summerSunHours = state.annualSummary.summerAvgHoursPerDay,
            annualDirectHours = state.annualSummary.totalAnnualDirectHours,
            glareHoursToday = state.dayAnalysis.glareHours,
            verdictTitle = state.apartmentVerdict.title
        )
        val spotB = state.spotB

        var cursorY = 102f
        if (spotB != null) {
            val colGap = 14f
            val colW = (contentW - colGap) / 2f
            drawSpotBox(canvas, margin, cursorY, colW, 178f, "SPOT A", spotA, cardPaint, borderPaint, sectionPaint, accentPaint, bodyPaint)
            drawSpotBox(canvas, margin + colW + colGap, cursorY, colW, 178f, "SPOT B", spotB, cardPaint, borderPaint, sectionPaint, sagePaint, bodyPaint)
            cursorY += 196f

            // Verdict Box
            val verdictRect = RectF(margin, cursorY, pageW - margin, cursorY + 86f)
            val verdictBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#CBEFE0".toColorInt() }
            canvas.drawRoundRect(verdictRect, 12f, 12f, verdictBg)
            canvas.drawText("Direkt-Vergleich Fazit", margin + 14f, cursorY + 24f, sectionPaint)

            val diff = spotA.annualDirectHours - spotB.annualDirectHours
            val line1 = when {
                diff > 40 -> "Spot A bekommt +$diff h/Jahr mehr direkte Sonne als Spot B."
                diff < -40 -> "Spot B bekommt +${-diff} h/Jahr mehr direkte Sonne als Spot A."
                else -> "Beide Standorte bieten übers Jahr nahezu gleich viel direkte Sonne."
            }
            val line2 = when {
                spotA.glareHoursToday + 0.5f < spotB.glareHoursToday -> "Arbeitsplatz-Tipp: Spot A hat weniger tiefes Blendlicht."
                spotB.glareHoursToday + 0.5f < spotA.glareHoursToday -> "Arbeitsplatz-Tipp: Spot B hat weniger tiefes Blendlicht."
                else -> "Blendrisiko: Beide Fenster verhalten sich beim Bildschirm-Blendlicht ähnlich."
            }
            canvas.drawText(line1, margin + 14f, cursorY + 46f, bodyPaint)
            canvas.drawText(line2, margin + 14f, cursorY + 64f, bodyPaint)
            cursorY += 108f
        } else {
            drawSpotBox(canvas, margin, cursorY, contentW, 160f, "ANALYSIERTER STANDORT", spotA, cardPaint, borderPaint, sectionPaint, accentPaint, bodyPaint)
            cursorY += 182f
        }

        // 12-Month Chart Section
        canvas.drawText("12-Monats-Sonnenverlauf (Direkte Stunden / Tag)", margin, cursorY + 12f, sectionPaint)
        cursorY += 26f

        val chartRect = RectF(margin, cursorY, pageW - margin, cursorY + 260f)
        canvas.drawRoundRect(chartRect, 14f, 14f, cardPaint)
        canvas.drawRoundRect(chartRect, 14f, 14f, borderPaint)

        val spotAMonths = SolarEngine.analyzeFullYear(
            latitudeDeg = state.customLatitude,
            longitudeDeg = state.customLongitude,
            windowAzimuthDeg = spotA.azimuthDeg,
            horizonObstructionDeg = spotA.horizonDeg,
            baseUtcOffsetHours = state.selectedCity.baseUtcOffset
        ).months

        val spotBMonths: List<MonthlySunProfile>? = spotB?.let {
            SolarEngine.analyzeFullYear(
                latitudeDeg = state.customLatitude,
                longitudeDeg = state.customLongitude,
                windowAzimuthDeg = it.azimuthDeg,
                horizonObstructionDeg = it.horizonDeg,
                baseUtcOffsetHours = state.selectedCity.baseUtcOffset
            ).months
        }

        drawMonthlyChart(
            canvas = canvas,
            area = RectF(margin + 24f, cursorY + 28f, pageW - margin - 20f, cursorY + 220f),
            monthsA = spotAMonths,
            monthsB = spotBMonths
        )

        // Legend under chart
        val legendY = cursorY + 244f
        val barAPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#E87A14".toColorInt() }
        val barBPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#236B52".toColorInt() }
        val glarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#D94F30".toColorInt() }

        canvas.drawCircle(margin + 24f, legendY - 4f, 5f, barAPaint)
        canvas.drawText(if (spotB != null) "Spot A (Sonne/Tag)" else "Direkte Sonne / Tag", margin + 34f, legendY, bodyPaint)

        if (spotB != null) {
            canvas.drawCircle(margin + 175f, legendY - 4f, 5f, barBPaint)
            canvas.drawText("Spot B (Sonne/Tag)", margin + 185f, legendY, bodyPaint)
        } else {
            canvas.drawCircle(margin + 175f, legendY - 4f, 5f, glarePaint)
            canvas.drawText("Davon Blend-Stunden", margin + 185f, legendY, bodyPaint)
        }

        // Footer
        canvas.drawText(
            "Orientierende Modellrechnung — keine bautechnische oder Energieertrags-Garantie",
            margin,
            pageH - 44f,
            subtitlePaint
        )
        canvas.drawText(
            "Erstellt mit SonnenPlatz · Offline & ohne Konto · github.com/TukorI",
            margin,
            pageH - 28f,
            subtitlePaint
        )
    }

    private fun drawSpotBox(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        badge: String,
        spot: SpotSnapshot,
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
        canvas.drawText(badge, x + pad, y + 22f, highlight)
        canvas.drawText(spot.verdictTitle, x + pad, y + 42f, heading)
        canvas.drawText(
            "Ausrichtung: ${spot.azimuthDeg.roundToInt()}° (${SolarEngine.cardinalDirectionFull(spot.azimuthDeg)})",
            x + pad,
            y + 66f,
            body
        )
        canvas.drawText("Horizont-Verdeckung: ${spot.horizonDeg.roundToInt()}°", x + pad, y + 84f, body)
        canvas.drawText("Jahressonne: ${spot.annualDirectHours} h/Jahr", x + pad, y + 104f, body)
        canvas.drawText(
            "Winter-Ø: ${SolarEngine.formatHours(spot.winterSunHours)} · Sommer-Ø: ${SolarEngine.formatHours(spot.summerSunHours)}",
            x + pad,
            y + 122f,
            body
        )
        canvas.drawText("Blendung heute: ${SolarEngine.formatHours(spot.glareHoursToday)}", x + pad, y + 140f, body)
        spot.measuredLux?.let {
            canvas.drawText("Gemessene Helligkeit: ${it.roundToInt()} lx", x + pad, y + 158f, body)
        }
    }

    private fun drawMonthlyChart(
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

        // Horizontal grid lines (2h, 4h, 6h, 8h)
        listOf(2f, 4f, 6f, 8f).forEach { h ->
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
                val mB = monthsB[idx]
                val barW = slotW * 0.32f
                val hA = (mA.directHours / maxVal).coerceIn(0.02f, 1f) * area.height()
                val hB = (mB.directHours / maxVal).coerceIn(0.02f, 1f) * area.height()
                canvas.drawRoundRect(
                    RectF(centerX - barW - 1.5f, area.bottom - hA, centerX - 1.5f, area.bottom),
                    4f,
                    4f,
                    barAPaint
                )
                canvas.drawRoundRect(
                    RectF(centerX + 1.5f, area.bottom - hB, centerX + barW + 1.5f, area.bottom),
                    4f,
                    4f,
                    barBPaint
                )
            } else {
                val barW = slotW * 0.52f
                val hA = (mA.directHours / maxVal).coerceIn(0.02f, 1f) * area.height()
                val hGlare = (mA.glareHours / maxVal).coerceIn(0f, 1f) * area.height()
                canvas.drawRoundRect(
                    RectF(centerX - barW / 2f, area.bottom - hA, centerX + barW / 2f, area.bottom),
                    5f,
                    5f,
                    barAPaint
                )
                if (hGlare > 2f) {
                    canvas.drawRoundRect(
                        RectF(centerX - barW / 2f, area.bottom - hGlare, centerX + barW / 2f, area.bottom),
                        5f,
                        5f,
                        glarePaint
                    )
                }
            }
            canvas.drawText(mA.monthShort, centerX, area.bottom + 14f, labelPaint)
        }
    }
}
