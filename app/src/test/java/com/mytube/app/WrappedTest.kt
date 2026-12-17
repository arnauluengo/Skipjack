package com.mytube.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WrappedTest {
    @Test
    fun summaryCountsOnlyTheChosenWindowAndSkipsBlankChannels() {
        val today = 20_000L
        val plays = listOf(
            Played("a", "A", "Channel", 600, today),
            Played("b", "B", "Channel", 1_200, today - 3),
            Played("c", "C", "Other", 300, today - 5),
            Played("d", "D", "", 60, today),
            Played("older", "Older", "Channel", 600, today - 15),
        )
        val week = Wrapped.summarize(plays, 7, today)
        assertEquals(4, week.plays)
        assertEquals(36L, week.minutes)
        assertEquals(3, week.days)
        assertEquals(listOf("Channel" to 1_800L, "Other" to 300L), week.top)

        val month = Wrapped.summarize(plays, 30, today)
        assertEquals(5, month.plays)
        assertEquals(46L, month.minutes)
    }

    @Test
    fun hoursStreakAndYearlyRecap() {
        val today = LocalDate.of(2026, 12, 17).toEpochDay()
        val lastYear = LocalDate.of(2025, 12, 31).toEpochDay()
        val plays = listOf(
            Played("a", "A", "One", 600, today - 2, 9),
            Played("b", "B", "One", 900, today - 1, 21),
            Played("c", "C", "Two", 300, today, 21),
            Played("d", "D", "Two", 1_200, today - 8, 10),
            Played("old", "Old", "One", 3_600, lastYear, 12),
        )
        val week = Wrapped.summarize(plays, 7, today)
        assertEquals(600L, week.hours[9])
        assertEquals(1_200L, week.hours[21])
        assertEquals(0L, week.hours[10])
        assertEquals(3, week.streak)

        val year = Wrapped.recap(plays, 2026)
        assertEquals(4, year.plays)
        assertEquals(50L, year.minutes)
        assertEquals(1_200L, year.hours[10])
        assertEquals(3, year.streak)
        assertEquals(0, Wrapped.recap(plays, 2024).plays)
    }
}
