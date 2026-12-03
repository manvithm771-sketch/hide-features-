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
    private var destinationGuardActive = false
    private var playerGuardActive = false
    private var overlays: NavigationOverlayController? = null
    private var contentOverlays: ContentSurfaceOverlayController? = null
    private var instagramStoriesOverlay: InstagramStoriesOverlayController? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlays = NavigationOverlayController(this)
        contentOverlays = ContentSurfaceOverlayController(this)
        instagramStoriesOverlay = InstagramStoriesOverlayController(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString()
        if (pkg != IG && pkg != YT) {
            destinationGuardActive = false
            playerGuardActive = false
            overlays?.clear()
            contentOverlays?.clear()
            instagramStoriesOverlay?.clear()
            return
        }
        if (!pref(PREF_CONSENT)) {
            destinationGuardActive = false
            overlays?.clear()
            contentOverlays?.clear()
            instagramStoriesOverlay?.clear()
            return
        }
        val now = SystemClock.elapsedRealtime()
        val minimumInterval = when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> 0L
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> SCROLL_SCAN_INTERVAL_MS
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> CONTENT_SCAN_INTERVAL_MS
            else -> DEFAULT_SCAN_INTERVAL_MS
        }
        if (now - lastProcessedAt < minimumInterval) return
        lastProcessedAt = now

        // Scan every accessibility window belonging to the target app, not only
        // rootInActiveWindow. Instagram/YouTube can expose dialogs, overlays and
        // embedded player surfaces in separate windows.
        val roots = mutableListOf<AccessibilityNodeInfo>()
        try {
            windows.forEach { window ->
                try {
                    val windowRoot = window.root
                    if (windowRoot != null && windowRoot.packageName?.toString() == pkg) {
                        roots += windowRoot
                    } else {
                        try { windowRoot?.recycle() } catch (_: Exception) {}
                    }
                } catch (_: Exception) {
                    // A window may disappear while the event is being processed.
                } finally {
                    try { window.recycle() } catch (_: Exception) {}
                }
            }
        } catch (_: Exception) {
            // Fall back to the active root on devices that reject window enumeration.
        }
        if (roots.isEmpty()) {
            try {
                rootInActiveWindow?.let { activeRoot ->
                    if (activeRoot.packageName?.toString() == pkg) roots += activeRoot
                    else activeRoot.recycle()
                }
            } catch (_: Exception) {}
        }
        if (roots.isEmpty()) {
            instagramStoriesOverlay?.clear()
            destinationGuardActive = false
            playerGuardActive = false
            overlays?.clear()
            contentOverlays?.clear()
            return
        }

        if (pkg == IG) instagramStoriesOverlay?.update(roots) else instagramStoriesOverlay?.clear()

        val signals = mutableListOf<NodeSignal>()
        val contentSignals = mutableListOf<ContentNodeSignal>()
        val structuralNodes = mutableListOf<StructuralNode>()
        var visited = 0
        try {
            roots.forEach { windowRoot ->
                if (visited >= MAX_NODES) {
                    try { windowRoot.recycle() } catch (_: Exception) {}
                    return@forEach
                }
                val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
                queue.add(windowRoot to 0)
                while (queue.isNotEmpty() && visited < MAX_NODES) {
                    val (node, depth) = queue.removeFirst()
                    visited++
                    try {
                        collect(node, pkg)?.let(signals::add)
                        collectContentSignal(node, pkg)?.let(contentSignals::add)
                        structuralNode(node, depth)?.let(structuralNodes::add)
                        if (depth < MAX_DEPTH) {
                            for (i in 0 until node.childCount) {
                                node.getChild(i)?.let { queue.add(it to depth + 1) }
                            }
                        }
                    } catch (_: Exception) {
                        // Accessibility nodes may become stale during screen transitions.
                    } finally {
                        try { node.recycle() } catch (_: Exception) {}
                    }
                }
                // Recycle nodes not visited after reaching the global scan cap.
                while (queue.isNotEmpty()) {
                    try { queue.removeFirst().first.recycle() } catch (_: Exception) {}
                }
            }
        } finally {
            val report = FeatureRecognitionEngine.recognize(signals, visited)
            val contentReport = ContentSurfaceRecognitionEngine.recognize(contentSignals)
            log(pkg, event.eventType, report, contentReport, structuralNodes)
            // Suppress both Instagram Reels and Search/Explore bottom destinations.
            // The Stories tray is handled independently; YouTube Shorts behavior is unchanged.
            val targetTabs = report.candidates.filter {
                it.feature == TargetFeature.INSTAGRAM_REELS_TAB ||
                    it.feature == TargetFeature.INSTAGRAM_EXPLORE_TAB ||
                    it.feature == TargetFeature.YOUTUBE_SHORTS_TAB
            }
            val selectedDestination = targetTabs.firstOrNull { it.isSelected }
            if (pref(PREF_SUPPRESSION) && selectedDestination != null) {
                if (!destinationGuardActive) {
                    val returned = performGlobalAction(GLOBAL_ACTION_BACK)
                    Log.d(TAG, "destination_guard feature=${selectedDestination.feature.diagnosticId} back=$returned")
                    destinationGuardActive = returned
                }
            } else {
                destinationGuardActive = false
            }
            if (pref(PREF_SUPPRESSION)) overlays?.show(targetTabs) else overlays?.clear()
            if (pref(PREF_CONTENT_SUPPRESSION)) {
                // A full-screen short-form player is exited instead of merely covered.
                // Feed cards and shelves continue to use measured, touch-consuming covers.
                val playerDetected = contentReport.candidates.any {
                    it.surface == ContentSurface.INSTAGRAM_REELS_PLAYER ||
                        it.surface == ContentSurface.YOUTUBE_SHORTS_PLAYER
                }
                var playerExited = false
                if (playerDetected && !playerGuardActive) {
                    playerExited = performGlobalAction(GLOBAL_ACTION_BACK)
                    Log.d(TAG, "short_form_player_guard back=$playerExited")
                }
                playerGuardActive = playerDetected && (playerExited || playerGuardActive)
                // Keep the player cover even when BACK was dispatched: the
                // global action reports dispatch, not that navigation has completed.
                // Removing the cover here can leave a still-visible player usable.
                contentOverlays?.show(contentReport.candidates)
                if (!playerDetected) playerGuardActive = false
            } else {
                playerGuardActive = false
                contentOverlays?.clear()
            }
        }
    }

    private fun collect(node: AccessibilityNodeInfo, pkg: String): NodeSignal? {
        val id = node.viewIdResourceName.orEmpty().lowercase(Locale.ROOT)
        val text = node.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val description = node.contentDescription?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val parent = try { node.parent } catch (_: Exception) { null }
        val clickable = node.isClickable || parent?.isClickable == true
        val selected = node.isSelected || node.isChecked ||
            parent?.isSelected == true || parent?.isChecked == true
        val bounds = Rect()
        try {
            if (clickable && parent?.isClickable == true) parent.getBoundsInScreen(bounds)
            else node.getBoundsInScreen(bounds)
        } catch (_: Exception) {
            try { node.getBoundsInScreen(bounds) } catch (_: Exception) {}
        } finally {
            try { parent?.recycle() } catch (_: Exception) {}
        }

        // Navigation controls are identified only inside the bottom navigation
        // band. Reel/Shorts IDs also occur on feed cards and search results; treating
        // those as tabs can suppress ordinary content.
        val inBottomNavigationRegion = bounds.centerY() >=
            resources.displayMetrics.heightPixels * BOTTOM_NAVIGATION_THRESHOLD
        val feature = when (pkg) {
            IG -> when {
                inBottomNavigationRegion && (
                    id.contains("reel") || id.endsWith(":clips_tab") ||
                        text == "reels" || description == "reels"
                ) -> TargetFeature.INSTAGRAM_REELS_TAB
                inBottomNavigationRegion && (
                    id.contains("explore") || text == "explore" || description == "explore"
                ) -> TargetFeature.INSTAGRAM_EXPLORE_TAB
                else -> null
            }
            YT -> if (inBottomNavigationRegion && (
                id.contains("short") || id.contains("reel") ||
                    text == "shorts" || description == "shorts"
            )) TargetFeature.YOUTUBE_SHORTS_TAB else null
            else -> null
        } ?: return null

        val hasId = when (feature) {
            TargetFeature.INSTAGRAM_REELS_TAB -> id.contains("reel") || id.endsWith(":clips_tab")
            TargetFeature.INSTAGRAM_EXPLORE_TAB -> id.contains("explore")
            TargetFeature.YOUTUBE_SHORTS_TAB -> id.contains("short") || id.contains("reel")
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
            isInBottomNavigationRegion = inBottomNavigationRegion,
            isSelected = selected,
            left = bounds.left, top = bounds.top, right = bounds.right, bottom = bounds.bottom
        )
    }

    /**
     * Extracts only the semantic tokens reel/reels/shorts from labels in memory.
     * Raw text is never stored in a model or diagnostic report.
     */
    private fun collectContentSignal(node: AccessibilityNodeInfo, pkg: String): ContentNodeSignal? {
        if (pkg != IG && pkg != YT) return null
        val id = node.viewIdResourceName.orEmpty()
        val idLower = id.lowercase(Locale.ROOT)
        val className = node.className?.toString().orEmpty()
        val rawText = node.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val rawDescription = node.contentDescription?.toString()?.trim()
            ?.lowercase(Locale.ROOT).orEmpty()
        val rawLabel = "$rawText $rawDescription"
        val tokens = Regex("[a-z0-9]+").findAll(rawLabel).map { it.value }.toSet()
        val semanticKinds = tokens.intersect(CONTENT_TERMS)
        val exactShortFormLabel = if (pkg == IG) {
            rawText == "reel" || rawText == "reels" ||
                rawDescription == "reel" || rawDescription == "reels" ||
                rawDescription.startsWith("reels,") || rawDescription.startsWith("reel,")
        } else {
            rawText == "short" || rawText == "shorts" ||
                rawDescription == "short" || rawDescription == "shorts" ||
                rawDescription.startsWith("shorts,") || rawDescription.startsWith("shorts ") ||
                // YouTube exposes Shorts feed cards as opaque buttons whose
                // content description may combine the Shorts label with play metadata.
                (tokens.contains("short") && tokens.contains("play"))
        }
        // Avoid walking parent chains for the many unrelated clickable nodes in
        // the host app. Only nodes carrying an explicit Reel/Shorts identity
        // are eligible to seed a content-surface match.
        val hasShortFormId = idLower.contains("reel") || idLower.contains("short") ||
            (pkg == IG && (
                idLower.endsWith("/clips_viewer_view_pager") ||
                idLower.endsWith("/clips_viewer_container") ||
                idLower.endsWith("/clips_viewer_video_layout")
            ))
        if (!hasShortFormId && semanticKinds.isEmpty()) return null
        val parent = try { node.parent } catch (_: Exception) { null }
        val clickable = node.isClickable || parent?.isClickable == true
        val scrollable = node.isScrollable || parent?.isScrollable == true
        val bounds = resolveShortFormContainerBounds(node, pkg)
        // Some versions expose the native player root but report an empty or
        // near-zero rectangle. These exact player IDs are unambiguous, so use the
        // app viewport as the blocking rectangle instead of silently leaving the
        // full-screen player interactive.
        val nativeFullScreenPlayer = (pkg == IG && (
            idLower.endsWith("/clips_viewer_view_pager") ||
                idLower.endsWith("/clips_viewer_container") ||
                idLower.endsWith("/clips_viewer_video_layout")
        )) || (pkg == YT && (
            idLower.endsWith("/reel_recycler") ||
                idLower.endsWith("/reel_player_page_container") ||
                idLower.endsWith("/reel_watch_fragment_root")
        ))
        if (nativeFullScreenPlayer &&
            (bounds.width() < MIN_PLAYER_EDGE_PX || bounds.height() < MIN_PLAYER_EDGE_PX)
        ) {
            bounds.set(0, 0, resources.displayMetrics.widthPixels,
                resources.displayMetrics.heightPixels)
        }
        try { parent?.recycle() } catch (_: Exception) {}
        val metrics = resources.displayMetrics
        val navigationWidth = bounds.width() <= metrics.widthPixels * 0.40 ||
            bounds.width() >= metrics.widthPixels * 0.80
        val bottomNavigation = bounds.centerY() >= metrics.heightPixels * 0.78 &&
            bounds.height() <= metrics.heightPixels * 0.14 && navigationWidth
        val path = ancestorPath(node)
        if (id.isBlank() && semanticKinds.isEmpty() && !clickable && !scrollable) return null
        return ContentNodeSignal(
            packageName = pkg,
            resourceId = id,
            className = className,
            ancestorPath = path,
            semanticKinds = semanticKinds,
            clickable = clickable,
            scrollable = scrollable,
            bottomNavigationRegion = bottomNavigation,
            left = bounds.left, top = bounds.top, right = bounds.right, bottom = bounds.bottom,
            visible = node.isVisibleToUser,
            exactShortFormLabel = exactShortFormLabel
        )
    }

    /**
     * Walks up the accessibility hierarchy to find the actual short-form container.
     * The leaf label's bounds are often only the size of a text/icon child; covering
     * that rectangle would leave most of the Reel/Shorts card interactive.
     */
    private fun resolveShortFormContainerBounds(
        node: AccessibilityNodeInfo,
        pkg: String
    ): Rect {
        val identityTokens = if (pkg == IG) listOf("reel") else listOf("short", "reel")
        val screen = Rect(0, 0, resources.displayMetrics.widthPixels,
            resources.displayMetrics.heightPixels)
        val best = Rect()
        var bestArea = 0L
        var fallbackAncestor = Rect()
        var fallbackArea = 0L
        var current = try { node.parent } catch (_: Exception) { null }
        var depth = 0
        while (current != null && depth < 9) {
            val id = current.viewIdResourceName.orEmpty().lowercase(Locale.ROOT)
            val cls = current.className?.toString().orEmpty().lowercase(Locale.ROOT)
            val rect = Rect()
            try { current.getBoundsInScreen(rect) } catch (_: Exception) {}
            if (rect.intersect(screen)) {
                val area = rect.width().toLong() * rect.height().toLong()
                val screenArea = screen.width().toLong() * screen.height().toLong()
                val isPlayer = id.contains("player") || id.contains("viewer") ||
                    cls.contains("player") || cls.contains("viewer")
                val hasExplicitShortFormIdentity = identityTokens.any { token -> id.contains(token) } ||
                    (pkg == YT && (id.contains("shelf") || id.contains("carousel")) &&
                        (cls.contains("recycler") || current.isScrollable)) ||
                    (pkg == IG && cls.contains("reel"))
                // Prefer the largest explicitly named short-form container.
                if (hasExplicitShortFormIdentity && area > bestArea &&
                    (area < screenArea * 0.92 || isPlayer)) {
                    best.set(rect)
                    bestArea = area
                }
                // If app versions expose opaque IDs, retain the nearest meaningful
                // clickable/scrollable ancestor as a fallback. This is reached only
                // from a node already carrying a Reel/Shorts semantic or resource signal.
                val meaningfulContainer = (current.isClickable || current.isScrollable) &&
                    area >= MIN_CONTAINER_AREA && area < screenArea * 0.92
                if (meaningfulContainer && (fallbackArea == 0L || area < fallbackArea)) {
                    fallbackAncestor.set(rect)
                    fallbackArea = area
                }
            }
            val next = try { current.parent } catch (_: Exception) { null }
            try { current.recycle() } catch (_: Exception) {}
            current = next
            depth++
        }
        try { current?.recycle() } catch (_: Exception) {}
        if (bestArea > 0L) return best
        if (fallbackArea > 0L) return fallbackAncestor
        val fallback = Rect()
        try { node.getBoundsInScreen(fallback) } catch (_: Exception) {}
        return fallback
    }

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
            className.contains("ViewPager", true) || className.contains("Compose", true)
        if (!relevantId && labelKinds.isEmpty() && !node.isScrollable && !relevantClass) return null

        val bounds = Rect()
        try { node.getBoundsInScreen(bounds) } catch (_: Exception) {}
        val area = bounds.width().toLong().coerceAtLeast(0L) * bounds.height().toLong().coerceAtLeast(0L)
        val actionIds = try { node.actionList.map { it.id }.distinct().sorted().take(MAX_ACTIONS) }
            catch (_: Exception) { emptyList() }

        return StructuralNode(
            viewId = id.take(120), className = className.take(100),
            ancestorPath = ancestorPath(node), labelKinds = labelKinds, depth = depth,
            clickable = node.isClickable, scrollable = node.isScrollable,
            focusable = node.isFocusable, selected = node.isSelected, enabled = node.isEnabled,
            visible = node.isVisibleToUser, hasText = !node.text.isNullOrEmpty(),
            hasDescription = !node.contentDescription.isNullOrEmpty(),
            childCount = node.childCount, area = area, actionIds = actionIds,
            left = bounds.left, top = bounds.top, right = bounds.right, bottom = bounds.bottom
        )
    }

    private fun ancestorPath(node: AccessibilityNodeInfo): String {
        val parts = mutableListOf<String>()
        var current = try { node.parent } catch (_: Exception) { null }
        var depth = 0
        while (current != null && depth < MAX_ANCESTORS) {
            val id = current.viewIdResourceName.orEmpty().substringAfterLast(":id/")
            val cls = current.className?.toString().orEmpty().substringAfterLast('.')
            parts.add((id.ifBlank { "-" } + ":" + cls).take(100))
            val next = try { current.parent } catch (_: Exception) { null }
            try { current.recycle() } catch (_: Exception) {}
            current = next
            depth++
        }
        try { current?.recycle() } catch (_: Exception) {}
        return parts.joinToString(" <- ").take(MAX_ANCESTOR_PATH_CHARS)
    }

    private fun pref(key: String) =
        getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(key, false)

    private fun log(
        pkg: String, event: Int, report: RecognitionReport,
        contentReport: ContentSurfaceRecognitionReport, structuralNodes: List<StructuralNode>
    ) {
        val version = try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(pkg, 0).versionName ?: "unknown"
        } catch (_: PackageManager.NameNotFoundException) { "unknown" }
        val summary = if (report.candidates.isEmpty()) "none" else
            report.candidates.joinToString(", ") {
                it.feature.diagnosticId + " (" + String.format(Locale.US, "%.2f", it.confidence) +
                    ", selected=" + it.isSelected + ")"
            }
        val contentSummary = if (contentReport.candidates.isEmpty()) "none" else
            contentReport.candidates.joinToString(", ") {
                it.surface.diagnosticId + " (" + it.evidence.joinToString("+") + ")"
            }
        val structure = structuralNodes.sortedByDescending { it.priority }
            .take(MAX_STRUCTURAL_NODES).joinToString("\n") { it.toDiagnosticLine() }
            .take(MAX_STRUCTURE_CHARS)
        getSharedPreferences(DIAG, MODE_PRIVATE).edit()
            .putString("package", pkg).putString("version", version)
            .putInt("event_type", event).putInt("node_count", report.visitedNodeCount)
            .putString("candidates", summary).putString("content_candidates", contentSummary)
            .putLong("updated_at", System.currentTimeMillis()).apply()
        Log.d(TAG, "package=$pkg version=$version event=$event nodes=${report.visitedNodeCount} candidates=$summary content_candidates=$contentSummary structure_nodes=${structuralNodes.size}")
        getSharedPreferences(DIAG, MODE_PRIVATE).edit()
            .putString("structure_summary", structure).apply()
    }

    override fun onInterrupt() {
        destinationGuardActive = false
        playerGuardActive = false
        overlays?.clear()
        contentOverlays?.clear()
        instagramStoriesOverlay?.clear()
    }

    override fun onDestroy() {
        destinationGuardActive = false
        overlays?.clear()
        contentOverlays?.clear()
        instagramStoriesOverlay?.clear()
        super.onDestroy()
    }

    private data class StructuralNode(
        val viewId: String, val className: String, val ancestorPath: String,
        val labelKinds: List<String>, val depth: Int, val clickable: Boolean,
        val scrollable: Boolean, val focusable: Boolean, val selected: Boolean,
        val enabled: Boolean, val visible: Boolean, val hasText: Boolean,
        val hasDescription: Boolean, val childCount: Int, val area: Long,
        val actionIds: List<Int>, val left: Int, val top: Int, val right: Int, val bottom: Int
    ) {
        val priority: Int
            get() = (if (viewId.isNotBlank()) 3 else 0) +
                (if (labelKinds.isNotEmpty()) 3 else 0) + (if (scrollable) 2 else 0) +
                (if (clickable) 1 else 0) + (if (area > 100_000L) 1 else 0)

        fun toDiagnosticLine(): String {
            val id = viewId.ifBlank { "(no-id)" }
            val labels = labelKinds.joinToString(",").ifBlank { "-" }
            val ancestors = ancestorPath.ifBlank { "-" }
            val actions = actionIds.joinToString(",").ifBlank { "-" }
            return "d=$depth id=$id class=$className parentPath=$ancestors labels=$labels " +
                "click=$clickable scroll=$scrollable focus=$focusable selected=$selected " +
                "enabled=$enabled visible=$visible hasText=$hasText hasDesc=$hasDescription " +
                "children=$childCount area=$area actions=$actions bounds=$left,$top,$right,$bottom"
        }
    }

    companion object {
        private const val TAG = "HideFeaturesRecognition"
        private const val IG = "com.instagram.android"
        private const val YT = "com.google.android.youtube"
        private const val PREFS = "hide_features_privacy"
        private const val DIAG = "hide_features_diagnostics"
        private const val PREF_CONSENT = "accessibility_consent"
        private const val PREF_SUPPRESSION = "navigation_suppression_enabled"
        private const val PREF_CONTENT_SUPPRESSION = "content_suppression_enabled"
        private const val BOTTOM_NAVIGATION_THRESHOLD = 0.78
        private const val MIN_PLAYER_EDGE_PX = 72
        private const val MIN_CONTAINER_AREA = 18_000L
        private const val SCROLL_SCAN_INTERVAL_MS = 90L
        private const val CONTENT_SCAN_INTERVAL_MS = 180L
        private const val DEFAULT_SCAN_INTERVAL_MS = 250L
        private const val MAX_NODES = 2500
        private const val MAX_DEPTH = 40
        private const val MAX_STRUCTURAL_NODES = 80
        private const val MAX_STRUCTURE_CHARS = 12000
        private const val MAX_ACTIONS = 8
        private const val MAX_ANCESTORS = 8
        private const val MAX_ANCESTOR_PATH_CHARS = 350
        private val CONTENT_TERMS = setOf("reel", "reels", "short", "shorts")
        private val LABEL_KEYWORDS = listOf(
            "reel", "reels", "short", "shorts", "explore", "search", "video",
            "media", "story", "stories", "feed", "message", "direct", "suggested",
            "shelf", "carousel", "sponsored", "live", "watch", "play", "post"
        )
        private val STRUCTURE_KEYWORDS = listOf(
            "reel", "short", "explore", "search", "video", "media", "story",
            "feed", "direct", "message", "suggest", "grid", "shelf", "carousel"
        )
    }
}
