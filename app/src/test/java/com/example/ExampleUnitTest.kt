package com.example

import com.example.data.model.NotificationType
import com.example.data.model.ReactionType
import com.example.data.model.ReportStatus
import com.example.data.model.StoryMediaType
import com.example.data.model.Video
import com.example.data.model.VideoFormat
import com.example.data.model.VideoVisibility
import com.example.data.repository.AuthManager
import com.example.data.repository.SocialAdminRepository
import com.example.data.util.MediaUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `formatCount formats thousands millions and billions`() {
        assertEquals("0", MediaUtils.formatCount(0L))
        assertEquals("999", MediaUtils.formatCount(999L))
        assertEquals("1.5K", MediaUtils.formatCount(1_500L))
        assertEquals("2.5M", MediaUtils.formatCount(2_500_000L))
        assertEquals("1.2B", MediaUtils.formatCount(1_200_000_000L))
    }

    @Test
    fun `formatDuration formats mm_ss and hh_mm_ss`() {
        assertEquals("0:00", MediaUtils.formatDuration(0L))
        assertEquals("1:05", MediaUtils.formatDuration(65L))
        assertEquals("1:01:01", MediaUtils.formatDuration(3_661L))
        assertEquals("0:00", MediaUtils.formatDuration(-10L))
    }

    @Test
    fun `formatWatchTime formats seconds minutes and hours`() {
        assertEquals("45s", MediaUtils.formatWatchTime(45L))
        assertEquals("2m 5s", MediaUtils.formatWatchTime(125L))
        assertEquals("1h 2m", MediaUtils.formatWatchTime(3_720L))
    }

    @Test
    fun `isSafeMediaUrl validates allowed schemes only`() {
        assertTrue(MediaUtils.isSafeMediaUrl("https://cdn.example.com/video.mp4"))
        assertTrue(MediaUtils.isSafeMediaUrl("http://example.com/stream.m3u8"))
        assertTrue(MediaUtils.isSafeMediaUrl("data:image/jpeg;base64,abc123"))
        assertTrue(MediaUtils.isSafeMediaUrl("file:///data/user/0/app/clip.mp4"))

        assertFalse(MediaUtils.isSafeMediaUrl(""))
        assertFalse(MediaUtils.isSafeMediaUrl("   "))
        assertFalse(MediaUtils.isSafeMediaUrl("javascript:alert(1)"))
        assertFalse(MediaUtils.isSafeMediaUrl("ftp://files.example.com/v.mp4"))
    }

    @Test
    fun `model enum parsers fallback safely on unknown values`() {
        assertEquals(VideoFormat.SHORT, VideoFormat.fromRaw("SHORT"))
        assertEquals(VideoFormat.VIDEO, VideoFormat.fromRaw("UNKNOWN"))
        assertEquals(VideoVisibility.UNLISTED, VideoVisibility.fromRaw("UNLISTED"))
        assertEquals(VideoVisibility.PUBLIC, VideoVisibility.fromRaw(null))
        assertEquals(ReactionType.DISLIKE, ReactionType.fromRaw("DISLIKE"))
        assertNull(ReactionType.fromRaw("INVALID"))
        assertEquals(StoryMediaType.VIDEO, StoryMediaType.fromRaw("VIDEO"))
        assertEquals(StoryMediaType.PHOTO, StoryMediaType.fromRaw("OTHER"))
        assertEquals(NotificationType.SUBSCRIBER, NotificationType.fromRaw("SUBSCRIBER"))
        assertEquals(NotificationType.NEW_VIDEO, NotificationType.fromRaw("BAD"))
        assertEquals(ReportStatus.REMOVED, ReportStatus.fromRaw("REMOVED"))
        assertEquals(ReportStatus.PENDING, ReportStatus.fromRaw("BAD"))
    }

    @Test
    fun `video computed properties reflect format and visibility`() {
        val shortVideo = Video(format = VideoFormat.SHORT.name, visibility = VideoVisibility.PRIVATE.name)
        assertTrue(shortVideo.isShortFormat)
        assertEquals(VideoVisibility.PRIVATE, shortVideo.visibilityEnum)
    }

    @Test
    fun `bootstrap admin constant and default categories are configured`() {
        assertEquals("Abhinendra81singh@gmail.com", AuthManager.BOOTSTRAP_ADMIN_EMAIL)
        assertFalse(AuthManager.isBootstrapAdmin(null))
        assertTrue(SocialAdminRepository.DEFAULT_CATEGORIES.containsAll(listOf("Music", "Gaming", "Tech")))
        assertEquals(
            SocialAdminRepository.DEFAULT_CATEGORIES.size,
            SocialAdminRepository.DEFAULT_CATEGORIES.distinct().size
        )
    }
}
