package com.example.domain

import java.util.Calendar
import java.util.Locale

object DateCalculator {

    private val strictFrenchRegex = Regex("""^(\d{1,2})/(\d{1,2})/(\d{4})$""")
    private val isoRegex = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""")
    private val dashFrenchRegex = Regex("""^(\d{1,2})-(\d{1,2})-(\d{4})$""")

    fun todayFormatted(): String {
        val cal = Calendar.getInstance()
        return formatCalendar(cal)
    }

    fun formatCalendar(cal: Calendar): String {
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val m = cal.get(Calendar.MONTH) + 1
        val y = cal.get(Calendar.YEAR)
        return String.format(Locale.FRANCE, "%02d/%02d/%04d", d, m, y)
    }

    fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }

    fun daysInMonth(year: Int, monthOneBased: Int): Int = when (monthOneBased) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 0
    }

    /**
     * Parses DD/MM/YYYY (or ISO YYYY-MM-DD / DD-MM-YYYY from Excel exports) into a validated Calendar.
     * Strictly rejects invalid calendar dates such as 31/02/2026 or 29/02/2025.
     */
    fun parseStrictDate(input: String): Calendar? {
        val clean = input.trim().take(10)
        if (clean.isEmpty()) return null

        val matchParts: Triple<Int, Int, Int>? = when {
            strictFrenchRegex.matches(clean) -> {
                val m = strictFrenchRegex.find(clean)!!.groupValues
                Triple(m[1].toInt(), m[2].toInt(), m[3].toInt())
            }
            dashFrenchRegex.matches(clean) -> {
                val m = dashFrenchRegex.find(clean)!!.groupValues
                Triple(m[1].toInt(), m[2].toInt(), m[3].toInt())
            }
            isoRegex.matches(clean) -> {
                val m = isoRegex.find(clean)!!.groupValues
                Triple(m[3].toInt(), m[2].toInt(), m[1].toInt())
            }
            else -> null
        }

        val (day, month, year) = matchParts ?: return null
        if (year < 1900 || year > 2150) return null
        if (month < 1 || month > 12) return null
        val maxDay = daysInMonth(year, month)
        if (day < 1 || day > maxDay) return null

        return Calendar.getInstance().apply {
            isLenient = false
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }
    }

    fun normalizeToFrench(input: String): String? {
        val cal = parseStrictDate(input) ?: return null
        return formatCalendar(cal)
    }

    fun isValidDate(input: String): Boolean = parseStrictDate(input) != null

    /**
     * Calculates next due date handling leap years (29/02 + 1 year -> 28/02)
     * and month-end dates (31/01 + 1 month -> 28/02 or 29/02).
     */
    fun calculateDueDate(realizationDate: String, amount: Int, unit: DurationUnit): String? {
        if (amount <= 0) return null
        val start = parseStrictDate(realizationDate) ?: return null
        val startDay = start.get(Calendar.DAY_OF_MONTH)
        val startMonth = start.get(Calendar.MONTH) // 0-based
        val startYear = start.get(Calendar.YEAR)

        return when (unit) {
            DurationUnit.DAYS -> {
                val out = start.clone() as Calendar
                out.add(Calendar.DAY_OF_MONTH, amount)
                formatCalendar(out)
            }
            DurationUnit.MONTHS -> {
                val totalMonths = startMonth + amount
                val targetYear = startYear + (totalMonths / 12)
                val targetMonthOneBased = (totalMonths % 12) + 1
                val clampedDay = startDay.coerceAtMost(daysInMonth(targetYear, targetMonthOneBased))
                String.format(Locale.FRANCE, "%02d/%02d/%04d", clampedDay, targetMonthOneBased, targetYear)
            }
            DurationUnit.YEARS -> {
                val targetYear = startYear + amount
                val targetMonthOneBased = startMonth + 1
                val clampedDay = startDay.coerceAtMost(daysInMonth(targetYear, targetMonthOneBased))
                String.format(Locale.FRANCE, "%02d/%02d/%04d", clampedDay, targetMonthOneBased, targetYear)
            }
        }
    }

    /**
     * Converts Excel 1900 date serial number (e.g., 46022) to DD/MM/YYYY.
     */
    fun fromExcelSerial(serial: Double): String? {
        if (serial < 1.0 || serial > 100000.0) return null
        val days = serial.toInt()
        val cal = Calendar.getInstance().apply {
            clear()
            // Excel epoch offset (accounting for the 1900 leap-year bug)
            set(1899, Calendar.DECEMBER, 30)
            add(Calendar.DAY_OF_MONTH, days)
        }
        return formatCalendar(cal)
    }

    /**
     * Parses a date string from a millis timestamp to DD/MM/YYYY.
     */
    fun formatTimestamp(epochMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return formatCalendar(cal)
    }

    /**
     * Returns days remaining until dueDate (negative if overdue), or null if unparseable.
     */
    fun daysUntil(dueDate: String): Long? {
        val target = parseStrictDate(dueDate) ?: return null
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = target.timeInMillis - today.timeInMillis
        return diffMs / (24L * 60L * 60L * 1000L)
    }
}
