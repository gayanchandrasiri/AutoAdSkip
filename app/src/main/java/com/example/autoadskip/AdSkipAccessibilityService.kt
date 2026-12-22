package com.example.autoadskip

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.os.SystemClock
import java.util.Locale

class AdSkipAccessibilityService : AccessibilityService() {

    private var lastClickTime = 0L
    private var lastButton = ""

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event == null) return

        val prefs = getSharedPreferences(
            "AutoAdSkip",
            MODE_PRIVATE
        )

        if (!prefs.getBoolean("auto_skip_enabled", false)) {
            return
        }

        // Do not inspect our own app.
        if (event.packageName?.toString() == packageName) {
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

        if (depth > 12) return false

        if (
            node.isVisibleToUser &&
            node.isEnabled &&
            node.isClickable
        ) {

            val text = (
                node.text?.toString()
                    ?: node.contentDescription?.toString()
                    ?: ""
            ).trim().lowercase(Locale.ROOT)

            if (isSkipButton(text, node)) {

                val now = SystemClock.elapsedRealtime()

                // Prevent repeated clicks on the same button.
                if (
                    text == lastButton &&
                    now - lastClickTime < 1800
                ) {
                    return false
                }

                val clicked = node.performAction(
                    AccessibilityNodeInfo.ACTION_CLICK
                )

                if (clicked) {
                    lastButton = text
                    lastClickTime = now
                    return true
                }
            }
        }

        // Search child UI elements.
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

    private fun isSkipButton(
        text: String,
        node: AccessibilityNodeInfo
    ): Boolean {

        val knownLabels = listOf(
            "skip ad",
            "skip ads",
            "skip advertisement",
            "skip advertisements",
            "දැන්වීම මඟහරින්න",
            "දැන්වීම මගහරින්න"
        )

        if (
            knownLabels.any {
                text == it || text.startsWith("$it ")
            }
        ) {
            return true
        }

        // Accept a button explicitly labelled "Skip".
        return text == "skip" &&
            node.className?.toString()
                ?.contains("button", ignoreCase = true) == true
    }

    override fun onInterrupt() {
        // Nothing to interrupt.
    }
}
