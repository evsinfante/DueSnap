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
}
