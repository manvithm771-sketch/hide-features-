package com.hidefeatures.android.recognition
object FeatureRecognitionEngine {
 private const val MINIMUM_CONFIDENCE=0.75
 fun recognize(signals:List<NodeSignal>,visitedNodeCount:Int):RecognitionReport {
  val best=mutableMapOf<TargetFeature,RecognitionCandidate>()
  signals.forEach { s ->
   val evidence=buildList { if(s.hasFeatureResourceId)add("resource_id");if(s.hasExactFeatureLabel)add("exact_label");if(s.isClickable)add("clickable");if(s.isInBottomNavigationRegion)add("bottom_navigation_region") }
   val score=(if(s.hasFeatureResourceId)0.70 else 0.0)+(if(s.hasExactFeatureLabel)0.55 else 0.0)+(if(s.isClickable)0.10 else 0.0)+(if(s.isInBottomNavigationRegion)0.20 else 0.0)
   if(score<MINIMUM_CONFIDENCE)return@forEach
   val c=RecognitionCandidate(s.feature,score.coerceAtMost(1.0),evidence,s.left,s.top,s.right,s.bottom)
   if(best[s.feature]==null||c.confidence>best.getValue(s.feature).confidence)best[s.feature]=c
  }
  return RecognitionReport(visitedNodeCount,best.values.sortedBy{it.feature.diagnosticId})
 }
}
