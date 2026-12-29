package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AmexDatabase
import com.example.data.AmexRepository
import com.example.data.CompanySettingsEntity
import com.example.data.EquipmentEntity
import com.example.data.LabelHistoryEntity
import com.example.data.LabelTemplateEntity
import com.example.domain.CalibrationStatus
import com.example.domain.DateCalculator
import com.example.domain.DateMode
import com.example.domain.DurationUnit
import com.example.domain.ImportRow
import com.example.domain.ImportTargetField
import com.example.domain.LabelData
import com.example.domain.LabelLayoutConfig
import com.example.domain.LabelType
import com.example.domain.LayoutSerializer
import com.example.domain.PaperConfig
import com.example.domain.QualificationStatus
import com.example.engine.LabelRenderer
import com.example.engine.ParsedSheet
import com.example.engine.ParsedSpreadsheet
import com.example.engine.SpreadsheetImporter
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab(val label: String) {
    HOME("Accueil"),
    CREATE("Créer"),
    EQUIPMENT("Équipements"),
    TEMPLATES("Modèles"),
    HISTORY("Historique"),
    SETTINGS("Paramètres")
}

enum class SubScreen {
    NONE,
    DESIGNER,
    SHEET_PRINT,
    IMPORT
}

data class ImportWizardState(
    val spreadsheet: ParsedSpreadsheet? = null,
    val selectedSheetIndex: Int = 0,
    val targetType: LabelType = LabelType.CALIBRATION,
    val columnMapping: Map<Int, ImportTargetField> = emptyMap(),
    val rows: List<ImportRow> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val activeSheet: ParsedSheet?
        get() = spreadsheet?.sheets?.getOrNull(selectedSheetIndex)
}

