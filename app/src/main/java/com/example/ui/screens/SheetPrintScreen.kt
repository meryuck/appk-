package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.LabelData
import com.example.domain.PaperConfig
import com.example.domain.PaperOrientation
import com.example.domain.SheetLayoutMetrics
import com.example.engine.AmexPrintHelper
import com.example.engine.LabelRenderer
import com.example.engine.PdfGenerator
import com.example.ui.components.AmexCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.TypeBadge
import com.example.ui.components.WarningBanner
import com.example.ui.components.formatMm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetPrintScreen(
    batch: List<LabelData>,
    paper: PaperConfig,
    showCropGuides: Boolean,
    customLogoUri: String?,
    contact: com.example.domain.CompanyContactInfo,
    logoBitmap: Bitmap?,
    onUpdatePaper: (PaperConfig) -> Unit,
    onSetCropGuides: (Boolean) -> Unit,
    onUpdateCopies: (String, Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearBatch: () -> Unit,
    onPdfSaved: (String?) -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val expanded = remember(batch) { PdfGenerator.expandCopies(batch) }
    val firstLayout = expanded.firstOrNull()?.layout
    val metrics = remember(paper, firstLayout, expanded.size) {
        if (firstLayout == null) SheetLayoutMetrics(0, 0, 0, 0, 0f, 0f)
        else SheetLayoutMetrics.calculate(paper, firstLayout.widthMm, firstLayout.heightMm, expanded.size)
    }

    var pageIndex by remember { mutableIntStateOf(0) }
    val safePageIndex = pageIndex.coerceIn(0, (metrics.totalPages - 1).coerceAtLeast(0))
    var previewZoom by remember { mutableFloatStateOf(1f) }
    var showTestPageInPreview by remember { mutableIntStateOf(0) } // 0 = sheet, 1 = calibration ruler

    val savePdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        PdfGenerator.generateSheetPdf(
                            context = context,
                            labels = batch,
                            paper = paper,
                            customLogoUri = customLogoUri,
                            contact = contact,
                            outputStream = os,
                            showCropGuides = showCropGuides
                        )
                    } ?: Result.failure(IllegalStateException("Impossible d’écrire le fichier PDF."))
                }
                res.onSuccess { pages ->
                    onPdfSaved(uri.toString())
                    onMessage("PDF généré ($pages page(s)) et enregistré avec succès.")
                }.onFailure { err ->
                    onMessage("Échec export PDF : ${err.localizedMessage}")
                }
            }
        }
    }

    val saveTestPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        PdfGenerator.generateCalibrationTestPdf(paper, os)
                    } ?: Result.failure(IllegalStateException("Impossible d’écrire la page de test."))
                }
                res.onSuccess { onMessage("Page de calibration PDF enregistrée.") }
                    .onFailure { onMessage("Erreur : ${it.localizedMessage}") }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Planche A4 & Impression", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (metrics.labelsPerPage > 0)
                                "${metrics.columns} × ${metrics.rows} = ${metrics.labelsPerPage} étiq./page • ${metrics.totalPages} page(s)"
                            else "Lot vide",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("sheet_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    if (batch.isNotEmpty()) {
                        TextButton(onClick = onClearBatch) { Text("Vider") }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                    WarningBanner("Impression physique : sélectionnez obligatoirement « 100 % — Taille réelle » et désactivez « Ajuster à la page ». L’acceptation par Android ne garantit pas la fin de l’impression physique.")
                }
            }

            // Sheet Preview Card
            item {
                AmexCard(
                    modifier = Modifier.widthIn(max = 980.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = showTestPageInPreview == 0,
                                onClick = { showTestPageInPreview = 0 },
                                label = { Text("Planche") }
                            )
                            FilterChip(
                                selected = showTestPageInPreview == 1,
                                onClick = { showTestPageInPreview = 1 },
                                label = { Text("Test 100 mm") }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { previewZoom = (previewZoom - 0.15f).coerceAtLeast(0.5f) }) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "Réduire")
                            }
                            IconButton(onClick = { previewZoom = (previewZoom + 0.15f).coerceAtMost(1f) }) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "Agrandir")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (showTestPageInPreview == 0 && expanded.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Print,
                            title = "Aucune étiquette dans le lot",
                            description = "Ajoutez des étiquettes depuis l’onglet Créer, l’Historique ou un import Excel/CSV."
                        )
                    } else {
                        val ratio = (paper.pageWidthMm / paper.pageHeightMm).coerceIn(0.5f, 2f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(previewZoom)
                                .aspectRatio(ratio)
                                .align(Alignment.CenterHorizontally)
                                .shadow(6.dp, RoundedCornerShape(3.dp))
                                .background(Color.White)
                                .border(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawIntoCanvas { c ->
                                    val rect = RectF(0f, 0f, size.width, size.height)
                                    if (showTestPageInPreview == 1) {
                                        LabelRenderer.drawCalibrationTestPage(c.nativeCanvas, rect, paper)
                                    } else {
                                        LabelRenderer.drawSheetPage(
                                            canvas = c.nativeCanvas,
                                            pageBounds = rect,
                                            paper = paper,
                                            labels = expanded,
                                            pageIndex = safePageIndex,
                                            logoBitmap = logoBitmap,
                                            contact = contact,
                                            showCropGuides = showCropGuides
                                        )
                                    }
                                }
                            }
                        }
                        if (showTestPageInPreview == 0 && metrics.totalPages > 1) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    enabled = safePageIndex > 0,
                                    onClick = { pageIndex = (safePageIndex - 1).coerceAtLeast(0) }
                                ) { Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Page précédente") }
                                Text(
                                    "Page ${safePageIndex + 1} / ${metrics.totalPages}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                IconButton(
                                    enabled = safePageIndex < metrics.totalPages - 1,
                                    onClick = { pageIndex = (safePageIndex + 1).coerceAtMost(metrics.totalPages - 1) }
                                ) { Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Page suivante") }
                            }
                        }
                    }
                }
            }

            // Export / Share / Print Actions
            item {
                AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                    Text("Export PDF & impression Android", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    val printReady = AmexPrintHelper.isPrintServiceAvailable(context)
                    Text(
                        text = if (printReady) "Service d’impression Android disponible (Wi-Fi / réseau compatibles A4)."
                        else "Service d’impression indisponible sur cet appareil — exportez le PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = expanded.isNotEmpty(),
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
                                savePdfLauncher.launch("AMEX_Planche_${stamp}.pdf")
                            },
                            modifier = Modifier.weight(1f).testTag("sheet_export_pdf")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exporter PDF")
                        }
                        Button(
                            enabled = expanded.isNotEmpty() && printReady,
                            onClick = {
                                AmexPrintHelper.printSheet(
                                    context = context,
                                    jobName = "AMEX Planche A4",
                                    labels = batch,
                                    paper = paper,
                                    customLogoUri = customLogoUri,
                                    contact = contact,
                                    showCropGuides = showCropGuides
                                ).onSuccess { onMessage(it) }
                                    .onFailure { onMessage("Erreur impression : ${it.localizedMessage}") }
                            },
                            modifier = Modifier.weight(1f).testTag("sheet_print")
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Imprimer")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = expanded.isNotEmpty(),
                            onClick = {
                                scope.launch {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
                                    val res = withContext(Dispatchers.IO) {
                                        PdfGenerator.writeTempSharePdf(context, "AMEX_Planche_${stamp}.pdf") { os ->
                                            PdfGenerator.generateSheetPdf(context, batch, paper, customLogoUri, contact, os, showCropGuides)
                                        }
                                    }
                                    res.onSuccess { file -> PdfGenerator.sharePdfFile(context, file) }
                                        .onFailure { onMessage("Erreur partage : ${it.localizedMessage}") }
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("sheet_share_pdf")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Partager PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                AmexPrintHelper.printCalibrationPage(context, paper)
                                    .onSuccess { onMessage(it) }
                                    .onFailure { saveTestPdfLauncher.launch("AMEX_Calibration_100mm.pdf") }
                            },
                            modifier = Modifier.weight(1f).testTag("sheet_test_calibration")
                        ) {
                            Icon(Icons.Rounded.SquareFoot, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Page test mm")
                        }
                    }
                }
            }

            // Paper & Offsets Configuration
            item {
                AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                    Text("Papier, marges et décalage imprimante", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaperOrientation.entries.forEach { orient ->
                            FilterChip(
                                selected = paper.orientation == orient,
                                onClick = { onUpdatePaper(paper.copy(orientation = orient)) },
                                label = { Text("A4 ${orient.displayName}") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Repères de découpe fins", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = showCropGuides, onCheckedChange = onSetCropGuides)
                    }
                    MiniSlider("Marge haut/bas", "${formatMm(paper.marginTopMm)} mm", paper.marginTopMm, 0f..30f) {
                        onUpdatePaper(paper.copy(marginTopMm = it, marginBottomMm = it))
                    }
                    MiniSlider("Marge gauche/droite", "${formatMm(paper.marginLeftMm)} mm", paper.marginLeftMm, 0f..30f) {
                        onUpdatePaper(paper.copy(marginLeftMm = it, marginRightMm = it))
                    }
                    MiniSlider("Espacement H", "${formatMm(paper.spacingHorizontalMm)} mm", paper.spacingHorizontalMm, 0f..15f) {
                        onUpdatePaper(paper.copy(spacingHorizontalMm = it))
                    }
                    MiniSlider("Espacement V", "${formatMm(paper.spacingVerticalMm)} mm", paper.spacingVerticalMm, 0f..15f) {
                        onUpdatePaper(paper.copy(spacingVerticalMm = it))
                    }
                    MiniSlider("Décalage imprimante X", "${formatMm(paper.printerOffsetXMm)} mm", paper.printerOffsetXMm, -15f..15f) {
                        onUpdatePaper(paper.copy(printerOffsetXMm = it))
                    }
                    MiniSlider("Décalage imprimante Y", "${formatMm(paper.printerOffsetYMm)} mm", paper.printerOffsetYMm, -15f..15f) {
                        onUpdatePaper(paper.copy(printerOffsetYMm = it))
                    }
                }
            }

            // Batch Queue List
            if (batch.isNotEmpty()) {
                item {
                    Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                        Text("Contenu du lot (${expanded.size} étiquette(s) au total)", style = MaterialTheme.typography.titleMedium)
                    }
                }
                itemsIndexed(batch, key = { _, item -> item.id }) { idx, item ->
                    Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                        AmexCard(contentPadding = 12) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TypeBadge(item.type)
                                        Text("${formatMm(item.layout.widthMm)}×${formatMm(item.layout.heightMm)} mm", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        item.designation.ifBlank { "Sans désignation" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "Éch. : ${item.dueDate} • ${item.copies} copie(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onUpdateCopies(item.id, item.copies - 1) }) { Text("−") }
                                    IconButton(onClick = { onUpdateCopies(item.id, item.copies + 1) }) { Text("+") }
                                    IconButton(enabled = idx > 0, onClick = { onMoveItem(idx, -1) }) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Monter", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(enabled = idx < batch.lastIndex, onClick = { onMoveItem(idx, 1) }) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Descendre", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onRemoveItem(item.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Retirer", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MiniSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}
