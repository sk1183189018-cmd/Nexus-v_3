package com.nexus.assistant.voice

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.nexus.assistant.security.SecureStorage
import java.util.Locale

class VoiceManager(private val context: Context) : TextToSpeech.OnInitListener {

    private val tts = TextToSpeech(context, this)
    private var ttsReady = false
    var onSpeakDone: (() -> Unit)? = null
    var onSpeakStart: (() -> Unit)? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale("hi", "IN")
            tts.setSpeechRate(SecureStorage.getTtsSpeed(context))
            tts.setPitch(1.05f)
            ttsReady = true

            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) { onSpeakStart?.invoke() }
                override fun onDone(id: String?) { onSpeakDone?.invoke() }
                override fun onError(id: String?) { onSpeakDone?.invoke() }
            })
        }
    }

    fun speak(text: String, priority: Boolean = false) {
        if (!ttsReady) return
        val clean = cleanText(text)
        val trimmed = if (clean.length > 300) clean.take(300) + "..." else clean
        val mode = if (priority) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts.speak(trimmed, mode, null, "nexus_${System.currentTimeMillis()}")
    }

    fun stop() { if (ttsReady) tts.stop() }
    fun isSpeaking() = ttsReady && tts.isSpeaking
    fun shutdown() { tts.stop(); tts.shutdown() }

    fun updateSpeed(speed: Float) {
        if (ttsReady) tts.setSpeechRate(speed)
    }

    private fun cleanText(text: String) = text
        .replace(Regex("ACTION:[A-Z_:]+\n?"), "")
        .replace(Regex("```[\\s\\S]*?```"), "code block hai")
        .replace(Regex("`[^`]*`"), "")
        .replace(Regex("\\*\\*([^*]*)\\*\\*"), "$1")
        .replace(Regex("#{1,6}\\s"), "")
        .replace(Regex("[⬡⏳🚀🔄✅❌📱💻🌐📝🧮🎯🔍💡🗣️⚠️📵⏱️🔦🔊🔉🔇🔋⚡📞📶🔵🌤️⚙️⏰🧮]"), "")
        .trim()

    fun getVoiceIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
        putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_INDEPENDENT_RESULTS, false)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "⬡ NEXUS sun raha hai Boss...")
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
    }
}
