package com.example.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional user-enabled AccessibilityService.
 * Never captures screens automatically or silently; only reads visible node text
 * when the user explicitly triggers a screen-reading command.
 */
class MasterAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isEnabled.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentional no-op: screen reading only occurs on explicit user command.
    }

    override fun onInterrupt() {
        _isEnabled.value = false
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
        }
        _isEnabled.value = false
    }

    private fun collectVisibleText(): String {
        val root = rootInActiveWindow ?: return ""
        val lines = mutableListOf<String>()
        traverseNode(root, lines, depth = 0)
        return lines.distinct().take(40).joinToString("\n")
    }

    private fun traverseNode(node: AccessibilityNodeInfo?, out: MutableList<String>, depth: Int) {
        if (node == null || depth > 14 || out.size >= 40) return
        val text = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        if (text.isNotEmpty()) out.add(text)
        else if (desc.isNotEmpty()) out.add(desc)
        for (i in 0 until node.childCount) {
            traverseNode(node.getChild(i), out, depth + 1)
        }
    }

    companion object {
        @Volatile
        private var instance: MasterAccessibilityService? = null

        private val _isEnabled = MutableStateFlow(false)
        val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

        fun readCurrentScreenOnDemand(): String? {
            return instance?.collectVisibleText()?.takeIf { it.isNotBlank() }
        }
    }
}
