package com.group10.duesnap.ui.common

import android.app.DatePickerDialog
import android.content.Context
import com.group10.duesnap.util.DateUtils
import java.util.Calendar

/** Shows a date picker and returns the new date (time of day is kept). */
fun showDatePicker(context: Context, currentMillis: Long, onPicked: (Long) -> Unit) {
    val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
    DatePickerDialog(
        context,
        { _, year, month, day -> onPicked(DateUtils.withDate(currentMillis, year, month, day)) },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    ).show()
}
