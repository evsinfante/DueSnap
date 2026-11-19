package com.group10.duesnap.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

/**
 * Single source of truth for saved deadlines.
 *
 * Saves to a JSON file in the app's private storage. All disk work runs on
 * Dispatchers.IO inside coroutines, and the current list is exposed as a
 * StateFlow that the ViewModels observe.
 *
 * (Want Room instead? Only this class needs to change.)
 */
class DeadlineRepository(context: Context) {

    private val file = File(context.filesDir, "deadlines.json")
    private val mutex = Mutex()
    private var loaded = false

    private val _deadlines = MutableStateFlow<List<Deadline>>(emptyList())
    val deadlines: StateFlow<List<Deadline>> = _deadlines.asStateFlow()

    /** Reads the file once. Safe to call many times. */
    suspend fun load() {
        mutex.withLock {
            if (loaded) return
            val list = withContext(Dispatchers.IO) {
                if (!file.exists()) {
                    emptyList()
                } else {
                    try {
                        val array = JSONArray(file.readText())
                        List(array.length()) { i -> Deadline.fromJson(array.getJSONObject(i)) }
                    } catch (e: Exception) {
                        emptyList()
                    }
                }
            }
            _deadlines.value = list.sortedForDisplay()
            loaded = true
        }
    }

    suspend fun get(id: String): Deadline? {
        load()
        return _deadlines.value.firstOrNull { it.id == id }
    }

    suspend fun upsert(item: Deadline) = upsert(listOf(item))

    suspend fun upsert(items: List<Deadline>) = update { current ->
        val byId = current.associateBy { it.id }.toMutableMap()
        items.forEach { byId[it.id] = it }
        byId.values.toList()
    }

    suspend fun delete(id: String) = update { current -> current.filterNot { it.id == id } }

    private suspend fun update(transform: (List<Deadline>) -> List<Deadline>) {
        load()
        mutex.withLock {
            val newList = transform(_deadlines.value).sortedForDisplay()
            withContext(Dispatchers.IO) {
                val array = JSONArray()
                newList.forEach { array.put(it.toJson()) }
                file.writeText(array.toString())
            }
            _deadlines.value = newList
        }
    }

    /** Not-done items first, then whatever is due soonest. */
    private fun List<Deadline>.sortedForDisplay() =
        sortedWith(compareBy<Deadline> { it.isDone }.thenBy { it.dueMillis })
}
