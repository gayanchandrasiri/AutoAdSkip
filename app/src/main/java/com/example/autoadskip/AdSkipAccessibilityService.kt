
package com.example.autoadskip

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.os.SystemClock
import java.util.Locale

class AdSkipAccessibilityService : AccessibilityService() {

    private var lastClickTime = 0L

    private val supportedPackages = setOf(
        "com.google.android.youtube"
    )

    private val skipLabels = setOf(
        "skip ad",
        "skip ads",
        "skip advertisement",
        "skip advertisements",
        "skip ad now",
        "දැන්වීම මඟහරින්න",
        "දැන්වීම මගහරින්න"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event == null) return

        val prefs = getSharedPreferences(
            "AutoAdSkip",
            MODE_PRIVATE
        )

        if (!prefs.getBoolean("auto_skip_enabled", false)) {
            return
        }

        val currentPackage = event.packageName?.toString()

        if (currentPackage !in supportedPackages) {
            return
        }

        val root = rootInActiveWindow ?: return

        try {
            findSkipButton(root, 0)
        } finally {
            root.recycle()
        }
    }

    private fun findSkipButton(
        node: AccessibilityNodeInfo,
        depth: Int
    ): Boolean {

        if (depth > 15) return false
        if (!node.isVisibleToUser) return false

        val text = (
            node.text?.toString()
                ?: node.contentDescription?.toString()
                ?: ""
        ).trim().lowercase(Locale.ROOT)

        if (text in skipLabels) {

            val now = SystemClock.elapsedRealtime()

            if (now - lastClickTime < 1500) {
                return false
            }

            var target = node
            var parent: AccessibilityNodeInfo? = null

            // Find a clickable parent if the text node
            // itself is not clickable.
            if (!target.isClickable || !target.isEnabled) {
                parent = target.parent
                var depthUp = 0

                while (
                    parent != null &&
                    depthUp < 5 &&
                    (!parent.isClickable || !parent.isEnabled)
                ) {
                    val next = parent.parent
                    parent.recycle()
                    parent = next
                    depthUp++
                }

                if (
                    parent == null ||
                    !parent.isClickable ||
                    !parent.isEnabled
                ) {
                    parent?.recycle()
                    return false
                }

                target = parent
            }

            val clicked = target.performAction(
                AccessibilityNodeInfo.ACTION_CLICK
            )

            if (parent != null) {
                parent.recycle()
            }

            if (clicked) {
                lastClickTime = now
                return true
            }
        }

        for (i in 0 until node.childCount) {

            val child = node.getChild(i) ?: continue

            val found = try {
                findSkipButton(child, depth + 1)
            } finally {
                child.recycle()
            }

            if (found) return true
        }

        return false
    }

    override fun onInterrupt() {
        // No action required.
    }
}
