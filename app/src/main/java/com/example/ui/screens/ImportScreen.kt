package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ImportTargetField
import com.example.domain.LabelType
import com.example.engine.SpreadsheetImporter
import com.example.ui.ImportWizardState
import com.example.ui.components.AmexCard
import com.example.ui.components.WarningBanner
import com.example.ui.theme.StatusFail
import com.example.ui.theme.StatusWarn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ImportScreen(
    state: ImportWizardState,
    onSetTargetType: (LabelType) -> Unit,
    onPickFile: (Uri) -> Unit,
    onSelectSheet: (Int) -> Unit,
    onUpdateMapping: (Int, ImportTargetField) -> Unit,
    onToggleRow: (Int) -> Unit,
    onSelectAllValid: (Boolean) -> Unit,
    onCommitImport: (generateLabels: Boolean) -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPickFile(uri)
    }

    val saveCalTemplateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(SpreadsheetImporter.buildSampleCsv(LabelType.CALIBRATION).toByteArray(Charsets.UTF_8))
                    }
                }
                onMessage("Modèle d’importation étalonnage (CSV) enregistré.")
            }
        }
    }

    val saveQualTemplateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(SpreadsheetImporter.buildSampleCsv(LabelType.QUALIFICATION).toByteArray(Charsets.UTF_8))
                    }
                }
                onMessage("Modèle d’importation qualification (CSV) enregistré.")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Importation Excel / CSV", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("import_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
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
            // Step 1: Type & Sample Templates & File Picker
            item {
                AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                    Text("1. Sélectionner le type et le fichier (.xlsx ou .csv)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        LabelType.entries.forEachIndexed { idx, type ->
                            SegmentedButton(
                                selected = state.targetType == type,
                                onClick = { onSetTargetType(type) },
                                shape = SegmentedButtonDefaults.itemShape(idx, LabelType.entries.size)
                            ) { Text(type.displayName) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            openDocLauncher.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "text/plain",
                                    "*/*"
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("import_pick_file")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(state.spreadsheet?.fileName ?: "Choisir un fichier XLSX ou CSV")
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Modèles prêts à l’emploi :", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { saveCalTemplateLauncher.launch("modele_importation_etalonnage.csv") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Modèle Étal.")
                        }
                        OutlinedButton(
                            onClick = { saveQualTemplateLauncher.launch("modele_importation_qualification.csv") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Modèle Qual.")
                        }
                    }
                }
            }

            if (state.isLoading) {
                item {
                    CircularProgressIndicator(modifier = Modifier.padding(24.dp))
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                item {
                    Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                        WarningBanner(state.errorMessage)
                    }
                }
            }

            val sheet = state.activeSheet
            if (sheet != null) {
                // Sheet selector if multiple sheets in XLSX
                if ((state.spreadsheet?.sheets?.size ?: 0) > 1) {
                    item {
                        AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                            Text("Feuille Excel", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.spreadsheet!!.sheets.forEachIndexed { idx, s ->
                                    FilterChip(
                                        selected = idx == state.selectedSheetIndex,
                                        onClick = { onSelectSheet(idx) },
                                        label = { Text(s.name) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Step 2: Column Mapping
                item {
                    AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                        Text("2. Correspondance des colonnes", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        sheet.headers.forEachIndexed { colIdx, header ->
                            var expanded by remember(colIdx, state.columnMapping) { mutableStateOf(false) }
                            val mapped = state.columnMapping[colIdx] ?: ImportTargetField.NONE
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = header,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.weight(0.45f)
                                )
                                ExposedDropdownMenuBox(
                                    expanded = expanded,
                                    onExpandedChange = { expanded = !expanded },
                                    modifier = Modifier.weight(0.55f)
                                ) {
                                    OutlinedTextField(
                                        value = mapped.displayName,
                                        onValueChange = {},
                                        readOnly = true,
                                        singleLine = true,
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expanded,
                                        onDismissRequest = { expanded = false }
                                    ) {
                                        ImportTargetField.entries.forEach { target ->
                                            DropdownMenuItem(
                                                text = { Text(target.displayName) },
                                                onClick = {
                                                    onUpdateMapping(colIdx, target)
                                                    expanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 3: Validation Summary & Action Bar
                val selectedCount = state.rows.count { it.selected && !it.hasErrors }
                val errorCount = state.rows.count { it.hasErrors }
                val dupCount = state.rows.count { it.isDuplicate }

                item {
                    AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                        Text(
                            "3. Aperçu & validation (${state.rows.size} lignes)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "$selectedCount sélectionnée(s) • $errorCount erreur(s) • $dupCount doublon(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onSelectAllValid(true) }) { Text("Tout sélectionner") }
                            TextButton(onClick = { onSelectAllValid(false) }) { Text("Tout désélectionner") }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = selectedCount > 0,
                                onClick = { onCommitImport(false) },
                                modifier = Modifier.weight(1f).testTag("import_commit_db")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Importer base")
                            }
                            Button(
                                enabled = selectedCount > 0,
                                onClick = { onCommitImport(true) },
                                modifier = Modifier.weight(1.2f).testTag("import_commit_labels")
                            ) {
                                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Importer & Étiquettes")
                            }
                        }
                    }
                }

                // Rows list
                items(state.rows, key = { it.rowNumber }) { row ->
                    Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                        AmexCard(contentPadding = 12) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Checkbox(
                                    checked = row.selected && !row.hasErrors,
                                    enabled = !row.hasErrors,
                                    onCheckedChange = { onToggleRow(row.rowNumber) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ligne ${row.rowNumber} — ${row.designation.ifBlank { "(désignation manquante)" }}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (row.hasErrors) StatusFail else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "S/N: ${row.serialNumber.ifBlank { "—" }} • Code: ${row.internalCode.ifBlank { "—" }} • Réal.: ${row.realizationDate.ifBlank { "—" }} • Éch.: ${row.dueDate.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    row.errors.forEach { err ->
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusFail, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(err, style = MaterialTheme.typography.labelSmall, color = StatusFail)
                                        }
                                    }
                                    if (row.isDuplicate) {
                                        Text(
                                            "Doublon : ${row.duplicateReason}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusWarn,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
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
