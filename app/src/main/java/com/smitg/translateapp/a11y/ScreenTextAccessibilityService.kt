package com.smitg.translateapp.a11y

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Collects visible text from the active window. Never throws into the system
 * process — accessibility bugs here would also look like the overlay "keeps stopping".
 */
class ScreenTextAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        try {
            val root = rootInActiveWindow ?: return
            val buffer = StringBuilder()
            collectText(root, buffer, 0)
            val text = buffer.toString().trim()
            if (text.isNotEmpty()) {
                latestText = text
            }
        } catch (_: Throwable) {
            // Swallow: an accessibility scrape must not crash the app.
        }
    }

    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var latestText: String = ""

        fun currentScreenText(): String = latestText

        private fun collectText(node: AccessibilityNodeInfo, out: StringBuilder, depth: Int) {
            if (depth > 40) return
            val text = node.text?.toString()?.trim().orEmpty()
            val desc = node.contentDescription?.toString()?.trim().orEmpty()
            val value = when {
                text.isNotEmpty() -> text
                desc.isNotEmpty() -> desc
                else -> ""
            }
            if (value.isNotEmpty()) {
                if (out.isNotEmpty()) out.append('\n')
                out.append(value)
                if (out.length > 4000) return
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                collectText(child, out, depth + 1)
                if (out.length > 4000) return
            }
        }
    }
}
