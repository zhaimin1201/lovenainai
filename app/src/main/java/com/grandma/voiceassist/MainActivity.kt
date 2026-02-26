package com.grandma.voiceassist

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * 主界面：大按钮触发语音，识别「打电话给XXX」「打开微信」「给XXX打微信」并执行。
 */
class MainActivity : AppCompatActivity() {

    private lateinit var btnSpeak: Button
    private lateinit var tvStatus: TextView
    private lateinit var tvPartial: TextView
    private var voiceHelper: VoiceHelper? = null

    private val requiredPermissions: Array<String> = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.READ_CONTACTS)
        add(Manifest.permission.CALL_PHONE)
        add(Manifest.permission.READ_PHONE_STATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            add(Manifest.permission.ANSWER_PHONE_CALLS)
        }
    }.toTypedArray()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        btnSpeak = findViewById(R.id.main_btn_speak)
        tvStatus = findViewById(R.id.main_status)
        tvPartial = findViewById(R.id.main_partial)

        voiceHelper = VoiceHelper(
            context = this,
            onResult = ::onVoiceResult,
            onPartialResult = { tvPartial.text = it; tvPartial.visibility = android.view.View.VISIBLE }
        ).also { it.initTts {} }

        btnSpeak.setOnClickListener {
            if (!hasPermissions()) {
                requestPermissions()
                return@setOnClickListener
            }
            tvPartial.visibility = android.view.View.GONE
            tvStatus.text = "正在听…"
            voiceHelper?.startListening()
        }

        if (!hasPermissions()) requestPermissions()
    }

    private fun hasPermissions(): Boolean = requiredPermissions.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermissions() {
        ActivityCompat.requestPermissions(this, requiredPermissions, REQ_PERM)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_PERM && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            tvStatus.text = "点击下方按钮，说出要打电话的人名或「打开微信」"
        } else if (requestCode == REQ_PERM) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                tvStatus.text = "请授予录音和电话权限后使用"
            }
        }
    }

    private fun onVoiceResult(text: String) {
        tvPartial.visibility = android.view.View.GONE
        tvStatus.text = "点击下方按钮，说出要打电话的人名或「打开微信」"
        if (text.isEmpty()) {
            voiceHelper?.speak("没听清，请再说一次")
            return
        }
        when (val cmd = VoiceCommandParser.parse(text)) {
            is VoiceCommandParser.VoiceCommand.Dial -> {
                if (PhoneHelper.dial(this, cmd.nameOrNumber)) {
                    voiceHelper?.speak("正在给 ${cmd.nameOrNumber} 打电话")
                } else {
                    voiceHelper?.speak("找不到联系人，请检查通讯录")
                }
            }
            is VoiceCommandParser.VoiceCommand.OpenWeChat -> {
                if (WeChatHelper.isWeChatInstalled(this)) {
                    WeChatHelper.openWeChat(this)
                    voiceHelper?.speak("已打开微信")
                } else {
                    voiceHelper?.speak("未安装微信")
                }
            }
            is VoiceCommandParser.VoiceCommand.WeChatCall -> {
                if (!WeChatHelper.isWeChatInstalled(this)) {
                    voiceHelper?.speak("未安装微信")
                    return
                }
                WeChatAccessibilityService.pendingContactName = cmd.contactName
                WeChatHelper.openWeChat(this)
                voiceHelper?.speak("已打开微信，请在微信里选择 ${cmd.contactName} 进行语音通话；若已开启无障碍，可自动尝试点击")
            }
            null -> voiceHelper?.speak("可以说：打电话给某某、打开微信、给某某打微信")
        }
    }

    override fun onDestroy() {
        voiceHelper?.destroy()
        super.onDestroy()
    }

    companion object {
        private const val REQ_PERM = 1001
    }
}
