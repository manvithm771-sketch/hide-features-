package com.hidefeatures.android.recognition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureRecognitionEngineTest {
    @Test
    fun exactClickableBottomNavigationLabelIsRecognized() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(NodeSignal(TargetFeature.INSTAGRAM_REELS_TAB, false, true, true, true)),
            12
        )
        assertEquals(1, report.candidates.size)
        assertEquals(TargetFeature.INSTAGRAM_REELS_TAB, report.candidates.single().feature)
        assertTrue(report.candidates.single().confidence >= 0.75)
    }

    @Test
    fun resourceIdAndClickableNodeIsRecognized() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(NodeSignal(TargetFeature.YOUTUBE_SHORTS_TAB, true, false, true, true)),
            8
        )
        assertEquals(1, report.candidates.size)
    }


    @Test
    fun resourceIdOutsideBottomNavigationIsIgnored() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(NodeSignal(TargetFeature.YOUTUBE_SHORTS_TAB, true, false, true, false)),
            8
        )
        assertTrue(report.candidates.isEmpty())
    }

    @Test
    fun selectedDestinationIsDistinguishedFromPersistentTab() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(NodeSignal(TargetFeature.YOUTUBE_SHORTS_TAB, false, true, true, true, isSelected = true)),
            8
        )
        val candidate = report.candidates.single()
        assertTrue(candidate.isSelected)
        assertTrue(candidate.evidence.contains("selected"))
    }

    @Test
    fun unselectedPersistentTabDoesNotTriggerDestinationGuard() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(NodeSignal(TargetFeature.INSTAGRAM_REELS_TAB, false, true, true, true)),
            8
        )
        assertFalse(report.candidates.single().isSelected)
    }

    @Test
    fun exactExploreLabelWithoutNavigationContextIsIgnored() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(NodeSignal(TargetFeature.INSTAGRAM_EXPLORE_TAB, false, true, true, false)),
            10
        )
        assertTrue(report.candidates.isEmpty())
    }

    @Test
    fun weakSingleSignalFailsOpen() {
        val report = FeatureRecognitionEngine.recognize(
            listOf(NodeSignal(TargetFeature.INSTAGRAM_REELS_TAB, false, true, false, false)),
            3
        )
        assertTrue(report.candidates.isEmpty())
    }
}
