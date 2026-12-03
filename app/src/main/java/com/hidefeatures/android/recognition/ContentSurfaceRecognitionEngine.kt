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
            if (signal.bottomNavigationRegion) return@forEach
            if (signal.right <= signal.left || signal.bottom <= signal.top) return@forEach
            if (!signal.clickable && !signal.scrollable) return@forEach

            val id = signal.resourceId.lowercase(Locale.ROOT)
            val ancestors = signal.ancestorPath.lowercase(Locale.ROOT)
            val className = signal.className.lowercase(Locale.ROOT)

            when (signal.packageName) {
                INSTAGRAM -> {
                    val idMatch = id.contains("reel")
                    val labelMatch = signal.semanticKinds.any { it == "reel" || it == "reels" }
                    val reelContext = ancestors.contains("reel") || ancestors.contains("player") ||
                        ancestors.contains("viewer") || className.contains("reel") ||
                        className.contains("player") || className.contains("viewer")
                    // A caption or ordinary post may mention the word “reels”.
                    // Semantic labels alone are insufficient without a Reel-specific container.
                    if (!idMatch && !(labelMatch && reelContext)) return@forEach
                    val player = id.contains("player") || id.contains("viewer") ||
                        ancestors.contains("player") || ancestors.contains("viewer") ||
                        className.contains("player")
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
                    val shortsContext = ancestors.contains("shorts") || ancestors.contains("shelf") ||
                        ancestors.contains("recycler") || ancestors.contains("carousel") ||
                        ancestors.contains("player") || ancestors.contains("watch") ||
                        className.contains("shorts") || className.contains("player")
                    // Do not suppress a normal video merely because its title says “shorts”.
                    if (!idMatch && !(labelMatch && shortsContext)) return@forEach
                    val player = id.contains("player") || id.contains("watch") ||
                        ancestors.contains("player") || ancestors.contains("watch") ||
                        className.contains("player")
                    val shelf = id.contains("shelf") || ancestors.contains("shelf") ||
                        ancestors.contains("recycler") || ancestors.contains("carousel") ||
                        signal.scrollable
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
                            if (ancestors.contains("recycler")) add("recycler_ancestor")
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
