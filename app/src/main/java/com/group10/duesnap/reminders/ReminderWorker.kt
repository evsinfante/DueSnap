package com.group10.duesnap.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.group10.duesnap.DueSnapApp

/** Shows the reminder notification (runs as a coroutine). */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_DEADLINE_ID) ?: return Result.success()
        val repository = (applicationContext as DueSnapApp).repository
        val deadline = repository.get(id) ?: return Result.success()

        if (!deadline.isDone) NotificationHelper.show(applicationContext, deadline)
        return Result.success()
    }

    companion object {
        const val KEY_DEADLINE_ID = "deadline_id"
    }
}
