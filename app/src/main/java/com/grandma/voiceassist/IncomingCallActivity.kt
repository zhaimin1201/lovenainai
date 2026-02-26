package com.grandma.voiceassist

import android.os.Build
import android.os.Bundle
import android.speech.SpeechRecognizer
import android.content.Context
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * 来电全屏界面：显示来电号码，支持「接听」「挂断」按钮及语音「接听」。
 */
class IncomingCallActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var tvHint: TextView
    private lateinit var btnAnswer: Button
    private lateinit var btnReject: Button
    private var voiceHelper: VoiceHelper? = null
    private var speechRecognizer: SpeechRecognizer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_incoming_call)
        tvTitle = findViewById(R.id.incoming_title)
        tvHint = findViewById(R.id.incoming_hint)
        btnAnswer = findViewById(R.id.incoming_btn_answer)
        btnReject = findViewById(R.id.incoming_btn_reject)
        val number = intent.getStringExtra(EXTRA_PHONE_NUMBER).orEmpty()
        val display = if (number.isBlank()) "未知号码" else number
        tvTitle.text = getString(R.string.incoming_call) + " " + display
        tvHint.text = getString(R.string.say_answer)

        btnAnswer.setOnClickListener { doAnswer() }
        btnReject.setOnClickListener { doReject() }

        voiceHelper = VoiceHelper(this, onResult = { text ->
            if (text.contains("接听")) doAnswer()
        }).also { it.initTts {} }
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(object : android.speech.RecognitionListener {
                    override fun onReadyForSpeech(params: android.os.Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {}
                    override fun onResults(results: android.os.Bundle?) {
                        val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val t = list?.firstOrNull() ?: ""
                        if (t.contains("接听")) doAnswer()
                    }
                    override fun onPartialResults(partialResults: android.os.Bundle?) {}
                    override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
                })
            }
            startVoiceListen()
        }
    }

    private fun startVoiceListen() {
        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.CHINESE.toString())
        }
        speechRecognizer?.startListening(intent)
    }

    private fun doAnswer() {
        if (PhoneHelper.answer(this)) {
            voiceHelper?.speak("正在接听")
            finish()
        } else {
            Toast.makeText(this, "接听失败，请手动接听", Toast.LENGTH_SHORT).show()
        }
    }

    private fun doReject() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val telecom = getSystemService(Context.TELECOM_SERVICE) as? android.telecom.TelecomManager
            telecom?.endCall()
        }
        finish()
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        voiceHelper?.destroy()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PHONE_NUMBER = "phone_number"
    }
}
