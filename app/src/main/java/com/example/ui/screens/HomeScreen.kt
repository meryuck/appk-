package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CompanySettingsEntity
import com.example.data.LabelHistoryEntity
import com.example.data.LabelTemplateEntity
import com.example.domain.LabelType
import com.example.ui.components.AmexCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.OfflineBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TypeBadge
import com.example.ui.components.formatMm
import com.example.ui.theme.AmexIndigo
import com.example.ui.theme.AmexNavy
import com.example.ui.theme.AmexSteelBlue

@Composable
fun HomeScreen(
    settings: CompanySettingsEntity,
    equipmentCount: Int,
    historyCount: Int,
    batchCount: Int,
    templates: List<LabelTemplateEntity>,
    recentLabels: List<LabelHistoryEntity>,
    isWideScreen: Boolean,
    onCreateCalibration: () -> Unit,
    onCreateQualification: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenSheetPrint: () -> Unit,
    onOpenEquipment: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHistory: () -> Unit,
    onUseTemplate: (LabelTemplateEntity) -> Unit,
    onReopenHistoryLabel: (LabelHistoryEntity) -> Unit
) {
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_metrology_hero) else null
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.img_amex_logo_clean) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(width = 56.dp, height = 42.dp)
                        ) {
                            AsyncImage(
                                model = settings.customLogoUri ?: R.drawable.img_amex_logo_clean,
                                contentDescription = "Logo AMEX Engineering",
                                placeholder = previewLogo,
                                error = painterResource(R.drawable.img_amex_logo_clean),
                                modifier = Modifier.fillMaxSize().padding(3.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "AMEX Label Manager",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.companyName.ifBlank { "AMEX Engineering" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    OfflineBadge()
                }
            }
        }

        // Metrology Hero Banner
        item {
            Surface(
                modifier = Modifier
                    .widthIn(max = 980.dp)
                    .fillMaxWidth()
                    .height(if (isWideScreen) 184.dp else 160.dp),
                shape = RoundedCornerShape(20.dp),
                color = AmexNavy
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = R.drawable.img_metrology_hero,
                        contentDescription = "Laboratoire de métrologie AMEX Engineering",
                        placeholder = previewHero,
                        error = previewHero,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    // Calm readability overlay from left so French text pops cleanly
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0f to AmexNavy.copy(alpha = 0.94f),
                                    0.58f to AmexNavy.copy(alpha = 0.78f),
                                    1f to AmexNavy.copy(alpha = 0.25f)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "MÉTROLOGIE & TRAÇABILITÉ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF7DD3FC)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Étiquettes d’étalonnage\net de qualification",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Rendu physique mm exact • Planches A4 • PDF & impression directe",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    }
                }
            }
        }

        // Primary Quick Actions
        item {
            Column(
                modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = "Actions rapides")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Étalonnage",
                        subtitle = "Nouvelle étiquette",
                        icon = Icons.Rounded.Straighten,
                        accent = AmexSteelBlue,
                        modifier = Modifier.weight(1f).testTag("home_create_calibration"),
                        onClick = onCreateCalibration
                    )
                    QuickActionTile(
                        title = "Qualification",
                        subtitle = "Nouvelle étiquette",
                        icon = Icons.Rounded.Verified,
                        accent = AmexIndigo,
                        modifier = Modifier.weight(1f).testTag("home_create_qualification"),
                        onClick = onCreateQualification
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Importer Excel/CSV",
                        subtitle = "Lot d’équipements",
                        icon = Icons.Rounded.UploadFile,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).testTag("home_import_csv"),
                        onClick = onOpenImport
                    )
                    QuickActionTile(
                        title = "Planche A4",
                        subtitle = if (batchCount > 0) "$batchCount étiquette(s) prête(s)" else "Aperçu & impression",
                        icon = Icons.Rounded.Print,
                        accent = Color(0xFF059669),
                        badgeCount = batchCount,
                        modifier = Modifier.weight(1f).testTag("home_open_sheet"),
                        onClick = onOpenSheetPrint
                    )
                }
            }
        }

        // KPI Overview Strip
        item {
            Row(
                modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    label = "Équipements",
                    value = equipmentCount.toString(),
                    icon = Icons.Rounded.Inventory2,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenEquipment
                )
                KpiMetricCard(
                    label = "Modèles",
                    value = templates.size.toString(),
                    icon = Icons.Rounded.DashboardCustomize,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenTemplates
                )
                KpiMetricCard(
                    label = "Historique",
                    value = historyCount.toString(),
                    icon = Icons.Rounded.History,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenHistory
                )
            }
        }

        // Quick Templates Carousel
        item {
            Column(
                modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Modèles rapides",
                    subtitle = "Appuyez pour créer avec ce format",
                    trailing = {
                        TextButton(onClick = onOpenTemplates) {
                            Text("Tout voir")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(templates, key = { it.id }) { tpl ->
                        val type = LabelType.fromName(tpl.type)
                        Surface(
                            onClick = { onUseTemplate(tpl) },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.width(190.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TypeBadge(type)
                                    if (tpl.isDefault) {
                                        Text(
                                            "AMEX",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = tpl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "${formatMm(tpl.widthMm)} × ${formatMm(tpl.heightMm)} mm",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Labels History
        item {
            Column(
                modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Étiquettes récentes",
                    trailing = {
                        if (recentLabels.isNotEmpty()) {
                            TextButton(onClick = onOpenHistory) {
                                Text("Historique")
                            }
                        }
                    }
                )
                if (recentLabels.isEmpty()) {
                    AmexCard {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Description,
                            title = "Aucune étiquette enregistrée",
                            description = "Créez votre première étiquette d’étalonnage ou de qualification pour la retrouver ici.",
                            action = {
                                TextButton(onClick = onCreateCalibration) {
                                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Créer une étiquette")
                                }
                            }
                        )
                    }
                }
            }
        }

        items(recentLabels, key = { it.id }) { record ->
            Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth()) {
                val type = LabelType.fromName(record.type)
                AmexCard(onClick = { onReopenHistoryLabel(record) }, contentPadding = 14) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TypeBadge(type)
                                Text(
                                    text = "${formatMm(record.widthMm)}×${formatMm(record.heightMm)} mm",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = record.designation.ifBlank { "Équipement sans désignation" },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    if (record.serialNumber.isNotBlank()) append("N°S: ${record.serialNumber}  •  ")
                                    append("Éch.: ${record.dueDate}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(record.statusText, record.isPass)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (badgeCount > 0) {
                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                        Text(badgeCount.toString(), color = Color.White)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun KpiMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
