package com.hidefeatures.android.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.hidefeatures.android.recognition.FeatureRecognitionEngine
import com.hidefeatures.android.recognition.NodeSignal
import com.hidefeatures.android.recognition.RecognitionReport
import com.hidefeatures.android.recognition.TargetFeature
import java.util.ArrayDeque
import java.util.Locale

class HideFeaturesAccessibilityService : AccessibilityService() {
    private var lastProcessedAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !hasConsent()) return

        val packageName = event.packageName?.toString() ?: return
        if (packageName != INSTAGRAM_PACKAGE && packageName != YOUTUBE_PACKAGE) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastProcessedAt < EVENT_DEBOUNCE_MS) return
        lastProcessedAt = now

        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != packageName) {
            root.recycle()
            return
        }
        val signals = mutableListOf<NodeSignal>()
        var visited = 0

        try {
            val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
            queue.add(root to 0)

            while (queue.isNotEmpty() && visited < MAX_NODES) {
                val (node, depth) = queue.removeFirst()
                visited++

                try {
                    collectSignal(node, packageName)?.let(signals::add)
                    if (depth < MAX_DEPTH) {
                        for (index in 0 until node.childCount) {
                            val child = node.getChild(index) ?: continue
                            queue.add(child to depth + 1)
                        }
                    }
                } catch (_: Exception) {
                    // Accessibility nodes can become stale during screen transitions.
                } finally {
                    try {
                        node.recycle()
                    } catch (_: Exception) {
                        // Best-effort cleanup across Android versions.
                    }
                }
            }
        } finally {
            val report = FeatureRecognitionEngine.recognize(signals, visited)
            logReport(packageName, event.eventType, report)
        }
    }

    private fun collectSignal(
        node: AccessibilityNodeInfo,
        packageName: String
    ): NodeSignal? {
        // Values are inspected transiently and never included in diagnostics.
        val viewId = node.viewIdResourceName.orEmpty().lowercase(Locale.ROOT)
        val text = node.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val description = node.contentDescription?.toString()
            ?.trim()?.lowercase(Locale.ROOT).orEmpty()

        val parent = try {
            node.parent
        } catch (_: Exception) {
            null
        }

        val clickable = node.isClickable || (parent?.isClickable == true)
        val bounds = Rect()
        try {
            if (clickable && parent?.isClickable == true) {
                parent.getBoundsInScreen(bounds)
            } else {
                node.getBoundsInScreen(bounds)
            }
        } catch (_: Exception) {
            node.getBoundsInScreen(bounds)
        } finally {
            try {
                parent?.recycle()
            } catch (_: Exception) {
                // Best-effort cleanup.
            }
        }

        val screenHeight = resources.displayMetrics.heightPixels
        val bottomRegion = bounds.centerY() >= (screenHeight * BOTTOM_REGION_START)
        val feature = identifyFeature(packageName, viewId, text, description) ?: return null

        val hasResourceId = when (feature) {
            TargetFeature.INSTAGRAM_REELS_TAB -> viewId.contains("reel")
            TargetFeature.INSTAGRAM_EXPLORE_TAB -> viewId.contains("explore")
            TargetFeature.YOUTUBE_SHORTS_TAB -> viewId.contains("short")
        }
        val label = featureLabel(feature)
        val exactLabel = text == label || description == label

        return NodeSignal(
            feature = feature,
            hasFeatureResourceId = hasResourceId,
            hasExactFeatureLabel = exactLabel,
            isClickable = clickable,
            isInBottomNavigationRegion = bottomRegion
        )
    }

    private fun identifyFeature(
        packageName: String,
        viewId: String,
        text: String,
        description: String
    ): TargetFeature? {
        val labels = listOf(text, description)
        return when (packageName) {
            INSTAGRAM_PACKAGE -> when {
                viewId.contains("reel") || labels.any { it == "reels" } ->
                    TargetFeature.INSTAGRAM_REELS_TAB
                viewId.contains("explore") || labels.any { it == "explore" } ->
                    TargetFeature.INSTAGRAM_EXPLORE_TAB
                else -> null
            }
            YOUTUBE_PACKAGE -> when {
                viewId.contains("short") || labels.any { it == "shorts" } ->
                    TargetFeature.YOUTUBE_SHORTS_TAB
                else -> null
            }
            else -> null
        }
    }

    private fun featureLabel(feature: TargetFeature): String = when (feature) {
        TargetFeature.INSTAGRAM_REELS_TAB -> "reels"
        TargetFeature.INSTAGRAM_EXPLORE_TAB -> "explore"
        TargetFeature.YOUTUBE_SHORTS_TAB -> "shorts"
    }

    private fun hasConsent(): Boolean =
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .getBoolean(PREF_ACCESSIBILITY_CONSENT, false)

    private fun logReport(
        packageName: String,
        eventType: Int,
        report: RecognitionReport
    ) {
        val version = try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName ?: "unknown"
        } catch (_: PackageManager.NameNotFoundException) {
            "unknown"
        }

        val candidateSummary = if (report.candidates.isEmpty()) {
            "none"
        } else {
            report.candidates.joinToString(", ") { candidate ->
                candidate.feature.diagnosticId + " (" +
                    String.format(Locale.US, "%.2f", candidate.confidence) + ")"
            }
        }

        // Persist only sanitized recognition metadata for the on-device diagnostics panel.
        getSharedPreferences(DIAGNOSTICS_PREFS_NAME, MODE_PRIVATE).edit()
            .putString("package", packageName)
            .putString("version", version)
            .putInt("event_type", eventType)
            .putInt("node_count", report.visitedNodeCount)
            .putString("candidates", candidateSummary)
            .putLong("updated_at", System.currentTimeMillis())
            .apply()

        if (report.candidates.isEmpty()) {
            Log.d(
                LOG_TAG,
                "package=" + packageName + " version=" + version +
                    " event=" + eventType + " nodes=" + report.visitedNodeCount +
                    " candidates=none"
            )
        } else {
            report.candidates.forEach { candidate ->
                val confidence = String.format(Locale.US, "%.2f", candidate.confidence)
                Log.d(
                    LOG_TAG,
                    "package=" + packageName + " version=" + version +
                        " event=" + eventType + " nodes=" + report.visitedNodeCount +
                        " candidate=" + candidate.feature.diagnosticId +
                        " confidence=" + confidence +
                        " evidence=" + candidate.evidence.joinToString("+")
                )
            }
        }
    }

    override fun onInterrupt() = Unit

    companion object {
        private const val LOG_TAG = "HideFeaturesRecognition"
        private const val PREFS_NAME = "hide_features_privacy"
        private const val DIAGNOSTICS_PREFS_NAME = "hide_features_diagnostics"
        private const val PREF_ACCESSIBILITY_CONSENT = "accessibility_consent"
        private const val INSTAGRAM_PACKAGE = "com.instagram.android"
        private const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        private const val EVENT_DEBOUNCE_MS = 250L
        private const val MAX_NODES = 350
        private const val MAX_DEPTH = 18
        private const val BOTTOM_REGION_START = 0.78
    }
}
