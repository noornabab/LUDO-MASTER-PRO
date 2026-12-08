
package com.noornabab.ludomasterpro

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

class VoiceManager(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var enabled = true
    private var volume = 1.0f

    private val exitMessages = listOf(
        "দৌড়া, তাড়াতাড়ি!",
        "চলো চলো, এগিয়ে যাও!",
        "ওয়াও! গুটি বের হয়েছে!",
        "সাবধানে, সামনে বিপদ!",
        "ধরতে পারলে ধরো!"
    )

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(
                Locale("bn", "BD")
            )

            ready = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED

            tts?.setSpeechRate(0.92f)
            tts?.setPitch(1.12f)
        }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
        if (!value) stop()
    }

    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
    }

    fun speak(text: String) {
        if (!enabled || !ready) return

        tts?.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            android.os.Bundle().apply {
                putFloat(
                    TextToSpeech.Engine.KEY_PARAM_VOLUME,
                    volume
                )
            },
            "LUDO_MASTER_PRO_VOICE"
        )
    }

    fun onTokenExit() {
        speak(exitMessages.random())
    }

    fun onTokenCapture(color: PlayerColor) {
        val message = when (color) {
            PlayerColor.RED -> "ভরে দিলাম লাল!"
            PlayerColor.GREEN -> "ভরে দিলাম সবুজ!"
            PlayerColor.SKY_BLUE -> "ভরে দিলাম আকাশী!"
            PlayerColor.YELLOW -> "ভরে দিলাম হলুদীয়া!"
        }

        speak(message)
    }

    fun onSix() {
        speak("ছয়! আবার চাল দিন!")
    }

    fun onWinner(color: PlayerColor) {
        speak("${color.title} জয়ী হয়েছে! অভিনন্দন!")
    }

    fun stop() {
        tts?.stop()
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
