package com.grandma.voiceassist

import android.content.Context
import android.os.Build
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

/**
 * 语音识别与 TTS 播报封装。
 * @param context 用于创建 SpeechRecognizer 和 TTS
 * @param onResult 识别结果回调（完整句子）
 * @param onPartialResult 部分结果（边说边显示，可为 null）
 */
class VoiceHelper(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onPartialResult: ((String) -> Unit)? = null
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    companion object {
        private const val TAG = "VoiceHelper"
    }

    /**
     * 初始化 TTS，建议在 Activity  onCreate 中调用。
     */
    fun initTts(onReady: (() -> Unit)? = null) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val ok = tts?.setLanguage(Locale.CHINESE) == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                    tts?.setLanguage(Locale.SIMPLIFIED_CHINESE) == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                    tts?.setLanguage(Locale.CHINESE) == TextToSpeech.LANG_AVAILABLE
                if (!ok) tts?.setLanguage(Locale.getDefault())
                ttsReady = true
                onReady?.invoke()
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {}
            override fun onError(utteranceId: String?) {}
        })
    }

    /**
     * 播报文字。
     * @param text 要播报的内容
     */
    fun speak(text: String) {
        if (!ttsReady || text.isBlank()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice_assist")
        } else {
            @Suppress("DEPRECATION")
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null)
        }
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    /**
     * 是否正在播报
     */
    fun isSpeaking(): Boolean = tts?.isSpeaking == true

    /**
     * 开始语音识别（需已授予 RECORD_AUDIO 权限）。
     */
    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onResult("")
            return
        }
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : android.speech.RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_CLIENT) {
                        Log.w(TAG, "SpeechRecognizer error: $error")
                    }
                }
                override fun onResults(results: android.os.Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull()?.trim() ?: ""
                    if (text.isNotEmpty()) onResult(text)
                }
                override fun onPartialResults(partialResults: android.os.Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull()?.trim() ?: ""
                    if (text.isNotEmpty()) onPartialResult?.invoke(text)
                }
                override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
            })
        }
        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, Locale.CHINESE.toString())
            putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
    }

    fun destroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
    }
}