data class DesignerState(
    val editingTemplateId: Long? = null,
    val editingTemplateName: String = "",
    val editingTemplateIsDefault: Boolean = false,
    val labelType: LabelType = LabelType.CALIBRATION,
    val layout: LabelLayoutConfig = LabelLayoutConfig.defaultFor(LabelType.CALIBRATION),
    val returnToCreator: Boolean = true
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AmexDatabase.getInstance(application)
    val repository = AmexRepository(db)

    val allEquipment: StateFlow<List<EquipmentEntity>> = repository.allEquipment
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val equipmentCount: StateFlow<Int> = repository.equipmentCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val allTemplates: StateFlow<List<LabelTemplateEntity>> = repository.allTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allHistory: StateFlow<List<LabelHistoryEntity>> = repository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentHistory: StateFlow<List<LabelHistoryEntity>> = repository.recentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val historyCount: StateFlow<Int> = repository.historyCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val companySettings: StateFlow<CompanySettingsEntity> = repository.companySettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompanySettingsEntity())

    private val _currentTab = MutableStateFlow(MainTab.HOME)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _subScreen = MutableStateFlow(SubScreen.NONE)
    val subScreen: StateFlow<SubScreen> = _subScreen.asStateFlow()

    private val _logoBitmap = MutableStateFlow<Bitmap?>(null)
    val logoBitmap: StateFlow<Bitmap?> = _logoBitmap.asStateFlow()

    private val today = DateCalculator.todayFormatted()
    private val _draftLabel = MutableStateFlow(
        LabelData(
            type = LabelType.CALIBRATION,
            realizationDate = "",
            dueDate = "",
            statusText = CalibrationStatus.CONFORME.displayName,
            isPass = true,
            dateMode = DateMode.AUTO,
            validityValue = 1,
            validityUnit = DurationUnit.YEARS,
            templateName = "Étalonnage AMEX",
            layout = LabelLayoutConfig.defaultFor(LabelType.CALIBRATION, 55f, 25f)
        )
    )
    val draftLabel: StateFlow<LabelData> = _draftLabel.asStateFlow()

    private val _printBatch = MutableStateFlow<List<LabelData>>(emptyList())
    val printBatch: StateFlow<List<LabelData>> = _printBatch.asStateFlow()

    private val _paperConfig = MutableStateFlow(PaperConfig())
    val paperConfig: StateFlow<PaperConfig> = _paperConfig.asStateFlow()

    private val _showCropGuides = MutableStateFlow(true)
    val showCropGuides: StateFlow<Boolean> = _showCropGuides.asStateFlow()

    private val _designerState = MutableStateFlow(DesignerState())
    val designerState: StateFlow<DesignerState> = _designerState.asStateFlow()

    private val _importState = MutableStateFlow(ImportWizardState())
    val importState: StateFlow<ImportWizardState> = _importState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.ensureDefaultsPresent()
            }
        }
        viewModelScope.launch {
            companySettings.collect { settings ->
                val bmp = withContext(Dispatchers.IO) {
                    LabelRenderer.loadLogoBitmap(getApplication(), settings.customLogoUri)
                }
                _logoBitmap.value = bmp
            }
        }
    }

    fun emitMessage(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    fun navigateToTab(tab: MainTab) {
        _subScreen.value = SubScreen.NONE
        _currentTab.value = tab
    }

    fun openSubScreen(screen: SubScreen) {
        _subScreen.value = screen
    }

    fun closeSubScreen() {
        _subScreen.value = SubScreen.NONE
    }

    fun startNewLabel(type: LabelType, equipment: EquipmentEntity? = null) {
        val matchingTemplate = allTemplates.value.firstOrNull {
            it.type == type.name && it.isDefault
        } ?: allTemplates.value.firstOrNull { it.type == type.name }

        val layout = matchingTemplate?.let {
            LayoutSerializer.fromJson(it.layoutJson, type)
        } ?: LabelLayoutConfig.defaultFor(type, 50f, 20f)

        val realDate = DateCalculator.todayFormatted()
        val dueDate = DateCalculator.calculateDueDate(realDate, 1, DurationUnit.YEARS) ?: realDate
        val status = if (type == LabelType.CALIBRATION) {
            CalibrationStatus.CONFORME.displayName
        } else {
            QualificationStatus.QUALIFIE.displayName
        }

        _draftLabel.value = LabelData(
            type = type,
            designation = equipment?.designation.orEmpty(),
            serialNumber = equipment?.serialNumber.orEmpty(),
            internalCode = equipment?.internalCode.orEmpty(),
            referenceNumber = "",
            realizationDate = realDate,
            dueDate = dueDate,
            statusText = status,
            isPass = true,
            dateMode = DateMode.AUTO,
            validityValue = 1,
            validityUnit = DurationUnit.YEARS,
            manualOverride = false,
            templateId = matchingTemplate?.id,
            templateName = matchingTemplate?.name ?: if (type == LabelType.CALIBRATION) "Étalonnage AMEX" else "Qualification AMEX",
            layout = layout,
            copies = 1,
            equipmentId = equipment?.id
        )
        _subScreen.value = SubScreen.NONE
        _currentTab.value = MainTab.CREATE
    }

    fun updateDraft(transform: (LabelData) -> LabelData) {
        _draftLabel.update(transform)
    }

    fun switchDraftType(newType: LabelType) {
        _draftLabel.update { cur ->
            if (cur.type == newType) return@update cur
            val tpl = allTemplates.value.firstOrNull { it.type == newType.name && it.isDefault }
                ?: allTemplates.value.firstOrNull { it.type == newType.name }
            val layout = tpl?.let { LayoutSerializer.fromJson(it.layoutJson, newType) }
                ?: LabelLayoutConfig.defaultFor(newType, cur.layout.widthMm, cur.layout.heightMm)
            val status = if (newType == LabelType.CALIBRATION) {
                if (cur.isPass) CalibrationStatus.CONFORME.displayName else CalibrationStatus.NON_CONFORME.displayName
            } else {
                if (cur.isPass) QualificationStatus.QUALIFIE.displayName else QualificationStatus.NON_QUALIFIE.displayName
            }
            cur.copy(
                type = newType,
                statusText = status,
                templateId = tpl?.id,
                templateName = tpl?.name ?: if (newType == LabelType.CALIBRATION) "Étalonnage AMEX" else "Qualification AMEX",
                layout = layout
            )
        }
    }

    fun applyTemplateToDraft(template: LabelTemplateEntity) {
        val type = LabelType.fromName(template.type)
        val layout = LayoutSerializer.fromJson(template.layoutJson, type)
        _draftLabel.update { cur ->
            val status = if (cur.type == type) cur.statusText else {
                if (type == LabelType.CALIBRATION) CalibrationStatus.CONFORME.displayName
                else QualificationStatus.QUALIFIE.displayName
            }
            cur.copy(
                type = type,
                statusText = status,
                isPass = if (cur.type == type) cur.isPass else true,
                templateId = template.id,
                templateName = template.name,
                layout = layout
            )
        }
    }

    fun applyEquipmentToDraft(eq: EquipmentEntity) {
        _draftLabel.update { cur ->
            cur.copy(
                equipmentId = eq.id,
                designation = eq.designation,
                serialNumber = eq.serialNumber,
                internalCode = eq.internalCode
            )
        }
    }

    fun applyDraftDimensions(widthMm: Float, heightMm: Float) {
        val w = widthMm.coerceIn(15f, 200f)
        val h = heightMm.coerceIn(8f, 150f)
        _draftLabel.update { cur ->
            cur.copy(layout = cur.layout.copy(widthMm = w, heightMm = h))
        }
    }

    fun recalculateDraftDueDate() {
        _draftLabel.update { cur ->
            if (cur.dateMode == DateMode.AUTO && !cur.manualOverride) {
                val computed = DateCalculator.calculateDueDate(cur.realizationDate, cur.validityValue, cur.validityUnit)
                if (computed != null) cur.copy(dueDate = computed) else cur
            } else cur
        }
    }

    fun addDraftToBatchAndOpenSheet(saveToHistory: Boolean = true) {
        val label = _draftLabel.value
        val isClassic = label.layout.stylePreset == com.example.domain.LabelStylePreset.AMEX_CLASSIC
        if (!isClassic && label.designation.isBlank()) {
            emitMessage("Veuillez saisir la désignation de l’instrument / équipement.")
            return
        }
        if (label.realizationDate.isNotBlank() && !DateCalculator.isValidDate(label.realizationDate)) {
            emitMessage("Date de réalisation invalide (format attendu : JJ/MM/AAAA).")
            return
        }
        if (label.dueDate.isNotBlank() && !DateCalculator.isValidDate(label.dueDate)) {
            emitMessage("Prochaine échéance invalide (format attendu : JJ/MM/AAAA).")
            return
        }

        val fresh = label.copy(
            id = java.util.UUID.randomUUID().toString(),
            designation = label.designation.ifBlank {
                if (label.internalCode.isNotBlank()) "ID ${label.internalCode}"
                else if (label.referenceNumber.isNotBlank()) label.referenceNumber
                else "Étiquette ${label.type.displayName}"
            }
        )
        _printBatch.update { it + fresh }
        if (saveToHistory) {
            viewModelScope.launch {
                repository.recordLabelHistory(fresh)
            }
        }
        emitMessage("Étiquette ajoutée au lot A4 et enregistrée dans l’historique.")
        _subScreen.value = SubScreen.SHEET_PRINT
    }

    fun saveDraftToHistoryOnly() {
        val label = _draftLabel.value
        val isClassic = label.layout.stylePreset == com.example.domain.LabelStylePreset.AMEX_CLASSIC
        if (!isClassic && label.designation.isBlank()) {
            emitMessage("Veuillez saisir la désignation avant d’enregistrer.")
            return
        }
        viewModelScope.launch {
            val fresh = label.copy(
                id = java.util.UUID.randomUUID().toString(),
                designation = label.designation.ifBlank {
                    if (label.internalCode.isNotBlank()) "ID ${label.internalCode}"
                    else if (label.referenceNumber.isNotBlank()) label.referenceNumber
                    else "Étiquette ${label.type.displayName}"
                }
            )
            repository.recordLabelHistory(fresh)
            emitMessage("Étiquette enregistrée dans l’historique.")
        }
    }

    fun addHistoryToBatchAndOpenSheet(history: LabelHistoryEntity) {
        val type = LabelType.fromName(history.type)
        val layout = LayoutSerializer.fromJson(history.layoutJson, type)
        val label = LabelData(
            type = type,
            designation = history.designation,
            serialNumber = history.serialNumber,
            internalCode = history.internalCode,
            referenceNumber = history.referenceNumber,
            realizationDate = history.realizationDate,
            dueDate = history.dueDate,
            statusText = history.statusText,
            isPass = history.isPass,
            dateMode = DateMode.fromName(history.dateMode),
            validityValue = history.validityValue,
            validityUnit = DurationUnit.fromName(history.validityUnit),
            manualOverride = history.manualOverride,
            templateName = history.templateName,
            layout = layout,
            copies = 1,
            equipmentId = history.equipmentId
        )
        _printBatch.update { it + label }
        _subScreen.value = SubScreen.SHEET_PRINT
    }

    fun loadHistoryIntoCreator(history: LabelHistoryEntity) {
        val type = LabelType.fromName(history.type)
        val layout = LayoutSerializer.fromJson(history.layoutJson, type)
        _draftLabel.value = LabelData(
            type = type,
            designation = history.designation,
            serialNumber = history.serialNumber,
            internalCode = history.internalCode,
            referenceNumber = history.referenceNumber,
            realizationDate = DateCalculator.todayFormatted(),
            dueDate = DateCalculator.calculateDueDate(
                DateCalculator.todayFormatted(),
                history.validityValue,
                DurationUnit.fromName(history.validityUnit)
            ) ?: history.dueDate,
            statusText = history.statusText,
            isPass = history.isPass,
            dateMode = DateMode.fromName(history.dateMode),
            validityValue = history.validityValue,
            validityUnit = DurationUnit.fromName(history.validityUnit),
            manualOverride = false,
            templateName = history.templateName,
            layout = layout,
            copies = 1,
            equipmentId = history.equipmentId
        )
        _subScreen.value = SubScreen.NONE
        _currentTab.value = MainTab.CREATE
    }

    fun updatePaperConfig(config: PaperConfig) {
        _paperConfig.value = config
    }

    fun setShowCropGuides(show: Boolean) {
        _showCropGuides.value = show
    }

    fun updateBatchCopies(id: String, copies: Int) {
        _printBatch.update { list ->
            list.map { if (it.id == id) it.copy(copies = copies.coerceIn(1, 200)) else it }
        }
    }

    fun moveBatchItem(index: Int, delta: Int) {
        _printBatch.update { list ->
            val target = index + delta
            if (index !in list.indices || target !in list.indices) return@update list
            val mutable = list.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(target, item)
            mutable
        }
    }

    fun removeBatchItem(id: String) {
        _printBatch.update { it.filterNot { item -> item.id == id } }
    }

    fun clearBatch() {
        _printBatch.value = emptyList()
    }

    fun recordBatchPdfSaved(pdfUri: String?) {
        if (pdfUri.isNullOrBlank()) return
        val items = _printBatch.value
        viewModelScope.launch {
            items.forEach { repository.recordLabelHistory(it, pdfUri) }
        }
    }

    // Visual Designer
    fun openDesignerForDraft() {
        val draft = _draftLabel.value
        _designerState.value = DesignerState(
            editingTemplateId = draft.templateId,
            editingTemplateName = draft.templateName,
            editingTemplateIsDefault = false,
            labelType = draft.type,
            layout = draft.layout,
            returnToCreator = true
        )
        _subScreen.value = SubScreen.DESIGNER
    }

    fun openDesignerForTemplate(template: LabelTemplateEntity) {
        val type = LabelType.fromName(template.type)
        _designerState.value = DesignerState(
            editingTemplateId = template.id,
            editingTemplateName = template.name,
            editingTemplateIsDefault = template.isDefault,
            labelType = type,
            layout = LayoutSerializer.fromJson(template.layoutJson, type),
            returnToCreator = false
        )
        _subScreen.value = SubScreen.DESIGNER
    }

    fun updateDesignerLayout(transform: (LabelLayoutConfig) -> LabelLayoutConfig) {
        _designerState.update { it.copy(layout = transform(it.layout)) }
    }

    fun resetDesignerLayout() {
        _designerState.update {
            it.copy(layout = LabelLayoutConfig.defaultFor(it.labelType, it.layout.widthMm, it.layout.heightMm))
        }
    }

    fun applyDesignerToDraft() {
        val ds = _designerState.value
        if (ds.returnToCreator) {
            _draftLabel.update { it.copy(layout = ds.layout) }
            emitMessage("Mise en page appliquée à l’étiquette.")
            _subScreen.value = SubScreen.NONE
        } else {
            val id = ds.editingTemplateId ?: 0L
            viewModelScope.launch {
                val existing = allTemplates.value.firstOrNull { it.id == id }
                if (existing != null) {
                    repository.saveTemplate(
                        existing.copy(
                            widthMm = ds.layout.widthMm,
                            heightMm = ds.layout.heightMm,
                            layoutJson = LayoutSerializer.toJson(ds.layout)
                        )
                    )
                    emitMessage("Modèle « ${existing.name} » mis à jour.")
                }
                _subScreen.value = SubScreen.NONE
            }
        }
    }

    fun saveDesignerAsCustomTemplate(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            emitMessage("Veuillez indiquer un nom pour le modèle.")
            return
        }
        val ds = _designerState.value
        viewModelScope.launch {
            val newId = repository.saveTemplate(
                LabelTemplateEntity(
                    name = clean,
                    type = ds.labelType.name,
                    widthMm = ds.layout.widthMm,
                    heightMm = ds.layout.heightMm,
                    layoutJson = LayoutSerializer.toJson(ds.layout),
                    isDefault = false
                )
            )
            if (ds.returnToCreator) {
                _draftLabel.update {
                    it.copy(layout = ds.layout, templateId = newId, templateName = clean)
                }
            }
            emitMessage("Modèle personnalisé « $clean » enregistré.")
            _subScreen.value = SubScreen.NONE
        }
    }

    // Equipment actions
    fun saveEquipment(item: EquipmentEntity, onResult: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveEquipment(item)
            emitMessage(if (item.id == 0L) "Équipement ajouté." else "Équipement mis à jour.")
            onResult(id)
        }
    }

    fun deleteEquipment(item: EquipmentEntity) {
        viewModelScope.launch {
            repository.deleteEquipment(item)
            emitMessage("Équipement supprimé.")
        }
    }

    // Template actions
    fun createBlankTemplate(name: String, type: LabelType, widthMm: Float, heightMm: Float) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val layout = LabelLayoutConfig.defaultFor(type, widthMm.coerceIn(15f, 200f), heightMm.coerceIn(8f, 150f))
        viewModelScope.launch {
            repository.saveTemplate(
                LabelTemplateEntity(
                    name = clean,
                    type = type.name,
                    widthMm = layout.widthMm,
                    heightMm = layout.heightMm,
                    layoutJson = LayoutSerializer.toJson(layout),
                    isDefault = false
                )
            )
            emitMessage("Modèle « $clean » créé.")
        }
    }

    fun renameTemplate(template: LabelTemplateEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty() || template.isDefault) return
        viewModelScope.launch {
            repository.saveTemplate(template.copy(name = clean))
            emitMessage("Modèle renommé.")
        }
    }

    fun duplicateTemplate(template: LabelTemplateEntity) {
        viewModelScope.launch {
            repository.duplicateTemplate(template)
            emitMessage("Modèle dupliqué.")
        }
    }

    fun deleteCustomTemplate(template: LabelTemplateEntity) {
        if (template.isDefault) {
            emitMessage("Les modèles par défaut AMEX sont protégés.")
            return
        }
        viewModelScope.launch {
            repository.deleteCustomTemplate(template.id)
            emitMessage("Modèle supprimé.")
        }
    }

    fun restoreDefaultTemplates() {
        viewModelScope.launch {
            repository.restoreDefaultTemplates()
            emitMessage("Modèles par défaut AMEX restaurés.")
        }
    }

    // History
    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
            emitMessage("Entrée supprimée de l’historique.")
        }
    }

    // Settings
    fun saveCompanySettings(settings: CompanySettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(settings)
            emitMessage("Paramètres AMEX enregistrés.")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.saveSettings(companySettings.value.copy(themeMode = mode.name))
        }
    }

    // Spreadsheet Import
    fun resetImportWizard() {
        _importState.value = ImportWizardState()
    }

    fun setImportTargetType(type: LabelType) {
        _importState.update { it.copy(targetType = type) }
    }

    fun loadSpreadsheetUri(uri: Uri) {
        val ctx = getApplication<Application>()
        val displayName = queryFileName(uri) ?: "import.csv"
        _importState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val parsedResult = withContext(Dispatchers.IO) {
                SpreadsheetImporter.parseUri(ctx, uri, displayName)
            }
            parsedResult.onSuccess { parsed ->
                val sheet = parsed.sheets.first()
                val autoMap = SpreadsheetImporter.autoMapColumns(sheet.headers)
                val existing = withContext(Dispatchers.IO) { repository.getAllEquipmentOnce() }
                val rows = SpreadsheetImporter.buildValidatedRows(sheet, autoMap, existing)
                _importState.value = ImportWizardState(
                    spreadsheet = parsed,
                    selectedSheetIndex = 0,
                    targetType = _importState.value.targetType,
                    columnMapping = autoMap,
                    rows = rows,
                    isLoading = false
                )
            }.onFailure { err ->
                _importState.update {
                    it.copy(isLoading = false, errorMessage = err.localizedMessage ?: "Erreur de lecture du fichier.")
                }
            }
        }
    }

    fun selectImportSheet(index: Int) {
        val sp = _importState.value.spreadsheet ?: return
        val sheet = sp.sheets.getOrNull(index) ?: return
        viewModelScope.launch {
            val autoMap = SpreadsheetImporter.autoMapColumns(sheet.headers)
            val existing = withContext(Dispatchers.IO) { repository.getAllEquipmentOnce() }
            val rows = SpreadsheetImporter.buildValidatedRows(sheet, autoMap, existing)
            _importState.update {
                it.copy(selectedSheetIndex = index, columnMapping = autoMap, rows = rows)
            }
        }
    }

    fun updateImportMapping(colIndex: Int, target: ImportTargetField) {
        val st = _importState.value
        val sheet = st.activeSheet ?: return
        val newMap = st.columnMapping.toMutableMap()
        if (target != ImportTargetField.NONE) {
            // Ensure unique mapping per field
            val existingKey = newMap.entries.firstOrNull { it.value == target }?.key
            if (existingKey != null && existingKey != colIndex) newMap.remove(existingKey)
        }
        if (target == ImportTargetField.NONE) newMap.remove(colIndex) else newMap[colIndex] = target

        viewModelScope.launch {
            val existing = withContext(Dispatchers.IO) { repository.getAllEquipmentOnce() }
            val rows = SpreadsheetImporter.buildValidatedRows(sheet, newMap, existing)
            _importState.update { it.copy(columnMapping = newMap, rows = rows) }
        }
    }

    fun toggleImportRow(rowNumber: Int) {
        _importState.update { st ->
            st.copy(
                rows = st.rows.map { r ->
                    if (r.rowNumber == rowNumber && !r.hasErrors) r.copy(selected = !r.selected) else r
                }
            )
        }
    }

    fun selectAllValidImportRows(selected: Boolean) {
        _importState.update { st ->
            st.copy(rows = st.rows.map { r -> if (!r.hasErrors) r.copy(selected = selected) else r })
        }
    }

    fun commitImport(generateLabels: Boolean) {
        val st = _importState.value
        val selected = st.rows.filter { it.selected && !it.hasErrors }
        if (selected.isEmpty()) {
            emitMessage("Aucune ligne valide sélectionnée pour l’importation.")
            return
        }
        viewModelScope.launch {
            val type = st.targetType
            val eqList = selected.map { r ->
                EquipmentEntity(
                    designation = r.designation,
                    serialNumber = r.serialNumber,
                    internalCode = r.internalCode,
                    category = r.category,
                    notes = r.notes,
                    lastCalibrationDate = if (type == LabelType.CALIBRATION) r.realizationDate else "",
                    nextCalibrationDate = if (type == LabelType.CALIBRATION) r.dueDate else "",
                    lastQualificationDate = if (type == LabelType.QUALIFICATION) r.realizationDate else "",
                    nextQualificationDate = if (type == LabelType.QUALIFICATION) r.dueDate else ""
                )
            }
            repository.saveEquipmentBatch(eqList)

            if (generateLabels) {
                val tpl = allTemplates.value.firstOrNull { it.type == type.name && it.isDefault }
                val layout = tpl?.let { LayoutSerializer.fromJson(it.layoutJson, type) }
                    ?: LabelLayoutConfig.defaultFor(type, 50f, 20f)
                val todayStr = DateCalculator.todayFormatted()
                val newLabels = selected.map { r ->
                    val statusFallback = if (type == LabelType.CALIBRATION) {
                        CalibrationStatus.CONFORME.displayName
                    } else {
                        QualificationStatus.QUALIFIE.displayName
                    }
                    val stText = r.statusText.ifBlank { statusFallback }
                    val pass = !stText.lowercase().contains("non")
                    val real = r.realizationDate.ifBlank { todayStr }
                    val due = r.dueDate.ifBlank {
                        DateCalculator.calculateDueDate(real, 1, DurationUnit.YEARS) ?: real
                    }
                    LabelData(
                        type = type,
                        designation = r.designation,
                        serialNumber = r.serialNumber,
                        internalCode = r.internalCode,
                        referenceNumber = r.referenceNumber,
                        realizationDate = real,
                        dueDate = due,
                        statusText = stText,
                        isPass = pass,
                        templateId = tpl?.id,
                        templateName = tpl?.name ?: if (type == LabelType.CALIBRATION) "Étalonnage AMEX" else "Qualification AMEX",
                        layout = layout,
                        copies = 1
                    )
                }
                _printBatch.update { it + newLabels }
                newLabels.forEach { repository.recordLabelHistory(it) }
                emitMessage("${selected.size} équipements importés et ${newLabels.size} étiquettes prêtes sur A4.")
                _subScreen.value = SubScreen.SHEET_PRINT
            } else {
                emitMessage("${selected.size} équipements importés dans la base locale.")
                _subScreen.value = SubScreen.NONE
                _currentTab.value = MainTab.EQUIPMENT
            }
            resetImportWizard()
        }
    }

    private fun queryFileName(uri: Uri): String? {
        return try {
            getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
