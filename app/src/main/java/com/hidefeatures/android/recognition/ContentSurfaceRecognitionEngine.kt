package com.hidefeatures.android.recognition

import java.util.Locale

/**
 * Conservative semantic detection for short-form surfaces in native app accessibility trees.
 * Candidate bounds feed the opt-in overlay controller; signatures still require real-device validation.
 */
object ContentSurfaceRecognitionEngine {
    private const val INSTAGRAM = "com.instagram.android"
    private const val YOUTUBE = "com.google.android.youtube"

    fun recognize(signals: List<ContentNodeSignal>): ContentSurfaceRecognitionReport {
        val candidates = mutableListOf<ContentSurfaceCandidate>()
        signals.forEach { signal ->
            if (!signal.visible || signal.bottomNavigationRegion) return@forEach
            if (signal.right <= signal.left || signal.bottom <= signal.top) return@forEach
            if (!signal.clickable && !signal.scrollable) return@forEach

            val id = signal.resourceId.lowercase(Locale.ROOT)
            val ancestors = signal.ancestorPath.lowercase(Locale.ROOT)
            val className = signal.className.lowercase(Locale.ROOT)

            when (signal.packageName) {
                INSTAGRAM -> {
                    val idMatch = id.contains("reel")
                    val labelMatch = signal.semanticKinds.any { it == "reel" || it == "reels" }
                    val exactLabelMatch = signal.exactShortFormLabel
                    val reelContext = ancestors.contains("reel") || className.contains("reel")
                    // Exact standalone Reel badges inside clickable cards are valid signals
                    // even when the app uses opaque container IDs. Caption sentences remain ignored.
                    if (!idMatch && !(labelMatch && reelContext) &&
                        !(exactLabelMatch && signal.clickable)) return@forEach
                    val hasReelIdentity = idMatch || ancestors.contains("reel") ||
                        className.contains("reel") || exactLabelMatch
                    val hasPlayerIdentity = id.contains("player") || id.contains("viewer") ||
                        ancestors.contains("player") || ancestors.contains("viewer") ||
                        className.contains("player") || className.contains("viewer")
                    // A generic Instagram video viewer is not a Reel player.
                    val player = hasReelIdentity && hasPlayerIdentity
                    candidates += ContentSurfaceCandidate(
                        if (player) ContentSurface.INSTAGRAM_REELS_PLAYER else ContentSurface.INSTAGRAM_REEL_CARD,
                        buildList {
                            if (idMatch) add("reel_resource_id")
                            if (labelMatch) add("reel_semantic_label")
                            if (ancestors.contains("reel")) add("reel_ancestor")
                            if (signal.clickable) add("clickable")
                            if (signal.scrollable) add("scrollable")
                        },
                        signal.left, signal.top, signal.right, signal.bottom
                    )
                }
                YOUTUBE -> {
                    val idMatch = id.contains("shorts")
                    val labelMatch = "shorts" in signal.semanticKinds
                    val exactLabelMatch = signal.exactShortFormLabel
                    val shortsContext = ancestors.contains("shorts") || ancestors.contains("shelf") ||
                        ancestors.contains("carousel") || className.contains("shorts")
                    // Exact standalone Shorts badges on clickable results remain detectable
                    // when YouTube uses opaque container IDs. Titles mentioning Shorts are not.
                    if (!idMatch && !(labelMatch && shortsContext) &&
                        !(exactLabelMatch && signal.clickable)) return@forEach
                    val hasShortsIdentity = idMatch || ancestors.contains("shorts") ||
                        className.contains("shorts") || exactLabelMatch
                    val hasPlayerIdentity = id.contains("player") ||
                        ancestors.contains("player") || className.contains("player")
                    // "watch" is used by ordinary YouTube video playback; it is
                    // never sufficient evidence that the active player is Shorts.
                    val player = hasShortsIdentity && hasPlayerIdentity
                    val width = signal.right - signal.left
                    val height = signal.bottom - signal.top
                    val wideScrollableContainer = signal.scrollable && width >= height * 1.2
                    val shelf = id.contains("shelf") || ancestors.contains("shelf") ||
                        ancestors.contains("carousel") || wideScrollableContainer
                    val surface = when {
                        player -> ContentSurface.YOUTUBE_SHORTS_PLAYER
                        shelf -> ContentSurface.YOUTUBE_SHORTS_SHELF
                        else -> ContentSurface.YOUTUBE_SHORTS_RESULT
                    }
                    candidates += ContentSurfaceCandidate(
                        surface,
                        buildList {
                            if (idMatch) add("shorts_resource_id")
                            if (labelMatch) add("shorts_semantic_label")
                            if (ancestors.contains("shelf")) add("shelf_ancestor")
                            if (wideScrollableContainer) add("wide_scroll_container")
                            if (ancestors.contains("carousel")) add("carousel_ancestor")
                            if (signal.clickable) add("clickable")
                            if (signal.scrollable) add("scrollable")
                        },
                        signal.left, signal.top, signal.right, signal.bottom
                    )
                }
            }
        }
        return ContentSurfaceRecognitionReport(
            candidates.distinctBy { listOf(it.surface, it.left, it.top, it.right, it.bottom) }
        )
    }
}
