package com.lisa.ai.core.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.lisa.ai.core.common.ActionExecutionResult
import com.lisa.ai.core.common.NavAction
import com.lisa.ai.core.common.ScreenElementInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User-authorized AccessibilityService for Moon Jarvis phone control.
 * Does NOT perform background surveillance or bypass protected Android screens.
 */
class LisaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _connected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally passive: we only inspect windows when the user explicitly requests it.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        instance = null
        _connected.value = false
        super.onDestroy()
    }

    fun performNav(action: NavAction): Boolean {
        val code = when (action) {
            NavAction.HOME -> GLOBAL_ACTION_HOME
            NavAction.BACK -> GLOBAL_ACTION_BACK
            NavAction.RECENTS -> GLOBAL_ACTION_RECENTS
            NavAction.NOTIFICATIONS -> GLOBAL_ACTION_NOTIFICATIONS
        }
        return performGlobalAction(code)
    }

    fun scroll(down: Boolean): ActionExecutionResult {
        val root = rootInActiveWindow
        if (root != null) {
            val action = if (down) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            if (tryScrollRecursive(root, action)) {
                return ActionExecutionResult(true, "Scrolled ${if (down) "down" else "up"}.")
            }
        }
        // Fallback swipe gesture
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.5f
        val startY = metrics.heightPixels * (if (down) 0.72f else 0.30f)
        val endY = metrics.heightPixels * (if (down) 0.28f else 0.74f)
        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 280L))
            .build()
        val dispatched = dispatchGesture(gesture, null, null)
        return ActionExecutionResult(
            dispatched,
            if (dispatched) "Performed ${if (down) "down" else "up"} scroll gesture." else "Could not scroll current screen."
        )
    }

    private fun tryScrollRecursive(node: AccessibilityNodeInfo, action: Int): Boolean {
        if (node.isScrollable && node.performAction(action)) return true
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (tryScrollRecursive(child, action)) return true
        }
        return false
    }

    fun inspectScreenElements(maxItems: Int = 80): List<ScreenElementInfo> {
        val root = rootInActiveWindow ?: return emptyList()
        val items = mutableListOf<ScreenElementInfo>()
        collectNodes(root, items, maxItems)
        return items
    }

    private fun collectNodes(node: AccessibilityNodeInfo, out: MutableList<ScreenElementInfo>, limit: Int) {
        if (out.size >= limit) return
        val text = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        if (text.isNotEmpty() || desc.isNotEmpty() || node.isClickable || node.isEditable) {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            out.add(
                ScreenElementInfo(
                    text = text,
                    contentDescription = desc,
                    className = node.className?.toString()?.substringAfterLast('.') ?: "View",
                    isClickable = node.isClickable,
                    isEditable = node.isEditable,
                    boundsSummary = "${rect.left},${rect.top} → ${rect.right},${rect.bottom}"
                )
            )
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectNodes(child, out, limit)
        }
    }

    fun readVisibleScreenText(): String {
        val elements = inspectScreenElements(120)
        return elements
            .mapNotNull { el ->
                when {
                    el.text.isNotBlank() -> el.text
                    el.contentDescription.isNotBlank() -> "[${el.contentDescription}]"
                    else -> null
                }
            }
            .distinct()
            .joinToString("\n")
    }

    fun clickByText(query: String): ActionExecutionResult {
        val root = rootInActiveWindow ?: return ActionExecutionResult(false, "No active window available.")
        val target = findNodeByQuery(root, query.lowercase().trim())
            ?: return ActionExecutionResult(false, "Could not find a visible element matching '$query'.")

        var current: AccessibilityNodeInfo? = target
        while (current != null) {
            if (current.isClickable && current.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return ActionExecutionResult(true, "Tapped '${target.text ?: target.contentDescription ?: query}'.")
            }
            current = current.parent
        }
        return ActionExecutionResult(false, "Found '$query', but it did not accept a click action.")
    }

    fun enterTextIntoFocusedField(text: String): ActionExecutionResult {
        val root = rootInActiveWindow ?: return ActionExecutionResult(false, "No active window available.")
        val target = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findFirstEditable(root)
            ?: return ActionExecutionResult(false, "No editable text field found on screen.")

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val ok = target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        return ActionExecutionResult(
            ok,
            if (ok) "Entered text into field." else "Field did not accept programmatic text input."
        )
    }

    private fun findNodeByQuery(node: AccessibilityNodeInfo, query: String): AccessibilityNodeInfo? {
        val text = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        if (text.contains(query) || desc.contains(query)) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val hit = findNodeByQuery(child, query)
            if (hit != null) return hit
        }
        return null
    }

    private fun findFirstEditable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val hit = findFirstEditable(child)
            if (hit != null) return hit
        }
        return null
    }

    companion object {
        @Volatile
        private var instance: LisaAccessibilityService? = null

        private val _connected = MutableStateFlow(false)
        val connected: StateFlow<Boolean> = _connected.asStateFlow()

        fun getInstance(): LisaAccessibilityService? = instance
    }
}
