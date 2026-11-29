package com.group10.duesnap

import com.group10.duesnap.ml.DateMatch
import com.group10.duesnap.ml.DeadlineParser
import com.group10.duesnap.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plain JVM tests for the parsing logic (no emulator needed). Right-click -> Run. */
class DeadlineParserTest {

    private val now = System.currentTimeMillis()

    private fun match(text: String, dateText: String, daysFromNow: Int): DateMatch {
        val start = text.indexOf(dateText)
        return DateMatch(start, start + dateText.length, dateText, now + daysFromNow * DateUtils.DAY_MS)
    }

    @Test
    fun findsTaskAndCourseForEachDate() {
        val text = "INFO-5126 Assignment 1 due Oct 3\nMidterm exam: Nov 10"
        val result = DeadlineParser.parse(
            text,
            listOf(match(text, "Oct 3", 10), match(text, "Nov 10", 40)),
            now
        )

        assertEquals(2, result.size)
        assertEquals("Assignment 1", result[0].task)
        assertEquals("INFO-5126", result[0].course)
        assertEquals("Midterm exam", result[1].task)
        assertEquals("INFO-5126", result[1].course)   // falls back to the first course in the text
        assertTrue(result.all { it.include })
    }

    @Test
    fun pastDatesStartUnticked() {
        val text = "Lab 1 due Sept 5"
        val result = DeadlineParser.parse(text, listOf(match(text, "Sept 5", -5)), now)
        assertFalse(result.single().include)
    }

    @Test
    fun duplicatesAreRemoved() {
        val text = "Quiz 2 due Oct 3\nQuiz 2 due Oct 3"
        val second = text.lastIndexOf("Oct 3")
        val result = DeadlineParser.parse(
            text,
            listOf(
                match(text, "Oct 3", 10),
                DateMatch(second, second + 5, "Oct 3", now + 10 * DateUtils.DAY_MS)
            ),
            now
        )
        assertEquals(1, result.size)
    }

    @Test
    fun cleanRemovesFillerWords() {
        assertEquals("Lab 3", DeadlineParser.clean("Lab 3 is due on "))
        assertEquals("Essay", DeadlineParser.clean("Essay - due Friday,"))
    }

    @Test
    fun courseCodeFormats() {
        assertEquals("INFO-5126", DeadlineParser.findCourse("INFO 5126 outline"))
        assertEquals("CRIM-3001", DeadlineParser.findCourse("CRIM3001"))
    }

    @Test
    fun gradeWeightsAreRemovedFromTask() {
        val text = "Assignment 1 (10%) – due Friday, December 4\nMidterm\t25%\tDec 15"
        val result = DeadlineParser.parse(
            text,
            listOf(match(text, "Friday, December 4", 5), match(text, "Dec 15", 16)),
            now
        )
        assertEquals("Assignment 1", result[0].task)
        assertEquals("Midterm", result[1].task)
    }

    @Test
    fun otherDateOnSameLineIsNotLeftInTask() {
        val text = "Quiz 3 Dec 3 / Quiz 4 Dec 10"
        val result = DeadlineParser.parse(
            text,
            listOf(match(text, "Dec 3", 4), match(text, "Dec 10", 11)),
            now
        )
        assertEquals(2, result.size)
        assertTrue(result.none { it.task.contains("Dec") })
    }

    @Test
    fun courseCodeWithLongDash() {
        assertEquals("INFO-5126", DeadlineParser.findCourse("INFO–5126 outline"))   // en dash
        assertEquals("INFO-5126", DeadlineParser.findCourse("INFO—5126 outline"))   // em dash

        val text = "INFO–5126 Lab 6 due Dec 6"
        val result = DeadlineParser.parse(text, listOf(match(text, "Dec 6", 7)), now)
        assertEquals("INFO-5126", result.single().course)
        assertEquals("Lab 6", result.single().task)
    }

    @Test
    fun lineAboveWithItsOwnDateIsNotUsedAsTask() {
        // How OCR often reads a photographed table: one column at a time
        val text = "Assignment 1\nAssignment 2\nDue date\nDec 4\nDec 11"
        val result = DeadlineParser.parse(
            text,
            listOf(match(text, "Dec 4", 5), match(text, "Dec 11", 12)),
            now
        )
        assertEquals(listOf("Deadline", "Deadline"), result.map { it.task })
    }
}
