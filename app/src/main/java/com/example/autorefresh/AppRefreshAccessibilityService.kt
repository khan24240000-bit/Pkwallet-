package com.example.autorefresh

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class AppRefreshAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        RefreshState.serviceInstance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString()?.trim().orEmpty()
        if (pkg.isNotEmpty() && pkg != packageName) {
            RefreshState.currentActivePackage = pkg
            if (RefreshState.targetPackage.isBlank()) {
                RefreshState.targetPackage = pkg
            }
        }
    }

    fun triggerTargetRefresh(): Boolean {
        val target = RefreshState.targetPackage.trim()
        val active = RefreshState.currentActivePackage.trim()

        // Sirf tab refresh karein jab aapki target app screen par ho
        if (target.isNotEmpty() && active.isNotEmpty() && active != target) {
            return false
        }

        val root = rootInActiveWindow
        if (root != null) {
            val refreshNode = findRefreshButton(root)
            if (refreshNode != null) {
                refreshNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                RefreshState.reloadCount++
                root.recycle()
                return true
            }
            root.recycle()
        }

        // Fallback: Pull-to-refresh swipe gesture
        performPullToRefresh()
        RefreshState.reloadCount++
        return true
    }

    private fun performPullToRefresh() {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels / 2f
        val startY = metrics.heightPixels * 0.28f
        val endY = metrics.heightPixels * 0.72f

        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 350L))
            .build()

        dispatchGesture(gesture, null, null)
    }

    private fun findRefreshButton(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        if (desc.contains("refresh") || desc.contains("reload") || desc.contains("sync")) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findRefreshButton(child)
            if (found != null) return found
        }
        return null
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        if (RefreshState.serviceInstance === this) {
            RefreshState.serviceInstance = null
        }
    }
}
