package com.scrollcut.app.blocker

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Safe, bounded accessibility tree traversal helpers.
 * Limits depth and node visits so Instagram's deep layouts never stall the service.
 */
object AccessibilityNodeHelpers {
    private const val MAX_DEPTH = 18
    private const val MAX_NODES = 220

    /** Extracts the short view ID name after `:id/`, or null if absent. */
    fun shortViewId(node: AccessibilityNodeInfo?): String? {
        val full = node?.viewIdResourceName ?: return null
        val idx = full.indexOf(":id/")
        return if (idx >= 0) full.substring(idx + 4) else full
    }

    /** Traverses the tree in BFS order, stopping early when [visitor] returns true. */
    fun traverse(
        root: AccessibilityNodeInfo?,
        maxDepth: Int = MAX_DEPTH,
        maxNodes: Int = MAX_NODES,
        visitor: (node: AccessibilityNodeInfo, shortId: String?) -> Boolean
    ) {
        if (root == null) return

        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)
        var visited = 0

        while (queue.isNotEmpty() && visited < maxNodes) {
            val (node, depth) = queue.removeFirst()
            visited++

            val id = shortViewId(node)
            if (visitor(node, id)) return

            if (depth < maxDepth) {
                val count = node.childCount
                for (i in 0 until count) {
                    val child = node.getChild(i) ?: continue
                    queue.add(child to depth + 1)
                }
            }
        }
    }

    /** Performs ACTION_CLICK on [node] or its nearest clickable ancestor. */
    fun clickSelfOrAncestor(node: AccessibilityNodeInfo?): Boolean {
        var current: AccessibilityNodeInfo? = node
        var hops = 0
        while (current != null && hops < 5) {
            if (current.isClickable && current.isEnabled) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
            hops++
        }
        return false
    }

    /** Returns a compact summary of visible IDs and descriptions for Debug Inspector mode. */
    fun collectDebugSummary(root: AccessibilityNodeInfo?, limit: Int = 18): String {
        if (root == null) return "root=null"
        val interesting = LinkedHashSet<String>()
        traverse(root, maxDepth = 16, maxNodes = 180) { node, shortId ->
            if (shortId != null && (
                    shortId.contains("clips", ignoreCase = true) ||
                        shortId.contains("reel", ignoreCase = true) ||
                        shortId.contains("direct", ignoreCase = true) ||
                        shortId.contains("thread", ignoreCase = true) ||
                        shortId.contains("feed_tab", ignoreCase = true) ||
                        shortId.contains("tab", ignoreCase = true) ||
                        shortId.contains("pager", ignoreCase = true)
                    )
            ) {
                val sel = if (node.isSelected) "[sel]" else ""
                val desc = node.contentDescription?.toString()?.take(18)?.let { "($it)" } ?: ""
                interesting.add("$shortId$sel$desc")
            }
            interesting.size >= limit
        }
        return if (interesting.isEmpty()) "no key ids" else interesting.joinToString(", ")
    }
}
