package com.hidefeatures.android.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import java.util.ArrayDeque
import java.util.Locale

/**
 * Covers Instagram's Stories tray only. Reels and Search navigation are deliberately
 * not targeted by this controller.
 */
internal class InstagramStoriesOverlayController(
    private val service: AccessibilityService
) {
    private val windowManager =
        service.getSystemService(AccessibilityService.WINDOW_SERVICE) as WindowManager
    private var cover: View? = null
    private var lastBounds: Rect? = null

    fun update(roots: List<AccessibilityNodeInfo>) {
        val bounds = roots.asSequence()
            .mapNotNull(::findStoriesTray)
            .maxByOrNull { it.width().toLong() * it.height().toLong() }

        if (bounds == null) {
            clear()
            return
        }
        show(bounds)
    }

    fun clear() {
        val existing = cover ?: return
        cover = null
        lastBounds = null
        try {
            windowManager.removeView(existing)
        } catch (_: Exception) {
        }
    }

    private fun findStoriesTray(root: AccessibilityNodeInfo): Rect? {
        val metrics = service.resources.displayMetrics
        val screenWidth = metrics.widthPixels
        val screenHeight = metrics.heightPixels
        val minHeight = (48f * metrics.density).toInt()
        val maxHeight = (240f * metrics.density).toInt()
        val screen = Rect(0, 0, screenWidth, screenHeight)
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        // Work on independent AccessibilityNodeInfo copies: the service still needs
        // the original roots for its main recognition pass immediately afterward.
        queue.add(AccessibilityNodeInfo.obtain(root))
        var best: Rect? = null
        var bestHeight = Int.MAX_VALUE
        var visited = 0

        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val node = queue.removeFirst()
            visited++
            try {
                if (isStoriesMarker(node)) {
                    var ancestor: AccessibilityNodeInfo? = node
                    var depth = 0
                    while (ancestor != null && depth <= MAX_ANCESTORS) {
                        val candidate = Rect()
                        try {
                            ancestor.getBoundsInScreen(candidate)
                            if (candidate.intersect(screen)) {
                                val width = candidate.width()
                                val height = candidate.height()
                                val topIsHeader = candidate.top < screenHeight * TOP_LIMIT
                                val bottomIsHeader = candidate.bottom <= screenHeight * BOTTOM_LIMIT
                                val rowSized = height in minHeight..maxHeight
                                val broadRow = width >= screenWidth * MIN_WIDTH_RATIO
                                if (topIsHeader && bottomIsHeader && rowSized && broadRow &&
                                    height < bestHeight
                                ) {
                                    best = Rect(candidate)
                                    bestHeight = height
                                }
                            }
                        } catch (_: Exception) {
                        }
                        val next = try { ancestor.parent } catch (_: Exception) { null }
                        if (ancestor !== node) {
                            try { ancestor.recycle() } catch (_: Exception) {}
                        }
                        ancestor = next
                        depth++
                    }
                    if (ancestor !== node) {
                        try { ancestor?.recycle() } catch (_: Exception) {}
                    }
                }

                if (visited < MAX_NODES) {
                    for (i in 0 until node.childCount) {
                        try { node.getChild(i)?.let(queue::add) } catch (_: Exception) {}
                    }
                }
            } catch (_: Exception) {
            } finally {
                try { node.recycle() } catch (_: Exception) {}
            }
        }
        while (queue.isNotEmpty()) {
            try { queue.removeFirst().recycle() } catch (_: Exception) {}
        }
        return best
    }

    private fun isStoriesMarker(node: AccessibilityNodeInfo): Boolean {
        val id = node.viewIdResourceName.orEmpty().lowercase(Locale.ROOT)
        val text = node.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val description = node.contentDescription?.toString()?.trim()
            ?.lowercase(Locale.ROOT).orEmpty()
        val storyId = id.contains("story") || id.contains("stories") ||
            id.contains("reel_tray") || id.contains("story_tray")
        val storyLabel = text == "stories" || text == "your story" ||
            text == "add story" || text == "add to story" ||
            description == "stories" || description == "your story" ||
            description.startsWith("your story,") ||
            description.startsWith("add to story") ||
            description.startsWith("story by ")
        return storyId || storyLabel
    }

    private fun show(bounds: Rect) {
        val existing = cover
        if (existing == null) {
            val view = View(service).apply {
                setBackgroundColor(surfaceColor())
                isClickable = true
                isFocusable = false
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                contentDescription = "Instagram Stories tray suppressed"
                setOnTouchListener { _, _ -> true }
            }
            val params = layoutParams(bounds)
            try {
                windowManager.addView(view, params)
                cover = view
                lastBounds = Rect(bounds)
            } catch (_: Exception) {
                // Fail open if Android rejects the accessibility overlay.
            }
            return
        }

        if (lastBounds == bounds) return
        val params = existing.layoutParams as? WindowManager.LayoutParams ?: return
        params.width = bounds.width()
        params.height = bounds.height()
        params.x = bounds.left
        params.y = bounds.top
        try {
            windowManager.updateViewLayout(existing, params)
            lastBounds = Rect(bounds)
        } catch (_: Exception) {
            clear()
        }
    }

    private fun layoutParams(bounds: Rect) = WindowManager.LayoutParams(
        bounds.width(),
        bounds.height(),
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.OPAQUE
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = bounds.left
        y = bounds.top
        title = "Hide Features Instagram Stories cover"
    }

    private fun surfaceColor(): Int {
        val night = service.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK
        return if (night == Configuration.UI_MODE_NIGHT_YES) {
            Color.rgb(15, 15, 15)
        } else {
            Color.WHITE
        }
    }

    private companion object {
        const val MAX_NODES = 1800
        const val MAX_ANCESTORS = 7
        const val MIN_WIDTH_RATIO = 0.72f
        const val TOP_LIMIT = 0.46f
        const val BOTTOM_LIMIT = 0.58f
    }
}
