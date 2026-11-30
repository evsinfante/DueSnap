package com.group10.duesnap.data

/** A date found by ML Kit, editable before saving. */
data class DeadlineCandidate(
    var course: String,
    var task: String,
    var dueMillis: Long,
    var remindDaysBefore: Int = 2,
    var include: Boolean = true,
    val sourceText: String = ""
) {
    fun toDeadline() = Deadline(
        course = course.trim(),
        task = task.trim(),
        dueMillis = dueMillis,
        remindDaysBefore = remindDaysBefore,
        sourceText = sourceText
    )
}
