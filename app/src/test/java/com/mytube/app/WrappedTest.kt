package com.mytube.app

import org.junit.Assert.assertEquals
import org.junit.Test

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
}
