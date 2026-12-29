package com.example.data

import com.example.domain.LabelData
import com.example.domain.LabelType
import com.example.domain.LayoutSerializer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class AmexRepository(private val db: AmexDatabase) {

    val allEquipment: Flow<List<EquipmentEntity>> = db.equipmentDao().observeAll()
    val equipmentCount: Flow<Int> = db.equipmentDao().observeCount()
    val allTemplates: Flow<List<LabelTemplateEntity>> = db.templateDao().observeAll()
    val allHistory: Flow<List<LabelHistoryEntity>> = db.historyDao().observeAll()
    val recentHistory: Flow<List<LabelHistoryEntity>> = db.historyDao().observeRecent(6)
    val historyCount: Flow<Int> = db.historyDao().observeCount()
    val companySettings: Flow<CompanySettingsEntity> = db.settingsDao().observeSettings()
        .map { it ?: CompanySettingsEntity() }

    fun historyForEquipment(equipmentId: Long): Flow<List<LabelHistoryEntity>> =
        db.historyDao().observeForEquipment(equipmentId)

    suspend fun ensureDefaultsPresent() {
        if (db.settingsDao().getSettingsOnce() == null) {
            db.settingsDao().save(CompanySettingsEntity())
        }
        if (db.templateDao().countDefaults() < 2) {
            val existing = db.templateDao().getAllOnce().filter { it.isDefault }.map { it.name }.toSet()
            val missing = AmexDatabase.defaultTemplates().filter { it.name !in existing }
            if (missing.isNotEmpty()) db.templateDao().insertAll(missing)
        }
    }

    suspend fun restoreDefaultTemplates() {
        val defaults = AmexDatabase.defaultTemplates()
        val existingDefaults = db.templateDao().getAllOnce().filter { it.isDefault }
        defaults.forEach { fresh ->
            val current = existingDefaults.firstOrNull { it.type == fresh.type && it.name == fresh.name }
            if (current != null) {
                db.templateDao().update(
                    current.copy(
                        widthMm = fresh.widthMm,
                        heightMm = fresh.heightMm,
                        layoutJson = fresh.layoutJson,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                db.templateDao().insert(fresh)
            }
        }
    }

    // Equipment
    suspend fun saveEquipment(item: EquipmentEntity): Long {
        val now = System.currentTimeMillis()
        return if (item.id == 0L) {
            db.equipmentDao().insert(item.copy(createdAt = now, updatedAt = now))
        } else {
            db.equipmentDao().update(item.copy(updatedAt = now))
            item.id
        }
    }

    suspend fun saveEquipmentBatch(items: List<EquipmentEntity>) {
        val now = System.currentTimeMillis()
        db.equipmentDao().insertAll(items.map { it.copy(createdAt = now, updatedAt = now) })
    }

    suspend fun deleteEquipment(item: EquipmentEntity) = db.equipmentDao().delete(item)

    suspend fun findDuplicates(serialNumber: String, internalCode: String, excludeId: Long = 0L): List<EquipmentEntity> {
        val sn = serialNumber.trim().lowercase()
        val code = internalCode.trim().lowercase()
        if (sn.isEmpty() && code.isEmpty()) return emptyList()
        return db.equipmentDao().getAllOnce().filter { e ->
            e.id != excludeId && (
                (sn.isNotEmpty() && e.serialNumber.trim().lowercase() == sn) ||
                (code.isNotEmpty() && e.internalCode.trim().lowercase() == code)
            )
        }
    }

    suspend fun getAllEquipmentOnce(): List<EquipmentEntity> = db.equipmentDao().getAllOnce()

    // Templates
    suspend fun saveTemplate(template: LabelTemplateEntity): Long {
        val now = System.currentTimeMillis()
        return if (template.id == 0L) {
            db.templateDao().insert(template.copy(createdAt = now, updatedAt = now))
        } else {
            db.templateDao().update(template.copy(updatedAt = now))
            template.id
        }
    }

    suspend fun duplicateTemplate(template: LabelTemplateEntity): Long {
        return db.templateDao().insert(
            template.copy(
                id = 0,
                name = "${template.name} (copie)",
                isDefault = false,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomTemplate(id: Long) = db.templateDao().deleteCustomById(id)

    // History
    suspend fun recordLabelHistory(label: LabelData, pdfUri: String? = null) {
        val entity = LabelHistoryEntity(
            labelUid = label.id,
            type = label.type.name,
            equipmentId = label.equipmentId,
            designation = label.designation,
            serialNumber = label.serialNumber,
            internalCode = label.internalCode,
            referenceNumber = label.referenceNumber,
            realizationDate = label.realizationDate,
            dueDate = label.dueDate,
            statusText = label.statusText,
            isPass = label.isPass,
            dateMode = label.dateMode.name,
            validityValue = label.validityValue,
            validityUnit = label.validityUnit.name,
            manualOverride = label.manualOverride,
            widthMm = label.layout.widthMm,
            heightMm = label.layout.heightMm,
            templateName = label.templateName,
            layoutJson = LayoutSerializer.toJson(label.layout),
            pdfUri = pdfUri
        )
        db.historyDao().insert(entity)

        // Update matching equipment last/next date non-destructively
        if (label.equipmentId != null) {
            val eq = db.equipmentDao().getById(label.equipmentId)
            if (eq != null) {
                val updated = if (label.type == LabelType.CALIBRATION) {
                    eq.copy(
                        lastCalibrationDate = label.realizationDate,
                        nextCalibrationDate = label.dueDate,
                        updatedAt = System.currentTimeMillis()
                    )
                } else {
                    eq.copy(
                        lastQualificationDate = label.realizationDate,
                        nextQualificationDate = label.dueDate,
                        updatedAt = System.currentTimeMillis()
                    )
                }
                db.equipmentDao().update(updated)
            }
        }
    }

    suspend fun deleteHistoryItem(id: Long) = db.historyDao().deleteById(id)

    // Settings
    suspend fun saveSettings(settings: CompanySettingsEntity) {
        db.settingsDao().save(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    // Complete JSON Backup & Restore (atomic offline snapshot)
    suspend fun buildBackupJson(): String {
        val root = JSONObject()
        root.put("app", "AMEX Label Manager Android")
        root.put("backupVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val settings = db.settingsDao().getSettingsOnce() ?: CompanySettingsEntity()
        root.put("settings", JSONObject().apply {
            put("companyName", settings.companyName)
            put("website", settings.website)
            put("email", settings.email)
            put("phone", settings.phone)
            put("address", settings.address)
            put("customLogoUri", settings.customLogoUri ?: "")
            put("themeMode", settings.themeMode)
        })

        val eqArr = JSONArray()
        db.equipmentDao().getAllOnce().forEach { e ->
            eqArr.put(JSONObject().apply {
                put("id", e.id)
                put("designation", e.designation)
                put("serialNumber", e.serialNumber)
                put("internalCode", e.internalCode)
                put("category", e.category)
                put("notes", e.notes)
                put("lastCalibrationDate", e.lastCalibrationDate)
                put("nextCalibrationDate", e.nextCalibrationDate)
                put("lastQualificationDate", e.lastQualificationDate)
                put("nextQualificationDate", e.nextQualificationDate)
                put("createdAt", e.createdAt)
                put("updatedAt", e.updatedAt)
            })
        }
        root.put("equipment", eqArr)

        val tplArr = JSONArray()
        db.templateDao().getAllOnce().forEach { t ->
            tplArr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("type", t.type)
                put("widthMm", t.widthMm.toDouble())
                put("heightMm", t.heightMm.toDouble())
                put("layoutJson", t.layoutJson)
                put("isDefault", t.isDefault)
                put("createdAt", t.createdAt)
                put("updatedAt", t.updatedAt)
            })
        }
        root.put("templates", tplArr)

        val histArr = JSONArray()
        db.historyDao().getAllOnce().forEach { h ->
            histArr.put(JSONObject().apply {
                put("id", h.id)
                put("labelUid", h.labelUid)
                put("type", h.type)
                put("equipmentId", h.equipmentId ?: -1L)
                put("designation", h.designation)
                put("serialNumber", h.serialNumber)
                put("internalCode", h.internalCode)
                put("referenceNumber", h.referenceNumber)
                put("realizationDate", h.realizationDate)
                put("dueDate", h.dueDate)
                put("statusText", h.statusText)
                put("isPass", h.isPass)
                put("dateMode", h.dateMode)
                put("validityValue", h.validityValue)
                put("validityUnit", h.validityUnit)
                put("manualOverride", h.manualOverride)
                put("widthMm", h.widthMm.toDouble())
                put("heightMm", h.heightMm.toDouble())
                put("templateName", h.templateName)
                put("layoutJson", h.layoutJson)
                put("pdfUri", h.pdfUri ?: "")
                put("createdAt", h.createdAt)
            })
        }
        root.put("history", histArr)
        return root.toString(2)
    }

    suspend fun restoreFromBackupJson(json: String): Result<String> {
        return try {
            val root = JSONObject(json)
            if (!root.has("backupVersion") || !root.has("equipment")) {
                return Result.failure(IllegalArgumentException("Fichier de sauvegarde AMEX invalide ou corrompu."))
            }

            val settingsObj = root.optJSONObject("settings")
            if (settingsObj != null) {
                db.settingsDao().save(
                    CompanySettingsEntity(
                        id = 1,
                        companyName = settingsObj.optString("companyName", "AMEX Engineering"),
                        website = settingsObj.optString("website", "amex-engineering.com"),
                        email = settingsObj.optString("email", "info@amex-engineering.com"),
                        phone = settingsObj.optString("phone", "07 84 77 20 21"),
                        address = settingsObj.optString("address", ""),
                        customLogoUri = settingsObj.optString("customLogoUri", "").ifBlank { null },
                        themeMode = settingsObj.optString("themeMode", "SYSTEM"),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }

            val eqList = buildList {
                val arr = root.getJSONArray("equipment")
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        EquipmentEntity(
                            id = o.optLong("id", 0),
                            designation = o.optString("designation"),
                            serialNumber = o.optString("serialNumber"),
                            internalCode = o.optString("internalCode"),
                            category = o.optString("category"),
                            notes = o.optString("notes"),
                            lastCalibrationDate = o.optString("lastCalibrationDate"),
                            nextCalibrationDate = o.optString("nextCalibrationDate"),
                            lastQualificationDate = o.optString("lastQualificationDate"),
                            nextQualificationDate = o.optString("nextQualificationDate"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val tplList = buildList {
                val arr = root.optJSONArray("templates") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        LabelTemplateEntity(
                            id = o.optLong("id", 0),
                            name = o.optString("name", "Modèle"),
                            type = o.optString("type", LabelType.CALIBRATION.name),
                            widthMm = o.optDouble("widthMm", 50.0).toFloat(),
                            heightMm = o.optDouble("heightMm", 20.0).toFloat(),
                            layoutJson = o.optString("layoutJson"),
                            isDefault = o.optBoolean("isDefault", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val histList = buildList {
                val arr = root.optJSONArray("history") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val eqId = o.optLong("equipmentId", -1L).takeIf { it > 0 }
                    add(
                        LabelHistoryEntity(
                            id = o.optLong("id", 0),
                            labelUid = o.optString("labelUid", java.util.UUID.randomUUID().toString()),
                            type = o.optString("type", LabelType.CALIBRATION.name),
                            equipmentId = eqId,
                            designation = o.optString("designation"),
                            serialNumber = o.optString("serialNumber"),
                            internalCode = o.optString("internalCode"),
                            referenceNumber = o.optString("referenceNumber"),
                            realizationDate = o.optString("realizationDate"),
                            dueDate = o.optString("dueDate"),
                            statusText = o.optString("statusText"),
                            isPass = o.optBoolean("isPass", true),
                            dateMode = o.optString("dateMode", "AUTO"),
                            validityValue = o.optInt("validityValue", 1),
                            validityUnit = o.optString("validityUnit", "YEARS"),
                            manualOverride = o.optBoolean("manualOverride", false),
                            widthMm = o.optDouble("widthMm", 50.0).toFloat(),
                            heightMm = o.optDouble("heightMm", 20.0).toFloat(),
                            templateName = o.optString("templateName", "AMEX"),
                            layoutJson = o.optString("layoutJson"),
                            pdfUri = o.optString("pdfUri", "").ifBlank { null },
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            db.equipmentDao().deleteAll()
            db.templateDao().deleteAll()
            db.historyDao().deleteAll()

            if (eqList.isNotEmpty()) db.equipmentDao().insertAll(eqList)
            if (tplList.isNotEmpty()) db.templateDao().insertAll(tplList)
            if (histList.isNotEmpty()) db.historyDao().insertAll(histList)
            ensureDefaultsPresent()

            Result.success("Restauration réussie : ${eqList.size} équipements, ${tplList.size} modèles, ${histList.size} étiquettes.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
