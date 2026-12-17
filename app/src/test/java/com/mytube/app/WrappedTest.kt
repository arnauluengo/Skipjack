package com.mytube.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class WrappedTest {
    @Test
    fun decemberOnlyOffersTheYearlyRecap() {
        assertEquals(2026, Wrapped.recapYear(LocalDate.of(2026, 12, 1)))
        assertEquals(2026, Wrapped.recapYear(LocalDate.of(2026, 12, 31)))
        assertNull(Wrapped.recapYear(LocalDate.of(2026, 11, 30)))
        assertNull(Wrapped.recapYear(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun recapMergesLocalYearWithYoutubeHistoryAndSkipsDuplicates() {
        val today = LocalDate.of(2026, 12, 17).toEpochDay()
        val lastYear = LocalDate.of(2025, 12, 31).toEpochDay()
        val local = listOf(
            Played("a", "A", "One", 600, today - 2, 9, "https://a/one.jpg"),
            Played("b", "B", "One", 900, today - 1, 21, "https://a/one.jpg"),
            Played("c", "C", "Two", 300, today, 21, "https://a/two.jpg"),
            Played("d", "D", "Two", 1_200, today - 8, 10, "https://a/two.jpg"),
            Played("old", "Old", "One", 3_600, lastYear, 12),
        )
        val history = listOf(
            Played("b", "B", "One", 999, -1, -1), // already watched on this phone: not counted twice
            Played("h1", "H1", "Three", 1_800, -1, -1),
            Played("h2", "H2", "Three", 60, -1, -1),
            Played("h1", "H1", "Three", 1_800, -1, -1), // repeated history entry
        )
        val year = Wrapped.recap(local, 2026, history)
        assertEquals(6, year.plays)
        assertEquals(4, year.localPlays)
        assertEquals(2, year.youtubePlays)
        assertEquals((600 + 900 + 300 + 1200 + 1800 + 60) / 60, year.minutes)
        assertEquals(listOf("Three", "One", "Two"), year.top.map { it.name })
        assertEquals(listOf(1_860L, 1_500L, 1_500L), year.top.map { it.seconds })
        assertEquals("https://a/one.jpg", year.top[1].avatar)
        assertEquals(600L, year.hours[9])
        assertEquals(1_200L, year.hours[10])
        assertEquals(1_200L, year.hours[21])
        assertEquals(3, year.streak) // Dec 15, 16, 17
        assertEquals(4, year.days)
        assertEquals(today - 8, year.topDay?.day)
        assertEquals(1_200L, year.topDay?.seconds)
        assertEquals(12, year.topMonth?.month)
        assertEquals(3_000L, year.topMonth?.seconds)
        assertEquals(0, Wrapped.recap(local, 2024).plays)
    }

    @Test
    fun historyPageReadsPercentAndNextToken() {
        val renderer = JSONObject(
            """
            {"videoRenderer": {
              "videoId": "abcdefghijk",
              "title": {"runs": [{"text": "A video"}]},
              "ownerText": {"runs": [{"text": "A channel"}]},
              "lengthText": {"simpleText": "10:00"},
              "thumbnailOverlays": [{"thumbnailOverlayResumePlaybackRenderer": {"percentDurationWatched": 40}}]
            }}
            """.trimIndent(),
        )
        val root = JSONObject().put("contents", renderer).put(
            "onResponseReceivedActions",
            JSONObject().put(
                "continuationItemRenderer",
                JSONObject().put("continuationEndpoint", JSONObject().put("continuationCommand", JSONObject().put("token", "next-token"))),
            ),
        )
        val (plays, next) = InnerTube.parseHistoryPage(root)
        assertEquals(1, plays.size)
        assertEquals("abcdefghijk", plays[0].item.id)
        assertEquals("A video", plays[0].item.title)
        assertEquals("A channel", plays[0].item.channel)
        assertEquals(40, plays[0].percent)
        assertEquals("next-token", next)
        assertEquals(240L, Wrapped.historyPlayed(plays)[0].seconds)
    }

    @Test
    fun historySecondsUseYoutubePercentWatched() {
        assertEquals(600L, Wrapped.watchedSeconds(600, null))
        assertEquals(300L, Wrapped.watchedSeconds(600, 50))
        assertEquals(600L, Wrapped.watchedSeconds(600, 100))
        assertEquals(600L, Wrapped.watchedSeconds(600, 0))
        assertEquals(0L, Wrapped.watchedSeconds(0, 50))
    }
}
