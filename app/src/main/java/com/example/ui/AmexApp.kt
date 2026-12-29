package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.LabelType
import com.example.ui.screens.EquipmentScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImportScreen
import com.example.ui.screens.LabelCreatorScreen
import com.example.ui.screens.LabelDesignerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SheetPrintScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.AmexLabelTheme
import com.example.ui.theme.ThemeMode
import androidx.compose.foundation.clickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmexApp(viewModel: AppViewModel) {
    val settings by viewModel.companySettings.collectAsStateWithLifecycle()
    val themeMode = remember(settings.themeMode) {
        ThemeMode.entries.firstOrNull { it.name == settings.themeMode } ?: ThemeMode.SYSTEM
    }

    AmexLabelTheme(themeMode = themeMode) {
        val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
        val subScreen by viewModel.subScreen.collectAsStateWithLifecycle()
        val equipmentList by viewModel.allEquipment.collectAsStateWithLifecycle()
        val equipmentCount by viewModel.equipmentCount.collectAsStateWithLifecycle()
        val templates by viewModel.allTemplates.collectAsStateWithLifecycle()
        val historyList by viewModel.allHistory.collectAsStateWithLifecycle()
        val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
        val historyCount by viewModel.historyCount.collectAsStateWithLifecycle()
        val draftLabel by viewModel.draftLabel.collectAsStateWithLifecycle()
        val printBatch by viewModel.printBatch.collectAsStateWithLifecycle()
        val paperConfig by viewModel.paperConfig.collectAsStateWithLifecycle()
        val showCropGuides by viewModel.showCropGuides.collectAsStateWithLifecycle()
        val designerState by viewModel.designerState.collectAsStateWithLifecycle()
        val importState by viewModel.importState.collectAsStateWithLifecycle()
        val logoBitmap by viewModel.logoBitmap.collectAsStateWithLifecycle()
        val contactInfo = remember(settings.website, settings.phone, settings.email) {
            com.example.domain.CompanyContactInfo(
                website = settings.website,
                phone = settings.phone,
                email = settings.email
            )
        }

        val snackbarHostState = remember { SnackbarHostState() }
        var showMoreSheet by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            viewModel.snackbarMessage.collect { msg ->
                snackbarHostState.showSnackbar(msg)
            }
        }

        // Back button returns to Home tab from secondary main tabs
        if (subScreen == SubScreen.NONE && currentTab != MainTab.HOME) {
            BackHandler {
                viewModel.navigateToTab(MainTab.HOME)
            }
        }

        // Sub-screens (full-screen focused flows)
        when (subScreen) {
            SubScreen.DESIGNER -> {
                Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
                    LabelDesignerScreen(
                        designerState = designerState,
                        sampleData = draftLabel,
                        logoBitmap = logoBitmap,
                        contact = contactInfo,
                        onUpdateLayout = viewModel::updateDesignerLayout,
                        onReset = viewModel::resetDesignerLayout,
                        onApply = viewModel::applyDesignerToDraft,
                        onSaveAsTemplate = viewModel::saveDesignerAsCustomTemplate,
                        onBack = viewModel::closeSubScreen
                    )
                }
                return@AmexLabelTheme
            }
            SubScreen.SHEET_PRINT -> {
                Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
                    SheetPrintScreen(
                        batch = printBatch,
                        paper = paperConfig,
                        showCropGuides = showCropGuides,
                        customLogoUri = settings.customLogoUri,
                        contact = contactInfo,
                        logoBitmap = logoBitmap,
                        onUpdatePaper = viewModel::updatePaperConfig,
                        onSetCropGuides = viewModel::setShowCropGuides,
                        onUpdateCopies = viewModel::updateBatchCopies,
                        onMoveItem = viewModel::moveBatchItem,
                        onRemoveItem = viewModel::removeBatchItem,
                        onClearBatch = viewModel::clearBatch,
                        onPdfSaved = viewModel::recordBatchPdfSaved,
                        onMessage = viewModel::emitMessage,
                        onBack = viewModel::closeSubScreen
                    )
                }
                return@AmexLabelTheme
            }
            SubScreen.IMPORT -> {
                Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
                    ImportScreen(
                        state = importState,
                        onSetTargetType = viewModel::setImportTargetType,
                        onPickFile = viewModel::loadSpreadsheetUri,
                        onSelectSheet = viewModel::selectImportSheet,
                        onUpdateMapping = viewModel::updateImportMapping,
                        onToggleRow = viewModel::toggleImportRow,
                        onSelectAllValid = viewModel::selectAllValidImportRows,
                        onCommitImport = viewModel::commitImport,
                        onMessage = viewModel::emitMessage,
                        onBack = viewModel::closeSubScreen
                    )
                }
                return@AmexLabelTheme
            }
            SubScreen.NONE -> Unit
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar {
                            NavigationBarItem(
                                selected = currentTab == MainTab.HOME,
                                onClick = { viewModel.navigateToTab(MainTab.HOME) },
                                icon = {
                                    Icon(
                                        if (currentTab == MainTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                                        contentDescription = "Accueil"
                                    )
                                },
                                label = { Text("Accueil") },
                                modifier = Modifier.testTag("nav_home")
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.CREATE,
                                onClick = { viewModel.navigateToTab(MainTab.CREATE) },
                                icon = {
                                    Icon(
                                        if (currentTab == MainTab.CREATE) Icons.Rounded.PostAdd else Icons.Outlined.PostAdd,
                                        contentDescription = "Créer"
                                    )
                                },
                                label = { Text("Créer") },
                                modifier = Modifier.testTag("nav_create")
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.EQUIPMENT,
                                onClick = { viewModel.navigateToTab(MainTab.EQUIPMENT) },
                                icon = {
                                    Icon(
                                        if (currentTab == MainTab.EQUIPMENT) Icons.Rounded.Inventory2 else Icons.Outlined.Inventory2,
                                        contentDescription = "Équipements"
                                    )
                                },
                                label = { Text("Équip.") },
                                modifier = Modifier.testTag("nav_equipment")
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.TEMPLATES,
                                onClick = { viewModel.navigateToTab(MainTab.TEMPLATES) },
                                icon = {
                                    Icon(
                                        if (currentTab == MainTab.TEMPLATES) Icons.Rounded.DashboardCustomize else Icons.Outlined.DashboardCustomize,
                                        contentDescription = "Modèles"
                                    )
                                },
                                label = { Text("Modèles") },
                                modifier = Modifier.testTag("nav_templates")
                            )
                            NavigationBarItem(
                                selected = currentTab == MainTab.HISTORY || currentTab == MainTab.SETTINGS,
                                onClick = { showMoreSheet = true },
                                icon = {
                                    Icon(
                                        if (currentTab == MainTab.HISTORY || currentTab == MainTab.SETTINGS) Icons.Rounded.MoreHoriz else Icons.Outlined.MoreHoriz,
                                        contentDescription = "Plus"
                                    )
                                },
                                label = { Text("Plus") },
                                modifier = Modifier.testTag("nav_more")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            modifier = Modifier.windowInsetsPadding(WindowInsets(0))
                        ) {
                            Spacer(Modifier.height(8.dp))
                            NavigationRailItem(
                                selected = currentTab == MainTab.HOME,
                                onClick = { viewModel.navigateToTab(MainTab.HOME) },
                                icon = { Icon(if (currentTab == MainTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home, contentDescription = "Accueil") },
                                label = { Text("Accueil") }
                            )
                            NavigationRailItem(
                                selected = currentTab == MainTab.CREATE,
                                onClick = { viewModel.navigateToTab(MainTab.CREATE) },
                                icon = { Icon(if (currentTab == MainTab.CREATE) Icons.Rounded.PostAdd else Icons.Outlined.PostAdd, contentDescription = "Créer") },
                                label = { Text("Créer") }
                            )
                            NavigationRailItem(
                                selected = currentTab == MainTab.EQUIPMENT,
                                onClick = { viewModel.navigateToTab(MainTab.EQUIPMENT) },
                                icon = { Icon(if (currentTab == MainTab.EQUIPMENT) Icons.Rounded.Inventory2 else Icons.Outlined.Inventory2, contentDescription = "Équipements") },
                                label = { Text("Équipements") }
                            )
                            NavigationRailItem(
                                selected = currentTab == MainTab.TEMPLATES,
                                onClick = { viewModel.navigateToTab(MainTab.TEMPLATES) },
                                icon = { Icon(if (currentTab == MainTab.TEMPLATES) Icons.Rounded.DashboardCustomize else Icons.Outlined.DashboardCustomize, contentDescription = "Modèles") },
                                label = { Text("Modèles") }
                            )
                            NavigationRailItem(
                                selected = currentTab == MainTab.HISTORY,
                                onClick = { viewModel.navigateToTab(MainTab.HISTORY) },
                                icon = { Icon(if (currentTab == MainTab.HISTORY) Icons.Rounded.History else Icons.Outlined.History, contentDescription = "Historique") },
                                label = { Text("Historique") }
                            )
                            NavigationRailItem(
                                selected = currentTab == MainTab.SETTINGS,
                                onClick = { viewModel.navigateToTab(MainTab.SETTINGS) },
                                icon = { Icon(if (currentTab == MainTab.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings, contentDescription = "Paramètres") },
                                label = { Text("Paramètres") }
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            MainTab.HOME -> HomeScreen(
                                settings = settings,
                                equipmentCount = equipmentCount,
                                historyCount = historyCount,
                                batchCount = printBatch.size,
                                templates = templates,
                                recentLabels = recentHistory,
                                isWideScreen = isWideScreen,
                                onCreateCalibration = { viewModel.startNewLabel(LabelType.CALIBRATION) },
                                onCreateQualification = { viewModel.startNewLabel(LabelType.QUALIFICATION) },
                                onOpenImport = { viewModel.openSubScreen(SubScreen.IMPORT) },
                                onOpenSheetPrint = { viewModel.openSubScreen(SubScreen.SHEET_PRINT) },
                                onOpenEquipment = { viewModel.navigateToTab(MainTab.EQUIPMENT) },
                                onOpenTemplates = { viewModel.navigateToTab(MainTab.TEMPLATES) },
                                onOpenHistory = { viewModel.navigateToTab(MainTab.HISTORY) },
                                onUseTemplate = { tpl ->
                                    viewModel.applyTemplateToDraft(tpl)
                                    viewModel.navigateToTab(MainTab.CREATE)
                                },
                                onReopenHistoryLabel = { h ->
                                    viewModel.addHistoryToBatchAndOpenSheet(h)
                                }
                            )

                            MainTab.CREATE -> LabelCreatorScreen(
                                draft = draftLabel,
                                logoBitmap = logoBitmap,
                                contact = contactInfo,
                                equipmentList = equipmentList,
                                templates = templates,
                                isWideScreen = isWideScreen,
                                onSwitchType = viewModel::switchDraftType,
                                onUpdateDraft = viewModel::updateDraft,
                                onApplyTemplate = viewModel::applyTemplateToDraft,
                                onApplyEquipment = viewModel::applyEquipmentToDraft,
                                onApplyDimensions = viewModel::applyDraftDimensions,
                                onOpenDesigner = viewModel::openDesignerForDraft,
                                onSaveHistoryOnly = viewModel::saveDraftToHistoryOnly,
                                onAddToBatchAndOpenSheet = { viewModel.addDraftToBatchAndOpenSheet(true) }
                            )

                            MainTab.EQUIPMENT -> EquipmentScreen(
                                equipmentList = equipmentList,
                                historyList = historyList,
                                onSaveEquipment = { viewModel.saveEquipment(it) },
                                onDeleteEquipment = viewModel::deleteEquipment,
                                onCreateLabelFor = { eq, type -> viewModel.startNewLabel(type, eq) },
                                onOpenImport = { viewModel.openSubScreen(SubScreen.IMPORT) }
                            )

                            MainTab.TEMPLATES -> TemplatesScreen(
                                templates = templates,
                                logoBitmap = logoBitmap,
                                contact = contactInfo,
                                onUseTemplate = { tpl ->
                                    viewModel.applyTemplateToDraft(tpl)
                                    viewModel.navigateToTab(MainTab.CREATE)
                                },
                                onEditTemplate = viewModel::openDesignerForTemplate,
                                onCreateTemplate = viewModel::createBlankTemplate,
                                onDuplicateTemplate = viewModel::duplicateTemplate,
                                onRenameTemplate = viewModel::renameTemplate,
                                onDeleteTemplate = viewModel::deleteCustomTemplate,
                                onRestoreDefaults = viewModel::restoreDefaultTemplates
                            )

                            MainTab.HISTORY -> HistoryScreen(
                                historyList = historyList,
                                onReprintBatch = viewModel::addHistoryToBatchAndOpenSheet,
                                onCreateFromHistory = viewModel::loadHistoryIntoCreator,
                                onDeleteHistory = viewModel::deleteHistoryItem
                            )

                            MainTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                paperConfig = paperConfig,
                                onSaveSettings = viewModel::saveCompanySettings,
                                onChangeThemeMode = viewModel::setThemeMode,
                                onBuildBackupJson = { viewModel.repository.buildBackupJson() },
                                onRestoreBackupJson = { viewModel.repository.restoreFromBackupJson(it) },
                                onMessage = viewModel::emitMessage
                            )
                        }
                    }
                }
            }
        }

        if (showMoreSheet) {
            ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                    Text(
                        "AMEX Label Manager",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("Historique") },
                        supportingContent = { Text("Archive des étiquettes générées ($historyCount)") },
                        leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showMoreSheet = false
                            viewModel.navigateToTab(MainTab.HISTORY)
                        }
                    )
                    ListItem(
                        headlineContent = { Text("Paramètres & sauvegarde") },
                        supportingContent = { Text("Société AMEX, logo, thème et JSON") },
                        leadingContent = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showMoreSheet = false
                            viewModel.navigateToTab(MainTab.SETTINGS)
                        }
                    )
                    ListItem(
                        headlineContent = { Text("Planche A4 & Impression") },
                        supportingContent = { Text("${printBatch.size} étiquette(s) dans le lot") },
                        leadingContent = { Icon(Icons.Rounded.Print, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showMoreSheet = false
                            viewModel.openSubScreen(SubScreen.SHEET_PRINT)
                        }
                    )
                    ListItem(
                        headlineContent = { Text("Importer Excel / CSV") },
                        supportingContent = { Text("Chargement par lot et modèles CSV") },
                        leadingContent = { Icon(Icons.Rounded.UploadFile, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showMoreSheet = false
                            viewModel.openSubScreen(SubScreen.IMPORT)
                        }
                    )
                }
            }
        }
    }
}
