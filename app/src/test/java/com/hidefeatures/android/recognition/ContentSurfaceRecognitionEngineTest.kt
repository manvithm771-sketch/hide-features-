package com.hidefeatures.android.recognition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentSurfaceRecognitionEngineTest {
    @Test fun identifiesInstagramReelCardFromResourceId() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.instagram.android", resourceId = "com.instagram:id/reel_item", clickable = true)
        ))
        assertEquals(ContentSurface.INSTAGRAM_REEL_CARD, report.candidates.single().surface)
    }

    @Test fun identifiesInstagramReelsPlayerFromPlayerAncestor() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.instagram.android", semanticKinds = setOf("reels"),
                ancestorPath = "root:FrameLayout <- reel_player:PlayerView", clickable = true)
        ))
        assertEquals(ContentSurface.INSTAGRAM_REELS_PLAYER, report.candidates.single().surface)
    }

    @Test fun identifiesYoutubeShortsShelfFromSemanticLabelAndRecyclerAncestor() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube", semanticKinds = setOf("shorts"),
                ancestorPath = "home:FrameLayout <- shorts_shelf:RecyclerView", clickable = true)
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_SHELF, report.candidates.single().surface)
    }

    @Test fun identifiesWideScrollableShortsShelf() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube", resourceId = "shorts_item",
                clickable = true, scrollable = true,
                bounds = intArrayOf(0, 100, 400, 260))
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_SHELF, report.candidates.single().surface)
    }

    @Test fun doesNotClassifyVerticalRecyclerAsWholeShortsShelf() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube", resourceId = "shorts_item",
                ancestorPath = "home:FrameLayout <- feed_recycler:RecyclerView",
                clickable = true, scrollable = true,
                bounds = intArrayOf(0, 100, 400, 820))
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_RESULT, report.candidates.single().surface)
    }

    @Test fun identifiesYoutubeReelNamedShortsCardFromResourceId() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube", resourceId = "com.google.android.youtube:id/reel_item",
                clickable = true)
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_RESULT, report.candidates.single().surface)
    }

    @Test fun identifiesYoutubeShortsPlayer() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube", resourceId = "shorts_player",
                className = "VideoPlayerView", clickable = true)
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_PLAYER, report.candidates.single().surface)
    }

    @Test fun identifiesInstagramNativeClipsViewerResourceId() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.instagram.android",
                resourceId = "com.instagram.android:id/clips_viewer_view_pager",
                className = "androidx.viewpager.widget.ViewPager",
                clickable = false, scrollable = false)
        ))
        assertEquals(ContentSurface.INSTAGRAM_REELS_PLAYER, report.candidates.single().surface)
    }

    @Test fun identifiesYoutubeNativeShortsRecyclerResourceId() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube",
                resourceId = "com.google.android.youtube:id/reel_recycler",
                className = "android.support.v7.widget.RecyclerView",
                clickable = false, scrollable = false)
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_PLAYER, report.candidates.single().surface)
    }

    @Test fun identifiesInstagramClipsViewerSiblingContainers() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.instagram.android",
                resourceId = "com.instagram.android:id/clips_viewer_container",
                className = "android.widget.FrameLayout",
                clickable = false, scrollable = false)
        ))
        assertEquals(ContentSurface.INSTAGRAM_REELS_PLAYER, report.candidates.single().surface)
    }

    @Test fun identifiesYoutubeShortsPlayerSiblingContainers() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube",
                resourceId = "com.google.android.youtube:id/reel_watch_fragment_root",
                className = "android.widget.FrameLayout",
                clickable = false, scrollable = false)
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_PLAYER, report.candidates.single().surface)
    }


    @Test fun recognizesEverySupportedInstagramNativeClipsPlayerRoot() {
        val ids = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_viewer_container",
            "com.instagram.android:id/clips_viewer_video_layout"
        )
        ids.forEach { id ->
            val report = ContentSurfaceRecognitionEngine.recognize(listOf(
                signal("com.instagram.android", resourceId = id, clickable = false, scrollable = false)
            ))
            assertEquals(id, ContentSurface.INSTAGRAM_REELS_PLAYER, report.candidates.single().surface)
        }
    }

    @Test fun recognizesEverySupportedYoutubeNativeShortsPlayerRoot() {
        val ids = listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_watch_fragment_root"
        )
        ids.forEach { id ->
            val report = ContentSurfaceRecognitionEngine.recognize(listOf(
                signal("com.google.android.youtube", resourceId = id, clickable = false, scrollable = false)
            ))
            assertEquals(id, ContentSurface.YOUTUBE_SHORTS_PLAYER, report.candidates.single().surface)
        }
    }

    @Test fun doesNotClassifyOrdinaryYoutubeWatchPlayerAsShorts() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube", resourceId = "video_player",
                className = "VideoPlayerView",
                ancestorPath = "watch:FrameLayout <- player:FrameLayout",
                clickable = true)
        ))
        assertTrue(report.candidates.isEmpty())
    }

    @Test fun doesNotClassifyOrdinaryInstagramVideoViewerAsReelsPlayer() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.instagram.android", resourceId = "video_viewer",
                className = "VideoPlayerView",
                ancestorPath = "media_viewer:FrameLayout <- player:FrameLayout",
                clickable = true)
        ))
        assertTrue(report.candidates.isEmpty())
    }

    @Test fun identifiesShortsSearchResultWithoutBlockingWholeSearchScreen() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube", resourceId = "shorts_thumbnail",
                ancestorPath = "search_results:RecyclerView <- shorts_result:ViewGroup",
                clickable = true, bounds = intArrayOf(8, 180, 190, 470))
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_RESULT, report.candidates.single().surface)
    }

    @Test fun ignoresOrdinaryVideoAndGenericVideoLabels() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.instagram.android", resourceId = "video_post",
                semanticKinds = setOf("video"), clickable = true),
            signal("com.google.android.youtube", resourceId = "video_card",
                semanticKinds = setOf("video"), clickable = true)
        ))
        assertTrue(report.candidates.isEmpty())
    }

    @Test fun ignoresInstagramCaptionMentioningReelsWithoutReelContainer() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.instagram.android", semanticKinds = setOf("reels"),
                ancestorPath = "home:FrameLayout <- post_card:LinearLayout", clickable = true)
        ))
        assertTrue(report.candidates.isEmpty())
    }

    @Test fun identifiesInstagramReelBadgeInsideOpaqueClickablePostContainer() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.instagram.android",
                ancestorPath = "home:FrameLayout <- post_card:ViewGroup",
                clickable = true, exactShortFormLabel = true)
        ))
        assertEquals(ContentSurface.INSTAGRAM_REEL_CARD, report.candidates.single().surface)
    }

    @Test fun identifiesYoutubeShortsBadgeInsideOpaqueSearchResultContainer() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube",
                ancestorPath = "search_results:RecyclerView <- result_card:ViewGroup",
                clickable = true, exactShortFormLabel = true)
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_RESULT, report.candidates.single().surface)
    }

    @Test fun identifiesYoutubeShortsCardWithCombinedShortAndPlayDescription() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube",
                semanticKinds = setOf("short"), clickable = true,
                ancestorPath = "results:RecyclerView <- opaque_button:ViewGroup",
                exactShortFormLabel = true)
        ))
        assertEquals(ContentSurface.YOUTUBE_SHORTS_RESULT, report.candidates.single().surface)
    }

    @Test fun ignoresYoutubeVideoTitleMentioningShortsWithoutShortsContainer() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube", semanticKinds = setOf("shorts"),
                ancestorPath = "home:FrameLayout <- video_card:RecyclerView", clickable = true)
        ))
        assertTrue(report.candidates.isEmpty())
    }

    @Test fun ignoresInvisibleShortFormNodes() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.instagram.android", resourceId = "reel_item",
                clickable = true, visible = false)
        ))
        assertTrue(report.candidates.isEmpty())
    }

    @Test fun ignoresNavigationRegion() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.instagram.android", resourceId = "reel_tab",
                clickable = true, bottomNavigationRegion = true),
            signal("com.google.android.youtube", semanticKinds = setOf("shorts"),
                clickable = true, bottomNavigationRegion = true)
        ))
        assertTrue(report.candidates.isEmpty())
    }

    @Test fun ignoresNonInteractiveTextAndEmptyBounds() {
        val report = ContentSurfaceRecognitionEngine.recognize(listOf(
            signal("com.google.android.youtube", semanticKinds = setOf("shorts")),
            signal("com.google.android.youtube", resourceId = "shorts_card",
                clickable = true, bounds = intArrayOf(0, 0, 0, 0))
        ))
        assertTrue(report.candidates.isEmpty())
    }

    private fun signal(
        packageName: String,
        resourceId: String = "",
        className: String = "android.view.View",
        ancestorPath: String = "",
        semanticKinds: Set<String> = emptySet(),
        clickable: Boolean = false,
        scrollable: Boolean = false,
        bottomNavigationRegion: Boolean = false,
        bounds: IntArray = intArrayOf(0, 100, 400, 600),
        visible: Boolean = true,
        exactShortFormLabel: Boolean = false
    ) = ContentNodeSignal(
        packageName, resourceId, className, ancestorPath, semanticKinds, clickable,
        scrollable, bottomNavigationRegion, bounds[0], bounds[1], bounds[2], bounds[3], visible,
        exactShortFormLabel
    )
}
