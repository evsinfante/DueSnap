package com.group10.duesnap

import android.app.Application
import com.group10.duesnap.data.DeadlineRepository
import com.group10.duesnap.reminders.NotificationHelper

/**
 * Application class. Creates ONE shared repository for the whole app
 * (simple manual dependency injection) and the notification channel.
 * Registered in AndroidManifest.xml with android:name=".DueSnapApp".
 */
class DueSnapApp : Application() {

    val repository: DeadlineRepository by lazy { DeadlineRepository(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
    }
}
