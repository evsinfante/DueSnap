package com.group10.duesnap.reminders

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.group10.duesnap.data.Deadline
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Schedules one WorkManager job per deadline.
 * The reminder fires at 9:00 AM, `remindDaysBefore` days before the due date.
 */
object ReminderScheduler {

    private const val REMINDER_HOUR = 9
    private const val TEST_WORK_NAME = "reminder_test"

    fun schedule(context: Context, deadline: Deadline) {
        val workManager = WorkManager.getInstance(context)
        val workName = workName(deadline.id)

        if (deadline.isDone) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val remindAt = Calendar.getInstance().apply {
            timeInMillis = deadline.dueMillis
            add(Calendar.DAY_OF_YEAR, -deadline.remindDaysBefore)
            set(Calendar.HOUR_OF_DAY, REMINDER_HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val delay = remindAt - System.currentTimeMillis()
        if (delay <= 0) {
            workManager.cancelUniqueWork(workName)   // reminder time already passed
            return
        }

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_DEADLINE_ID to deadline.id))
            .build()

        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context, deadlineId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(deadlineId))
    }

    /** For the demo: shows the reminder for [deadline] in ~5 seconds. */
    fun scheduleTest(context: Context, deadline: Deadline) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(5, TimeUnit.SECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_DEADLINE_ID to deadline.id))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(TEST_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    private fun workName(id: String) = "reminder_$id"
}
