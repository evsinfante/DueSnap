package com.group10.duesnap.ml

import com.group10.duesnap.data.DeadlineCandidate
import com.group10.duesnap.util.DateUtils

/** A date ML Kit found in the text. */
data class DateMatch(
    val start: Int,
    val end: Int,
    val text: String,
    val timestampMillis: Long,
    val hasTime: Boolean = false
)

/** Turns the text and the dates ML Kit found into deadline candidates. */
object DeadlineParser {

    // Also accepts long dashes, e.g. INFO–5126
    private val courseRegex = Regex("""\b([A-Z]{3,4})[-–— ]?(\d{4})\b""")
    // Grade weights like "(10%)"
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

            // Remove every date on this line from the task
            var task = lineText
            matches.filter { lines.getOrNull(lineIndex)?.has(it) == true }
                .forEach { task = task.replace(it.text, " ") }
            if (lineCourse != null) task = task.replace(courseRegex, " ")
            task = clean(task.replace(weightRegex, " "))
            // Use the line above if this line has no task (unless it has its own date)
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

    /** Finds a course code and formats it like INFO-5126. */
    fun findCourse(text: String): String? =
        courseRegex.findAll(text)
            .firstOrNull { it.groupValues[1] !in notCourses }
            ?.let { "${it.groupValues[1]}-${it.groupValues[2]}" }

    /** Removes punctuation and words like "due" and "on". */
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
