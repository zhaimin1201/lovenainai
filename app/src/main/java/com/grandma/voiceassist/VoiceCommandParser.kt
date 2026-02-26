package com.grandma.voiceassist

/**
 * 解析语音指令：打电话、打开微信、给某人打微信等。
 */
object VoiceCommandParser {

    private val DIAL_PREFIXES = listOf("打电话给", "打给", "拨打", "打电话", "呼叫")
    private val WECHAT_OPEN = listOf("打开微信")

    fun parse(text: String): VoiceCommand? {
        val t = text.trim().replace(" ", "")
        if (t.isEmpty()) return null
        for (p in DIAL_PREFIXES) {
            if (t.contains(p)) {
                val name = t.substringAfter(p).trim().takeIf { it.isNotEmpty() }
                    ?: t.substringAfter("给").trim().takeIf { it.isNotEmpty() }
                if (!name.isNullOrEmpty()) return VoiceCommand.Dial(name)
            }
        }
        if (WECHAT_OPEN.any { t.contains(it) }) return VoiceCommand.OpenWeChat
        if (t.contains("微信") && (t.contains("打") || t.contains("给"))) {
            val name = when {
                t.contains("打微信给") -> t.substringAfter("打微信给").replace("微信", "").trim()
                t.contains("给") && t.contains("打") -> t.substringAfter("给").substringBefore("打").trim()
                t.startsWith("给") -> t.substring(1).substringBefore("打").replace("微信", "").trim()
                else -> t.replace("微信", "").replace("打", "").trim()
            }
            if (name.isNotEmpty()) return VoiceCommand.WeChatCall(name)
        }
        return null
    }

    sealed class VoiceCommand {
        data class Dial(val nameOrNumber: String) : VoiceCommand()
        data class WeChatCall(val contactName: String) : VoiceCommand()
        object OpenWeChat : VoiceCommand()
    }
}
