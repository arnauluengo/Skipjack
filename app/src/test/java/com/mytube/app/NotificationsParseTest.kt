package com.mytube.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationsParseTest {
    @Test fun keepsEveryNotificationWithLogoAndReplyTarget() {
        val root = JSONObject(
            """
            {"actions":[{"openPopupAction":{"popup":{"multiPageMenuRenderer":{"sections":[{"multiPageMenuNotificationSectionRenderer":{"items":[
              {"notificationRenderer":{
                "notificationId":"n1",
                "navigationEndpoint":{"watchEndpoint":{"videoId":"dQw4w9WgXcQ"}},
                "shortMessage":{"runs":[{"text":"Channel upload\u00aded: "},{"text":"A title"}]},
                "sentTimeText":{"simpleText":"2 hours ago"},
                "videoThumbnail":{"thumbnails":[{"url":"https://i.ytimg.com/vi/dQw4w9WgXcQ/hq.jpg"}]},
                "thumbnail":{"thumbnails":[{"url":"https://yt3.ggpht.com/logo=hq.jpg"}]},
                "contextualMenu":{"menuRenderer":{"items":[{"menuServiceItemRenderer":{"text":{"runs":[{"text":"Hide"},{"text":"Channel Name"}]}}}]}}
              }},
              {"notificationRenderer":{
                "notificationId":"n2",
                "navigationEndpoint":{"commandExecutorCommand":{"commands":[{"watchEndpoint":{"videoId":"shortVideo1"}}]}},
                "shortMessage":{"simpleText":"Someone replied to your comment: Nice!"},
                "sentTimeText":{"simpleText":"1 hour ago"},
                "thumbnail":{"thumbnails":[{"url":"https://yt3.ggpht.com/reply-logo=hq.jpg"}]}
              }},
              {"notificationRenderer":{
                "notificationId":"n3",
                "navigationEndpoint":{"browseEndpoint":{"browseId":"UCabc"}},
                "shortMessage":{"simpleText":"Channel posted: Hello community"},
                "sentTimeText":{"simpleText":"3 hours ago"},
                "thumbnail":{"thumbnails":[{"url":"https://yt3.ggpht.com/post-logo=hq.jpg"}]}
              }},
              {"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"next-token"}}}}
            ]}}]}}}}]}
            """.trimIndent(),
        )
        val page = InnerTube.parseNotifications(root)
        assertEquals(3, page.videos.size)
        val video = page.videos[0]
        assertEquals("dQw4w9WgXcQ", video.id)
        assertEquals("A title", video.title)
        assertEquals("Channel Name", video.channel)
        assertEquals("2 hours ago", video.uploaded)
        assertEquals("https://yt3.ggpht.com/logo=hq.jpg", video.avatar)
        val reply = page.videos[1]
        assertEquals("shortVideo1", reply.id)
        assertEquals("Nice!", reply.title)
        assertEquals("https://yt3.ggpht.com/reply-logo=hq.jpg", reply.avatar)
        val post = page.videos[2]
        assertEquals("n:n3", post.id)
        assertEquals("Hello community", post.title)
        assertEquals("https://yt3.ggpht.com/post-logo=hq.jpg", post.avatar)
        assertEquals("next-token", page.next)
    }
}
