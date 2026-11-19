package com.group10.duesnap.ui.list

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.group10.duesnap.DueSnapApp
import com.group10.duesnap.data.Deadline
import com.group10.duesnap.reminders.ReminderScheduler
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** ViewModel for the home screen (list of saved deadlines). */
class DeadlineListViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as DueSnapApp).repository

    /** Always sorted: not-done first, then soonest due date. */
    val deadlines: StateFlow<List<Deadline>> = repository.deadlines

    init {
        viewModelScope.launch { repository.load() }
    }

    fun save(deadline: Deadline) {
        viewModelScope.launch {
            repository.upsert(deadline)
            ReminderScheduler.schedule(getApplication(), deadline)
        }
    }

    fun toggleDone(deadline: Deadline) = save(deadline.copy(isDone = !deadline.isDone))

    fun delete(deadline: Deadline) {
        viewModelScope.launch {
            repository.delete(deadline.id)
            ReminderScheduler.cancel(getApplication(), deadline.id)
        }
    }

    /** Returns false if there is nothing to remind about. */
    fun sendTestReminder(): Boolean {
        val next = deadlines.value.firstOrNull { !it.isDone } ?: return false
        ReminderScheduler.scheduleTest(getApplication(), next)
        return true
    }
}
