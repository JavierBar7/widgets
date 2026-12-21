package com.liquidglass.widgets.calendar

import java.util.Calendar

data class HolidayMarker(
    val dayOfMonth: Int,
    val title: String,
    val isBankHoliday: Boolean
)

/**
 * Provides public & bank holidays (feriados y bancarios) for any given year/month,
 * including movable dates computed from Easter (Carnival, Jueves/Viernes Santo)
 * and fixed regional/international bank holidays.
 */
object HolidaysRepository {

    fun getHolidaysForMonth(year: Int, monthZeroBased: Int): Map<Int, List<HolidayMarker>> {
        val month = monthZeroBased + 1 // 1..12
        val result = mutableMapOf<Int, MutableList<HolidayMarker>>()

        fun add(m: Int, d: Int, title: String, bank: Boolean = true) {
            if (m == month) {
                result.getOrPut(d) { mutableListOf() }
                    .add(HolidayMarker(dayOfMonth = d, title = title, isBankHoliday = bank))
            }
        }

        // Fixed international & LatAm/Spain bank & public holidays
        add(1, 1, "Año Nuevo (Feriado)")
        add(1, 6, "Día de Reyes (Bancario)")
        add(2, 5, "Día de la Constitución (MX)")
        add(3, 19, "San José (Bancario)")
        add(4, 19, "Declaración Independencia (VE)")
        add(5, 1, "Día del Trabajador (Feriado)")
        add(6, 24, "Batalla de Carabobo / San Juan")
        add(7, 5, "Día de la Independencia (VE)")
        add(7, 20, "Independencia (CO)")
        add(7, 24, "Natalicio de Bolívar")
        add(8, 15, "Asunción de la Virgen (Bancario)")
        add(9, 16, "Independencia (MX)")
        add(10, 12, "Resistencia Indígena / Hispanidad")
        add(11, 1, "Todos los Santos (Bancario)")
        add(11, 2, "Día de los Muertos")
        add(12, 8, "Inmaculada Concepción (Bancario)")
        add(12, 24, "Nochebuena (Bancario)")
        add(12, 25, "Navidad (Feriado)")
        add(12, 31, "Fin de Año (Bancario)")

        // Movable holidays derived from Easter Sunday (Anonymous Gregorian algorithm)
        val easter = computeEasterSunday(year)
        val cal = Calendar.getInstance()

        fun addEasterOffset(offsetDays: Int, title: String) {
            cal.timeInMillis = easter.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, offsetDays)
            if (cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased) {
                add(month, cal.get(Calendar.DAY_OF_MONTH), title, bank = true)
            }
        }

        addEasterOffset(-48, "Lunes de Carnaval (Feriado)")
        addEasterOffset(-47, "Martes de Carnaval (Feriado)")
        addEasterOffset(-3, "Jueves Santo (Feriado)")
        addEasterOffset(-2, "Viernes Santo (Feriado)")
        addEasterOffset(39, "Ascensión (Bancario)")
        addEasterOffset(60, "Corpus Christi (Bancario)")

        // Monday bank holiday rules (Lunes bancario approx: e.g. 2nd Monday after certain fixed dates if applicable)
        return result
    }

    private fun computeEasterSunday(year: Int): Calendar {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31 // 3=March, 4=April
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return Calendar.getInstance().apply {
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
}
