package com.group10.duesnap

import android.app.Application
import com.group10.duesnap.data.DeadlineRepository
import com.group10.duesnap.reminders.NotificationHelper

/** Creates the shared repository and the notification channel. */
class DueSnapApp : Application() {

    val repository: DeadlineRepository by lazy { DeadlineRepository(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
    }
}
