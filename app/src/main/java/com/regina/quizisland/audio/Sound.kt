package com.regina.quizisland.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.regina.quizisland.R

/**
 * Short effects through SoundPool. Silent and vibrate modes mute them, like
 * the iPhone's ring/silent switch.
 */
class Sound(context: Context, private val settings: AudioSettings) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val correct = pool.load(context, R.raw.correct, 1)
    private val wrong = pool.load(context, R.raw.wrong, 1)
    private val pageFlip = pool.load(context, R.raw.pageflip, 1)
    private val pop = pool.load(context, R.raw.stickerpop, 1)

    private fun play(id: Int, volume: Float = 1f) {
        if (!settings.effectsOn) return
        if (audio?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        pool.play(id, volume, volume, 1, 0, 1f)
    }

    fun correct() = play(correct)
    /** Played softly (45 %) so a miss never feels like a telling-off. */
    fun wrong() = play(wrong, 0.45f)
    fun pageFlip() = play(pageFlip)
    fun pop() = play(pop)
}
