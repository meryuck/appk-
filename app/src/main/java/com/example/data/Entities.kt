package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "equipment")
data class EquipmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val designation: String,
    val serialNumber: String = "",
    val internalCode: String = "",
    val category: String = "",
    val notes: String = "",
    val lastCalibrationDate: String = "",
    val nextCalibrationDate: String = "",
    val lastQualificationDate: String = "",
    val nextQualificationDate: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "label_templates")
data class LabelTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // CALIBRATION or QUALIFICATION
    val widthMm: Float,
    val heightMm: Float,
    val layoutJson: String,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "label_history")
data class LabelHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val labelUid: String,
    val type: String, // CALIBRATION or QUALIFICATION
    val equipmentId: Long? = null,
    val designation: String,
    val serialNumber: String = "",
    val internalCode: String = "",
    val referenceNumber: String = "",
    val realizationDate: String,
    val dueDate: String,
    val statusText: String,
    val isPass: Boolean = true,
    val dateMode: String = "AUTO",
    val validityValue: Int = 1,
    val validityUnit: String = "YEARS",
    val manualOverride: Boolean = false,
    val widthMm: Float,
    val heightMm: Float,
    val templateName: String,
    val layoutJson: String,
    val pdfUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "company_settings")
data class CompanySettingsEntity(
    @PrimaryKey val id: Int = 1,
    val companyName: String = "AMEX Engineering",
    val website: String = "amex-engineering.com",
    val email: String = "info@amex-engineering.com",
    val phone: String = "07 84 77 20 21",
    val address: String = "",
    val customLogoUri: String? = null,
    val themeMode: String = "SYSTEM",
    val updatedAt: Long = System.currentTimeMillis()
)
