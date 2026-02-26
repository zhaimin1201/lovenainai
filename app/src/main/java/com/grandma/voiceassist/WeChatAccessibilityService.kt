package com.grandma.voiceassist

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

/**
 * 无障碍服务：在微信界面中根据名称查找联系人并尝试点击「语音通话」。
 * 需在系统设置中为本应用开启「奶奶助手」无障碍权限，并仅在用户通过本应用说「给XXX打微信」后生效。
 */
class WeChatAccessibilityService : AccessibilityService() {

    companion object {
        /** 由 MainActivity 设置，表示要查找的联系人名称并执行语音通话 */
        var pendingContactName: String? = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val name = pendingContactName ?: return
        val source = event?.source ?: return
        if (event.packageName != "com.tencent.mm") return
        try {
            findAndClickVoiceCall(source, name)
        } finally {
            rootInActiveWindow?.recycle()
        }
    }

    private fun findAndClickVoiceCall(root: AccessibilityNodeInfo, contactName: String) {
        val list = mutableListOf<AccessibilityNodeInfo>()
        collectTextNodes(root, list)
        val lower = contactName.lowercase(Locale.getDefault())
        for (node in list) {
            val text = node.text?.toString()?.trim() ?: continue
            if (text.lowercase(Locale.getDefault()).contains(lower) || lower.contains(text.lowercase(Locale.getDefault()))) {
                node.parent?.let { parent ->
                    if (parent.isClickable) {
                        parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        pendingContactName = null
                        return
                    }
                }
                if (node.isClickable) {
                    node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    pendingContactName = null
                    return
                }
            }
        }
        list.forEach { it.recycle() }
    }

    private fun collectTextNodes(node: AccessibilityNodeInfo, out: MutableList<AccessibilityNodeInfo>) {
        if (node.text != null && node.text!!.isNotEmpty()) out.add(AccessibilityNodeInfo.obtain(node))
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { collectTextNodes(it, out) }
        }
    }

    override fun onInterrupt() {}
}
