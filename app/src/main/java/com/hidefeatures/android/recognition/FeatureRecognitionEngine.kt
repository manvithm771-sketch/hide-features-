package com.hidefeatures.android.recognition

object FeatureRecognitionEngine {
    private const val MINIMUM_CONFIDENCE = 0.75

    fun recognize(signals: List<NodeSignal>, visitedNodeCount: Int): RecognitionReport {
        val best = mutableMapOf<TargetFeature, RecognitionCandidate>()
        signals.forEach { signal ->
            // These candidates represent navigation controls only. Resource IDs and
            // labels containing "reel"/"shorts" also occur in feed cards and results.
            if (!signal.isInBottomNavigationRegion) return@forEach
            val evidence = buildList {
                if (signal.hasFeatureResourceId) add("resource_id")
                if (signal.hasExactFeatureLabel) add("exact_label")
                if (signal.isClickable) add("clickable")
                if (signal.isInBottomNavigationRegion) add("bottom_navigation_region")
                if (signal.isSelected) add("selected")
            }
            val score =
                (if (signal.hasFeatureResourceId) 0.70 else 0.0) +
                (if (signal.hasExactFeatureLabel) 0.55 else 0.0) +
                (if (signal.isClickable) 0.10 else 0.0) +
                (if (signal.isInBottomNavigationRegion) 0.20 else 0.0) +
                (if (signal.isSelected) 0.30 else 0.0)
            if (score < MINIMUM_CONFIDENCE) return@forEach
            val candidate = RecognitionCandidate(
                feature = signal.feature,
                confidence = score.coerceAtMost(1.0),
                evidence = evidence,
                isSelected = signal.isSelected,
                left = signal.left,
                top = signal.top,
                right = signal.right,
                bottom = signal.bottom
            )
            val previous = best[signal.feature]
            if (previous == null ||
                candidate.confidence > previous.confidence ||
                (candidate.isSelected && !previous.isSelected)
            ) best[signal.feature] = candidate
        }
        return RecognitionReport(visitedNodeCount, best.values.sortedBy { it.feature.diagnosticId })
    }
}
