package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.EquipmentEntity
import com.example.data.LabelTemplateEntity
import com.example.domain.CalibrationStatus
import com.example.domain.DateCalculator
import com.example.domain.DateMode
import com.example.domain.DurationUnit
import com.example.domain.LabelData
import com.example.domain.LabelType
import com.example.domain.PRESET_LABEL_SIZES
import com.example.domain.QualificationStatus
import com.example.ui.components.AmexCard
import com.example.ui.components.LabelPreviewBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.WarningBanner
import com.example.ui.components.formatMm
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusPass

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelCreatorScreen(
    draft: LabelData,
    logoBitmap: Bitmap?,
    contact: com.example.domain.CompanyContactInfo,
    equipmentList: List<EquipmentEntity>,
    templates: List<LabelTemplateEntity>,
    isWideScreen: Boolean,
    onSwitchType: (LabelType) -> Unit,
    onUpdateDraft: ((LabelData) -> LabelData) -> Unit,
    onApplyTemplate: (LabelTemplateEntity) -> Unit,
    onApplyEquipment: (EquipmentEntity) -> Unit,
    onApplyDimensions: (Float, Float) -> Unit,
    onOpenDesigner: () -> Unit,
    onSaveHistoryOnly: () -> Unit,
    onAddToBatchAndOpenSheet: () -> Unit
) {
    var showEquipmentPicker by remember { mutableStateOf(false) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var customWidthText by remember(draft.layout.widthMm) { mutableStateOf(formatMm(draft.layout.widthMm).replace(",", ".")) }
    var customHeightText by remember(draft.layout.heightMm) { mutableStateOf(formatMm(draft.layout.heightMm).replace(",", ".")) }
    var showCustomDims by remember { mutableStateOf(false) }

    val realDateValid = draft.realizationDate.isBlank() || DateCalculator.isValidDate(draft.realizationDate)
    val dueDateValid = draft.dueDate.isBlank() || DateCalculator.isValidDate(draft.dueDate)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                SectionHeader(
                    title = "Créer une étiquette",
                    subtitle = "Modèle officiel AMEX • Aperçu identique au PDF"
                )
            }
        }

        // Category Switch (Étalonnage / Qualification)
        item {
            Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    LabelType.entries.forEachIndexed { idx, type ->
                        SegmentedButton(
                            selected = draft.type == type,
                            onClick = { onSwitchType(type) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = LabelType.entries.size),
                            modifier = Modifier.testTag("type_toggle_${type.name.lowercase()}"),
                            icon = {
                                Icon(
                                    imageVector = if (type == LabelType.CALIBRATION) Icons.Rounded.Straighten else Icons.Rounded.Verified,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text(type.displayName)
                        }
                    }
                }
            }
        }

        // Live WYSIWYG Preview Card
        item {
            AmexCard(
                modifier = Modifier.widthIn(max = 980.dp),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                contentPadding = 16
            ) {
                LabelPreviewBox(
                    label = draft,
                    logoBitmap = logoBitmap,
                    contact = contact,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showTemplatePicker = true },
                        modifier = Modifier.weight(1f).testTag("creator_pick_template")
                    ) {
                        Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Modèle")
                    }
                    OutlinedButton(
                        onClick = onOpenDesigner,
                        modifier = Modifier.weight(1f).testTag("creator_open_designer")
                    ) {
                        Icon(Icons.Rounded.DesignServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Éditeur visuel")
                    }
                }
            }
        }

        // Dimensions Card
        item {
            AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                Text("Dimensions physiques", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PRESET_LABEL_SIZES.forEach { preset ->
                        val isSelected = !showCustomDims &&
                            draft.layout.widthMm == preset.widthMm &&
                            draft.layout.heightMm == preset.heightMm
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                showCustomDims = false
                                onApplyDimensions(preset.widthMm, preset.heightMm)
                            },
                            label = { Text(preset.label) }
                        )
                    }
                    FilterChip(
                        selected = showCustomDims,
                        onClick = { showCustomDims = !showCustomDims },
                        label = { Text("Personnalisée") }
                    )
                }
                if (showCustomDims) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customWidthText,
                            onValueChange = { customWidthText = it },
                            label = { Text("Largeur (mm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("custom_width_input")
                        )
                        OutlinedTextField(
                            value = customHeightText,
                            onValueChange = { customHeightText = it },
                            label = { Text("Hauteur (mm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("custom_height_input")
                        )
                        Button(
                            onClick = {
                                val w = customWidthText.replace(",", ".").toFloatOrNull()
                                val h = customHeightText.replace(",", ".").toFloatOrNull()
                                if (w != null && h != null && w >= 15f && h >= 8f) {
                                    onApplyDimensions(w, h)
                                }
                            },
                            modifier = Modifier.testTag("apply_custom_dims")
                        ) {
                            Text("OK")
                        }
                    }
                }
            }
        }

        // Equipment Information Form
        item {
            AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (draft.type == LabelType.CALIBRATION) "Informations instrument" else "Informations équipement",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(
                        onClick = { showEquipmentPicker = true },
                        modifier = Modifier.testTag("creator_pick_equipment")
                    ) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Depuis la base")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draft.designation,
                    onValueChange = { v -> onUpdateDraft { it.copy(designation = v) } },
                    label = {
                        Text(
                            if (draft.type == LabelType.CALIBRATION) "Désignation de l’instrument *"
                            else "Désignation de l’équipement *"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("creator_designation_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draft.serialNumber,
                        onValueChange = { v -> onUpdateDraft { it.copy(serialNumber = v) } },
                        label = { Text("Numéro de série") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("creator_serial_input")
                    )
                    OutlinedTextField(
                        value = draft.internalCode,
                        onValueChange = { v -> onUpdateDraft { it.copy(internalCode = v) } },
                        label = { Text("Code interne") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("creator_code_input")
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft.referenceNumber,
                    onValueChange = { v -> onUpdateDraft { it.copy(referenceNumber = v) } },
                    label = {
                        Text(
                            if (draft.type == LabelType.CALIBRATION) "N° certificat d’étalonnage"
                            else "N° rapport de qualification"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("creator_reference_input")
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (draft.type == LabelType.CALIBRATION) "Résultat" else "Statut",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (draft.type == LabelType.CALIBRATION) {
                        CalibrationStatus.entries.forEach { st ->
                            val selected = draft.statusText == st.displayName
                            val color = if (st.isPass) StatusPass else StatusFail
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateDraft { it.copy(statusText = st.displayName, isPass = st.isPass) } },
                                label = { Text(st.displayName, color = if (selected) color else MaterialTheme.colorScheme.onSurface) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("status_${st.name.lowercase()}")
                            )
                        }
                    } else {
                        QualificationStatus.entries.forEach { st ->
                            val selected = draft.statusText == st.displayName
                            val color = if (st.isPass) StatusPass else StatusFail
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateDraft { it.copy(statusText = st.displayName, isPass = st.isPass) } },
                                label = { Text(st.displayName, color = if (selected) color else MaterialTheme.colorScheme.onSurface) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("status_${st.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Date Management Card
        item {
            AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Gestion des dates (JJ/MM/AAAA)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DateMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = draft.dateMode == mode,
                            onClick = {
                                onUpdateDraft { cur ->
                                    if (mode == DateMode.AUTO) {
                                        val calc = DateCalculator.calculateDueDate(cur.realizationDate, cur.validityValue, cur.validityUnit)
                                        cur.copy(dateMode = mode, manualOverride = false, dueDate = calc ?: cur.dueDate)
                                    } else {
                                        cur.copy(dateMode = mode)
                                    }
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = DateMode.entries.size)
                        ) {
                            Text(mode.displayName)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = draft.realizationDate,
                    onValueChange = { v ->
                        onUpdateDraft { cur ->
                            val nextDue = if (cur.dateMode == DateMode.AUTO && !cur.manualOverride) {
                                DateCalculator.calculateDueDate(v, cur.validityValue, cur.validityUnit) ?: cur.dueDate
                            } else cur.dueDate
                            cur.copy(realizationDate = v, dueDate = nextDue)
                        }
                    },
                    label = {
                        Text(
                            if (draft.type == LabelType.CALIBRATION) "Date d’étalonnage"
                            else "Date de qualification"
                        )
                    },
                    isError = !realDateValid,
                    supportingText = if (!realDateValid) {
                        { Text("Format requis : JJ/MM/AAAA (ex. 29/02/2024)") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("creator_realization_date")
                )

                if (draft.dateMode == DateMode.AUTO) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draft.validityValue.toString(),
                            onValueChange = { txt ->
                                val parsed = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 3650) ?: 1
                                onUpdateDraft { cur ->
                                    val calc = DateCalculator.calculateDueDate(cur.realizationDate, parsed, cur.validityUnit)
                                    cur.copy(
                                        validityValue = parsed,
                                        manualOverride = false,
                                        dueDate = calc ?: cur.dueDate
                                    )
                                }
                            },
                            label = { Text("Durée") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(96.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DurationUnit.entries.forEach { unit ->
                                FilterChip(
                                    selected = draft.validityUnit == unit,
                                    onClick = {
                                        onUpdateDraft { cur ->
                                            val calc = DateCalculator.calculateDueDate(cur.realizationDate, cur.validityValue, unit)
                                            cur.copy(
                                                validityUnit = unit,
                                                manualOverride = false,
                                                dueDate = calc ?: cur.dueDate
                                            )
                                        }
                                    },
                                    label = { Text(unit.displayName) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    // Quick metrology validity shortcuts
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Triple("30 j", 30, DurationUnit.DAYS),
                            Triple("3 mois", 3, DurationUnit.MONTHS),
                            Triple("6 mois", 6, DurationUnit.MONTHS),
                            Triple("1 an", 1, DurationUnit.YEARS),
                            Triple("2 ans", 2, DurationUnit.YEARS)
                        ).forEach { (label, valNum, u) ->
                            FilterChip(
                                selected = draft.validityValue == valNum && draft.validityUnit == u && !draft.manualOverride,
                                onClick = {
                                    onUpdateDraft { cur ->
                                        val calc = DateCalculator.calculateDueDate(cur.realizationDate, valNum, u)
                                        cur.copy(
                                            validityValue = valNum,
                                            validityUnit = u,
                                            manualOverride = false,
                                            dueDate = calc ?: cur.dueDate
                                        )
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft.dueDate,
                    onValueChange = { v ->
                        onUpdateDraft { cur ->
                            cur.copy(
                                dueDate = v,
                                manualOverride = cur.dateMode == DateMode.AUTO
                            )
                        }
                    },
                    label = {
                        Text(
                            if (draft.type == LabelType.CALIBRATION) "Prochain étalonnage"
                            else "Prochaine qualification"
                        )
                    },
                    trailingIcon = {
                        if (draft.dateMode == DateMode.AUTO && draft.manualOverride) {
                            TextButton(onClick = {
                                onUpdateDraft { cur ->
                                    val calc = DateCalculator.calculateDueDate(cur.realizationDate, cur.validityValue, cur.validityUnit)
                                    cur.copy(dueDate = calc ?: cur.dueDate, manualOverride = false)
                                }
                            }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Recalculer", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    isError = !dueDateValid,
                    supportingText = {
                        Text(
                            when {
                                !dueDateValid -> "Date invalide (format JJ/MM/AAAA)."
                                draft.dateMode == DateMode.AUTO && draft.manualOverride -> "Date modifiée manuellement (calcul conservé : ${draft.validityValue} ${draft.validityUnit.displayName.lowercase()})."
                                else -> "Calcul sécurisé : années bissextiles et fins de mois gérées."
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("creator_due_date")
                )
            }
        }

        // Copies + Primary Actions
        item {
            AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Nombre d’exemplaires", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onUpdateDraft { it.copy(copies = (it.copies - 1).coerceAtLeast(1)) } }) { Text("−") }
                        Text("${draft.copies}", style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(onClick = { onUpdateDraft { it.copy(copies = (it.copies + 1).coerceAtMost(200)) } }) { Text("+") }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onSaveHistoryOnly,
                        modifier = Modifier.weight(1f).testTag("creator_save_history")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enregistrer")
                    }
                    Button(
                        onClick = onAddToBatchAndOpenSheet,
                        modifier = Modifier.weight(1.4f).testTag("creator_add_to_a4"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ajouter au lot A4")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showEquipmentPicker) {
        AlertDialog(
            onDismissRequest = { showEquipmentPicker = false },
            title = { Text("Sélectionner un équipement") },
            text = {
                if (equipmentList.isEmpty()) {
                    Text("Aucun équipement enregistré dans la base locale. Ajoutez-en depuis l’onglet Équipements ou importez un fichier Excel/CSV.")
                } else {
                    LazyColumn(modifier = Modifier.height(280.dp)) {
                        items(equipmentList, key = { it.id }) { eq ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onApplyEquipment(eq)
                                        showEquipmentPicker = false
                                    }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(eq.designation, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "S/N: ${eq.serialNumber.ifBlank { "—" }} • Code: ${eq.internalCode.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEquipmentPicker = false }) { Text("Fermer") }
            }
        )
    }

    if (showTemplatePicker) {
        AlertDialog(
            onDismissRequest = { showTemplatePicker = false },
            title = { Text("Choisir un modèle") },
            text = {
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    items(templates, key = { it.id }) { tpl ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onApplyTemplate(tpl)
                                    showTemplatePicker = false
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(tpl.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${LabelType.fromName(tpl.type).displayName} • ${formatMm(tpl.widthMm)} × ${formatMm(tpl.heightMm)} mm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider()
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplatePicker = false }) { Text("Fermer") }
            }
        )
    }
}
