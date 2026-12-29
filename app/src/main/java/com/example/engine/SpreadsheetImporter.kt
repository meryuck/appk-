package com.example.engine

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.example.data.EquipmentEntity
import com.example.domain.DateCalculator
import com.example.domain.ImportRow
import com.example.domain.ImportTargetField
import com.example.domain.LabelType
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.Charset
import java.util.zip.ZipInputStream

data class ParsedSpreadsheet(
    val fileName: String,
    val sheets: List<ParsedSheet>
)

data class ParsedSheet(
    val name: String,
    val headers: List<String>,
    val rows: List<Pair<Int, List<String>>> // (1-based spreadsheet row number, cell values)
)

/**
 * Pure Kotlin zero-dependency CSV & XLSX importer designed for offline Android.
 * Supports French semicolon/comma CSV and standard Office Open XML (.xlsx).
 */
object SpreadsheetImporter {

    fun parseUri(context: Context, uri: Uri, fileName: String): Result<ParsedSpreadsheet> {
        return try {
            val lower = fileName.lowercase()
            val result = if (lower.endsWith(".xlsx")) {
                context.contentResolver.openInputStream(uri)?.use { parseXlsx(it, fileName) }
                    ?: return Result.failure(IllegalStateException("Impossible d’ouvrir le fichier XLSX."))
            } else {
                context.contentResolver.openInputStream(uri)?.use { parseCsv(it, fileName) }
                    ?: return Result.failure(IllegalStateException("Impossible d’ouvrir le fichier CSV."))
            }
            if (result.sheets.isEmpty() || result.sheets.all { it.headers.isEmpty() }) {
                Result.failure(IllegalArgumentException("Le fichier ne contient aucune ligne d’en-tête exploitable."))
            } else {
                Result.success(result)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseCsv(input: InputStream, fileName: String): ParsedSpreadsheet {
        val rawBytes = input.readBytes()
        val text = decodeBestCharset(rawBytes).removePrefix("\uFEFF")
        val lines = text.split(Regex("""\r\n|\n|\r"""))
        val firstNonEmpty = lines.firstOrNull { it.isNotBlank() } ?: return ParsedSpreadsheet(fileName, emptyList())
        val delimiter = detectDelimiter(firstNonEmpty)

        var headerRowIdx = -1
        var headers = emptyList<String>()
        val dataRows = mutableListOf<Pair<Int, List<String>>>()

        lines.forEachIndexed { idx, line ->
            if (line.isBlank()) return@forEachIndexed
            val cells = parseCsvLine(line, delimiter).map { it.trim() }
            if (cells.all { it.isBlank() }) return@forEachIndexed
            if (headerRowIdx == -1) {
                headerRowIdx = idx
                headers = cells.mapIndexed { c, v -> v.ifBlank { "Colonne ${c + 1}" } }
            } else {
                dataRows.add((idx + 1) to cells)
            }
        }

        return ParsedSpreadsheet(
            fileName = fileName,
            sheets = listOf(ParsedSheet("CSV", headers, dataRows))
        )
    }

    private fun decodeBestCharset(bytes: ByteArray): String {
        val utf8 = String(bytes, Charsets.UTF_8)
        return if (utf8.contains('\uFFFD')) {
            try {
                String(bytes, Charset.forName("windows-1252"))
            } catch (_: Exception) {
                utf8
            }
        } else utf8
    }

    private fun detectDelimiter(line: String): Char {
        val semi = line.count { it == ';' }
        val comma = line.count { it == ',' }
        val tab = line.count { it == '\t' }
        return when {
            tab >= semi && tab >= comma && tab > 0 -> '\t'
            semi >= comma && semi > 0 -> ';'
            else -> ','
        }
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    out.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }

    fun parseXlsx(input: InputStream, fileName: String): ParsedSpreadsheet {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val key = entry.name.replace('\\', '/')
                    if (
                        key == "xl/sharedStrings.xml" ||
                        key == "xl/workbook.xml" ||
                        key == "xl/_rels/workbook.xml.rels" ||
                        key.startsWith("xl/worksheets/sheet")
                    ) {
                        entries[key] = zis.readBytes()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val relMap = entries["xl/_rels/workbook.xml.rels"]?.let { parseWorkbookRels(it) } ?: emptyMap()
        val sheetMeta = entries["xl/workbook.xml"]?.let { parseWorkbookSheets(it, relMap) }
            ?: entries.keys.filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
                .sorted()
                .mapIndexed { idx, path -> "Feuille ${idx + 1}" to path }

        val sheets = sheetMeta.mapNotNull { (name, path) ->
            val xml = entries[path] ?: return@mapNotNull null
            val rowsMap = parseWorksheetXml(xml, sharedStrings)
            val nonEmpty = rowsMap.entries
                .sortedBy { it.key }
                .filter { (_, cols) -> cols.any { it.isNotBlank() } }
            if (nonEmpty.isEmpty()) return@mapNotNull null

            val maxCol = nonEmpty.maxOf { it.value.size }
            val headerRow = nonEmpty.first().value.padTo(maxCol).mapIndexed { i, v ->
                v.trim().ifBlank { "Colonne ${i + 1}" }
            }
            val dataRows = nonEmpty.drop(1).map { (rNum, vals) ->
                rNum to vals.padTo(maxCol).map { it.trim() }
            }
            ParsedSheet(name, headerRow, dataRows)
        }

        return ParsedSpreadsheet(fileName, sheets)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(BufferedReader(InputStreamReader(bytes.inputStream(), Charsets.UTF_8)))
        var inSi = false
        var inT = false
        var sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> { inSi = true; sb = StringBuilder() }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inT) sb.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> { inSi = false; list.add(sb.toString()) }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorkbookRels(bytes: ByteArray): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val parser = Xml.newPullParser()
        parser.setInput(BufferedReader(InputStreamReader(bytes.inputStream(), Charsets.UTF_8)))
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "Relationship") {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")
                if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                    val norm = target.trimStart('/').let {
                        if (it.startsWith("xl/")) it else "xl/$it"
                    }
                    map[id] = norm
                }
            }
            event = parser.next()
        }
        return map
    }

