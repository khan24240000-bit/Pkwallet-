package com.example.autorefresh

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.GestureResultCallback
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

        performPullToRefresh()
        return true
    }

    private fun performPullToRefresh() {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.50f
        val startY = metrics.heightPixels * 0.14f
        val dropY = metrics.heightPixels * 0.34f

        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, dropY)
        }

        val dragStroke = GestureDescription.StrokeDescription(path, 0L, 450L, true)
        val holdPath = Path().apply {
            moveTo(x, dropY)
            lineTo(x, dropY)
        }
        val holdStroke = GestureDescription.StrokeDescription(holdPath, 450L, 120L, false)

        val gesture = GestureDescription.Builder()
            .addStroke(dragStroke)
            .addStroke(holdStroke)
            .build()

        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                RefreshState.reloadCount++
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                // Ignored so tab/filter doesn't shift
            }
        }, null)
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
