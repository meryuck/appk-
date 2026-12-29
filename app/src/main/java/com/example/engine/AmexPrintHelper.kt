package com.example.engine

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.domain.LabelData
import com.example.domain.PaperConfig
import com.example.domain.PaperOrientation
import java.io.FileOutputStream

object AmexPrintHelper {

    fun isPrintServiceAvailable(context: Context): Boolean {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        return pm != null
    }

    /**
     * Sends a PDF sheet directly to the Android native Print Framework with NO_MARGINS
     * and ISO A4 (or custom) dimensions to preserve 100% Actual Size layout.
     * Note: returning true means Android accepted the print request (NOT that physical printing completed).
     */
    fun printSheet(
        context: Context,
        jobName: String,
        labels: List<LabelData>,
        paper: PaperConfig,
        customLogoUri: String?,
        contact: com.example.domain.CompanyContactInfo = com.example.domain.CompanyContactInfo(),
        showCropGuides: Boolean = true
    ): Result<String> {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return Result.failure(IllegalStateException("Service d’impression Android indisponible sur cet appareil."))

        val mediaSize = buildMediaSize(paper)
        val attributes = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()

        val adapter = object : PrintDocumentAdapter() {
            private var totalPages = 1

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val expanded = PdfGenerator.expandCopies(labels)
                val first = expanded.firstOrNull()
                totalPages = if (first != null) {
                    com.example.domain.SheetLayoutMetrics.calculate(
                        paper,
                        first.layout.widthMm,
                        first.layout.heightMm,
                        expanded.size
                    ).totalPages.coerceAtLeast(1)
                } else 1

                val info = PrintDocumentInfo.Builder(jobName.ifBlank { "AMEX_Etiquettes.pdf" })
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(totalPages)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { os ->
                        PdfGenerator.generateSheetPdf(
                            context = context,
                            labels = labels,
                            paper = paper,
                            customLogoUri = customLogoUri,
                            contact = contact,
                            outputStream = os,
                            showCropGuides = showCropGuides
                        ).getOrThrow()
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage ?: "Erreur d’impression PDF.")
                }
            }
        }

        return try {
            printManager.print(jobName, adapter, attributes)
            Result.success(
                "Tâche transmise au service d’impression Android. Vérifiez « 100 % — Taille réelle » avant de lancer l’impression physique."
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun printCalibrationPage(
        context: Context,
        paper: PaperConfig
    ): Result<String> {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return Result.failure(IllegalStateException("Service d’impression Android indisponible sur cet appareil."))

        val attributes = PrintAttributes.Builder()
            .setMediaSize(buildMediaSize(paper))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                val info = PrintDocumentInfo.Builder("AMEX_Test_Calibration.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileOutputStream(destination.fileDescriptor).use { os ->
                        PdfGenerator.generateCalibrationTestPdf(paper, os).getOrThrow()
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage ?: "Erreur de génération de la page de test.")
                }
            }
        }

        return try {
            printManager.print("AMEX Page de Calibration A4", adapter, attributes)
            Result.success(
                "Page de calibration transmise au service d’impression. Mesurez les repères de 100 mm après impression."
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildMediaSize(paper: PaperConfig): PrintAttributes.MediaSize {
        return if (paper.name.equals("A4", ignoreCase = true)) {
            if (paper.orientation == PaperOrientation.PORTRAIT) {
                PrintAttributes.MediaSize.ISO_A4
            } else {
                PrintAttributes.MediaSize.ISO_A4.asLandscape()
            }
        } else {
            val wMils = ((paper.pageWidthMm / 25.4f) * 1000f).toInt().coerceAtLeast(1000)
            val hMils = ((paper.pageHeightMm / 25.4f) * 1000f).toInt().coerceAtLeast(1000)
            PrintAttributes.MediaSize("AMEX_CUSTOM", "AMEX Personnalisé", wMils, hMils)
        }
    }
}
