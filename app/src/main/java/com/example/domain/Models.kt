package com.example.domain

enum class LabelType(val displayName: String, val shortName: String) {
    CALIBRATION("Étalonnage", "ÉTAL."),
    QUALIFICATION("Qualification", "QUAL.");

    companion object {
        fun fromName(name: String?): LabelType =
            entries.firstOrNull { it.name == name } ?: CALIBRATION
    }
}

enum class DateMode(val displayName: String) {
    FIXED("Date fixe"),
    AUTO("Calcul automatique");

    companion object {
        fun fromName(name: String?): DateMode =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}

enum class DurationUnit(val displayName: String, val singular: String) {
    DAYS("Jours", "jour"),
    MONTHS("Mois", "mois"),
    YEARS("Ans", "an");

    companion object {
        fun fromName(name: String?): DurationUnit =
            entries.firstOrNull { it.name == name } ?: YEARS
    }
}

enum class CalibrationStatus(val displayName: String, val isPass: Boolean) {
    CONFORME("Conforme", true),
    NON_CONFORME("Non conforme", false);

    companion object {
        fun fromName(name: String?): CalibrationStatus =
            entries.firstOrNull { it.name == name } ?: CONFORME
    }
}

enum class QualificationStatus(val displayName: String, val isPass: Boolean) {
    QUALIFIE("Qualifié", true),
    NON_QUALIFIE("Non qualifié", false);

    companion object {
        fun fromName(name: String?): QualificationStatus =
            entries.firstOrNull { it.name == name } ?: QUALIFIE
    }
}

enum class LabelFontFamily(val displayName: String) {
    SANS("Sans-serif"),
    MONO("Monospace"),
    SERIF("Serif");

    companion object {
        fun fromName(name: String?): LabelFontFamily =
            entries.firstOrNull { it.name == name } ?: SANS
    }
}

enum class LabelTextAlign(val displayName: String) {
    LEFT("Gauche"),
    CENTER("Centre"),
    RIGHT("Droite");

    companion object {
        fun fromName(name: String?): LabelTextAlign =
            entries.firstOrNull { it.name == name } ?: LEFT
    }
}

enum class LabelFieldKey(
    val defaultCaptionCal: String,
    val defaultCaptionQual: String,
    val displayName: String
) {
    TITLE("ÉTALONNAGE", "QUALIFICATION", "Titre bandeau"),
    DESIGNATION("Désig.", "Équip.", "Désignation"),
    SERIAL("N° Série", "N° Série", "Numéro de série"),
    INTERNAL_CODE("Code", "Code", "Code interne"),
    REFERENCE_NO("Certif.", "Rapport", "N° certificat / rapport"),
    REALIZATION_DATE("Date", "Date", "Date de réalisation"),
    DUE_DATE("Proch.", "Proch.", "Prochaine échéance"),
    STATUS("Résultat", "Statut", "Résultat / Statut");

    fun defaultCaption(type: LabelType): String =
        if (type == LabelType.CALIBRATION) defaultCaptionCal else defaultCaptionQual

    companion object {
        fun fromName(name: String?): LabelFieldKey? =
            entries.firstOrNull { it.name == name }
    }
}

data class FieldLayoutItem(
    val key: LabelFieldKey,
    val visible: Boolean = true,
    val caption: String = key.defaultCaptionCal,
    val order: Int = 0,
    /** Normalized offset relative to label width/height (-0.4f..+0.4f) for precise drag/nudge placement */
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val fontSizeScale: Float = 1f,
    val bold: Boolean = false
)

enum class LabelStylePreset(val displayName: String) {
    AMEX_CLASSIC("Classique AMEX"),
    MODERN_METROLOGY("Moderne");

