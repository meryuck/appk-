package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.LabelTemplateEntity
import com.example.domain.CalibrationStatus
import com.example.domain.LabelData
import com.example.domain.LabelType
import com.example.domain.LayoutSerializer
import com.example.domain.QualificationStatus
import com.example.ui.components.AmexCard
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.LabelPreviewBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.TypeBadge
import com.example.ui.components.formatMm

@Composable
fun TemplatesScreen(
    templates: List<LabelTemplateEntity>,
    logoBitmap: Bitmap?,
    contact: com.example.domain.CompanyContactInfo,
    onUseTemplate: (LabelTemplateEntity) -> Unit,
    onEditTemplate: (LabelTemplateEntity) -> Unit,
    onCreateTemplate: (name: String, type: LabelType, widthMm: Float, heightMm: Float) -> Unit,
    onDuplicateTemplate: (LabelTemplateEntity) -> Unit,
    onRenameTemplate: (LabelTemplateEntity, String) -> Unit,
    onDeleteTemplate: (LabelTemplateEntity) -> Unit,
    onRestoreDefaults: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<LabelTemplateEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<LabelTemplateEntity?>(null) }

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
                    title = "Modèles d’étiquettes",
                    subtitle = "Modèles AMEX protégés et vos formats personnalisés"
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onRestoreDefaults,
                        modifier = Modifier.weight(1f).testTag("templates_restore_defaults")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restaurer AMEX")
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.weight(1f).testTag("templates_create_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Nouveau modèle")
                    }
                }
            }
        }

        items(templates, key = { it.id }) { tpl ->
            val type = LabelType.fromName(tpl.type)
            val layout = remember(tpl.layoutJson, type) { LayoutSerializer.fromJson(tpl.layoutJson, type) }
            val sample = remember(layout, type, tpl.name) {
                LabelData(
                    type = type,
                    designation = "",
                    serialNumber = "",
                    internalCode = "",
                    referenceNumber = "",
                    realizationDate = "",
                    dueDate = "",
                    statusText = if (type == LabelType.CALIBRATION) CalibrationStatus.CONFORME.displayName else QualificationStatus.QUALIFIE.displayName,
                    isPass = true,
                    templateName = tpl.name,
                    layout = layout
                )
            }

            Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                AmexCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                TypeBadge(type)
                                if (tpl.isDefault) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "Protégé", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Text("Par défaut", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(tpl.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${formatMm(tpl.widthMm)} × ${formatMm(tpl.heightMm)} mm",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { onDuplicateTemplate(tpl) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Dupliquer")
                            }
                            if (!tpl.isDefault) {
                                IconButton(onClick = { renameTarget = tpl }) {
                                    Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Renommer")
                                }
                                IconButton(onClick = { deleteTarget = tpl }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LabelPreviewBox(
                        label = sample,
                        logoBitmap = logoBitmap,
                        contact = contact,
                        showDimensionsCaption = false,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 340.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onEditTemplate(tpl) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.DesignServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Personnaliser")
                        }
                        Button(onClick = { onUseTemplate(tpl) }, modifier = Modifier.weight(1f)) {
                            Text("Utiliser")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(LabelType.CALIBRATION) }
        var widthTxt by remember { mutableStateOf("50") }
        var heightTxt by remember { mutableStateOf("20") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Nouveau modèle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nom du modèle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LabelType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.displayName) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = widthTxt,
                            onValueChange = { widthTxt = it },
                            label = { Text("Largeur (mm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightTxt,
                            onValueChange = { heightTxt = it },
                            label = { Text("Hauteur (mm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val w = widthTxt.replace(",", ".").toFloatOrNull() ?: 50f
                        val h = heightTxt.replace(",", ".").toFloatOrNull() ?: 20f
                        onCreateTemplate(name, type, w, h)
                        showCreateDialog = false
                    }
                ) { Text("Créer") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Annuler") }
            }
        )
    }

    if (renameTarget != null) {
        var newName by remember(renameTarget) { mutableStateOf(renameTarget!!.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Renommer le modèle") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nouveau nom") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        onRenameTemplate(renameTarget!!, newName)
                        renameTarget = null
                    }
                ) { Text("Renommer") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Annuler") } }
        )
    }

    if (deleteTarget != null) {
        ConfirmDestructiveDialog(
            title = "Supprimer le modèle ?",
            message = "Le modèle personnalisé « ${deleteTarget!!.name} » sera définitivement supprimé.",
            onConfirm = {
                onDeleteTemplate(deleteTarget!!)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
