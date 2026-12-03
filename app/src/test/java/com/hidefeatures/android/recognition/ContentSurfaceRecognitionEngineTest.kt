package com.hidefeatures.android.recognition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentSurfaceRecognitionEngineTest {
    @Test
    fun identifiesInstagramReelCardFromExplicitResourceId() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal(packageName = "com.instagram.android", resourceId = "com.instagram:id/reel_item",
                clickable = true)
        ))
        assertEquals(ContentSurface.INSTAGRAM_REEL_CARD, report.candidates.single().surface)
    }

    @Test
    fun identifiesInstagramReelsPlayer() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal(packageName = "com.instagram.android", resourceId = "reel_player",
                className = "VideoPlayerView", clickable = true)
        ))
        assertEquals(ContentSurface.INSTAGRAM_REELS_PLAYER, report.candidates.single().surface)
    }

    @Test
    fun identifiesYoutubeShortsShelf() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal(packageName = "com.google.android.youtube", resourceId = "shorts_shelf",
                scrollable = true)
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_SHELF, report.candidates.single().surface)
    }

    @Test
    fun ignoresOrdinaryVideoAndUnrelatedLabels() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal(packageName = "com.instagram.android", resourceId = "video_post", clickable = true),
            signal(packageName = "com.google.android.youtube", resourceId = "video_card",
                contentDescription = "Normal video", clickable = true)
        ))
        assertTrue(report.candidates.isEmpty())
    }

    @Test
    fun ignoresNavigationRegionAndNonInteractiveText() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal(packageName = "com.instagram.android", resourceId = "reel_item",
                clickable = true, bottomNavigationRegion = true),
            signal(packageName = "com.google.android.youtube", contentDescription = "Shorts",
                clickable = false)
        ))
        assertTrue(report.candidates.isEmpty())
    }

    private fun signal(
        packageName: String,
        resourceId: String = "",
        className: String = "android.view.View",
        contentDescription: String = "",
        clickable: Boolean = false,
        scrollable: Boolean = false,
        bottomNavigationRegion: Boolean = false
    ) = ContentNodeSignal(
        packageName, resourceId, className, contentDescription, clickable, scrollable,
        bottomNavigationRegion, 0, 100, 400, 600
    )
}
