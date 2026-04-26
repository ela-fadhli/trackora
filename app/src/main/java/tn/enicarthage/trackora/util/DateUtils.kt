package tn.enicarthage.trackora.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private val fmtDate = SimpleDateFormat(Constants.DATE_PATTERN, Locale.FRANCE).apply {
        timeZone = TimeZone.getDefault()
    }
    private val fmtTime = SimpleDateFormat(Constants.TIME_PATTERN, Locale.FRANCE)
    private val fmtDateTime = SimpleDateFormat(Constants.DATETIME_PATTERN, Locale.FRANCE)
    private val fmtDisplay = SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRANCE)

    fun today(): String = fmtDate.format(Date())
    fun format(date: Date): String = fmtDate.format(date)
    fun formatTime(timestampMillis: Long): String = fmtTime.format(Date(timestampMillis))
    fun formatDateTime(timestampMillis: Long): String = fmtDateTime.format(Date(timestampMillis))
    fun formatDisplay(dateStr: String): String = try {
        val d = fmtDate.parse(dateStr) ?: return dateStr
        fmtDisplay.format(d)
    } catch (_: Exception) { dateStr }

    fun daysAgo(n: Int): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, -n)
        return fmtDate.format(cal.time)
    }

    fun daysFromNow(n: Int): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, n)
        return fmtDate.format(cal.time)
    }
}
