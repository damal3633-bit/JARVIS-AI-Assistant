package com.jarvis.assistant

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class JarvisAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event == null) return

        // Only work inside WhatsApp.
        if (event.packageName?.toString() != "com.whatsapp") return

        val prefs = getSharedPreferences("jarvis_settings", MODE_PRIVATE)

        // Only click Send after the user has confirmed.
        if (!prefs.getBoolean("send_armed", false)) return

        val root = rootInActiveWindow ?: return

        if (clickSendButton(root)) {
            prefs.edit().putBoolean("send_armed", false).apply()
        }
    }

    private fun clickSendButton(node: AccessibilityNodeInfo): Boolean {

        val text = node.text?.toString()?.trim()?.lowercase() ?: ""
        val description =
            node.contentDescription?.toString()?.trim()?.lowercase() ?: ""

        val isSendButton =
            text == "send" ||
            text == "পাঠান" ||
            text == "পাঠাও" ||
            description == "send" ||
            description == "পাঠান" ||
            description == "পাঠাও"

        if (isSendButton && node.isClickable && node.isEnabled) {
            return node.performAction(
                AccessibilityNodeInfo.ACTION_CLICK
            )
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue

            if (clickSendButton(child)) {
                return true
            }
        }

        return false
    }

    override fun onInterrupt() {
        // Nothing to do.
    }
}
