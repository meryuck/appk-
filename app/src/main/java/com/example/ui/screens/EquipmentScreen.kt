package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.EquipmentEntity
import com.example.data.LabelHistoryEntity
import com.example.domain.LabelType
import com.example.ui.components.AmexCard
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TypeBadge
import com.example.ui.components.WarningBanner

@Composable
fun EquipmentScreen(
    equipmentList: List<EquipmentEntity>,
    historyList: List<LabelHistoryEntity>,
    onSaveEquipment: (EquipmentEntity) -> Unit,
    onDeleteEquipment: (EquipmentEntity) -> Unit,
    onCreateLabelFor: (EquipmentEntity, LabelType) -> Unit,
    onOpenImport: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<EquipmentEntity?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<EquipmentEntity?>(null) }
    var historyForItem by remember { mutableStateOf<EquipmentEntity?>(null) }

    val filtered = remember(equipmentList, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) equipmentList
        else equipmentList.filter { e ->
            e.designation.lowercase().contains(q) ||
                e.serialNumber.lowercase().contains(q) ||
                e.internalCode.lowercase().contains(q) ||
                e.category.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                SectionHeader(
                    title = "Équipements (${equipmentList.size})",
                    subtitle = "Base locale SQLite/Room • 100 % hors-ligne"
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenImport,
                        modifier = Modifier.weight(1f).testTag("equipment_import_btn")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Importer Excel/CSV")
                    }
                    Button(
                        onClick = {
                            editingItem = EquipmentEntity(designation = "")
                            showEditDialog = true
                        },
                        modifier = Modifier.weight(1f).testTag("equipment_add_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ajouter")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Rechercher par nom, N° série, code interne…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("equipment_search_input")
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Inventory2,
                        title = if (equipmentList.isEmpty()) "Aucun équipement enregistré" else "Aucun résultat",
                        description = if (equipmentList.isEmpty())
                            "Ajoutez vos instruments manuellement ou importez un fichier Excel (.xlsx) / CSV."
                        else "Modifiez votre recherche pour afficher d’autres équipements."
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { eq ->
                Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                    AmexCard(contentPadding = 14) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = eq.designation,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = buildString {
                                        if (eq.serialNumber.isNotBlank()) append("N°S : ${eq.serialNumber}")
                                        if (eq.serialNumber.isNotBlank() && eq.internalCode.isNotBlank()) append("  •  ")
                                        if (eq.internalCode.isNotBlank()) append("Code : ${eq.internalCode}")
                                        if (eq.category.isNotBlank()) {
                                            if (isNotEmpty()) append("  •  ")
                                            append(eq.category)
                                        }
                                    }.ifBlank { "Aucun identifiant renseigné" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (eq.nextCalibrationDate.isNotBlank() || eq.nextQualificationDate.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        if (eq.nextCalibrationDate.isNotBlank()) {
                                            Text(
                                                "Étal. éch. : ${eq.nextCalibrationDate}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        if (eq.nextQualificationDate.isNotBlank()) {
                                            Text(
                                                "Qual. éch. : ${eq.nextQualificationDate}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }
                            }
                            Row {
                                IconButton(onClick = { historyForItem = eq }) {
                                    Icon(Icons.Rounded.History, contentDescription = "Historique")
                                }
                                IconButton(onClick = {
                                    editingItem = eq
                                    showEditDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Modifier")
                                }
                                IconButton(onClick = { deleteCandidate = eq }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onCreateLabelFor(eq, LabelType.CALIBRATION) }) {
                                Icon(Icons.Rounded.Label, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Étiq. étalonnage")
                            }
                            TextButton(onClick = { onCreateLabelFor(eq, LabelType.QUALIFICATION) }) {
                                Icon(Icons.Rounded.Label, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Étiq. qualification")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showEditDialog && editingItem != null) {
        EquipmentFormDialog(
            initial = editingItem!!,
            existing = equipmentList,
            onSave = {
                onSaveEquipment(it)
                showEditDialog = false
                editingItem = null
            },
            onDismiss = {
                showEditDialog = false
                editingItem = null
            }
        )
    }

    if (deleteCandidate != null) {
        ConfirmDestructiveDialog(
            title = "Supprimer l’équipement ?",
            message = "« ${deleteCandidate!!.designation} » sera supprimé de la base locale. L’historique des étiquettes déjà créées restera conservé.",
            onConfirm = {
                onDeleteEquipment(deleteCandidate!!)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }

    if (historyForItem != null) {
        val records = historyList.filter { it.equipmentId == historyForItem!!.id }
        AlertDialog(
            onDismissRequest = { historyForItem = null },
            title = { Text("Historique : ${historyForItem!!.designation}") },
            text = {
                if (records.isEmpty()) {
                    Text("Aucune étiquette enregistrée pour cet équipement.")
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp)) {
                        items(records, key = { it.id }) { h ->
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TypeBadge(LabelType.fromName(h.type))
                                    StatusPill(h.statusText, h.isPass)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("Réal. : ${h.realizationDate} • Éch. : ${h.dueDate}", style = MaterialTheme.typography.bodySmall)
                                if (h.referenceNumber.isNotBlank()) {
                                    Text("Réf. : ${h.referenceNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { historyForItem = null }) { Text("Fermer") }
            }
        )
    }
}

@Composable
private fun EquipmentFormDialog(
    initial: EquipmentEntity,
    existing: List<EquipmentEntity>,
    onSave: (EquipmentEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var designation by remember { mutableStateOf(initial.designation) }
    var serial by remember { mutableStateOf(initial.serialNumber) }
    var code by remember { mutableStateOf(initial.internalCode) }
    var category by remember { mutableStateOf(initial.category) }
    var notes by remember { mutableStateOf(initial.notes) }

    val duplicateMatch = remember(serial, code, existing) {
        val sn = serial.trim().lowercase()
        val cd = code.trim().lowercase()
        if (sn.isEmpty() && cd.isEmpty()) null
        else existing.firstOrNull { e ->
            e.id != initial.id && (
                (sn.isNotEmpty() && e.serialNumber.trim().lowercase() == sn) ||
                    (cd.isNotEmpty() && e.internalCode.trim().lowercase() == cd)
                )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Nouvel équipement" else "Modifier l’équipement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = designation,
                    onValueChange = { designation = it },
                    label = { Text("Désignation *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = serial,
                    onValueChange = { serial = it },
                    label = { Text("Numéro de série") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Code d’identification interne") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Catégorie (ex. Pression, Électricité)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (duplicateMatch != null) {
                    WarningBanner("Doublon potentiel détecté avec « ${duplicateMatch.designation} » (même N° série ou code interne).")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = designation.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            designation = designation.trim(),
                            serialNumber = serial.trim(),
                            internalCode = code.trim(),
                            category = category.trim(),
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text("Enregistrer", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
