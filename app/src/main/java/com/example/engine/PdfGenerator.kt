package com.example.engine

import android.content.Context
import android.content.Intent
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.domain.LabelData
import com.example.domain.PaperConfig
import com.example.domain.SheetLayoutMetrics
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.roundToInt

object PdfGenerator {

    private fun mmToPt(mm: Float): Int = (mm * LabelRenderer.PT_PER_MM).roundToInt().coerceAtLeast(1)

    /**
     * Generates a physical-scale multi-page PDF document containing all expanded label copies.
     */
    fun generateSheetPdf(
        context: Context,
        labels: List<LabelData>,
        paper: PaperConfig,
        customLogoUri: String?,
        contact: com.example.domain.CompanyContactInfo = com.example.domain.CompanyContactInfo(),
        outputStream: OutputStream,
        showCropGuides: Boolean = true
    ): Result<Int> {
        return try {
            val expanded = expandCopies(labels)
            if (expanded.isEmpty()) {
                return Result.failure(IllegalArgumentException("Aucune étiquette à exporter."))
            }
            val first = expanded.first()
            val metrics = SheetLayoutMetrics.calculate(paper, first.layout.widthMm, first.layout.heightMm, expanded.size)
            if (metrics.labelsPerPage <= 0) {
                return Result.failure(IllegalArgumentException("Les dimensions d’étiquette dépassent la zone imprimable du papier."))
            }

            val logo = LabelRenderer.loadLogoBitmap(context, customLogoUri)
            val pageW = mmToPt(paper.pageWidthMm)
            val pageH = mmToPt(paper.pageHeightMm)
            val doc = PdfDocument()

            for (pageIndex in 0 until metrics.totalPages) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIndex + 1).create()
                val page = doc.startPage(pageInfo)
                LabelRenderer.drawSheetPage(
                    canvas = page.canvas,
                    pageBounds = RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()),
                    paper = paper,
                    labels = expanded,
                    pageIndex = pageIndex,
                    logoBitmap = logo,
                    contact = contact,
                    showCropGuides = showCropGuides
                )
                doc.finishPage(page)
            }

            doc.writeTo(outputStream)
            doc.close()
            Result.success(metrics.totalPages)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Generates a single exact-size PDF whose page matches the label physical dimensions in mm.
     */
    fun generateSingleLabelPdf(
        context: Context,
        label: LabelData,
        customLogoUri: String?,
        contact: com.example.domain.CompanyContactInfo = com.example.domain.CompanyContactInfo(),
        outputStream: OutputStream
    ): Result<Int> {
        return try {
            val logo = LabelRenderer.loadLogoBitmap(context, customLogoUri)
            val pageW = mmToPt(label.layout.widthMm)
            val pageH = mmToPt(label.layout.heightMm)
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
            val page = doc.startPage(pageInfo)
            LabelRenderer.drawLabel(
                canvas = page.canvas,
                bounds = RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()),
                label = label,
                logoBitmap = logo,
                contact = contact,
                showGuideOutline = false
            )
            doc.finishPage(page)
            doc.writeTo(outputStream)
            doc.close()
            Result.success(1)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Generates the A4 physical-scale calibration / ruler test PDF.
     */
    fun generateCalibrationTestPdf(
        paper: PaperConfig,
        outputStream: OutputStream
    ): Result<Int> {
        return try {
            val pageW = mmToPt(paper.pageWidthMm)
            val pageH = mmToPt(paper.pageHeightMm)
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
            val page = doc.startPage(pageInfo)
            LabelRenderer.drawCalibrationTestPage(
                canvas = page.canvas,
                pageBounds = RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()),
                paper = paper
            )
            doc.finishPage(page)
            doc.writeTo(outputStream)
            doc.close()
            Result.success(1)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun writeTempSharePdf(
        context: Context,
        fileName: String,
        writer: (OutputStream) -> Result<Int>
    ): Result<File> {
        return try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = fileName.replace(Regex("""[^a-zA-Z0-9._-]"""), "_").let {
                if (it.lowercase().endsWith(".pdf")) it else "$it.pdf"
            }
            val file = File(dir, safeName)
            FileOutputStream(file).use { os ->
                writer(os).getOrThrow()
            }
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sharePdfFile(context: Context, pdfFile: File, title: String = "Partager le PDF AMEX") {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, pdfFile.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun expandCopies(labels: List<LabelData>): List<LabelData> =
        labels.flatMap { item -> List(item.copies.coerceIn(1, 500)) { item } }
}
