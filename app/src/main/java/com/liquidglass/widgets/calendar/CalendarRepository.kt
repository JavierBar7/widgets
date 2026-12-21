package com.liquidglass.widgets.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CalendarEventItem(
    val title: String,
    val timeLabel: String,
    val color: Int,
    val dayOfMonth: Int = 0,
    val isHoliday: Boolean = false
)

data class MonthCalendarData(
    val year: Int,
    val monthZeroBased: Int,
    val todayDay: Int,
    val daysInMonth: Int,
    val firstDayOfWeekOffset: Int, // 0 = Monday .. 6 = Sunday
    val eventDays: Set<Int>,
    val holidayDays: Map<Int, List<HolidayMarker>>,
    val upcomingEvents: List<CalendarEventItem>,
    val permissionMissing: Boolean
)

sealed interface CalendarSnapshot {
    data object PermissionMissing : CalendarSnapshot
    data class Loaded(val events: List<CalendarEventItem>) : CalendarSnapshot
}

object CalendarRepository {

    fun loadUpcomingEvents(context: Context, limit: Int = 3): CalendarSnapshot {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) return CalendarSnapshot.PermissionMissing

        val now = System.currentTimeMillis()
        val endCal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 14)
        }
        val items = queryEventsInRange(context, now, endCal.timeInMillis, limit)
        return CalendarSnapshot.Loaded(items)
    }

    fun loadMonthData(
        context: Context,
        includeHolidays: Boolean
    ): MonthCalendarData {
        val nowCal = Calendar.getInstance()
        val year = nowCal.get(Calendar.YEAR)
        val month = nowCal.get(Calendar.MONTH)
        val today = nowCal.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = nowCal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val firstOfMonth = Calendar.getInstance().apply {
            set(year, month, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dow = firstOfMonth.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
        val mondayOffset = (dow + 5) % 7 // Mon=0 .. Sun=6

        val endOfMonth = Calendar.getInstance().apply {
            set(year, month, daysInMonth, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

        val monthEvents = if (hasPermission) {
            queryEventsInRange(context, firstOfMonth.timeInMillis, endOfMonth.timeInMillis, 60)
        } else {
            emptyList()
        }

        val eventDays = monthEvents.filter { !it.isHoliday && it.dayOfMonth > 0 }
            .map { it.dayOfMonth }
            .toMutableSet()

        val holidays = if (includeHolidays) {
            HolidaysRepository.getHolidaysForMonth(year, month).mapValues { it.value.toMutableList() }
                .toMutableMap()
        } else {
            mutableMapOf()
        }

        // Merge device calendar holiday entries if any
        if (includeHolidays) {
            monthEvents.filter { it.isHoliday && it.dayOfMonth > 0 }.forEach { ev ->
                val list = holidays.getOrPut(ev.dayOfMonth) { mutableListOf() }
                if (list.none { it.title.equals(ev.title, ignoreCase = true) }) {
                    list.add(HolidayMarker(ev.dayOfMonth, ev.title, isBankHoliday = true))
                }
            }
        }

        val upcoming = mutableListOf<CalendarEventItem>()
        if (hasPermission) {
            upcoming += queryEventsInRange(context, System.currentTimeMillis(), endOfMonth.timeInMillis, 4)
        }
        if (includeHolidays) {
            holidays.entries
                .filter { it.key >= today }
                .sortedBy { it.key }
                .take(2)
                .forEach { (day, list) ->
                    val first = list.firstOrNull() ?: return@forEach
                    val label = if (day == today) "Hoy • Feriado" else "Día $day • Feriado"
                    if (upcoming.none { it.title == first.title }) {
                        upcoming += CalendarEventItem(
                            title = first.title,
                            timeLabel = label,
                            color = 0xFFFFD27D.toInt(),
                            dayOfMonth = day,
                            isHoliday = true
                        )
                    }
                }
        }

        return MonthCalendarData(
            year = year,
            monthZeroBased = month,
            todayDay = today,
            daysInMonth = daysInMonth,
            firstDayOfWeekOffset = mondayOffset,
            eventDays = eventDays,
            holidayDays = holidays,
            upcomingEvents = upcoming.take(4),
            permissionMissing = !hasPermission
        )
    }

    private fun queryEventsInRange(
        context: Context,
        startMillis: Long,
        endMillis: Long,
        limit: Int
    ): List<CalendarEventItem> {
        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, startMillis)
        ContentUris.appendId(uriBuilder, endMillis)

        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME
        )

        val items = mutableListOf<CalendarEventItem>()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dayFmt = SimpleDateFormat("EEE d", Locale("es", "ES"))
        val todayCal = Calendar.getInstance()

        try {
            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                "${CalendarContract.Instances.VISIBLE} = 1",
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val colorIdx = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)
                val calNameIdx = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)

                while (cursor.moveToNext() && items.size < limit) {
                    val title = cursor.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: "Evento"
                    val begin = cursor.getLong(beginIdx)
                    val allDay = cursor.getInt(allDayIdx) == 1
                    val color = if (colorIdx >= 0) cursor.getInt(colorIdx) else 0xFF7DE8FF.toInt()
                    val calName = if (calNameIdx >= 0) cursor.getString(calNameIdx).orEmpty() else ""

                    val eventCal = Calendar.getInstance().apply { timeInMillis = begin }
                    val isToday =
                        eventCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                            eventCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)

                    val isHolidayCal = calName.contains("holiday", ignoreCase = true) ||
                        calName.contains("feriado", ignoreCase = true) ||
                        calName.contains("festiv", ignoreCase = true) ||
                        title.contains("feriado", ignoreCase = true) ||
                        title.contains("bancario", ignoreCase = true)

                    val label = when {
                        allDay && isToday -> "Hoy • Todo el día"
                        allDay -> "${dayFmt.format(Date(begin)).replace(".", "")} • Todo el día"
                        isToday -> "Hoy ${timeFmt.format(Date(begin))}"
                        else -> "${dayFmt.format(Date(begin)).replace(".", "")} ${timeFmt.format(Date(begin))}"
                    }

                    items += CalendarEventItem(
                        title = title,
                        timeLabel = label,
                        color = color,
                        dayOfMonth = eventCal.get(Calendar.DAY_OF_MONTH),
                        isHoliday = isHolidayCal
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
        }
        return items
    }
}
