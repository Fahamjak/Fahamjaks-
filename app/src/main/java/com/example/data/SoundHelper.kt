package com.example.data

import android.media.AudioManager
import android.media.ToneGenerator

class SoundHelper {
  private var toneGenerator: ToneGenerator? = null

  private fun ensureGenerator(): ToneGenerator? {
    if (toneGenerator == null) {
      toneGenerator =
        try {
          ToneGenerator(AudioManager.STREAM_MUSIC, 55)
        } catch (_: Exception) {
          null
        }
    }
    return toneGenerator
  }

  fun playFeedback(correct: Boolean) {
    try {
      val tone = if (correct) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK
      val durationMs = if (correct) 130 else 170
      ensureGenerator()?.startTone(tone, durationMs)
    } catch (_: Exception) {
      // Silently ignore on devices without audio output
    }
  }

  fun release() {
    try {
      toneGenerator?.release()
    } catch (_: Exception) {
      // Ignore release errors
    } finally {
      toneGenerator = null
    }
  }
}
