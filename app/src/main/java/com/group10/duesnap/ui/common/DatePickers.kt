package com.group10.duesnap.ui.common

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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

/**
 * Shows the date picker, then the built-in TimePickerDialog (Fragments slide 25)
 * so the user can also choose the due time. 12-hour clock with AM/PM, like the
 * times shown in the app. If the clock is cancelled, the new date keeps the old time.
 */
fun showDateTimePicker(context: Context, currentMillis: Long, onPicked: (Long) -> Unit) {
    showDatePicker(context, currentMillis) { pickedDate ->
        onPicked(pickedDate)   // save the new day right away (time unchanged)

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
            false   // false = 12-hour clock (AM/PM)
        ).show()
    }
}