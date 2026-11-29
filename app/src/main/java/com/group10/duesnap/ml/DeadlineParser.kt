package com.group10.duesnap.ml

import com.group10.duesnap.data.DeadlineCandidate
import com.group10.duesnap.util.DateUtils

/** One date ML Kit found inside the text (character positions + timestamp). */
data class DateMatch(
    val start: Int,
    val end: Int,
    val text: String,
    val timestampMillis: Long,
    val hasTime: Boolean = false
)

/**
 * Turns raw text + the dates ML Kit found into editable deadline candidates:
 *  - task   = the rest of the line the date is on (or the line above if that's empty)
 *  - course = a course code like INFO-5126 on that line, else the first one in the text
 *
 * Pure Kotlin (no Android calls) so it can be unit tested - see DeadlineParserTest.
 */
object DeadlineParser {

    // Also accepts long dashes (INFO–5126), common when text is copied from Word or a PDF
    private val courseRegex = Regex("""\b([A-Z]{3,4})[-–— ]?(\d{4})\b""")
    // Grade weights like "(10%)" or "25%" are not part of the task name
    private val weightRegex = Regex("""\(?\s*\d{1,3}(\.\d+)?\s?%\s*\)?""")
    private val notCourses = setOf(
        "JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "SEPT",
        "OCT", "NOV", "DEC", "FALL", "TERM", "YEAR", "WEEK"
    )
    private val weekdays = "monday|tuesday|wednesday|thursday|friday|saturday|sunday|mon|tue|tues|wed|thu|thurs|fri|sat|sun"
    private val trailingWords = Regex("""(?i)\b(is due|due date|due|on|by|at|before|deadline|$weekdays)$""")
    private val leadingWords = Regex("""(?i)^(due date|due|deadline)\b""")
    private val whitespace = Regex("""\s+""")
    private val trimChars = charArrayOf(' ', '-', '–', '—', ':', '|', ',', '.', '(', ')', '[', ']', '\t', '•', '*')

    private data class Line(val start: Int, val end: Int, val text: String) {
        fun has(match: DateMatch) = match.start >= start && match.start <= end
    }

    fun parse(
        text: String,
        matches: List<DateMatch>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DeadlineCandidate> {
        val lines = splitLines(text)
        val defaultCourse = findCourse(text).orEmpty()
        val todayStart = DateUtils.startOfDay(nowMillis)
        val seen = HashSet<String>()
        val result = mutableListOf<DeadlineCandidate>()

        for (match in matches.sortedBy { it.start }) {
            val lineIndex = lines.indexOfFirst { match.start >= it.start && match.start <= it.end }
            val lineText = lines.getOrNull(lineIndex)?.text.orEmpty()
            val lineCourse = findCourse(lineText)

            // Remove every date on this line (not just this one), so a line with
            // two dates doesn't leave the other date inside the task
            var task = lineText
            matches.filter { lines.getOrNull(lineIndex)?.has(it) == true }
                .forEach { task = task.replace(it.text, " ") }
            if (lineCourse != null) task = task.replace(courseRegex, " ")
            task = clean(task.replace(weightRegex, " "))
            // Tables often put the task on one line and the date on the next.
            // But if the line above has its own date, it's another deadline, not a task name.
            if (task.length < 3 && lineIndex > 0 && matches.none { lines[lineIndex - 1].has(it) }) {
                task = clean(lines[lineIndex - 1].text.replace(courseRegex, " ").replace(weightRegex, " "))
            }
            if (task.isEmpty()) task = "Deadline"

            val due = if (match.hasTime) match.timestampMillis else DateUtils.endOfDay(match.timestampMillis)

            // Same task on the same day = duplicate
            val key = task.lowercase() + "|" + DateUtils.dayKey(due)
            if (!seen.add(key)) continue

            result += DeadlineCandidate(
                course = lineCourse ?: defaultCourse,
                task = task.take(80),
                dueMillis = due,
                include = due >= todayStart,   // past dates start unticked
                sourceText = lineText.trim()
            )
        }
        return result.sortedBy { it.dueMillis }
    }

    /** "INFO-5126", "INFO 5126" or "INFO5126" -> "INFO-5126". */
    fun findCourse(text: String): String? =
        courseRegex.findAll(text)
            .firstOrNull { it.groupValues[1] !in notCourses }
            ?.let { "${it.groupValues[1]}-${it.groupValues[2]}" }

    /** Removes leftover punctuation and words like "due", "on", "Friday". */
    internal fun clean(raw: String): String {
        var s = raw.replace(whitespace, " ").trim(*trimChars)
        repeat(3) { s = s.replace(trailingWords, "").trim(*trimChars) }
        s = s.replace(leadingWords, "").trim(*trimChars)
        return s
    }

    private fun splitLines(text: String): List<Line> {
        val lines = mutableListOf<Line>()
        var start = 0
        while (true) {
            val newline = text.indexOf('\n', start)
            val end = if (newline == -1) text.length else newline
            lines += Line(start, end, text.substring(start, end))
            if (newline == -1) break
            start = newline + 1
        }
        return lines
    }
}
