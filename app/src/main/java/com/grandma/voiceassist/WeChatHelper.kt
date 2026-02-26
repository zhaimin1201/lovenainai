package com.grandma.voiceassist

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * 打开微信；无法通过公开接口直接发起微信语音通话，只能打开微信或聊天界面。
 */
object WeChatHelper {

    private const val WECHAT_PACKAGE = "com.tencent.mm"

    fun isWeChatInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(WECHAT_PACKAGE, 0)
        }.isSuccess
    }

    /** 打开微信主界面 */
    fun openWeChat(context: Context): Boolean {
        return runCatching {
            val launch = context.packageManager.getLaunchIntentForPackage(WECHAT_PACKAGE)
                ?: return@runCatching false
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            true
        }.getOrElse { false }
    }
}