    companion object {
        fun fromName(name: String?): LabelStylePreset =
            entries.firstOrNull { it.name == name } ?: AMEX_CLASSIC
    }
}

data class CompanyContactInfo(
    val website: String = "amex-engineering.com",
    val phone: String = "07 84 77 20 21",
    val email: String = "info@amex-engineering.com"
)

data class PresetLabelSize(
    val label: String,
    val widthMm: Float,
    val heightMm: Float
)

val PRESET_LABEL_SIZES = listOf(
    PresetLabelSize("55 × 25 mm", 55f, 25f),
    PresetLabelSize("50 × 20 mm", 50f, 20f),
    PresetLabelSize("50 × 15 mm", 50f, 15f),
    PresetLabelSize("40 × 12 mm", 40f, 12f),
    PresetLabelSize("60 × 30 mm", 60f, 30f),
)

data class LabelLayoutConfig(
    val stylePreset: LabelStylePreset = LabelStylePreset.AMEX_CLASSIC,
    val widthMm: Float = 55f,
    val heightMm: Float = 25f,
    val marginLeftMm: Float = 3.0f,
    val marginRightMm: Float = 3.0f,
    val marginTopMm: Float = 2.0f,
    val marginBottomMm: Float = 2.0f,
    val showBorder: Boolean = true,
    val borderWidthMm: Float = 0.65f,
    val cornerRadiusMm: Float = 4.2f,
    val showAccentBar: Boolean = false,
    val showContactBlock: Boolean = true,
    val showDottedLeaders: Boolean = true,
    val showLogo: Boolean = true,
    val logoSizeMm: Float = 14.0f,
    /** Normalized logo center relative to usable box (0f = left, 1f = right) */
    val logoPosXFraction: Float = 0.0f,
    val logoPosYFraction: Float = 0.0f,
    val fontFamily: LabelFontFamily = LabelFontFamily.SANS,
    val baseFontSizePt: Float = 6.2f,
    val lineSpacingFactor: Float = 1.25f,
    val textAlign: LabelTextAlign = LabelTextAlign.LEFT,
    val textBlockOffsetXFraction: Float = 0f,
    val textBlockOffsetYFraction: Float = 0f,
    val fields: List<FieldLayoutItem> = defaultFieldsFor(LabelType.CALIBRATION)
) {
    companion object {
        fun defaultFieldsFor(type: LabelType): List<FieldLayoutItem> = listOf(
            FieldLayoutItem(
                LabelFieldKey.REFERENCE_NO,
                visible = true,
                caption = if (type == LabelType.CALIBRATION) "N° CERTIFICAT" else "N° RAPPORT",
                order = 0,
                fontSizeScale = 1.0f,
                bold = false
            ),
            FieldLayoutItem(
                LabelFieldKey.INTERNAL_CODE,
                visible = true,
                caption = "ID",
                order = 1,
                fontSizeScale = 1.0f,
                bold = false
            ),
            FieldLayoutItem(
                LabelFieldKey.REALIZATION_DATE,
                visible = true,
                caption = "DATE",
                order = 2,
                fontSizeScale = 1.0f,
                bold = false
            ),
            FieldLayoutItem(
                LabelFieldKey.DUE_DATE,
                visible = true,
                caption = "PROCHAIN DATE",
                order = 3,
                fontSizeScale = 1.0f,
                bold = false
            ),
            FieldLayoutItem(
                LabelFieldKey.DESIGNATION,
                visible = false,
                caption = if (type == LabelType.CALIBRATION) "INSTRUMENT" else "ÉQUIPEMENT",
                order = 4,
                fontSizeScale = 0.95f,
                bold = true
            ),
            FieldLayoutItem(
                LabelFieldKey.SERIAL,
                visible = false,
                caption = "N° SÉRIE",
                order = 5,
                fontSizeScale = 0.95f,
                bold = false
            ),
            FieldLayoutItem(
                LabelFieldKey.STATUS,
                visible = false,
                caption = if (type == LabelType.CALIBRATION) "RÉSULTAT" else "STATUT",
                order = 6,
                fontSizeScale = 0.95f,
                bold = true
            ),
            FieldLayoutItem(
                LabelFieldKey.TITLE,
                visible = false,
                caption = type.defaultTitle(),
                order = 7,
                fontSizeScale = 1.05f,
                bold = true
            ),
        )

        fun defaultFor(type: LabelType, widthMm: Float = 55f, heightMm: Float = 25f): LabelLayoutConfig {
            val basePt = when {
                heightMm <= 12.5f -> 3.6f
                heightMm <= 16f -> 4.3f
                heightMm <= 22f -> 5.2f
                else -> 6.0f
            }
            val cornerMm = (heightMm * 0.17f).coerceIn(1.8f, 6.0f)
            return LabelLayoutConfig(
                stylePreset = LabelStylePreset.AMEX_CLASSIC,
                widthMm = widthMm,
                heightMm = heightMm,
                marginLeftMm = 3.0f,
                marginRightMm = 3.0f,
                marginTopMm = 1.8f,
                marginBottomMm = 1.8f,
                showBorder = true,
                borderWidthMm = 0.65f,
                cornerRadiusMm = cornerMm,
                showAccentBar = false,
                showContactBlock = true,
                showDottedLeaders = true,
                showLogo = true,
                logoSizeMm = (heightMm * 0.56f).coerceIn(6f, 24f),
                fontFamily = LabelFontFamily.SANS,
                baseFontSizePt = basePt,
                lineSpacingFactor = 1.25f,
                textAlign = LabelTextAlign.LEFT,
                fields = defaultFieldsFor(type)
            )
        }
    }
}

private fun LabelType.defaultTitle(): String =
    if (this == LabelType.CALIBRATION) "ÉTALONNAGE" else "QUALIFICATION"

data class LabelData(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: LabelType = LabelType.CALIBRATION,
    val designation: String = "",
    val serialNumber: String = "",
    val internalCode: String = "",
    val referenceNumber: String = "",
    val realizationDate: String = "",
    val dueDate: String = "",
    val statusText: String = CalibrationStatus.CONFORME.displayName,
    val isPass: Boolean = true,
    val dateMode: DateMode = DateMode.AUTO,
    val validityValue: Int = 1,
    val validityUnit: DurationUnit = DurationUnit.YEARS,
    val manualOverride: Boolean = false,
    val templateId: Long? = null,
    val templateName: String = "Étalonnage AMEX",
    val layout: LabelLayoutConfig = LabelLayoutConfig.defaultFor(LabelType.CALIBRATION),
    val copies: Int = 1,
    val equipmentId: Long? = null
) {
    fun valueFor(key: LabelFieldKey): String = when (key) {
        LabelFieldKey.TITLE -> ""
        LabelFieldKey.DESIGNATION -> designation
        LabelFieldKey.SERIAL -> serialNumber
        LabelFieldKey.INTERNAL_CODE -> internalCode
        LabelFieldKey.REFERENCE_NO -> referenceNumber
        LabelFieldKey.REALIZATION_DATE -> realizationDate
        LabelFieldKey.DUE_DATE -> dueDate
        LabelFieldKey.STATUS -> statusText
    }
}

enum class PaperOrientation(val displayName: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Paysage")
}

data class PaperConfig(
    val name: String = "A4",
    val baseWidthMm: Float = 210f,
    val baseHeightMm: Float = 297f,
    val orientation: PaperOrientation = PaperOrientation.PORTRAIT,
    val marginTopMm: Float = 10f,
    val marginBottomMm: Float = 10f,
    val marginLeftMm: Float = 8f,
    val marginRightMm: Float = 8f,
    val spacingHorizontalMm: Float = 3f,
    val spacingVerticalMm: Float = 3f,
    val printerOffsetXMm: Float = 0f,
    val printerOffsetYMm: Float = 0f
) {
    val pageWidthMm: Float
        get() = if (orientation == PaperOrientation.PORTRAIT) baseWidthMm else baseHeightMm

    val pageHeightMm: Float
        get() = if (orientation == PaperOrientation.PORTRAIT) baseHeightMm else baseWidthMm
}

data class SheetLayoutMetrics(
    val columns: Int,
    val rows: Int,
    val labelsPerPage: Int,
    val totalPages: Int,
    val usableWidthMm: Float,
    val usableHeightMm: Float
) {
    companion object {
        fun calculate(paper: PaperConfig, labelWidthMm: Float, labelHeightMm: Float, totalLabels: Int): SheetLayoutMetrics {
            val safeW = labelWidthMm.coerceAtLeast(10f)
            val safeH = labelHeightMm.coerceAtLeast(6f)
            val usableW = (paper.pageWidthMm - paper.marginLeftMm - paper.marginRightMm).coerceAtLeast(0f)
            val usableH = (paper.pageHeightMm - paper.marginTopMm - paper.marginBottomMm).coerceAtLeast(0f)
            val hSpace = paper.spacingHorizontalMm.coerceAtLeast(0f)
            val vSpace = paper.spacingVerticalMm.coerceAtLeast(0f)

            val cols = if (usableW < safeW) 0 else (((usableW + hSpace) / (safeW + hSpace)).toInt()).coerceAtLeast(1)
            val rows = if (usableH < safeH) 0 else (((usableH + vSpace) / (safeH + vSpace)).toInt()).coerceAtLeast(1)
            val perPage = cols * rows
            val pages = if (perPage <= 0 || totalLabels <= 0) 0 else ((totalLabels + perPage - 1) / perPage)
            return SheetLayoutMetrics(
                columns = cols,
                rows = rows,
                labelsPerPage = perPage,
                totalPages = pages,
                usableWidthMm = usableW,
                usableHeightMm = usableH
            )
        }
    }
}

data class ImportRow(
    val rowNumber: Int,
    val rawValues: List<String>,
    val designation: String = "",
    val serialNumber: String = "",
    val internalCode: String = "",
    val category: String = "",
    val referenceNumber: String = "",
    val realizationDate: String = "",
    val dueDate: String = "",
    val statusText: String = "",
    val notes: String = "",
    val errors: List<String> = emptyList(),
    val isDuplicate: Boolean = false,
    val duplicateReason: String = "",
    val selected: Boolean = true
) {
    val hasErrors: Boolean get() = errors.isNotEmpty()
}

enum class ImportTargetField(val displayName: String, val required: Boolean) {
    NONE("— Ignorer —", false),
    DESIGNATION("Désignation", true),
    SERIAL("Numéro de série", false),
    INTERNAL_CODE("Code interne", false),
    CATEGORY("Catégorie", false),
    REFERENCE_NO("N° certificat / rapport", false),
    REALIZATION_DATE("Date réalisation", false),
    DUE_DATE("Prochaine échéance", false),
    STATUS("Résultat / Statut", false),
    NOTES("Notes", false)
}
