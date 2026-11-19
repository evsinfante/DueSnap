package com.group10.duesnap.data

/**
 * A date ML Kit found that the user has NOT saved yet.
 * Fields are `var` so the Review screen can edit them before saving.
 */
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
