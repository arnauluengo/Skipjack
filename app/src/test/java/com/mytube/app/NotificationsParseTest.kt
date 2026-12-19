package com.mytube.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationsParseTest {
    @Test fun videosAndContinuation() {
        val root = JSONObject(
            """
            {"actions":[{"openPopupAction":{"popup":{"multiPageMenuRenderer":{"sections":[{"multiPageMenuNotificationSectionRenderer":{"items":[
              {"notificationRenderer":{
                "navigationEndpoint":{"watchEndpoint":{"videoId":"dQw4w9WgXcQ"}},
                "shortMessage":{"runs":[{"text":"Channel upload\u00aded: "},{"text":"A title"}]},
                "sentTimeText":{"simpleText":"2 hours ago"},
                "videoThumbnail":{"thumbnails":[{"url":"https://i.ytimg.com/vi/dQw4w9WgXcQ/hq.jpg"}]},
                "contextualMenu":{"menuRenderer":{"items":[{"menuServiceItemRenderer":{"text":{"runs":[{"text":"Hide"},{"text":"Channel Name"}]}}}]}}
              }},
              {"notificationRenderer":{
                "navigationEndpoint":{"browseEndpoint":{"browseId":"UCabc"}},
                "shortMessage":{"simpleText":"A community post"}
              }},
              {"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"next-token"}}}}
            ]}}]}}}}]}
            """.trimIndent(),
        )
        val page = InnerTube.parseNotifications(root)
        assertEquals(1, page.videos.size)
        val video = page.videos.single()
        assertEquals("dQw4w9WgXcQ", video.id)
        assertEquals("A title", video.title)
        assertEquals("Channel Name", video.channel)
        assertEquals("2 hours ago", video.uploaded)
        assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hq.jpg", video.thumbnail)
        assertEquals("next-token", page.next)
    }
}
