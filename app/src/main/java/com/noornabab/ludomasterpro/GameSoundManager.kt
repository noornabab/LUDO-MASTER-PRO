
package com.noornabab.ludomasterpro

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

class GameSoundManager(context: Context) {

    private val handler = Handler(Looper.getMainLooper())

    private var enabled = true

    private var released = false

    private val toneGenerator = ToneGenerator(
        AudioManager.STREAM_MUSIC,
        85
    )

    fun setEnabled(value: Boolean) {
        enabled = value
    }

    private fun playTone(
        tone: Int,
        duration: Int = 100
    ) {
        if (!enabled || released) return

        try {
            toneGenerator.startTone(tone, duration)
        } catch (_: Exception) {
        }
    }

    // Dice rolling animation sound
    fun diceRoll() {
        if (!enabled || released) return

        val delays = listOf(
            0L, 65L, 130L, 205L, 290L, 390L
        )

        delays.forEachIndexed { index, delay ->

            handler.postDelayed({
                playTone(
                    ToneGenerator.TONE_PROP_BEEP,
                    65
                )
            }, delay)
        }
    }

    // Token movement sound
    fun tokenMove() {
        playTone(
            ToneGenerator.TONE_PROP_ACK,
            90
        )
    }

    // Token comes out of home
    fun tokenExit() {
        playTone(
            ToneGenerator.TONE_PROP_PROMPT,
            160
        )
    }

    // Opponent token captured
    fun tokenCapture() {
        playTone(
            ToneGenerator.TONE_PROP_NACK,
            220
        )
    }

    // Winning sound
    fun winner() {
        if (!enabled || released) return

        listOf(0L, 180L, 360L).forEachIndexed { index, delay ->

            handler.postDelayed({
                playTone(
                    ToneGenerator.TONE_PROP_ACK,
                    140
                )
            }, delay)
        }
    }

    fun release() {
        released = true
        handler.removeCallbacksAndMessages(null)

        try {
            toneGenerator.release()
        } catch (_: Exception) {
        }
    }
}
