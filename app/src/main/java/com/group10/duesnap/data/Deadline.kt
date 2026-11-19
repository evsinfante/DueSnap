package com.group10.duesnap.data

import org.json.JSONObject
import java.util.UUID

/** A saved deadline card. Part of the "Model" layer in MVVM. */
data class Deadline(
    val id: String = UUID.randomUUID().toString(),
    val course: String,
    val task: String,
    val dueMillis: Long,
    val remindDaysBefore: Int = 2,
    val isDone: Boolean = false,
    val sourceText: String = ""
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("course", course)
        .put("task", task)
        .put("dueMillis", dueMillis)
        .put("remindDaysBefore", remindDaysBefore)
        .put("isDone", isDone)
        .put("sourceText", sourceText)

    companion object {
        fun fromJson(json: JSONObject) = Deadline(
            id = json.getString("id"),
            course = json.optString("course"),
            task = json.optString("task"),
            dueMillis = json.getLong("dueMillis"),
            remindDaysBefore = json.optInt("remindDaysBefore", 2),
            isDone = json.optBoolean("isDone", false),
            sourceText = json.optString("sourceText")
        )
    }
}
