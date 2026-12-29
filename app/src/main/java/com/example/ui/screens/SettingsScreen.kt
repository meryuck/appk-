package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestorePage
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CompanySettingsEntity
import com.example.domain.PaperConfig
import com.example.engine.AmexPrintHelper
import com.example.engine.PdfGenerator
import com.example.ui.components.AmexCard
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.OfflineBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.WarningBanner
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: CompanySettingsEntity,
    paperConfig: PaperConfig,
    onSaveSettings: (CompanySettingsEntity) -> Unit,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onBuildBackupJson: suspend () -> String,
    onRestoreBackupJson: suspend (String) -> Result<String>,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.img_amex_logo_clean) else null

    var companyName by remember(settings.companyName) { mutableStateOf(settings.companyName) }
    var website by remember(settings.website) { mutableStateOf(settings.website) }
    var email by remember(settings.email) { mutableStateOf(settings.email) }
    var phone by remember(settings.phone) { mutableStateOf(settings.phone) }
    var address by remember(settings.address) { mutableStateOf(settings.address) }
    var logoUri by remember(settings.customLogoUri) { mutableStateOf(settings.customLogoUri) }

    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var showGuideDialog by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            logoUri = uri.toString()
            onSaveSettings(
                settings.copy(
                    companyName = companyName.trim().ifBlank { "AMEX Engineering" },
                    website = website.trim(),
                    email = email.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    customLogoUri = logoUri
                )
            )
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.IO) { onBuildBackupJson() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
                onMessage("Sauvegarde complète AMEX exportée avec succès.")
            }
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (!text.isNullOrBlank()) {
                    pendingRestoreJson = text
                } else {
                    onMessage("Impossible de lire le fichier de sauvegarde.")
                }
            }
        }
    }

    val testPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use {
                        PdfGenerator.generateCalibrationTestPdf(paperConfig, it)
                    }
                }
                onMessage("Page de calibration 100 mm enregistrée.")
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(title = "Paramètres", subtitle = "Société, sauvegarde et préférences", modifier = Modifier.weight(1f))
                OfflineBadge()
            }
        }

        // Company Identity Settings
        item {
            AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Business, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Identité société (AMEX)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(width = 84.dp, height = 60.dp)
                    ) {
                        AsyncImage(
                            model = logoUri ?: R.drawable.img_amex_logo_clean,
                            contentDescription = "Logo société",
                            placeholder = previewLogo,
                            error = painterResource(R.drawable.img_amex_logo_clean),
                            modifier = Modifier.fillMaxSize().padding(4.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.testTag("settings_pick_logo")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Remplacer le logo")
                        }
                        if (logoUri != null) {
                            TextButton(onClick = {
                                logoUri = null
                                onSaveSettings(settings.copy(customLogoUri = null))
                            }) { Text("Revenir au logo AMEX d’origine") }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text("Nom de la société") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    label = { Text("Site web (affiché sur l’étiquette)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Téléphone (affiché sur l’étiquette)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-mail (affiché sur l’étiquette)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Adresse") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Les modifications s’appliquent uniquement aux nouvelles étiquettes sans altérer l’historique.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                companyName = companyName.trim().ifBlank { "AMEX Engineering" },
                                website = website.trim(),
                                email = email.trim(),
                                phone = phone.trim(),
                                address = address.trim(),
                                customLogoUri = logoUri
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_save_company")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Enregistrer les paramètres société")
                }
            }
        }

        // Theme Mode
        item {
            AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                Text("Apparence", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode.name,
                            onClick = { onChangeThemeMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        // Backup & Restore
        item {
            AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Sauvegarde et restauration", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Exporte ou restaure l’intégralité de la base locale : équipements, modèles, historique et paramètres société.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
                            backupExportLauncher.launch("AMEX_Sauvegarde_${stamp}.json")
                        },
                        modifier = Modifier.weight(1f).testTag("settings_backup_export")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sauvegarder")
                    }
                    OutlinedButton(
                        onClick = { backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.weight(1f).testTag("settings_backup_restore")
                    ) {
                        Icon(Icons.Rounded.RestorePage, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restaurer")
                    }
                }
            }
        }

        // Calibration Test & French Guide
        item {
            AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                Text("Impression & documentation", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            AmexPrintHelper.printCalibrationPage(context, paperConfig)
                                .onSuccess { onMessage(it) }
                                .onFailure { testPdfLauncher.launch("AMEX_Calibration_100mm.pdf") }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.SquareFoot, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test calibration")
                    }
                    OutlinedButton(
                        onClick = { showGuideDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Guide (FR)")
                    }
                }
            }
        }

        // Offline Privacy & Project Independence Card
        item {
            AmexCard(modifier = Modifier.widthIn(max = 980.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Confidentialité & indépendance", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "AMEX Label Manager Android est une application 100 % indépendante. Elle ne modifie ni ne dépend d’AMEX Gestion Commerciale ou de la version Windows. Aucun compte, serveur ou envoi de données n’est requis : toutes vos données restent exclusivement sur cet appareil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (pendingRestoreJson != null) {
        ConfirmDestructiveDialog(
            title = "Restaurer la sauvegarde ?",
            message = "Attention : la restauration remplacera les équipements, modèles et historiques actuellement enregistrés sur cet appareil par le contenu de ce fichier.",
            confirmText = "Remplacer et restaurer",
            onConfirm = {
                val payload = pendingRestoreJson!!
                pendingRestoreJson = null
                scope.launch {
                    val res = withContext(Dispatchers.IO) { onRestoreBackupJson(payload) }
                    res.onSuccess { onMessage(it) }
                        .onFailure { onMessage("Échec restauration : ${it.localizedMessage}") }
                }
            },
            onDismiss = { pendingRestoreJson = null }
        )
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = { Text("Guide utilisateur rapide (FR)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Créer une étiquette : choisissez Étalonnage ou Qualification, sélectionnez un équipement ou saisissez ses champs, vérifiez les dates (calcul automatique bissextile/fin de mois) et les dimensions en mm.", style = MaterialTheme.typography.bodySmall)
                    Text("2. Éditeur visuel : glissez le texte ou le logo, ajustez marges, police, bordures et ordre des champs. Enregistrez comme modèle personnalisé réutilisable.", style = MaterialTheme.typography.bodySmall)
                    Text("3. Planche A4 & Impression : le nombre de colonnes/lignes est calculé automatiquement. Réglez marges, espacements et décalages imprimante X/Y. Paramétrez toujours l’imprimante sur « 100 % — Taille réelle ».", style = MaterialTheme.typography.bodySmall)
                    Text("4. Import Excel/CSV : utilisez les modèles téléchargeables (.csv) ou vos fichiers .xlsx. Les erreurs et doublons sont signalés par numéro de ligne avant importation.", style = MaterialTheme.typography.bodySmall)
                    Text("5. Sauvegarde : exportez régulièrement un fichier JSON complet depuis Paramètres.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { showGuideDialog = false }) { Text("Compris") }
            }
        )
    }
}
