package com.hidefeatures.android.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.hidefeatures.android.recognition.*
import java.util.ArrayDeque
import java.util.Locale

class HideFeaturesAccessibilityService : AccessibilityService() {
    private var lastProcessedAt = 0L
    private var overlays: NavigationOverlayController? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlays = NavigationOverlayController(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString()
        if (pkg != IG && pkg != YT) {
            overlays?.clear()
            return
        }
        if (!pref(PREF_CONSENT)) {
            overlays?.clear()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastProcessedAt < 250) return
        lastProcessedAt = now

        val root = rootInActiveWindow
        if (root == null || root.packageName?.toString() != pkg) {
            root?.recycle()
            overlays?.clear()
            return
        }

        val signals = mutableListOf<NodeSignal>()
        val structuralNodes = mutableListOf<StructuralNode>()
        var visited = 0
        try {
            val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
            queue.add(root to 0)
            while (queue.isNotEmpty() && visited < MAX_NODES) {
                val pair = queue.removeFirst()
                val node = pair.first
                val depth = pair.second
                visited++
                try {
                    collect(node, pkg)?.let { signals.add(it) }
                    structuralNode(node, depth)?.let { structuralNodes.add(it) }
                    if (depth < MAX_DEPTH) {
                        for (i in 0 until node.childCount) {
                            node.getChild(i)?.let { queue.add(it to depth + 1) }
                        }
                    }
                } catch (_: Exception) {
                    // Nodes can become stale while the app changes screens.
                } finally {
                    try { node.recycle() } catch (_: Exception) {}
                }
            }
        } finally {
            val report = FeatureRecognitionEngine.recognize(signals, visited)
            log(pkg, event.eventType, report, structuralNodes)
            // Do not mask feed or Explore containers until their real hierarchy is known.
            val navigationCandidates = report.candidates.filter {
                it.feature == TargetFeature.INSTAGRAM_REELS_TAB ||
                    it.feature == TargetFeature.INSTAGRAM_EXPLORE_TAB ||
                    it.feature == TargetFeature.YOUTUBE_SHORTS_TAB
            }
            if (pref(PREF_SUPPRESSION)) overlays?.show(navigationCandidates) else overlays?.clear()
        }
    }

    private fun collect(node: AccessibilityNodeInfo, pkg: String): NodeSignal? {
        val id = node.viewIdResourceName.orEmpty().lowercase(Locale.ROOT)
        val text = node.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val description = node.contentDescription?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val parent = try { node.parent } catch (_: Exception) { null }
        val clickable = node.isClickable || parent?.isClickable == true
        val bounds = Rect()
        try {
            if (clickable && parent?.isClickable == true) parent.getBoundsInScreen(bounds)
            else node.getBoundsInScreen(bounds)
        } catch (_: Exception) {
            try { node.getBoundsInScreen(bounds) } catch (_: Exception) {}
        } finally {
            try { parent?.recycle() } catch (_: Exception) {}
        }

        val feature = when (pkg) {
            IG -> when {
                id.contains("reel") || text == "reels" || description == "reels" ->
                    TargetFeature.INSTAGRAM_REELS_TAB
                id.contains("explore") || text == "explore" || description == "explore" ->
                    TargetFeature.INSTAGRAM_EXPLORE_TAB
                else -> null
            }
            YT -> if (id.contains("short") || text == "shorts" || description == "shorts")
                TargetFeature.YOUTUBE_SHORTS_TAB else null
            else -> null
        } ?: return null

        val hasId = when (feature) {
            TargetFeature.INSTAGRAM_REELS_TAB -> id.contains("reel")
            TargetFeature.INSTAGRAM_EXPLORE_TAB -> id.contains("explore")
            TargetFeature.YOUTUBE_SHORTS_TAB -> id.contains("short")
        }
        val label = when (feature) {
            TargetFeature.INSTAGRAM_REELS_TAB -> "reels"
            TargetFeature.INSTAGRAM_EXPLORE_TAB -> "explore"
            TargetFeature.YOUTUBE_SHORTS_TAB -> "shorts"
        }
        return NodeSignal(
            feature = feature,
            hasFeatureResourceId = hasId,
            hasExactFeatureLabel = text == label || description == label,
            isClickable = clickable,
            isInBottomNavigationRegion = bounds.centerY() >= resources.displayMetrics.heightPixels * 0.78,
            left = bounds.left,
            top = bounds.top,
            right = bounds.right,
            bottom = bounds.bottom
        )
    }

