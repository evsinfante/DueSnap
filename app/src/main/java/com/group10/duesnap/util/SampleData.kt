package com.group10.duesnap.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Demo text with dates that are always in the future (relative to today). */
object SampleData {

    fun courseOutline(nowMillis: Long = System.currentTimeMillis()): String {
        val format = SimpleDateFormat("MMMM d, yyyy", Locale.ENGLISH)
        fun inDays(days: Int) = format.format(Date(nowMillis + days * DateUtils.DAY_MS))

        return """
            INFO-5126 Mobile Development Advanced
            Course schedule
            Lab 4 due ${inDays(3)}
            Assignment 2: ${inDays(9)}
            Midterm exam on ${inDays(16)}
            Group project proposal due ${inDays(23)}
            Final project due ${inDays(37)}
        """.trimIndent()
    }
}
