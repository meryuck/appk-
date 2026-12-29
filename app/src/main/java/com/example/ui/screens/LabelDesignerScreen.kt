package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CalibrationStatus
import com.example.domain.LabelData
import com.example.domain.LabelFontFamily
import com.example.domain.LabelLayoutConfig
import com.example.domain.LabelTextAlign
import com.example.domain.LabelType
import com.example.domain.QualificationStatus
import com.example.engine.LabelRenderer
import com.example.ui.DesignerState
import com.example.ui.components.AmexCard
import com.example.ui.components.formatMm

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LabelDesignerScreen(
    designerState: DesignerState,
    sampleData: LabelData,
    logoBitmap: Bitmap?,
    contact: com.example.domain.CompanyContactInfo,
    onUpdateLayout: ((LabelLayoutConfig) -> LabelLayoutConfig) -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onSaveAsTemplate: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val layout = designerState.layout
    var zoomFactor by remember { mutableFloatStateOf(1f) }
    var dragTarget by remember { mutableStateOf("TEXT") } // TEXT or LOGO
    var showSaveDialog by remember { mutableStateOf(false) }
    var newTemplateName by remember { mutableStateOf("${designerState.labelType.displayName} ${formatMm(layout.widthMm)}×${formatMm(layout.heightMm)}") }

    val previewLabel = remember(layout, sampleData, designerState.labelType) {
        sampleData.copy(
            type = designerState.labelType,
            layout = layout
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Éditeur visuel", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${formatMm(layout.widthMm)} × ${formatMm(layout.heightMm)} mm • ${layout.stylePreset.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("designer_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    IconButton(onClick = onReset, modifier = Modifier.testTag("designer_reset")) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Réinitialiser")
                    }
                    IconButton(onClick = { showSaveDialog = true }, modifier = Modifier.testTag("designer_save_template")) {
                        Icon(Icons.Rounded.SaveAs, contentDescription = "Enregistrer comme modèle")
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
            // Interactive Draggable Live Preview
            item {
                AmexCard(
                    modifier = Modifier.widthIn(max = 920.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = dragTarget == "TEXT",
                                onClick = { dragTarget = "TEXT" },
                                label = { Text("Glisser texte") }
                            )
                            FilterChip(
                                selected = dragTarget == "LOGO",
                                onClick = { dragTarget = "LOGO" },
                                label = { Text("Glisser logo") }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { zoomFactor = (zoomFactor - 0.15f).coerceAtLeast(0.65f) }) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "Dézoomer")
                            }
                            Text("${(zoomFactor * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            IconButton(onClick = { zoomFactor = (zoomFactor + 0.15f).coerceAtMost(1.3f) }) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoomer")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val ratio = (layout.widthMm / layout.heightMm.coerceAtLeast(6f)).coerceIn(0.6f, 6f)
                    val isClassic = layout.stylePreset == com.example.domain.LabelStylePreset.AMEX_CLASSIC
                    val shape = if (isClassic) RoundedCornerShape(14.dp) else RoundedCornerShape(4.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(zoomFactor.coerceIn(0.6f, 1f))
                            .aspectRatio(ratio)
                            .align(Alignment.CenterHorizontally)
                            .shadow(5.dp, shape)
                            .clip(shape)
                            .background(Color.White)
                            .pointerInput(dragTarget) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val dx = dragAmount.x / size.width.coerceAtLeast(1)
                                    val dy = dragAmount.y / size.height.coerceAtLeast(1)
                                    onUpdateLayout { cur ->
                                        if (dragTarget == "LOGO") {
                                            cur.copy(
                                                logoPosXFraction = (cur.logoPosXFraction + dx).coerceIn(0f, 0.85f),
                                                logoPosYFraction = (cur.logoPosYFraction + dy).coerceIn(-0.2f, 0.7f)
                                            )
                                        } else {
                                            cur.copy(
                                                textBlockOffsetXFraction = (cur.textBlockOffsetXFraction + dx).coerceIn(-0.35f, 0.35f),
                                                textBlockOffsetYFraction = (cur.textBlockOffsetYFraction + dy).coerceIn(-0.35f, 0.35f)
                                            )
                                        }
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawIntoCanvas { c ->
                                LabelRenderer.drawLabel(
                                    canvas = c.nativeCanvas,
                                    bounds = RectF(0f, 0f, size.width, size.height),
                                    label = previewLabel,
                                    logoBitmap = logoBitmap,
                                    contact = contact,
                                    showGuideOutline = true
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    // Precise Nudge Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ajustement fin :", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { nudge(dragTarget, -0.025f, 0f, onUpdateLayout) }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Gauche")
                        }
                        IconButton(onClick = { nudge(dragTarget, 0f, -0.025f, onUpdateLayout) }) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Haut")
                        }
                        IconButton(onClick = { nudge(dragTarget, 0f, 0.025f, onUpdateLayout) }) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bas")
                        }
                        IconButton(onClick = { nudge(dragTarget, 0.025f, 0f, onUpdateLayout) }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Droite")
                        }
                    }
                }
            }

            // Style Preset Selector (Classique AMEX / Moderne)
            item {
                AmexCard(modifier = Modifier.widthIn(max = 920.dp)) {
                    Text("Style d’étiquette", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.example.domain.LabelStylePreset.entries.forEach { st ->
                            FilterChip(
                                selected = layout.stylePreset == st,
                                onClick = { onUpdateLayout { it.copy(stylePreset = st) } },
                                label = { Text(st.displayName) }
                            )
                        }
                    }
                    if (layout.stylePreset == com.example.domain.LabelStylePreset.AMEX_CLASSIC) {
                        Spacer(Modifier.height(6.dp))
                        SwitchRow("Bloc coordonnées (Site, Tél, Email)", layout.showContactBlock) { v ->
                            onUpdateLayout { it.copy(showContactBlock = v) }
                        }
                        SwitchRow("Lignes en pointillés (manuscrit)", layout.showDottedLeaders) { v ->
                            onUpdateLayout { it.copy(showDottedLeaders = v) }
                        }
                        LabeledSlider("Arrondi des coins", "${formatMm(layout.cornerRadiusMm)} mm", layout.cornerRadiusMm, 0f..8f) { v ->
                            onUpdateLayout { it.copy(cornerRadiusMm = v) }
                        }
                        LabeledSlider("Épaisseur bordure", "${formatMm(layout.borderWidthMm)} mm", layout.borderWidthMm, 0.2f..1.5f) { v ->
                            onUpdateLayout { it.copy(borderWidthMm = v) }
                        }
                    }
                }
            }

            // Dimensions & Margins
            item {
                AmexCard(modifier = Modifier.widthIn(max = 920.dp)) {
                    Text("Dimensions & marges internes", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    LabeledSlider("Largeur", "${formatMm(layout.widthMm)} mm", layout.widthMm, 20f..120f) { v ->
                        onUpdateLayout { it.copy(widthMm = v) }
                    }
                    LabeledSlider("Hauteur", "${formatMm(layout.heightMm)} mm", layout.heightMm, 10f..80f) { v ->
                        onUpdateLayout { it.copy(heightMm = v) }
                    }
                    LabeledSlider("Marge H/B", "${formatMm(layout.marginTopMm)} mm", layout.marginTopMm, 0.4f..6f) { v ->
                        onUpdateLayout { it.copy(marginTopMm = v, marginBottomMm = v) }
                    }
                    LabeledSlider("Marge G/D", "${formatMm(layout.marginLeftMm)} mm", layout.marginLeftMm, 0.4f..6f) { v ->
                        onUpdateLayout { it.copy(marginLeftMm = v, marginRightMm = v) }
                    }
                }
            }

            // Logo, Border & Accent
            item {
                AmexCard(modifier = Modifier.widthIn(max = 920.dp)) {
                    Text("Logo & bordure", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    SwitchRow("Afficher le logo AMEX", layout.showLogo) { v ->
                        onUpdateLayout { it.copy(showLogo = v) }
                    }
                    if (layout.showLogo) {
                        LabeledSlider("Taille du logo", "${formatMm(layout.logoSizeMm)} mm", layout.logoSizeMm, 3f..28f) { v ->
                            onUpdateLayout { it.copy(logoSizeMm = v) }
                        }
                    }
                    SwitchRow("Bordure visible", layout.showBorder) { v ->
                        onUpdateLayout { it.copy(showBorder = v) }
                    }
                    SwitchRow("Bande latérale de couleur", layout.showAccentBar) { v ->
                        onUpdateLayout { it.copy(showAccentBar = v) }
                    }
                }
            }

            // Typography Controls
            item {
                AmexCard(modifier = Modifier.widthIn(max = 920.dp)) {
                    Text("Typographie & alignement", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Police", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LabelFontFamily.entries.forEach { fam ->
                            FilterChip(
                                selected = layout.fontFamily == fam,
                                onClick = { onUpdateLayout { it.copy(fontFamily = fam) } },
                                label = { Text(fam.displayName) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Alignement", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LabelTextAlign.entries.forEach { align ->
                            FilterChip(
                                selected = layout.textAlign == align,
                                onClick = { onUpdateLayout { it.copy(textAlign = align) } },
                                label = { Text(align.displayName) }
                            )
                        }
                    }
                    LabeledSlider("Taille de base", "${formatMm(layout.baseFontSizePt)} pt", layout.baseFontSizePt, 3f..12f) { v ->
                        onUpdateLayout { it.copy(baseFontSizePt = v) }
                    }
                    LabeledSlider("Interligne", String.format(java.util.Locale.FRANCE, "%.2f", layout.lineSpacingFactor), layout.lineSpacingFactor, 0.9f..1.8f) { v ->
                        onUpdateLayout { it.copy(lineSpacingFactor = v) }
                    }
                }
            }

            // Fields Visibility, Order, Captions & Bold
            item {
                AmexCard(modifier = Modifier.widthIn(max = 920.dp)) {
                    Text("Champs, légendes et ordre", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    val ordered = layout.fields.sortedBy { it.order }
                    ordered.forEachIndexed { idx, f ->
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Switch(
                                        checked = f.visible,
                                        onCheckedChange = { vis ->
                                            onUpdateLayout { cur ->
                                                cur.copy(fields = cur.fields.map { if (it.key == f.key) it.copy(visible = vis) else it })
                                            }
                                        }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(f.key.displayName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                }
                                Row {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = { swapFieldOrder(idx, -1, onUpdateLayout) }
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Monter")
                                    }
                                    IconButton(
                                        enabled = idx < ordered.lastIndex,
                                        onClick = { swapFieldOrder(idx, 1, onUpdateLayout) }
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Descendre")
                                    }
                                }
                            }
                            if (f.visible) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = f.caption,
                                        onValueChange = { cap ->
                                            onUpdateLayout { cur ->
                                                cur.copy(fields = cur.fields.map { if (it.key == f.key) it.copy(caption = cap) else it })
                                            }
                                        },
                                        label = { Text("Légende") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = f.bold,
                                        onClick = {
                                            onUpdateLayout { cur ->
                                                cur.copy(fields = cur.fields.map { if (it.key == f.key) it.copy(bold = !it.bold) else it })
                                            }
                                        },
                                        label = { Text("Gras") }
                                    )
                                }
                            }
                        }
                        if (idx < ordered.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            // Bottom Apply / Save Bar
            item {
                Row(
                    modifier = Modifier.widthIn(max = 920.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showSaveDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.SaveAs, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enregistrer modèle")
                    }
                    Button(
                        onClick = onApply,
                        modifier = Modifier.weight(1f).testTag("designer_apply")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (designerState.returnToCreator) "Appliquer" else "Mettre à jour")
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Enregistrer comme modèle") },
            text = {
                OutlinedTextField(
                    value = newTemplateName,
                    onValueChange = { newTemplateName = it },
                    label = { Text("Nom du modèle personnalisé") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveAsTemplate(newTemplateName)
                    showSaveDialog = false
                }) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Annuler") }
            }
        )
    }
}

private fun nudge(
    target: String,
    dx: Float,
    dy: Float,
    onUpdateLayout: ((LabelLayoutConfig) -> LabelLayoutConfig) -> Unit
) {
    onUpdateLayout { cur ->
        if (target == "LOGO") {
            cur.copy(
                logoPosXFraction = (cur.logoPosXFraction + dx).coerceIn(0f, 0.85f),
                logoPosYFraction = (cur.logoPosYFraction + dy).coerceIn(-0.2f, 0.7f)
            )
        } else {
            cur.copy(
                textBlockOffsetXFraction = (cur.textBlockOffsetXFraction + dx).coerceIn(-0.35f, 0.35f),
                textBlockOffsetYFraction = (cur.textBlockOffsetYFraction + dy).coerceIn(-0.35f, 0.35f)
            )
        }
    }
}

private fun swapFieldOrder(
    index: Int,
    delta: Int,
    onUpdateLayout: ((LabelLayoutConfig) -> LabelLayoutConfig) -> Unit
) {
    onUpdateLayout { cur ->
        val sorted = cur.fields.sortedBy { it.order }.toMutableList()
        val target = index + delta
        if (target !in sorted.indices) return@onUpdateLayout cur
        val tmp = sorted[index]
        sorted[index] = sorted[target]
        sorted[target] = tmp
        cur.copy(fields = sorted.mapIndexed { i, item -> item.copy(order = i) })
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
