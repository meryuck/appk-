package com.example

import com.example.domain.DateCalculator
import com.example.domain.DurationUnit
import com.example.domain.PaperConfig
import com.example.domain.PaperOrientation
import com.example.domain.SheetLayoutMetrics
import com.example.engine.SpreadsheetImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DateAndLayoutUnitTest {

    @Test
    fun leapYearAndMonthEndCalculations() {
        assertEquals("28/02/2025", DateCalculator.calculateDueDate("29/02/2024", 1, DurationUnit.YEARS))
        assertEquals("29/02/2028", DateCalculator.calculateDueDate("29/02/2024", 4, DurationUnit.YEARS))
        assertEquals("28/02/2026", DateCalculator.calculateDueDate("31/01/2026", 1, DurationUnit.MONTHS))
        assertEquals("29/02/2024", DateCalculator.calculateDueDate("31/01/2024", 1, DurationUnit.MONTHS))
        assertEquals("02/03/2026", DateCalculator.calculateDueDate("31/01/2026", 30, DurationUnit.DAYS))
        assertFalse(DateCalculator.isValidDate("29/02/2025"))
        assertFalse(DateCalculator.isValidDate("31/04/2026"))
        assertTrue(DateCalculator.isValidDate("29/02/2024"))
        assertNull(DateCalculator.calculateDueDate("31/02/2026", 1, DurationUnit.YEARS))
    }

    @Test
    fun dynamicA4SheetCalculation() {
        val portrait = PaperConfig(
            name = "A4",
            baseWidthMm = 210f,
            baseHeightMm = 297f,
            orientation = PaperOrientation.PORTRAIT,
            marginLeftMm = 8f,
            marginRightMm = 8f,
            marginTopMm = 10f,
            marginBottomMm = 10f,
            spacingHorizontalMm = 3f,
            spacingVerticalMm = 3f
        )
        // Usable W = 194, label 50 + 3 => floor((194+3)/53) = 3 cols
        val m50x20 = SheetLayoutMetrics.calculate(portrait, 50f, 20f, 40)
        assertEquals(3, m50x20.columns)
        assertTrue(m50x20.rows >= 10)
        assertEquals(2, m50x20.totalPages)

        val landscape = portrait.copy(orientation = PaperOrientation.LANDSCAPE)
        val mLand = SheetLayoutMetrics.calculate(landscape, 50f, 20f, 40)
        assertEquals(5, mLand.columns)
    }

    @Test
    fun csvFrenchSemicolonParsing() {
        val csv = """
            Désignation;Numéro de série;Code interne;Date étalonnage;Prochain étalonnage
            Multimètre Fluke;SN-100;AMX-01;15/01/2026;15/01/2027
            
            Manomètre Wika;"SN-200;A";AMX-02;20/02/2026;20/02/2027
        """.trimIndent()
        val parsed = SpreadsheetImporter.parseCsv(csv.byteInputStream(), "test.csv")
        assertEquals(1, parsed.sheets.size)
        val sheet = parsed.sheets.first()
        assertEquals(5, sheet.headers.size)
        assertEquals(2, sheet.rows.size)
        assertEquals("SN-200;A", sheet.rows[1].second[1])
    }
}
