package com.hidefeatures.android.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.hidefeatures.android.recognition.ContentSurfaceCandidate

/**
 * Touch-consuming covers for semantically recognised short-form content containers.
 *
 * This does not mutate the host app's view hierarchy. It makes a detected surface
 * unavailable to touch/visual interaction while the AccessibilityService is active.
 * It must remain opt-in until signatures have been checked on real app versions.
 */
internal class ContentSurfaceOverlayController(
    private val service: AccessibilityService
) {
    private val windowManager =
        service.getSystemService(AccessibilityService.WINDOW_SERVICE) as WindowManager
    private val views = mutableMapOf<String, View>()

    fun show(candidates: List<ContentSurfaceCandidate>) {
        val valid = candidates
            .filter { it.right > it.left && it.bottom > it.top }
            .filter { (it.right - it.left) >= MIN_EDGE_PX && (it.bottom - it.top) >= MIN_EDGE_PX }
            .sortedByDescending { area(it) }
            .take(MAX_COVERS)

        // A parent container often contains a matching child. Keep the larger
        // rectangle when one candidate fully contains another of the same surface.
        val selected = mutableListOf<ContentSurfaceCandidate>()
        valid.forEach { candidate ->
            val contained = selected.any { existing ->
                existing.surface == candidate.surface &&
                    existing.left <= candidate.left && existing.top <= candidate.top &&
                    existing.right >= candidate.right && existing.bottom >= candidate.bottom
            }
            if (!contained) selected += candidate
        }

        val keyed = selected.associateBy(::key)
        (views.keys - keyed.keys).toList().forEach(::remove)
        keyed.forEach { (key, candidate) ->
            val existing = views[key]
            if (existing == null) {
                val cover = View(service).apply {
                    setBackgroundColor(surfaceColor())
                    isClickable = true
                    isFocusable = false
                    contentDescription = "Short-form content suppressed"
                    setOnTouchListener { _, _ -> true }
                }
                val params = layoutParams(candidate)
                try {
                    windowManager.addView(cover, params)
                    views[key] = cover
                } catch (_: Exception) {
                    // Fail open if Android rejects the accessibility overlay.
                }
            } else {
                val params = existing.layoutParams as? WindowManager.LayoutParams
                    ?: return@forEach
                params.width = candidate.right - candidate.left
                params.height = candidate.bottom - candidate.top
                params.x = candidate.left
                params.y = candidate.top
                try {
                    windowManager.updateViewLayout(existing, params)
                } catch (_: Exception) {
                    remove(key)
                }
            }
        }
    }

    fun clear() {
        views.keys.toList().forEach(::remove)
    }

    private fun layoutParams(candidate: ContentSurfaceCandidate) =
        WindowManager.LayoutParams(
            candidate.right - candidate.left,
            candidate.bottom - candidate.top,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = candidate.left
            y = candidate.top
            title = "Hide Features content suppression"
        }

    private fun key(candidate: ContentSurfaceCandidate) =
        "${candidate.surface.diagnosticId}:${candidate.left},${candidate.top}," +
            "${candidate.right},${candidate.bottom}"

    private fun area(candidate: ContentSurfaceCandidate): Long =
        (candidate.right - candidate.left).toLong() *
            (candidate.bottom - candidate.top).toLong()

    private fun remove(key: String) {
        val view = views.remove(key) ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
        }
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
        const val MIN_EDGE_PX = 72
        const val MAX_COVERS = 12
    }
}