    private fun parseWorkbookSheets(bytes: ByteArray, rels: Map<String, String>): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        val parser = Xml.newPullParser()
        parser.setInput(BufferedReader(InputStreamReader(bytes.inputStream(), Charsets.UTF_8)))
        var event = parser.eventType
        var fallbackIdx = 1
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "sheet") {
                val name = parser.getAttributeValue(null, "name") ?: "Feuille $fallbackIdx"
                val rId = parser.getAttributeValue("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                    ?: parser.getAttributeValue(null, "r:id")
                val path = (rId?.let { rels[it] }) ?: "xl/worksheets/sheet$fallbackIdx.xml"
                out.add(name to path)
                fallbackIdx++
            }
            event = parser.next()
        }
        return out
    }

    private fun parseWorksheetXml(bytes: ByteArray, sharedStrings: List<String>): Map<Int, List<String>> {
        val rows = mutableMapOf<Int, MutableList<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(BufferedReader(InputStreamReader(bytes.inputStream(), Charsets.UTF_8)))

        var currentRow = 0
        var currentCol = 0
        var cellType: String? = null
        var inV = false
        var inT = false
        val valueSb = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> {
                        val rAttr = parser.getAttributeValue(null, "r")
                        currentRow = rAttr?.toIntOrNull() ?: (currentRow + 1)
                        currentCol = 0
                        rows.getOrPut(currentRow) { mutableListOf() }
                    }
                    "c" -> {
                        cellType = parser.getAttributeValue(null, "t")
                        val ref = parser.getAttributeValue(null, "r")
                        if (!ref.isNullOrBlank()) {
                            currentCol = cellRefToColIndex(ref)
                        }
                        valueSb.clear()
                    }
                    "v" -> inV = true
                    "t" -> if (cellType == "inlineStr") inT = true
                }
                XmlPullParser.TEXT -> if (inV || inT) valueSb.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inV = false
                    "t" -> inT = false
                    "c" -> {
                        val raw = valueSb.toString()
                        val resolved = when (cellType) {
                            "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: raw
                            "b" -> if (raw == "1") "Oui" else "Non"
                            else -> raw
                        }
                        val rowList = rows.getOrPut(currentRow) { mutableListOf() }
                        while (rowList.size <= currentCol) rowList.add("")
                        rowList[currentCol] = resolved
                        currentCol++
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun cellRefToColIndex(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }

    private fun List<String>.padTo(size: Int): List<String> =
        if (this.size >= size) this else this + List(size - this.size) { "" }

    fun autoMapColumns(headers: List<String>): Map<Int, ImportTargetField> {
        val map = mutableMapOf<Int, ImportTargetField>()
        headers.forEachIndexed { idx, h ->
            val n = h.lowercase().replace("é", "e").replace("è", "e").replace("ê", "e")
            val target = when {
                n.contains("design") || n.contains("instrument") || n.contains("equip") || n.contains("nom") -> ImportTargetField.DESIGNATION
                n.contains("serie") || n.contains("serial") || n == "s/n" || n == "sn" -> ImportTargetField.SERIAL
                n.contains("code") || n.contains("interne") || n.contains("id") -> ImportTargetField.INTERNAL_CODE
                n.contains("categ") || n.contains("famille") -> ImportTargetField.CATEGORY
                n.contains("certif") || n.contains("rapport") || n.contains("report") -> ImportTargetField.REFERENCE_NO
                n.contains("proch") || n.contains("echean") || n.contains("due") || n.contains("next") || n.contains("valid") -> ImportTargetField.DUE_DATE
                n.contains("date") || n.contains("etal") || n.contains("qual") -> ImportTargetField.REALIZATION_DATE
                n.contains("resultat") || n.contains("statut") || n.contains("status") || n.contains("conform") -> ImportTargetField.STATUS
                n.contains("note") || n.contains("obs") || n.contains("comment") -> ImportTargetField.NOTES
                else -> ImportTargetField.NONE
            }
            if (target != ImportTargetField.NONE && target !in map.values) {
                map[idx] = target
            }
        }
        return map
    }

    fun buildValidatedRows(
        sheet: ParsedSheet,
        mapping: Map<Int, ImportTargetField>,
        existingEquipment: List<EquipmentEntity>
    ): List<ImportRow> {
        val existingSerials = existingEquipment.map { it.serialNumber.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val existingCodes = existingEquipment.map { it.internalCode.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val seenSerials = mutableSetOf<String>()
        val seenCodes = mutableSetOf<String>()

        return sheet.rows.map { (rowNum, values) ->
            fun valueOf(field: ImportTargetField): String {
                val colIdx = mapping.entries.firstOrNull { it.value == field }?.key ?: return ""
                return values.getOrNull(colIdx)?.trim().orEmpty()
            }

            val designation = valueOf(ImportTargetField.DESIGNATION)
            val serial = valueOf(ImportTargetField.SERIAL)
            val code = valueOf(ImportTargetField.INTERNAL_CODE)
            val category = valueOf(ImportTargetField.CATEGORY)
            val refNo = valueOf(ImportTargetField.REFERENCE_NO)
            val rawRealDate = valueOf(ImportTargetField.REALIZATION_DATE)
            val rawDueDate = valueOf(ImportTargetField.DUE_DATE)
            val status = valueOf(ImportTargetField.STATUS)
            val notes = valueOf(ImportTargetField.NOTES)

            val errors = mutableListOf<String>()
            if (designation.isBlank()) {
                errors.add("Ligne $rowNum : désignation obligatoire manquante.")
            }

            val realDate = normalizePossibleDate(rawRealDate)
            if (rawRealDate.isNotBlank() && realDate == null) {
                errors.add("Ligne $rowNum : date de réalisation invalide (« $rawRealDate »).")
            }

            val dueDate = normalizePossibleDate(rawDueDate)
            if (rawDueDate.isNotBlank() && dueDate == null) {
                errors.add("Ligne $rowNum : prochaine échéance invalide (« $rawDueDate »).")
            }

            val snKey = serial.lowercase()
            val codeKey = code.lowercase()
            val dupReasons = mutableListOf<String>()
            if (snKey.isNotEmpty()) {
                if (snKey in existingSerials) dupReasons.add("N° série déjà présent")
                else if (snKey in seenSerials) dupReasons.add("N° série en doublon dans le fichier")
                seenSerials.add(snKey)
            }
            if (codeKey.isNotEmpty()) {
                if (codeKey in existingCodes) dupReasons.add("Code interne déjà présent")
                else if (codeKey in seenCodes) dupReasons.add("Code interne en doublon dans le fichier")
                seenCodes.add(codeKey)
            }

            ImportRow(
                rowNumber = rowNum,
                rawValues = values,
                designation = designation,
                serialNumber = serial,
                internalCode = code,
                category = category,
                referenceNumber = refNo,
                realizationDate = realDate ?: "",
                dueDate = dueDate ?: "",
                statusText = status,
                notes = notes,
                errors = errors,
                isDuplicate = dupReasons.isNotEmpty(),
                duplicateReason = dupReasons.joinToString(" • "),
                selected = errors.isEmpty() && dupReasons.isEmpty()
            )
        }
    }

    private fun normalizePossibleDate(raw: String): String? {
        if (raw.isBlank()) return null
        DateCalculator.normalizeToFrench(raw)?.let { return it }
        // Handle Excel serial number like 46022
        val serial = raw.replace(',', '.').toDoubleOrNull()
        if (serial != null && serial in 30000.0..70000.0) {
            return DateCalculator.fromExcelSerial(serial)
        }
        return null
    }

    fun buildSampleCsv(type: LabelType): String {
        return if (type == LabelType.CALIBRATION) {
            buildString {
                appendLine("Désignation;Numéro de série;Code interne;Catégorie;N° Certificat;Date étalonnage;Prochain étalonnage;Résultat;Notes")
                appendLine("Multimètre numérique Fluke 87V;FLK-904512;AMX-EL-001;Électricité;CE-2026-0142;15/01/2026;15/01/2027;Conforme;Laboratoire principal")
                appendLine("Manomètre digital Wika CPG1500;WK-228901;AMX-PR-014;Pression;CE-2026-0143;20/02/2026;20/02/2027;Conforme;Banc hydraulique")
                appendLine("Pied à coulisse Mitutoyo 150mm;MT-551020;AMX-DM-008;Dimensionnel;CE-2026-0144;10/03/2026;10/03/2027;Non conforme;Réglage requis")
            }
        } else {
            buildString {
                appendLine("Désignation;Numéro de série;Code interne;Catégorie;N° Rapport;Date qualification;Prochaine qualification;Statut;Notes")
                appendLine("Étuve de laboratoire Memmert UF110;MM-774102;AMX-TH-003;Thermique;RQ-2026-0051;05/01/2026;05/01/2027;Qualifié;Cartographie 9 points")
                appendLine("Autoclave vertical Systec VX-65;SY-883210;AMX-ST-002;Stérilisation;RQ-2026-0052;18/02/2026;18/08/2026;Qualifié;Cycle 121°C validé")
            }
        }
    }
}
