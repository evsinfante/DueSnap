package com.group10.duesnap.util

import android.content.Context
import com.group10.duesnap.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object DateUtils {

    const val DAY_MS = 24L * 60 * 60 * 1000

    fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** 11:59 PM on the same day - the default time for a deadline with no time given. */
    fun endOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Unique number per calendar day, used to spot duplicates. */
    fun dayKey(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }

    /** Whole days from today to the due date (negative = overdue). */
    fun daysUntil(dueMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int =
        ((startOfDay(dueMillis) - startOfDay(nowMillis)).toDouble() / DAY_MS).roundToInt()

    /** Keeps the time of day of [originalMillis] but moves it to a new date. */
    fun withDate(originalMillis: Long, year: Int, month: Int, dayOfMonth: Int): Long =
        Calendar.getInstance().apply {
            timeInMillis = originalMillis
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }.timeInMillis

    fun formatDateTime(millis: Long): String =
        SimpleDateFormat("EEE, MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(millis))

    fun daysLabel(context: Context, days: Int): String = when {
        days < 0 -> context.resources.getQuantityString(R.plurals.overdue_days, -days, -days)
        days == 0 -> context.getString(R.string.due_today)
        days == 1 -> context.getString(R.string.due_tomorrow)
        else -> context.resources.getQuantityString(R.plurals.due_in_days, days, days)
    }
}
