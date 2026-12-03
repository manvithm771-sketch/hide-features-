package com.hidefeatures.android.recognition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureRecognitionEngineTest {
    @Test
    fun exactClickableBottomNavigationLabelIsRecognized() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(
                NodeSignal(
                    TargetFeature.INSTAGRAM_REELS_TAB,
                    hasFeatureResourceId = false,
                    hasExactFeatureLabel = true,
                    isClickable = true,
                    isInBottomNavigationRegion = true
                )
            ),
            visitedNodeCount = 12
        )
        assertEquals(1, report.candidates.size)
        assertEquals(TargetFeature.INSTAGRAM_REELS_TAB, report.candidates.single().feature)
        assertTrue(report.candidates.single().confidence >= 0.75)
    }

    @Test
    fun resourceIdAndClickableNodeIsRecognized() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(
                NodeSignal(
                    TargetFeature.YOUTUBE_SHORTS_TAB,
                    hasFeatureResourceId = true,
                    hasExactFeatureLabel = false,
                    isClickable = true,
                    isInBottomNavigationRegion = false
                )
            ),
            visitedNodeCount = 8
        )
        assertEquals(1, report.candidates.size)
    }

    @Test
    fun exactExploreLabelWithoutNavigationContextIsIgnored() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(
                NodeSignal(
                    TargetFeature.INSTAGRAM_EXPLORE_TAB,
                    hasFeatureResourceId = false,
                    hasExactFeatureLabel = true,
                    isClickable = true,
                    isInBottomNavigationRegion = false
                )
            ),
            visitedNodeCount = 10
        )
        assertTrue(report.candidates.isEmpty())
    }

    @Test
    fun weakSingleSignalFailsOpen() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(
                NodeSignal(
                    TargetFeature.INSTAGRAM_REELS_TAB,
                    hasFeatureResourceId = false,
                    hasExactFeatureLabel = true,
                    isClickable = false,
                    isInBottomNavigationRegion = false
                )
            ),
            visitedNodeCount = 3
        )
        assertTrue(report.candidates.isEmpty())
    }
}
