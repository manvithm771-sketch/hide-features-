package com.hidefeatures.android.recognition

enum class ContentSurface(val diagnosticId: String) {
    INSTAGRAM_REEL_CARD("ig_reel_card"),
    INSTAGRAM_REELS_PLAYER("ig_reels_player"),
    YOUTUBE_SHORTS_SHELF("yt_shorts_shelf"),
    YOUTUBE_SHORTS_RESULT("yt_shorts_result"),
    YOUTUBE_SHORTS_PLAYER("yt_shorts_player")
}

/** Only semantic keyword categories are retained; raw labels are never persisted. */
data class ContentNodeSignal(
    val packageName: String,
    val resourceId: String,
    val className: String,
    val ancestorPath: String,
    val semanticKinds: Set<String>,
    val clickable: Boolean,
    val scrollable: Boolean,
    val bottomNavigationRegion: Boolean,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val visible: Boolean = true,
    val exactShortFormLabel: Boolean = false
)

data class ContentSurfaceCandidate(
    val surface: ContentSurface,
    val evidence: List<String>,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

data class ContentSurfaceRecognitionReport(val candidates: List<ContentSurfaceCandidate>)
