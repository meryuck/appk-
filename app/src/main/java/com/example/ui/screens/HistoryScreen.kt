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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LabelHistoryEntity
import com.example.domain.DateCalculator
import com.example.domain.LabelType
import com.example.ui.components.AmexCard
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TypeBadge
import com.example.ui.components.formatMm

@Composable
fun HistoryScreen(
    historyList: List<LabelHistoryEntity>,
    onReprintBatch: (LabelHistoryEntity) -> Unit,
    onCreateFromHistory: (LabelHistoryEntity) -> Unit,
    onDeleteHistory: (Long) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf<LabelType?>(null) }
    var detailRecord by remember { mutableStateOf<LabelHistoryEntity?>(null) }
    var deleteRecord by remember { mutableStateOf<LabelHistoryEntity?>(null) }

    val filtered = remember(historyList, query, filterType) {
        val q = query.trim().lowercase()
        historyList.filter { h ->
            val typeOk = filterType == null || h.type == filterType!!.name
            val qOk = q.isEmpty() ||
                h.designation.lowercase().contains(q) ||
                h.serialNumber.lowercase().contains(q) ||
                h.internalCode.lowercase().contains(q) ||
                h.referenceNumber.lowercase().contains(q) ||
                h.realizationDate.contains(q) ||
                h.dueDate.contains(q)
            typeOk && qOk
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
                    title = "Historique (${historyList.size})",
                    subtitle = "Archive locale immuable de chaque étiquette générée"
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Rechercher équipement, N° série, certificat, date…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("history_search_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text("Tout") }
                    )
                    FilterChip(
                        selected = filterType == LabelType.CALIBRATION,
                        onClick = { filterType = LabelType.CALIBRATION },
                        label = { Text("Étalonnage") }
                    )
                    FilterChip(
                        selected = filterType == LabelType.QUALIFICATION,
                        onClick = { filterType = LabelType.QUALIFICATION },
                        label = { Text("Qualification") }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.History,
                        title = "Aucun historique correspondant",
                        description = "Chaque étiquette enregistrée ou ajoutée au lot A4 apparaît automatiquement ici."
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { h ->
                val type = LabelType.fromName(h.type)
                Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                    AmexCard(onClick = { detailRecord = h }, contentPadding = 14) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TypeBadge(type)
                                    Text("${formatMm(h.widthMm)}×${formatMm(h.heightMm)} mm", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(h.designation, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    buildString {
                                        if (h.serialNumber.isNotBlank()) append("N°S: ${h.serialNumber} • ")
                                        append("Réal.: ${h.realizationDate} • Éch.: ${h.dueDate}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(h.statusText, h.isPass)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onReprintBatch(h) }) {
                                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ré-exporter / A4")
                            }
                            TextButton(onClick = { onCreateFromHistory(h) }) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Renouveler")
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { deleteRecord = h }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (detailRecord != null) {
        val d = detailRecord!!
        AlertDialog(
            onDismissRequest = { detailRecord = null },
            title = { Text(d.designation) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Type : ${LabelType.fromName(d.type).displayName}", style = MaterialTheme.typography.bodyMedium)
                    Text("Numéro de série : ${d.serialNumber.ifBlank { "—" }}", style = MaterialTheme.typography.bodyMedium)
                    Text("Code interne : ${d.internalCode.ifBlank { "—" }}", style = MaterialTheme.typography.bodyMedium)
                    Text("N° certificat / rapport : ${d.referenceNumber.ifBlank { "—" }}", style = MaterialTheme.typography.bodyMedium)
                    Text("Date réalisation : ${d.realizationDate}", style = MaterialTheme.typography.bodyMedium)
                    Text("Prochaine échéance : ${d.dueDate}", style = MaterialTheme.typography.bodyMedium)
                    Text("Statut : ${d.statusText}", style = MaterialTheme.typography.bodyMedium)
                    Text("Dimensions : ${formatMm(d.widthMm)} × ${formatMm(d.heightMm)} mm", style = MaterialTheme.typography.bodyMedium)
                    Text("Modèle : ${d.templateName}", style = MaterialTheme.typography.bodyMedium)
                    Text("Créé le : ${DateCalculator.formatTimestamp(d.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!d.pdfUri.isNullOrBlank()) {
                        Text("PDF exporté lié à l’enregistrement.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReprintBatch(d)
                    detailRecord = null
                }) { Text("Ajouter au lot A4") }
            },
            dismissButton = {
                OutlinedButton(onClick = { detailRecord = null }) { Text("Fermer") }
            }
        )
    }

    if (deleteRecord != null) {
        ConfirmDestructiveDialog(
            title = "Supprimer cette archive ?",
            message = "L’enregistrement historique pour « ${deleteRecord!!.designation} » sera supprimé.",
            onConfirm = {
                onDeleteHistory(deleteRecord!!.id)
                deleteRecord = null
            },
            onDismiss = { deleteRecord = null }
        )
    }
}
