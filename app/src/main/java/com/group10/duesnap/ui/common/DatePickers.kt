package com.group10.duesnap.ui.common

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import com.group10.duesnap.util.DateUtils
import java.util.Calendar

/** Date picker that keeps the time of day. */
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

/** Date picker, then a 12-hour time picker. */
fun showDateTimePicker(context: Context, currentMillis: Long, onPicked: (Long) -> Unit) {
    showDatePicker(context, currentMillis) { pickedDate ->
        onPicked(pickedDate)

        val cal = Calendar.getInstance().apply { timeInMillis = pickedDate }
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                cal.set(Calendar.HOUR_OF_DAY, hourOfDay)
                cal.set(Calendar.MINUTE, minute)
                cal.set(Calendar.SECOND, 0)
                onPicked(cal.timeInMillis)
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false   // 12-hour clock
        ).show()
    }
}