package com.hidefeatures.android.recognition

enum class TargetFeature(val diagnosticId: String) {
    INSTAGRAM_REELS_TAB("ig_reels_tab"),
    INSTAGRAM_EXPLORE_TAB("ig_explore_tab"),
    YOUTUBE_SHORTS_TAB("yt_shorts_tab")
}

data class NodeSignal(
    val feature: TargetFeature,
    val hasFeatureResourceId: Boolean,
    val hasExactFeatureLabel: Boolean,
    val isClickable: Boolean,
    val isInBottomNavigationRegion: Boolean,
    val isSelected: Boolean = false,
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0
)

data class RecognitionCandidate(
    val feature: TargetFeature,
    val confidence: Double,
    val evidence: List<String>,
    val isSelected: Boolean = false,
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0
)

data class RecognitionReport(
    val visitedNodeCount: Int,
    val candidates: List<RecognitionCandidate>
)