    /**
     * Stores structural metadata and coarse label categories only. Raw visible text
     * such as captions, usernames and messages is never persisted.
     */
    private fun structuralNode(node: AccessibilityNodeInfo, depth: Int): StructuralNode? {
        val id = node.viewIdResourceName.orEmpty()
        val className = node.className?.toString().orEmpty()
        val text = node.text?.toString()?.lowercase(Locale.ROOT).orEmpty()
        val description = node.contentDescription?.toString()?.lowercase(Locale.ROOT).orEmpty()
        val combined = text + " " + description
        val labelKinds = LABEL_KEYWORDS.filter { combined.contains(it) }
        val idLower = id.lowercase(Locale.ROOT)
        val relevantId = STRUCTURE_KEYWORDS.any { idLower.contains(it) }
        val relevantClass = className.contains("RecyclerView", true) ||
            className.contains("ViewPager", true) ||
            className.contains("Compose", true)
        if (!relevantId && labelKinds.isEmpty() && !node.isScrollable && !relevantClass) return null

        val bounds = Rect()
        try { node.getBoundsInScreen(bounds) } catch (_: Exception) {}
        return StructuralNode(
            viewId = id.take(120),
            className = className.take(100),
            labelKinds = labelKinds,
            depth = depth,
            clickable = node.isClickable,
            scrollable = node.isScrollable,
            childCount = node.childCount,
            left = bounds.left,
            top = bounds.top,
            right = bounds.right,
            bottom = bounds.bottom
        )
    }

    private fun pref(key: String) =
        getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(key, false)

    private fun log(
        pkg: String,
        event: Int,
        report: RecognitionReport,
        structuralNodes: List<StructuralNode>
    ) {
        val version = try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(pkg, 0).versionName ?: "unknown"
        } catch (_: PackageManager.NameNotFoundException) { "unknown" }

        val summary = if (report.candidates.isEmpty()) "none" else
            report.candidates.joinToString(", ") {
                it.feature.diagnosticId + " (" +
                    String.format(Locale.US, "%.2f", it.confidence) + ")"
            }
        val structure = structuralNodes
            .sortedByDescending { it.priority }
            .take(MAX_STRUCTURAL_NODES)
            .joinToString("\n") { it.toDiagnosticLine() }
            .take(MAX_STRUCTURE_CHARS)

        getSharedPreferences(DIAG, MODE_PRIVATE).edit()
            .putString("package", pkg)
            .putString("version", version)
            .putInt("event_type", event)
            .putInt("node_count", report.visitedNodeCount)
            .putString("candidates", summary)
            .putString("structure_summary", structure)
            .putLong("updated_at", System.currentTimeMillis())
            .apply()

        Log.d(
            "HideFeaturesRecognition",
            "package=" + pkg + " version=" + version + " event=" + event +
                " nodes=" + report.visitedNodeCount + " candidates=" + summary +
                " structure_nodes=" + structuralNodes.size
        )
    }

    override fun onInterrupt() { overlays?.clear() }
    override fun onDestroy() { overlays?.clear(); super.onDestroy() }

    private data class StructuralNode(
        val viewId: String,
        val className: String,
        val labelKinds: List<String>,
        val depth: Int,
        val clickable: Boolean,
        val scrollable: Boolean,
        val childCount: Int,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int
    ) {
        val priority: Int
            get() = (if (viewId.isNotBlank()) 3 else 0) +
                (if (labelKinds.isNotEmpty()) 3 else 0) +
                (if (scrollable) 2 else 0) + (if (clickable) 1 else 0)

        fun toDiagnosticLine(): String {
            val id = viewId.ifBlank { "(no-id)" }
            val labels = labelKinds.joinToString(",").ifBlank { "-" }
            return "d=" + depth + " id=" + id + " class=" + className +
                " labels=" + labels + " click=" + clickable + " scroll=" + scrollable +
                " children=" + childCount + " bounds=" + left + "," + top + "," + right + "," + bottom
        }
    }

    companion object {
        private const val IG = "com.instagram.android"
        private const val YT = "com.google.android.youtube"
        private const val PREFS = "hide_features_privacy"
        private const val DIAG = "hide_features_diagnostics"
        private const val PREF_CONSENT = "accessibility_consent"
        private const val PREF_SUPPRESSION = "navigation_suppression_enabled"
        private const val MAX_NODES = 350
        private const val MAX_DEPTH = 18
        private const val MAX_STRUCTURAL_NODES = 45
        private const val MAX_STRUCTURE_CHARS = 7000
        private val LABEL_KEYWORDS = listOf(
            "reel", "reels", "explore", "search", "video", "media",
            "story", "stories", "feed", "message", "direct", "suggested"
        )
        private val STRUCTURE_KEYWORDS = listOf(
            "reel", "explore", "search", "video", "media", "story",
            "feed", "direct", "message", "suggest", "grid"
        )
    }
}
