package com.hidefeatures.android.recognition

object FeatureRecognitionEngine {
    private const val MINIMUM_CONFIDENCE = 0.75

    fun recognize(
        signals: List<NodeSignal>,
        visitedNodeCount: Int
    ): RecognitionReport {
        val bestByFeature = mutableMapOf<TargetFeature, RecognitionCandidate>()

        signals.forEach { signal ->
            val evidence = buildList {
                if (signal.hasFeatureResourceId) add("resource_id")
                if (signal.hasExactFeatureLabel) add("exact_label")
                if (signal.isClickable) add("clickable")
                if (signal.isInBottomNavigationRegion) add("bottom_navigation_region")
            }

            val score =
                (if (signal.hasFeatureResourceId) 0.70 else 0.0) +
                (if (signal.hasExactFeatureLabel) 0.55 else 0.0) +
                (if (signal.isClickable) 0.10 else 0.0) +
                (if (signal.isInBottomNavigationRegion) 0.20 else 0.0)

            if (score < MINIMUM_CONFIDENCE) return@forEach

            val candidate = RecognitionCandidate(
                feature = signal.feature,
                confidence = score.coerceAtMost(1.0),
                evidence = evidence
            )
            val previous = bestByFeature[signal.feature]
            if (previous == null || candidate.confidence > previous.confidence) {
                bestByFeature[signal.feature] = candidate
            }
        }

        return RecognitionReport(
            visitedNodeCount = visitedNodeCount,
            candidates = bestByFeature.values.sortedBy { it.feature.diagnosticId }
        )
    }
}
