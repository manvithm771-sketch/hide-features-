package com.hidefeatures.android.recognition

import java.util.Locale

/**
 * Conservative semantic reconnaissance for short-form content surfaces.
 *
 * This intentionally does not decide to block content. App-version-specific
 * signatures must be validated against positive and negative device samples
 * before a candidate can be promoted to an active suppression rule.
 */
object ContentSurfaceRecognitionEngine {
    private const val INSTAGRAM = "com.instagram.android"
    private const val YOUTUBE = "com.google.android.youtube"

    fun recognize(signals: List<ContentNodeSignal>): ContentSurfaceRecognitionReport {
        val candidates = mutableListOf<ContentSurfaceCandidate>()
        signals.forEach { signal ->
            if (signal.bottomNavigationRegion) return@forEach
            if (signal.right <= signal.left || signal.bottom <= signal.top) return@forEach
            val id = signal.resourceId.lowercase(Locale.ROOT)
            val description = signal.contentDescription.trim().lowercase(Locale.ROOT)
            val className = signal.className.lowercase(Locale.ROOT)
            val clickableEvidence = signal.clickable || signal.scrollable

            when (signal.packageName) {
                INSTAGRAM -> {
                    val idMatch = id.contains("reel")
                    val labelMatch = description == "reel" ||
                        description == "reels" ||
                        description.startsWith("reel video") ||
                        description.startsWith("watch reel")
                    if ((idMatch || labelMatch) && clickableEvidence) {
                        val player = className.contains("player") ||
                            id.contains("player") || id.contains("viewer")
                        candidates += ContentSurfaceCandidate(
                            surface = if (player) ContentSurface.INSTAGRAM_REELS_PLAYER
                                else ContentSurface.INSTAGRAM_REEL_CARD,
                            evidence = buildList {
                                if (idMatch) add("reel_resource_id")
                                if (labelMatch) add("explicit_reel_description")
                                if (signal.clickable) add("clickable")
                                if (signal.scrollable) add("scrollable")
                            },
                            left = signal.left,
                            top = signal.top,
                            right = signal.right,
                            bottom = signal.bottom
                        )
                    }
                }
                YOUTUBE -> {
                    val idMatch = id.contains("shorts") || id.contains("shorts_shelf")
                    val labelMatch = description == "shorts" ||
                        description.startsWith("shorts shelf") ||
                        description.startsWith("short video")
                    if ((idMatch || labelMatch) && clickableEvidence) {
                        val player = className.contains("player") ||
                            id.contains("player") || id.contains("watch")
                        val shelf = id.contains("shelf") ||
                            description.startsWith("shorts shelf") ||
                            signal.scrollable
                        val surface = when {
                            player -> ContentSurface.YOUTUBE_SHORTS_PLAYER
                            shelf -> ContentSurface.YOUTUBE_SHORTS_SHELF
                            else -> ContentSurface.YOUTUBE_SHORTS_RESULT
                        }
                        candidates += ContentSurfaceCandidate(
                            surface = surface,
                            evidence = buildList {
                                if (idMatch) add("shorts_resource_id")
                                if (labelMatch) add("explicit_shorts_description")
                                if (signal.clickable) add("clickable")
                                if (signal.scrollable) add("scrollable")
                            },
                            left = signal.left,
                            top = signal.top,
                            right = signal.right,
                            bottom = signal.bottom
                        )
                    }
                }
            }
        }
        return ContentSurfaceRecognitionReport(
            candidates.distinctBy { listOf(it.surface, it.left, it.top, it.right, it.bottom) }
        )
    }
}
