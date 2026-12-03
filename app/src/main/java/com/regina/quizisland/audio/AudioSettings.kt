package com.regina.quizisland.audio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.regina.quizisland.data.KeyValueStore

/** Sound settings, saved under the iOS keys. Defaults: music on, effects on, volume 100 %. */
class AudioSettings(private val store: KeyValueStore) {
    var musicOn by mutableStateOf(store.getBoolean(MUSIC_ON, true)); private set
    var effectsOn by mutableStateOf(store.getBoolean(EFFECTS_ON, true)); private set
    var musicVolume by mutableFloatStateOf(store.getFloat(VOLUME, 1f).coerceIn(MIN_VOLUME, 1f)); private set

    fun updateMusicOn(on: Boolean) { musicOn = on; store.putBoolean(MUSIC_ON, on) }
    fun updateEffectsOn(on: Boolean) { effectsOn = on; store.putBoolean(EFFECTS_ON, on) }
    fun updateMusicVolume(v: Float) {
        musicVolume = v.coerceIn(MIN_VOLUME, 1f)
        store.putFloat(VOLUME, musicVolume)
    }

    companion object {
        const val MIN_VOLUME = 0.1f
        private const val MUSIC_ON = "quizspark.music.on"
        private const val EFFECTS_ON = "quizspark.effects.on"
        private const val VOLUME = "quizspark.music.volume"
    }
}
